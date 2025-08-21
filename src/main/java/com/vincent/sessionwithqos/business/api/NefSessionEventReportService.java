package com.vincent.sessionwithqos.business.api;

import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import reactor.core.publisher.Mono;

public interface NefSessionEventReportService {
  Mono<Boolean> sessionEventReport(
      NefQosUserPlaneNotificationData request, String easId, String sessionId);
}
