
package com.vincent.sessionwithqos.client.support;


import static com.vincent.sessionwithqos.common.constants.Constants.TRAFFIC_LOG_TAG;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.INTERNAL_SERVER_ERROR;
import static com.vincent.sep.common.api.compatibility.code.CommonReasonCode.BACKEND_SERVICE_ERROR;

.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.exception.ExceptionHelper;
import com.vincent.sessionwithqos.common.model.HttpError;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.util.LogHelper;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import java.util.Objects;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * A utility class to wrap the failover support for http request.
 * We should merge the logic into the Mono or HttpClient lib not here in the future.
 */
@Slf4j
@Component
public class FailOverHelper {
  protected static final String TAG = TRAFFIC_LOG_TAG;

  /**
   * send the request with general fail over support.
   */
  public <T, R> Mono<ClientResponse<R>> sendWithFailover(
      ClientRequest.Builder<T> requestBuilder,
      Function<ClientRequest<T>, Mono<ClientResponse<R>>> handler) {

    ClientRequest<T> request = requestBuilder.build();
    if (request == null) {
      log.debug("{} Can not found available failover apiRoot.", TAG);
      return Mono.empty();
    }

    return handler
        .apply(request)
        .map(HttpResult::new)
        .onErrorResume(
            e -> {
              logError("Fail to send request", e);
              return Mono.just(new HttpResult<>(e));
            })
        .flatMap(
            result -> {
              if (needsFailover(result)) {
                return handleFailOver(requestBuilder, handler, result);
              }
              return Mono.just(result);
            })
        .flatMap(
            result -> {
              String status = result.getResponseStatus();
              log.debug("{} Finish to send retry request, response status : {}.", TAG, status);
              if (result.getResponse() != null) {
                return Mono.just(result.getResponse());
              }

              if (result.getThrowable() != null) {
                log.error("{} Fail to send request, result: {}.", TAG, result);
                return Mono.error(result.getThrowable());
              }
              // It's not going to go there. Just to prevent compilation errors.
              return Mono.error(
                  new BusinessException(BACKEND_SERVICE_ERROR, INTERNAL_SERVER_ERROR));
            });
  }

  private <T, R> Mono<HttpResult<R>> handleFailOver(
      ClientRequest.Builder<T> requestBuilder,
      Function<ClientRequest<T>, Mono<ClientResponse<R>>> handler,
      HttpResult<R> httpResult) {

    ClientRequest<T> retryRequest = requestBuilder.build();
    if (retryRequest == null) {
      log.debug("{} Unable to find an available failover api root, abort retry.", TAG);
      return Mono.just(httpResult);
    }

    if (log.isDebugEnabled()) {
      log.debug("{} Send retry request during failover: {}.", TAG, PdpHelper.protect(retryRequest));
    }

    return handler
        .apply(retryRequest)
        .map(HttpResult::new)
        .onErrorResume(
            e -> {
              logError("Fail to send retry request", e);
              return Mono.just(new HttpResult<>(e));
            });
  }

  private boolean needsFailover(HttpResult<?> httpResult) {
    if (httpResult.getResponse() != null) {
      return needsFailover(httpResult.getResponse());
    }
    if (httpResult.getThrowable() != null) {
      return needsFailover(httpResult.getThrowable());
    }
    return false;
  }

  private boolean needsFailover(ClientResponse<?> response) {
    if (isSuccessStatus(response.getHttpStatus())) {
      return false;
    }

    int httpCode = response.getHttpStatus().value();
    HttpError httpError = CmConfiguration.getFailoverSupportError(httpCode);
    if (httpError == null) {
      log.debug("{} Http code {} need failover has not been configured.", TAG, httpCode);
      return false;
    }
    if (HttpStatus.SERVICE_UNAVAILABLE.equals(response.getHttpStatus())
        && response.withValidProblemDetails()) {
      log.debug("{} Http code 503 no need failOver when there is problemDetails in response", TAG);
      return false;
    }
    if (httpError.withFailOverCause()) {
      log.debug("{} Http code {} need failover.", TAG, httpCode);
      return true;
    }
    String cause = response.getProblemCause();
    if (Op.has(httpError.getCauses(), cause)) {
      log.debug("{} Http code {} need failover after checking causes in response, cause: {}",
          TAG, httpCode, cause);
      return true;
    }
    log.debug("{} Http code {} no need failover.", TAG, httpCode);
    return false;
  }


  private boolean needsFailover(Throwable throwable) {
    if (!ExceptionHelper.isHttpConnectException(throwable)) {
      return false;
    }
    log.debug("{} Connection exceptions are treated as 504", TAG);
    int httpCode = HttpStatus.GATEWAY_TIMEOUT.value();
    HttpError httpError = CmConfiguration.getFailoverSupportError(httpCode);
    if (httpError == null) {
      log.debug("{} No failover http error code for {} has been configured.", TAG, httpCode);
      return false;
    }
    if (httpError.withFailOverCause()) {
      log.debug("{} Http code {} need failOver.", TAG, httpCode);
      return true;
    }
    log.debug("{} Http code {} no need failOver.", TAG, httpCode);
    return false;
  }

  private boolean isSuccessStatus(HttpStatus httpStatus) {
    // hard code: 2xx and 4xx no need failOver
    return httpStatus.is2xxSuccessful() || httpStatus.is4xxClientError();
  }

  private void logError(String message, Throwable throwable) {
    LogHelper.error(log, throwable, Op.str("{} " + message));
  }

  private static class HttpResult<T> {

    private ClientResponse<T> response;
    private Throwable throwable;

    public HttpResult(ClientResponse<T> response) {
      this.response = response;
    }

    public HttpResult(Throwable throwable) {
      this.throwable = throwable;
    }

    public ClientResponse<T> getResponse() {
      return this.response;
    }

    public Throwable getThrowable() {
      return this.throwable;
    }

    public String getResponseStatus() {
      return response != null ? Objects.toString(response.getHttpStatus(), null) : null;
    }

    @Override
    public String toString() {
      return "HttpResult{"
          + "response="
          + PdpHelper.protect(response)
          + ", throwable="
          + throwable
          + '}';
    }
  }
}
