package com.vincent.sessionwithqos.common.health;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.oam.lm.LicenseHelper;
.sessionwithqos.resource.dao.health.CassandraHealthIndicator;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.boot.actuate.health.Health.Builder;
import org.springframework.boot.actuate.health.Status;

@RunWith(MockitoJUnitRunner.class)
public class ReadinessIndicatorTest {
  @InjectMocks
  private ReadinessIndicator readinessIndicator;

  @Mock
  LicenseHelper licenseHelper;
  @Mock
  AlarmHelper alarmHelper;
  @Mock
  CassandraHealthIndicator cassandraHealthIndicator;

  @Before
  public void setUp() {

  }

  @Test
  public void testLicenseHealthCheckFailed() throws Exception {
    when(licenseHelper.connect2LmSuccessOnce()).thenReturn(Boolean.FALSE);

    Builder builder = new Builder(Status.UP);
    readinessIndicator.doHealthCheck(builder);
    assertEquals("DOWN", builder.build().getStatus().getCode());
  }

  @Test
  public void testLicenseHealthCheckSuccessAndDBFailed() {
    when(licenseHelper.connect2LmSuccessOnce()).thenReturn(Boolean.TRUE);
    when(cassandraHealthIndicator.checkup()).thenReturn(false);

    Builder builder = new Builder(Status.UP);
    readinessIndicator.doHealthCheck(builder);
    assertEquals("DOWN", builder.build().getStatus().getCode());
  }

  @Test
  public void testLicenseHealthCheckSuccessAndDBSuccess()  {
    when(licenseHelper.connect2LmSuccessOnce()).thenReturn(Boolean.TRUE);
    when(cassandraHealthIndicator.checkup()).thenReturn(true);

    Builder builder = new Builder(Status.UP);
    readinessIndicator.doHealthCheck(builder);
    assertEquals("UP", builder.build().getStatus().getCode());
  }
}