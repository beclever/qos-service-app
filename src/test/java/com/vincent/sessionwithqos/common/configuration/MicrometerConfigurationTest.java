package com.vincent.sessionwithqos.common.configuration;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.util.CmConfigurationBuilder;
import io.micrometer.core.instrument.Meter.Id;
import io.micrometer.core.instrument.Meter.Type;
import io.micrometer.core.instrument.MeterRegistry.Config;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import io.micrometer.prometheus.PrometheusMeterRegistry;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;


@RunWith(MockitoJUnitRunner.class)
public class MicrometerConfigurationTest {

  @Mock
  PrometheusMeterRegistry prometheusMeterRegistry;

  @Mock
  Config config;
  @Mock
  DistributionStatisticConfig distributionStatisticConfig;


  @InjectMocks
  MicrometerConfiguration micrometerConfiguration;

  @AfterClass
  public static void after() {
    CmConfigurationBuilder.update("PERCENTAGE_ENABLED", false);
  }

  @Test
  public void testMeterRegistry() {
    Id durationId = new Id("xxx_duration", null, "", "", Type.TIMER);
    Id internalDurationId = durationId.withName("xxx_internal_duration");
    doAnswer(invocationOnMock -> {
      MeterFilter meterFilter = invocationOnMock.getArgument(0, MeterFilter.class);
      CmConfigurationBuilder.update("PERCENTAGE_ENABLED", true);
      //percentage is enabled and the id is with internal_duration suffix
      DistributionStatisticConfig internalDurationConfig = meterFilter.configure(
          internalDurationId,
          distributionStatisticConfig);
      Assert.assertTrue(internalDurationConfig.isPercentileHistogram());

      //percentage is enabled and the id is with duration suffix
      DistributionStatisticConfig durationConfig = meterFilter.configure(
          durationId,
          distributionStatisticConfig);
      Assert.assertTrue(durationConfig.isPercentileHistogram());
      Assert.assertNotEquals(distributionStatisticConfig, durationConfig);

      //percentage is disabled
      CmConfigurationBuilder.update("PERCENTAGE_ENABLED", false);
      DistributionStatisticConfig otherConfig = meterFilter.configure(
          durationId,
          distributionStatisticConfig);
      Assert.assertEquals(distributionStatisticConfig, otherConfig);

      return config;
    }).when(config).meterFilter(any());

    when(prometheusMeterRegistry.config()).thenReturn(config);
    micrometerConfiguration.meterRegistry(prometheusMeterRegistry);
  }

}