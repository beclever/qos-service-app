
package com.vincent.sessionwithqos.oam.pm;

public class MetricConstants {
  private MetricConstants() {
    //NOSONAR
  }

  public static final String UNDERSCORE = "_";
  public static final String DURATION_SUFFIX = "_duration";

  public static final String PREFIX_EEES = "vincent_eees_sessionwithqos";
  public static final String PREFIX_NNEF_QOS = "vincent_nnef_sessionwithqos";
  public static final String PREFIX_NNEF_MONTE = "vincent_nnef_eventexposure";
  public static final String PREFIX_UNKNOWN = "vincent_unknown_sessionwithqos";
  public static final String REQUESTS_RECV = "requests_recv";
  public static final String REQUESTS_SENT = "requests_sent";

  public static final String NOTIFICATION = "notification";
  public static final String REQUESTS_DURATION_SECONDS = "request_duration";
  public static final String REQUESTS_INTERNAL_DURATION_SECONDS = "internal_duration";

  public static final String UNSUCCESSFUL_RESPONSES_RECV = "unsuccessful_responses_recv";
  public static final String UNSUCCESSFUL_RESPONSES_SENT = "unsuccessful_responses_sent";

  public static final String SUCCESSFUL_RESPONSES_SENT = "successful_responses_sent";
  public static final String SUCCESSFUL_RESPONSES_RECV = "successful_responses_recv";

  public static final String CLIENT_RTT_DURATION_SECONDS = "client_rtt_duration";

  public static final String LABEL_OP = "operation";
  public static final String LABEL_RESOURCE = "resource";
  public static final String LABEL_STATUS_CODE = "status_code";
  public static final String LABEL_DETAILED_INFO = "detailed_info";
  public static final String LABEL_SERVICE = "service";
  public static final String SERVICE_TAG = "eees_sessionwithqos";

}
