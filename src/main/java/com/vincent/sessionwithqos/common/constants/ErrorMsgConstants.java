
package com.vincent.sessionwithqos.common.constants;

public class ErrorMsgConstants {

  private ErrorMsgConstants() {
  }

  public static final String DB_ACCESS_500_DETAIL = "DB access error";
  public static final String DNN_VALIDATION_FAILED = "DNN validation failed";
  public static final String USER_PLANE_SLA_EMPTY =
      "The value for events is not supported by NEF. The supported events is empty";
  public static final String USER_PLANE_SLA_VALIDATION_FAILED =
      "The value for events is not supported by NEF. The value must belong to [%s]";
  public static final String EES_QOS_INTERNAL_500_DETAIL = "Internal Server Error.";
  public static final String ADMIN_STATE_LOCKED = "NF is locked";
  public static final String OPERATION_STATE_DISABLED = "NF is not operational";
  public static final String LICENSE_NOT_FOUND = "License is not found";
  public static final String SESSION_SUBSCRIPTION_FOUND_404_DETAIL =
      "Session Subscription Not Found";
  public static final String MUST_CONTAIN_ONE_OF_PARAM_400_DETAIL_PATTERN =
      "Must contain one of [%s]";
  public static final String ALLOWED_ONE_OF_PARAM_400_DETAIL_PATTERN =
      "Just allowed one of [%s]";
  public static final String INVALID_PARAMETER_PATTERN = "The field %s is invalid";
  public static final String MISSING_PARAMETER_PATTERN = "The required parameter(s) %s is missing";
  public static final String NOT_ALLOW_NULL_PATTERN
      = "The required parameter(s) %s do(es) not allow being null";
  public static final String NOT_ALLOW_NULL_OR_EMPTY_PATTERN
      = "The required parameter(s) %s do(es) not allow being null or empty";
  public static final String NEF_QOS_SUB_FAIL = "Fail to handle a QoS subscription from NEF";
  public static final String NEF_MONTE_SUB_FAIL = "Fail to handle a Monte subscription from NEF";
  public static final String NEF_CONFIG_FORMAT_ERROR = "The format of NEF configurations is wrong";
  public static final String QOS_SUB_NOT_FOUND_404_DETAIL = "Qos Sub Not Found";
  public static final String PARAM_MISSING_TRANSACTION =
          "The required parameter(s) transaction is missing";
  public static final String PARAM_MISSING_EVENT_REPORTS =
          "The required parameter(s) eventReports is missing";
  public static final String PARAM_MISSING_EVENT =
          "The required parameter(s) event in eventReports is missing";
  public static final String PARAM_MISSING_SUBSCRIPTION =
      "The required parameter(s) subscription is missing";
  public static final String PARAM_MISSING_MONTE_EVENT_REPORTS =
      "The required parameter(s) monitoringEventReports is missing";
  public static final String PARAM_MISSING_MONTE_EVENT =
      "The required parameter(s) event in eventReports is missing";
  public static final String INVALID_EVENT_REPORTS = "The field eventReports is empty";
  public static final String INVALID_EVENT = "The field event in eventReports is invalid";
  public static final String INVALID_FLOW_IDS = "The field flowIds in eventReports is empty";
  public static final String INVALID_APPLIED_QOS_REF = "The field appliedQosRef is invalid";
  public static final String INVALID_ACCUMULATED_USAGE = "The field accumulatedUsage is invalid";
  public static final String INVALID_QOS_MON_REPORTS = "The field qosMonReports is invalid";
  public static final String NEF_INCORRECT_CONFIG = "Incorrect configuration of Nef";
  public static final String KMS_DECRYPT_ERROR = "Decrypt cipher error";
  public static final String INSUFFICIENT_AUTH_INFO = "Insufficient authentication info";
  public static final String MANDATORY_IE_INCORRECT = "A mandatory IE in request is incorrect";
  public static final String OPTIONAL_IE_INCORRECT = "An optional IE in request is incorrect";
  // 405
  public static final String METHOD_NOT_ALLOWED =
          "HTTP method of the HTTP request is not supported by the target resource of the API";
  // 415
  public static final String UNSUPPORTED_MEDIA_TYPE = "The media type is unsupported";
  public static final String RESOURCE_URI_STRUCTURE_NOT_FOUND =
          "A fixed part after the first variable part of an apiSpecificResourceUriPart is "
                  + "not found in the NF";
  // 406
  public static final String NOT_ACCEPTABLE = "Accept header sent in the request is not acceptable";
  // 500
  public static final String INTERNAL_SERVER_ERROR = "An error occurred in internal server";
  public static final String FORBIDDEN = "The API Invoker is not allowed";
  //411
  public static final String LENGTH_REQUIRED = "Content-length header is not found in the request";
  // 413
  public static final String PAYLOAD_TOO_LARGE = "The size of payload is too large";
}
