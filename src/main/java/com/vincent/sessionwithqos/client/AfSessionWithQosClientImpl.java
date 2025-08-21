
package com.vincent.sessionwithqos.client;

import static com.vincent.sessionwithqos.common.constants.Constants.APPLICATION_MERGE_PATCH_JSON;
import static com.vincent.sessionwithqos.common.constants.Constants.NF_CONGESTION;
import static com.vincent.sessionwithqos.common.constants.Constants.TRAFFIC_LOG_TAG;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.NEF_QOS_SUB_FAIL;
import static com.vincent.sessionwithqos.common.model.BusinessReasonCode.INTERNAL_SERVER_ERROR;
import static com.vincent.sessionwithqos.util.UrlPathGenerator.getNefQosPath;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.MediaType.APPLICATION_JSON;

import com.vincent.sessionwithqos.access.support.NefAuthorizationHeaderBuilder;
import com.vincent.sessionwithqos.access.support.NefConfigValidator;
import com.vincent.sessionwithqos.client.support.ApiRootBlackListManager;
import com.vincent.sessionwithqos.client.support.FailOverHelper;
import com.vincent.sessionwithqos.common.configuration.NefConfiguration;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.support.AfSessionWithQosSender;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.oam.fm.AlarmType;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class AfSessionWithQosClientImpl implements AfSessionWithQosClient {

  @Autowired private AfSessionWithQosSender afSessionWithQosSender;
  @Autowired private NefAuthorizationHeaderBuilder nefAuthorizationHeaderBuilder;

  @Autowired private FailOverHelper failoverHelper;

  @Autowired private ApiRootBlackListManager apiRootManager;

  @Autowired private AlarmHelper alarmHelper;

  @Autowired private NefConfigValidator nefConfigValidator;

  @Override
  public Mono<AfSessionWithQoSSubscription> subscribe(AfSessionWithQoSSubscription request) {
    return Mono.fromSupplier(
            () -> getClientRequestBuilder(null, POST, APPLICATION_JSON.toString(), request))
        .flatMap(
            requestBuilder ->
                failoverHelper
                    .sendWithFailover(requestBuilder, subscribeToNefQos())
                    .map(this::handleResponseForSubscribe)
                    .onErrorResume(e -> constructErrorResponse()))
        .doOnSuccess(
            resp -> {
              if (log.isDebugEnabled()) {
                log.debug("{} Subscribe to nefQos successfully, response: {}", TRAFFIC_LOG_TAG,
                    PdpHelper.protect(resp));
              }
            });
  }

  private <T> Function<ClientRequest<T>,
      Mono<ClientResponse<AfSessionWithQoSSubscription>>> subscribeToNefQos() {
    return clientRequest ->
        Mono.fromSupplier(
                () -> clientRequest)
            .flatMap(
                request ->
                    afSessionWithQosSender
                        .post(request, AfSessionWithQoSSubscription.class)
                        .transform(apiRootManager.feedback(request))
                        .doOnError(
                            throwable -> {
                              log.error(
                                  "{} Subscribe to nef-qos error, message: {}.", TRAFFIC_LOG_TAG,
                                  throwable.getMessage());
                              if (log.isDebugEnabled()) {
                                log.error("{} Subscribe to nef-qos error.", TRAFFIC_LOG_TAG,
                                    throwable);
                              }
                              alarmHelper.raiseNefConnAlarm(throwable,
                                  AlarmType.NEF_QOS_CONNECTION_ERROR, clientRequest.getApiRoot());
                            })
                        .doOnSuccess(response -> checkResponse(response,
                            clientRequest.getApiRoot())));
  }

  @Override
  public Mono<AfSessionWithQoSSubscription> patchSubscribe(String nefQosSubId, JsonNode request) {
    return Mono.fromSupplier(() ->
        getClientRequestBuilder(nefQosSubId, PATCH, APPLICATION_MERGE_PATCH_JSON, request))
        .flatMap(requestBuilder -> Mono.just(requestBuilder.build())
            .flatMap(clientRequest ->
                withAlarmHandler(
                    afSessionWithQosSender.patch(
                        clientRequest, AfSessionWithQoSSubscription.class)
                        .transform(apiRootManager.feedback(clientRequest)),
                    clientRequest.getApiRoot())
                    .flatMap(this::handleResponseForPatchSubscribe)));
  }

  @Override
  public Mono<Void> deleteSubscribe(String nefQosSubId) {
    return Mono.fromSupplier(() ->
        getClientRequestBuilder(nefQosSubId, DELETE, APPLICATION_JSON.toString(), null))
        .flatMap(requestBuilder -> Mono.just(requestBuilder.build())
            .flatMap(clientRequest ->
                withAlarmHandler(
                    afSessionWithQosSender.delete(clientRequest)
                        .transform(apiRootManager.feedback(clientRequest)),
                    clientRequest.getApiRoot())
                    .flatMap(this::handleResponseForDeletion)
                    .then()));
  }

  private AfSessionWithQoSSubscription handleResponseForSubscribe(
      ClientResponse<AfSessionWithQoSSubscription> response) {
    if (!response.getHttpStatus().is2xxSuccessful()) {
      throw constructErrorException();
    }
    return response.getBody();
  }

  private <T> Mono<T> handleResponseForPatchSubscribe(ClientResponse<T> response) {
    if (!response.getHttpStatus().is2xxSuccessful()) {
      return constructErrorResponse();
    }
    return Mono.just(response.getBody());
  }

  private <T> Mono<T> handleResponseForDeletion(ClientResponse<T> response) {
    if (!response.getHttpStatus().is2xxSuccessful()
        && response.getHttpStatus() != HttpStatus.NOT_FOUND) {
      return constructErrorResponse();
    }
    return Mono.empty();
  }

  private <T> Mono<T> constructErrorResponse() {
    return Mono.error(constructErrorException());
  }

  private BusinessException constructErrorException() {
    return new BusinessException(INTERNAL_SERVER_ERROR, NEF_QOS_SUB_FAIL);
  }

  private <T> ClientRequest.Builder<T> getClientRequestBuilder(
      String nefQosSubId, HttpMethod method, String mediaType, final T body) {
    List<String> apiRootList = NefConfiguration.getNefApiRoots();
    nefConfigValidator.validateNefApiRoots(apiRootList);
    List<String> availableApiRoots = apiRootManager.getAvailableApiRoot(apiRootList);

    String consumerId = NefConfiguration.getQosConsumerId();
    nefConfigValidator.validateNefConsumerId(
            consumerId, "incorrect NEF QoS consumer id of configuration");

    return new ClientRequest.Builder<T>()
        .httpMethod(method)
        .path(getNefQosPath(consumerId, nefQosSubId))
        .headers(buildHeaders())
        .mediaType(mediaType)
        .apiRootList(availableApiRoots)
        .body(body);
  }

  private Map<String, String> buildHeaders() {
    return nefAuthorizationHeaderBuilder.buildNefQosAuthorizationHeader();
  }

  protected <T> void checkResponse(ClientResponse<T> response, String url) {
    if (HttpStatus.SERVICE_UNAVAILABLE != response.getHttpStatus()) {
      alarmHelper.ceaseNefConnAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, url);
      return;
    }
    if (NF_CONGESTION.equals(response.getProblemCause())) {
      // 503 response from NEF
      alarmHelper.ceaseNefConnAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, url);
      return;
    }
    // 503 response from istio
    alarmHelper.raiseNefConnAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, url);
  }

  private <T> Mono<ClientResponse<T>> withAlarmHandler(Mono<ClientResponse<T>> mono, String url) {
    return mono.doOnError(
            e -> alarmHelper.raiseNefConnAlarm(e, AlarmType.NEF_QOS_CONNECTION_ERROR, url))
        .doOnSuccess(response -> this.checkResponse(response, url));
  }
}
