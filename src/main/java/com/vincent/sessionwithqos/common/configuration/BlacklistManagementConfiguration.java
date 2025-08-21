
package com.vincent.sessionwithqos.common.configuration;

.common.fqdnblacklist.BlacklistConfig;
.common.fqdnblacklist.BlacklistFactory;
.common.fqdnblacklist.BlacklistService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class BlacklistManagementConfiguration {

  @Bean
  public BlacklistService blacklistService() {
    BlacklistConfig blacklistConfig =
        new BlacklistConfig.Builder()
            .oosThreshold(CmConfiguration.getConsecutiveFailureTimes())
            .maxBlackedMillSeconds(CmConfiguration.getBlacklistTtl() * 1000)
            .build();

    return BlacklistFactory.getBlacklistService(blacklistConfig);
  }
}
