
package com.vincent.sessionwithqos;

import com.vincent.agent.StartUpAgent;
import com.vincent.ees.common.security.SecurityProperty;
import com.vincent.sessionwithqos.common.util.LogbackHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.actuate.autoconfigure.metrics.web.client.HttpClientMetricsAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.metrics.web.reactive.WebFluxMetricsAutoConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.dao.PersistenceExceptionTranslationAutoConfiguration;
import org.springframework.boot.autoconfigure.data.cassandra.CassandraDataAutoConfiguration;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.scheduling.annotation.EnableScheduling;
import reactor.tools.agent.ReactorDebugAgent;

@Slf4j
@Configuration
@ComponentScan(
    basePackages = {
        "com.vincent.sessionwithqos",
        "com.vincent.common.kms",
        "com.vincent.sep.scef.common",
        "com.vincent.ees.common.oam.overload",
        "com.vincent.jigsaw.alarm",
        "com.vincent.jigsaw.micrometer.lib"
    },
    excludeFilters = {
        @ComponentScan.Filter(
            type = FilterType.REGEX,
            pattern = "com.vincent.sep.scef.common.alarmservice.*")
    })
@EnableAutoConfiguration(
    exclude = {
        HibernateJpaAutoConfiguration.class,
        //      MetricsAutoConfiguration.class,
        WebFluxMetricsAutoConfiguration.class,
        HttpClientMetricsAutoConfiguration.class,
        JpaRepositoriesAutoConfiguration.class,
        DataSourceAutoConfiguration.class,
        CassandraDataAutoConfiguration.class,
        PersistenceExceptionTranslationAutoConfiguration.class
    })
@EnableScheduling
public class QosAppLauncher {

  public static void main(String[] args) { // NO SONAR
    try {
      LogbackHelper.setRootAsInfo();
      //read environment DNS_CACHE_POLICY, default: 5s
      SecurityProperty.setDnsCachePolicy();
      StartUpAgent.initHealthCheck();
      log.info("Starting Session With QoS micro service...");
      ReactorDebugAgent.init();
      SpringApplication.run(QosAppLauncher.class, args);
      LogbackHelper.startLoggerContext();
      log.info("Session With QoS micro service started.");
    } catch (Exception e) {
      log.error("Fail to start Session With QoS micro service: {}", e.getMessage());
      log.error("Closing Session With QoS micro service due to error.");

      System.exit(-1);
    }
  }
}
