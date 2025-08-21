
package com.vincent.sessionwithqos.oam.pm;

import com.vincent.ees.common.util.lang.Op;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.lang.Nullable;
import io.micrometer.prometheus.PrometheusNamingConvention;
import java.util.List;

public class CustomizeNamingConvention extends PrometheusNamingConvention {

  private static final String METRICS_PREFIX = "vincent_sessionwithqos_";
  protected static final List<String> PROTECTION_NAMES =
      List.of("jvm", "process", "system", "processor", "uptime", "spring", "http");

  public CustomizeNamingConvention() {
    super();
  }


  @Override
  public String name(String name, Meter.Type type, @Nullable String baseUnit) {
    String conventionName = super.name(name, type, baseUnit);
    boolean isPrefixNeed = Op.any(PROTECTION_NAMES, conventionName::startsWith);
    return isPrefixNeed ? METRICS_PREFIX + conventionName : conventionName;
  }

}
