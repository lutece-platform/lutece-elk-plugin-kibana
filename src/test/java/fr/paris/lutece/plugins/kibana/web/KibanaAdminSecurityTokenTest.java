/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.kibana.web;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.kibana.business.Dashboard;
import fr.paris.lutece.plugins.kibana.business.DashboardHome;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.admin.AccessDeniedException;
import fr.paris.lutece.portal.service.security.SecurityTokenHandler;
import fr.paris.lutece.portal.util.mvc.admin.MVCAdminJspBean;
import fr.paris.lutece.portal.util.mvc.admin.annotations.Controller;
import fr.paris.lutece.portal.util.mvc.commons.annotations.Action;
import fr.paris.lutece.test.AdminUserUtils;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import fr.paris.lutece.test.mocks.MockHttpServletResponse;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;

/**
 * CSRF protection of the back office of plugin-kibana: the dashboard management actions (import, removal) require the security token and are
 * posted, never reached by a GET link
 */
public class KibanaAdminSecurityTokenTest extends LuteceTestCase
{
    private static final String PACKAGE = "fr.paris.lutece.plugins.kibana.";
    private static final String PATH_MANAGE = "/jsp/admin/plugins/kibana/ManageDashboards.jsp";
    private static final String TEMPLATE_MANAGE = "webapp/WEB-INF/templates/admin/plugins/kibana/manage_dashboards.html";

    @Inject
    private ManageKibanaDashboardJspBean _bean;

    /**
     * Every back office controller of the plugin enables the security token, and none of its actions disables it
     */
    @Test
    public void testEveryControllerEnablesTheToken( )
    {
        List<String> listControllers = new ArrayList<>( );
        for ( Bean<?> bean : CDI.current( ).getBeanManager( ).getBeans( MVCAdminJspBean.class, Any.Literal.INSTANCE ) )
        {
            Class<?> clazz = bean.getBeanClass( );
            Controller controller = clazz.getAnnotation( Controller.class );
            if ( controller == null || !clazz.getName( ).startsWith( PACKAGE ) )
            {
                continue;
            }
            listControllers.add( clazz.getSimpleName( ) );
            assertTrue( controller.securityTokenEnabled( ), clazz.getSimpleName( ) + " does not enable the security token" );
            for ( Method method : clazz.getDeclaredMethods( ) )
            {
                Action action = method.getAnnotation( Action.class );
                if ( action != null )
                {
                    assertFalse( action.securityTokenDisabled( ), clazz.getSimpleName( ) + "." + method.getName( ) );
                }
            }
        }
        assertEquals( 2, listControllers.size( ), listControllers.toString( ) );
    }

    /**
     * A dashboard removal without token, posted or by a GET link, is checked by the filter and refused
     */
    @Test
    public void testRemovalWithoutTokenIsRefused( )
    {
        SecurityTokenHandler handler = CDI.current( ).select( SecurityTokenHandler.class ).get( );
        handler.registerAdminControllers( null );
        for ( String strMethod : new String [ ] {
                "POST", "GET"
        } )
        {
            MockHttpServletRequest request = new MockHttpServletRequest( );
            request.setMethod( strMethod );
            request.setServletPath( PATH_MANAGE );
            request.addParameter( "action", "removeDashboard" );
            request.addParameter( "id_dashboard", "1" );

            assertFalse( handler.shouldNotFilter( request ), strMethod );
            assertFalse( handler.validate( request, handler.resolveTokenAction( request, "removeDashboard" ) ), strMethod );
        }
    }

    /**
     * The management page reaches no action by a link: the import is a posted form, the removal goes through its confirmation view
     *
     * @throws Exception
     *             if the template cannot be read
     */
    @Test
    public void testManagementPageHasNoActionLink( ) throws Exception
    {
        String strTemplate = Files.readString( Path.of( TEMPLATE_MANAGE ), StandardCharsets.UTF_8 );

        assertFalse( strTemplate.contains( "?action=" ), strTemplate );
        assertTrue( strTemplate.contains( "view=confirmRemoveDashboard" ), strTemplate );
        assertTrue( strTemplate.matches( "(?s).*<@tform[^>]*method='post'.*name='action' value='importDashboards'.*" ), strTemplate );
    }

    /**
     * The removal of a dashboard without id or with an unknown id gives a message on the list instead of an internal error, and removes nothing
     *
     * @throws AccessDeniedException
     *             if the controller refuses the request
     */
    @Test
    public void testRemovalOfAMissingDashboardGivesAMessage( ) throws AccessDeniedException
    {
        Dashboard dashboard = new Dashboard( );
        dashboard.setIdKibanaDashboard( "e2e_csrf_kept" );
        dashboard.setTitle( "kept" );
        DashboardHome.create( dashboard );
        try
        {
            for ( String strId : new String [ ] {
                    null, "", "abc", "999999"
            } )
            {
                MockHttpServletRequest request = new MockHttpServletRequest( );
                AdminUserUtils.registerAdminUserWithRight( request, new AdminUser( ), ManageKibanaDashboardJspBean.RIGHT_MANAGE_DASHBOARDS );
                request.addParameter( "view", "confirmRemoveDashboard" );
                if ( strId != null )
                {
                    request.addParameter( "id_dashboard", strId );
                }
                RedirectResponse response = new RedirectResponse( );
                _bean.processController( request, response );

                assertTrue( response._strLocation != null && response._strLocation.contains( "view=manageDashboards" ), "id=" + strId + " : " + response._strLocation );
            }
            assertNotNull( "dashboard kept", DashboardHome.findByKibanaId( "e2e_csrf_kept" ) );
        }
        finally
        {
            DashboardHome.delete( dashboard.getId( ) );
        }
    }

    /**
     * A response that keeps the URL of the redirect
     */
    private static final class RedirectResponse extends MockHttpServletResponse
    {
        private String _strLocation;

        @Override
        public void sendRedirect( String strLocation )
        {
            _strLocation = strLocation;
        }
    }
}
