
package com.vincent.sessionwithqos.common.configuration;

import static com.vincent.sessionwithqos.common.constants.Constants.NBI_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.NBI_SESSIONS_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.SLASH;

.ees.common.bl.model.AdminState;
.ees.common.bl.model.OperationalState;
.ees.common.util.GsonUtil;
.ees.common.util.HttpUrlUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.constants.Constants;
import com.vincent.sessionwithqos.common.model.HttpError;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.sessionwithqos.util.UrlUtil;
import com.vincent.ece.common.svcfinder.ServiceFinderFactory;
import com.vincent.jigsaw.configuration.Configuration;
import com.vincent.jigsaw.configuration.ConfigurationAlterEvent;
import com.vincent.jigsaw.configuration.ConfigurationAlterationListener;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.google.gson.JsonSyntaxException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.CollectionUtils;

@Slf4j
public class CmConfiguration {

  private static final String DEFUALT_ALARM_HANDLER_SERVICE = "http://vincent-fh-alarm-handler:6005/alarm-handler/v1/fault-indications";
  private static Configuration configuration = ConfigurationHolder.INSTANCE;

  private CmConfiguration() {}

  public static final String CONSECUTIVE_FAILURE_TIMES = "consecutiveFailureTimes";
  public static final String FAILOVER_HTTP_ERROR_CODES = "failoverHttpErrorCodes";
  public static final String BLACKLIST_TTL = "blacklistTtl";
  private static final Map<String, HttpError> DEFAULT_FAILOVER_HTTP_ERROR_CODES = new HashMap<>();

  public static final String APIGW_FORWARD_ENABLE = "apigw.forward.enable";
  public static final String APIGW_FORWARD_SERVICE = "apigw.forward.service";
  public static final String APIGW_FORWARD_PORT = "apigw.forward.port";
  public static final String APIGW_FORWARD_API = "apigw.forward.api";

  public static final String ADMINISTRATIVE_STATE = "administrative-state";
  public static final String OPERATIONAL_STATE = "operational-state";
  public static final String GEO_RED_ENABLED = "geored-enabled";
  public static final String LICENSE_ADDRESS = "license.address";
  public static final String LICENSE_PRODUCT_TYPE = "license.productType";
  public static final String LICENSE_DEFAULT_REQUEST_PERIOD_AS_SECONDS = "license.requestPeriod";
  public static final String LICENSE_VALID_STATUS = "license.validStatus";
  public static final String LICENSE_CONNECT_TIMEOUT = "license.connectTimeout";
  public static final String LICENSE_READ_TIMEOUT = "license.readTimeout";
  public static final String LICENSE_WRITE_TIMEOUT = "license.writeTimeout";
  public static final String LICENSE_KEYS = "FAT1024206/1,FAT1024206/2";
  public static final String LICENSE_KEY_TYPES = "CAPACITY_PEAK,CAPACITY_PEAK";
  public static final String LICENSE_URL_SUFFIX = "license.urlSuffix";
  public static final String DEFAULT_LICENSE_CONNECT_TIMEOUT = "15";
  public static final String DEFAULT_LICENSE_READ_TIMEOUT = "10";
  public static final String DEFAULT_LICENSE_WRITE_TIMEOUT = "10";
  public static final String DEFAULT_LICENSE_PRODUCT_TYPE = "CCES";
  public static final String DEFAULT_LICENSE_VALID_STATUS = "VALID,EXPIRED,VALID_IN_FUTURE";
  public static final String DEFAULT_LICENSE_SERVER_ADDRESS = "vincent-cces-license-handler-ees:8080";
  public static final String DEFAULT_LICENSE_URL_SUFFIX = "/license-usage/v1/licenses";
  public static final String DEFAULT_LICENSE_REQUEST_PERIOD_AS_SECONDS = "5";

  public static final String HTTP2_SETTINGS_MAX_CONCURRENT_STREAMS =
      "HTTP2_SETTINGS_MAX_CONCURRENT_STREAMS";

  public static final String PERCENTAGE_ENABLED = "PERCENTAGE_ENABLED";

  public static final String SERVICE_API_ROOT = "sessionwithqos.service-api-root";
  public static final String NOTIFICATION_URI_ROOT = "sessionwithqos.notification-uri-root";
  public static final String NEF_CONFIGURATIONS = "sessionwithqos.nef-configurations";

  public static final String SERVICE_NAME = "serviceName";

  private static final String FH_FI_POST_URL = "ADP_FI_POST_URL";

  public static final String AF_QOS_HTTPCLIENT_CONNECT_TIMEOUT = "httpclient-connect-timeout";
  public static final String AF_QOS_HTTPCLIENT_SOCKET_TIMEOUT = "httpclient-socket-timeout";
  public static final String AF_QOS_HTTPCLIENT_THREAD_NUMBER = "httpclient-thread-number";

  public static final String EAS_NOTIFY_HTTPCLIENT_CONNECT_TIMEOUT = "httpclient-connect-timeout";
  public static final String EAS_NOTIFY_HTTPCLIENT_SOCKET_TIMEOUT = "httpclient-read-timeout";
  public static final String EAS_NOTIFY_HTTPCLIENT_THREAD_NUMBER = "httpclient-thread-number";

  public static final String CONFIG_LOG_TRACE_ID_HEADER = "LOG_TRACE_ID_HEADER";
  public static final String DEFAULT_LOG_TRACE_ID_HEADER = "x-request-id";
  private static NefConfigurations cachedNefConfiguration;
  private static Map<String, HttpError> cachedHttpErrorMap;

  private static final ThreadPoolExecutor cmNotifyExecutor =
      new ThreadPoolExecutor(
          3,
          3,
          0,
          TimeUnit.SECONDS,
          new LinkedBlockingQueue<>(),
          new ThreadFactoryBuilder().setNameFormat("cm-notify-%d").build());

  static {
    DEFAULT_FAILOVER_HTTP_ERROR_CODES.put("500", new HttpError("500", Set.of("*")));
  }

  public static Integer getConsecutiveFailureTimes() {
    return getInt(CONSECUTIVE_FAILURE_TIMES, 10);
  }

  public static Integer getBlacklistTtl() {
    return getInt(BLACKLIST_TTL, 300);
  }

  public static AdminState getAdminState() {
    return AdminState.fromName(
        getConfiguration().getString(ADMINISTRATIVE_STATE, AdminState.UNLOCKED.getName()));
  }

  public static OperationalState getOperationalState() {
    return OperationalState.fromName(
        getConfiguration().getString(OPERATIONAL_STATE, OperationalState.ENABLED.getName()));
  }

  public static boolean isGeoRedEnable() {
    return getConfiguration().getBoolean(GEO_RED_ENABLED, Boolean.FALSE);
  }

  public static Map<String, HttpError> getFailoverHttpErrorCodes() {
    if (cachedHttpErrorMap != null) {
      return cachedHttpErrorMap;
    }
    List<Map<String, Map<String, String>>> failOverErrorCodeList =
        (List<Map<String, Map<String, String>>>) getConfiguration().get(FAILOVER_HTTP_ERROR_CODES);
    return parseToFailoverHttpErrorCodes(failOverErrorCodeList);
  }

  private static Map<String, HttpError> parseToFailoverHttpErrorCodes(
      List<Map<String, Map<String, String>>> failOverErrorCodeList) {
    if (CollectionUtils.isEmpty(failOverErrorCodeList)) {
      cachedHttpErrorMap = DEFAULT_FAILOVER_HTTP_ERROR_CODES;
    } else {

      cachedHttpErrorMap = new HashMap<>(8);

      failOverErrorCodeList
          .forEach(
              errorCodeMap ->
                  errorCodeMap.entrySet()
                      .forEach(
                          errorCode -> {
                            String httpCode = String.valueOf(errorCode.getKey());
                            HttpError httpError = cachedHttpErrorMap.get(httpCode);
                            if (httpError == null) {
                              httpError = new HttpError(httpCode, new HashSet<>());
                              cachedHttpErrorMap.put(httpCode, httpError);
                            }

                            String cause = errorCode.getValue().get("cause");
                            if (cause != null) {
                              httpError
                                  .getCauses()
                                  .addAll(
                                      Arrays.stream(cause.split(",")).collect(Collectors.toSet()));
                            }
                          }));
    }

    return cachedHttpErrorMap;
  }

  public static void updateFailoverHttpErrorCodes(ConfigurationAlterEvent event) {
    List<Map<String, Map<String, String>>> failOverErrorCodeList =
        (List<Map<String, Map<String, String>>>) event.getNewConfig();
    parseToFailoverHttpErrorCodes(failOverErrorCodeList);
  }

  public static boolean isApigmForwardEnable() {
    return getBoolean(APIGW_FORWARD_ENABLE, true);
  }

  public static String getApigmForwardService() {
    return getString(APIGW_FORWARD_SERVICE, "vincent-apigm-api-proxy");
  }

  public static Integer getApigmForwardPort() {
    return getInt(APIGW_FORWARD_PORT, 8888);
  }

  public static String getApigmForwardApi() {
    return getString(APIGW_FORWARD_API, "ees-sessionwithqos-NBI-callback");
  }

  public static String getLicenseAddress() {
    return getString(LICENSE_ADDRESS, DEFAULT_LICENSE_SERVER_ADDRESS);
  }

  public static String getLicenseProductType() {
    return getString(LICENSE_PRODUCT_TYPE, DEFAULT_LICENSE_PRODUCT_TYPE);
  }

  public static String getLicenseRequestPeriod() {
    return getString(
        LICENSE_DEFAULT_REQUEST_PERIOD_AS_SECONDS, DEFAULT_LICENSE_REQUEST_PERIOD_AS_SECONDS);
  }

  public static String getLicenseValidStatus() {
    return getString(LICENSE_VALID_STATUS, DEFAULT_LICENSE_VALID_STATUS);
  }

  public static String getLchConnectTimeout() {
    return getString(LICENSE_CONNECT_TIMEOUT, DEFAULT_LICENSE_CONNECT_TIMEOUT);
  }

  public static String getLchReadTimeout() {
    return getString(LICENSE_READ_TIMEOUT, DEFAULT_LICENSE_READ_TIMEOUT);
  }

  public static String getLchWriteTimeout() {
    return getString(LICENSE_WRITE_TIMEOUT, DEFAULT_LICENSE_WRITE_TIMEOUT);
  }

  public static String getLicenseUrlSuffix() {
    return getString(LICENSE_URL_SUFFIX, DEFAULT_LICENSE_URL_SUFFIX);
  }

  public static String getLicenseKeyTypes() {
    return LICENSE_KEY_TYPES;
  }

  public static String getLicenseKeyIds() {
    return LICENSE_KEYS;
  }

  public static long getHttp2SettingMaxConcurrentStreams() {
    return getConfiguration().getLong(HTTP2_SETTINGS_MAX_CONCURRENT_STREAMS, 100L);
  }

  public static String getServiceName() {
    return getConfiguration().getString(SERVICE_NAME, "vincent-ees-sessionwithqos");
  }

  public static String getServiceApiRoot() {
    return getString(SERVICE_API_ROOT, "");
  }

  public static String getSubscriptionSelfAddress(String subId) {
    if (CmConfiguration.isApigmForwardEnable()) {
      return CmConfiguration.getServiceApiRoot()
          + Constants.API_GW_SUFFIX_PATH
          + NBI_BASE_PATH
          + NBI_SESSIONS_PATH
          + SLASH
          + subId;
    }
    return CmConfiguration.getServiceApiRoot() + NBI_BASE_PATH + NBI_SESSIONS_PATH + SLASH + subId;
  }

  public static String getNotificationUriRoot() {
    return getString(NOTIFICATION_URI_ROOT, "");
  }

  public static NefConfigurations getNefConfigurations() {
    if (cachedNefConfiguration == null) {
      Map<String, Object> nefConfig =
          (Map<String, Object>) getConfiguration().get(CmConfiguration.NEF_CONFIGURATIONS);
      updateCachedNefConfiguration(nefConfig);
    }

    return cachedNefConfiguration;
  }

  public static String getFhFiPostUrl() {
    return getString(FH_FI_POST_URL, DEFUALT_ALARM_HANDLER_SERVICE);
  }

  public static NefConfigurations updateCachedNefConfiguration(Map<String, Object> nefConfigMap) {
    if (nefConfigMap == null) {
      cachedNefConfiguration = null;
    } else {
      try {
        NefConfigurations nefConfiguration =
            GsonUtil.fromJson(GsonUtil.toString(nefConfigMap), NefConfigurations.class);
        nefConfiguration.setApiRootList(
            Op.map(nefConfiguration.getApiRootList(), UrlUtil::normalize));
        nefConfiguration.setAvailable(verifyNefConfiguration(nefConfiguration));
        cachedNefConfiguration = nefConfiguration;
      } catch (JsonSyntaxException e) {
        log.error(
            "json syntax error. exception: {}",
            e.getMessage());
        if (log.isDebugEnabled()) {
          log.error("JsonSyntaxException info: ", e);
        }
        cachedNefConfiguration = null;
      }
    }

    return cachedNefConfiguration;
  }

  public static boolean verifyNefConfiguration(NefConfigurations configurations) {
    log.info("Verify NEF configurations: {}", PdpHelper.protect(configurations));

    if (Op.empty(configurations.getApiRootList())) {
      log.error("The apiRoot in NEF configurations is empty.");
      return false;
    }

    for (String url : configurations.getApiRootList()) {
      if (!HttpUrlUtil.isValid(url)) {
        log.error("The apiRoot {} in NEF configurations is invalid.", url);
        return false;
      }
    }

    log.info("The apiRoot in NEF configurations are valid.");
    return true;
  }

  public static int getEasNotifyHttpClientConnectTimeout() {
    return getConfiguration().getInt(EAS_NOTIFY_HTTPCLIENT_CONNECT_TIMEOUT, 30000);
  }

  public static int getEasNotifyHttpClientSocketTimeout() {
    return getConfiguration().getInt(EAS_NOTIFY_HTTPCLIENT_SOCKET_TIMEOUT, 15000);
  }

  public static int getEasNotifyHttpClientThreadNumber() {
    return getConfiguration().getInt(EAS_NOTIFY_HTTPCLIENT_THREAD_NUMBER, 5);
  }

  public static String getString(String key, String defaultValue) {
    return getConfiguration().getString(key, defaultValue);
  }

  public static Integer getInt(String key, Integer defaultValue) {
    return getConfiguration().getInt(key, defaultValue);
  }

  public static Double getDouble(String key, Double defaultValue) {
    return getConfiguration().getDouble(key, defaultValue);
  }

  public static Boolean getBoolean(String key, Boolean defaultValue) {
    return getConfiguration().getBoolean(key, defaultValue);
  }


  public static int getAfQosHttpClientConnectTimeout() {
    return getConfiguration().getInt(AF_QOS_HTTPCLIENT_CONNECT_TIMEOUT, 30000);
  }

  public static int getAfQosHttpClientSocketTimeout() {
    return getConfiguration().getInt(AF_QOS_HTTPCLIENT_SOCKET_TIMEOUT, 15000);
  }

  public static int getAfQosHttpClientThreadNumber() {
    return getConfiguration()
        .getInt(AF_QOS_HTTPCLIENT_THREAD_NUMBER, Runtime.getRuntime().availableProcessors());
  }

  public static void registerAlterationListener(
      String path, Consumer<ConfigurationAlterEvent> consumer) {
    getConfiguration()
        .registerAlterationListener(
            new ConfigurationAlterationListener() {
              @Override
              public String[] monitorPaths() {
                return new String[] {path};
              }

              @Override
              public void onChange(ConfigurationAlterEvent event) {
                var oldVal = objectToString(event.getOldConfig());
                var newVal = objectToString(event.getNewConfig());
                log.info(
                    "Configuration key: {} has changed from {} to {}",
                    event.getPath(),
                    oldVal,
                    newVal);

                if (consumer != null) {
                  cmNotifyExecutor.execute(() -> consumer.accept(event));
                }
              }
            });
  }

  private static String objectToString(Object obj) {
    return obj == null ? null : obj.toString();
  }

  public static void registerAlterListener(ConfigurationAlterationListener listener) {
    getConfiguration().registerAlterationListener(listener);
  }

  public static boolean getPercentageEnabled() {
    return getConfiguration().getBoolean(PERCENTAGE_ENABLED, Boolean.FALSE);
  }

  private static Configuration getConfiguration() {
    return configuration;
  }

  /**
   * Return the related http error for the specified http code.
   */
  public static HttpError getFailoverSupportError(int httpCode) {
    Map<String, HttpError> httpErrorMap = CmConfiguration.getFailoverHttpErrorCodes();
    return Op.empty(httpErrorMap) ? null : httpErrorMap.get(String.valueOf(httpCode));
  }

  private static class ConfigurationHolder {

    private static final Configuration INSTANCE =
        ServiceFinderFactory.getServiceFinder().find(Configuration.class, null, null);
  }

}
