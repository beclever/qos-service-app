
package com.vincent.sessionwithqos.client.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

.common.fqdnblacklist.BlacklistService;
.common.fqdnblacklist.FailureType;
import com.vincent.sessionwithqos.common.support.AbstractWebClientSender;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import io.netty.handler.timeout.ReadTimeoutException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class ApiRootBlackListManagerTest {

  private String apiRootWithoutSchema1 = "example1.com";
  private String apiRootWithoutSchema2 = "example2.com";

  private String nefApiRoot1 = "http://" + apiRootWithoutSchema1;
  private String nefApiRoot2 = "http://" + apiRootWithoutSchema2;


  @Mock private BlacklistService blacklist;

  @Mock private AbstractWebClientSender mockSender;

  @InjectMocks private ApiRootBlackListManager apiRootBlackListManager;

  @Test
  public void testFeedback200() {
    ClientRequest<?> clientRequest = genClientRequest(List.of(nefApiRoot1));

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(200));

    doAnswer(invocation -> Mono.just(clientResponse)).when(mockSender).post(any());

    AtomicInteger feedbackInvocationCounter = new AtomicInteger(0);
    doAnswer(
            invocation -> {
              feedbackInvocationCounter.incrementAndGet();
              String apiRoot = invocation.getArgument(0);
              FailureType failureType = invocation.getArgument(1);
              Assert.assertEquals(nefApiRoot1, apiRoot);
              Assert.assertEquals(FailureType.NO_ERROR, failureType);
              return null;
            })
        .when(blacklist)
        .book(any(), any());

    StepVerifier.create(
            mockSender
                .post(clientRequest)
                .transform(apiRootBlackListManager.feedback(clientRequest)))
        .expectNext(clientResponse)
        .verifyComplete();

    Assert.assertEquals(1, feedbackInvocationCounter.get());
  }

  @Test
  public void testFeedbackException() {
    ClientRequest<?> clientRequest = genClientRequest(List.of(nefApiRoot1));

    ClientResponse<String> clientResponse = new ClientResponse<>();
    clientResponse.setHttpStatus(HttpStatus.valueOf(200));

    Exception processError = new ReadTimeoutException();
    doAnswer(invocation -> Mono.error(processError)).when(mockSender).post(any());

    AtomicInteger feedbackInvocationCounter = new AtomicInteger(0);
    doAnswer(
            invocation -> {
              feedbackInvocationCounter.incrementAndGet();
              String apiRoot = invocation.getArgument(0);
              FailureType failureType = invocation.getArgument(1);
              Assert.assertEquals(nefApiRoot1, apiRoot);
              Assert.assertEquals(FailureType.CONNECTION_ERROR, failureType);
              return null;
            })
        .when(blacklist)
        .book(any(), any());

    StepVerifier.create(
            mockSender
                .post(clientRequest)
                .transform(apiRootBlackListManager.feedback(clientRequest)))
        .expectError()
        .verify();

    Assert.assertEquals(1, feedbackInvocationCounter.get());
  }

  @Test
  public void testAetAvailableApiRoot() {
    when(blacklist.getAvailableFqdnList(any())).thenReturn(List.of("http://127.0.0.1"));
    List<String> resultList =
        apiRootBlackListManager.getAvailableApiRoot(
            List.of("http://127.0.0.1", "http://127.0.0.2"));
    Assert.assertEquals(1, resultList.size());
    Assert.assertEquals("http://127.0.0.1", resultList.get(0));
  }

  private <T> ClientRequest<T> genClientRequest(List<String> nefApiRoot1) {

    return new ClientRequest.Builder<T>().apiRootList(nefApiRoot1).build();
  }
}
