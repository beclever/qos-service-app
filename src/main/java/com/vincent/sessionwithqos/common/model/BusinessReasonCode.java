
package com.vincent.sessionwithqos.common.model;

import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sep.common.api.compatibility.code.ReasonCode;

public enum BusinessReasonCode implements ReasonCode {

  INTERNAL_SERVER_ERROR("5102", ErrorMsgConstants.NEF_QOS_SUB_FAIL),
  MANDATORY_IE_INCORRECT("4402", ErrorMsgConstants.MANDATORY_IE_INCORRECT),
  OPTIONAL_IE_INCORRECT("4403", ErrorMsgConstants.OPTIONAL_IE_INCORRECT),
  RESOURCE_URI_STRUCTURE_NOT_FOUND("4042", ErrorMsgConstants.SESSION_SUBSCRIPTION_FOUND_404_DETAIL),
  METHOD_NOT_ALLOWED("4413", ErrorMsgConstants.METHOD_NOT_ALLOWED),
  FORBIDDEN("403", ErrorMsgConstants.FORBIDDEN),
  MANDATORY_IE_MISSING("4401", ErrorMsgConstants.MISSING_PARAMETER_PATTERN),
  DNN_VALIDATION_FAILED("4016", ErrorMsgConstants.DNN_VALIDATION_FAILED),
  EES_QOS_INTERNAL_ERROR("5100", ErrorMsgConstants.EES_QOS_INTERNAL_500_DETAIL),
  DB_ACCESS_ERROR("5101", ErrorMsgConstants.DB_ACCESS_500_DETAIL),
  ADMIN_STATE_LOCKED("5119", ErrorMsgConstants.ADMIN_STATE_LOCKED),
  OPERATION_STATE_DISABLED("5125", ErrorMsgConstants.OPERATION_STATE_DISABLED);

  private String code;

  private String msg;

  BusinessReasonCode(String code, String msg) {
    this.code = code;
    this.msg = msg;
  }

  @Override
  public String getCode() {
    return code;
  }

  public String getMsg() {
    return msg;
  }
}
