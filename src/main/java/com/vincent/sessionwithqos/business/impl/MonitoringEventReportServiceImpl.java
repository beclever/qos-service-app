package com.vincent.sessionwithqos.business.impl;

import com.vincent.sessionwithqos.business.api.MonitoringEventReportService;
import com.vincent.sessionwithqos.business.impl.handler.MonitoringEventReportHandler;
import com.vincent.sessionwithqos.model.notification.MonitoringNotification;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class MonitoringEventReportServiceImpl implements MonitoringEventReportService {

  @Autowired
  private MonitoringEventReportHandler handler;

  @Override
  public Mono<Boolean> monitoringEventReport(MonitoringNotification request, String easId,
      String sessionId) {
    return handler.handleMonitoringEventReport(request, easId, sessionId);
  }
}
