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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.portal.service.template.HtmlAttributesMethod;
import fr.paris.lutece.util.html.Paginator;
import freemarker.cache.FileTemplateLoader;
import freemarker.cache.MultiTemplateLoader;
import freemarker.cache.TemplateLoader;
import freemarker.core.HTMLOutputFormat;
import freemarker.template.Configuration;
import freemarker.template.TemplateException;
import freemarker.template.TemplateMethodModelEx;

/**
 * Renders the dashboard templates with HTML auto-escaping and the back office macros (LUT-33153), as
 * KibanaDashboardJspBean builds their model: the texts are escaped, the Kibana server URL goes through safeUrl and the
 * button attributes are a params map. The core macros are read from the exploded webapp (lutece:exploded).
 */
public class KibanaDashboardRenderTest
{
    private static final String TEMPLATES_ROOT = "webapp/WEB-INF/templates";
    private static final String CORE_TEMPLATES_ROOT = "target/lutece/WEB-INF/templates";
    private static final String COMMONS = "commons_bs5_tabler.html";
    private static final String TEMPLATE_DASHBOARD = "admin/plugins/kibana/kibana_dashboard.html";
    private static final String TEMPLATE_DASHBOARD_LIST = "admin/plugins/kibana/kibana_dashboard_list.html";
    private static final String TEMPLATE_MANAGE_DASHBOARDS = "admin/plugins/kibana/manage_dashboards.html";
    private static final String TEMPLATE_NO_DASHBOARD = "admin/plugins/kibana/no_dashboard.html";
    private static final String CORE_MESSAGES = "target/lutece/WEB-INF/classes/fr/paris/lutece/portal/resources";
    private static final String MESSAGES = "src/java/fr/paris/lutece/plugins/kibana/resources/kibana_messages%s.properties";
    private static final Pattern KIBANA_I18N_KEY = Pattern.compile( "#i18n\\{kibana\\.([\\w.]+)\\}" );
    private static final String THEMES_ROOT = "target/lutece/themes";
    private static final List<String> TABLER_ICONS = List.of( "tabler-icons.min.css", "tabler-icons-filled.min.css" );
    private static final Pattern ICON_CLASS = Pattern.compile( "class=\"(?:[^\"]*\\s)?(fa|ti) (?:fa|ti)-([\\w-]+)" );
    private static final Pattern ELEMENT_ID = Pattern.compile( "\\sid=\"([^\"]*)\"" );
    private static final String TITLE = "Stats <b>\"x\"</b>";
    private static final String TITLE_ESCAPED = "Stats &lt;b&gt;&quot;x&quot;&lt;/b&gt;";

    /**
     * Renders a template of the plugin with the back office macros auto-included.
     *
     * @param strTemplate
     *            the template
     * @param model
     *            the model
     * @return the HTML
     * @throws IOException
     *             if a template cannot be read
     * @throws TemplateException
     *             if the rendering fails
     */
    private static String render( String strTemplate, Map<String, Object> model ) throws IOException, TemplateException
    {
        assumeTrue( new File( CORE_TEMPLATES_ROOT, COMMONS ).exists( ), "core templates not exploded under " + CORE_TEMPLATES_ROOT );
        Configuration cfg = new Configuration( Configuration.VERSION_2_3_28 );
        // as AbstractFreeMarkerTemplateService configures the engine
        cfg.setNumberFormat( "0.######" );
        cfg.setLocalizedLookup( false );
        cfg.setTemplateLoader( new MultiTemplateLoader( new TemplateLoader [ ] {
                new FileTemplateLoader( new File( TEMPLATES_ROOT ) ), new FileTemplateLoader( new File( CORE_TEMPLATES_ROOT ) )
        } ) );
        cfg.addAutoInclude( COMMONS );
        cfg.setOutputFormat( HTMLOutputFormat.INSTANCE );
        cfg.setAutoEscapingPolicy( Configuration.ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY );
        cfg.setSharedVariable( "i18n", (TemplateMethodModelEx) args -> String.valueOf( args.get( 0 ) ) );
        cfg.setSharedVariable( "dskey", (TemplateMethodModelEx) args -> "DS" );
        cfg.setSharedVariable( "htmlAttributes", new HtmlAttributesMethod( true ) );
        StringWriter writer = new StringWriter( );
        cfg.getTemplate( strTemplate ).process( model, writer );

        return writer.toString( );
    }

    /**
     * The model of the dashboard view, with the rights of the indexing buttons.
     *
     * @param strServerUrl
     *            the Kibana server URL
     * @return the model
     */
    private static Map<String, Object> dashboardModel( String strServerUrl )
    {
        Map<String, Object> model = new HashMap<>( );
        model.put( "dashboard", Map.of( "title", TITLE, "idDataSource", "FormsDataSource", "idKibanaDashboard", "forms_12" ) );
        model.put( "kibana_server_url", strServerUrl );
        model.put( "kibana_server_space_id", "default" );
        model.put( "right_elasticdata_management", true );
        model.put( "right_elasticdata_forms_management", true );
        model.put( "index_token", "tok-index-42" );

        return model;
    }

    /**
     * The dashboard renders its title as text, its iframe on the Kibana server and its indexing button attribute.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testDashboard( ) throws Exception
    {
        String strHtml = render( TEMPLATE_DASHBOARD, dashboardModel( "https://kibana.example/k" ) );

        assertTrue( strHtml.contains( TITLE_ESCAPED ), strHtml );
        assertTrue( strHtml.contains( "src=\"https://kibana.example/k/s/default/app/kibana#/dashboard/forms_12?embed=true" ), strHtml );
        assertTrue( strHtml.contains( "data-indexid=\"FormsDataSource\"" ), strHtml );
        assertTrue( strHtml.contains( "idForm=12\"" ), strHtml );
    }

    /**
     * The indexing button posts the token-protected full indexing action of elasticdata, and the progress bar polls the
     * JSON status view of elasticdata (checkIndexStatus is a view since LUT-34209: with action= the elasticdata home page,
     * HTML, was answered and the script failed on every poll).
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testDashboardIndexingUsesElasticdataEndpoints( ) throws Exception
    {
        String strHtml = render( TEMPLATE_DASHBOARD, dashboardModel( "https://kibana.example/k" ) );

        assertTrue( strHtml.contains( "IndexingElasticData.jsp?view=checkIndexStatus&data_source=" ), strHtml );
        assertFalse( strHtml.contains( "action=checkIndexStatus" ), strHtml );
        assertFalse( strHtml.contains( "IndexingElasticData.jsp?action=" ), strHtml );
        assertFalse( strHtml.contains( "json.percent" ), strHtml );
        assertTrue( strHtml.contains( "json.isRunning" ), strHtml );
        Matcher form = Pattern.compile( "(?s)<form[^>]*action=\"jsp/admin/plugins/elasticdata/ManageElasticData.jsp\"[^>]*>(.*?)</form>" ).matcher( strHtml );
        assertTrue( form.find( ), strHtml );
        assertTrue( form.group( 0 ).matches( "(?s)<form[^>]*method=\"post\".*" ), form.group( 0 ) );
        assertTrue( form.group( 1 ).matches( "(?s).*name=\"action\" value=\"index\".*" ), form.group( 1 ) );
        assertTrue( form.group( 1 ).matches( "(?s).*name=\"data_source\" value=\"FormsDataSource\".*" ), form.group( 1 ) );
        assertTrue( form.group( 1 ).matches( "(?s).*name=\"_csrftoken\" value=\"tok-index-42\".*" ), form.group( 1 ) );
        assertTrue( form.group( 1 ).contains( "data-indexid=\"FormsDataSource\"" ), form.group( 1 ) );
    }

    /**
     * A Kibana server URL whose scheme is not a web one is not written in the iframe.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testDashboardServerUrlIsChecked( ) throws Exception
    {
        String strHtml = render( TEMPLATE_DASHBOARD, dashboardModel( "javascript:void(0)//" ) );

        assertFalse( strHtml.contains( "javascript:" ), strHtml );
        assertTrue( strHtml.contains( "src=\"#/s/default/app/kibana" ), strHtml );
    }

    /**
     * The dashboard writes its button titles as message keys that exist in English and in French.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testDashboardButtonTitlesAreTranslated( ) throws Exception
    {
        String strHtml = render( TEMPLATE_DASHBOARD, dashboardModel( "https://kibana.example/k" ) );

        assertFalse( strHtml.contains( "Gestion des champs" ), strHtml );
        assertTrue( strHtml.contains( "#i18n{kibana.kibana_dashboard.buttonIndexationFields}" ), strHtml );
        assertEquals( List.of( ), missingKeys( strHtml ) );
    }

    /**
     * The dashboard list renders the titles as text and the dashboard id as a URL parameter.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testDashboardList( ) throws Exception
    {
        Map<String, Object> model = new HashMap<>( );
        model.put( "dashboards_list", List.of( Map.of( "title", TITLE, "idKibanaDashboard", "a&b" ) ) );
        String strHtml = render( TEMPLATE_DASHBOARD_LIST, model );

        assertTrue( strHtml.contains( TITLE_ESCAPED ), strHtml );
        assertTrue( strHtml.contains( "tab=a%26b\"" ), strHtml );
    }

    /**
     * The dashboard management page has one level-1 heading, its title.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testManageDashboardsHasPageHeading( ) throws Exception
    {
        Map<String, Object> model = new HashMap<>( );
        List<Map<String, Object>> listDashboards = List.of( Map.of( "id", 3, "title", TITLE, "idKibanaDashboard", "forms_12" ) );
        model.put( "dashboard_list", listDashboards );
        // as the @Pager of ManageKibanaDashboardJspBean fills the model
        model.put( "paginator", new Paginator<>( listDashboards, 10, "jsp/admin/plugins/kibana/ManageDashboards.jsp", Paginator.PARAMETER_PAGE_INDEX, "1" ) );
        model.put( "nb_items_per_page", "10" );
        String strHtml = render( TEMPLATE_MANAGE_DASHBOARDS, model );

        assertEquals( 1, strHtml.split( "<h1[ >]", -1 ).length - 1, strHtml );
        assertTrue( strHtml.matches( "(?s).*<h1[^>]*>\\s*#i18n\\{kibana\\.manage_dashboards\\.title\\}\\s*</h1>.*" ), strHtml );
        assertTrue( strHtml.contains( TITLE_ESCAPED ), strHtml );
    }

    /**
     * Lists the kibana message keys written by a rendered page that are missing in the English or the French messages.
     *
     * @param strHtml
     *            the rendered page
     * @return the missing keys
     * @throws IOException
     *             if a messages file cannot be read
     */
    private static List<String> missingKeys( String strHtml ) throws IOException
    {
        List<String> listMissing = new ArrayList<>( );
        for ( String strLocale : new String [ ] {
                "", "_fr"
        } )
        {
            Properties messages = new Properties( );
            try ( Reader reader = Files.newBufferedReader( Path.of( String.format( MESSAGES, strLocale ) ), StandardCharsets.ISO_8859_1 ) )
            {
                messages.load( reader );
            }
            Matcher matcher = KIBANA_I18N_KEY.matcher( strHtml );
            while ( matcher.find( ) )
            {
                if ( !messages.containsKey( matcher.group( 1 ) ) )
                {
                    listMissing.add( "kibana_messages" + strLocale + " : " + matcher.group( 1 ) );
                }
            }
        }

        return listMissing;
    }

    /**
     * The dashboard list only writes message keys that exist in English and in French.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testDashboardListKeysExist( ) throws Exception
    {
        Map<String, Object> model = new HashMap<>( );
        model.put( "dashboards_list", List.of( Map.of( "title", TITLE, "idKibanaDashboard", "forms_12" ) ) );
        String strHtml = render( TEMPLATE_DASHBOARD_LIST, model );

        assertTrue( strHtml.contains( "#i18n{kibana.manage_dashboards.title}" ), strHtml );
        assertEquals( List.of( ), missingKeys( strHtml ) );
    }

    /**
     * Every message key written by the templates of the plugin can be resolved on a site holding only the plugin and
     * its dependencies: a kibana key exists in the messages file of the plugin, a portal key in the messages files of
     * the core, and any other key belongs to a plugin declared as a dependency in the pom. A key of a plugin the kibana
     * plugin does not depend on would show as a raw key on a site without that plugin.
     *
     * @throws Exception
     *             if a template, a messages file or the pom cannot be read
     */
    @Test
    public void testTemplateKeysExistInPluginOrDependencies( ) throws Exception
    {
        Pattern i18nKey = Pattern.compile( "#i18n\\{(\\w+)\\.([\\w.]+)\\}" );
        String strPom = Files.readString( Path.of( "pom.xml" ), StandardCharsets.UTF_8 );
        List<String> listMissing = new ArrayList<>( );
        List<Path> listTemplates;
        try ( Stream<Path> stream = Files.walk( Path.of( TEMPLATES_ROOT ) ) )
        {
            listTemplates = stream.filter( path -> path.toString( ).endsWith( ".html" ) ).sorted( ).toList( );
        }
        for ( Path template : listTemplates )
        {
            Matcher matcher = i18nKey.matcher( Files.readString( template, StandardCharsets.UTF_8 ) );
            while ( matcher.find( ) )
            {
                String strPrefix = matcher.group( 1 );
                String strKey = matcher.group( 2 );
                boolean bFound;
                if ( "kibana".equals( strPrefix ) )
                {
                    bFound = loadMessages( Path.of( String.format( MESSAGES, "" ) ) ).containsKey( strKey );
                }
                else
                    if ( "portal".equals( strPrefix ) )
                    {
                        int nDot = strKey.indexOf( '.' );
                        Path messages = Path.of( CORE_MESSAGES, strKey.substring( 0, nDot ) + "_messages.properties" );
                        assumeTrue( Files.exists( Path.of( CORE_MESSAGES ) ), "core messages not unpacked" );
                        bFound = Files.exists( messages ) && loadMessages( messages ).containsKey( strKey.substring( nDot + 1 ) );
                    }
                    else
                    {
                        bFound = strPom.contains( "<artifactId>plugin-" + strPrefix + "</artifactId>" );
                    }
                if ( !bFound )
                {
                    listMissing.add( template.getFileName( ) + " : " + matcher.group( ) );
                }
            }
        }

        assertEquals( List.of( ), listMissing );
    }

    private static Properties loadMessages( Path messagesFile ) throws IOException
    {
        Properties messages = new Properties( );
        try ( Reader reader = Files.newBufferedReader( messagesFile, StandardCharsets.ISO_8859_1 ) )
        {
            messages.load( reader );
        }

        return messages;
    }

    /**
     * The dashboard management page writes each element id once, whatever the number of dashboards.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testManageDashboardsIdsAreUnique( ) throws Exception
    {
        Map<String, Object> model = new HashMap<>( );
        List<Map<String, Object>> listDashboards = List.of( Map.of( "id", 3, "title", TITLE, "idKibanaDashboard", "forms_12" ),
                Map.of( "id", 1234, "title", "Other", "idKibanaDashboard", "forms_13" ) );
        model.put( "dashboard_list", listDashboards );
        model.put( "paginator", new Paginator<>( listDashboards, 10, "jsp/admin/plugins/kibana/ManageDashboards.jsp", Paginator.PARAMETER_PAGE_INDEX, "1" ) );
        model.put( "nb_items_per_page", "10" );
        String strHtml = render( TEMPLATE_MANAGE_DASHBOARDS, model );

        List<String> listIds = new ArrayList<>( );
        List<String> listDuplicates = new ArrayList<>( );
        Matcher matcher = ELEMENT_ID.matcher( strHtml );
        while ( matcher.find( ) )
        {
            if ( listIds.contains( matcher.group( 1 ) ) )
            {
                listDuplicates.add( matcher.group( 1 ) );
            }
            listIds.add( matcher.group( 1 ) );
        }
        assertEquals( List.of( ), listDuplicates, strHtml );
    }

    /**
     * The dashboard management table writes no field directly in a row: a form field outside a cell is invalid HTML.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testManageDashboardsHasNoFieldInRows( ) throws Exception
    {
        String strHtml = render( TEMPLATE_MANAGE_DASHBOARDS, manageDashboardsModel( ) );

        assertFalse( Pattern.compile( "<tr[^>]*>\\s*<input" ).matcher( strHtml ).find( ), strHtml );
        assertFalse( strHtml.contains( "name=\"id\"" ), strHtml );
    }

    /**
     * The delete link of a dashboard, an icon, is named with the action and the dashboard title, written as text.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testManageDashboardsDeleteLinkHasName( ) throws Exception
    {
        String strHtml = render( TEMPLATE_MANAGE_DASHBOARDS, manageDashboardsModel( ) );

        Matcher link = Pattern.compile( "(?s)<a href=\"jsp/admin/plugins/kibana/ManageDashboards.jsp\\?view=confirmRemoveDashboard&id_dashboard=3\"[^>]*>(.*?)</a>" )
                .matcher( strHtml );
        assertTrue( link.find( ), strHtml );
        String strContent = link.group( 1 );
        assertTrue( strContent.matches( "(?s).*<span class=\"visually-hidden\">\\s*#i18n\\{portal\\.util\\.labelDelete\\}\\s+" + Pattern.quote( TITLE_ESCAPED )
                + "\\s*</span>.*" ), strContent );
        assertTrue( strContent.matches( "(?s).*<i class=\"[^\"]*\" aria-hidden=\"true\"></i>.*" ), strContent );
    }

    /**
     * The model of the dashboard management page, with two dashboards, as ManageKibanaDashboardJspBean and its @Pager
     * fill it.
     *
     * @return the model
     */
    private static Map<String, Object> manageDashboardsModel( )
    {
        Map<String, Object> model = new HashMap<>( );
        List<Map<String, Object>> listDashboards = List.of( Map.of( "id", 3, "title", TITLE, "idKibanaDashboard", "forms_12" ),
                Map.of( "id", 1234, "title", "Other", "idKibanaDashboard", "forms_13" ) );
        model.put( "dashboard_list", listDashboards );
        model.put( "paginator", new Paginator<>( listDashboards, 10, "jsp/admin/plugins/kibana/ManageDashboards.jsp", Paginator.PARAMETER_PAGE_INDEX, "1" ) );
        model.put( "nb_items_per_page", "10" );

        return model;
    }

    /**
     * Lists the icons of a rendered page that the back office theme cannot display: a Font Awesome icon, or a Tabler
     * icon missing in the Tabler stylesheets the core ships. The stylesheets are looked for under the themes of the
     * exploded webapp, wherever the core puts them.
     *
     * @param strHtml
     *            the rendered page
     * @return the icons not displayed
     * @throws IOException
     *             if a stylesheet cannot be read
     */
    private static List<String> iconsNotDisplayed( String strHtml ) throws IOException
    {
        List<Path> listStyleSheets = new ArrayList<>( );
        if ( Files.isDirectory( Path.of( THEMES_ROOT ) ) )
        {
            try ( Stream<Path> stream = Files.walk( Path.of( THEMES_ROOT ) ) )
            {
                listStyleSheets = stream.filter( path -> TABLER_ICONS.contains( path.getFileName( ).toString( ) ) ).toList( );
            }
        }
        StringBuilder sbStyles = new StringBuilder( );
        for ( Path path : listStyleSheets )
        {
            sbStyles.append( Files.readString( path, StandardCharsets.UTF_8 ) );
        }
        String strStyles = sbStyles.toString( );
        List<String> listIcons = new ArrayList<>( );
        Matcher matcher = ICON_CLASS.matcher( strHtml );
        while ( matcher.find( ) )
        {
            if ( "fa".equals( matcher.group( 1 ) ) )
            {
                listIcons.add( matcher.group( 1 ) + "-" + matcher.group( 2 ) );
            }
        }
        if ( !listIcons.isEmpty( ) )
        {
            return listIcons;
        }
        // the names of the Tabler icons can only be checked with the stylesheets of the core
        assumeTrue( !listStyleSheets.isEmpty( ), "Tabler stylesheets not found under " + THEMES_ROOT );
        matcher = ICON_CLASS.matcher( strHtml );
        while ( matcher.find( ) )
        {
            if ( "ti".equals( matcher.group( 1 ) ) && !strStyles.contains( ".ti-" + matcher.group( 2 ) + ":before" ) )
            {
                listIcons.add( matcher.group( 1 ) + "-" + matcher.group( 2 ) );
            }
        }

        return listIcons;
    }

    /**
     * The dashboard pages only use Tabler icons that the back office theme displays.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testDashboardPagesUseTablerIcons( ) throws Exception
    {
        Map<String, Object> modelList = new HashMap<>( );
        modelList.put( "dashboards_list", List.of( Map.of( "title", TITLE, "idKibanaDashboard", "forms_12" ) ) );
        String strHtml = render( TEMPLATE_MANAGE_DASHBOARDS, manageDashboardsModel( ) ) + render( TEMPLATE_DASHBOARD, dashboardModel( "https://kibana.example/k" ) )
                + render( TEMPLATE_DASHBOARD_LIST, modelList );

        assertEquals( List.of( ), iconsNotDisplayed( strHtml ) );
        assertTrue( strHtml.contains( "ti ti-trash" ), strHtml );
    }

    /**
     * Checks that a rendered page has one level-1 heading, holding the given message key.
     *
     * @param strHtml
     *            the rendered page
     * @param strKey
     *            the message key of the title
     */
    private static void assertPageHeading( String strHtml, String strKey )
    {
        assertEquals( 1, strHtml.split( "<h1[ >]", -1 ).length - 1, strHtml );
        assertTrue( strHtml.matches( "(?s).*<h1[^>]*>\\s*" + Pattern.quote( "#i18n{" + strKey + "}" ) + "\\s*</h1>.*" ), strHtml );
    }

    /**
     * The dashboard list, a page of its own, has one level-1 heading, its title.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testDashboardListHasPageHeading( ) throws Exception
    {
        Map<String, Object> model = new HashMap<>( );
        model.put( "dashboards_list", List.of( Map.of( "title", TITLE, "idKibanaDashboard", "forms_12" ) ) );
        String strHtml = render( TEMPLATE_DASHBOARD_LIST, model );

        assertPageHeading( strHtml, "kibana.manage_dashboards.title" );
        assertTrue( strHtml.contains( TITLE_ESCAPED ), strHtml );
    }

    /**
     * The page shown when no dashboard is available has one level-1 heading, its title.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testNoDashboardHasPageHeading( ) throws Exception
    {
        String strHtml = render( TEMPLATE_NO_DASHBOARD, new HashMap<>( ) );

        assertPageHeading( strHtml, "kibana.no_dashboard.title" );
        assertTrue( strHtml.contains( "#i18n{kibana.no_dashboard.text}" ), strHtml );
        assertEquals( List.of( ), missingKeys( strHtml ) );
    }

    /**
     * The dashboard view has one level-1 heading, the dashboard title written as text, and keeps its indexing buttons.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testDashboardHasPageHeading( ) throws Exception
    {
        String strHtml = render( TEMPLATE_DASHBOARD, dashboardModel( "https://kibana.example/k" ) );

        assertEquals( 1, strHtml.split( "<h1[ >]", -1 ).length - 1, strHtml );
        assertTrue( strHtml.matches( "(?s).*<h1[^>]*>\\s*" + Pattern.quote( TITLE_ESCAPED ) + "\\s*</h1>.*" ), strHtml );
        assertTrue( strHtml.contains( "id=\"btn-FormsDataSource\"" ), strHtml );
        assertTrue( strHtml.contains( "#i18n{kibana.kibana_dashboard.buttonIndexationFields}" ), strHtml );
    }

    /**
     * The error of an action refused on the management screen (dashboard missing or unknown) is shown on that screen.
     *
     * @throws Exception
     *             if the rendering fails
     */
    @Test
    public void testManageDashboardsShowsTheErrors( ) throws Exception
    {
        Map<String, Object> model = manageDashboardsModel( );
        model.put( "errors", List.of( Map.of( "message", "Dashboard bh_pn3 does not exist" ) ) );
        model.put( "infos", List.of( Map.of( "message", "Info bh_pn3" ) ) );
        String strHtml = render( TEMPLATE_MANAGE_DASHBOARDS, model );

        assertTrue( strHtml.contains( "Dashboard bh_pn3 does not exist" ), strHtml );
        assertTrue( strHtml.contains( "Info bh_pn3" ), strHtml );
    }
}
