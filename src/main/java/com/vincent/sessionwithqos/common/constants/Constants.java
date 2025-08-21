
package com.vincent.sessionwithqos.common.constants;

import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

public class Constants {

  private Constants() {}

  public static final String QOS_SERVICE_NAME = "vincent-ees-sessionwithqos";

  public static final String SLASH = "/";
  public static final String HYPHEN = "-";
  public static final String SPACE = " ";
  public static final String COLON = ":";
  public static final String TRAFFIC_LOG_TAG = "[TRAFFIC]";
  public static final String API_GW_SUFFIX_PATH = "/hub";
  // request path
  public static final String NBI_BASE_PATH = "/eees-session-with-qos/v1";
  public static final String NBI_SESSIONS_PATH = "/sessions";
  public static final String NBI_INDIVIDUAL_SESSION_PATH = NBI_SESSIONS_PATH + "/{sessionId}";

  public static final String SBI_CALLBACK_BASE_PATH = "/sessionwithqos/callback/v1";
  public static final String SBI_CALLBACK_NEFQOS_PATH = "/nef-qos/{easId}/{eesQoSSubId}";
  public static final String SBI_CALLBACK_NEFMONTE_PATH = "/nef-monte/{easId}/{eesQoSSubId}";

  public static final String AF_SESSION_WITH_QOS_CALLBACK_BASE_PATH =
      SBI_CALLBACK_BASE_PATH + "/nef-qos";
  public static final String MONTE_CALLBACK_BASE_PATH = SBI_CALLBACK_BASE_PATH + "/nef-monte";

  public static final String AF_SESSION_WITH_MONTE_CALLBACK_BASE_PATH =
      SBI_CALLBACK_BASE_PATH + "/nef-monte";

  public static final String SUBSCRIPTION_PATH = NBI_BASE_PATH + NBI_SESSIONS_PATH;
  public static final String INDIVIDUAL_SUBSCRIPTION_PATH = NBI_BASE_PATH
      + NBI_INDIVIDUAL_SESSION_PATH;
  public static final String SBI_CALLBACK_NEFQOS_FULL_PATH = SBI_CALLBACK_BASE_PATH
      + SBI_CALLBACK_NEFQOS_PATH;
  public static final String SBI_CALLBACK_NEFMONTE_FULL_PATH = SBI_CALLBACK_BASE_PATH
      + SBI_CALLBACK_NEFMONTE_PATH;

  public static final PathPattern SUBSCRIPTION_PATH_PATTERN =
      new PathPatternParser().parse(SUBSCRIPTION_PATH);
  public static final PathPattern INDIVIDUAL_SUBSCRIPTION_PATH_PATTERN =
      new PathPatternParser().parse(INDIVIDUAL_SUBSCRIPTION_PATH);

  public static final PathPattern SBI_CALLBACK_NEFQOS_PATH_PATTERN =
      new PathPatternParser().parse(SBI_CALLBACK_NEFQOS_FULL_PATH);

  public static final PathPattern SBI_CALLBACK_NEFMONTE_PATH_PATTERN =
      new PathPatternParser().parse(SBI_CALLBACK_NEFMONTE_FULL_PATH);

  public static final PathPattern[] NBI_REQ_PATH_PATTERNS = new PathPattern[]{
      Constants.SUBSCRIPTION_PATH_PATTERN, Constants.INDIVIDUAL_SUBSCRIPTION_PATH_PATTERN};
  public static final PathPattern[] SBI_REQ_PATH_PATTERNS = new PathPattern[]{
      Constants.SBI_CALLBACK_NEFQOS_PATH_PATTERN, Constants.SBI_CALLBACK_NEFMONTE_PATH_PATTERN};

  public static final String HTTPS_SCHEME = "https";
  public static final String HTTP_SCHEME = "http";
  public static final String HTTPS_PREFIX = HTTPS_SCHEME + "://";
  public static final String HTTP_PREFIX = HTTP_SCHEME + "://";
  public static final String AF_SESSION_WITH_QOS_BASE_PATH = "/3gpp-as-session-with-qos/v1";
  public static final String MONTE_BASE_PATH = "/3gpp-monitoring-event/v1";
  public static final String MONTE_SUB_PATH = "/subscriptions";

  public static final String AF_SESSION_WITH_QOS_SUB_PATH = "/subscriptions";
  public static final String HEADER_API_NAME = "X-CCES-APIGW-API-Name";
  public static final String HEADER_HTTP_SCHEME = "X-CCES-HTTP-Proxy";
  public static final String HEADER_ACCEPT_ENCODING_GZIP = "gzip";
  public static final String HEADER_ACCEPT_ALL = "*/*";
  public static final int UNDEFINED_URI_PORT = -1;
  public static final int HTTPS_URI_PORT = 443;
  public static final String HEADER_VALUE_PREFIX_OF_AUTHORIZATION = "Basic" + SPACE;

  public static final int DEFAULT_FLOW_ID = 0;
  public static final String NEF_QOS_SUPP_FEAT = "30";
  public static final String EES_QOS_SUPP_FEAT = "0";
  public static final String NEF_MONTE_SUPP_FEAT = "1000";

  public static final String EXTID = "extid";
  public static final String MSISDN = "msisdn";
  public static final String IMSI = "imsi";

  public static final String EVENTS = "events";

  public static final String SLA_NAME_USER_PLANE_EVENT =
      "NefAsSessionWithQoSSupportedUserPlaneEventTypes";

  public static final String APPLICATION_MERGE_PATCH_JSON = "application/merge-patch+json";

  public static final String EMPTY_STRING = "";

  // for path parse
  public static final String ANY_PATH = "/*";

  public static final String ALARM_TYPE_MAJOR = "Major";
  public static final String ALARM_TYPE_RESOURCE = "eese:ees/non_modeled/local[service-name=";

  public static final String NF_CONGESTION = "NF_CONGESTION";
  public static final String NF_FAILOVER = "NF_FAILOVER";
  public static final String SYSTEM_FAILURE = "SYSTEM_FAILURE";

  public static final String TRACE_ID = "common.traceId";
  public static final String DEFAULT_MONTE_EXPIRE_TIME_FORMAT = "yyyy-MM-dd'T'HH:mm:ssXXX";

  public static final String CONTEXT_MDC_MAP = "context-mdc-map";
  public static final String REQUEST_ID = "request-id";
  public static final String ATTR_START_TIME = "start_time";

  public static final String KEY_LOG_NEF_CONFIG = "NefLogNefConfig";
}
