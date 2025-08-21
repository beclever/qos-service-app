
package com.vincent.sessionwithqos.access.support;

import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.model.SessionWithQosSubIdContext;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;

@Component
public class AuthenticateChecker {

  private static final String API_SESSIONWITHQOS = "ees-sessionwithqos-NBI";
  private static final String SC_EES_SESSIONWITHQOS = "EES_SessionWithQoS";
  private static final String HEADER_SC = "scid";
  private static final String HEADER_SP = "spid";
  private static final String HEADER_APP = "appid";

  public SessionWithQosContext authenticate(
      SessionWithQoS request, ServerWebExchange exchange) {
    ServerHttpRequest serverHttpRequest = exchange.getRequest();
    String scId = getHeaderValue(serverHttpRequest, HEADER_SC);
    String spId = getHeaderValue(serverHttpRequest, HEADER_SP);
    String appId = getHeaderValue(serverHttpRequest, HEADER_APP);
    if (!StringUtils.hasLength(spId)
            || !StringUtils.hasLength(appId)
            || !API_SESSIONWITHQOS.equals(scId)
            || !appId.equals(request.getEasId())) {
      throw new BusinessException(
              BusinessReasonCode.FORBIDDEN,
              ErrorMsgConstants.FORBIDDEN);
    }
    return new SessionWithQosContext(request, SC_EES_SESSIONWITHQOS, spId, appId);

  }

  public SessionWithQosPatchContext authenticate(
      JsonNode request, String sessionId, ServerWebExchange exchange) {
    ServerHttpRequest serverHttpRequest = exchange.getRequest();
    String scId = getHeaderValue(serverHttpRequest, HEADER_SC);
    String spId = getHeaderValue(serverHttpRequest, HEADER_SP);
    String appId = getHeaderValue(serverHttpRequest, HEADER_APP);
    if (!StringUtils.hasLength(spId)
        || !StringUtils.hasLength(appId)
        || !API_SESSIONWITHQOS.equals(scId)) {
      throw new BusinessException(
          BusinessReasonCode.FORBIDDEN,
          ErrorMsgConstants.FORBIDDEN);
    }
    return new SessionWithQosPatchContext(request, sessionId, SC_EES_SESSIONWITHQOS, spId, appId);

  }

  public SessionWithQosSubIdContext authenticate(
      String subscriptionId, ServerWebExchange exchange) {
    ServerHttpRequest serverHttpRequest = exchange.getRequest();
    String scId = getHeaderValue(serverHttpRequest, HEADER_SC);
    String spId = getHeaderValue(serverHttpRequest, HEADER_SP);
    String appId = getHeaderValue(serverHttpRequest, HEADER_APP);
    if (StringUtils.hasLength(spId)
        && StringUtils.hasLength(appId)
        && API_SESSIONWITHQOS.equals(scId)) {
      return new SessionWithQosSubIdContext(subscriptionId, SC_EES_SESSIONWITHQOS, spId, appId);
    }
    throw new BusinessException(
      BusinessReasonCode.FORBIDDEN,
      ErrorMsgConstants.FORBIDDEN);
  }


  private String getHeaderValue(ServerHttpRequest request, String key) {
    HttpHeaders headers = request.getHeaders();
    return headers.getFirst(key);
  }
}
