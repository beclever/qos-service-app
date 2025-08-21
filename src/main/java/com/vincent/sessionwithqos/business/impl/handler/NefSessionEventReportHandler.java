package com.vincent.sessionwithqos.business.impl.handler;

import com.vincent.sessionwithqos.business.api.AsyncNotifyEasService;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
.sessionwithqos.resource.dao.api.QosSubscriptionDao;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class NefSessionEventReportHandler {

  @Autowired
  private QosSubscriptionDao qosSubscriptionDao;
  @Autowired
  private AsyncNotifyEasService notifyEasHandler;

  public Mono<Boolean> handleSessionEventReport(
      NefQosUserPlaneNotificationData notificationData, QosSubscriptionBean bean) {
    return notifyEasHandler.notify(notificationData, bean);
  }

}
