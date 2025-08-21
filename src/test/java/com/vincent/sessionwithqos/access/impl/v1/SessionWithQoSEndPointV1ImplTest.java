package com.vincent.sessionwithqos.access.impl.v1;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.access.support.AuthenticateChecker;
import com.vincent.sessionwithqos.access.support.DnnValidator;
import com.vincent.sessionwithqos.access.support.NefConfigValidator;
import com.vincent.sessionwithqos.access.support.QosSubscriptionValidator;
import com.vincent.sessionwithqos.access.support.UserPlaneEventValidator;
import com.vincent.sessionwithqos.business.api.SessionWithQosSubscriptionService;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.support.IpFilterRuleHelper;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.model.SessionWithQosSubIdContext;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.data.cassandra.CassandraReadTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class SessionWithQoSEndPointV1ImplTest {
  private final static String sessionId = "sessionId";
  private final static String scId = "scId";
  private final static String spId = "spId";
  private final static String appId = "appId";
  @Mock
  private AuthenticateChecker authenticateChecker;
  @Mock
  private QosSubscriptionValidator validator;
  @Mock
  private DnnValidator dnnValidator;
  @Mock
  private UserPlaneEventValidator userPlaneEventValidator;
  @Mock
  private IpFilterRuleHelper ipFilterRuleHelper;
  @Mock
  private SessionWithQosSubscriptionService service;

  @Mock
  private NefConfigValidator nefConfigValidator;

  @InjectMocks
  private SessionWithQosEndPointV1Impl sessionWithQosEndPointV1Impl;

  //mock data

  @Mock
  private JsonNode sessionWithQosPatch;
  @Mock
  private SessionWithQosContext context;
  @Mock
  private SessionWithQosPatchContext patchContext;
  @Mock
  private ServerWebExchange exchange;
  @Mock
  private Exception exception;

  @Mock
  private SessionWithQosSubIdContext subIdContext;


  @Mock
  AlarmHelper alarmHelper;
  private SessionWithQoS sessionWithQoS = new SessionWithQoS();
  @Before
  public void before() throws Exception {

    //create
    when(authenticateChecker.authenticate(sessionWithQoS, exchange))
        .thenReturn(context);
    when(authenticateChecker.authenticate(sessionWithQosPatch, sessionId, exchange))
        .thenReturn(patchContext);
    when(validator.validate(context)).thenReturn(context);
    when(dnnValidator.validate(context)).thenReturn(context);
    when(userPlaneEventValidator.validate(context)).thenReturn(context);
    when(validator.validate(patchContext)).thenReturn(patchContext);
    when(nefConfigValidator.validateNefConfigurationApiRootsAvailable(context)).thenReturn(context);
    when(nefConfigValidator.validateNefConfigurationApiRootsAvailable(patchContext)).thenReturn(patchContext);
    when(nefConfigValidator.validateNefConfigurationApiRootsAvailable(subIdContext)).thenReturn(subIdContext);

    when(service.createSessionWithQosSubscription(context))
        .thenReturn(Mono.just(sessionWithQoS));
    when(service.patchSessionWithQosSubscription(patchContext))
        .thenReturn(Mono.just(sessionWithQoS));
    ServerHttpResponse response = mock(ServerHttpResponse.class);
    when(exchange.getResponse()).thenReturn(response);
    when(response.getHeaders()).thenReturn(new HttpHeaders());

    //patch
    when(userPlaneEventValidator.validate(patchContext)).thenReturn(patchContext);

    //get
    when(subIdContext.getSubId()).thenReturn(sessionId);
    when(subIdContext.getScId()).thenReturn(scId);
    when(subIdContext.getSpId()).thenReturn(spId);
    when(subIdContext.getAppId()).thenReturn(appId);
    when(authenticateChecker.authenticate(sessionId, exchange))
        .thenReturn(subIdContext);
    when(validator.validate(subIdContext)).thenReturn(subIdContext);
    when(service.getSessionWithQosSubscription(sessionId, scId, spId, appId))
        .thenReturn(Mono.just(sessionWithQoS));

    //delete
    when(service.deleteSessionWithQosSubscription(sessionId, scId, spId, appId))
        .thenReturn(Mono.empty());

    doNothing().when(alarmHelper).ceaseDbAlarm();
  }

  @Test
  public void testCreateSessionWithQos() {
    StepVerifier.create(sessionWithQosEndPointV1Impl.createSessionWithQoS(sessionWithQoS, exchange))
        .expectNext(sessionWithQoS)
        .verifyComplete();
  }

  @Test
  public void testCreateSessionWithQos_exception() {
    when(service.createSessionWithQosSubscription(context))
        .thenReturn(Mono.error(exception));
    StepVerifier.create(sessionWithQosEndPointV1Impl.createSessionWithQoS(sessionWithQoS, exchange))
        .expectErrorMatches(ex -> exception == ex).verify();
  }
  @Test
  public void testPatchSessionWithQos() {
    StepVerifier.create(sessionWithQosEndPointV1Impl.patchSessionWithQoS(sessionWithQosPatch, sessionId, exchange))
        .expectNext(sessionWithQoS)
        .verifyComplete();
  }

  @Test
  public void testPatchSessionWithQos_exception() {
    when(service.patchSessionWithQosSubscription(patchContext))
        .thenReturn(Mono.error(exception));
    StepVerifier.create(sessionWithQosEndPointV1Impl.patchSessionWithQoS(sessionWithQosPatch, sessionId, exchange))
        .expectErrorMatches(ex -> exception == ex).verify();
  }

  @Test
  public void testGetSessionWithQoS() {
    StepVerifier.create(sessionWithQosEndPointV1Impl.getSessionWithQoS(sessionId, exchange))
        .expectNext(sessionWithQoS)
        .verifyComplete();
  }

  @Test
  public void testGetSessionWithQoS_exception() {
    when(service.getSessionWithQosSubscription(sessionId, scId, spId, appId))
        .thenReturn(Mono.error(exception));
    StepVerifier.create(sessionWithQosEndPointV1Impl.getSessionWithQoS(sessionId, exchange))
        .expectErrorMatches(ex -> exception == ex).verify();
  }

  @Test
  public void testDeleteSessionWithQos() {
    StepVerifier.create(sessionWithQosEndPointV1Impl.deleteSessionWithQoS(sessionId, exchange))
        .verifyComplete();
  }

  @Test
  public void testDeleteSessionWithQos_exception() {
    when(service.deleteSessionWithQosSubscription(sessionId, scId, spId, appId))
        .thenReturn(Mono.error(exception));
    StepVerifier.create(sessionWithQosEndPointV1Impl.deleteSessionWithQoS(sessionId, exchange))
        .expectErrorMatches(ex -> exception == ex).verify();
  }

  @Test
  public void testCreateSessionWithQosForDBAccessError() {
    final boolean wasDataPresent = true;
    final String errorMessage = "Cassandra Error";
    final Throwable cause = mock(Throwable.class);
    when(service.createSessionWithQosSubscription(context))
        .thenReturn(Mono.error(new CassandraReadTimeoutException(wasDataPresent, errorMessage, cause)));

    StepVerifier.create(sessionWithQosEndPointV1Impl.createSessionWithQoS(sessionWithQoS, exchange))
        .expectErrorMatches(
            e -> {
              Assert.assertEquals(CassandraReadTimeoutException.class, e.getClass());
              return true;
            })
        .verify();
  }

  @Test
  public void testCreateSessionWithQosForCeaseDbAlarm() {
    sessionWithQosEndPointV1Impl.createSessionWithQoS(sessionWithQoS, exchange).block();
    verify(alarmHelper, times(1)).ceaseDbAlarm();
  }

  @Test
  public void testGetSessionWithQosForCeaseDbAlarm() {
    sessionWithQosEndPointV1Impl.getSessionWithQoS(sessionId, exchange).block();
    verify(alarmHelper, times(1)).ceaseDbAlarm();
  }

  @Test
  public void testPatchSessionWithQosForCeaseDbAlarm() {
    sessionWithQosEndPointV1Impl.patchSessionWithQoS(sessionWithQosPatch, sessionId, exchange).block();
    verify(alarmHelper, times(1)).ceaseDbAlarm();
  }

  @Test
  public void deletePatchSessionWithQosForCeaseDbAlarm() {
    sessionWithQosEndPointV1Impl.deleteSessionWithQoS(sessionId, exchange).block();
    verify(alarmHelper, times(1)).ceaseDbAlarm();
  }

  @Test
  public void testNefConfigUnavailable() {
    when(nefConfigValidator.validateNefConfigurationApiRootsAvailable(context)).thenThrow(generateNefConfigException());
    when(nefConfigValidator.validateNefConfigurationApiRootsAvailable(patchContext)).thenThrow(generateNefConfigException());
    when(nefConfigValidator.validateNefConfigurationApiRootsAvailable(subIdContext)).thenThrow(generateNefConfigException());

    StepVerifier.create(sessionWithQosEndPointV1Impl.createSessionWithQoS(sessionWithQoS, exchange))
        .expectErrorMatches(this::isBackEndError)
        .verify();

    StepVerifier.create(sessionWithQosEndPointV1Impl.deleteSessionWithQoS(sessionId, exchange))
        .expectErrorMatches(this::isBackEndError)
        .verify();

    StepVerifier.create(sessionWithQosEndPointV1Impl.patchSessionWithQoS(sessionWithQosPatch, sessionId, exchange))
            .expectErrorMatches(this::isBackEndError)
            .verify();
  }

  private boolean isBackEndError(Throwable e) {
    return e instanceof BusinessException
            && CommonReasonCode.BACKEND_SERVICE_ERROR.equals(((BusinessException) e).getReasonCode());
  }

  private BusinessException generateNefConfigException() {
    return new BusinessException(
            CommonReasonCode.BACKEND_SERVICE_ERROR, ErrorMsgConstants.NEF_INCORRECT_CONFIG);
  }
}
