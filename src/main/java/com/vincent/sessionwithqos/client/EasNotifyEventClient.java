package com.vincent.sessionwithqos.client;

import com.vincent.sessionwithqos.common.support.EasNotifyEventSender;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.common.util.MDCHelper;
import com.vincent.sessionwithqos.model.notification.EasUserPlaneEventNotificationRequest;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Component
@Slf4j
public class EasNotifyEventClient {

  @Autowired
  private EasNotifyEventSender webClient;

  @Autowired
  private AlarmHelper alarmHelper;

  public Mono<ClientResponse<String>> sendSessionEventNotifyRequest(
      ClientRequest<EasUserPlaneEventNotificationRequest> request) {
    request.setEnableRedirect(true);
    if (log.isDebugEnabled()) {
      log.debug("[CLIENT] Send ees-qos notification, request: {}", PdpHelper.protect(request));
    }

    return webClient
        .post(request)
        .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
        .doOnSuccess(
            response -> {
              log.debug("[CLIENT] Finish to send ees-qos notification to EAS, resp code: {}",
                  response.getHttpStatus().value());
              if (Objects.nonNull(response.getHttpStatus())
                  && response.getHttpStatus().is5xxServerError()) {
                // if AF response 5xx error code, raise AF connection failure alarm
                alarmHelper.raiseAfUnreachableAlarm();
              } else {
                // if not 5xx, clear the AF alarm
                alarmHelper.ceaseAfUnreachableAlarm();
              }
            }
        )
        .doOnError(
            e -> {
              log.error("[CLIENT] Fail to send ees-qos notification to EAS, url: {}, reason: {}",
                  request.getUrl(), e.getMessage());
              if (log.isDebugEnabled()) {
                log.error("[CLIENT] Fail to send ees-qos notification to EAS.", e);
              }
              alarmHelper.raiseAfUnreachableAlarm();
            });
  }
}
