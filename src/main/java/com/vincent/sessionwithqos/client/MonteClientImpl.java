
package com.vincent.sessionwithqos.client;

import static com.vincent.sessionwithqos.common.constants.Constants.NF_CONGESTION;
import static com.vincent.sessionwithqos.common.constants.Constants.TRAFFIC_LOG_TAG;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.NEF_MONTE_SUB_FAIL;
import static com.vincent.sessionwithqos.common.model.BusinessReasonCode.INTERNAL_SERVER_ERROR;
import static com.vincent.sessionwithqos.util.UrlPathGenerator.getNefMontePath;
import static com.vincent.nef.pseudonymize.util.PdpHelper.protect;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.MediaType.APPLICATION_JSON;

.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.access.support.NefAuthorizationHeaderBuilder;
import com.vincent.sessionwithqos.access.support.NefConfigValidator;
import com.vincent.sessionwithqos.client.support.ApiRootBlackListManager;
import com.vincent.sessionwithqos.client.support.FailOverHelper;
import com.vincent.sessionwithqos.common.configuration.NefConfiguration;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.support.MonteSender;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.model.monte.MonitoringEventSubscription;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.oam.fm.AlarmType;
import com.vincent.sessionwithqos.util.LogHelper;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class MonteClientImpl implements MonteClient {

  protected static final String TAG = TRAFFIC_LOG_TAG;
  public static final AlarmType ALARM_TYPE = AlarmType.NEF_MONTE_CONNECTION_ERROR;
  @Autowired private MonteSender monteSender;
  @Autowired private NefAuthorizationHeaderBuilder nefAuthorizationHeaderBuilder;

  @Autowired private FailOverHelper failoverHelper;

  @Autowired private AlarmHelper alarmHelper;

  @Autowired private ApiRootBlackListManager apiRootManager;

  @Autowired private NefConfigValidator nefConfigValidator;

  @Override
  public Mono<MonitoringEventSubscription> subscribe(MonitoringEventSubscription request) {
    return Mono.fromSupplier(() -> getRequestBuilder(null, POST, request))
        .flatMap(
            requestBuilder ->
                failoverHelper
                    .sendWithFailover(requestBuilder, subscribeToMonte())
                    .map(this::handleResponseForSubscription)
                    .onErrorResume(e -> constructErrorResponse()))
        .doOnSuccess(
            resp -> {
              if (log.isDebugEnabled()) {
                log.debug("{} Subscribe to monte successfully. response:{}", TAG, protect(resp));
              }
            });
  }

  private <T> Function<ClientRequest<T>,
      Mono<ClientResponse<MonitoringEventSubscription>>> subscribeToMonte() {
    return client ->
        Mono.fromSupplier(
                () -> client)
            .flatMap(
                request ->
                    monteSender
                        .post(request, MonitoringEventSubscription.class)
                        .transform(apiRootManager.feedback(request))
                        .doOnError(
                            error -> {
                              String message = Op.str("{} Fail to subscribe to monte", TAG);
                              LogHelper.error(log, error, message);
                              alarmHelper.raiseNefConnAlarm(error, ALARM_TYPE, client.getApiRoot());
                            })
                        .doOnSuccess(response -> checkResponse(response, client.getApiRoot())));
  }

  @Override
  public Mono<Void> deleteSubscribe(String nefMonteSubId) {
    return Mono.fromSupplier(() ->
        getRequestBuilder(nefMonteSubId, DELETE, null))
        .flatMap(requestBuilder -> Mono.just(requestBuilder.build()))
        .flatMap(
            client ->
                withAlarmHandler(monteSender.delete(client)
                    .transform(apiRootManager.feedback(client)), client.getApiRoot())
                    .flatMap(this::handleDeleteNefMonteResponse)
                    .then());
  }

  private <T> ClientRequest.Builder<T> getRequestBuilder(
      String monteSubId, HttpMethod method, final T body) {
    List<String> apiRootList = NefConfiguration.getNefApiRoots();
    nefConfigValidator.validateNefApiRoots(apiRootList);
    List<String> availableApiRoots = apiRootManager.getAvailableApiRoot(apiRootList);

    String consumerId = NefConfiguration.getMonteConsumerId();
    nefConfigValidator.validateNefConsumerId(
        consumerId, "incorrect NEF Monte consumer id of configuration");

    return new ClientRequest.Builder<T>()
        .httpMethod(method)
        .path(getNefMontePath(consumerId, monteSubId))
        .headers(buildHeaders())
        .mediaType(APPLICATION_JSON.toString())
        .apiRootList(availableApiRoots)
        .body(body);
  }

  private Map<String, String> buildHeaders() {
    return nefAuthorizationHeaderBuilder.buildMonteAuthorizationHeader();
  }

  private MonitoringEventSubscription handleResponseForSubscription(
      ClientResponse<MonitoringEventSubscription> response) {
    if (response.getHttpStatus() == CREATED) {
      return response.getBody();
    }
    throw constructErrorException();
  }

  private <T> Mono<T> handleDeleteNefMonteResponse(ClientResponse<T> response) {
    if (response.getHttpStatus().is2xxSuccessful() || response.getHttpStatus() == NOT_FOUND) {
      return Mono.empty();
    }
    return constructErrorResponse();
  }

  private <T> Mono<T> constructErrorResponse() {
    return Mono.error(constructErrorException());
  }

  private BusinessException constructErrorException() {
    return new BusinessException(INTERNAL_SERVER_ERROR, NEF_MONTE_SUB_FAIL);
  }

  protected <T> void checkResponse(ClientResponse<T> response, String url) {
    if (response.getHttpStatus() != SERVICE_UNAVAILABLE) {
      alarmHelper.ceaseNefConnAlarm(ALARM_TYPE, url);
      return;
    }
    if (NF_CONGESTION.equals(response.getProblemCause())) {
      // 503 response from NEF
      alarmHelper.ceaseNefConnAlarm(ALARM_TYPE, url);
      return;
    }
    // 503 response from istio
    alarmHelper.raiseNefConnAlarm(ALARM_TYPE, url);
  }

  private <T> Mono<ClientResponse<T>> withAlarmHandler(Mono<ClientResponse<T>> mono, String url) {
    return mono.doOnError(e -> alarmHelper.raiseNefConnAlarm(e, ALARM_TYPE, url))
        .doOnSuccess(response -> this.checkResponse(response, url));
  }
}
