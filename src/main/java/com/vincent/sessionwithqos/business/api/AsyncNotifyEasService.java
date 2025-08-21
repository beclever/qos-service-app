package com.vincent.sessionwithqos.business.api;

import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import reactor.core.publisher.Mono;

public interface AsyncNotifyEasService {

  /**
   * handle notify event from nef .
   *
   * @param request   nef notify data
   * @param bean      bean from DB by sessionId
   * @return Boolean boolean
   */
  Mono<Boolean> notify(NefQosUserPlaneNotificationData request, QosSubscriptionBean bean);

}
