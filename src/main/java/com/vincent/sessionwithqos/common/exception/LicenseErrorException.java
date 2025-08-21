
package com.vincent.sessionwithqos.common.exception;

import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.LICENSE_NOT_FOUND;

import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;

public class LicenseErrorException extends BusinessException {

  public LicenseErrorException() {
    super(CommonReasonCode.LICENSE_CHECK_FAILED, LICENSE_NOT_FOUND);
  }
}
