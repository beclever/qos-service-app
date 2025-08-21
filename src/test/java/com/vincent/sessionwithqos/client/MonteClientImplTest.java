package com.vincent.sessionwithqos.client;

import static com.vincent.sessionwithqos.common.constants.Constants.MONTE_CALLBACK_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.NF_CONGESTION;
import static com.vincent.sessionwithqos.common.constants.Constants.SLASH;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.NEF_MONTE_SUB_FAIL;
import static com.vincent.sessionwithqos.common.model.BusinessReasonCode.INTERNAL_SERVER_ERROR;
import static com.vincent.sessionwithqos.util.CmConfigurationBuilder.mockFailOverErrorCode;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.HttpHeaders.LOCATION;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.MediaType.APPLICATION_JSON;

.common.fqdnblacklist.BlacklistConfig;
.common.fqdnblacklist.BlacklistFactory;
.common.fqdnblacklist.BlacklistService;
.ees.common.api.model.ProblemDetails;
import com.vincent.sessionwithqos.access.support.NefAuthorizationHeaderBuilder;
import com.vincent.sessionwithqos.access.support.NefConfigValidator;
import com.vincent.sessionwithqos.client.support.ApiRootBlackListManager;
import com.vincent.sessionwithqos.client.support.FailOverHelper;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.HttpError;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.sessionwithqos.common.support.MonteSender;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.model.monte.MonitoringEventSubscription;
import com.vincent.sessionwithqos.model.monte.MonitoringType;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.oam.fm.AlarmType;
import com.vincent.sessionwithqos.util.CmConfigurationBuilder;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import com.google.gson.Gson;
import java.lang.reflect.Field;
import java.net.ConnectException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.SneakyThrows;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class MonteClientImplTest {

  private final String eesSubId = "c23f2f40-e583-11ec-ba49-395067c29777_ees";
  private final String monteCustomerId = "qosCustomerId";
  private final String nefSubId = "c23f2f40-e583-11ec-ba49-395067c29777_nef";
  private final String nefApiRoot1 = "http://example1.com";
  private final String nefApiRoot2 = "http://example2.com";

  private final String authorization_key = "Authorization";
  private final String authorization_value = "pleaseletmepass";
  private String monteCustomerPwd = "monteCustomerPwd";
  private final String MONTE_SUB_PATH_PATH = "%s/3gpp-monitoring-event/v1/%s/subscriptions/%s";
  private final String MONTE_CREATE_PATH = "%s/3gpp-monitoring-event/v1/%s/subscriptions";

  private final String monteSubPathSelf =
      String.format(MONTE_SUB_PATH_PATH, "", monteCustomerId, nefSubId);
  private final String monteCreatePath =
      String.format(MONTE_CREATE_PATH, "", monteCustomerId);

  private final BlacklistService blacklist =
      BlacklistFactory.getBlacklistService(
          new BlacklistConfig.Builder().maxBlackedMillSeconds(500).oosThreshold(1).build());

  @Mock private Exception exception;
  @Mock private MonteSender monteSender;

  @Mock private NefAuthorizationHeaderBuilder nefAuthorizationHeaderBuilder;

  @Spy
  private ApiRootBlackListManager apiRootManager = new ApiRootBlackListManager();

  @Spy private FailOverHelper failoverHelper = new FailOverHelper();

  @Mock
  private  AlarmHelper alarmHelper;
  @InjectMocks private MonteClientImpl monteClient;

  @Before
  public void setUp() throws Exception {
    CmConfigurationBuilder.mockNefConfiguration(generateNefConfiguration());

    Map<String, String> authHeader = new HashMap<>();
    authHeader.put("Authorization", authorization_value);
    when(nefAuthorizationHeaderBuilder.buildMonteAuthorizationHeader())
        .thenReturn(authHeader);

    Field blacklistField = ApiRootBlackListManager.class.getDeclaredField("blacklistService");
    blacklistField.setAccessible(true);
    blacklistField.set(apiRootManager, blacklist);

    ReflectionTestUtils.setField(monteClient, "nefConfigValidator", new NefConfigValidator());
  }

  @After
  public void tearDown() throws Exception {}

  @Test
  public void subscribe() {
    MonitoringEventSubscription sub = generateSub();
    doAnswer(
            invocation -> {
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              assertEquals(authorization_value, request.getHeaders().get(authorization_key));
              assertEquals(nefApiRoot1 + monteCreatePath, request.getUrl());
              assertEquals(POST, request.getHttpMethod());
              assertEquals(APPLICATION_JSON.toString(), request.getHeader(CONTENT_TYPE));
              assertNotNull(request.getBody());
              return Mono.just(generateResponse(request));
            })
        .when(monteSender)
        .post(any(), eq(MonitoringEventSubscription.class));


    StepVerifier.create(monteClient.subscribe(sub))
        .expectNextMatches(
            actual -> {
              assertEquals(
                  sub.getNotificationDestination(), actual.getNotificationDestination());
              assertEquals(sub.getMonitoringType(), actual.getMonitoringType());
              assertEquals(nefApiRoot1 + monteSubPathSelf, actual.getSelf());
              verify(monteSender).post(any(), any());
              return true;
            })
        .verifyComplete();
  }

  @Test
  public void subscribe_with_handleNefMonteResponse_error() {
    MonitoringEventSubscription sub = generateSub();
    doAnswer(
            invocation -> {
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              return Mono.just(generateConnectionErrorResponse());
            })
        .when(monteSender)
        .post(any(), eq(MonitoringEventSubscription.class));


    StepVerifier.create(monteClient.subscribe(sub))
        .expectErrorMatches(
            e ->
                e instanceof BusinessException
                    && ((BusinessException) e).getReasonCode().equals(INTERNAL_SERVER_ERROR))
        .verify();

    verify(alarmHelper, times(1))
        .raiseNefConnAlarm(AlarmType.NEF_MONTE_CONNECTION_ERROR, nefApiRoot1);
  }

  @Test
  public void subscribeWithInternalException() {
    MonitoringEventSubscription sub = generateSub();
    AtomicInteger postInvocationCounter = new AtomicInteger(0);

    doAnswer(
        invocation -> {
          postInvocationCounter.incrementAndGet();
          ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
          Assert.assertEquals(authorization_value, request.getHeaders().get(authorization_key));
          Assert.assertEquals(nefApiRoot1 + monteCreatePath, request.getUrl());
          return Mono.error(new Exception("internal error"));
        })
        .when(monteSender)
        .post(any(), eq(MonitoringEventSubscription.class));

    StepVerifier.create(monteClient.subscribe(sub))
        .expectErrorMatches(
            e -> {
              Assert.assertEquals(NEF_MONTE_SUB_FAIL, e.getMessage());
              return true;
            })
        .verify();

    Assert.assertEquals(1, postInvocationCounter.get());
    verify(apiRootManager).feedback(any());

    verify(alarmHelper, times(1))
        .raiseNefConnAlarm(any(Throwable.class),
            eq(AlarmType.NEF_MONTE_CONNECTION_ERROR), eq(nefApiRoot1));

  }

  @Test
  @SneakyThrows
  public void subscribeWithConnectionErrorAndThenFailover() {
    mockFailOverHttpErrorCode();

    MonitoringEventSubscription sub = generateSub();

    AtomicInteger postInvocationCounter = new AtomicInteger(0);

    doAnswer(
        invocation -> {
          postInvocationCounter.incrementAndGet();
          ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
          Assert.assertEquals(authorization_value, request.getHeaders().get(authorization_key));
          if (postInvocationCounter.get() == 1) {
            Assert.assertEquals(nefApiRoot1 + monteCreatePath, request.getUrl());
            return Mono.error(new ConnectException("connect error"));
          } else if (postInvocationCounter.get() == 2) {
            Assert.assertEquals(nefApiRoot2 + monteCreatePath, request.getUrl());
            return Mono.just(generateResponse(request));
          }

          return Mono.just(generateResponse(request));
        })
        .when(monteSender)
        .post(any(), eq(MonitoringEventSubscription.class));

    StepVerifier.create(monteClient.subscribe(sub))
        .expectNextMatches(
            response -> {
              Assert.assertEquals(nefApiRoot2 + monteSubPathSelf , response.getSelf());
              Assert.assertEquals(
                  MonitoringType.PDN_CONNECTIVITY_STATUS, response.getMonitoringType());
              return true;
            })
        .verifyComplete();

    Assert.assertEquals(2, postInvocationCounter.get());

    TimeUnit.MILLISECONDS.sleep(300);

    Assert.assertTrue(blacklist.isMarked(nefApiRoot1));
    Assert.assertFalse(blacklist.isMarked(nefApiRoot2));
  }

  @Test
  public void subscribeWithResponse500ButHasNoApiRootForFailover() {
    mockFailOverHttpErrorCode();
    mockNefConfiguration(generateOneApiRootNefConfiguration());


    MonitoringEventSubscription sub = generateSub();

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(500));
    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    doAnswer(
        invocation -> {
          postInvocationCounter.incrementAndGet();
          ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
          Assert.assertEquals(authorization_value, request.getHeaders().get(authorization_key));
          Assert.assertEquals(nefApiRoot2 + monteCreatePath, request.getUrl());
          return Mono.just(clientResponse);
        })
        .when(monteSender)
        .post(any(), eq(MonitoringEventSubscription.class));

    StepVerifier.create(monteClient.subscribe(sub))
        .expectErrorMatches(
            e -> {
              Assert.assertTrue(e instanceof BusinessException);
              Assert.assertEquals(NEF_MONTE_SUB_FAIL, e.getMessage());
              return true;
            })
        .verify();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  private void mockFailOverHttpErrorCode() {
    mockFailOverErrorCode(genFailoverHttpErrorCodes());
  }

  @Test
  public void subscribeWithErrorConfiguration() {
    mockNefConfiguration(generateNoApiRootNefConfiguration());

    MonitoringEventSubscription sub = generateSub();

    StepVerifier.create(monteClient.subscribe(sub))
        .expectErrorMatches(this::isBackEndError)
        .verify();

    mockNefConfiguration(generateNoConsumerIdNefConfiguration());

    StepVerifier.create(monteClient.subscribe(sub))
        .expectErrorMatches(this::isBackEndError)
        .verify();

    mockNefConfiguration(null);

    StepVerifier.create(monteClient.subscribe(sub))
        .expectErrorMatches(this::isBackEndError)
        .verify();

    verify(monteSender, never()).post(any());
    verify(apiRootManager, never()).feedback(any());
  }

    private boolean isBackEndError(Throwable e) {
        return e instanceof BusinessException
             && CommonReasonCode.BACKEND_SERVICE_ERROR.equals(((BusinessException) e).getReasonCode());
    }

    @Test
  public void subscribeWithEmptyConsumerPwd() {
    MonitoringEventSubscription sub = generateSub();
    doAnswer(
            invocation -> {
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              assertEquals(authorization_value, request.getHeaders().get(authorization_key));
              assertEquals(nefApiRoot1 + monteCreatePath, request.getUrl());
              assertEquals(POST, request.getHttpMethod());
              assertEquals(APPLICATION_JSON.toString(), request.getHeader(CONTENT_TYPE));
              assertNotNull(request.getBody());
              return Mono.just(generateResponse(request));
            })
        .when(monteSender)
        .post(any(), eq(MonitoringEventSubscription.class));
    mockNefConfiguration(generateNoConsumerPasswordNefConfiguration());

    StepVerifier.create(monteClient.subscribe(sub))
            .expectNextMatches(
                    actual -> {
                        assertEquals(
                                sub.getNotificationDestination(), actual.getNotificationDestination());
                        assertEquals(sub.getMonitoringType(), actual.getMonitoringType());
                        assertEquals(nefApiRoot1 + monteSubPathSelf, actual.getSelf());
                        verify(monteSender).post(any(), any());
                        return true;
                    })
            .verifyComplete();
  }

  private void mockNefConfiguration(NefConfigurations configurations) {
    CmConfigurationBuilder.mockNefConfiguration(configurations);
  }

  @Test
  public void delete() {
    doAnswer(
            invocation -> {
              ClientRequest<String> request = invocation.getArgument(0);
              assertEquals(authorization_value, request.getHeaders().get(authorization_key));
              assertEquals(nefApiRoot1 + monteSubPathSelf, request.getUrl());
              assertEquals(APPLICATION_JSON.toString(), request.getHeader(CONTENT_TYPE));
              assertEquals(DELETE, request.getHttpMethod());
              return Mono.just(generateDeleteResponse(HttpStatus.OK));
            })
        .when(monteSender)
        .delete(any());

    StepVerifier.create(monteClient.deleteSubscribe(nefSubId)).verifyComplete();
    verify(apiRootManager).feedback(any(ClientRequest.class));
  }

  @Test
  public void delete_with_handleResponse_error() {
    doAnswer(
        invocation -> {
          return Mono.just(generateConnectionErrorResponse());
        })
        .when(monteSender)
        .delete(any());

    StepVerifier.create(monteClient.deleteSubscribe(nefSubId))
        .expectErrorMatches(
            e ->
                e instanceof BusinessException
                    && ((BusinessException) e).getReasonCode().equals(INTERNAL_SERVER_ERROR))
        .verify();
    verify(apiRootManager).feedback(any(ClientRequest.class));
    verify(alarmHelper, times(1))
        .raiseNefConnAlarm(AlarmType.NEF_MONTE_CONNECTION_ERROR, nefApiRoot1);
  }

  @Test
  public void delete_handleResponseForDeletion() {

    when(monteSender.delete(any()))
        .thenReturn(Mono.just(generateDeleteResponse(HttpStatus.INTERNAL_SERVER_ERROR)));
    StepVerifier.create(monteClient.deleteSubscribe(nefSubId))
        .expectErrorMatches(
            e ->
                e instanceof BusinessException
                    && ((BusinessException) e).getReasonCode().equals(INTERNAL_SERVER_ERROR))
        .verify();
    when(monteSender.delete(any()))
        .thenReturn(Mono.just(generateDeleteResponse(HttpStatus.NOT_FOUND)));
    StepVerifier.create(monteClient.deleteSubscribe(nefSubId)).verifyComplete();
    when(monteSender.delete(any()))
        .thenReturn(Mono.just(generateDeleteResponse(HttpStatus.NO_CONTENT)));
    StepVerifier.create(monteClient.deleteSubscribe(nefSubId)).verifyComplete();
  }

  @Test
  public void delete_nef2Exception() {

    doAnswer(
            invocation -> {
              ClientRequest<String> request = invocation.getArgument(0);
              assertEquals(authorization_value, request.getHeaders().get(authorization_key));

              if (request.getUrl().startsWith(nefApiRoot1)) {
                assertEquals(nefApiRoot1 + monteSubPathSelf, request.getUrl());
              } else {
                assertEquals(nefApiRoot2 + monteSubPathSelf, request.getUrl());
              }
              return Mono.error(exception);
            })
        .when(monteSender)
        .delete(any());

    StepVerifier.create(monteClient.deleteSubscribe(nefSubId))
        .expectErrorMatches(ex -> ex == exception)
        .verify();
  }

  @Test
  public void responseErrorToAlarm() {
    ClientResponse<String> response = new ClientResponse<>();
    response.setHttpStatus(HttpStatus.OK);
    monteClient.checkResponse(response, nefApiRoot1);

    verify(alarmHelper, times(1))
        .ceaseNefConnAlarm(AlarmType.NEF_MONTE_CONNECTION_ERROR, nefApiRoot1);

    ProblemDetails problemDetails = new ProblemDetails();
    problemDetails.setCause(NF_CONGESTION);
    response.setProblemDetails(problemDetails);
    response.setHttpStatus(HttpStatus.SERVICE_UNAVAILABLE);
    monteClient.checkResponse(response, nefApiRoot1);

    verify(alarmHelper, times(2))
        .ceaseNefConnAlarm(AlarmType.NEF_MONTE_CONNECTION_ERROR, nefApiRoot1);

    response.setProblemDetails(null);
    monteClient.checkResponse(response, nefApiRoot1);

    verify(alarmHelper, times(1)).raiseNefConnAlarm(AlarmType.NEF_MONTE_CONNECTION_ERROR, nefApiRoot1);
  }

  private ClientResponse<String> generateDeleteResponse(HttpStatus httpStatus) {
    ClientResponse<String> response = new ClientResponse<>();
    response.setHttpStatus(httpStatus);
    return response;
  }

  private MonitoringEventSubscription generateSub() {
    MonitoringEventSubscription sub = new MonitoringEventSubscription();
    sub.setNotificationDestination(
        CmConfiguration.getNotificationUriRoot()
            + MONTE_CALLBACK_BASE_PATH
            + SLASH
            + monteCustomerId
            + SLASH
            + eesSubId);
    sub.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
    return sub;
  }

  private <T> ClientResponse generateConnectionErrorResponse() {
    ClientResponse response = new ClientResponse<>();
    response.setHttpStatus(HttpStatus.SERVICE_UNAVAILABLE);
    return response;
  }

  private <T> ClientResponse<MonitoringEventSubscription> generateResponse(ClientRequest<T> req) {
    ClientResponse<MonitoringEventSubscription> response = new ClientResponse<>();
    T body = req.getBody();
    String apiRoot = req.getUrl().startsWith(nefApiRoot1) ? nefApiRoot1 : nefApiRoot2;
    String self = apiRoot + monteSubPathSelf;
    HttpHeaders headers = new HttpHeaders();
    headers.add(LOCATION, self);
    MonitoringEventSubscription resultBody = (MonitoringEventSubscription) body;
    resultBody.setSelf(self);
    resultBody.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
    response.setHttpStatus(HttpStatus.CREATED);
    response.setHeaders(headers);
    response.setBody(resultBody);
    return response;
  }

  private Map<String, HttpError> genFailoverHttpErrorCodes() {
    Map<String, HttpError> result = new HashMap<>();
    result.put("504", new HttpError("504", Set.of("*")));
    result.put("503", new HttpError("503", Set.of("*")));
    result.put("500", new HttpError("500", Set.of("*")));
    return result;
  }

  private NefConfigurations generateOneApiRootNefConfiguration() {
    NefConfigurations nefConfigurations =
        new Gson()
            .fromJson(
                "{\n"
                    + "  \"api-root-list\": [\n"
                    + "    \""
                    + nefApiRoot2
                    + "\"\n"
                    + "  ],\n"
                    + "  \"event-exposure\": {\n"
                    + "    \"consumer-id\": \""
                    + monteCustomerId
                    + "\",\n"
                    + "    \"consumer-password\": \""
                    + monteCustomerPwd
                    + "\"\n"
                    + "  }\n"
                    + "}",
                NefConfigurations.class);
    nefConfigurations.setAvailable(true);
    return nefConfigurations;
  }

  private NefConfigurations generateNoApiRootNefConfiguration() {
    NefConfigurations nefConfigurations =
        new Gson()
            .fromJson(
                "{\n"
                    + "  \"event-exposure\": {\n"
                    + "    \"consumer-id\": \""
                    + monteCustomerId
                    + "\",\n"
                    + "    \"consumer-password\": \""
                    + monteCustomerPwd
                    + "\"\n"
                    + "  }\n"
                    + "}",
                NefConfigurations.class);
    nefConfigurations.setAvailable(true);
    return nefConfigurations;
  }

  private NefConfigurations generateNoConsumerPasswordNefConfiguration() {
    NefConfigurations nefConfigurations =
        new Gson()
            .fromJson(
                "{\n"
                    + "  \"api-root-list\": [\n"
                    + "    \""
                    + nefApiRoot1
                    + "\",\n"
                    + "    \""
                    + nefApiRoot2
                    + "\"\n"
                    + "  ],\n"
                    + "  \"event-exposure\": {\n"
                    + "    \"consumer-id\": \""
                    + monteCustomerId
                    + "\"\n"
                    + "  }\n"
                    + "}",
                NefConfigurations.class);
    nefConfigurations.setAvailable(true);
    return nefConfigurations;
  }

  private NefConfigurations generateNoConsumerIdNefConfiguration() {
    NefConfigurations nefConfigurations =
        new Gson()
            .fromJson(
                "{\n"
                    + "  \"api-root-list\": [\n"
                    + "    \""
                    + nefApiRoot1
                    + "\",\n"
                    + "    \""
                    + nefApiRoot2
                    + "\"\n"
                    + "  ],\n"
                    + "  \"event-exposure\": {\n"
                    + "    \"consumer-password\": \""
                    + monteCustomerPwd
                    + "\"\n"
                    + "  }\n"
                    + "}",
                NefConfigurations.class);
    nefConfigurations.setAvailable(true);
    return nefConfigurations;
  }

  private NefConfigurations generateNefConfiguration() {
    NefConfigurations nefConfigurations =
        new Gson()
            .fromJson(
                "{\n"
                    + "  \"api-root-list\": [\n"
                    + "    \""
                    + nefApiRoot1
                    + "\",\n"
                    + "    \""
                    + nefApiRoot2
                    + "\"\n"
                    + "  ],\n"
                    + "  \"af-session-with-qos\": {\n"
                    + "    \"consumer-id\": \"\",\n"
                    + "    \"consumer-password\": \"\"\n"
                    + "  },\n"
                    + "  \"event-exposure\": {\n"
                    + "    \"consumer-id\": \""
                    + monteCustomerId
                    + "\",\n"
                    + "    \"consumer-password\": \""
                    + monteCustomerPwd
                    + "\"\n"
                    + "  }\n"
                    + "}",
                NefConfigurations.class);
    nefConfigurations.setAvailable(true);
    return nefConfigurations;
  }
}
