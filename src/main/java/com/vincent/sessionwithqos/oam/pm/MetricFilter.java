package com.vincent.sessionwithqos.oam.pm;

import static com.vincent.sessionwithqos.common.constants.Constants.ATTR_START_TIME;
import static com.vincent.sessionwithqos.common.constants.Constants.NBI_REQ_PATH_PATTERNS;
import static com.vincent.sessionwithqos.common.constants.Constants.REQUEST_ID;
import static com.vincent.sessionwithqos.common.constants.Constants.SBI_REQ_PATH_PATTERNS;
import static com.vincent.sessionwithqos.common.constants.Constants.TRACE_ID;
import static com.vincent.sessionwithqos.common.util.TraceIdUtils.getTraceId;

.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.support.LatencyCache;
import com.vincent.sessionwithqos.common.util.MetricUtil;
import com.vincent.sessionwithqos.common.util.TraceIdUtils;
import com.vincent.sessionwithqos.oam.pm.label.Operation;
import io.micrometer.core.instrument.Tag;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

@Slf4j
@Component
@Order(-10)
public class MetricFilter implements WebFilter {

  @Autowired
  private MetricService metricService;
  @Autowired
  private LatencyCache latencyCache;

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    MDC.clear();
    long startTime = System.currentTimeMillis();
    exchange.getAttributes().put(ATTR_START_TIME, startTime);
    PathContainer pathContainer = exchange.getRequest().getPath().pathWithinApplication();
    String traceId;
    boolean traceLog;
    if (Op.any(NBI_REQ_PATH_PATTERNS, pathPattern -> pathPattern.matches(pathContainer))) {
      traceLog = true;
      traceId = getTraceId(exchange);
    } else {
      traceLog = Op.any(SBI_REQ_PATH_PATTERNS, pathPattern -> pathPattern.matches(pathContainer));
      traceId = TraceIdUtils.getUuidWithoutHyphen();
    }

    exchange.getAttributes().put(REQUEST_ID, traceId);
    MDC.put(REQUEST_ID, traceId);
    Mono<Void> mono = chain.filter(exchange)
        .doFinally(signalType -> recordMetrics(exchange, startTime, traceId))
        .contextWrite(Context.of(REQUEST_ID, traceId, ATTR_START_TIME, startTime));
    if (traceLog) {
      MDC.put(TRACE_ID, traceId);
      return mono.contextWrite(Context.of(TRACE_ID, traceId));
    }
    return mono;
  }

  private void recordMetrics(ServerWebExchange exchange, long startTime, String traceId) {
    MetricEntity metricEntity = MetricUtil.getMetricEntity(exchange);
    if (metricEntity.getStreamFlow() == StreamFlow.UNKNOWN_API) {
      return;
    }
    long latency = System.currentTimeMillis() - startTime;
    metricService.countRequestsRecv(
        metricEntity.getStreamFlow(), MetricUtil.getReqRecvTags(metricEntity));
    HttpStatus httpStatus = exchange.getResponse().getStatusCode();
    if (httpStatus != null && httpStatus.is2xxSuccessful()) {
      metricService.countSuccResponseSent(
          metricEntity.getStreamFlow(), MetricUtil.getRespSentTags(metricEntity));
    } else {
      metricService.countUnsuccResponseSent(
          metricEntity.getStreamFlow(), MetricUtil.getUnsuccResponseSentTags(metricEntity));
    }

    List<Tag> durationRecvTags = MetricUtil.getDurationRecvTags(metricEntity);
    metricService.recordDurationForRequestRecv(
        latency, metricEntity.getStreamFlow(), durationRecvTags);

    if (metricEntity.isNeedRecordInternalDuration()) {
      recordInternalDurationMetric(traceId, metricEntity.getMetricTags(), latency);
    }
  }


  private void recordInternalDurationMetric(
      String requestId, MetricTags metricTags, long latency) {
    long internalLatency = latencyCache.getInternalLatency(requestId, latency);
    Operation operation = Operation.valueOf(metricTags.getOperation());
    metricService.recordInternalDurationForRequestRecv(
        internalLatency,
        operation,
        metricTags.getResource(),
        metricTags.getStatusCode());
  }
}
