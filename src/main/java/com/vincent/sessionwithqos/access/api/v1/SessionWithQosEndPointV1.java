
package com.vincent.sessionwithqos.access.api.v1;

import com.vincent.sessionwithqos.common.constants.Constants;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Endpoint(v1) for EES QoS .
 */
@RequestMapping(value = Constants.NBI_BASE_PATH)
public interface SessionWithQosEndPointV1 {

  @PostMapping(
      value = Constants.NBI_SESSIONS_PATH,
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(code = HttpStatus.CREATED)
  Mono<SessionWithQoS> createSessionWithQoS(
      @RequestBody SessionWithQoS request, ServerWebExchange exchange);

  @PatchMapping(
      value = Constants.NBI_INDIVIDUAL_SESSION_PATH,
      consumes = Constants.APPLICATION_MERGE_PATCH_JSON,
      produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseStatus(code = HttpStatus.OK)
  Mono<SessionWithQoS> patchSessionWithQoS(
      @RequestBody JsonNode request, @PathVariable("sessionId") String sessionId,
      ServerWebExchange exchange);

  @GetMapping(Constants.NBI_INDIVIDUAL_SESSION_PATH)
  @ResponseStatus(code = HttpStatus.OK)
  Mono<SessionWithQoS> getSessionWithQoS(
      @PathVariable("sessionId") String sessionId, ServerWebExchange exchange);

  @DeleteMapping(Constants.NBI_INDIVIDUAL_SESSION_PATH)
  @ResponseStatus(code = HttpStatus.NO_CONTENT)
  Mono<Void> deleteSessionWithQoS(
      @PathVariable("sessionId") String sessionId, ServerWebExchange exchange);


}
