package com.vincent.sessionwithqos.util;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;
import org.slf4j.Logger;

public class LogHelperTest {

  @Test
  public void deduplicateDebug() {
    Logger logger =  mock(org.slf4j.Logger.class);
    LogHelper.deduplicateDebug(logger, "root", "I find you {}.", "joe");
    LogHelper.deduplicateDebug(logger, "root", "I find you {}.", "joe");
    LogHelper.deduplicateDebug(logger, "root", "I find you {}.", "joe");
    Mockito.verify(logger, Mockito.times(1)).debug("I find you joe.");

    LogHelper.deduplicateDebug(logger, "root", "I find you {}.", "bigJoe");
    LogHelper.deduplicateDebug(logger, "root", "I find you {}.", "bigJoe");
    LogHelper.deduplicateDebug(logger, "root", "I find you {}.", "bigJoe");
    Mockito.verify(logger, Mockito.times(1)).debug("I find you bigJoe.");
  }

  @Test
  public void logException_debug() {
    Logger logger =  mock(org.slf4j.Logger.class);
    when(logger.isDebugEnabled()).thenReturn(true);
    
    IllegalArgumentException error = new IllegalArgumentException("bad");
    LogHelper.debug(logger, error, "hello");

    Mockito.verify(logger, Mockito.times(1))
        .debug("{}, error: {}.", "hello",  "bad");
    Mockito.verify(logger, Mockito.times(1))
        .error("Error detail:", error);

    error = new IllegalArgumentException("worse");
    LogHelper.debug(logger, error, "Jetty.");
    Mockito.verify(logger, Mockito.times(1))
        .debug("{}, error: {}.", "Jetty",  "worse");
    Mockito.verify(logger, Mockito.times(1))
        .error("Error detail:", error);
  }

  @Test
  public void logException_error() {
    Logger logger =  mock(org.slf4j.Logger.class);
    when(logger.isDebugEnabled()).thenReturn(true);

    IllegalArgumentException error = new IllegalArgumentException("bad");
    LogHelper.error(logger, error, "hello");

    Mockito.verify(logger, Mockito.times(1))
        .error("{}, error: {}.", "hello",  "bad");
    Mockito.verify(logger, Mockito.times(1))
        .error("Error detail:", error);

    error = new IllegalArgumentException("worse");
    LogHelper.error(logger, error, "Jetty.");
    Mockito.verify(logger, Mockito.times(1))
        .error("{}, error: {}.", "Jetty",  "worse");
    Mockito.verify(logger, Mockito.times(1))
        .error("Error detail:", error);
  }


  @Test
  public void getMessage() {
    Assert.assertEquals("bad", LogHelper.getMessage(new IllegalArgumentException("bad")));
    Assert.assertEquals("Not Bad", LogHelper.getMessage(new IllegalArgumentException(null, new IllegalArgumentException("Not Bad"))));

    Assert.assertEquals("NullPointerException:", LogHelper.getMessage(new NullPointerException()));

    Assert.assertEquals("IllegalArgumentException:", LogHelper.getMessage(new IllegalArgumentException()));
    Assert.assertEquals("IllegalArgumentException:", LogHelper.getMessage(new IllegalArgumentException(null, new IllegalArgumentException())));
  }
  @Test
  public void needsForcePrintStackTrace() {
    Assert.assertFalse(LogHelper.needsForcePrintStackTrace(new Throwable()));
    Assert.assertFalse(LogHelper.needsForcePrintStackTrace(new IllegalArgumentException("bad")));
    Assert.assertTrue(LogHelper.needsForcePrintStackTrace(new NullPointerException("bad")));
  }


}
