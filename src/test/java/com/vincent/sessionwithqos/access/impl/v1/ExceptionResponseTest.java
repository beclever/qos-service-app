package com.vincent.sessionwithqos.access.impl.v1;

import static com.vincent.sessionwithqos.common.constants.Constants.NBI_SESSIONS_PATH;
import static org.junit.Assert.assertEquals;

.ees.common.api.model.ProblemDetails;
import com.vincent.sessionwithqos.access.impl.v1.ExceptionResponseTest.TestConfig;
import com.vincent.sessionwithqos.common.constants.Constants;
import com.vincent.sessionwithqos.common.exception.GlobalExceptionHandler;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.util.JsonUtil;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpResponse;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.web.server.MethodNotAllowedException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;
import reactor.core.publisher.Mono;

/**
 * a UT to replace the CT to verify general 405 and 415 error.
 * We don't re-use GlobalExceptionHandler due to the impact of power mock which don't
 * cover all real exception path
 * and also have some issue by WebFluxTest due to ut current setting.
 * TODO: switch to controller based test （WebFluxTest） late.
 */
@RunWith(SpringRunner.class)
@Import(TestConfig.class)
public class ExceptionResponseTest {

  public static final String BASE_PATH = "http://localhost/" + Constants.NBI_BASE_PATH;

  @Configuration
  @ComponentScan({"com.vincent.sessionwithqos.common.exception","com.vincent.sessionwithqos.oam.fm"})
  public static class TestConfig {

  }
  @MockBean
  private AlarmHelper alarmHelper;
  @Autowired
  private GlobalExceptionHandler exceptionHandler;


  @Test
  public void handleUnexpectedException_with_500_response()  {
    ResponseEntity<ProblemDetails> result =  exceptionHandler.handleUnexpectedException(new Exception(), null)
        .block();
    String expected = "{"
        + "\"type\":\"about:blank\","
        + "\"title\":\"Internal Server Error\","
        + "\"status\":500,"
        + "\"detail\":\"Internal Server Error 5100\""
        + "}";
    String expectedHeader = "{\"Content-Type\":[\"application/problem+json\"]}";
    assertEquals(expected, toJson(result.getBody()));
    assertEquals( expectedHeader, toJson(result.getHeaders()));
  }


  @Test
  public void handleException_with_405_response()  {
    String expected = "{"
        + "\"type\":\"about:blank\","
        + "\"title\":\"Method Not Allowed\","
        + "\"status\":405,"
        + "\"detail\":\"HTTP method of the HTTP request is not supported by the target resource of the API\""
        + "}";

    ServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get(BASE_PATH + "/" +NBI_SESSIONS_PATH));
    MethodNotAllowedException exception = new MethodNotAllowedException(HttpMethod.DELETE, null);

    //to general path
    Mono<Void> result = exceptionHandler.handle(exchange, exception);
    result.block();
    MockServerHttpResponse response = (MockServerHttpResponse) exchange.getResponse();
    assertEquals(expected, response.getBodyAsString().block());
  }

  @Test
  public void handleException_with_415_response()  {
    String expected = "{"
        + "\"type\":\"about:blank\","
        + "\"title\":\"Unsupported Media Type\","
        + "\"status\":415,"
        + "\"detail\":\"Unsupported Media Type\""
        + "}";

    ServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get(BASE_PATH + "/" +NBI_SESSIONS_PATH));
    UnsupportedMediaTypeStatusException exception = new UnsupportedMediaTypeStatusException(
        MediaType.APPLICATION_XML, List.of(MediaType.APPLICATION_JSON));

    Mono<Void> result = exceptionHandler.handle(exchange, exception);
    result.block();
    MockServerHttpResponse response = (MockServerHttpResponse) exchange.getResponse();

    assertEquals(expected, response.getBodyAsString().block());

    Mono<ResponseEntity<ProblemDetails>> entity = exceptionHandler.handleHttpMediaTypeNotSupported(exception, exchange);
    assertEquals(expected, toJson(entity.block().getBody()));
  }

  @Test
  public void handleException_with_413_response()  {
    String expected = "{"
        + "\"type\":\"about:blank\","
        + "\"title\":\"Payload Too Large\","
        + "\"status\":413,"
        + "\"detail\":\"The size of payload is too large\""
        + "}";

    ServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get(BASE_PATH + "/" +NBI_SESSIONS_PATH));
    DataBufferLimitException exception = new DataBufferLimitException("buffer limit exceeded");

    ResponseEntity<ProblemDetails> result = exceptionHandler.handleDataBufferLimitException(exception, exchange)
        .block();

    assertEquals(expected, toJson(result.getBody()));
  }

  private String toJson(Object result) {
    try {
      return JsonUtil.toJson(result);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}
