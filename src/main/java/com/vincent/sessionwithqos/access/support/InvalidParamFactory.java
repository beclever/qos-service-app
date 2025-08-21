package com.vincent.sessionwithqos.access.support;

import com.vincent.ees.common.api.model.InvalidParam;
import java.util.List;

public class InvalidParamFactory {

  private InvalidParamFactory() {
    // do nothing.
  }

  public static InvalidParam buildGreaterThanMaxValue(String name, int value, int maxValue) {
    String reason = String.format("The field %s size <%s> can not be greater than %s", name,
        value, maxValue);
    return new InvalidParam(name, reason);
  }

  public static InvalidParam buildInvalidOptionInFlowDescParams(String name, String value) {
    String reason = String.format("The field %s <%s> contains invalid option(assigned,deny,!)",
        name, value);
    return new InvalidParam(name, reason);
  }

  public static InvalidParam buildFormatNotMatchParam(String name, String value) {
    String reason = String.format("The field %s <%s> format is invalid", name, value);
    return new InvalidParam(name, reason);
  }

  public static InvalidParam buildValueIncorrectInvalidParam(String name, String value) {
    String reason =
        String.format("The field %s in FlowDescription <%s> is not correct", name, value);
    return new InvalidParam(name, reason);
  }

  public static InvalidParam buildValueIncorrect4FlowIpInFutureSession(String name, String value) {
    String reason = String.format("The field %s in FlowDescription <%s> is not correct, "
        + "it should be 0.0.0.0/0, ::/0 or any when ueIpv4Addr/ueIpv6Addr not provided", name,
        value);
    return new InvalidParam(name, reason);
  }

  public static void addError(List<InvalidParam> invalidParams, String param, String reason) {
    invalidParams.add(new InvalidParam(param, reason));
  }
}

