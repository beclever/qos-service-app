package com.vincent.sessionwithqos.business.api;

import com.vincent.sessionwithqos.model.notification.MonitoringNotification;
import reactor.core.publisher.Mono;

public interface MonitoringEventReportService {

  Mono<Boolean> monitoringEventReport(
      MonitoringNotification request, String easId, String sessionId);
}
