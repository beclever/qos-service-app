package com.vincent.sessionwithqos.business.impl.handler;

import static com.vincent.sessionwithqos.common.constants.Constants.ATTR_START_TIME;

import com.vincent.sessionwithqos.client.EasNotifyEventClient;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.common.support.model.NotifyEasClientModelBuilder;
import com.vincent.sessionwithqos.model.notification.EasUserPlaneEventNotificationRequest;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
import com.vincent.sessionwithqos.oam.pm.MetricService;
import com.vincent.sessionwithqos.oam.pm.label.Operation;
import com.vincent.sessionwithqos.oam.pm.label.Resource;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class AsyncNotifyEasHandler {

  @Autowired
  private EasNotifyEventClient webClient;

  @Autowired
  private MetricService metricService;

  public Mono<ClientResponse<String>> notify(
      List<UserPlaneEventReport> eventReports, QosSubscriptionBean bean) {
    EasUserPlaneEventNotificationRequest request =
        new EasUserPlaneEventNotificationRequest(bean.getSubId(), eventReports);

    return Mono.fromSupplier(() ->
        NotifyEasClientModelBuilder.buildClientRequest(request, bean))
        .transformDeferredContextual((mono, contextView) -> {
          long startTime = contextView.get(ATTR_START_TIME);
          long notifyEndTime = System.currentTimeMillis();
          long internalLatency = notifyEndTime - startTime;
          metricService.recordInternalDurationForNotification(
              internalLatency,
              Operation.POST,
              Resource.QOS_NOTIFY);
          return mono;
        })
        .flatMap(webClient::sendSessionEventNotifyRequest)
        .doOnError(error -> {
          log.error("notify EAS error, {}", error.getMessage());
          if (log.isDebugEnabled()) {
            log.error("notify EAS error: ", error);
          }
        });
  }
}
