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

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import fr.paris.lutece.portal.service.util.RepeatedErrorLog;
import fr.paris.lutece.util.httpaccess.HttpAccessException;
import fr.paris.lutece.util.httpaccess.InvalidResponseStatus;

/**
 * Logs the failed calls to Kibana. An outage (no answer, or a gateway that answers for Kibana) is one condition for all the operations. A refusal (Kibana
 * answered another status) is a condition for each operation and status. The lines never hold the URL nor the body of a request: the message of the exception
 * may hold them, so it is not written.
 */
final class KibanaCallLog
{
    static final int NOT_FOUND = 404;

    private static final Logger LOGGER = LogManager.getLogger( );
    private static final RepeatedErrorLog REPEATED_ERRORS = new RepeatedErrorLog( LOGGER );
    private static final String KEY_OUTAGE = "kibana.outage";
    private static final String KEY_REFUSED = "kibana.refused.";
    private static final String KEY_FAILED = "kibana.failed.";
    private static final Set<Integer> GATEWAY_STATUS = Set.of( 502, 503, 504 );

    /** The keys of the current refusals and failures of each operation */
    private static final Map<String, Set<String>> CURRENT_KEYS = new ConcurrentHashMap<>( );

    /** Private constructor */
    private KibanaCallLog( )
    {
    }

    /**
     * Logs a failed call
     *
     * @param strOperation
     *            the operation, a constant of the code
     * @param e
     *            the failure
     * @return the reason of the failure, without the URL
     */
    static String failed( String strOperation, HttpAccessException e )
    {
        int nStatus = getStatus( e );

        if ( nStatus > 0 && !GATEWAY_STATUS.contains( nStatus ) )
        {
            endOutage( );
            String strReason = "Kibana answered the status " + nStatus;
            REPEATED_ERRORS.errorWithoutException( follow( strOperation, KEY_REFUSED + strOperation + "." + nStatus ),
                    "Kibana refused the operation '" + strOperation + "' : status " + nStatus + ". Check the URL, the space and the account of Kibana.", e );
            return strReason;
        }

        if ( nStatus > 0 || ExceptionUtils.indexOfType( e, IOException.class ) >= 0 )
        {
            String strReason = nStatus > 0 ? "status " + nStatus : RepeatedErrorLog.describe( e );
            REPEATED_ERRORS.errorWithoutException( KEY_OUTAGE,
                    "Kibana cannot be reached (" + strReason + ") : the operation '" + strOperation + "' is not done and will not be tried again.", e );
            return "Kibana cannot be reached";
        }

        REPEATED_ERRORS.errorWithoutException( follow( strOperation, KEY_FAILED + strOperation ),
                "The operation '" + strOperation + "' on Kibana failed (" + RepeatedErrorLog.describe( e ) + ").", e );
        return "The request to Kibana failed";
    }

    /**
     * Tells that Kibana did the operation, or gave a normal answer to it: its refusals are over, and the outage too
     *
     * @param strOperation
     *            the operation
     */
    static void answered( String strOperation )
    {
        endOutage( );
        Set<String> setKeys = CURRENT_KEYS.remove( strOperation );

        if ( setKeys != null )
        {
            long lCount = setKeys.stream( ).mapToLong( REPEATED_ERRORS::end ).sum( );
            LOGGER.info( "Kibana accepts the operation '{}' again, after {} failed call(s) on this instance", strOperation, lCount );
        }
    }

    /**
     * Tells if Kibana answered that the object does not exist
     *
     * @param e
     *            the failure
     * @return true if the status is 404
     */
    static boolean isNotFound( HttpAccessException e )
    {
        return getStatus( e ) == NOT_FOUND;
    }

    private static int getStatus( HttpAccessException e )
    {
        return e instanceof InvalidResponseStatus ? ( (InvalidResponseStatus) e ).getResponseStatus( ) : 0;
    }

    private static String follow( String strOperation, String strKey )
    {
        CURRENT_KEYS.computeIfAbsent( strOperation, key -> ConcurrentHashMap.newKeySet( ) ).add( strKey );
        return strKey;
    }

    private static void endOutage( )
    {
        long lCount = REPEATED_ERRORS.end( KEY_OUTAGE );

        if ( lCount > 0 )
        {
            LOGGER.info( "Kibana answers again after {} failed call(s) on this instance. The operations not done meanwhile are not tried again.", lCount );
        }
    }
}
