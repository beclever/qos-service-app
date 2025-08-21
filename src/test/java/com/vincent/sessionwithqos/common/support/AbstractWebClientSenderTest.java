package com.vincent.sessionwithqos.common.support;

import static com.vincent.sessionwithqos.common.constants.Constants.REQUEST_ID;
import static com.vincent.sessionwithqos.common.constants.Constants.TRACE_ID;
import static com.vincent.sessionwithqos.util.ExceptionCapture.onException;
import static com.vincent.sessionwithqos.util.MockHttpServerBuilder.startMockHttpServer;
import static com.vincent.nef.http.Utils.APPLICATION_JSON;
import static com.vincent.nef.http.Utils.HTTP2_CONTENT_TYPE;
import static com.vincent.nef.http.Utils.PLAIN_TEXT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

.ees.common.api.model.ProblemDetails;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.util.JsonUtil;
import com.vincent.nef.http.HttpClientException;
import com.vincent.nef.http.HttpResponse;
import com.vincent.nef.http.HttpTimeoutException;
import com.fasterxml.jackson.core.JsonProcessingException;
import io.netty.handler.codec.Headers;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http2.DefaultHttp2Headers;
import io.vertx.core.http.HttpServer;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.commons.lang.exception.ExceptionUtils;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

@RunWith(MockitoJUnitRunner.class)
public class AbstractWebClientSenderTest {

  AbstractWebClientSender sender = Mockito.spy(new AbstractWebClientSender(100, 100, 10, "test"));
  private static HttpServer httpServer;

  private static final String REDIRECT_URL = "http://localhost:7747/redirect";
  private static final Map<String, Integer> CALL_TIMES = new ConcurrentHashMap<>();
  @BeforeClass
  public static void beforeClass() throws Exception {
    httpServer =
        startMockHttpServer(
            7747,
            req ->
                req.bodyHandler(
                    event -> {
                      System.out.println("Coming  " + req.method() + " request " + req.uri());
                      String key = req.method().toString() + req.uri();
                      CALL_TIMES.put(key, CALL_TIMES.getOrDefault(key, 0) + 1);
                      if (req.method().name().equals("POST") && req.uri().equals("/")) {
                        try {
                          System.out.println("I'll sleep to timeout it " + req.method() + " request " + req.uri());
                          TimeUnit.MILLISECONDS.sleep(1500);
                        } catch (InterruptedException e) {
                          throw new RuntimeException(e);
                        }
                      }
                      if(req.uri().equals("/redirect")){
                        req.response().putHeader("location", REDIRECT_URL);
                        req.response().setStatusCode(307);
                        req.response().end();
                      } else {
                        req.response().setStatusCode(204);
                        req.response().end();
                      }
                    }));
  }
  @AfterClass
  public static void afterClass() throws Exception {
    if (httpServer != null) {
      httpServer.close();
    }

  }

  @Test
  public void testContentTypeNull() {
    HttpResponse response = new MockResponse(Map.of());
    HashMap hashMap = sender.readEntity(response, HashMap.class);
    assertNull(hashMap);
  }
  @Test
  public void toUrlPath() {
    String path  = sender.toUrlPath("http://localhost:8201/3gpp-monitoring-event/v1/monConsumerId/subscriptions");
    assertEquals("/3gpp-monitoring-event/v1/monConsumerId/subscriptions", path);
  }
  @Test
  public void testContentTypeTextPlain1() {
    HttpResponse response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE, MediaType.TEXT_PLAIN_VALUE));
    HashMap hashMap = sender.readEntity(response, HashMap.class);
    assertNull(hashMap);
  }

  @Test
  public void testContentTypeTextPlain2() {
    HttpResponse response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE, MediaType.TEXT_PLAIN_VALUE), "no healthy upstream");
    String body = sender.readEntity(response, String.class);
    assertEquals("no healthy upstream", body);
  }

  @Test
  public void testContentTypeOther() {
    HttpResponse response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE, MediaType.APPLICATION_CBOR_VALUE), null);
    HashMap hashMap = sender.readEntity(response, HashMap.class);
    assertNull(hashMap);
  }


  @Test
  public void readEntity_with_bytearray_detail_body() throws JsonProcessingException {
    ProblemDetails details = new ProblemDetails();
    details.setCause("Not Found");
    details.setStatus(404);
    String json = JsonUtil.toJson(details);
    byte[] body = json.getBytes();
    HttpResponse response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE), body);

    ProblemDetails result  = sender.readEntity(response, ProblemDetails.class);
    assertEquals("Not Found", result.getCause());
    assertEquals(404, result.getStatus());
  }
  @Test
  public void testReadEntityBodyNull() {
    HttpResponse response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE), HttpResponseStatus.OK,null);

    HashMap hashMap = sender.readEntity(response, HashMap.class);
    assertNull(hashMap);
  }

  @Test
  public void testReadEntityBodyMap() {
    HashMap<Object, Object> resultMap = new HashMap<>();
    resultMap.put("a", "b");

    HttpResponse response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE), HttpResponseStatus.OK,resultMap);

    HashMap hashMap = sender.readEntity(response, HashMap.class);
    assertEquals("b", hashMap.get("a"));
  }

  @Test
  public void testObjectResponse() {

    HttpResponse response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE, PLAIN_TEXT), HttpResponseStatus.SERVICE_UNAVAILABLE, null);


    ClientRequest request = new ClientRequest();
    ClientResponse<AfSessionWithQoSSubscription> r1 =
        sender.buildResponse(response, AfSessionWithQoSSubscription.class, request);
    Assert.assertNull(r1.getBody());
    Assert.assertNull(r1.getProblemDetails());

    ProblemDetails problemDetails = mock(ProblemDetails.class);
    response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE, APPLICATION_JSON), HttpResponseStatus.SERVICE_UNAVAILABLE, problemDetails);

    ClientResponse<ProblemDetails> r2 =
        sender.buildResponse(response, ProblemDetails.class, request);

    Assert.assertNull(r2.getBody());
    assertEquals(problemDetails, r2.getProblemDetails());

    AfSessionWithQoSSubscription responseBody = mock(AfSessionWithQoSSubscription.class);

    response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE, APPLICATION_JSON), HttpResponseStatus.OK, responseBody);

    ClientResponse<AfSessionWithQoSSubscription> r3 =
        sender.buildResponse(response, AfSessionWithQoSSubscription.class, request);

    assertEquals(responseBody, r3.getBody());
    Assert.assertNull(r3.getProblemDetails());

  }

  @Test
  public void testInterceptor() {
    RequestInterceptor dummyRequestInterceptor = mock(RequestInterceptor.class);
    ResponseInterceptor dummyResponseInterceptor = mock(ResponseInterceptor.class);
    sender.registerRequestInterceptor(dummyRequestInterceptor);
    sender.registerRequestInterceptor(dummyRequestInterceptor);
    sender.registerResponseInterceptor(dummyResponseInterceptor);
    sender.registerResponseInterceptor(dummyResponseInterceptor);
    doThrow(new RuntimeException()).when(dummyRequestInterceptor).onSentRequest(any(ClientRequest.class));
    doThrow(new RuntimeException()).when(dummyResponseInterceptor).onReceivedResponse(any(ClientResponse.class));

    try{
      sender.onSentRequest(new ClientRequest<>());
      sender.onReceivedResponse(new ClientResponse<>());
    }catch (Exception e){
      fail();
    }
  }

  @Test
  public void postResponseObject(){
    ClientRequest<String> request = new ClientRequest<>();
    request.setUrl("http://localhost");
    Mono.just(request)
            .flatMap(clientRequest -> sender.post(clientRequest, String.class))
            .contextWrite(Context.of(REQUEST_ID, "test-trace-id"))
            .subscribe();
    assertEquals(HttpMethod.POST, request.getHttpMethod());
  }

  @Test
  public void post(){
    MDC.put(REQUEST_ID, "test-trace-id");
    ClientRequest<String> request = new ClientRequest<>();
    request.setUrl("http://localhost");
    Mono.just(request)
            .flatMap(clientRequest -> sender.post(clientRequest))
            .contextWrite(Context.of(REQUEST_ID, "test-trace-id"))
            .subscribe();
    assertEquals(HttpMethod.POST, request.getHttpMethod());
  }

  @Test
  public void patch(){
    MDC.put(REQUEST_ID, "test-trace-id");
    ClientRequest<String> request = new ClientRequest<>();
    request.setUrl("http://localhost");
    Mono.just(request)
            .flatMap(clientRequest -> sender.patch(clientRequest, String.class))
            .contextWrite(Context.of(REQUEST_ID, "test-trace-id"))
            .subscribe();
    assertEquals(HttpMethod.PATCH, request.getHttpMethod());
  }

  @Test
  public void delete(){
    MDC.put(REQUEST_ID, "test-trace-id");
    ClientRequest<String> request = new ClientRequest<>();
    request.setUrl("http://localhost");
    Mono.just(request)
            .flatMap(clientRequest -> sender.delete(clientRequest))
            .contextWrite(Context.of(REQUEST_ID, "test-trace-id"))
            .subscribe();
    assertEquals(HttpMethod.DELETE, request.getHttpMethod());
  }

  @Test
  public void isValidJsonHeader() {
    Assert.assertTrue(sender.isValidJsonHeader("application/json;charset=UTF-8"));
    //charset and value can be case insensitive, but the mime value is not.
    // so application/json is different from APPLICATION/JSON, but UTF-8 = utf-8
    Assert.assertTrue(sender.isValidJsonHeader("application/json;CHARSET=UTF-8"));
    
    Assert.assertTrue(sender.isValidJsonHeader("application/json"));
    Assert.assertTrue(sender.isValidJsonHeader("application/problem+json"));
    Assert.assertTrue(sender.isValidJsonHeader("text/plain"));
    Assert.assertTrue(sender.isValidJsonHeader(null));

    Assert.assertFalse(sender.isValidJsonHeader("application/xhtml+xml"));
  }


  @Test
  public void buildResponseBody() {
    Map<String, String> headers = Map.of(HTTP2_CONTENT_TYPE, PLAIN_TEXT);
    // String success
    ClientResponse<String> clientResponse = new ClientResponse<>();
    MockResponse response = new MockResponse(headers, HttpResponseStatus.ACCEPTED, "accepted");
    sender.buildResponseBody(response, String.class, clientResponse);
    assertEquals("accepted", clientResponse.getBody());
    Assert.assertNull(clientResponse.getProblemDetails());

    // Entity success
    clientResponse = new ClientResponse<>();
    response = new MockResponse(headers, HttpResponseStatus.OK, Op.of("type", "success"));
    sender.buildResponseBody(response, String.class, clientResponse);
    Assert.assertNotNull(clientResponse.getBody());
    Assert.assertNull(clientResponse.getProblemDetails());

    // String fail plain/text
    clientResponse = new ClientResponse<>();
    ProblemDetails problemDetails = new ProblemDetails();
    problemDetails.setCause("STRING-FAIL-TEXT");
    response = new MockResponse(headers, HttpResponseStatus.BAD_REQUEST, problemDetails);
    sender.buildResponseBody(response, String.class, clientResponse);
    Assert.assertNotNull(clientResponse.getProblemDetails());
    assertEquals("STRING-FAIL-TEXT", clientResponse.getProblemDetails().getCause());
    Assert.assertNull(clientResponse.getBody());

    // Entity fail plain/text
    clientResponse = new ClientResponse<>();
    response = new MockResponse(headers, HttpResponseStatus.BAD_REQUEST, "entity fail");
    sender.buildResponseBody(response, String.class, clientResponse);
    Assert.assertNull(clientResponse.getProblemDetails());
    Assert.assertNull(clientResponse.getBody());

    // Entity fail application/json
    clientResponse = new ClientResponse<>();
    problemDetails.setCause("STRING-FAIL-JSON");
    response =
        new MockResponse(
            Map.of(HTTP2_CONTENT_TYPE, "application/json"),
            HttpResponseStatus.BAD_REQUEST,
            problemDetails);
    sender.buildResponseBody(response, String.class, clientResponse);
    Assert.assertNotNull(clientResponse.getProblemDetails());
    assertEquals("STRING-FAIL-JSON", clientResponse.getProblemDetails().getCause());
    Assert.assertNull(clientResponse.getBody());
  }

  @Test
  public void genResponseCompletionStage_with_timeout_exception() throws Exception{

    ClientRequest<String> request = new ClientRequest<>();
    request.setUrl("http://localhost:7447");
    request.setHttpMethod(HttpMethod.POST);
    MDC.put(TRACE_ID, "test-traceId");
    CompletionStage<ClientResponse<String>> response =
        sender.genResponseCompletionStage(request, String.class);
    AtomicReference<Throwable> capturedException = new AtomicReference<>();
    response.exceptionally(ex-> {
          capturedException.set(ex);
          return null;
        }).toCompletableFuture()
        .get();

    Assert.assertNotNull(capturedException.get());
    Throwable cause = capturedException.get().getCause();
    //exception handler have been called, so get a IllegalStateException wrapped with ConnectTimeoutException
    assertEquals(HttpClientException.class, cause.getClass());
  }
  @Test
  public void genResponseCompletionStage_with_server_timeout_exception()  throws Exception {

    ClientRequest<String> request = new ClientRequest<>();
    request.setUrl("http://localhost:7747");
    MDC.put(TRACE_ID, "test-traceId");
    request.setHttpMethod(HttpMethod.DELETE);

    //issue DELETE request to get done
    CompletionStage<ClientResponse<String>> deleteResponse =
        sender.genResponseCompletionStage(request, String.class);

    //verify no exception
    Assert.assertEquals(HttpStatus.NO_CONTENT, deleteResponse.toCompletableFuture().get().getHttpStatus());

    //then issue post request  to get timeout, the mock server will block the POST request
    request.setHttpMethod(HttpMethod.POST);
    CompletionStage<ClientResponse<String>> response =
        sender.genResponseCompletionStage(request, String.class);
    onException(()-> response.toCompletableFuture().get())
        .expect(ExecutionException.class, e-> {
          String error = ExceptionUtils.getStackTrace(e);
          assertTrue(Op.has(error, "HttpTimeoutException"));
        });

  }

  @Test
  public void post_with_server_timeout_exception(){
    ClientRequest<String> request = new ClientRequest<>();
    request.setUrl("http://localhost:7747");
    MDC.put(TRACE_ID, "test-traceId");

    //issue DELETE request to get done
    onException(()-> sender.post(request).block())
        .expect(HttpTimeoutException.class, e -> {
          assertTrue(Op.has(ExceptionUtils.getStackTrace(e), "HttpTimeoutException"));
        });

  }

  @Test
  public void request_with_https(){
    //send request with https, expect it will send out with http
    ClientRequest<String> request = new ClientRequest<>();
    request.setUrl("https://localhost:7747");
    ClientResponse<String> response = sender.delete(request).block();
    assertEquals(204, response.getHttpStatus().value());
  }

  @Test
  public void doRequest_with_redirection()  throws Exception {
    CALL_TIMES.clear();
    ClientRequest<String> clientRequest = new ClientRequest<>(REDIRECT_URL);
    clientRequest.setEnableRedirect(true);
    clientRequest.setHttpMethod(HttpMethod.POST);
    MDC.put(TRACE_ID, "test-traceId");
    CompletionStage<ClientResponse<String>> clientResponse =  sender.doRequest(clientRequest,
        String.class);
    //verify no exception
    Assert.assertEquals(HttpStatus.TEMPORARY_REDIRECT,
        clientResponse.toCompletableFuture().get().getHttpStatus());
    Assert.assertFalse(clientRequest.isEnableRedirect());
    verify(sender, times(2)).doRequest(eq(clientRequest),
        eq(String.class));

    Assert.assertEquals(2, getCallTime(HttpMethod.POST, "/redirect"));
  }

  @Test
  public void handleResponse_no_location_header() {
    CALL_TIMES.clear();
    ClientRequest<String> request = new ClientRequest<>(REDIRECT_URL);
    request.setEnableRedirect(true);
    request.setHttpMethod(HttpMethod.POST);
    MDC.put(TRACE_ID, "test-traceId");
    HttpResponse response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE,
        MediaType.APPLICATION_JSON_VALUE), HttpResponseStatus.TEMPORARY_REDIRECT,null);
    sender.handleResponse(response, String.class, request);
    Assert.assertFalse(request.isEnableRedirect());
    verify(sender, times(0)).doRequest(any(ClientRequest.class),
        eq(String.class));
    Assert.assertEquals(0, getCallTime(HttpMethod.POST, "/redirect"));

  }

  @Test
  public void handleResponse_with_location_header() {
    CALL_TIMES.clear();
    ClientRequest<String> request = new ClientRequest<>(REDIRECT_URL);
    request.setEnableRedirect(true);
    request.setHttpMethod(HttpMethod.POST);
    MDC.put(TRACE_ID, "test-traceId");
    HttpResponse response = new MockResponse(Map.of(HTTP2_CONTENT_TYPE,
        MediaType.APPLICATION_JSON_VALUE, "location", REDIRECT_URL),
        HttpResponseStatus.TEMPORARY_REDIRECT,
        null);
    sender.handleResponse(response, String.class, request);
    Assert.assertFalse(request.isEnableRedirect());
    verify(sender, times(1)).doRequest(any(ClientRequest.class), eq(String.class));
  }

  @Test
  public void getLocationTest() {
    HttpResponse response = new MockResponse(Map.of("location", REDIRECT_URL));
    Assert.assertEquals(REDIRECT_URL, sender.getLocation(response));

    response = new MockResponse(Map.of("location1", REDIRECT_URL));
    Assert.assertNull(sender.getLocation(response));
  }

  private int getCallTime(HttpMethod method, String path){
    String key = method.toString() + path;
    System.out.println("get call times by key: " + key);
    System.out.println("call times: " + CALL_TIMES);
    return CALL_TIMES.getOrDefault(key, 0);
  }

  static class MockResponse extends HttpResponse {

    private final Map<String, String> headers;
    private HttpResponseStatus httpResponseStatus;
    private Object body;

    public MockResponse(Map<String, String> headers, HttpResponseStatus httpResponseStatus, Object body) {
      super(null);
      this.httpResponseStatus = httpResponseStatus;
      this.body = body;
      this.headers = headers;
    }
    public MockResponse(Map<String, String> headers, Object body) {
      this(headers, null, body);
    }

    public MockResponse(Map<String, String> headers) {
      this(headers, null, null);
    }
    @Override
    public HttpResponseStatus status() {
      return this.httpResponseStatus;
    }

    @Override
    public CharSequence header(CharSequence key) {
      return headers.get(key);
    }
    @Override
    public Headers<CharSequence, CharSequence, ? extends Headers> headers() {
      DefaultHttp2Headers entries = new DefaultHttp2Headers();
      Op.each(headers, (k,v)-> {
        entries.set(k, v);
      });
      return entries;
    }

    @Override
    public Object readBody(Class<?> aClass) {
      return this.body;
    }
  }
}