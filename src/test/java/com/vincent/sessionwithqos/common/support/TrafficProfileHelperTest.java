package com.vincent.sessionwithqos.common.support;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.vincent.sessionwithqos.common.util.TrafficProfileMockUtils;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.LoggerFactory;
import se.vincent.nrg.ws.common.propertyprofile.PropertyProfileFactory;
import se.vincent.nrg.ws.common.propertyprofile.TrafficProfile;
import se.vincent.nrg.wsf.NotFoundException;

@RunWith(MockitoJUnitRunner.class)
public class TrafficProfileHelperTest {


  private ListAppender<ILoggingEvent> appender;
  private Logger logger = (Logger) LoggerFactory.getLogger(TrafficProfileHelper.class);
  private PropertyProfileFactory propertyProfileFactory;

  @After
  public void tearDown() {
    logger.detachAppender(appender);
  }

  @Before
  public void setUp() {
    propertyProfileFactory = TrafficProfileMockUtils.getPropertyProfileFactory();
    appender = new ListAppender<>();
    appender.start();
    logger.addAppender(appender);
  }

  @Test
  public void getProperty() throws NotFoundException {
    Mockito.when(propertyProfileFactory.createTrafficProfile("sc01", "sp01", "app1")).thenReturn(null);
    Assert.assertEquals("defaultValue", TrafficProfileHelper.getProperty("sc01", "sp01", "app1", "property", "defaultValue"));


    TrafficProfile trafficProfile = Mockito.mock(TrafficProfile.class);

    Mockito.when(trafficProfile.getProperty("property", null)).thenReturn("value");
    Mockito.when(propertyProfileFactory.createTrafficProfile("sc02", "sp02", "app02"))
        .thenReturn(trafficProfile);

    Assert.assertEquals("value", TrafficProfileHelper.getProperty("sc02", "sp02", "app02", "property", null));

    Mockito.when(propertyProfileFactory.createTrafficProfile("sc03", "sp03", "app1")).thenThrow(new NotFoundException("not found"));
    Assert.assertEquals("word", TrafficProfileHelper.getProperty("sc03", "sp03", "app1", "property", "word"));
  }
}
