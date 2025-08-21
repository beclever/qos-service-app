package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.common.model.BusinessReasonCode.FORBIDDEN;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.util.ExceptionCapture;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;

@RunWith(MockitoJUnitRunner.class)
public class AuthenticateCheckerTest {

  @InjectMocks
  private AuthenticateChecker checker;
  @Mock
  private JsonNode sessionPatch;

  @Mock
  private ServerWebExchange exchange;
  @Mock
  private HttpHeaders headers;
  @Mock
  private ServerHttpRequest request;

  private String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";
  private static final String HEADER_SC = "scid";
  private static final String HEADER_SP = "spid";
  private static final String HEADER_APP = "appid";
  private String spId = "spId";
  private String scId = "ees-sessionwithqos-NBI";
  private String essScId = "EES_SessionWithQoS";
  private String appId = "appId";

  @Before
  public void setUp() throws Exception {
    when(exchange.getRequest()).thenReturn(request);
    when(request.getHeaders()).thenReturn(headers);
    when(headers.getFirst(HEADER_SC)).thenReturn(scId);
    when(headers.getFirst(HEADER_SP)).thenReturn(spId);
    when(headers.getFirst(HEADER_APP)).thenReturn(appId);
  }

  @After
  public void tearDown() throws Exception {
  }

  @Test
  public void authenticate_patch() {
    SessionWithQosPatchContext patchContext = checker
        .authenticate(sessionPatch, sessionId, exchange);
    assertEquals(sessionPatch, patchContext.getRequest());
    assertEquals(sessionId, patchContext.getSubId());
    assertEquals(essScId, patchContext.getScId());
    assertEquals(spId, patchContext.getSpId());
    assertEquals(appId, patchContext.getAppId());
  }

  @Test
  public void authenticate_patch_fail() {
    when(headers.getFirst(HEADER_SC)).thenReturn("error sc ID");
    ExceptionCapture.on(()-> checker.authenticate(sessionPatch, sessionId, exchange))
        .expect(BusinessException.class, e-> assertEquals(FORBIDDEN, e.getReasonCode()));
  }

}