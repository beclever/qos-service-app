package com.vincent.sessionwithqos.common.util;

import org.junit.Assert;
import org.junit.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

public class TraceIdUtilsTest {

  @Test
  public void getTraceIdHeader() {
    MockServerHttpRequest request =
        MockServerHttpRequest.get("/")
            .header(TraceIdUtils.getTraceIdHeaderKey(), "trace-id-value")
            .build();
    MockServerWebExchange exchange = MockServerWebExchange.from(request);
    Assert.assertEquals("trace-id-value", TraceIdUtils.getTraceId(exchange));

//    String traceId2 = TraceIdUtils.getTraceId(exchange, false);
//    assertRandomTraceId(traceId2);
  }

  @Test
  public void generateTraceId() {
    MockServerHttpRequest request = MockServerHttpRequest.get("/").build();
    MockServerWebExchange exchange = MockServerWebExchange.from(request);
    assertRandomTraceId(TraceIdUtils.getTraceId(exchange));
  }

  public void assertRandomTraceId(String traceId){
    Assert.assertNotNull(traceId);
    Assert.assertEquals(32, traceId.length());
    Assert.assertTrue("Wrong trace id:"+traceId, traceId.matches("[0-9a-f]{32}"));
  }
}
