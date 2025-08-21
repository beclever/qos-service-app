
package com.vincent.sessionwithqos.business.scheduler;

import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

public class BusinessScheduler {

  private BusinessScheduler() {
  }

  /**
   * thread number use default value (cpu number).
   */
  public static final Scheduler NOTIFY_SCHEDULER = Schedulers.newParallel("qos-notify");

}
