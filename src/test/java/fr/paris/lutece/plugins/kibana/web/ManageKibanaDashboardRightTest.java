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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.File;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import fr.paris.lutece.portal.util.mvc.admin.annotations.Controller;

/**
 * Each back office controller of the plugin must check the right of the feature that opens it (kibana.xml): the dashboard management screen
 * (ManageDashboards.jsp) belongs to KIBANA_RBAC_MANAGEMENT, the dashboard viewer (KibanaDashboard.jsp) to KIBANA_MANAGEMENT.
 */
public class ManageKibanaDashboardRightTest
{
    private static String featureRight( String strJsp ) throws Exception
    {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance( );
        factory.setFeature( "http://apache.org/xml/features/disallow-doctype-decl", true );
        Document document = factory.newDocumentBuilder( ).parse( new File( "webapp/WEB-INF/plugins/kibana.xml" ) );
        NodeList features = document.getElementsByTagName( "admin-feature" );
        for ( int i = 0; i < features.getLength( ); i++ )
        {
            Element feature = (Element) features.item( i );
            if ( feature.getElementsByTagName( "feature-url" ).item( 0 ).getTextContent( ).trim( ).endsWith( strJsp ) )
            {
                return feature.getElementsByTagName( "feature-id" ).item( 0 ).getTextContent( ).trim( );
            }
        }
        return null;
    }

    private static void assertControllerRight( Class<?> controllerClass ) throws Exception
    {
        Controller controller = controllerClass.getAnnotation( Controller.class );
        String strRight = featureRight( controller.controllerJsp( ) );
        assertNotNull( strRight, "no admin feature for " + controller.controllerJsp( ) );
        assertEquals( strRight, controller.right( ), "right checked by " + controllerClass.getSimpleName( ) );
    }

    @Test
    public void testManageDashboardsChecksItsFeatureRight( ) throws Exception
    {
        assertControllerRight( ManageKibanaDashboardJspBean.class );
    }

    @Test
    public void testDashboardViewerChecksItsFeatureRight( ) throws Exception
    {
        assertControllerRight( KibanaDashboardJspBean.class );
    }
}
