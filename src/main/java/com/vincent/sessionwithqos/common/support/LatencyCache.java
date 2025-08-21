
package com.vincent.sessionwithqos.common.support;


import com.vincent.ees.common.oam.overload.OverloadCmConfiguration;
import com.vincent.sep.common.ConfigUtils;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import javax.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LatencyCache {
  private static final String TIMEOUT = "TIMESTAMPS_CACHE_TIMEOUT_SEC";
  // cache size is set to 2 * maxConcurrentRequestSent in case of the worst situation that
  // all concurrent requests need supports from other services.
  private Cache<String, AtomicLong> cache;
  @Autowired
  private OverloadCmConfiguration overloadCmConfiguration;

  @PostConstruct
  public void init() {
    String expirationTime = ConfigUtils.getConfigValue(TIMEOUT, "15");
    long cacheSize = getCacheSize();
    log.info("Init timestamp cache, Maximum  size: {}, Expiration  time {} seconds.",
        cacheSize, expirationTime);
    cache =
        Caffeine.newBuilder()
            .expireAfterWrite(Integer.parseInt(expirationTime), TimeUnit.SECONDS)
            .maximumSize(cacheSize)
            .build();
  }

  private long getCacheSize() {
    return overloadCmConfiguration == null ? 2000L :
            2L * overloadCmConfiguration.getMaxConcurrentRequestSent();
  }

  public void addLatency(String key, long latency) {
    getValue(key).addAndGet(latency);
  }

  public long getTotalExternalLatency(String key) {
    return getValue(key).get();
  }

  public long getInternalLatency(String key, long totalLatency) {
    return totalLatency - getTotalExternalLatency(key);
  }

  public AtomicLong getValue(String key) {
    if (StringUtils.isEmpty(key)) {
      log.error("The key can not be empty.");
      return new AtomicLong(0);
    }
    return cache.get(key, k -> new AtomicLong(0));
  }

  public void invalidate(String key) {
    if (!StringUtils.isEmpty(key)) {
      cache.invalidate(key);
    }
  }
}
