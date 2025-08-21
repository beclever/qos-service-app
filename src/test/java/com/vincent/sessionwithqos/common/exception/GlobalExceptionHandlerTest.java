package com.vincent.sessionwithqos.common.exception;

import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_DETAILED_INFO;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import com.datastax.oss.driver.api.core.DriverException;
import com.datastax.oss.driver.api.core.servererrors.InvalidQueryException;
.ees.common.api.model.ProblemDetails;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.common.model.HttpErrorResponse;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import java.util.HashMap;
import java.util.Map;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.cassandra.CassandraAuthenticationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.MethodNotAllowedException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class GlobalExceptionHandlerTest {

  @Mock
  private HttpErrorResponseBuilder httpErrorResponseBuilder;
  @Mock
  private HttpErrorResponse httpErrorResponse;
  @Mock
  private ServerWebExchange serverWebExchange;
  @Mock
  private DataAccessException dataAccessException;
  @Mock
  private ServerWebInputException serverWebInputException;
  @Mock
  private MethodParameter methodParameter;
  @Mock
  private UnsupportedMediaTypeStatusException unsupportedMediaTypeStatusException;
  @Mock
  private HttpMessageNotReadableException httpMessageNotReadableException;
  @Mock
  private HttpMessageNotWritableException httpMessageNotWritableException;
  @Mock
  private MethodNotAllowedException methodNotAllowedException;

  @Mock
  private AlarmHelper alarmHelper;
  @InjectMocks
  private GlobalExceptionHandler exceptionHandler;

  private ProblemDetails problemDetails;
  private HttpHeaders httpHeaders;
  static Logger LOGGER;

  @BeforeClass
  public static void setUp() {
    String packageName = "com.vincent.sessionwithqos.common.exception";
    ch.qos.logback.classic.Logger root = (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(
        packageName);
    root.setLevel(Level.DEBUG);
  }

  @Before
  public void before() throws Exception {
    problemDetails = new ProblemDetails();
    httpHeaders = new HttpHeaders();
    httpHeaders.setContentType(MediaType.valueOf("application/problem+json"));

    when(httpErrorResponseBuilder.build(Mockito.any()))
        .thenReturn(httpErrorResponse);
    when(httpErrorResponse.getProblemDetails()).thenReturn(this.problemDetails);
    when(httpErrorResponse.getHttpStatus()).thenReturn(HttpStatus.INTERNAL_SERVER_ERROR);
    ServerHttpRequest request = mock(ServerHttpRequest.class);
    when(request.getMethod()).thenReturn(HttpMethod.GET);

    when(serverWebExchange.getRequest()).thenReturn(request);
    doNothing().when(alarmHelper).raiseDbAlarm(any(Throwable.class));
  }

  @Test
  public void handleBusinessExceptionTest() {
    BusinessException businessException =
        new BusinessException(
            CommonReasonCode.BACKEND_SERVICE_ERROR,
            "Test business exception");

    when(
        httpErrorResponseBuilder.build(businessException))
        .thenReturn(httpErrorResponse);
    when(httpErrorResponse.getProblemDetails()).thenReturn(this.problemDetails);
    when(httpErrorResponse.getHttpStatus()).thenReturn(HttpStatus.INTERNAL_SERVER_ERROR);

    ResponseEntity<ProblemDetails> result =
        exceptionHandler
            .handleBusinessException(businessException, serverWebExchange)
            .block();

    Assert.assertEquals(
        result,
        new ResponseEntity<ProblemDetails>(
            httpErrorResponse.getProblemDetails(), httpHeaders, httpErrorResponse.getHttpStatus()));
  }

  @Test
  public void handleBusinessExceptionWithEwiNotifyCodeTest() {
    BusinessException businessException =
        new BusinessException(
            CommonReasonCode.BACKEND_SERVICE_ERROR,
            "Test business exception");

    when(
        httpErrorResponseBuilder.build(businessException))
        .thenReturn(httpErrorResponse);
    when(httpErrorResponse.getProblemDetails()).thenReturn(this.problemDetails);
    when(httpErrorResponse.getHttpStatus()).thenReturn(HttpStatus.INTERNAL_SERVER_ERROR);

    ResponseEntity<ProblemDetails> result =
        exceptionHandler
            .handleBusinessException(businessException, serverWebExchange)
            .block();

    Assert.assertEquals(
        result,
        new ResponseEntity<ProblemDetails>(
            httpErrorResponse.getProblemDetails(), httpHeaders, httpErrorResponse.getHttpStatus()));
  }

  @Test
  public void testHandleServerWebInputException_411() {
    ServerWebInputException ex = new ServerWebInputException("error");
    when(serverWebExchange.getRequest().getMethod()).thenReturn(HttpMethod.PATCH);
    when(serverWebExchange.getRequest().getHeaders()).thenReturn(new HttpHeaders());

    HttpErrorResponseBuilder httpErrorResponseBuilder1 = new HttpErrorResponseBuilder();
    BusinessException exception1 = new BusinessException(CommonReasonCode.LENGTH_REQUIRED,
            ErrorMsgConstants.LENGTH_REQUIRED);
    HttpErrorResponse httpErrorResponse1 = httpErrorResponseBuilder1.build(exception1);
    when(httpErrorResponseBuilder.build(Mockito.any()))
            .thenReturn(httpErrorResponse1);
    StepVerifier.create(exceptionHandler.handleServerWebInputException(ex, serverWebExchange))
            .expectNextMatches(
                    response -> {
                      Assert.assertNull(response.getBody().getCause());
                      Assert.assertEquals(HttpStatus.LENGTH_REQUIRED, response.getStatusCode());
                      Assert.assertEquals(
                              HttpStatus.LENGTH_REQUIRED.value(), response.getBody().getStatus());
                      Assert.assertEquals(ErrorMsgConstants.LENGTH_REQUIRED, response.getBody().getDetail());
                      Assert.assertEquals(
                              "Length Required", response.getBody().getTitle());
                      return true;
                    })
            .verifyComplete();
  }



  @Test
  public void handleUnexpectedExceptionTest() {
    ResponseEntity<ProblemDetails> result =
        exceptionHandler
            .handleUnexpectedException(new Exception(), serverWebExchange)
            .block();

    Assert.assertEquals(
        result,
        new ResponseEntity<ProblemDetails>(
            httpErrorResponse.getProblemDetails(), httpHeaders, httpErrorResponse.getHttpStatus()));
  }



  @Test
  public void handleServerWebInputExceptionTest() {
    when(serverWebInputException.getMethodParameter()).thenReturn(methodParameter);
    when(methodParameter.getParameterName()).thenReturn("testParam");
    ResponseEntity<ProblemDetails> result =
        exceptionHandler
            .handleServerWebInputException(serverWebInputException, serverWebExchange)
            .block();

    Assert.assertEquals(
        result,
        new ResponseEntity<ProblemDetails>(
            httpErrorResponse.getProblemDetails(), httpHeaders, httpErrorResponse.getHttpStatus()));
  }

  @Test
  public void handleHttpMediaTypeNotSupportedTest() {
    ResponseEntity<ProblemDetails> result =
        exceptionHandler
            .handleHttpMediaTypeNotSupported(unsupportedMediaTypeStatusException, serverWebExchange)
            .block();

    Assert.assertEquals(
        result,
        new ResponseEntity<ProblemDetails>(
            httpErrorResponse.getProblemDetails(), httpHeaders, httpErrorResponse.getHttpStatus()));
  }

  @Test
  public void handleHttpMessageNotReadableTest() {
    ResponseEntity<ProblemDetails> result =
        exceptionHandler
            .handleHttpMessageNotReadable(httpMessageNotReadableException, serverWebExchange)
            .block();

    Assert.assertEquals(
        result,
        new ResponseEntity<ProblemDetails>(
            httpErrorResponse.getProblemDetails(), httpHeaders, httpErrorResponse.getHttpStatus()));
  }

  @Test
  public void handleHttpMessageNotWritableTest() {
    ResponseEntity<ProblemDetails> result =
        exceptionHandler
            .handleHttpMessageNotWritable(httpMessageNotWritableException, serverWebExchange)
            .block();

    Assert.assertEquals(
        result,
        new ResponseEntity<ProblemDetails>(
            httpErrorResponse.getProblemDetails(), httpHeaders, httpErrorResponse.getHttpStatus()));
  }

  @Test
  public void handleTest() {
    ServerHttpResponse response = mock(ServerHttpResponse.class);
    when(serverWebExchange.getResponse()).thenReturn(response);
    DataBufferFactory buffer = mock(DataBufferFactory.class);
    when(response.bufferFactory()).thenReturn(buffer);
    DataBuffer dataBuffer = mock(DataBuffer.class);
    when(buffer.wrap( Mockito.any(byte[].class))).thenReturn(dataBuffer);
    when(response.getHeaders()).thenReturn(httpHeaders);
    Mono<Void> result = Mono.empty();
    when(response.writeWith(any())).thenReturn(result);

    // METHOD_NOT_ALLOWED
    when(methodNotAllowedException.getStatus()).thenReturn(HttpStatus.METHOD_NOT_ALLOWED);
    StepVerifier.create(exceptionHandler.handle(serverWebExchange, methodNotAllowedException))
        .expectNext();
    StepVerifier.create(exceptionHandler.handle(serverWebExchange, new Exception()))
        .expectNext();

    // UNSUPPORTED_MEDIA_TYPE
    when(methodNotAllowedException.getStatus()).thenReturn(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    StepVerifier.create(exceptionHandler.handle(serverWebExchange, methodNotAllowedException))
            .expectNext();

    // NOT_FOUND
    when(methodNotAllowedException.getStatus()).thenReturn(HttpStatus.NOT_FOUND);
    StepVerifier.create(exceptionHandler.handle(serverWebExchange, methodNotAllowedException))
            .expectNext();

    // NOT_ACCEPTABLE
    when(methodNotAllowedException.getStatus()).thenReturn(HttpStatus.NOT_ACCEPTABLE);
    StepVerifier.create(exceptionHandler.handle(serverWebExchange, methodNotAllowedException))
            .expectNext();

    //handle license exception
    clearInvocations(response);
    clearInvocations(httpErrorResponseBuilder);
    BusinessException licenseErrorException = mock(LicenseErrorException.class);
    when(httpErrorResponse.getHttpStatus()).thenReturn(HttpStatus.INTERNAL_SERVER_ERROR);
    StepVerifier.create(exceptionHandler.handle(serverWebExchange, licenseErrorException))
        .verifyComplete();
    verify(httpErrorResponseBuilder).build(any(LicenseErrorException.class));
    verify(response).setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR);
    //handle ResponseStatusException
    clearInvocations(response);
    ResponseStatusException responseStatusException = mock(ResponseStatusException.class);
    when(httpErrorResponse.getHttpStatus()).thenReturn(HttpStatus.BAD_REQUEST);
    when(responseStatusException.getStatus()).thenReturn(HttpStatus.INTERNAL_SERVER_ERROR);
    StepVerifier.create(exceptionHandler.handle(serverWebExchange, responseStatusException))
        .verifyComplete();
    verify(response).setStatusCode(HttpStatus.BAD_REQUEST);


  }

  @Test
  public void handleBusinessExceptionCauseAttribute() {
    ServerHttpResponse response = mock(ServerHttpResponse.class);
    Map<String, Object> attributes = new HashMap<>();
    when(serverWebExchange.getResponse()).thenReturn(response);
    when(serverWebExchange.getAttributes()).thenReturn(attributes);
    DataBufferFactory buffer = mock(DataBufferFactory.class);
    when(response.bufferFactory()).thenReturn(buffer);
    DataBuffer dataBuffer = mock(DataBuffer.class);
    when(buffer.wrap(Mockito.any(byte[].class))).thenReturn(dataBuffer);
    when(response.getHeaders()).thenReturn(httpHeaders);
    Mono<Void> result = Mono.empty();
    when(response.writeWith(any())).thenReturn(result);

    BusinessException businessException = BusinessException.of(BusinessReasonCode.OPERATION_STATE_DISABLED);
    problemDetails.setCause("SYSTEM_FAILURE");
    when(
            httpErrorResponseBuilder.build(businessException))
            .thenReturn(httpErrorResponse);
    when(httpErrorResponse.getProblemDetails()).thenReturn(this.problemDetails);
    when(httpErrorResponse.getHttpStatus()).thenReturn(HttpStatus.INTERNAL_SERVER_ERROR);

    exceptionHandler.handle(serverWebExchange, businessException);
    Assert.assertEquals("SYSTEM_FAILURE", attributes.get(LABEL_DETAILED_INFO));
  }

  @Test
  public void handleDataAccessException_with_dataAccessException() {
    DataAccessException dataAccessException =
        new CassandraAuthenticationException(null, "anyString" ,new RuntimeException("any exception"));
    exceptionHandler.handleDataAccessException(dataAccessException, serverWebExchange).block();

    verify(alarmHelper, times(1)).raiseDbAlarm(dataAccessException);

    ResponseEntity<ProblemDetails> result =  exceptionHandler.handleDataAccessException(dataAccessException, serverWebExchange)
            .block();

    Assert.assertEquals(result,  new ResponseEntity<>(httpErrorResponse.getProblemDetails(), httpHeaders, httpErrorResponse.getHttpStatus()));
  }


  @Test
  public void handleDataAccessException_with_DriveException() {
    DriverException dataAccessException = new InvalidQueryException(null,  "my fault");
    exceptionHandler.handleDataAccessException(dataAccessException, serverWebExchange).block();
    verify(alarmHelper, times(1)).raiseDbAlarm(dataAccessException);
  }
}
