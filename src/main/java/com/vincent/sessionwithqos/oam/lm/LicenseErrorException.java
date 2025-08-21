
package com.vincent.sessionwithqos.oam.lm;


import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;

public class LicenseErrorException extends BusinessException {

  public LicenseErrorException() {
    super(CommonReasonCode.LICENSE_CHECK_FAILED, "License is not found");
  }
}
