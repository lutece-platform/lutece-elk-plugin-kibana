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
package fr.paris.lutece.plugins.kibana.service;

import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.kibana.business.Dashboard;
import fr.paris.lutece.plugins.kibana.business.DashboardHome;
import fr.paris.lutece.test.LuteceTestCase;

/**
 * Generation of the Kibana objects (module-kibana-forms after a full indexing) and import of the dashboards
 */
public class KibanaGenerationTest extends LuteceTestCase
{
    private static final String QUOTED_TITLE = "Votre \"quartier\" \\ préféré";

    /**
     * An existing dashboard (Kibana answers the saved object, without statusCode) is read: it is deleted before being generated again
     */
    @Test
    void testExistingDashboardIsRead( )
    {
        JSONObject dashboard = SavedObjectService.parseSavedObject( "{\"id\":\"FormsDataSource_1\",\"type\":\"dashboard\",\"references\":[]}" );

        assertNotNull( "existing dashboard", dashboard );
        assertEquals( "FormsDataSource_1", dashboard.getString( "id" ) );
    }

    /**
     * An error answer of Kibana gives no dashboard
     */
    @Test
    void testErrorAnswerGivesNoDashboard( )
    {
        assertNull( SavedObjectService.parseSavedObject( "{\"statusCode\":404,\"error\":\"Not Found\",\"message\":\"Saved object not found\"}" ) );
    }

    /**
     * A choice question whose title holds a quote or a backslash gets its donut visualization, with its exact title
     */
    @Test
    void testDonutOfAQuotedTitle( )
    {
        JSONObject donut = VisualizationService.buildDonutLensVisualization( QUOTED_TITLE, "userResponses.12." + QUOTED_TITLE + ".answer_choice.keyword",
                "visu-1", "formsdatasource", "documentTypeName.keyword : formResponse and formId : 3" );

        JSONObject attributes = donut.getJSONObject( "attributes" );
        assertEquals( QUOTED_TITLE, attributes.getString( "title" ) );
        assertTrue( attributes.toString( ).contains( JSONObject.quote( "userResponses.12." + QUOTED_TITLE + ".answer_choice.keyword" ) ) );
    }

    /**
     * The data table of a text question is sent as valid JSON, its state (visState, a JSON string) holds the exact title and field, for a
     * plain title and for a title with a quote or a backslash
     */
    @Test
    void testDataTableStateIsValidJson( )
    {
        for ( String strTitle : List.of( "Plain title", QUOTED_TITLE ) )
        {
            String strField = "userResponses.12." + strTitle + ".keyword";
            JSONObject attributes = importedObject( VisualizationService.buildDataTableTopValueBody( strTitle, strField, "visu-2", "formsdatasource",
                    "documentTypeName.keyword : formResponse and formId : 3" ) ).getJSONObject( "attributes" );

            JSONObject visState = new JSONObject( attributes.getString( "visState" ) );
            assertEquals( strTitle, visState.getString( "title" ) );
            assertEquals( strField, visState.getJSONArray( "aggs" ).getJSONObject( 1 ).getJSONObject( "params" ).getString( "field" ) );
            assertEquals( strTitle, visState.getJSONArray( "aggs" ).getJSONObject( 1 ).getJSONObject( "params" ).getString( "customLabel" ) );
            JSONObject searchSource = new JSONObject( attributes.getJSONObject( "kibanaSavedObjectMeta" ).getString( "searchSourceJSON" ) );
            assertEquals( "documentTypeName.keyword : formResponse and formId : 3", searchSource.getJSONObject( "query" ).getString( "query" ) );
        }
    }

    /**
     * The map of a geolocation question is sent as valid JSON, with the exact title and its layers (layerListJSON, a JSON string) on the
     * exact field, for a plain title and for a title with a quote or a backslash
     */
    @Test
    void testMapStateIsValidJson( )
    {
        for ( String strTitle : List.of( "Plain title", QUOTED_TITLE ) )
        {
            String strField = "userResponses.12." + strTitle + ".elastic.geopoint";
            JSONObject attributes = importedObject( VisualizationService.buildMapBody( strTitle, strField, "visu-3", "formsdatasource",
                    "documentTypeName.keyword : formResponse and formId : 3" ) ).getJSONObject( "attributes" );

            assertEquals( strTitle, attributes.getString( "title" ) );
            JSONArray layers = new JSONArray( attributes.getString( "layerListJSON" ) );
            assertEquals( strField, layers.getJSONObject( 1 ).getJSONObject( "sourceDescriptor" ).getString( "geoField" ) );
            assertEquals( "userResponses.12." + strTitle + ".address",
                    layers.getJSONObject( 1 ).getJSONObject( "sourceDescriptor" ).getJSONArray( "tooltipProperties" ).getString( 0 ) );
            assertEquals( "userResponses.12." + strTitle + ".address.keyword",
                    layers.getJSONObject( 2 ).getJSONObject( "sourceDescriptor" ).getJSONArray( "metrics" ).getJSONObject( 1 ).getString( "field" ) );
            new JSONObject( attributes.getString( "mapStateJSON" ) );
            new JSONObject( attributes.getString( "uiStateJSON" ) );
        }
    }

    /**
     * The saved object of an import body
     *
     * @param strBody
     *            the body sent to Kibana
     * @return the first saved object of the body
     */
    private static JSONObject importedObject( String strBody )
    {
        return new JSONObject( strBody ).getJSONArray( "objects" ).getJSONObject( 0 );
    }

    /**
     * Importing the dashboards again refreshes the title of a dashboard renamed in Kibana
     */
    @Test
    void testImportRefreshesTheTitle( )
    {
        Dashboard stored = DashboardHome.create( dashboard( "e2e_import_title", "Old", null ) );
        try
        {
            DashboardService.getInstance( ).importDashboards( List.of( dashboard( "e2e_import_title", "New", null ) ) );

            assertEquals( "New", DashboardHome.findByKibanaId( "e2e_import_title" ).getTitle( ) );
        }
        finally
        {
            DashboardHome.delete( stored.getId( ) );
        }
    }

    /**
     * A dashboard first imported by hand gets its data source (and its title) when module-kibana-forms generates it
     */
    @Test
    void testGeneratedDashboardGetsItsDataSource( )
    {
        Dashboard stored = DashboardHome.create( dashboard( "FormsDataSource_e2e", "Imported", null ) );
        try
        {
            DashboardService.getInstance( ).createDashboard( dashboard( "FormsDataSource_e2e", "Generated", "FormsDataSource" ) );

            Dashboard reloaded = DashboardHome.findByKibanaId( "FormsDataSource_e2e" );
            assertEquals( "FormsDataSource", reloaded.getIdDataSource( ) );
            assertEquals( "Generated", reloaded.getTitle( ) );
            assertEquals( stored.getId( ), reloaded.getId( ) );
        }
        finally
        {
            DashboardHome.delete( stored.getId( ) );
        }
    }

    private static Dashboard dashboard( String strIdKibana, String strTitle, String strIdDataSource )
    {
        Dashboard dashboard = new Dashboard( );
        dashboard.setIdKibanaDashboard( strIdKibana );
        dashboard.setTitle( strTitle );
        dashboard.setIdDataSource( strIdDataSource );

        return dashboard;
    }
}
