
package com.vincent.sessionwithqos.common.support;

import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;

public class BusinessScheduler {
  private BusinessScheduler() {}

  private static final int ARRAY_LENGTH = 65535;
  private static final int POOL_SIZE = Runtime.getRuntime().availableProcessors();

  public static final Executor ALARM_SCHEDULER =
      new ThreadPoolExecutor(
          POOL_SIZE,
          POOL_SIZE,
          0,
          TimeUnit.SECONDS,
          new LinkedBlockingDeque<>(ARRAY_LENGTH),
          new CustomizableThreadFactory("ees-qos-alarm-"));
}
