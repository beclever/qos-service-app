
package com.vincent.sessionwithqos.client;

import com.vincent.sessionwithqos.model.monte.MonitoringEventSubscription;
import reactor.core.publisher.Mono;

public interface MonteClient {

  /** send monte subscription. */
  Mono<MonitoringEventSubscription> subscribe(MonitoringEventSubscription request);

  Mono<Void> deleteSubscribe(String nefMonteSubId);
}
