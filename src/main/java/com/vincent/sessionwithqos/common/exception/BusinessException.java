
package com.vincent.sessionwithqos.common.exception;


.ees.common.api.model.InvalidParam;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sep.common.api.compatibility.code.ReasonCode;
import java.util.List;

public class BusinessException extends RuntimeException {

  private final transient ReasonCode reasonCode;
  private final transient List<InvalidParam> invalidParams;

  public BusinessException(ReasonCode reasonCode, String message) {
    super(message);
    this.reasonCode = reasonCode;
    this.invalidParams = List.of();
  }

  public BusinessException(ReasonCode reasonCode, Throwable throwable, String message) {
    super(message, throwable);
    this.reasonCode = reasonCode;
    this.invalidParams = List.of();
  }

  public BusinessException(ReasonCode reasonCode, List<InvalidParam> invalidParams) {
    super("Invalid parameter");
    this.reasonCode = reasonCode;
    this.invalidParams = List.copyOf(invalidParams);
  }

  public BusinessException(
      String message, ReasonCode reasonCode, List<InvalidParam> invalidParams) {
    super(message);
    this.reasonCode = reasonCode;
    this.invalidParams = List.copyOf(invalidParams);
  }

  public ReasonCode getReasonCode() {
    return reasonCode;
  }

  /**
   * shortcut to return the value of reason code.
   */
  public String getReasonCodeValue() {
    return reasonCode != null ? reasonCode.getCode() : null;
  }

  public List<InvalidParam> getInvalidParams() {
    return invalidParams; //NOSONAR
  }

  public static BusinessException of(BusinessReasonCode businessReason) {
    return new BusinessException(businessReason, businessReason.getMsg());
  }

  public static BusinessException of(ReasonCode reasonCode,  InvalidParam invalidParam) {
    return new BusinessException(reasonCode, List.of(invalidParam));
  }
}
