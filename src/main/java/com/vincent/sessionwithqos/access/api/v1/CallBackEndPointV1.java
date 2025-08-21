
package com.vincent.sessionwithqos.access.api.v1;

import com.vincent.sessionwithqos.common.constants.Constants;
import com.vincent.sessionwithqos.model.notification.MonitoringNotification;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * CallBack Endpoint(v1) for EES QoS .
 */
@RequestMapping(value = Constants.SBI_CALLBACK_BASE_PATH)
public interface CallBackEndPointV1 {

  @PostMapping(
      value = Constants.SBI_CALLBACK_NEFQOS_PATH,
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(code = HttpStatus.NO_CONTENT)
  Mono<Void> sessionEventReport(
      @RequestBody NefQosUserPlaneNotificationData request, @PathVariable("easId") String easId,
      @PathVariable("eesQoSSubId") String sessionId, ServerWebExchange exchange);

  @PostMapping(
      value = Constants.SBI_CALLBACK_NEFMONTE_PATH,
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(code = HttpStatus.NO_CONTENT)
  Mono<Void> nefMonteSessionEventReport(
      @RequestBody MonitoringNotification request, @PathVariable("easId") String easId,
      @PathVariable("eesQoSSubId") String sessionId, ServerWebExchange exchange);

}
