/*
 * Copyright (c) 2002-2021, City of Paris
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

import java.util.Map;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

public class VisualizationService
{
    // placeholders of the JSON templates, replaced by fill( )
    private static final String PLACEHOLDER_TITLE = "@TITLE@";
    private static final String PLACEHOLDER_FIELD = "@FIELD@";
    private static final String PLACEHOLDER_FIELD_ADDRESS = "@FIELD_ADDRESS@";
    private static final String PLACEHOLDER_FIELD_ADDRESS_KEYWORD = "@FIELD_ADDRESS_KEYWORD@";
    private static final String PLACEHOLDER_ID = "@ID@";
    private static final String PLACEHOLDER_INDEX_PATTERN = "@INDEX_PATTERN@";

    // state (visState) of the data table of the top values of a question
    private static final String TEMPLATE_DATA_TABLE_STATE = "{\"title\":\"@TITLE@\",\"type\":\"table\",\"aggs\":[{\"id\":\"1\",\"enabled\":true,\"type\":\"count\",\"params\":{\"customLabel\":\"Nombre d"
            + "e réponses\"},\"schema\":\"metric\"},{\"id\":\"2\",\"enabled\":true,\"type\":\"terms\",\"params\":{\"field\":\"@FIELD@\",\"orderBy\":\"1\",\""
            + "order\":\"desc\",\"size\":500,\"otherBucket\":true,\"otherBucketLabel\":\"Autres\",\"missingBucket\":true,\"missingBucketLabel\":\"Inconnu\""
            + ",\"customLabel\":\"@TITLE@\"},\"schema\":\"bucket\"}],\"params\":{\"perPage\":500,\"showPartialRows\":true,\"showMetricsAtAllLevels\":false,"
            + "\"sort\":{\"columnIndex\":null,\"direction\":null},\"showTotal\":true,\"totalFunc\":\"sum\",\"percentageCol\":\"Réponses\"}}";

    // import request of the map of a geolocation question
private static final String TEMPLATE_MAP = "{\"objects\":[{\"attributes\":{\"description\":\"\",\"layerListJSON\":\"[{\\\"sourceDescriptor\\\":{\\\"type\\\":\\\"EMS_TMS\\\",\\\"isAutoS"
            + "elect\\\":true},\\\"id\\\":\\\"5f4845a6-1b12-4d48-a640-96bf4b68d805\\\",\\\"label\\\":null,\\\"minZoom\\\":0,\\\"maxZoom\\\":24,\\\"alpha\\\""
            + ":1,\\\"visible\\\":true,\\\"style\\\":{\\\"type\\\":\\\"TILE\\\"},\\\"type\\\":\\\"VECTOR_TILE\\\"},{\\\"sourceDescriptor\\\":{\\\"geoField\\"
            + "\":\\\"@FIELD@\\\",\\\"filterByMapBounds\\\":true,\\\"scalingType\\\":\\\"CLUSTERS\\\",\\\"topHitsSize\\\":1,\\\"id\\\":\\\"6cc4541c-73ad-46"
            + "e0-b331-3a14ba5010f4\\\",\\\"type\\\":\\\"ES_SEARCH\\\",\\\"tooltipProperties\\\":[\\\"@FIELD_ADDRESS@\\\"],\\\"sortField\\\":\\\"\\\",\\\"s"
            + "ortOrder\\\":\\\"desc\\\",\\\"indexPatternRefName\\\":\\\"layer_1_source_index_pattern\\\"},\\\"id\\\":\\\"b0506a1c-5963-4d75-ae45-049d48ef4"
            + "5be\\\",\\\"label\\\":\\\"Adresse\\\",\\\"minZoom\\\":0,\\\"maxZoom\\\":24,\\\"alpha\\\":0.75,\\\"visible\\\":false,\\\"style\\\":{\\\"type\\"
            + "\":\\\"VECTOR\\\",\\\"properties\\\":{\\\"icon\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"value\\\":\\\"marker\\\"}},\\\"fillColo"
            + "r\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"color\\\":\\\"#54B399\\\"}},\\\"lineColor\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"optio"
            + "ns\\\":{\\\"color\\\":\\\"#41937c\\\"}},\\\"lineWidth\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"size\\\":1}},\\\"iconSize\\\":{\\"
            + "\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"size\\\":6}},\\\"iconOrientation\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"orient"
            + "ation\\\":0}},\\\"labelText\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"value\\\":\\\"\\\"}},\\\"labelColor\\\":{\\\"type\\\":\\\""
            + "STATIC\\\",\\\"options\\\":{\\\"color\\\":\\\"#000000\\\"}},\\\"labelSize\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"size\\\":14}"
            + "},\\\"labelBorderColor\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"color\\\":\\\"#FFFFFF\\\"}},\\\"symbolizeAs\\\":{\\\"options\\\""
            + ":{\\\"value\\\":\\\"circle\\\"}},\\\"labelBorderSize\\\":{\\\"options\\\":{\\\"size\\\":\\\"SMALL\\\"}}},\\\"isTimeAware\\\":true},\\\"type\\"
            + "\":\\\"BLENDED_VECTOR\\\",\\\"joins\\\":[]},{\\\"sourceDescriptor\\\":{\\\"type\\\":\\\"ES_GEO_GRID\\\",\\\"id\\\":\\\"2baa1738-6600-47b2-9c"
            + "59-0122444fe6eb\\\",\\\"geoField\\\":\\\"@FIELD@\\\",\\\"metrics\\\":[{\\\"type\\\":\\\"count\\\",\\\"label\\\":\\\"Nombre de demandes\\\"},"
            + "{\\\"type\\\":\\\"terms\\\",\\\"field\\\":\\\"@FIELD_ADDRESS_KEYWORD@\\\",\\\"label\\\":\\\"Top Adresse\\\"}],\\\"requestType\\\":\\\"point\\"
            + "\",\\\"resolution\\\":\\\"COARSE\\\",\\\"indexPatternRefName\\\":\\\"layer_2_source_index_pattern\\\"},\\\"style\\\":{\\\"type\\\":\\\"VECTO"
            + "R\\\",\\\"properties\\\":{\\\"icon\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"value\\\":\\\"marker\\\"}},\\\"fillColor\\\":{\\\"t"
            + "ype\\\":\\\"DYNAMIC\\\",\\\"options\\\":{\\\"color\\\":\\\"Blues\\\",\\\"colorCategory\\\":\\\"palette_0\\\",\\\"field\\\":{\\\"name\\\":\\\""
            + "doc_count\\\",\\\"origin\\\":\\\"source\\\"},\\\"fieldMetaOptions\\\":{\\\"isEnabled\\\":true,\\\"sigma\\\":3},\\\"type\\\":\\\"ORDINAL\\\"}"
            + "},\\\"lineColor\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"color\\\":\\\"#FFF\\\"}},\\\"lineWidth\\\":{\\\"type\\\":\\\"STATIC\\\""
            + ",\\\"options\\\":{\\\"size\\\":0}},\\\"iconSize\\\":{\\\"type\\\":\\\"DYNAMIC\\\",\\\"options\\\":{\\\"minSize\\\":7,\\\"maxSize\\\":32,\\\""
            + "field\\\":{\\\"name\\\":\\\"doc_count\\\",\\\"origin\\\":\\\"source\\\"},\\\"fieldMetaOptions\\\":{\\\"isEnabled\\\":true,\\\"sigma\\\":3}}}"
            + ",\\\"iconOrientation\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"orientation\\\":0}},\\\"labelText\\\":{\\\"type\\\":\\\"DYNAMIC\\"
            + "\",\\\"options\\\":{\\\"field\\\":{\\\"name\\\":\\\"doc_count\\\",\\\"origin\\\":\\\"source\\\"}}},\\\"labelColor\\\":{\\\"type\\\":\\\"STAT"
            + "IC\\\",\\\"options\\\":{\\\"color\\\":\\\"#000000\\\"}},\\\"labelSize\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"size\\\":14}},\\"
            + "\"labelBorderColor\\\":{\\\"type\\\":\\\"STATIC\\\",\\\"options\\\":{\\\"color\\\":\\\"#FFFFFF\\\"}},\\\"symbolizeAs\\\":{\\\"options\\\":{\\"
            + "\"value\\\":\\\"circle\\\"}},\\\"labelBorderSize\\\":{\\\"options\\\":{\\\"size\\\":\\\"SMALL\\\"}}},\\\"isTimeAware\\\":true},\\\"id\\\":\\"
            + "\"2f0bad2d-3e25-4ca1-ad97-c246b685ed9b\\\",\\\"label\\\":\\\"Nombre d'adresses\\\",\\\"minZoom\\\":0,\\\"maxZoom\\\":24,\\\"alpha\\\":0.75,\\"
            + "\"visible\\\":true,\\\"type\\\":\\\"VECTOR\\\",\\\"joins\\\":[]},{\\\"sourceDescriptor\\\":{\\\"type\\\":\\\"ES_GEO_GRID\\\",\\\"id\\\":\\\""
            + "15628a81-26e3-44ab-8a67-2066e63d70c8\\\",\\\"geoField\\\":\\\"@FIELD@\\\",\\\"metrics\\\":[{\\\"type\\\":\\\"count\\\",\\\"label\\\":\\\"Nom"
            + "bre de demande\\\"}],\\\"requestType\\\":\\\"heatmap\\\",\\\"resolution\\\":\\\"COARSE\\\",\\\"indexPatternRefName\\\":\\\"layer_3_source_in"
            + "dex_pattern\\\"},\\\"id\\\":\\\"6df9c480-2b22-433a-a77e-ec00157b93b1\\\",\\\"label\\\":\\\"Intensité de la demande\\\",\\\"minZoom\\\":0,\\\""
            + "maxZoom\\\":24,\\\"alpha\\\":0.75,\\\"visible\\\":false,\\\"style\\\":{\\\"type\\\":\\\"HEATMAP\\\",\\\"colorRampName\\\":\\\"theclassic\\\""
            + "},\\\"type\\\":\\\"HEATMAP\\\",\\\"joins\\\":[]}]\",\"mapStateJSON\":\"{\\\"zoom\\\":11.51,\\\"center\\\":{\\\"lon\\\":2.36938,\\\"lat\\\":4"
            + "8.85081},\\\"timeFilters\\\":{\\\"from\\\":\\\"now-3y\\\",\\\"to\\\":\\\"now\\\"},\\\"refreshConfig\\\":{\\\"isPaused\\\":true,\\\"interval\\"
            + "\":10000},\\\"query\\\":{\\\"query\\\":\\\"documentTypeName.keyword : formResponse\\\",\\\"language\\\":\\\"kuery\\\"},\\\"filters\\\":[],\\"
            + "\"settings\\\":{\\\"autoFitToDataBounds\\\":false,\\\"initialLocation\\\":\\\"LAST_SAVED_LOCATION\\\",\\\"fixedLocation\\\":{\\\"lat\\\":0,\\"
            + "\"lon\\\":0,\\\"zoom\\\":2},\\\"browserLocation\\\":{\\\"zoom\\\":2},\\\"maxZoom\\\":24,\\\"minZoom\\\":0,\\\"showSpatialFilters\\\":true,\\"
            + "\"spatialFiltersAlpa\\\":0.3,\\\"spatialFiltersFillColor\\\":\\\"#DA8B45\\\",\\\"spatialFiltersLineColor\\\":\\\"#DA8B45\\\"}}\",\"title\":\""
            + "@TITLE@\",\"uiStateJSON\":\"{\\\"isLayerTOCOpen\\\":true,\\\"openTOCDetails\\\":[]}\"},\"id\":\"@ID@\",\"migrationVersion\":{\"map\":\"7.10."
            + "0\"},\"references\":[{\"id\":\"@INDEX_PATTERN@\",\"name\":\"layer_1_source_index_pattern\",\"type\":\"index-pattern\"},{\"id\":\"@INDEX_PATT"
            + "ERN@\",\"name\":\"layer_2_source_index_pattern\",\"type\":\"index-pattern\"},{\"id\":\"@INDEX_PATTERN@\",\"name\":\"layer_3_source_index_pat"
            + "tern\",\"type\":\"index-pattern\"}],\"type\":\"map\",\"updated_at\":\"2021-02-09T10:51:18.667Z\",\"version\":\"WzM2NTQ2Nyw4XQ==\"}],\"versio"
            + "n\":\"1\"}";

	private VisualizationService( ){}

    /**
     * create a standard visualisation object to fill
     * 
     * @param visualization
     *            visualisation
     */
    public static JSONObject getVisualizationObject( String strTitle, String strIdVisualization, String strIdIndexPattern, String queryFilter )
    {
        JSONObject visualizationJSON = new JSONObject( );
        JSONObject searchSourceJSON = new JSONObject( );
        searchSourceJSON.put( "searchSourceJSON", "{\\\"query\\\":{\\\"query\\\":\\\"" + queryFilter
                + "\\\",\\\"language\\\":\\\"kuery\\\"},\\\"filter\\\":[],\\\"indexRefName\\\":\\\"kibanaSavedObjectMeta.searchSourceJSON.index\\\"}" );
        JSONObject migrationVersion = new JSONObject( );
        migrationVersion.put( "visualization", "7.8.0" );
        JSONObject reference = new JSONObject( );
        reference.put( "id", strIdIndexPattern );
        reference.put( "name", "kibanaSavedObjectMeta.searchSourceJSON.index" );
        reference.put( "type", "index-pattern" );
        JSONArray references = new JSONArray( );
        references.put( reference );
        JSONObject attributes = new JSONObject( );
        attributes.put( "title", strTitle.replace( ".keyword", "" ) );
        attributes.put( "description", "" );
        attributes.put( "version", "1" );
        attributes.put( "kibanaSavedObjectMeta", searchSourceJSON );
        attributes.put( "uiStateJSON", "" );
        visualizationJSON.put( "attributes", attributes );
        visualizationJSON.put( "id", strIdVisualization );
        visualizationJSON.put( "migrationVersion", migrationVersion );
        visualizationJSON.put( "references", references );
        visualizationJSON.put( "type", "visualization" );
        visualizationJSON.put( "updated_at", "2020-10-02T20:04:58.470Z" );
        visualizationJSON.put( "version", "Wzc4OTUsN10=" );
        return visualizationJSON;
    }

    /**
     * create datatable with top values of a field
     * 
     * @param visualization
     *            visualisation
     */
    public static void createDataTableTopValueVisualization( String strTitle, String strFieldName, String strIdVisualization, String strIdIndexPattern,
            String queryFilter )
    {
        SavedObjectService.postImport( buildDataTableTopValueBody( strTitle, strFieldName, strIdVisualization, strIdIndexPattern, queryFilter ) );
    }

    /**
     * Body of the import request of the data table of the top values of a field
     *
     * @param strTitle
     *            the title of the question
     * @param strFieldName
     *            the indexed field
     * @param strIdVisualization
     *            the id of the visualization
     * @param strIdIndexPattern
     *            the index pattern
     * @param queryFilter
     *            the query of the visualization
     * @return the body sent to Kibana
     */
    static String buildDataTableTopValueBody( String strTitle, String strFieldName, String strIdVisualization, String strIdIndexPattern,
            String queryFilter )
    {
        Map<String, String> mapValues = Map.of( PLACEHOLDER_TITLE, strTitle, PLACEHOLDER_FIELD, strFieldName );
        JSONObject visState = (JSONObject) fill( new JSONObject( TEMPLATE_DATA_TABLE_STATE ), mapValues );

        JSONObject query = new JSONObject( );
        query.put( "query", queryFilter );
        query.put( "language", "kuery" );
        JSONObject searchSource = new JSONObject( );
        searchSource.put( "query", query );
        searchSource.put( "filter", new JSONArray( ) );
        searchSource.put( "indexRefName", "kibanaSavedObjectMeta.searchSourceJSON.index" );
        JSONObject kibanaSavedObjectMeta = new JSONObject( );
        kibanaSavedObjectMeta.put( "searchSourceJSON", searchSource.toString( ) );

        JSONObject attributes = new JSONObject( );
        attributes.put( "title", strTitle.replace( ".keyword", "" ) );
        attributes.put( "description", "" );
        attributes.put( "version", "1" );
        attributes.put( "kibanaSavedObjectMeta", kibanaSavedObjectMeta );
        attributes.put( "uiStateJSON", "" );
        attributes.put( "visState", visState.toString( ) );
        JSONObject migrationVersion = new JSONObject( );
        migrationVersion.put( "visualization", "7.8.0" );
        JSONObject reference = new JSONObject( );
        reference.put( "id", strIdIndexPattern );
        reference.put( "name", "kibanaSavedObjectMeta.searchSourceJSON.index" );
        reference.put( "type", "index-pattern" );
        JSONObject dataTable = new JSONObject( );
        dataTable.put( "attributes", attributes );
        dataTable.put( "id", strIdVisualization );
        dataTable.put( "migrationVersion", migrationVersion );
        dataTable.put( "references", new JSONArray( ).put( reference ) );
        dataTable.put( "type", "visualization" );
        dataTable.put( "updated_at", "2020-10-02T20:04:58.470Z" );
        dataTable.put( "version", "Wzc4OTUsN10=" );

        return SavedObjectService.importRequestBody( dataTable );
    }

    /**
     * create donut lens visualization
     * 
     * @param visualization
     *            visualisation
     */
    public static void createDonutLensVisualization( String strTitle, String strFieldName, String strIdVisualization, String strIdIndexPattern,
            String queryFilter )
    {
        SavedObjectService.postImport( SavedObjectService.importRequestBody( buildDonutLensVisualization( strTitle, strFieldName, strIdVisualization,
                strIdIndexPattern, queryFilter ) ) );
    }

    /**
     * Builds the donut lens visualization of a choice question
     *
     * @param strTitle
     *            the title of the question
     * @param strFieldName
     *            the indexed field
     * @param strIdVisualization
     *            the id of the visualization
     * @param strIdIndexPattern
     *            the index pattern
     * @param queryFilter
     *            the query of the visualization
     * @return the saved object of the visualization
     */
    static JSONObject buildDonutLensVisualization( String strTitle, String strFieldName, String strIdVisualization, String strIdIndexPattern,
            String queryFilter )
    {
        String strGroupId = UUID.randomUUID( ).toString( );
        String strLayerId = UUID.randomUUID( ).toString( );
        String strColumnId = UUID.randomUUID( ).toString( );
        // the texts written in the JSON source below are escaped: a quote or a backslash of a question title broke the parsing
        strTitle = jsonText( strTitle );
        strFieldName = jsonText( strFieldName );
        queryFilter = jsonText( queryFilter );
        strIdIndexPattern = jsonText( strIdIndexPattern );
        String strDonutObj = "{\"attributes\":{\"description\":\"\",\"state\":{\"datasourceStates\":{\"indexpattern\":{\"layers\":{\"" + strLayerId
                + "\":{\"columnOrder\":[\"" + strGroupId + "\",\"" + strColumnId + "\"],\"columns\":{\"" + strGroupId
                + "\":{\"dataType\":\"string\",\"isBucketed\":true,\"label\":\"" + strTitle
                + "\",\"operationType\":\"terms\",\"params\":{\"orderBy\":{\"columnId\":\"" + strColumnId
                + "\",\"type\":\"column\"},\"orderDirection\":\"desc\",\"size\":50},\"scale\":\"ordinal\",\"sourceField\":\"" + strFieldName + "\"},\""
                + strColumnId
                + "\":{\"dataType\":\"number\",\"isBucketed\":false,\"label\":\"Count of records\",\"operationType\":\"count\",\"scale\":\"ratio\",\"sourceField\":\"Records\"}}}}}},\"filters\":[],\"query\":{\"language\":\"kuery\",\"query\":\""
                + queryFilter + "\"},\"visualization\":{\"layers\":[{\"categoryDisplay\":\"default\",\"groups\":[\"" + strGroupId + "\"],\"layerId\":\""
                + strLayerId + "\",\"legendDisplay\":\"show\",\"legendPosition\":\"right\",\"metric\":\"" + strColumnId
                + "\",\"nestedLegend\":false,\"numberDisplay\":\"percent\"}],\"shape\":\"donut\"}},\"title\":\"" + strTitle
                + "\",\"visualizationType\":\"lnsPie\"},\"id\":\"" + strIdVisualization
                + "\",\"migrationVersion\":{\"lens\":\"7.10.0\"},\"references\":[{\"id\":\"" + strIdIndexPattern
                + "\",\"name\":\"indexpattern-datasource-current-indexpattern\",\"type\":\"index-pattern\"},{\"id\":\"" + strIdIndexPattern
                + "\",\"name\":\"indexpattern-datasource-layer-" + strLayerId
                + "\",\"type\":\"index-pattern\"}],\"type\":\"lens\",\"updated_at\":\"2020-12-27T09:57:38.881Z\",\"version\":\"WzQ3Mzk2LDRd\"}";
        return new JSONObject( strDonutObj );
    }

    /**
     * Escapes a text for a JSON string literal, without the enclosing quotes
     *
     * @param strText
     *            the text
     * @return the escaped text
     */
    private static String jsonText( String strText )
    {
        String strQuoted = JSONObject.quote( strText );
        return strQuoted.substring( 1, strQuoted.length( ) - 1 );
    }

    /**
     * create map visualization
     * 
     * @param visualization
     *            visualisation
     */
    public static void createMapVisualization( String strTitle, String strFieldName, String strIdVisualization, String strIdIndexPattern, String queryFilter )
    {
        SavedObjectService.postImport( buildMapBody( strTitle, strFieldName, strIdVisualization, strIdIndexPattern, queryFilter ) );
    }

    /**
     * Body of the import request of the map of a geolocation question
     *
     * @param strTitle
     *            the title of the question
     * @param strFieldName
     *            the indexed geopoint field
     * @param strIdVisualization
     *            the id of the visualization
     * @param strIdIndexPattern
     *            the index pattern
     * @param queryFilter
     *            the query of the visualization
     * @return the body sent to Kibana
     */
    static String buildMapBody( String strTitle, String strFieldName, String strIdVisualization, String strIdIndexPattern, String queryFilter )
    {
        Map<String, String> mapValues = Map.of( PLACEHOLDER_TITLE, strTitle, PLACEHOLDER_FIELD, strFieldName, PLACEHOLDER_FIELD_ADDRESS,
                strFieldName.replace( "elastic.geopoint", "address" ), PLACEHOLDER_FIELD_ADDRESS_KEYWORD,
                strFieldName.replace( "elastic.geopoint", "address.keyword" ), PLACEHOLDER_ID, strIdVisualization, PLACEHOLDER_INDEX_PATTERN,
                strIdIndexPattern );

        return fill( new JSONObject( TEMPLATE_MAP ), mapValues ).toString( );
    }

    /**
     * Writes the values in a JSON template with the JSON library: every string of the template gets its placeholders replaced, and a string
     * holding JSON itself (visState, layerListJSON...) is read, filled and written back, so a quote or a backslash of a question title stays
     * a character of the text
     *
     * @param template
     *            a JSONObject, a JSONArray or a value of the template
     * @param mapValues
     *            the values by placeholder
     * @return the filled value
     */
    private static Object fill( Object template, Map<String, String> mapValues )
    {
        if ( template instanceof JSONObject )
        {
            JSONObject object = (JSONObject) template;
            for ( String strKey : object.keySet( ) )
            {
                object.put( strKey, fill( object.get( strKey ), mapValues ) );
            }
            return object;
        }
        if ( template instanceof JSONArray )
        {
            JSONArray array = (JSONArray) template;
            for ( int i = 0; i < array.length( ); i++ )
            {
                array.put( i, fill( array.get( i ), mapValues ) );
            }
            return array;
        }
        if ( template instanceof String )
        {
            String strValue = (String) template;
            if ( strValue.startsWith( "{" ) )
            {
                return fill( new JSONObject( strValue ), mapValues ).toString( );
            }
            if ( strValue.startsWith( "[" ) )
            {
                return fill( new JSONArray( strValue ), mapValues ).toString( );
            }
            for ( Map.Entry<String, String> value : mapValues.entrySet( ) )
            {
                strValue = strValue.replace( value.getKey( ), value.getValue( ) );
            }
            return strValue;
        }
        return template;
    }
}
