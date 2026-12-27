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

import fr.paris.lutece.plugins.elasticdata.business.DataSource;
import fr.paris.lutece.plugins.elasticdata.service.DataSourceService;
import fr.paris.lutece.plugins.kibana.business.Dashboard;
import fr.paris.lutece.plugins.kibana.business.Gird;
import fr.paris.lutece.plugins.libraryelastic.util.Elastic;
import fr.paris.lutece.plugins.libraryelastic.util.ElasticClientException;
import fr.paris.lutece.portal.service.util.AppPropertiesService;
import fr.paris.lutece.portal.service.util.RepeatedErrorLog;
import fr.paris.lutece.util.ReferenceItem;
import fr.paris.lutece.util.ReferenceList;
import fr.paris.lutece.util.httpaccess.HttpAccess;
import fr.paris.lutece.util.httpaccess.HttpAccessException;
import fr.paris.lutece.util.signrequest.BasicAuthorizationAuthenticator;
import fr.paris.lutece.util.signrequest.RequestAuthenticator;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class SavedObjectService
{
    private static final Logger LOGGER = LogManager.getLogger( );
    private static final RepeatedErrorLog SEARCH_ERRORS = new RepeatedErrorLog( LOGGER );
    private static final String KEY_SEARCH = "kibana.search";
    private static final String PROPERTY_KIBANA_SERVER_URL = "kibana.url";
    private static final String DEFAULT_KIBANA_URL = "http://localhost:5601";
    private static final String KIBANA_SERVER_URL = AppPropertiesService.getProperty( PROPERTY_KIBANA_SERVER_URL, DEFAULT_KIBANA_URL );
    private static final String PROPERTY_KIBANA_SERVER_SPACE_ID = "kibana.space.id";
    private static final String PROPERTY_KIBANA_SERVER_LOGIN = "kibana.admin.login";
    private static final String PROPERTY_KIBANA_SERVER_PWD = "kibana.admin.pwd";
    private static final String PROPERTY_KIBANA_SERVER_USER_LOGIN = "kibana.user.login";
    private static final String PROPERTY_KIBANA_SERVER_USER_PWD = "kibana.user.pwd";
    private static final String KIBANA_SERVER_SPACE_ID = AppPropertiesService.getProperty( PROPERTY_KIBANA_SERVER_SPACE_ID );
    private static final String KIBANA_SERVER_LOGIN = AppPropertiesService.getProperty( PROPERTY_KIBANA_SERVER_LOGIN );
    private static final String KIBANA_SERVER_PWD = AppPropertiesService.getProperty( PROPERTY_KIBANA_SERVER_PWD );
    private static final String KIBANA_SERVER_USER_LOGIN = AppPropertiesService.getProperty( PROPERTY_KIBANA_SERVER_USER_LOGIN );
    private static final String KIBANA_SERVER_USER_PWD = AppPropertiesService.getProperty( PROPERTY_KIBANA_SERVER_USER_PWD );
    private static final String KIBANA_SERVER_REFRESH_INDEX_PATTERN_NAME = "/api/index_patterns/_fields_for_wildcard?pattern=";
    private static final String KIBANA_SERVER_REFRESH_INDEX_PATTERN_PARAMETERS = "&meta_fields=_source&meta_fields=_id&meta_fields=_type&meta_fields=_index&meta_fields=_score";
    private static final String KIBANA_SERVER_INDEX_API_URL = "/api/saved_objects/index-pattern/";
    private static final String KIBANA_SERVER_DASHBOARD_OBJECT_API_URL = "/api/saved_objects/dashboard/";
    private static final String KIBANA_SERVER_SECURITY_USER_API_URL = "/internal/security/users/";
    private static final String KIBANA_SERVER_SECURITY_ROLE_API_URL = "/api/security/role/";
    private static final String KIBANA_SERVER_SPACE_API_URL = "/api/spaces/space";
    private static RequestAuthenticator _authenticator = new BasicAuthorizationAuthenticator( KIBANA_SERVER_LOGIN, KIBANA_SERVER_PWD );

    /** Package constructor */
    SavedObjectService( )
    {
    }

    /**
     * Get dashboard
     * 
     * @param strIdDashboard
     *            The dashboard id
     */
    public static JSONObject getDashboard( String strIdDashboard )
    {
        HttpAccess httpAccess = new HttpAccess( );
        // header
        Map<String, String> headers = new HashMap<>( );
        headers.put( "kbn-xsrf", "true" );
        String strFieldsJSON;
        try
        {
            strFieldsJSON = httpAccess.doGet( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + KIBANA_SERVER_DASHBOARD_OBJECT_API_URL + strIdDashboard,
                    _authenticator, null, headers );
            KibanaCallLog.answered( "readDashboard" );
            return parseSavedObject( strFieldsJSON );
        }
        catch( HttpAccessException e )
        {
            if ( KibanaCallLog.isNotFound( e ) )
            {
                KibanaCallLog.answered( "readDashboard" );
                LOGGER.debug( "Kibana does not know the object asked by the operation 'readDashboard'" );
            }
            else
            {
                KibanaCallLog.failed( "readDashboard", e );
            }

            return null;
        }
    }

    /**
     * Reads the answer of Kibana to the request of a saved object
     *
     * @param strJSON
     *            the answer of Kibana
     * @return the saved object, or null when Kibana answered an error (statusCode)
     */
    static JSONObject parseSavedObject( String strJSON )
    {
        JSONObject jsonResult = new JSONObject( strJSON );
        // an existing saved object has no statusCode: JSONObject.get would throw on the missing key
        return jsonResult.has( "statusCode" ) ? null : jsonResult;
    }

    public static void initEnvironnement( )
    {

        Collection<DataSource> listDataSource = DataSourceService.getDataSources( );
        List<String> listTargetIndexName = new ArrayList<String>( );
        for ( DataSource dataSource : listDataSource )
        {
            listTargetIndexName.add( dataSource.getTargetIndexName( ) );
        }

        if ( DashboardService.getInstance( ).isKibanaServerSpaceAutoCreate( ) && !isExistSpace( KIBANA_SERVER_SPACE_ID ) )
        {
            createSpace( KIBANA_SERVER_SPACE_ID );
            if ( DashboardService.getInstance( ).isKibanaServerIndexPatternAutoCreate( ) )
            {
                for ( String targetIndexName : listTargetIndexName )
                {
                    createIndexPattern( targetIndexName );
                }
            }
            if ( DashboardService.getInstance( ).isKibanaServerUserAutoCreate( ) )
            {
                createReadOnlyUser( KIBANA_SERVER_USER_LOGIN, KIBANA_SERVER_USER_PWD, listTargetIndexName );
            }
        }
    }

    /**
     * create kibana index pattern
     * 
     * @param strIdIndexPattern
     *            The index pattern id
     */
    public static void createIndexPattern( String strIdIndexPattern )
    {
        HttpAccess httpAccess = new HttpAccess( );
        try
        {
            // header
            Map<String, String> headers = new HashMap<>( );
            headers.put( "kbn-xsrf", "true" );
            JSONObject attributes = new JSONObject( );
            attributes.put( "title", strIdIndexPattern );
            JSONObject obj = new JSONObject( );
            obj.put( "attributes", attributes );
            httpAccess.doPostJSON( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + KIBANA_SERVER_INDEX_API_URL + strIdIndexPattern, obj.toString( ),
                    _authenticator, null, headers, null );
            KibanaCallLog.answered( "createIndexPattern" );
        }
        catch( HttpAccessException ex )
        {
            KibanaCallLog.failed( "createIndexPattern", ex );
        }
    }

    /**
     * Is space exist
     * 
     * @param strSpaceId
     *            The index pattern id
     */
    public static boolean isExistSpace( String strSpaceId )
    {
        HttpAccess httpAccess = new HttpAccess( );
        try
        {
            // header
            Map<String, String> headers = new HashMap<>( );
            headers.put( "kbn-xsrf", "true" );
            String strResult = httpAccess.doGet( KIBANA_SERVER_URL + KIBANA_SERVER_SPACE_API_URL + "/" + strSpaceId, _authenticator, null, headers, null );
            KibanaCallLog.answered( "readSpace" );
            JSONObject jsonResult = new JSONObject( strResult );
            if ( jsonResult.has( "statusCode" ) )
            {
                return false;
            }
            return true;
        }
        catch( HttpAccessException ex )
        {
            if ( KibanaCallLog.isNotFound( ex ) )
            {
                KibanaCallLog.answered( "readSpace" );
                LOGGER.debug( "Kibana does not know the object asked by the operation 'readSpace'" );
            }
            else
            {
                KibanaCallLog.failed( "readSpace", ex );
            }
        }

        return false;
    }

    /**
     * create space index pattern
     * 
     * @param strSpaceId
     *            The index pattern id
     */
    public static void createSpace( String strSpaceId )
    {
        HttpAccess httpAccess = new HttpAccess( );
        try
        {
            // header
            Map<String, String> headers = new HashMap<>( );
            headers.put( "kbn-xsrf", "true" );
            JSONObject obj = new JSONObject( );
            obj.put( "id", strSpaceId );
            obj.put( "name", strSpaceId );
            httpAccess.doPostJSON( KIBANA_SERVER_URL + KIBANA_SERVER_SPACE_API_URL, obj.toString( ), _authenticator, null, headers, null );
            KibanaCallLog.answered( "createSpace" );
        }
        catch( HttpAccessException ex )
        {
            KibanaCallLog.failed( "createSpace", ex );
        }
    }

    /**
     * create read only user
     * 
     * @param strSpaceId
     *            The index pattern id
     */
    public static void createReadOnlyUser( String strLogin, String strPassword, List<String> listTargetIndexName )
    {
        String indicesNames = listTargetIndexName.stream( ).map( n -> String.valueOf( n ) ).collect( Collectors.joining( "\",\"", "\"", "\"" ) );
        HttpAccess httpAccess = new HttpAccess( );
        try
        {
            Map<String, String> headers = new HashMap<>( );
            headers.put( "kbn-xsrf", "true" );
            String strRoleName = KIBANA_SERVER_SPACE_ID + "_dashboard";

            String strRoleObj = "{\"elasticsearch\":{\"cluster\":[],\"indices\":[{\"names\":[" + indicesNames
                    + "],\"privileges\":[\"read\"],\"allow_restricted_indices\":false}],\"run_as\":[]},\"kibana\":[{\"base\":[],\"feature\":{\"dashboard\":[\"read\"]},\"spaces\":[\""
                    + KIBANA_SERVER_SPACE_ID + "\"]}]}";

            httpAccess.doPutJSON( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + KIBANA_SERVER_SECURITY_ROLE_API_URL + strRoleName, strRoleObj,
                    _authenticator, null, headers, null );

            JSONObject obj = new JSONObject( );
            obj.put( "username", strLogin );
            obj.put( "password", strPassword );
            obj.put( "full_name", strLogin );

            JSONArray roles = new JSONArray( );
            roles.put( KIBANA_SERVER_SPACE_ID + "_dashboard" );
            obj.put( "roles", roles );

            String strObj = removeUnusedBackSlash( obj.toString( ) );

            httpAccess.doPostJSON( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + KIBANA_SERVER_SECURITY_USER_API_URL + strLogin, strObj, _authenticator,
                    null, headers, null );
            KibanaCallLog.answered( "createReadOnlyUser" );
        }
        catch( HttpAccessException ex )
        {
            KibanaCallLog.failed( "createReadOnlyUser", ex );
        }

    }

    /**
     * Refresh kibana index pattern
     * 
     * @param strIdIndexPattern
     *            The index pattern id
     */
    public static void doRefreshKibanaIndexPattern( String strIdIndexPattern )
    {
        HttpAccess httpAccess = new HttpAccess( );
        try
        {
            // header
            Map<String, String> headers = new HashMap<>( );
            headers.put( "kbn-xsrf", "true" );
            // get current index of elk
            String strFieldsJSON = httpAccess.doGet(
                    KIBANA_SERVER_URL + KIBANA_SERVER_REFRESH_INDEX_PATTERN_NAME + strIdIndexPattern + KIBANA_SERVER_REFRESH_INDEX_PATTERN_PARAMETERS,
                    _authenticator, null, headers );
            // get fields attributes
            JSONObject obj = new JSONObject( strFieldsJSON );
            Object objFields = obj.get( "fields" );
            String strFields = objFields.toString( );
            // build json to fit to kibana api
            JSONObject updateFieldsJSON = new JSONObject( );
            updateFieldsJSON.put( "title", strIdIndexPattern );
            updateFieldsJSON.put( "fields", escape( strFields ) );
            updateFieldsJSON.put( "timeFieldName", "timestamp" );
            JSONObject updateAttributeJSON = new JSONObject( );
            updateAttributeJSON.put( "attributes", updateFieldsJSON );
            String strAttributes = updateAttributeJSON.toString( );
            strAttributes = removeUnusedBackSlash( strAttributes );
            httpAccess.doPutJSON( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + KIBANA_SERVER_INDEX_API_URL + strIdIndexPattern, strAttributes,
                    _authenticator, null, headers, null );
            KibanaCallLog.answered( "refreshIndexPattern" );
        }
        catch( HttpAccessException ex )
        {
            KibanaCallLog.failed( "refreshIndexPattern", ex );
        }
    }

    /**
     * create a kibana object
     * 
     * @param object
     *            The json object
     */
    public static void create( JSONObject object )
    {
        doPostSavedObject( object );
    }

    /**
     * create a kibana object from string
     * 
     * @param strObject
     *            The string object
     */
    public static void createFromString( String strObject )
    {
        doPostSavedStringObject( strObject );
    }

    /**
     * delete a dashboard
     * 
     * @param strIdDashboard
     *            The dashboard id
     */
    public static void deleteDashboard( String strIdDashboard )
    {
        JSONObject dashboard = getDashboard( strIdDashboard );
        if ( dashboard != null )
        {
            JSONArray references = dashboard.getJSONArray( "references" );
            for ( int i = 0; i < references.length( ); i++ )
            {
                JSONObject ref = references.getJSONObject( i );
                String idVisualization = ref.getString( "id" );
                String typeVisualization = ref.getString( "type" );
                doDeleteSavedObject( typeVisualization, idVisualization );
            }
            doDeleteSavedObject( "dashboard", strIdDashboard );
        }
    }

    /**
     * Create a dashboard
     * 
     * @param strIdDashboard
     *            the id of dashboard
     * @param strTitleDashboard
     *            the title of dashboard
     * @param strIdIndexPattern
     *            the index pattern id
     * @param jsonArrayReference
     *            the reference array
     * @param jsonArraypanelsJSON
     *            the panels array
     * 
     */
    public static void createDashboard( String strIdDashboard, String strTitleDashboard, String strIdIndexPattern, JSONArray jsonArrayReference,
            JSONArray jsonArraypanelsJSON, DataSource dataSource )
    {
        JSONObject searchSourceJSON = new JSONObject( );
        searchSourceJSON.put( "searchSourceJSON", "{\\\"query\":{\\\"query\\\":\\\"\\\",\\\"language\\\":\\\"lucene\\\"},\\\"filter\\\":[]}" );
        JSONObject attributes = new JSONObject( );
        attributes.put( "title", strTitleDashboard );
        attributes.put( "hits", 0 );
        attributes.put( "version", "1" );
        attributes.put( "kibanaSavedObjectMeta", searchSourceJSON );
        attributes.put( "panelsJSON", escape( jsonArraypanelsJSON.toString( ) ) );
        attributes.put( "optionsJSON", "{\\\"useMargins\\\":true,\\\"hidePanelTitles\\\":false}" );
        JSONObject migrationVersion = new JSONObject( );
        migrationVersion.put( "dashboard", "7.3.0" );
        JSONObject dashboard = new JSONObject( );
        dashboard.put( "id", strIdDashboard );
        dashboard.put( "type", "dashboard" );
        dashboard.put( "updated_at", "2018-09-07T18:41:05.887Z" );
        dashboard.put( "version", "1" );
        dashboard.put( "timeFrom", "now-30d" );
        dashboard.put( "timeTo", "now" );
        dashboard.put( "timeRestore", true );
        dashboard.put( "attributes", attributes );
        dashboard.put( "migrationVersion", migrationVersion );
        dashboard.put( "references", jsonArrayReference );
        doPostSavedObject( dashboard );
        Dashboard dashboardItem = new Dashboard( );
        dashboardItem.setIdDataSource( dataSource.getId( ) );
        dashboardItem.setIdKibanaDashboard( strIdDashboard );
        dashboardItem.setTitle( strTitleDashboard );
        DashboardService.getInstance( ).createDashboard( dashboardItem );
    }

    /**
     * Create a dashboard visualization panel object
     * 
     * @param panelId
     *            The panel id
     * @param gird
     *            The gird of the visualization
     * @return PanelJSON object
     */
    public static JSONObject createPanelJson( String panelId, Gird gird )
    {
        JSONObject createPanelJson = new JSONObject( );
        JSONObject gridData = new JSONObject( );
        String paneIndex = UUID.randomUUID( ).toString( );
        gridData.put( "w", gird.getW( ) );
        gridData.put( "h", gird.getH( ) );
        gridData.put( "x", gird.getX( ) );
        gridData.put( "y", gird.getY( ) );
        gridData.put( "i", paneIndex );
        createPanelJson.put( "gridData", gridData );
        createPanelJson.put( "embeddableConfig", new JSONObject( ) );
        createPanelJson.put( "version", "7.9.1" );
        createPanelJson.put( "panelIndex", paneIndex );
        createPanelJson.put( "panelRefName", panelId );
        return createPanelJson;
    }

    /**
     * Post a saved object
     * 
     * @param savedObject
     *            Object to save
     */
    private static final void doDeleteSavedObject( String strType, String strIdObject )
    {
        Map<String, String> headers = new HashMap<>( );
        headers.put( "kbn-xsrf", "true" );
        HttpAccess httpAccess = new HttpAccess( );
        try
        {
            httpAccess.doDelete( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + "/api/saved_objects/" + strType + "/" + strIdObject, _authenticator, null,
                    headers, null );
            KibanaCallLog.answered( "deleteSavedObject" );
        }
        catch( HttpAccessException ex )
        {
            if ( KibanaCallLog.isNotFound( ex ) )
            {
                KibanaCallLog.answered( "deleteSavedObject" );
                LOGGER.debug( "Kibana does not know the object asked by the operation 'deleteSavedObject'" );
            }
            else
            {
                KibanaCallLog.failed( "deleteSavedObject", ex );
            }
        }
    }

    /**
     * Get index pattern fields mapping
     * 
     * @param strIdIndexPattern
     *            index pattern id
     * @return a reference list of fields mapping
     */
    private static ReferenceList getIndexPatternFieldsMapping( String strIdIndexPattern )
    {
        HttpAccess httpAccess = new HttpAccess( );
        ReferenceList fieldList = new ReferenceList( );
        try
        {
            // header
            Map<String, String> headers = new HashMap<>( );
            headers.put( "kbn-xsrf", "true" );
            // get current index of elk
            String strFieldsJSON = httpAccess.doGet( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + KIBANA_SERVER_REFRESH_INDEX_PATTERN_NAME
                    + strIdIndexPattern + KIBANA_SERVER_REFRESH_INDEX_PATTERN_PARAMETERS, _authenticator, null, headers );
            KibanaCallLog.answered( "readIndexPatternFields" );
            // get fields attributes
            JSONObject obj = new JSONObject( strFieldsJSON );
            JSONArray fields = obj.getJSONArray("fields");
            for ( int n = 0; n < fields.length( ); n++ )
            {
                JSONObject object = fields.getJSONObject( n );
                ReferenceItem fieldItem = new ReferenceItem( );
                String fieldName = object.getString( "name" );
                String fieldType = object.getString( "type" );
                fieldItem.setName( fieldName );
                fieldItem.setCode( fieldType );
                fieldList.add( fieldItem );
            }
        }
        catch( HttpAccessException ex )
        {
            KibanaCallLog.failed( "readIndexPatternFields", ex );
        }
        return fieldList;
    }

    /**
     * Get parent list of elk documents
     * 
     * @param strIndexId
     *            The index id
     * @return a reference list of parents
     */
    public static ReferenceList getParentList( String strIndexId )
    {
        ReferenceList parentList = new ReferenceList( );
        String bodyJSON = "{\"size\":0,\"aggs\":{\"langs\":{\"composite\":{\"sources\":[{\"parentName\":{\"terms\":{\"field\":\"parentName.keyword\"}}},{\"parentId\":{\"terms\":{\"field\":\"parentId.keyword\"}}}]}}}}";
        Elastic elastic = DataSourceService.getElastic( );
        try
        {
            String response = elastic.search( strIndexId, bodyJSON.replaceAll( "/\\/", "" ) );
            SEARCH_ERRORS.end( KEY_SEARCH );
            JSONObject obj = new JSONObject( response );
            JSONObject aggr = obj.getJSONObject("aggregations");
            JSONObject langs = aggr.getJSONObject("langs");
            JSONArray values = langs.getJSONArray("buckets");
            for ( int i = 0; i < values.length( ); i++ )
            {
                JSONObject value = new JSONObject( values.get( i ) );
                JSONObject key = new JSONObject( value.get( "key" ) );
                parentList.addItem( key.getString( "parentId" ).toString( ), key.get( "parentName" ).toString( ) );
            }
        }
        catch( ElasticClientException e )
        {
            SEARCH_ERRORS.errorWithoutException( KEY_SEARCH, "The search of the values of the dashboards in Elasticsearch failed ("
                    + RepeatedErrorLog.describe( e ) + ") : their list is empty.", e );
        }
        return parentList;
    }

    /**
     * Get distinct values of a field
     * 
     * @param strIndexId
     *            The index id
     * @param strFieldName
     *            the field name
     * @param nMaxSize
     *            the max size
     * @return a list of values
     */
    public static List<String> getFieldDistinctValues( String strIndexId, String strFieldName, int nMaxSize )
    {
        List<String> distinctValuesList = new ArrayList<>( );
        String bodyJSON = "{\"size\":0,\"aggs\":{\"langs\":{\"terms\":{\"field\":\"" + strFieldName + "\",\"size\":" + nMaxSize + "}}}}";
        Elastic elastic = DataSourceService.getElastic( );
        try
        {
            String response = elastic.search( strIndexId, bodyJSON.replaceAll( "/\\/", "" ) );
            SEARCH_ERRORS.end( KEY_SEARCH );
            JSONObject obj = new JSONObject( response );
            JSONObject aggr = obj.getJSONObject("aggregations");
            JSONObject langs = aggr.getJSONObject("langs");
            JSONArray values = langs.getJSONArray("buckets");
            for ( int i = 0; i < values.length( ); i++ )
            {
                String value = values.get( i ).toString( );
                distinctValuesList.add( value );
            }
        }
        catch( ElasticClientException e )
        {
            SEARCH_ERRORS.errorWithoutException( KEY_SEARCH, "The search of the values of the dashboards in Elasticsearch failed ("
                    + RepeatedErrorLog.describe( e ) + ") : their list is empty.", e );
        }
        return distinctValuesList;
    }

    /**
     * Remove backslash
     * 
     * @param jsString
     *            string to clean
     * @return string without multiple backslash
     */
    public static String removeUnusedBackSlash( String jsString )
    {
        jsString = jsString.replace( "\\\\\\\"", "\\\"" );
        return jsString;
    }

    /**
     * escape json string
     * 
     * @param jsString
     *            string to escape
     * @return string escaped
     */
    public static String escape( String jsString )
    {
        jsString = jsString.replace( "\\", "\\\\" );
        jsString = jsString.replace( "\"", "\\\"" );
        jsString = jsString.replace( "\b", "\\b" );
        jsString = jsString.replace( "\f", "\\f" );
        jsString = jsString.replace( "\n", "\\n" );
        jsString = jsString.replace( "\r", "\\r" );
        jsString = jsString.replace( "\t", "\\t" );
        jsString = jsString.replace( "/", "\\/" );
        return jsString;
    }

    /**
     * Post object
     * 
     * @param savedObject
     *            Object to save
     */
    private static final void doPost( JSONObject savedObject, String apiUrl )
    {
        HttpAccess httpAccess = new HttpAccess( );
        Map<String, String> headers = new HashMap<>( );
        headers.put( "kbn-xsrf", "true" );
        String strObject = savedObject.toString( );
        strObject = removeUnusedBackSlash( strObject );
        try
        {
            httpAccess.doPostJSON( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + apiUrl, strObject, _authenticator, null, headers, null );
            KibanaCallLog.answered( "post" );
        }
        catch( HttpAccessException ex )
        {
            KibanaCallLog.failed( "post", ex );
        }
    }

    /**
     * Post a saved object
     * 
     * @param savedObject
     *            Object to save
     */
    private static final void doPostSavedObject( JSONObject savedObject )
    {
        postImport( importBody( savedObject ) );
    }

    /**
     * Body of the import request of a saved object
     *
     * @param savedObject
     *            the saved object
     * @return the body sent to Kibana
     */
    static String importBody( JSONObject savedObject )
    {
        JSONObject objCreate = new JSONObject( );
        JSONArray jsonArray = new JSONArray( );
        jsonArray.put( savedObject );
        objCreate.put( "objects", jsonArray );
        objCreate.put( "version", "1" );
        return removeUnusedBackSlash( objCreate.toString( ) );
    }

    /**
     * Body of the import request of a saved object built with the JSON library (nested JSON strings written with JSONObject.toString), sent
     * as serialized: no backslash removal
     *
     * @param savedObject
     *            the saved object
     * @return the body sent to Kibana
     */
    static String importRequestBody( JSONObject savedObject )
    {
        JSONObject objCreate = new JSONObject( );
        objCreate.put( "objects", new JSONArray( ).put( savedObject ) );
        objCreate.put( "version", "1" );
        return objCreate.toString( );
    }

    /**
     * Posts a body to the dashboard import API of Kibana, as is
     *
     * @param strBody
     *            the JSON body
     */
    static void postImport( String strBody )
    {
        Map<String, String> headers = new HashMap<>( );
        headers.put( "kbn-xsrf", "true" );
        HttpAccess httpAccess = new HttpAccess( );
        try
        {
            httpAccess.doPostJSON( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + "/api/kibana/dashboards/import?force=true", strBody, _authenticator,
                    null, headers, null );
            KibanaCallLog.answered( "importSavedObject" );
        }
        catch( HttpAccessException ex )
        {
            KibanaCallLog.failed( "importSavedObject", ex );
        }
    }

    /**
     * Post a saved object
     * 
     * @param savedObject
     *            Object to save
     */
    public static final void doPostSavedObject( List<JSONObject> savedObjectList )
    {
        Map<String, String> headers = new HashMap<>( );
        headers.put( "kbn-xsrf", "true" );
        HttpAccess httpAccess = new HttpAccess( );
        JSONObject objCreate = new JSONObject( );
        JSONArray jsonArray = new JSONArray( );
        for ( JSONObject savedObject : savedObjectList )
        {
            jsonArray.put( savedObject.toString( ) );
        }
        objCreate.put( "objects", jsonArray );
        objCreate.put( "version", "1" );
        String strObject = objCreate.toString( );
        strObject = removeUnusedBackSlash( strObject );
        try
        {
            httpAccess.doPostJSON( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + "/api/kibana/dashboards/import?force=true", strObject, _authenticator,
                    null, headers, null );
            KibanaCallLog.answered( "importSavedObject" );
        }
        catch( HttpAccessException ex )
        {
            KibanaCallLog.failed( "importSavedObject", ex );
        }
    }

    /**
     * Post a saved object
     * 
     * @param strObject
     *            Object string to save
     */
    private static final void doPostSavedStringObject( String strObject )
    {
        Map<String, String> headers = new HashMap<>( );
        headers.put( "kbn-xsrf", "true" );
        HttpAccess httpAccess = new HttpAccess( );
        strObject = removeUnusedBackSlash( strObject );
        try
        {
            httpAccess.doPostJSON( KIBANA_SERVER_URL + "/s/" + KIBANA_SERVER_SPACE_ID + "/api/kibana/dashboards/import?force=true", strObject, _authenticator,
                    null, headers, null );
            KibanaCallLog.answered( "importSavedObject" );
        }
        catch( HttpAccessException ex )
        {
            KibanaCallLog.failed( "importSavedObject", ex );
        }
    }
}
