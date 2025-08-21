
package com.vincent.sessionwithqos.client;

import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.fasterxml.jackson.databind.JsonNode;
import reactor.core.publisher.Mono;

public interface AfSessionWithQosClient {

  /**
   * send the subscription of the AF session with QoS.
   */
  Mono<AfSessionWithQoSSubscription> subscribe(AfSessionWithQoSSubscription request);

  /**
   * patch the subscription of the AF session with QoS.
   */
  Mono<AfSessionWithQoSSubscription> patchSubscribe(String nefQosSubId, JsonNode request);


  /**
   * delete the subscription of the AF session with QoS.
   */
  Mono<Void> deleteSubscribe(String nefQosSubId);
}
