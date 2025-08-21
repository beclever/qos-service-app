package com.vincent.sessionwithqos.common.util;

import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.CONFIG_LOG_TRACE_ID_HEADER;
import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.DEFAULT_LOG_TRACE_ID_HEADER;

.ees.common.util.lang.Op;
import com.vincent.sep.common.ConfigUtils;
import java.util.UUID;
import java.util.function.Supplier;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.web.server.ServerWebExchange;

public class TraceIdUtils {

  private TraceIdUtils() {
  }

  public static String getTraceId(ServerWebExchange exchange) {
    HttpHeaders headers = exchange.getRequest().getHeaders();
    return getHeaderValue(headers, getTraceIdHeaderKey(), TraceIdUtils::getUuidWithoutHyphen);
  }

  public static String getHeaderValue(HttpHeaders headers, String name, Supplier<String> orValue) {
    String headerValue = headers != null ? Op.first(headers.get(name)) : null;
    return Op.of(StringUtils.trimToNull(headerValue),  orValue);
  }

  public static String getTraceIdHeaderKey() {
    return ConfigUtils.getConfigValue(CONFIG_LOG_TRACE_ID_HEADER, DEFAULT_LOG_TRACE_ID_HEADER);
  }

  public static String getUuidWithoutHyphen() {
    return UUID.randomUUID().toString().replace("-", "");
  }

}
