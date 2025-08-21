
package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.common.constants.Constants.COLON;
import static com.vincent.sessionwithqos.common.constants.Constants.HEADER_VALUE_PREFIX_OF_AUTHORIZATION;

.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.configuration.NefConfigurationMonitor;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.Base64Utils;

@Slf4j
@Component
public class NefAuthorizationHeaderBuilder {
  @Autowired
  private NefConfigurationMonitor configMonitor;

  public Map<String, String> buildNefQosAuthorizationHeader() {
    String consumerId = configMonitor.getQosConsumerId();
    String decryptText = configMonitor.getQosDecryptText();
    return buildHeader(consumerId, decryptText);
  }

  public Map<String, String> buildMonteAuthorizationHeader() {
    String consumerId = configMonitor.getMonteConsumerId();
    String decryptText = configMonitor.getMonteDecryptText();
    return buildHeader(consumerId, decryptText);
  }

  private Map<String, String> buildHeader(String consumerId, String decryptText) {
    Map<String, String> headers = new HashMap<>();
    if (Op.empty(decryptText)) {
      // because consumer password is optional, no need to set password in headers
      // if not set consumer password in config. In this case, no auth header should be set
      log.debug("Skip build authorization header of Nef as no password set");
      return headers;
    }

    headers.put(HttpHeaders.AUTHORIZATION, generateAuthInfoKey(consumerId, decryptText));
    return headers;
  }

  protected String generateAuthInfoKey(String consumerId, String decryptPassword) {
    byte[] key = (consumerId + COLON + decryptPassword).getBytes(StandardCharsets.UTF_8);
    return HEADER_VALUE_PREFIX_OF_AUTHORIZATION + Base64Utils.encodeToString(key);
  }
}
