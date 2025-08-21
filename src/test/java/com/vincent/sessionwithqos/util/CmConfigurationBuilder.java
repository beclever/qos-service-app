package com.vincent.sessionwithqos.util;

import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.model.HttpError;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.ece.common.svcfinder.ServiceFinderFactory;
import com.vincent.jigsaw.configuration.Configuration;
import com.vincent.jigsaw.configuration.impl.JigsawConfigurationCache;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.springframework.test.util.ReflectionTestUtils;

public class CmConfigurationBuilder {
  public static final String  DEFAULT_NEF_API_ROOT_1 = "http://example1.com";
  public static final String  DEFAULT_NEF_API_ROOT_2 = "http://10.120.41.4:8080";
  public static final String  DEFAULT_MONTE_CONSUMER_ID = "monteCustomerId";
  public static final String  DEFAULT_MONTE_CONSUMER_PWD = "monteCustomerPwd";
  public static final String  DEFAULT_QOS_CONSUMER_ID = "qosCustomerId";
  public static final String  DEFAULT_QOS_CONSUMER_PWD = "qosCustomerPwd";

  public static void mockFailOverErrorCode(Map<String, HttpError> value) {
    ReflectionTestUtils.setField(CmConfiguration.class, "cachedHttpErrorMap", value);
  }

  public static void mockNefConfiguration(NefConfigurations configurations) {
    ReflectionTestUtils.setField(CmConfiguration.class, "cachedNefConfiguration", configurations);
  }

  public static void buildNefConfiguration() {
    CmConfiguration.updateCachedNefConfiguration(getDefaultNefConfiguration());
  }

  public static void update(String key, String value) {
    JigsawConfigurationCache cache  = new JigsawConfigurationCache();
    Map<String, Object> configCache = (Map<String, Object>) ReflectionTestUtils.getField(cache, "configCache");
    String k = "default#" + key;
    Object v = configCache.get("default#" + key);
    if (isPrimitiveType(v, value)) {
      configCache.put(k, value);
    }
  }

  public static void update(String key, Object value) {
    JigsawConfigurationCache cache  = new JigsawConfigurationCache();
    Map<String, Object> configCache = (Map<String, Object>) ReflectionTestUtils.getField(cache, "configCache");
    String k = "default#" + key;
    Object v = configCache.get("default#" + key);
    configCache.put(k, value);
  }

  private static boolean isPrimitiveType(Object v, String itemValue) {
    boolean jsonValue = StringUtils.startsWithAny(itemValue, "{", "[")
        && StringUtils.endsWithAny(itemValue, "}", "]");
    return v instanceof String || v instanceof Integer || v instanceof Long || v instanceof Boolean
        || !jsonValue;
  }
  public static void reloadDefaultConfiguration() {
    Configuration configuration = ServiceFinderFactory.getServiceFinder().find(Configuration.class, null, null);
    ReflectionTestUtils.setField(CmConfiguration.class, "configuration", configuration);
  }
  public static Map<String, Object> getDefaultNefConfiguration() {
    String configString =
        "{\n"
            + "  \"api-root-list\": [\n"
            + "    \""
            + DEFAULT_NEF_API_ROOT_1
            + "\",\n"
            + "    \""
            + DEFAULT_NEF_API_ROOT_2
            + "\"\n"
            + "  ],\n"
            + "  \"event-exposure\": {\n"
            + "    \"consumer-id\": \""
            + DEFAULT_MONTE_CONSUMER_ID
            + "\",\n"
            + "    \"consumer-password\": \""
            + DEFAULT_MONTE_CONSUMER_PWD
            + "\"\n"
            + "  },\n"
            + "  \"af-session-with-qos\": {\n"
            + "    \"consumer-id\": \""
            + DEFAULT_QOS_CONSUMER_ID
            + "\",\n"
            + "    \"consumer-password\": \""
            + DEFAULT_QOS_CONSUMER_PWD
            + "\"\n"
            + "  }\n"
            + "}";

    try {
      return JsonUtil.toMap(configString, String.class, Object.class);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(e);
    }
  }
}
