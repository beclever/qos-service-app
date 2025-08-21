package com.vincent.sessionwithqos.common.configuration;

.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.sessionwithqos.common.model.NefConfigurations.ConsumerInfo;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class NefConfiguration {

  private NefConfiguration() {}

  public static NefConfigurations getNefConfigurations() {
    return CmConfiguration.getNefConfigurations();
  }

  public static List<String> getNefApiRoots() {
    if (!isNefConfigurationApiRootsAvailable()) {
      return Collections.emptyList();
    }
    return Op.of(getNefConfigurations().getApiRootList(), Collections::emptyList);
  }

  public static String getQosConsumerId() {
    if (Op.empty(getNefConfigurations())) {
      return null;
    }
    ConsumerInfo qos = getNefConfigurations().getQos();
    return qos != null ? qos.getConsumerId() : null;
  }

  public static String getMonteConsumerId() {
    if (Op.empty(getNefConfigurations())) {
      return null;
    }
    ConsumerInfo monte = getNefConfigurations().getMonte();
    return monte != null ? monte.getConsumerId() : null;
  }

  public static boolean isNefConfigurationApiRootsAvailable() {
    return getNefConfigurations() != null && getNefConfigurations().isAvailable();
  }
}
