
package com.vincent.sessionwithqos.common.configuration;

import static com.vincent.sessionwithqos.oam.pm.MetricConstants.DURATION_SUFFIX;

.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.oam.pm.CustomizeNamingConvention;
import io.micrometer.core.instrument.Meter.Id;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import io.micrometer.prometheus.PrometheusMeterRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MicrometerConfiguration {


  @Bean
  public MeterRegistryCustomizer<MeterRegistry> renameMetrics() {
    return registry -> registry.config().namingConvention(new CustomizeNamingConvention());
  }

  @Bean
  public MeterRegistry meterRegistry(@Autowired PrometheusMeterRegistry prometheusMeterRegistry) {
    prometheusMeterRegistry
        .config()
        .meterFilter(
            new MeterFilter() {

              @Override
              public DistributionStatisticConfig configure(Id id,
                  DistributionStatisticConfig config) {
                if (CmConfiguration.getPercentageEnabled() && Op.has(id.getName(),
                    DURATION_SUFFIX)) {
                  return DistributionStatisticConfig.builder()
                      .percentilesHistogram(true)
                      .build()
                      .merge(config);
                }
                return config;
              }

            });
    return prometheusMeterRegistry;
  }
}
