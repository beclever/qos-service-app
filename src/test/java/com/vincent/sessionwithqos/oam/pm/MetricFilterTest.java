package com.vincent.sessionwithqos.oam.pm;

import static com.vincent.sessionwithqos.common.constants.Constants.AF_SESSION_WITH_MONTE_CALLBACK_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.AF_SESSION_WITH_QOS_CALLBACK_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.NBI_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.NBI_SESSIONS_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.REQUEST_ID;
import static com.vincent.sessionwithqos.common.constants.Constants.TRACE_ID;
import static com.vincent.sessionwithqos.oam.pm.label.Resource.QOS_SUB;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.common.support.LatencyCache;
import com.vincent.sessionwithqos.oam.pm.label.Operation;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.MDC;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class MetricFilterTest {

  @Mock private MetricService metricService;
  @InjectMocks private MetricFilter metricFilter;

  @Mock private ServerWebExchange exchange;
  @Mock private WebFilterChain chain;
  @Mock private ServerHttpRequest request;
  @Mock private ServerHttpResponse response;
  @Mock private RequestPath requestPath;
  @Mock private HttpHeaders httpHeaders;
  @Mock private HttpHeaders reqHttpHeaders;
  @Mock private DataBufferFactory dataBufferFactory;
  @Mock private LatencyCache latencyCache;

  private String originator = "originator";

  @Before
  public void setUp() throws Exception {
    when(exchange.getRequest()).thenReturn(request);
    when(exchange.getResponse()).thenReturn(response);
    when(request.getPath()).thenReturn(requestPath);
    when(request.getHeaders()).thenReturn(reqHttpHeaders);
    when(chain.filter(exchange)).thenReturn(Mono.empty());
  }

  @After
  public void tearDown() throws Exception {}

  @Test
  public void test_eees_sessionwithqos_create_requests_recv() {
    when(request.getMethodValue()).thenReturn(HttpMethod.POST.name());
    when(response.getRawStatusCode()).thenReturn(HttpStatus.NO_CONTENT.value());
    when(response.getStatusCode()).thenReturn(HttpStatus.NO_CONTENT);
    when(requestPath.pathWithinApplication())
        .thenReturn(
            PathContainer.parsePath(
                NBI_BASE_PATH + NBI_SESSIONS_PATH, PathContainer.Options.HTTP_PATH));

    StepVerifier.create(metricFilter.filter(exchange, chain)).verifyComplete();

    verify(metricService).countRequestsRecv(eq(StreamFlow.EEESBOUND), anyIterable());
    verify(metricService)
        .countSuccResponseSent(eq(StreamFlow.EEESBOUND), anyIterable());
    verify(metricService)
        .recordDurationForRequestRecv(anyLong(), eq(StreamFlow.EEESBOUND), anyIterable());
    verify(metricService)
        .recordInternalDurationForRequestRecv(anyLong(), eq(Operation.POST), eq(QOS_SUB), eq(204));
    Assert.assertNotNull(MDC.get(REQUEST_ID));
  }

  @Test
  public void test_eees_sessionwithqos_patch_requests_recv() {

    when(request.getMethodValue()).thenReturn(HttpMethod.PATCH.name());
    when(response.getRawStatusCode()).thenReturn(HttpStatus.NO_CONTENT.value());
    when(response.getStatusCode()).thenReturn(HttpStatus.NO_CONTENT);
    when(requestPath.pathWithinApplication())
        .thenReturn(
            PathContainer.parsePath(
                NBI_BASE_PATH + NBI_SESSIONS_PATH + "/easId001",
                PathContainer.Options.HTTP_PATH));

    StepVerifier.create(metricFilter.filter(exchange, chain)).verifyComplete();

    verify(metricService).countRequestsRecv(eq(StreamFlow.EEESBOUND), anyIterable());
    verify(metricService)
        .countSuccResponseSent(eq(StreamFlow.EEESBOUND), anyIterable());
    verify(metricService)
        .recordDurationForRequestRecv(anyLong(), eq(StreamFlow.EEESBOUND), anyIterable());
    Assert.assertNotNull(MDC.get(REQUEST_ID));
  }

  @Test
  public void test_nef_qos_notify_requests_recv() {
//    when(requestPath.value()).thenReturn(AF_SESSION_WITH_QOS_CALLBACK_BASE_PATH + "/easId001");
    when(request.getMethodValue()).thenReturn(HttpMethod.POST.name());
    when(response.getRawStatusCode()).thenReturn(HttpStatus.NO_CONTENT.value());
    when(response.getStatusCode()).thenReturn(HttpStatus.NO_CONTENT);
    when(requestPath.pathWithinApplication())
        .thenReturn(
            PathContainer.parsePath(
                AF_SESSION_WITH_QOS_CALLBACK_BASE_PATH + "/easId001/9090",
                PathContainer.Options.HTTP_PATH));

    StepVerifier.create(metricFilter.filter(exchange, chain)).verifyComplete();

    verify(metricService).countRequestsRecv(eq(StreamFlow.NNEFQOSBOUND), anyIterable());
    verify(metricService)
        .countSuccResponseSent(eq(StreamFlow.NNEFQOSBOUND), anyIterable());
    verify(metricService)
        .recordDurationForRequestRecv(anyLong(), eq(StreamFlow.NNEFQOSBOUND), anyIterable());
    Assert.assertNotNull(MDC.get(REQUEST_ID));
  }

  @Test
  public void test_nef_monte_notify_requests_recv() {
    when(request.getMethodValue()).thenReturn(HttpMethod.POST.name());
    when(response.getRawStatusCode()).thenReturn(HttpStatus.NO_CONTENT.value());
    when(response.getStatusCode()).thenReturn(HttpStatus.NO_CONTENT);
    when(requestPath.pathWithinApplication())
        .thenReturn(
            PathContainer.parsePath(
                AF_SESSION_WITH_MONTE_CALLBACK_BASE_PATH + "/easId001/9090",
                PathContainer.Options.HTTP_PATH));

    StepVerifier.create(metricFilter.filter(exchange, chain)).verifyComplete();

    verify(metricService).countRequestsRecv(eq(StreamFlow.NNEFMONTEBOUND), anyIterable());
    verify(metricService)
        .countSuccResponseSent(eq(StreamFlow.NNEFMONTEBOUND), anyIterable());
    verify(metricService)
        .recordDurationForRequestRecv(anyLong(), eq(StreamFlow.NNEFMONTEBOUND), anyIterable());
    Assert.assertNotNull(MDC.get(REQUEST_ID));
  }

  @Test
  public void test_no_biz_requests_recv() {
    when(requestPath.pathWithinApplication())
        .thenReturn(
            PathContainer.parsePath("/non-function-url/xxxx",
                PathContainer.Options.HTTP_PATH));

    StepVerifier.create(metricFilter.filter(exchange, chain)).verifyComplete();

    verify(metricService, times(0)).countRequestsRecv(any(), anyIterable());
    verify(metricService, times(0))
        .countSuccResponseSent(any(), anyIterable());
    verify(metricService, times(0))
        .recordDurationForRequestRecv(anyLong(), any(), anyIterable());
    Assert.assertNull(MDC.get(TRACE_ID));
    Assert.assertNotNull(MDC.get(REQUEST_ID));
  }
}
