package com.vincent.sessionwithqos.client;

import static com.vincent.sessionwithqos.common.constants.Constants.AF_SESSION_WITH_QOS_CALLBACK_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.APPLICATION_MERGE_PATCH_JSON;
import static com.vincent.sessionwithqos.common.constants.Constants.NF_CONGESTION;
import static com.vincent.sessionwithqos.common.constants.Constants.SLASH;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.NEF_QOS_SUB_FAIL;
import static com.vincent.sessionwithqos.common.model.BusinessReasonCode.INTERNAL_SERVER_ERROR;
import static com.vincent.sessionwithqos.util.CmConfigurationBuilder.mockFailOverErrorCode;
import static com.vincent.sessionwithqos.util.CmConfigurationBuilder.mockNefConfiguration;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.HttpHeaders.LOCATION;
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
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.HttpError;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.sessionwithqos.common.support.AfSessionWithQosSender;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.AfSessionWithQosSubscriptionPatch;
import com.vincent.sessionwithqos.model.FlowInfo;
import com.vincent.sessionwithqos.model.QosMonitoringInformation;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.oam.fm.AlarmType;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class AfSessionWithQoSClientImplTest {

  @Mock
  private AfSessionWithQosSender afSessionWithQoSSender;
  @Mock
  private NefAuthorizationHeaderBuilder nefAuthorizationHeaderBuilder;

  @Spy
  private ApiRootBlackListManager apiRootManager = new ApiRootBlackListManager();

  @Spy private FailOverHelper failoverHelper = new FailOverHelper();
  @InjectMocks
  private AfSessionWithQosClientImpl afSessionWithQoSClient;

  //data
  @Mock
  private Exception exception;
  @Mock
  AlarmHelper alarmHelper;
  private final String eesSubId = "c23f2f40-e583-11ec-ba49-395067c29777_ees";
  private final String qosCustomerId = "qosCustomerId";
  private final String qosCustomerPwd = "qosCustomerPwd";
  private final String nefSubId = "c23f2f40-e583-11ec-ba49-395067c29777_nef";
  private final String nefApiRoot1 = "http://example1.com";
  private final String nefApiRoot2 = "http://example2.com";
  private final String AF_CREATE_PATH = "%s/3gpp-as-session-with-qos/v1/%s/subscriptions";
  private final String AF_SUB_PATH_PATH = "%s/3gpp-as-session-with-qos/v1/%s/subscriptions/%s";
  private final String afSubPathSelf = String.format(AF_SUB_PATH_PATH, "", qosCustomerId, nefSubId);
  private final String afSubPath = String.format(AF_CREATE_PATH, "", qosCustomerId);
  private final String authorization_key = "Authorization";
  private final String authorization_value = "pleaseletmepass";
  private final String ueIpv4Addr = "127.0.0.1";
  private final String altQosReferentcesPatch = "altQosReferentcesPatch";
  private final String qosReferentcesPatch = "qosReferentcesPatch";
  private final QosMonitoringInformation qosMonInfoPatch = new QosMonitoringInformation();
  private final FlowInfo flowInfoPatch = new FlowInfo();

  private final BlacklistService blacklist =
      BlacklistFactory.getBlacklistService(
          new BlacklistConfig.Builder().maxBlackedMillSeconds(500).oosThreshold(1).build());

  ObjectMapper objectMapper = new ObjectMapper();
  Map<String, String> defaultHeader = new HashMap<>();

  @Before
  public void setUp() throws Exception {
    mockNefConfiguration(generateNefConfiguration());
    defaultHeader.put(HttpHeaders.AUTHORIZATION, authorization_value);

    when(nefAuthorizationHeaderBuilder.buildNefQosAuthorizationHeader())
        .thenReturn(defaultHeader);

    Field blacklistField = ApiRootBlackListManager.class.getDeclaredField("blacklistService");
    blacklistField.setAccessible(true);
    blacklistField.set(apiRootManager, blacklist);

    ReflectionTestUtils.setField(afSessionWithQoSClient, "nefConfigValidator", new NefConfigValidator());
  }

  @After
  public void tearDown() throws Exception {
  }

  @Test
  public void subscribe() {
    AfSessionWithQoSSubscription sub = generateSub();

    doAnswer(invocation -> {
      ClientRequest<AfSessionWithQoSSubscription> request = invocation.getArgument(0);
      assertEquals(authorization_value, request.getHeaders().get(authorization_key));
      assertEquals(nefApiRoot1 + afSubPath, request.getUrl());
      assertEquals(POST, request.getHttpMethod());
      assertEquals(APPLICATION_JSON.toString(), request.getHeader(CONTENT_TYPE));
      assertNotNull(request.getBody());
      return Mono.just(generateResponse(request));
    }).when(afSessionWithQoSSender).post(any(), eq(AfSessionWithQoSSubscription.class));


    StepVerifier.create(afSessionWithQoSClient.subscribe(sub)).expectNextMatches(actual -> {
      assertEquals(sub.getNotificationDestination(), actual.getNotificationDestination());
      assertEquals(sub.getUeIpv4Addr(), actual.getUeIpv4Addr());
      assertEquals(nefApiRoot1 + afSubPathSelf, actual.getSelf());
      verify(afSessionWithQoSSender).post(any(), any());
      return true;
    }).verifyComplete();
  }

  @Test
  public void subscribe_with_handleResponse_error() {
    AfSessionWithQoSSubscription sub = generateSub();
    doAnswer(
            invocation -> {
              return Mono.just(generateConnectionErrorResponse());
            })
        .when(afSessionWithQoSSender)
        .post(any(), eq(AfSessionWithQoSSubscription.class));


    StepVerifier.create(afSessionWithQoSClient.subscribe(sub))
        .expectErrorMatches(
            e ->
                e instanceof BusinessException
                    && ((BusinessException) e).getReasonCode().equals(INTERNAL_SERVER_ERROR))
        .verify();

    verify(alarmHelper, times(1))
        .raiseNefConnAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, nefApiRoot1);

  }

  @Test
  public void subscribeWithInternalException() {
    AfSessionWithQoSSubscription sub = generateSub();
    AtomicInteger postInvocationCounter = new AtomicInteger(0);

    doAnswer(
        invocation -> {
          postInvocationCounter.incrementAndGet();
          ClientRequest<AfSessionWithQoSSubscription> request = invocation.getArgument(0);
          Assert.assertEquals(authorization_value, request.getHeaders().get(authorization_key));
          Assert.assertEquals(nefApiRoot1 + afSubPath, request.getUrl());
          return Mono.error(new Exception("internal error"));
        })
        .when(afSessionWithQoSSender)
        .post(any(), eq(AfSessionWithQoSSubscription.class));

    StepVerifier.create(afSessionWithQoSClient.subscribe(sub))
        .expectErrorMatches(
            e -> {
              Assert.assertEquals(NEF_QOS_SUB_FAIL, e.getMessage());
              return true;
            })
        .verify();

    Assert.assertEquals(1, postInvocationCounter.get());
    verify(apiRootManager).feedback(any());

    verify(alarmHelper, times(1))
        .raiseNefConnAlarm(any(Throwable.class),
            eq(AlarmType.NEF_QOS_CONNECTION_ERROR), eq(nefApiRoot1));

  }

  @Test
  @SneakyThrows
  public void subscribeWithConnectionErrorAndThenFailover() {
    mockFailOverErrorCode(genFailoverHttpErrorCodes());


    AfSessionWithQoSSubscription sub = generateSub();

    AtomicInteger postInvocationCounter = new AtomicInteger(0);

    doAnswer(
        invocation -> {
          postInvocationCounter.incrementAndGet();
          ClientRequest<AfSessionWithQoSSubscription> request = invocation.getArgument(0);
          Assert.assertEquals(authorization_value, request.getHeaders().get(authorization_key));
          if (postInvocationCounter.get() == 1) {
            Assert.assertEquals(nefApiRoot1 + afSubPath, request.getUrl());
            return Mono.error(new ConnectException("connect error"));
          } else if (postInvocationCounter.get() == 2) {
            Assert.assertEquals(nefApiRoot2 + afSubPath, request.getUrl());
            return Mono.just(generateResponse(request));
          }

          return Mono.just(generateResponse(request));
        })
        .when(afSessionWithQoSSender)
        .post(any(), eq(AfSessionWithQoSSubscription.class));

    StepVerifier.create(afSessionWithQoSClient.subscribe(sub))
        .expectNextMatches(
            response -> {
              Assert.assertEquals(nefApiRoot2 + afSubPathSelf , response.getSelf());
              Assert.assertEquals(sub.getNotificationDestination(), response.getNotificationDestination());
              Assert.assertEquals(ueIpv4Addr, response.getUeIpv4Addr());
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
    mockFailOverErrorCode(genFailoverHttpErrorCodes());
    mockNefConfiguration(generateOneApiRootNefConfiguration());

    AfSessionWithQoSSubscription sub = generateSub();

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(500));
    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    doAnswer(
        invocation -> {
          postInvocationCounter.incrementAndGet();
          ClientRequest<AfSessionWithQoSSubscription> request = invocation.getArgument(0);
          Assert.assertEquals(authorization_value, request.getHeaders().get(authorization_key));
          Assert.assertEquals(nefApiRoot2 + afSubPath, request.getUrl());
          return Mono.just(clientResponse);
        })
        .when(afSessionWithQoSSender)
        .post(any(), eq(AfSessionWithQoSSubscription.class));

    StepVerifier.create(afSessionWithQoSClient.subscribe(sub))
        .expectErrorMatches(
            e -> {
              Assert.assertTrue(e instanceof BusinessException);
              Assert.assertEquals(ErrorMsgConstants.NEF_QOS_SUB_FAIL, e.getMessage());
              return true;
            })
        .verify();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  @Test
  public void subscribeWithErrorConfiguration() {
    mockNefConfiguration(generateNoApiRootNefConfiguration());

    AfSessionWithQoSSubscription sub = generateSub();

    StepVerifier.create(afSessionWithQoSClient.subscribe(sub))
        .expectErrorMatches(this::isBackEndError)
        .verify();

    mockNefConfiguration(generateNoConsumerIdNefConfiguration());
    StepVerifier.create(afSessionWithQoSClient.subscribe(sub))
        .expectErrorMatches(this::isBackEndError)
        .verify();;

    mockNefConfiguration(null);
    StepVerifier.create(afSessionWithQoSClient.subscribe(sub))
        .expectErrorMatches(this::isBackEndError)
         .verify();;

    verify(afSessionWithQoSSender, never()).post(any());
    verify(apiRootManager, never()).feedback(any());
  }

  private boolean isBackEndError(Throwable e) {
    return e instanceof BusinessException
            && CommonReasonCode.BACKEND_SERVICE_ERROR.equals(((BusinessException) e).getReasonCode());
  }

  @Test
  public void subscribeWithEmptyConsumerPwd() {
    AfSessionWithQoSSubscription sub = generateSub();
    mockNefConfiguration(generateNoConsumerPasswordNefConfiguration());

    doAnswer(invocation -> {
      ClientRequest<AfSessionWithQoSSubscription> request = invocation.getArgument(0);
      assertEquals(authorization_value, request.getHeaders().get(authorization_key));
      assertEquals(nefApiRoot1 + afSubPath, request.getUrl());
      assertEquals(POST, request.getHttpMethod());
      assertEquals(APPLICATION_JSON.toString(), request.getHeader(CONTENT_TYPE));
      assertNotNull(request.getBody());
      return Mono.just(generateResponse(request));
    }).when(afSessionWithQoSSender).post(any(), eq(AfSessionWithQoSSubscription.class));


    StepVerifier.create(afSessionWithQoSClient.subscribe(sub)).expectNextMatches(actual -> {
      assertEquals(sub.getNotificationDestination(), actual.getNotificationDestination());
      assertEquals(sub.getUeIpv4Addr(), actual.getUeIpv4Addr());
      assertEquals(nefApiRoot1 + afSubPathSelf, actual.getSelf());
      verify(afSessionWithQoSSender).post(any(), any());
      return true;
    }).verifyComplete();
  }

  @Test
  public void patch() {
    JsonNode sub = generateSubPatch();

    doAnswer(invocation -> {
      ClientRequest<AfSessionWithQosSubscriptionPatch> request = invocation.getArgument(0);
      assertEquals(authorization_value, request.getHeaders().get(authorization_key));
      assertEquals(nefApiRoot1 + afSubPathSelf, request.getUrl());
      assertEquals(HttpMethod.PATCH, request.getHttpMethod());
      assertEquals(APPLICATION_MERGE_PATCH_JSON, request.getHeader(CONTENT_TYPE));
      assertNotNull(request.getBody());
      return Mono.just(generateResponse(request));
    }).when(afSessionWithQoSSender).patch(any(), any());


    StepVerifier.create(afSessionWithQoSClient.patchSubscribe(nefSubId, sub)).expectNextMatches(actual -> {
      assertTrue(actual.getAltQoSReferences().contains(altQosReferentcesPatch));
      assertEquals(qosReferentcesPatch, actual.getQosReference());
      assertTrue(actual.getFlowInfo().contains(flowInfoPatch));
      assertEquals(qosMonInfoPatch, actual.getQosMonInfo());
      assertEquals(nefApiRoot1 + afSubPathSelf, actual.getSelf());
      verify(afSessionWithQoSSender).patch(any(), any());
      return true;
    }).verifyComplete();
    verify(apiRootManager).feedback(any(ClientRequest.class));
  }

  @Test
  public void patch_with_handleResponse_error() {
    JsonNode sub = generateSubPatch();
    doAnswer(
        invocation -> {
          ClientRequest<AfSessionWithQoSSubscription> request = invocation.getArgument(0);

          assertEquals(authorization_value, request.getHeaders().get(authorization_key));
          return Mono.just(generateConnectionErrorResponse());
        })
        .when(afSessionWithQoSSender)
        .patch(any(), any());


    StepVerifier.create(afSessionWithQoSClient.patchSubscribe(nefSubId, sub))
        .expectErrorMatches(
            e ->
                e instanceof BusinessException
                    && ((BusinessException) e).getReasonCode().equals(INTERNAL_SERVER_ERROR))
        .verify();


    verify(alarmHelper, times(1))
        .raiseNefConnAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, nefApiRoot1);
  }

  //@Test failover not in POC
  public void patch_nef1Exception() {

    JsonNode sub = generateSubPatch();

    doAnswer(invocation -> {
      ClientRequest<AfSessionWithQosSubscriptionPatch> request = invocation.getArgument(0);
      if (request.getUrl().startsWith(nefApiRoot1)) {
        return Mono.error(exception);
      }
      assertEquals(authorization_value, request.getHeaders().get(authorization_key));
      return Mono.just(generateResponse(request));
    }).when(afSessionWithQoSSender).patch(any(), any());

    doAnswer(invocation -> {
      ClientRequest<AfSessionWithQoSSubscription> request = invocation.getArgument(0);
      assertEquals(authorization_value, request.getHeaders().get(authorization_key));
      assertEquals(nefApiRoot1 + afSubPathSelf, request.getUrl());
      return Mono.just(generateResponse(request));
    }).when(afSessionWithQoSSender).patch(any(), eq(AfSessionWithQoSSubscription.class));


    StepVerifier.create(afSessionWithQoSClient.patchSubscribe(nefSubId, sub)).expectNextMatches(actual -> {
      assertTrue(actual.getAltQoSReferences().contains(altQosReferentcesPatch));
      assertEquals(qosReferentcesPatch, actual.getQosReference());
      assertTrue(actual.getFlowInfo().contains(flowInfoPatch));
      assertEquals(qosMonInfoPatch, actual.getQosMonInfo());
      assertEquals(nefApiRoot1 + afSubPathSelf, actual.getSelf());
      verify(afSessionWithQoSSender).patch(any(), any());
      return true;
    }).verifyComplete();
    verify(apiRootManager).feedback(any(ClientRequest.class));
  }

  //@Test failover not in POC
  public void patch_nef2Exception() {
    JsonNode sub = generateSubPatch();
    when(afSessionWithQoSSender.patch(any(), any()))
        .thenReturn(Mono.error(exception));


    StepVerifier.create(afSessionWithQoSClient.patchSubscribe(nefSubId, sub))
        .expectErrorMatches(ex -> ex == exception).verify();
  }


  @Test
  public void delete() {
    doAnswer(invocation -> {
      ClientRequest<String> request = invocation.getArgument(0);
      assertEquals(authorization_value, request.getHeaders().get(authorization_key));
      assertEquals(nefApiRoot1 + afSubPathSelf, request.getUrl());
      assertEquals(APPLICATION_JSON.toString(), request.getHeader(CONTENT_TYPE));
      assertEquals(HttpMethod.DELETE, request.getHttpMethod());
      assertNull(request.getBody());
      return Mono.just(generateDeleteResponse(HttpStatus.OK));
    }).when(afSessionWithQoSSender).delete(any());


    StepVerifier.create(afSessionWithQoSClient.deleteSubscribe(nefSubId)).verifyComplete();
    verify(apiRootManager).feedback(any(ClientRequest.class));
  }

  @Test
  public void delete_with_handleResponse_error() {
    doAnswer(
        invocation -> {
          return Mono.just(generateConnectionErrorResponse());
        })
        .when(afSessionWithQoSSender)
        .delete(any());


    StepVerifier.create(afSessionWithQoSClient.deleteSubscribe(nefSubId))
        .expectErrorMatches(
            e ->
                e instanceof BusinessException
                    && ((BusinessException) e).getReasonCode().equals(INTERNAL_SERVER_ERROR))
        .verify();

    verify(alarmHelper, times(1))
        .raiseNefConnAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, nefApiRoot1);

    verify(apiRootManager).feedback(any(ClientRequest.class));
  }

  //@Test failover not in POC
  public void delete_nef1Exception() {

    doAnswer(invocation -> {
      ClientRequest<String> request = invocation.getArgument(0);
      assertEquals(authorization_value, request.getHeaders().get(authorization_key));
      if (request.getUrl().startsWith(nefApiRoot1)) {
        assertEquals(nefApiRoot1 + afSubPathSelf, request.getUrl());
        return Mono.error(exception);
      }
      assertEquals(nefApiRoot2 + afSubPathSelf, request.getUrl());
      return Mono.just(generateDeleteResponse(HttpStatus.OK));
    }).when(afSessionWithQoSSender).delete(any());


    StepVerifier.create(afSessionWithQoSClient.deleteSubscribe(nefSubId)).verifyComplete();
  }

  @Test
  public void delete_nef2Exception() {

    doAnswer(invocation -> {
      ClientRequest<String> request = invocation.getArgument(0);
      assertEquals(authorization_value, request.getHeaders().get(authorization_key));

      if (request.getUrl().startsWith(nefApiRoot1)) {
        assertEquals(nefApiRoot1 + afSubPathSelf, request.getUrl());
      } else {
        assertEquals(nefApiRoot2 + afSubPathSelf, request.getUrl());
      }
      return Mono.error(exception);
    }).when(afSessionWithQoSSender).delete(any());

    StepVerifier.create(afSessionWithQoSClient.deleteSubscribe(nefSubId))
        .expectErrorMatches(ex -> ex == exception).verify();
  }

  @Test
  public void delete_handleResponseForDeletion() {

    when(afSessionWithQoSSender.delete(any()))
        .thenReturn(Mono.just(generateDeleteResponse(HttpStatus.INTERNAL_SERVER_ERROR)));
    StepVerifier.create(afSessionWithQoSClient.deleteSubscribe(nefSubId))
        .expectErrorMatches(
            e ->
                e instanceof BusinessException
                    && ((BusinessException) e).getReasonCode().equals(INTERNAL_SERVER_ERROR))
        .verify();
    when(afSessionWithQoSSender.delete(any()))
        .thenReturn(Mono.just(generateDeleteResponse(HttpStatus.NOT_FOUND)));
    StepVerifier.create(afSessionWithQoSClient.deleteSubscribe(nefSubId)).verifyComplete();
    when(afSessionWithQoSSender.delete(any()))
        .thenReturn(Mono.just(generateDeleteResponse(HttpStatus.NO_CONTENT)));
    StepVerifier.create(afSessionWithQoSClient.deleteSubscribe(nefSubId)).verifyComplete();
  }

  @Test
  public void responseErrorToAlarm() {
    ClientResponse<String> response = new ClientResponse<>();
    response.setHttpStatus(HttpStatus.OK);
    afSessionWithQoSClient.checkResponse(response, nefApiRoot1);

    verify(alarmHelper, times(1))
        .ceaseNefConnAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, nefApiRoot1);


    ProblemDetails problemDetails = new ProblemDetails();
    problemDetails.setCause(NF_CONGESTION);
    response.setProblemDetails(problemDetails);
    response.setHttpStatus(HttpStatus.SERVICE_UNAVAILABLE);
    afSessionWithQoSClient.checkResponse(response, nefApiRoot1);

    verify(alarmHelper, times(2))
        .ceaseNefConnAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, nefApiRoot1);



    response.setProblemDetails(null);
    afSessionWithQoSClient.checkResponse(response, nefApiRoot1);

    verify(alarmHelper, times(1))
        .raiseNefConnAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, nefApiRoot1);

  }

  private AfSessionWithQoSSubscription generateSub() {
    AfSessionWithQoSSubscription sub = new AfSessionWithQoSSubscription();
    sub.setNotificationDestination(
        CmConfiguration.getNotificationUriRoot() + AF_SESSION_WITH_QOS_CALLBACK_BASE_PATH + SLASH
            + qosCustomerId + SLASH + eesSubId);
    sub.setUeIpv4Addr(ueIpv4Addr);
    return sub;
  }
  private JsonNode generateSubPatch() {
    ObjectNode sub = objectMapper.createObjectNode();
    sub.set("altQoSReferences", objectMapper.createArrayNode().add(objectMapper.convertValue(altQosReferentcesPatch, JsonNode.class)));
    sub.put("qosReference", qosReferentcesPatch);
    qosMonInfoPatch.setRepPeriod(12);
    sub.set("qosMonInfo", objectMapper.convertValue(qosMonInfoPatch, JsonNode.class));
    ArrayNode flowInfo = objectMapper.createArrayNode();
    flowInfo.add(objectMapper.convertValue(flowInfoPatch, JsonNode.class));
    sub.set("flowInfo", flowInfo);
    return sub;
  }

  private <T> ClientResponse<AfSessionWithQoSSubscription> generateResponse(
      ClientRequest<T> req) {
    ClientResponse<AfSessionWithQoSSubscription> response = new ClientResponse<>();
    T body = req.getBody();
    String apiRoot = req.getUrl().startsWith(nefApiRoot1) ? nefApiRoot1 : nefApiRoot2;
    String self = apiRoot + afSubPathSelf;
    HttpHeaders headers = new HttpHeaders();
    headers.add(LOCATION, self);
    AfSessionWithQoSSubscription resultBody = null;
    if (body instanceof AfSessionWithQoSSubscription) {
      resultBody = (AfSessionWithQoSSubscription)body;
      resultBody.setSelf(self);
      response.setHttpStatus(HttpStatus.CREATED);
    } else if (body instanceof JsonNode) {
      resultBody = objectMapper.convertValue(body, AfSessionWithQoSSubscription.class);
      resultBody.setSelf(req.getUrl());
      response.setHttpStatus(HttpStatus.OK);
    }
    response.setHeaders(headers);
    response.setBody(resultBody);
    return response;
  }

  private <T> ClientResponse<AfSessionWithQoSSubscription> generateErrorResponse(
      ClientRequest<T> req) {
    ClientResponse<AfSessionWithQoSSubscription> response = new ClientResponse<>();
    T body = req.getBody();
    String apiRoot = req.getUrl().startsWith(nefApiRoot1) ? nefApiRoot1 : nefApiRoot2;
    String self = apiRoot + afSubPathSelf;
    HttpHeaders headers = new HttpHeaders();
    headers.add(LOCATION, self);
    AfSessionWithQoSSubscription resultBody = (AfSessionWithQoSSubscription) body;
    resultBody.setSelf(self);
    response.setHttpStatus(HttpStatus.INTERNAL_SERVER_ERROR);
    response.setHeaders(headers);
    response.setBody(resultBody);
    return response;
  }

  private <T> ClientResponse generateConnectionErrorResponse() {
    ClientResponse response = new ClientResponse<>();
    response.setHttpStatus(HttpStatus.SERVICE_UNAVAILABLE);
    return response;
  }

  private ClientResponse<String> generateDeleteResponse(
      HttpStatus httpStatus) {
    ClientResponse<String> response = new ClientResponse<>();
    response.setHttpStatus(httpStatus);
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
                    + "  \"af-session-with-qos\": {\n"
                    + "    \"consumer-id\": \""
                    + qosCustomerId
                    + "\",\n"
                    + "    \"consumer-password\": \""
                    + qosCustomerPwd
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
                    + "  \"af-session-with-qos\": {\n"
                    + "    \"consumer-id\": \""
                    + qosCustomerId
                    + "\",\n"
                    + "    \"consumer-password\": \""
                    + qosCustomerPwd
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
                    + "\"\n"
                    + "  ],\n"
                    + "  \"af-session-with-qos\": {\n"
                    + "    \"consumer-id\": \""
                    + qosCustomerId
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
                    + nefApiRoot2
                    + "\"\n"
                    + "  ],\n"
                    + "  \"af-session-with-qos\": {\n"
                    + "    \"consumer-password\": \""
                    + qosCustomerPwd
                    + "\"\n"
                    + "  }\n"
                    + "}",
                NefConfigurations.class);
    nefConfigurations.setAvailable(true);
    return nefConfigurations;
  }

  private NefConfigurations generateNefConfiguration() {
    NefConfigurations nefConfigurations = new Gson().fromJson("{\n"
        + "  \"api-root-list\": [\n"
        + "    \"" + nefApiRoot1 + "\",\n"
        + "    \"" + nefApiRoot2 + "\"\n"
        + "  ],\n"
        + "  \"af-session-with-qos\": {\n"
        + "    \"consumer-id\": \"" + qosCustomerId + "\",\n"
        + "    \"consumer-password\": \"" + qosCustomerPwd + "\"\n"
        + "  },\n"
        + "  \"event-exposure\": {\n"
        + "    \"consumer-id\": \"\",\n"
        + "    \"consumer-password\": \"\"\n"
        + "  }\n"
        + "}", NefConfigurations.class);
    nefConfigurations.setAvailable(true);
    return nefConfigurations;
  }
}