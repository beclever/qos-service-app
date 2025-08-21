
package com.vincent.sessionwithqos.common.support;

import static com.vincent.sessionwithqos.common.constants.Constants.TRACE_ID;
import static com.vincent.nef.http.Consumers.APPLICATION_JSON_CONSUMER;
import static com.vincent.nef.http.Consumers.UTF8_CONSUMER;
import static com.vincent.nef.http.Producers.APPLICATION_JSON_PRODUCER;
import static com.vincent.nef.http.Utils.APPLICATION_JSON;
import static com.vincent.nef.http.Utils.APPLICATION_PROBLEM_JSON;
import static com.vincent.nef.http.Utils.HTTP2_CONTENT_TYPE;
import static com.vincent.nef.http.Utils.PLAIN_TEXT;

import com.datastax.oss.driver.shaded.guava.common.collect.ImmutableMap;
.ees.common.api.model.ProblemDetails;
.ees.common.util.HttpUrlUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.common.util.MDCHelper;
import com.vincent.sessionwithqos.util.LogHelper;
import com.vincent.sessionwithqos.util.UrlUtil;
import com.vincent.nef.http.HttpClient;
import com.vincent.nef.http.HttpRequest;
import com.vincent.nef.http.HttpResponse;
import com.vincent.nef.http.ProtocolVersion;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.handler.codec.Headers;
import io.netty.handler.codec.http.HttpResponseStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Slf4j
public class AbstractWebClientSender {

  private static final String APPLICATION_MERGE_PATCH_JSON = "application/merge-patch+json";
  protected final HttpClient webClient;
  private final ObjectMapper objectMapper = new ObjectMapper();
  protected List<RequestInterceptor> requestInterceptors = new ArrayList<>();
  protected List<ResponseInterceptor> responseInterceptors = new ArrayList<>();
  protected static ImmutableMap<HttpMethod, io.netty.handler.codec.http.HttpMethod>
      methodMap = ImmutableMap.<HttpMethod, io.netty.handler.codec.http.HttpMethod>builder()
      .put(HttpMethod.POST, io.netty.handler.codec.http.HttpMethod.POST)
      .put(HttpMethod.GET, io.netty.handler.codec.http.HttpMethod.GET)
      .put(HttpMethod.PATCH, io.netty.handler.codec.http.HttpMethod.PATCH)
      .put(HttpMethod.DELETE, io.netty.handler.codec.http.HttpMethod.DELETE)
      .put(HttpMethod.PUT, io.netty.handler.codec.http.HttpMethod.PUT)
      .build();

  protected static final List<String> SUPPORT_JSON_TYPES = List.of(MediaType.APPLICATION_JSON_VALUE,
      MediaType.APPLICATION_PROBLEM_JSON_VALUE, MediaType.TEXT_PLAIN_VALUE);

  public AbstractWebClientSender(int connTimeout, int socketTimeout, int threads, String profile) {
    log.debug(
        "Init WebClientSender, connTimeout: {}, socketTimeout: {}, threads: {}.",
        connTimeout,
        socketTimeout,
        threads);
    ExecutorService postExecutor = new ThreadPoolExecutor(threads, threads,
        0L, TimeUnit.MILLISECONDS,
        new LinkedBlockingQueue<>(),
        new ThreadFactoryBuilder().setPriority(Thread.NORM_PRIORITY).setNameFormat(profile + "-%d")
            .build());
    webClient = HttpClient.builderFor(ProtocolVersion.HTTP_2_0)
        .clientThreads(threads)
        .postExecutor(postExecutor)
        .timeout(socketTimeout)
        .connectTimeout(connTimeout)
        .consumer(PLAIN_TEXT, UTF8_CONSUMER)
        .consumer(APPLICATION_JSON, APPLICATION_JSON_CONSUMER)
        .consumer(APPLICATION_PROBLEM_JSON, APPLICATION_JSON_CONSUMER)
        .producer(APPLICATION_JSON, APPLICATION_JSON_PRODUCER)
        .producer(APPLICATION_MERGE_PATCH_JSON, APPLICATION_JSON_PRODUCER)
        .allocator(new PooledByteBufAllocator(true))
        .build();
  }

  public <R> Mono<ClientResponse<String>> post(ClientRequest<R> request) {
    return execute(request, HttpMethod.POST, String.class);
  }

  public <T, R> Mono<ClientResponse<R>> post(ClientRequest<T> request, Class<R> responseClazz) {
    return execute(request, HttpMethod.POST, responseClazz);
  }

  public <T, R> Mono<ClientResponse<R>> patch(ClientRequest<T> request, Class<R> responseClazz) {
    return execute(request, HttpMethod.PATCH, responseClazz);
  }

  public <R> Mono<ClientResponse<String>> delete(ClientRequest<R> request) {
    return execute(request, HttpMethod.DELETE, String.class);
  }

  private <T, R> Mono<ClientResponse<R>> execute(
      ClientRequest<T> request, HttpMethod httpMethod, Class<R> responseClazz) {
    request.setHttpMethod(httpMethod);
    return Mono.fromCompletionStage(genResponseCompletionStage(request, responseClazz))
        .publishOn(Schedulers.parallel())
        .doOnEach(MDCHelper::copyContextToMDCFromSignal);
  }

  protected void recordError(ClientRequest<?> request, Throwable error) {
    if (error != null) {
      onError(request, error);
    }
  }

  protected  <R> CompletionStage<ClientResponse<R>> genResponseCompletionStage(
      ClientRequest<?> clientRequest, Class<R> responseClazz) {
    return doRequest(clientRequest, responseClazz).thenApply(resp -> resp);
  }

  protected <T> CompletionStage<ClientResponse<T>> doRequest(ClientRequest<?> clientRequest,
      Class<T> responseClazz) {
    HttpRequest httpRequest = buildRequestBuilder(clientRequest).build();
    String traceId = MDC.get(TRACE_ID);
    onSentRequest(clientRequest);
    log.debug("Send {} request: {}", clientRequest.getHttpMethod(), clientRequest.getUrl());
    return httpRequest
        .runAsync()
        .whenComplete((r, e) -> {
          MDC.put(TRACE_ID, traceId);
          if (e != null) {
            recordError(clientRequest, e);
          }
        })
        .thenCompose(r -> handleResponse(r, responseClazz, clientRequest));
  }

  protected <T> CompletionStage<ClientResponse<T>> handleResponse(HttpResponse response,
      Class<T> responseClazz, ClientRequest<?> clientRequest) {
    ClientResponse<T> clientResponse = buildResponse(response, responseClazz, clientRequest);
    int code = clientResponse.getHttpStatus().value();
    //handleRedirect
    if (code == 307 && clientRequest.isEnableRedirect()) {
      //The maximal times of redirection is 1.
      clientRequest.setEnableRedirect(false);
      String redirectUrl = getLocation(response);
      if (Op.notEmpty(redirectUrl)) {
        clientRequest.setUrl(redirectUrl);
        log.debug("Response code is {}, redirect to uri {}.", code, redirectUrl);
        return doRequest(clientRequest, responseClazz);
      }
      log.debug("Response code is {}, not redirect with empty location header.", code);
    }
    return CompletableFuture.completedStage(clientResponse);
  }

  protected String getLocation(HttpResponse httpResponse) {
    String redirectUrl = null;
    if (Op.notEmpty(httpResponse.headers())) {
      // Retrieve all headers to find the case-insensitive "location" header
      CharSequence locationName = Op.stream(httpResponse.headers().names())
          .filter(h -> StringUtils.equalsIgnoreCase(h, "location")).findFirst().orElse("");
      redirectUrl = Objects.toString(httpResponse.header(locationName), null);

    }
    return redirectUrl;
  }

  protected HttpRequest.Builder buildRequestBuilder(ClientRequest<?> request) {
    if (log.isDebugEnabled()) {
      log.debug("Build http2 request, method: {}, body: {}",
          request.getHttpMethod(), PdpHelper.protect(request.getBody()));
    }
    String uri = request.getUrl();
    HttpRequest.Builder builder =
        webClient
            .requestBuilder()
            .uri(HttpUrlUtil.normalizeRootUrl(uri))
            .method(methodMap.get(request.getHttpMethod()))
            .content(request.getBody());

    Map<String, String> headers = request.getHeaders();
    if (Op.notEmpty(headers)) {
      // netty http2 only support headers key with lowercase
      headers.forEach((k, v) -> builder.header(k.toLowerCase(), v));
    }
    return builder;
  }

  public String getRespBody(HttpResponse response) {
    if (isPlainText(response)) {
      return readEntity(response, String.class);
    }
    Map jsonRespMap = readEntity(response, Map.class);
    if (jsonRespMap == null) {
      return null;
    }

    String json = null;
    try {
      json = objectMapper.writeValueAsString(jsonRespMap);
    } catch (JsonProcessingException e) {
      log.warn("The response format is invalid, jsonRespMap: {}", jsonRespMap);
    }
    return json;
  }

  public <T> T readEntity(HttpResponse response, Class<T> type) {
    String mime = Objects.toString(response.header(HTTP2_CONTENT_TYPE), null);
    if (!isValidJsonHeader(mime)) {
      log.debug("The mime: {} is not accepted , body will be set null.", mime);
      return null;
    }

    T entity = null;
    try {
      Object v  = response.readBody(type);
      if (v == null) {
        if (response.status() != HttpResponseStatus.NO_CONTENT) {
          log.warn("Response body is null, status: {}, mime: {}.", response.status(), mime);
        }
        return null;
      }

      if (type.isInstance(v)) {
        entity =  (T) v;
      } else if (v.getClass() == byte[].class) {
        log.debug("Try to cast to byte[] when fail to read  type: {}, mime: {}, try ", type, mime);
        entity = objectMapper.readValue((byte[]) v, type);
      }
    } catch (Exception e) {
      LogHelper.warn(log, e, "Fail to parse the response");
    }
    return entity;
  }

  public <T> ClientResponse<T> buildResponse(
      HttpResponse response, Class<T> responseClazz, ClientRequest<?> request) {
    ClientResponse<T> clientResponse = new ClientResponse<>();
    HttpStatus status = HttpStatus.valueOf(response.status().code());
    clientResponse.setHttpStatus(status);
    if (log.isDebugEnabled()) {
      log.debug("Sent {} request successfully, url: {}, statusCode: {}.",
          request.getHttpMethod(), toUrlPath(request.getUrl()), status.value());
    }

    Headers<CharSequence, CharSequence, ? extends Headers> nettyHttpHeaders = response.headers();
    if (!nettyHttpHeaders.isEmpty()) {
      MultiValueMap<String, String> headers = new LinkedMultiValueMap<>();
      nettyHttpHeaders
          .names()
          .forEach(k -> headers.add(k.toString(), String.join(",", nettyHttpHeaders.getAll(k))));
      clientResponse.setHeaders(new HttpHeaders(headers));
    }

    buildResponseBody(response, responseClazz, clientResponse);
    clientResponse.setClientRequest(request);
    onReceivedResponse(clientResponse);
    return clientResponse;
  }

  /**
   * so we can reduce the size in log.
   * consider move it to a log helper class late.
   */
  protected String toUrlPath(String url) {
    return UrlUtil.getPath(url, url);
  }


  protected <T> void buildResponseBody(
      HttpResponse response, Class<T> responseClazz, ClientResponse<T> clientResponse) {
    boolean isString = responseClazz.isAssignableFrom(String.class);
    HttpStatus status = HttpStatus.valueOf(response.status().code());

    if (!status.is2xxSuccessful()) {
      if (!isString && isPlainText(response)) {
        String resp = readEntity(response, String.class);
        logPlainTextResponse(resp);
      } else {
        clientResponse.setProblemDetails(readEntity(response, ProblemDetails.class));
      }
      return;
    }

    if (isString) {
      String body = getRespBody(response);
      clientResponse.setBody((T) body);
      if (isPlainText(response)) {
        logPlainTextResponse(body);
      }
    } else {
      clientResponse.setBody(readEntity(response, responseClazz));
    }
  }

  private void logPlainTextResponse(String body) {
    log.debug("The mime is text/plain, pods maybe down, response: {}", body);
  }

  private boolean isPlainText(HttpResponse response) {
    String contentType = Objects.toString(response.header(HTTP2_CONTENT_TYPE), null);
    //need consider the characters compatibility issue
    return StringUtils.startsWith(contentType, PLAIN_TEXT);
  }

  /**
   * only accept: application/problem+json, application/json, text/plain, null(204 code).
   * It should print warning log when these kinds of response error occur.
   *
   */
  protected boolean isValidJsonHeader(String mime) {
    //consider the compatibility mode, the mime might include characters info
    return mime == null || Op.any(SUPPORT_JSON_TYPES, mime::startsWith);
  }

  protected <T> void onError(ClientRequest<T> clientRequest, Throwable error) {
    String msg = Op.str("Fail to send {} request: {}.",  clientRequest.getHttpMethod(),
        clientRequest.getUrl());
    log.error(msg, error);
    Op.each(
        requestInterceptors,
        i -> {
          try {
            i.onError(clientRequest, error);
          } catch (Exception ex) {
            log.warn("Fail to intercept request on error.", ex);
          }
        });
  }

  protected <T> void onSentRequest(ClientRequest<T> clientRequest) {
    Op.each(
        requestInterceptors,
        i -> {
          try {
            i.onSentRequest(clientRequest);
          } catch (Exception ex) {
            log.warn("Fail to intercept request on sent.", ex);
          }
        });
  }

  protected <T> void onReceivedResponse(ClientResponse<T> clientResponse) {
    Op.each(
        responseInterceptors,
        i -> {
          try {
            i.onReceivedResponse(clientResponse);
          } catch (Exception ex) {
            log.warn("Fail to intercept response on received.", ex);
          }
        });
  }

  public void registerRequestInterceptor(RequestInterceptor requestInterceptor) {
    requestInterceptors.add(requestInterceptor);
  }

  public void registerResponseInterceptor(ResponseInterceptor responseInterceptor) {
    responseInterceptors.add(responseInterceptor);
  }
}
