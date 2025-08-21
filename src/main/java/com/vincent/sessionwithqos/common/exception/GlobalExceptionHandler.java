
package com.vincent.sessionwithqos.common.exception;

import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.UNSUPPORTED_MEDIA_TYPE;

import com.datastax.oss.driver.api.core.AllNodesFailedException;
import com.datastax.oss.driver.api.core.DriverException;
import com.datastax.oss.driver.api.core.DriverExecutionException;
import com.datastax.oss.driver.api.core.DriverTimeoutException;
import com.datastax.oss.driver.api.core.InvalidKeyspaceException;
import com.datastax.oss.driver.api.core.connection.BusyConnectionException;
import com.datastax.oss.driver.api.core.connection.ConnectionInitException;
import com.datastax.oss.driver.api.core.servererrors.QueryExecutionException;
import com.datastax.oss.driver.api.core.servererrors.QueryValidationException;
.ees.common.api.model.ProblemDetails;
.ees.common.util.GsonUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.oam.pm.MetricConstants;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import com.vincent.sep.common.api.compatibility.code.ReasonCode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.dao.DataAccessException;
import org.springframework.data.cassandra.CassandraAuthenticationException;
import org.springframework.data.cassandra.CassandraConnectionFailureException;
import org.springframework.data.cassandra.CassandraReadTimeoutException;
import org.springframework.data.cassandra.CassandraWriteTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.MethodNotAllowedException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

@Slf4j
@ControllerAdvice
@Order(-4)
public class GlobalExceptionHandler implements WebExceptionHandler {
  private static final List<HttpMethod> METHODS_NEED_CONTENT_LENGTH = List.of(POST, PATCH);
  private static final MediaType ERROR_CONTENT_TYPE = MediaType.valueOf("application/problem+json");

  private AlarmHelper alarmHelper;

  private HttpErrorResponseBuilder httpErrorResponseBuilder;

  @Autowired
  public void setAlarmHelper(AlarmHelper alarmHelper) {
    this.alarmHelper = alarmHelper;
  }

  @Autowired
  public void setHttpErrorResponseBuilder(HttpErrorResponseBuilder httpErrorResponseBuilder) {
    this.httpErrorResponseBuilder = httpErrorResponseBuilder;
  }

  @ExceptionHandler({BusinessException.class})
  public Mono<ResponseEntity<ProblemDetails>> handleBusinessException(
      BusinessException ex, ServerWebExchange serverWebExchange) { //NOSONAR
    return buildResponse(ex);
  }

  /**
   * to handle exception come from Spring data wrapper.
   */
  @ExceptionHandler({
      CassandraAuthenticationException.class,
      CassandraConnectionFailureException.class,
      CassandraReadTimeoutException.class,
      CassandraWriteTimeoutException.class,
  })
  public Mono<ResponseEntity<ProblemDetails>> handleDataAccessException(
      DataAccessException e, ServerWebExchange serverWebExchange) { //NOSONAR
    return buildDbError(e);
  }

  /**
   * to handle exception come from Cassandra datastax client lib.
   */
  @ExceptionHandler({
      DriverTimeoutException.class,
      DriverExecutionException.class,
      ConnectionInitException.class,
      AllNodesFailedException.class,
      BusyConnectionException.class,
      InvalidKeyspaceException.class,
      QueryExecutionException.class,
      QueryValidationException.class
  })
  public Mono<ResponseEntity<ProblemDetails>> handleDataAccessException(
      DriverException e, ServerWebExchange serverWebExchange) {
    return buildDbError(e);
  }

  private Mono<ResponseEntity<ProblemDetails>> buildDbError(RuntimeException e) {
    logErrorWithDetail("DB access exception: ", e);
    alarmHelper.raiseDbAlarm(e);
    String message = "Internal Server Error " + BusinessReasonCode.DB_ACCESS_ERROR.getCode();
    return buildResponse(CommonReasonCode.BACKEND_SERVICE_ERROR, message);
  }

  @ExceptionHandler({Exception.class})
  public Mono<ResponseEntity<ProblemDetails>> handleUnexpectedException(
      Exception ex, ServerWebExchange serverWebExchange) {
    logErrorWithDetail("Unexpected http exception: ", ex);
    String message = "Internal Server Error " + BusinessReasonCode.EES_QOS_INTERNAL_ERROR.getCode();
    return buildResponse(CommonReasonCode.BACKEND_SERVICE_ERROR, message);
  }

  @ExceptionHandler({ServerWebInputException.class})
  public Mono<ResponseEntity<ProblemDetails>> handleServerWebInputException(
      ServerWebInputException ex, ServerWebExchange serverWebExchange) {

    String name = ex.getMethodParameter() != null ? ex.getMethodParameter().getParameterName() : "";
    log.error("ServerWebInputException exception: {}, name:{}", ex.getMessage(), name);
    if (log.isDebugEnabled()) {
      log.error("ServerWebInputException exception: ", ex);
    }
    ServerHttpRequest request = serverWebExchange.getRequest();
    if (METHODS_NEED_CONTENT_LENGTH.contains(request.getMethod())
        && !request.getHeaders().containsKey(HttpHeaders.CONTENT_LENGTH)) {
      log.debug("Content-Length does not exist.");
      return buildResponse(CommonReasonCode.LENGTH_REQUIRED, ErrorMsgConstants.LENGTH_REQUIRED);
    }
    return buildResponse(CommonReasonCode.PAYLOAD_FORMAT_INVALID, "Payload format is invalid");
  }

  @ExceptionHandler({UnsupportedMediaTypeStatusException.class})
  public Mono<ResponseEntity<ProblemDetails>> handleHttpMediaTypeNotSupported(
      UnsupportedMediaTypeStatusException ex, ServerWebExchange serverWebExchange) {
    log.error(
        "HttpMediaTypeNotSupported Exception: {}, request contentType: {}, "
            + "supported mediaType:{}, resolvable bodyType:{}",
        ex.getMessage(),
        ex.getContentType(),
        ex.getSupportedMediaTypes(),
        ex.getBodyType());
    if (log.isDebugEnabled()) {
      log.error("HttpMediaTypeNotSupported exception: ", ex);
    }
    return buildResponse(CommonReasonCode.UNSUPPORTED_MEDIA_TYPE, UNSUPPORTED_MEDIA_TYPE);
  }

  @ExceptionHandler({HttpMessageNotReadableException.class})
  public Mono<ResponseEntity<ProblemDetails>> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex, ServerWebExchange serverWebExchange) {
    logError("HttpMessageNotReadable exception: ", ex);
    return buildResponse(CommonReasonCode.BACKEND_SERVICE_ERROR, "Message is not readable");
  }

  @ExceptionHandler({HttpMessageNotWritableException.class})
  public Mono<ResponseEntity<ProblemDetails>> handleHttpMessageNotWritable(
      HttpMessageNotWritableException ex, ServerWebExchange serverWebExchange) {
    logError("HttpMessageNotWritable exception: ", ex);
    return buildResponse(CommonReasonCode.BACKEND_SERVICE_ERROR, INTERNAL_SERVER_ERROR);
  }

  @ExceptionHandler({DataBufferLimitException.class})
  public Mono<ResponseEntity<ProblemDetails>> handleDataBufferLimitException(
      DataBufferLimitException ex, ServerWebExchange serverWebExchange) {
    logError("DataBufferLimitException Exception:{}", ex);
    return buildResponse(CommonReasonCode.PAYLOAD_TOO_LARGE, ErrorMsgConstants.PAYLOAD_TOO_LARGE);
  }

  @Override
  public Mono<Void> handle(ServerWebExchange serverWebExchange, Throwable throwable) {
    logError("Internal exception: ", throwable);

    ResponseEntity<ProblemDetails> responseEntity;
    HttpHeaders headers = new HttpHeaders();
    if (throwable instanceof LicenseErrorException) {
      LicenseErrorException licenseErrorException = (LicenseErrorException) throwable;
      responseEntity = buildResponseEntity(licenseErrorException, headers);
    } else if (throwable instanceof UnsupportedMediaTypeStatusException) {
      responseEntity =
          buildResponseEntity(
              CommonReasonCode.UNSUPPORTED_MEDIA_TYPE, UNSUPPORTED_MEDIA_TYPE, headers);
      ResponseStatusException statusException = (ResponseStatusException) throwable;
      responseEntity = buildResponseEntity(statusException, headers);
    } else if (throwable instanceof BusinessException) {
      responseEntity = this.buildResponseEntity((BusinessException) throwable, headers);
      ProblemDetails body = responseEntity.getBody();
      if (body != null && body.getCause() != null) {
        serverWebExchange.getAttributes().put(MetricConstants.LABEL_DETAILED_INFO, body.getCause());
      }
    } else {
      responseEntity =
          buildResponseEntity(
              BusinessReasonCode.INTERNAL_SERVER_ERROR, INTERNAL_SERVER_ERROR, headers);
    }

    byte[] content = GsonUtil.toString(responseEntity.getBody()).getBytes(StandardCharsets.UTF_8);
    ServerHttpResponse response = serverWebExchange.getResponse();
    DataBuffer buffer = response.bufferFactory().wrap(content);
    response.setStatusCode(responseEntity.getStatusCode());
    response.getHeaders().putAll(responseEntity.getHeaders());
    return response.writeWith(Mono.just(buffer));
  }

  private void logError(String message, Throwable throwable) {
    log.error(message + " {}", throwable.getMessage());
    if (log.isDebugEnabled()) {
      log.error(message, throwable);
    }
  }

  private void logErrorWithDetail(String message, Exception ex) {
    Object cause = ex.getCause() == null ? ex.toString() : ex.getCause();
    Object firstStackMsg = Op.first(ex.getStackTrace(), () -> "");
    log.error(message + "cause: {}, message: {}, stacktrace entry: {}",  cause, ex.getMessage(),
        firstStackMsg);
    if (log.isDebugEnabled()) {
      log.error(message, ex);
    }
  }

  private BusinessException getBusinessException(ResponseStatusException throwable) {
    if (throwable == null) {
      return new BusinessException(
          CommonReasonCode.BACKEND_SERVICE_ERROR, ErrorMsgConstants.INTERNAL_SERVER_ERROR);
    }
    switch (throwable.getStatus()) {
      case METHOD_NOT_ALLOWED:
        return new BusinessException(
            BusinessReasonCode.METHOD_NOT_ALLOWED, ErrorMsgConstants.METHOD_NOT_ALLOWED);
      case UNSUPPORTED_MEDIA_TYPE:
        return new BusinessException(
            CommonReasonCode.UNSUPPORTED_MEDIA_TYPE, ErrorMsgConstants.UNSUPPORTED_MEDIA_TYPE);
      case NOT_FOUND:
        return new BusinessException(
            BusinessReasonCode.RESOURCE_URI_STRUCTURE_NOT_FOUND,
            ErrorMsgConstants.RESOURCE_URI_STRUCTURE_NOT_FOUND);
      case NOT_ACCEPTABLE:
        return new BusinessException(
            CommonReasonCode.NOT_ACCEPTABLE, ErrorMsgConstants.NOT_ACCEPTABLE);
      default:
        return new BusinessException(
            CommonReasonCode.BACKEND_SERVICE_ERROR, ErrorMsgConstants.INTERNAL_SERVER_ERROR);
    }
  }

  protected ResponseEntity<ProblemDetails> buildResponseEntity(BusinessException ex,
      HttpHeaders headers) {
    var response = httpErrorResponseBuilder.build(ex);
    headers.setContentType(ERROR_CONTENT_TYPE);
    return new ResponseEntity<>(response.getProblemDetails(), headers, response.getHttpStatus());
  }

  protected ResponseEntity<ProblemDetails> buildResponseEntity(ReasonCode reasonCode,
      HttpStatus statusCode, HttpHeaders headers) {
    BusinessException exception = new BusinessException(reasonCode, statusCode.getReasonPhrase());
    return buildResponseEntity(exception, headers);
  }


  protected ResponseEntity<ProblemDetails> buildResponseEntity(ResponseStatusException ex,
      HttpHeaders headers) {
    if (HttpStatus.METHOD_NOT_ALLOWED.equals(ex.getStatus())) {
      headers.setAllow(((MethodNotAllowedException) ex).getSupportedMethods());
    }
    BusinessException businessException = getBusinessException(ex);
    return buildResponseEntity(businessException, headers);
  }

  private Mono<ResponseEntity<ProblemDetails>> buildResponse(
      ReasonCode reasonCode, HttpStatus status) {
    return buildResponse(reasonCode, status.getReasonPhrase());
  }

  private Mono<ResponseEntity<ProblemDetails>> buildResponse(
      ReasonCode reasonCode, String message) {
    return buildResponse(new BusinessException(reasonCode, message));
  }

  protected Mono<ResponseEntity<ProblemDetails>> buildResponse(BusinessException ex) {
    if (ex.getReasonCode() == CommonReasonCode.BACKEND_SERVICE_ERROR) {
      log.error("Internal exception: {}", ex.getMessage());
    }
    if (log.isDebugEnabled()) {
      log.error("Internal exception: ", ex);
    }
    return Mono.just(this.buildResponseEntity(ex, new HttpHeaders()));
  }

}
