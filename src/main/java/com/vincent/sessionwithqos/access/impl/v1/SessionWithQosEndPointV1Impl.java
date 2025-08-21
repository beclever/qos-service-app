
package com.vincent.sessionwithqos.access.impl.v1;

import com.vincent.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.access.api.v1.SessionWithQosEndPointV1;
import com.vincent.sessionwithqos.access.support.AuthenticateChecker;
import com.vincent.sessionwithqos.access.support.DnnValidator;
import com.vincent.sessionwithqos.access.support.NefConfigValidator;
import com.vincent.sessionwithqos.access.support.QosSubscriptionValidator;
import com.vincent.sessionwithqos.access.support.UserPlaneEventValidator;
import com.vincent.sessionwithqos.business.api.SessionWithQosSubscriptionService;
import com.vincent.sessionwithqos.common.util.MDCHelper;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.util.LogHelper;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Slf4j
@RestController
public class SessionWithQosEndPointV1Impl implements SessionWithQosEndPointV1 {

  @Autowired
  private AuthenticateChecker authenticateChecker;
  @Autowired
  private QosSubscriptionValidator validator;
  @Autowired
  private SessionWithQosSubscriptionService service;
  @Autowired
  private DnnValidator dnnValidator;
  @Autowired
  private UserPlaneEventValidator userPlaneEventValidator;

  @Autowired
  private AlarmHelper alarmHelper;

  @Autowired
  private NefConfigValidator nefConfigValidator;

  @Override
  public Mono<SessionWithQoS> createSessionWithQoS(SessionWithQoS request,
      ServerWebExchange exchange) {
    if (log.isDebugEnabled()) {
      log.debug("[ACCESS] Create SessionWithQoS, request: {}.", PdpHelper.protect(request));
    }
    return Mono.fromSupplier(() ->  request)
        .map(req -> authenticateChecker.authenticate(request, exchange))
        .map(nefConfigValidator::validateNefConfigurationApiRootsAvailable)
        .map(validator::validate)
        .map(dnnValidator::validate)
        .map(userPlaneEventValidator::validate)
        .flatMap(context -> service.createSessionWithQosSubscription(context))
        .doOnError(throwable ->  printErrorLog(throwable, "create"))
        .doOnSuccess(
            response -> {
              handleSuccessResponse(response, "Create");
              exchange.getResponse().getHeaders().add(HttpHeaders.LOCATION, response.getSelf());
            });
  }

  @Override
  public Mono<SessionWithQoS> patchSessionWithQoS(JsonNode request, String sessionId,
      ServerWebExchange exchange) {
    log.debug("[ACCESS] Patch SessionWithQoS, sessionId: {}.", sessionId);
    return Mono.fromSupplier(() ->  request)
        .map(req -> authenticateChecker.authenticate(request, sessionId, exchange))
        .map(nefConfigValidator::validateNefConfigurationApiRootsAvailable)
        .map(validator::validate)
        .map(userPlaneEventValidator::validate)
        .flatMap(context -> service.patchSessionWithQosSubscription(context))
        .doOnError(throwable ->  printErrorLog(throwable, "patch"))
        .doOnSuccess(
            response -> {
              handleSuccessResponse(response, "Patch");
              exchange.getResponse().getHeaders().add(HttpHeaders.LOCATION, response.getSelf());
            });
  }

  @Override
  public Mono<SessionWithQoS> getSessionWithQoS(String sessionId, ServerWebExchange exchange) {
    log.debug("[ACCESS] Get SessionWithQoS, sessionId: {}.", sessionId);
    return Mono.fromSupplier(() -> sessionId)
        .map(req -> authenticateChecker.authenticate(sessionId, exchange))
        .map(validator::validate)
        .flatMap(context -> service.getSessionWithQosSubscription(
                    context.getSubId(), context.getScId(), context.getSpId(), context.getAppId()))
        .doOnError(throwable -> printErrorLog(throwable, "get"))
        .doOnSuccess(response -> handleSuccessResponse(response, "Get"));
  }

  @Override
  public Mono<Void> deleteSessionWithQoS(String sessionId, ServerWebExchange exchange) {
    log.debug("[ACCESS] Delete SessionWithQoS, sessionId: {}.", sessionId);
    return Mono.fromSupplier(() -> sessionId)
        .map(req -> authenticateChecker.authenticate(sessionId, exchange))
        .map(nefConfigValidator::validateNefConfigurationApiRootsAvailable)
        .map(validator::validate)
        .flatMap(context -> service
            .deleteSessionWithQosSubscription(context.getSubId(), context.getScId(),
                context.getSpId(),
                context.getAppId()))
        .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
        .doOnError(throwable ->  printErrorLog(throwable, "delete"))
        .doOnSuccess(
            response -> {
              log.debug("[ACCESS] Delete SessionWithQoS successfully, sessionId: {}.", sessionId);
              alarmHelper.ceaseDbAlarm();
            });
  }

  private void handleSuccessResponse(SessionWithQoS response, String action) {
    if (log.isDebugEnabled()) {
      log.debug("[ACCESS] {} SessionWithQoS successfully, response: {}.", action,
          PdpHelper.protect(response));
    }
    alarmHelper.ceaseDbAlarm();
  }

  private void printErrorLog(Throwable throwable, String action) {
    LogHelper.error(log, throwable, Op.str("[ACCESS] Fail to {} SessionWithQoS", action));
  }

}
