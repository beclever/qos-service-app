
package com.vincent.sessionwithqos.common.filter;

.ees.common.bl.model.AdminState;
.ees.common.bl.model.OperationalState;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.constants.Constants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.PathContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@Order(-3)
public class ServiceStateFilter implements WebFilter {
  @Override
  public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    PathContainer pathContainer = exchange.getRequest().getPath().pathWithinApplication();
    if (!Constants.SUBSCRIPTION_PATH_PATTERN.matches(pathContainer)
        && !Constants.INDIVIDUAL_SUBSCRIPTION_PATH_PATTERN.matches(pathContainer)
        && !Constants.SBI_CALLBACK_NEFQOS_PATH_PATTERN.matches(pathContainer)
        && !Constants.SBI_CALLBACK_NEFMONTE_PATH_PATTERN.matches(pathContainer)) {
      return chain.filter(exchange);
    }

    if (!AdminState.UNLOCKED.equals(CmConfiguration.getAdminState())) {
      log.info("Rejecting request due to admin state not being unlocked.");
      throw BusinessException.of(BusinessReasonCode.ADMIN_STATE_LOCKED);
    }

    if (CmConfiguration.isGeoRedEnable()
        && !OperationalState.ENABLED.equals(CmConfiguration.getOperationalState())) {
      log.info("Rejecting request due to operational state not being enabled.");
      throw BusinessException.of(BusinessReasonCode.OPERATION_STATE_DISABLED);
    }

    return chain.filter(exchange);
  }
}
