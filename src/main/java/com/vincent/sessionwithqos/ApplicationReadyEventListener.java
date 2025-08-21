
package com.vincent.sessionwithqos;

import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ApplicationReadyEventListener
    implements ApplicationListener<ApplicationReadyEvent>, Ordered {

  @Override
  public void onApplicationEvent(ApplicationReadyEvent event) {
    log.info("Application is ready, then register config alteration listener.");

    // monitor failoverHttpErrorCodes config and update it
    CmConfiguration.registerAlterationListener(
        CmConfiguration.FAILOVER_HTTP_ERROR_CODES, CmConfiguration::updateFailoverHttpErrorCodes);
  }

  @Override
  public int getOrder() {
    return Ordered.LOWEST_PRECEDENCE;
  }
}
