
package com.vincent.sessionwithqos.common.health;

import static com.vincent.sessionwithqos.util.LogHelper.deduplicateDebug;

import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.oam.lm.LicenseHelper;
.sessionwithqos.resource.dao.health.CassandraHealthIndicator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.AbstractHealthIndicator;
import org.springframework.boot.actuate.health.Health.Builder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ReadinessIndicator extends AbstractHealthIndicator {

  @Autowired
  private LicenseHelper licenseHelper;

  @Autowired
  private AlarmHelper alarmHelper;
  @Autowired
  private CassandraHealthIndicator cassandraHealthIndicator;

  @Override
  protected void doHealthCheck(Builder builder) {
    if (!licenseHelper.connect2LmSuccessOnce()) {
      builder.down();
      log.error("License service health check failed.");
      return;
    }
    if (cassandraHealthIndicator.checkup()) {
      alarmHelper.ceaseDbAlarm();
    } else {
      alarmHelper.raiseDbAlarm();
      builder.down();
      log.error("Cassandra service health check failed.");
      return;
    }
    builder.up();
    //guarantee output too much same log in 30 second
    deduplicateDebug(log, "HEALTH_CHECK", "Service health check successful.");
  }
}
