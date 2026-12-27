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

import java.net.ConnectException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.util.httpaccess.HttpAccessException;
import fr.paris.lutece.util.httpaccess.InvalidResponseStatus;

/**
 * A failed call to Kibana is written once with its cause, an outage and a refusal are told apart, the URL and the body are never written
 */
public class KibanaCallLogTest extends LuteceTestCase
{
    private static final String OPERATION = "testOperation";
    private static final String OTHER_OPERATION = "testOtherOperation";
    private static final String CANARY = "canary-url-or-body";

    private final List<LogEvent> _listEvents = new CopyOnWriteArrayList<>( );
    private org.apache.logging.log4j.core.Logger _logger;
    private AbstractAppender _appender;
    private Level _previousLevel;

    @BeforeEach
    void startCapture( )
    {
        KibanaCallLog.answered( OPERATION );
        KibanaCallLog.answered( OTHER_OPERATION );
        _listEvents.clear( );
        _logger = (org.apache.logging.log4j.core.Logger) LogManager.getLogger( KibanaCallLog.class );
        _appender = new AbstractAppender( "KibanaCallLogTest", null, null, true, Property.EMPTY_ARRAY )
        {
            @Override
            public void append( LogEvent event )
            {
                _listEvents.add( event.toImmutable( ) );
            }
        };
        _previousLevel = _logger.getLevel( );
        _appender.start( );
        _logger.addAppender( _appender );
        _logger.setLevel( Level.INFO );
    }

    @AfterEach
    void stopCapture( )
    {
        _logger.removeAppender( _appender );
        _logger.setLevel( _previousLevel );
        _appender.stop( );
        KibanaCallLog.answered( OPERATION );
        KibanaCallLog.answered( OTHER_OPERATION );
    }

    /**
     * Kibana that does not answer is one condition for all the operations, its end is written with the number of failed calls
     */
    @Test
    void testOutageIsWrittenOnceThenItsEnd( )
    {
        assertEquals( "Kibana cannot be reached", KibanaCallLog.failed( OPERATION, connectionRefused( ) ) );
        KibanaCallLog.failed( OPERATION, connectionRefused( ) );
        KibanaCallLog.failed( OTHER_OPERATION, connectionRefused( ) );
        assertLines( Level.ERROR, "Kibana cannot be reached" );
        assertTrue( message( 0 ).contains( ConnectException.class.getName( ) ) );

        _listEvents.clear( );
        KibanaCallLog.answered( OTHER_OPERATION );
        assertLines( Level.INFO, "after 3 failed call(s)" );
    }

    /**
     * A gateway that answers for Kibana is an outage, not a refusal
     */
    @Test
    void testGatewayStatusIsAnOutage( )
    {
        KibanaCallLog.failed( OPERATION, status( 503 ) );
        assertLines( Level.ERROR, "Kibana cannot be reached (status 503)" );
    }

    /**
     * A refusal is not an outage, and a repeated one is written once
     */
    @Test
    void testRefusalNamesTheOperationAndTheStatus( )
    {
        assertEquals( "Kibana answered the status 401", KibanaCallLog.failed( OPERATION, status( 401 ) ) );
        KibanaCallLog.failed( OPERATION, status( 401 ) );
        assertLines( Level.ERROR, "refused the operation '" + OPERATION + "' : status 401" );
        assertFalse( message( 0 ).contains( "cannot be reached" ) );
    }

    /**
     * Two statuses that follow each other are two conditions, each written once
     */
    @Test
    void testTwoStatusesInARow( )
    {
        for ( int i = 0; i < 3; i++ )
        {
            KibanaCallLog.failed( OPERATION, status( 401 ) );
            KibanaCallLog.failed( OPERATION, status( 404 ) );
        }

        assertLines( Level.ERROR, "status 401", "status 404" );
        _listEvents.clear( );
        KibanaCallLog.answered( OPERATION );
        assertLines( Level.INFO, "after 6 failed call(s)" );
    }

    /**
     * A refusal proves that Kibana answers: it ends the outage. The success of an operation does not end the refusals of another one
     */
    @Test
    void testWhatEndsACondition( )
    {
        KibanaCallLog.failed( OPERATION, connectionRefused( ) );
        KibanaCallLog.failed( OPERATION, status( 401 ) );
        KibanaCallLog.answered( OTHER_OPERATION );
        KibanaCallLog.failed( OPERATION, status( 401 ) );

        assertEquals( 3, _listEvents.size( ) );
        assertEquals( Level.ERROR, _listEvents.get( 0 ).getLevel( ) );
        assertTrue( message( 1 ).contains( "Kibana answers again after 1 failed call(s)" ) );
        assertTrue( message( 2 ).contains( "status 401" ) );
    }

    /**
     * Only the status 404 tells that the object does not exist
     */
    @Test
    void testNotFound( )
    {
        assertTrue( KibanaCallLog.isNotFound( status( 404 ) ) );
        assertFalse( KibanaCallLog.isNotFound( status( 401 ) ) );
        assertFalse( KibanaCallLog.isNotFound( new HttpAccessException( "http://kibana/404", new ConnectException( ) ) ) );
    }

    private void assertLines( Level level, String... fragments )
    {
        assertEquals( fragments.length, _listEvents.size( ) );

        for ( int i = 0; i < fragments.length; i++ )
        {
            assertEquals( level, _listEvents.get( i ).getLevel( ) );
            assertTrue( message( i ), message( i ).contains( fragments [i] ) );
            assertFalse( message( i ), message( i ).contains( CANARY ) );
            assertNull( _listEvents.get( i ).getThrown( ), "no exception, its message may hold the URL" );
        }
    }

    private String message( int nIndex )
    {
        return _listEvents.get( nIndex ).getMessage( ).getFormattedMessage( );
    }

    private static HttpAccessException connectionRefused( )
    {
        return new HttpAccessException( CANARY, new ConnectException( CANARY ) );
    }

    private static HttpAccessException status( int nStatus )
    {
        return new InvalidResponseStatus( CANARY, nStatus, CANARY, null );
    }
}
