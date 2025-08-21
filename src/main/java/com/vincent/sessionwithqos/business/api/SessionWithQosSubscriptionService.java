
package com.vincent.sessionwithqos.business.api;

import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import reactor.core.publisher.Mono;

public interface SessionWithQosSubscriptionService {

  Mono<SessionWithQoS> createSessionWithQosSubscription(SessionWithQosContext context);

  Mono<SessionWithQoS> patchSessionWithQosSubscription(SessionWithQosPatchContext context);

  Mono<SessionWithQoS> getSessionWithQosSubscription(String sessionId, String scId, String spId,
      String appId);

  Mono<Void> deleteSessionWithQosSubscription(String sessionId, String scId, String spId,
      String appId);
}
