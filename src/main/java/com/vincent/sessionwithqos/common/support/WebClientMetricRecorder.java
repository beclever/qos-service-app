package com.vincent.sessionwithqos.common.support;

import static com.vincent.sessionwithqos.common.constants.Constants.NF_CONGESTION;
import static com.vincent.sessionwithqos.common.constants.Constants.NF_FAILOVER;
import static com.vincent.sessionwithqos.common.constants.Constants.REQUEST_ID;
import static com.vincent.sessionwithqos.common.constants.Constants.SYSTEM_FAILURE;
import static com.vincent.sessionwithqos.common.constants.Constants.TRACE_ID;

.ees.common.oam.overload.OverloadManager;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.oam.pm.MetricService;
import com.vincent.sessionwithqos.oam.pm.StreamFlow;
import com.vincent.sessionwithqos.oam.pm.label.Operation;
import com.vincent.sessionwithqos.oam.pm.label.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;

@Slf4j
public class WebClientMetricRecorder implements RequestInterceptor, ResponseInterceptor {

  private final MetricService metricService;
  private final LatencyCache latencyCache;
  private final StreamFlow streamFlow;
  private final Resource resource;

  private final OverloadManager overloadManager;

  public WebClientMetricRecorder(
      MetricService metricService,
      LatencyCache latencyCache,
      StreamFlow streamFlow,
      Resource resource,
      OverloadManager overloadManager) {
    this.metricService = metricService;
    this.latencyCache = latencyCache;
    this.streamFlow = streamFlow;
    this.resource = resource;
    this.overloadManager = overloadManager;
  }

  @Override
  public void onSentRequest(ClientRequest<?> clientRequest) {
    log.debug("Record request sent metric for request: {}.", getRequestId());
    overloadManager.recordOutgoingRequestSent();
    clientRequest.setStartTime(System.currentTimeMillis());
    metricService.countReqSent(streamFlow, Operation.of(clientRequest), resource);
  }

  @Override
  public void onError(ClientRequest<?> clientRequest, Throwable throwable) {
    log.warn("Fail to send request due to {} . Record internal error for metric.",
        ExceptionUtils.getMessage(throwable));
    ClientResponse<?> errorResponse = new ClientResponse<>();
    errorResponse.setClientRequest(clientRequest);
    errorResponse.setHttpStatus(HttpStatus.INTERNAL_SERVER_ERROR);
    onReceivedResponse(errorResponse);
  }

  @Override
  public void onReceivedResponse(ClientResponse<?> clientResponse) {
    overloadManager.recordOutgoingRequestFinished();
    ClientRequest<?> clientRequest = clientResponse.getClientRequest();
    clientRequest.setEndTime(System.currentTimeMillis());
    HttpStatus httpStatus = clientResponse.getHttpStatus();
    int statusCode = httpStatus.value();
    Operation operation = Operation.of(clientResponse.getClientRequest());
    if (httpStatus.is2xxSuccessful()) {
      metricService.countSuccResponseRecv(streamFlow, operation, resource);
    } else {
      metricService.countUnsuccResponseRecv(
          streamFlow, operation, resource, statusCode, getDetailedInfo(clientResponse));
    }
    long latency = clientRequest.getLatency();
    String traceId = getRequestId();
    log.debug("Response latency is {} ms for request: {}", latency, traceId);
    metricService.recordClientRttDuration(latency, streamFlow, operation, resource, statusCode);
    if (StringUtils.isEmpty(traceId)) {
      log.warn("Can not add latency to cache due to the traceId is miss for this request.");
      return;
    }
    latencyCache.addLatency(traceId, latency);
  }

  private String getDetailedInfo(ClientResponse<?> clientResponse) {
    String cause = clientResponse.getProblemCause();
    return Op.eqAny(cause, NF_CONGESTION, NF_FAILOVER, SYSTEM_FAILURE) ? cause : null;
  }

  private String getRequestId() {
    return Op.of(MDC.get(REQUEST_ID), () -> MDC.get(TRACE_ID));
  }
}
