
package com.vincent.sessionwithqos.client.support;

import static com.vincent.sessionwithqos.common.constants.Constants.NF_CONGESTION;
import static com.vincent.sessionwithqos.util.CmConfigurationBuilder.mockFailOverErrorCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

.ees.common.api.model.ProblemDetails;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.HttpError;
import com.vincent.sessionwithqos.common.support.AbstractWebClientSender;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.model.monte.MonitoringEventSubscription;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import java.net.ConnectException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class FailOverHelperTest {

  private final String nefApiRoot1 = "http://example1.com";
  private final String nefApiRoot2 = "http://example2.com";

  private final String errorCause1 = "ERROR_CAUSE_1";
  private final String errorCause2 = "ERROR_CAUSE_2";
  private final String errorCause3 = "ERROR_CAUSE_3";

  @Mock private AbstractWebClientSender mockSender;

  @InjectMocks private FailOverHelper failoverHelpe;

  @Before
  public void before() {
    mockFailOverErrorCode(genFailoverHttpErrorCodes());
  }

  @Test
  public void noFailOverWhenRespond200() {

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              Assert.assertEquals(nefApiRoot1, request.getUrl());
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(clientResponse)
        .verifyComplete();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  @Test
  public void noInvocationWhenNoApiRoot() {

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder = getRequestBuilder(Arrays.asList());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .verifyComplete();

    Assert.assertEquals(0, postInvocationCounter.get());
  }

  @Test
  public void noFailOverWhenRespond500AndNoCause() {

    ProblemDetails problemDetails = new ProblemDetails();
    problemDetails.setCause("xxxx");
    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(500));
    clientResponse.setProblemDetails(problemDetails);

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.just(clientResponse);
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.just(failOverResponse);
              }
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(clientResponse)
        .verifyComplete();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  @Test
  public void noFailOverWhenRespond500AndNoMatchedCause() {

    ProblemDetails problemDetails = new ProblemDetails();
    problemDetails.setCause(errorCause2);
    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(500));
    clientResponse.setProblemDetails(problemDetails);

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.just(clientResponse);
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.just(failOverResponse);
              }
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(clientResponse)
        .verifyComplete();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  @Test
  public void failOverWhenRespond500AndMatchedCause() {

    ProblemDetails problemDetails = new ProblemDetails();
    problemDetails.setCause(errorCause1);
    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(500));
    clientResponse.setProblemDetails(problemDetails);

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.just(clientResponse);
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.just(failOverResponse);
              }
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(failOverResponse)
        .verifyComplete();

    Assert.assertEquals(2, postInvocationCounter.get());
  }

  @Test
  public void failOverWhenRespond503() {

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(503));

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.just(clientResponse);
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.just(failOverResponse);
              }
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(failOverResponse)
        .verifyComplete();

    Assert.assertEquals(2, postInvocationCounter.get());
  }

  @Test
  public void failOverWhenRespond503AndThenFailErrorOccurWhenFailover() {

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(503));

    Exception failoverException = new Exception("failoverException");
    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.just(clientResponse);
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.error(failoverException);
              }
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectError(Exception.class)
        .verify();

    Assert.assertEquals(2, postInvocationCounter.get());
  }

  @Test
  public void noFailOverWhenRespond503AndOnlyOneApiRoot() {

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(503));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder = getRequestBuilder(Arrays.asList(nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);

              Assert.assertEquals(nefApiRoot2, request.getUrl());
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(clientResponse)
        .verifyComplete();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  @Test
  public void failOverWhenConnectionError() {

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.error(new ConnectException("connection error"));
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.just(failOverResponse);
              }
              return Mono.just(failOverResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(failOverResponse)
        .verifyComplete();

    Assert.assertEquals(2, postInvocationCounter.get());
  }

  @Test
  public void noFailOverWhenNotConnectionError() {

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.error(
                    new BusinessException(
                        CommonReasonCode.BACKEND_SERVICE_ERROR, "BACKEND_SERVICE_ERROR"));
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.just(failOverResponse);
              }
              return Mono.just(failOverResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectError(BusinessException.class)
        .verify();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  @Test
  public void noFailOverWhenRespond4xxOr2xxCode() {

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(404));

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.just(clientResponse);
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.just(failOverResponse);
              }
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(clientResponse)
        .verifyComplete();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  @Test
  public void noFailOverWhenRespondNoConfiguratedCode() {
    HashMap<String, HttpError> failoverHttpErrorCodes = new HashMap<>();
    failoverHttpErrorCodes.put("503", new HttpError("503", Set.of("*")));

    ReflectionTestUtils.setField(CmConfiguration.class, "cachedHttpErrorMap", failoverHttpErrorCodes);
    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(500));

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
        invocation -> {
          postInvocationCounter.incrementAndGet();
          ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
          if (postInvocationCounter.get() == 1) {
            Assert.assertEquals(nefApiRoot1, request.getUrl());
            return Mono.just(clientResponse);
          } else if (postInvocationCounter.get() == 2) {
            Assert.assertEquals(nefApiRoot2, request.getUrl());
            return Mono.just(failOverResponse);
          }
          return Mono.just(clientResponse);
        })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(clientResponse)
        .verifyComplete();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  @Test
  public void noFailOverWhenResponse503WithProblemDetails() {

    ClientResponse<String> clientResponse = new ClientResponse<>();
    ProblemDetails problemDetails = new ProblemDetails();
    problemDetails.setCause(NF_CONGESTION);
    clientResponse.setProblemDetails(problemDetails);
    clientResponse.setHttpStatus(HttpStatus.SERVICE_UNAVAILABLE);

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
        invocation -> {
          postInvocationCounter.incrementAndGet();
          ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
          if (postInvocationCounter.get() == 1) {
            Assert.assertEquals(nefApiRoot1, request.getUrl());
            return Mono.just(clientResponse);
          } else if (postInvocationCounter.get() == 2) {
            Assert.assertEquals(nefApiRoot2, request.getUrl());
            return Mono.just(failOverResponse);
          }
          return Mono.just(clientResponse);
        })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(clientResponse)
        .verifyComplete();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  @Test
  public void noFailOverWhenResponse503AndNoConfiguration() {

    mockFailOverErrorCode(new HashMap<>());
    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(503));

    ClientResponse<String> failOverResponse = new ClientResponse<>();
    failOverResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.just(clientResponse);
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.just(failOverResponse);
              }
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectNext(clientResponse)
        .verifyComplete();

    Assert.assertEquals(1, postInvocationCounter.get());
  }



  @Test
  public void noFailOverWhenConnectionErrorAndNoConfiguration() {

    mockFailOverErrorCode(new HashMap<>());
    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(200));

    AtomicInteger postInvocationCounter = new AtomicInteger(0);
    ClientRequest.Builder requestBuilder =
        getRequestBuilder(Arrays.asList(nefApiRoot1, nefApiRoot2));

    doAnswer(
            invocation -> {
              postInvocationCounter.incrementAndGet();
              ClientRequest<MonitoringEventSubscription> request = invocation.getArgument(0);
              if (postInvocationCounter.get() == 1) {
                Assert.assertEquals(nefApiRoot1, request.getUrl());
                return Mono.error(new ConnectException("connection error"));
              } else if (postInvocationCounter.get() == 2) {
                Assert.assertEquals(nefApiRoot2, request.getUrl());
                return Mono.just(clientResponse);
              }
              return Mono.just(clientResponse);
            })
        .when(mockSender)
        .post(any());

    StepVerifier.create(
            failoverHelpe.sendWithFailover(requestBuilder, request -> mockSender.post(request)))
        .expectError(ConnectException.class)
        .verify();

    Assert.assertEquals(1, postInvocationCounter.get());
  }

  private <T> ClientRequest.Builder<T> getRequestBuilder(List<String> apiRooList) {
    return new ClientRequest.Builder<T>().apiRootList(apiRooList);
  }

  private Map<String, HttpError> genFailoverHttpErrorCodes() {
    Map<String, HttpError> result = new HashMap<>();
    result.put("504", new HttpError("504", Set.of("*")));
    result.put("503", new HttpError("503", Set.of("*")));
    result.put("500",new HttpError("500", Set.of(errorCause1, errorCause3)));
    return result;
  }
}
