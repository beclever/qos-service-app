
package com.vincent.sessionwithqos.common.support;

import lombok.extern.slf4j.Slf4j;
import se.vincent.nrg.ws.common.propertyprofile.PropertyProfileFactory;
import se.vincent.nrg.ws.common.propertyprofile.TrafficProfile;
import se.vincent.nrg.ws.common.propertyprofile.utils.PropertyProfileFactoryUtils;
import se.vincent.nrg.wsf.NotFoundException;

@Slf4j
public class TrafficProfileHelper {
  private static final PropertyProfileFactory propertyProfileFactory =
      PropertyProfileFactoryUtils.getPropertyProfileFactory(PropertyProfileFactory.class);

  private TrafficProfileHelper() {}

  public static <T> T getProperty(
      String scId, String spId, String appId, String propertyName, T defaultValue) {
    try {
      TrafficProfile profile = propertyProfileFactory.createTrafficProfile(scId, spId, appId);
      if (profile == null) {
        return defaultValue;
      }
      return (T) profile.getProperty(propertyName, defaultValue);
    } catch (NotFoundException | RuntimeException e) {
      log.error(
          "Get SLA with [scId:{}, spId:{}, appId:{}, propertyName:{}] for unexpected exception, "
              + "use default value "
              + "[{}] instead, reason:{}",
          scId,
          spId,
          appId,
          propertyName,
          defaultValue,
          e.getMessage());
      if (log.isDebugEnabled()) {
        log.debug("Get SLA failed", e);
      }
    }
    return defaultValue;
  }
}
