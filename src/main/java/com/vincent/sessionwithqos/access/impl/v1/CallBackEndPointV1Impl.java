
package com.vincent.sessionwithqos.access.impl.v1;

import com.vincent.sessionwithqos.access.api.v1.CallBackEndPointV1;
import com.vincent.sessionwithqos.access.support.QosSubscriptionValidator;
import com.vincent.sessionwithqos.access.support.ReporterParameterValidator;
import com.vincent.sessionwithqos.business.api.MonitoringEventReportService;
import com.vincent.sessionwithqos.business.api.NefSessionEventReportService;
import com.vincent.sessionwithqos.model.notification.MonitoringNotification;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.util.LogHelper;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
public class CallBackEndPointV1Impl implements CallBackEndPointV1 {

  @Autowired
  private NefSessionEventReportService eventReportService;
  @Autowired
  private MonitoringEventReportService monitoringEventReportService;
  @Autowired
  private ReporterParameterValidator validator;
  @Autowired
  private QosSubscriptionValidator subIdValidator;

  @Override
  public Mono<Void> sessionEventReport(
      NefQosUserPlaneNotificationData request,
      String easId,
      String sessionId,
      ServerWebExchange exchange) {

    if (log.isDebugEnabled()) {
      log.debug("[ACCESS] Receive event report from NEF, request: {}, easId: {}, subId: {}.",
          PdpHelper.protect(request), easId, sessionId);
    }

    return Mono.fromSupplier(() -> {
      subIdValidator.validateSessionId(sessionId);
      return request;
    })
        .flatMap(req -> validator.validate(req))
        .flatMap(data -> eventReportService.sessionEventReport(data, easId, sessionId))
        .then()
        .doOnError(e -> LogHelper.error(log, e, "[ACCESS] Fail to notify EAS"))
        .doOnSuccess(r -> log.debug("[ACCESS] Notify EAS successfully."));
  }

  @Override
  public Mono<Void> nefMonteSessionEventReport(MonitoringNotification request, String easId,
      String sessionId, ServerWebExchange exchange) {
    if (log.isDebugEnabled()) {
      log.debug("[ACCESS] Receive event report from NEF, request: {}, easId: {}, subId: {}.",
          PdpHelper.protect(request), easId, sessionId);
    }
    return Mono.fromSupplier(() -> request)
        .flatMap(req -> validator.validateMonitoringNotificationData(req))
        .flatMap(data -> monitoringEventReportService.monitoringEventReport(data, easId, sessionId))
        .then()
        .doOnError(e -> LogHelper.error(log, e, "[ACCESS] Fail to handle monte notification"))
        .doOnSuccess(r -> log.debug("[ACCESS] Handle monte notification successfully."));
  }
}
