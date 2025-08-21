package com.vincent.sessionwithqos.oam.overload;

import static com.vincent.sessionwithqos.common.constants.Constants.INDIVIDUAL_SUBSCRIPTION_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.SBI_CALLBACK_NEFMONTE_FULL_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.SBI_CALLBACK_NEFQOS_FULL_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.SUBSCRIPTION_PATH;

.ees.common.oam.overload.AbstractOverloadFilter;
import com.vincent.sessionwithqos.common.support.LatencyCache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(-1)
public class QosOverloadFilter extends AbstractOverloadFilter {

  protected static final String[] OVERLOAD_PROTECT_PATHS =
      new String[] {
        SUBSCRIPTION_PATH,
        INDIVIDUAL_SUBSCRIPTION_PATH,
        SBI_CALLBACK_NEFQOS_FULL_PATH,
        SBI_CALLBACK_NEFMONTE_FULL_PATH
      };
  @Autowired private LatencyCache latencyCache;

  @Override
  public String[] getProtectPaths() {
    return OVERLOAD_PROTECT_PATHS;
  }

  @Override
  public long getInternalLatency(String requestId, long totalLatency) {
    return latencyCache.getInternalLatency(requestId, totalLatency);
  }
}
