
package com.vincent.sessionwithqos.oam.lm;

import static com.vincent.sessionwithqos.common.constants.Constants.INDIVIDUAL_SUBSCRIPTION_PATH_PATTERN;
import static com.vincent.sessionwithqos.common.constants.Constants.SBI_CALLBACK_NEFMONTE_PATH_PATTERN;
import static com.vincent.sessionwithqos.common.constants.Constants.SBI_CALLBACK_NEFQOS_PATH_PATTERN;
import static com.vincent.sessionwithqos.common.constants.Constants.SUBSCRIPTION_PATH_PATTERN;

.ees.common.util.lang.Op;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.util.pattern.PathPattern;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@Order(-2)
public class LicenseFilter implements WebFilter {

  protected static final List<PathPattern> PROTECTION_PATH =
      List.of(
          SUBSCRIPTION_PATH_PATTERN,
          INDIVIDUAL_SUBSCRIPTION_PATH_PATTERN,
          SBI_CALLBACK_NEFQOS_PATH_PATTERN,
          SBI_CALLBACK_NEFMONTE_PATH_PATTERN);
  @Autowired
  private LicenseHelper licenseHelper;

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    if (licenseHelper.hasInvalidLicense()) {
      var pathContainer = exchange.getRequest().getPath().pathWithinApplication();
      if (Op.any(PROTECTION_PATH, p -> p.matches(pathContainer))) {
        log.info("Reject request, due to license check failure.");
        throw new LicenseErrorException();
      }
    }
    return chain.filter(exchange);
  }
}
