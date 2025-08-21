
package com.vincent.sessionwithqos.listener;

import static com.vincent.ees.common.util.lang.DataTypeUtils.toInt;

import com.vincent.sep.common.ConfigUtils;
import javax.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AppGracefulShutdownListener implements ApplicationListener<ContextClosedEvent> {

  private volatile boolean shuttingDown = false;

  private int shutdownGracePeriodSeconds;

  @Override
  public void onApplicationEvent(ContextClosedEvent event) {
    if (shuttingDown) {
      log.debug(
          "[GracefulShutdown] It's already shutting down now.discard duplicate ContextClosedEvent");
      return;
    }
    log.info("[GracefulShutdown] Got shutdown signal");
    shuttingDown = true;
    log.info("[GracefulShutdown] Application is shutting down gracefully.");
    //preStop wait 10s
    shutdownGracePeriodSeconds = shutdownGracePeriodSeconds - 10;
    if (shutdownGracePeriodSeconds <= 0) {
      shutdownGracePeriodSeconds = 10;
    }
    try {
      while (shutdownGracePeriodSeconds > 0) {
        log.info(
            "[GracefulShutdown] Application will shutdown after {}s.", shutdownGracePeriodSeconds);
        if (shutdownGracePeriodSeconds > 5) {
          Thread.sleep((shutdownGracePeriodSeconds - 5) * 1000L);
          shutdownGracePeriodSeconds = 5;
        } else {
          Thread.sleep(1000L);
          shutdownGracePeriodSeconds--;
        }
      }
    } catch (InterruptedException e) {
      log.error(
          "[GracefulShutdown] An error occur within application shutting down, message: {}",
          e.getMessage());
      if (log.isDebugEnabled()) {
        log.error("[GracefulShutdown] An error occur within application shutting down.", e);
      }
      Thread.currentThread().interrupt();
    }
  }

  @PostConstruct
  public void init() {
    String gracefulShutdownTimeout =
        ConfigUtils.getConfigValue("GRACEFUL_SHUTDOWN_TIMEOUT", "10s");
    shutdownGracePeriodSeconds =
        toInt(gracefulShutdownTimeout.replace("s", ""), 0);
  }

}
