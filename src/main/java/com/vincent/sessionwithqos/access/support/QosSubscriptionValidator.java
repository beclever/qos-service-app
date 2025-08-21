
package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.access.support.InvalidParamFactory.addError;
import static com.vincent.sessionwithqos.access.support.InvalidParamFactory.buildGreaterThanMaxValue;
import static com.vincent.sessionwithqos.access.support.InvalidParamFactory.buildInvalidOptionInFlowDescParams;
import static com.vincent.sessionwithqos.access.support.InvalidParamFactory.buildValueIncorrect4FlowIpInFutureSession;
import static com.vincent.sessionwithqos.access.support.InvalidParamFactory.buildValueIncorrectInvalidParam;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.ALLOWED_ONE_OF_PARAM_400_DETAIL_PATTERN;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.INVALID_PARAMETER_PATTERN;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.UNKNOWN;
import static com.vincent.sessionwithqos.util.UuidUtils.getTimestampFromUuid;

.ees.common.api.model.InvalidParam;
.ees.common.util.GsonUtil;
.ees.common.util.HttpUrlUtil;
.ees.common.util.IpAddressUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.model.QosMonitoringInformation;
import com.vincent.sessionwithqos.model.ReportingFrequency;
import com.vincent.sessionwithqos.model.RequestedQosMonitoringParameter;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatch;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.model.SessionWithQosSubIdContext;
import com.vincent.sessionwithqos.model.SponsorInformation;
import com.vincent.sessionwithqos.util.JsonUtil;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import com.vincent.sep.common.api.compatibility.code.ReasonCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.google.common.base.Preconditions;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class QosSubscriptionValidator {

  public static final Pattern UE_ID_PATTERN = Pattern
      .compile("^(msisdn-[0-9]{5,15}|extid-[^@]+@[^@]+)$");

  public static final Pattern SUPP_FEAT_PATTERN = Pattern.compile("^[A-Fa-f0-9]*$");

  /**
   *  the ipFlow string regular expression pattern <br>
   *  action dir proto from src to dst <br>
   *  example:<br>
   *  "permit in 6 from 10.10.20.1 2000 to 132.120.21.1 80" <br>
   *  "permit out 6 from 10.10.30.1 3000 to 132.120.22.1 80"
   */
  public static final Pattern FLOW_DESC_PATTERN =
      Pattern.compile("permit\\s+((in)|(out))\\s+(\\d+)\\s+from"
          + "\\s+(.*?)\\s+to\\s+(.*)");

  public static final String FULL_IP_EXPRESSION = "0.0.0.0/0";

  public static final String FULL_IP_SIMPLE_EXPRESSION = "::/0";

  public static final String ANY = "any";

  private static final String SESSION_ID = "sessionId";
  private static final String IP_FLOWS = "ipFlows";
  private static final String QOS_REFERENCE = "qosReference";
  private static final String ALT_QOS_REFERENCE = "altQosReference";
  private static final String UE_IPV4_ADDR = "ueIpv4Addr";
  private static final String UE_IPV6_ADDR = "ueIpv6Addr";
  private static final String UE_ID = "ueId";
  private static final String SPONSOR_INFORMATION = "sponsorInformation";
  private static final String QOS_MON_INFO = "qosMonInfo";
  private static final String NOTIFICATION_DESTINATION = "notificationDestination";
  private static final String SUPP_FEAT = "suppFeat";
  private static final String UEIPV4_UEIPV6_UEID = "ueIpv4Addr/ueIpv6Addr/ueId";
  private static final String EVENTS = "events";
  public static final String FIELD_SOURCE_IP = "sourceIpAddr";
  public static final String FIELD_SOURCE_PORT = "sourceIpPort";
  public static final String FIELD_DEST_PORT = "destIpPort";
  public static final String FIELD_DEST_IP = "destIpAddr";
  public static final String DIRECTION_IN = "in";
  public static final int IPFLOW_MAX_SIZE = 2;
  public static final List<String> PATCH_SUPPORT_FIELDS = List.of(IP_FLOWS, QOS_REFERENCE,
      ALT_QOS_REFERENCE, EVENTS, QOS_MON_INFO, NOTIFICATION_DESTINATION);

  public SessionWithQosContext validate(SessionWithQosContext context) {
    validate(context.getRequest());
    return context;
  }

  public SessionWithQosPatchContext validate(SessionWithQosPatchContext context) {
    validateSessionId(context.getSubId());
    validateInvalidRequestBody(context.getRequest());
    validatePatchNotNullParameter(context.getRequest());
    SessionWithQosPatch request
        = JsonUtil.toJavaObj(context.getRequest(), SessionWithQosPatch.class);
    validateInvalidateParameter(request);
    return context;
  }


  public SessionWithQoS validate(SessionWithQoS request) {
    validateMandatoryParameter(request);
    validateInvalidateParameter(request);
    return request;
  }

  public SessionWithQosSubIdContext validate(SessionWithQosSubIdContext context) {
    String subscriptionId = context.getSubId();


    validateSessionId(subscriptionId);

    return context;
  }

  /**
   * log.debug("Validate non-nullable parameters in Patch request.");
   * 
   */
  private void validatePatchNotNullParameter(JsonNode patchRequestJson) {
    List<String> missingParams = new ArrayList<>();
    List<InvalidParam> invalidParams = new ArrayList<>();
    // for qosReference and ipFlows, if exits, should not be null or []
    // as they are required fields in POST API
    JsonNode qosReferenceJsonNode = patchRequestJson.get(QOS_REFERENCE);
    if (qosReferenceJsonNode != null && qosReferenceJsonNode.isNull()) {
      missingParams.add(QOS_REFERENCE);
      String reason = String.format(ErrorMsgConstants.NOT_ALLOW_NULL_PATTERN, QOS_REFERENCE);
      addError(invalidParams, QOS_REFERENCE, reason);
    }
    JsonNode ipFlowJsonNode = patchRequestJson.get(IP_FLOWS);
    if (ipFlowJsonNode != null && (ipFlowJsonNode.isNull() || ipFlowJsonNode.isEmpty())) {
      missingParams.add(IP_FLOWS);
      String reason = String.format(ErrorMsgConstants.NOT_ALLOW_NULL_OR_EMPTY_PATTERN, IP_FLOWS);
      addError(invalidParams, IP_FLOWS, reason);
    }

    if (!missingParams.isEmpty()) {
      log.error("The following parameters are missing in SessionWithQoS : {}", missingParams);
      throw new BusinessException(
          String.format(ErrorMsgConstants.INVALID_PARAMETER_PATTERN, String.join(",",
              missingParams)),
          BusinessReasonCode.OPTIONAL_IE_INCORRECT,
          invalidParams);
    }
  }

  public static void validateInvalidRequestBody(JsonNode patchRequestJson) {
    List<JsonNode> patchValues = Op.map(PATCH_SUPPORT_FIELDS, patchRequestJson::get);
    if (Op.empty(patchValues)) {
      InvalidParam invalidParam = new InvalidParam("patch request body",
          "the request body not contains any field of API");
      throw BusinessException.of(BusinessReasonCode.OPTIONAL_IE_INCORRECT, invalidParam);
    }
  }

  public void validateSessionId(String sessionId) {
    log.debug("[ACCESS] Validate subscription operation, sessionId: {}", sessionId);

    try {
      long timestamp = getTimestampFromUuid(UUID.fromString(sessionId));
      Preconditions.checkArgument(timestamp <= System.currentTimeMillis());
    } catch (Exception ex) {
      throw new BusinessException(
              ErrorMsgConstants.MANDATORY_IE_INCORRECT,
              BusinessReasonCode.MANDATORY_IE_INCORRECT,
              Lists.newArrayList(new InvalidParam(SESSION_ID,
                      String.format(INVALID_PARAMETER_PATTERN, SESSION_ID))));
    }
  }

  protected static void validateMandatoryParameter(SessionWithQoS request) {
    List<String> missingParams = new ArrayList<>();
    List<String> ipFlows = request.getIpFlows();
    String qosReference = request.getQosReference();
    List<InvalidParam> invalidParams = new ArrayList<>();

    if (CollectionUtils.isEmpty(ipFlows)) {
      missingParams.add(IP_FLOWS);
      String reason = String.format(ErrorMsgConstants.MISSING_PARAMETER_PATTERN, IP_FLOWS);
      addError(invalidParams, IP_FLOWS, reason);
    }
    if (Op.empty(qosReference)) {
      missingParams.add(QOS_REFERENCE);
      String reason = String.format(ErrorMsgConstants.MISSING_PARAMETER_PATTERN, QOS_REFERENCE);
      addError(invalidParams, QOS_REFERENCE, reason);
    }
    // POST message shall include only one of the ueIpv4Addr, ueIpv6Addr or ueId.
    long ueKeySize = countUeKey(request);
    if (ueKeySize < 1) {
      missingParams.add(UEIPV4_UEIPV6_UEID);
      String reason = String.format(ErrorMsgConstants.MISSING_PARAMETER_PATTERN,
          UEIPV4_UEIPV6_UEID);
      addError(invalidParams, UEIPV4_UEIPV6_UEID, reason);
    }

    if (Op.notEmpty(missingParams)) {
      log.error("The following parameters are missing in SessionWithQoS : {}.",
          missingParams);
      String message = String.format(ErrorMsgConstants.MISSING_PARAMETER_PATTERN,
          String.join(",", missingParams));
      throw new BusinessException(message, BusinessReasonCode.MANDATORY_IE_MISSING, invalidParams);
    }
  }

  protected static void validateInvalidateParameter(SessionWithQoS request) {
    List<InvalidParam> invalidParams = new ArrayList<>();
    String ueIpv4Addr = request.getUeIpv4Addr();
    String ueIpv6Addr = request.getUeIpv6Addr();
    String ueId = request.getUeId();

    if (ueIpv4Addr != null && !IpAddressUtil.isIpv4(ueIpv4Addr)) {
      addError(invalidParams, UE_IPV4_ADDR, String.format(INVALID_PARAMETER_PATTERN, UE_IPV4_ADDR));
    }

    if (ueIpv6Addr != null && !IpAddressUtil.isIpv6WithRfc5952(ueIpv6Addr)) {
      addError(invalidParams, UE_IPV6_ADDR, String.format(INVALID_PARAMETER_PATTERN, UE_IPV6_ADDR));
    }

    if (ueId != null && !UE_ID_PATTERN.matcher(ueId).find()) {
      addError(invalidParams, UE_ID, String.format(INVALID_PARAMETER_PATTERN, UE_ID));
    }
    validateSponsorInformation(request.getSponsorInformation(), invalidParams);
    validateQosMonitoringInformation(request.getQosMonInfo(), invalidParams);
    String notificationDestination = request.getNotificationDestination();
    if (notificationDestination != null && !HttpUrlUtil.isValid(notificationDestination)) {
      String reason = String.format(INVALID_PARAMETER_PATTERN, NOTIFICATION_DESTINATION);
      addError(invalidParams, NOTIFICATION_DESTINATION, reason);
    }
    String suppFeat = request.getSuppFeat();
    if (suppFeat != null && !SUPP_FEAT_PATTERN.matcher(suppFeat).find()) {
      addError(invalidParams, SUPP_FEAT, String.format(INVALID_PARAMETER_PATTERN, SUPP_FEAT));
    }
    // The body of POST message shall include only one of the ueIpv4Addr, ueIpv6Addr or ueId.
    if (countUeKey(request) > 1) {
      String reason = String.format(ALLOWED_ONE_OF_PARAM_400_DETAIL_PATTERN, UEIPV4_UEIPV6_UEID);
      addError(invalidParams, UEIPV4_UEIPV6_UEID, reason);
    }
    if (Op.has(request.getEvents(), UNKNOWN)) {
      addError(invalidParams, EVENTS, String.format(INVALID_PARAMETER_PATTERN, EVENTS));
    }

    boolean isFutureSession = Op.notEmpty(request.getUeId());
    List<InvalidParam> ipErrors = validateIpFlows(request.getIpFlows(), isFutureSession);
    if (Op.notEmpty(ipErrors)) {
      invalidParams.addAll(ipErrors);
    }

    if (Op.notEmpty(invalidParams)) {
      log.error("The following parameters are invalid in SessionWithQoS: {}",
          PdpHelper.protect(AnonymizationEnum.REMOVE, GsonUtil.toString(invalidParams)));
      throw getBusinessException(invalidParams);
    }
  }



  private void validateInvalidateParameter(SessionWithQosPatch request) {
    List<InvalidParam> invalidParams = new ArrayList<>();
    validateQosMonitoringInformation(request.getQosMonInfo(), invalidParams);
    String notificationDestination = request.getNotificationDestination();
    if (notificationDestination != null && !HttpUrlUtil.isValid(notificationDestination)) {
      String reason = String.format(INVALID_PARAMETER_PATTERN, NOTIFICATION_DESTINATION);
      invalidParams.add(new InvalidParam(NOTIFICATION_DESTINATION, reason));
    }
    if (Op.has(request.getEvents(), UNKNOWN)) {
      invalidParams.add(new InvalidParam(EVENTS, String.format(INVALID_PARAMETER_PATTERN, EVENTS)));
    }
    if (Op.notEmpty(invalidParams)) {
      log.error("The following parameters are invalid: {}.",
          PdpHelper.protect(AnonymizationEnum.REMOVE, GsonUtil.toString(invalidParams)));
      throw new BusinessException(BusinessReasonCode.OPTIONAL_IE_INCORRECT, invalidParams);
    }
  }

  private static BusinessException getBusinessException(List<InvalidParam> invalidParams) {
    ReasonCode code = BusinessReasonCode.OPTIONAL_IE_INCORRECT;
    String errMsg = ErrorMsgConstants.OPTIONAL_IE_INCORRECT;
    if (Op.any(invalidParams, param -> IP_FLOWS.equals(param.getParam()))) {
      code = BusinessReasonCode.MANDATORY_IE_INCORRECT;
      errMsg = ErrorMsgConstants.MANDATORY_IE_INCORRECT;
    }
    return new BusinessException(errMsg, code, invalidParams);
  }

  protected static void validateSponsorInformation(
      SponsorInformation sponsorInfo, List<InvalidParam> invalidParams) {
    if (sponsorInfo == null || Op.noneEmpty(sponsorInfo.getSponsorId(), sponsorInfo.getAspId())) {
      return;
    }
    String reason = String.format(INVALID_PARAMETER_PATTERN, SPONSOR_INFORMATION);
    addError(invalidParams, SPONSOR_INFORMATION, reason);
  }

  protected static void validateQosMonitoringInformation(QosMonitoringInformation qosMonInfo,
      List<InvalidParam> invalidParams) {
    if (qosMonInfo == null) {
      return;
    }

    //reqQosMonParams is required.
    boolean invalid = (CollectionUtils.isEmpty(qosMonInfo.getReqQosMonParams())
          || qosMonInfo.getReqQosMonParams().contains(RequestedQosMonitoringParameter.UNKNOWN));

    invalid = invalid  || (CollectionUtils.isEmpty(qosMonInfo.getRepFreqs())
            || qosMonInfo.getRepFreqs().contains(ReportingFrequency.UNKNOWN));

    invalid = invalid || isNegative(qosMonInfo.getRepThreshDl())
        || isNegative(qosMonInfo.getRepThreshUl())
        || isNegative(qosMonInfo.getRepThreshRp())
        || isNegative(qosMonInfo.getWaitTime())
        || isNegative(qosMonInfo.getRepPeriod());
    if (invalid) {
      String reason = String.format(INVALID_PARAMETER_PATTERN, QOS_MON_INFO);
      addError(invalidParams, QOS_MON_INFO, reason);
    }
  }

  protected static boolean isNegative(Integer value) {
    return value != null && value < 0;
  }

  protected static long countUeKey(SessionWithQoS request) {
    List<String> ueKeys =
        Arrays.asList(request.getUeId(), request.getUeIpv4Addr(), request.getUeIpv6Addr());
    return ueKeys.stream().filter(StringUtils::isNotBlank).count();
  }

  public static List<InvalidParam> validateIpFlows(List<String> ipFlows, boolean isFutureSession) {
    List<InvalidParam> invalidParams = Lists.newArrayList();
    if (Op.empty(ipFlows)) {
      return invalidParams;
    }

    if (ipFlows.size() > IPFLOW_MAX_SIZE) {
      InvalidParam param = buildGreaterThanMaxValue(IP_FLOWS, ipFlows.size(), IPFLOW_MAX_SIZE);
      invalidParams.add(param);
      return invalidParams;
    }

    for (String flowDesc : ipFlows) {
      if (hasOption(flowDesc)) {
        invalidParams.add(buildInvalidOptionInFlowDescParams("flowDescription", flowDesc));
      } else {
        validateFlowDesc(flowDesc, invalidParams, isFutureSession);
      }
    }

    return invalidParams;
  }

  private static boolean hasOption(String flowDesc) {
    return  (StringUtils.contains(flowDesc, "deny")
        || StringUtils.contains(flowDesc, "assigned")
        || StringUtils.contains(flowDesc, "!"));
  }

  private static void validateFlowDesc(String flowDesc, List<InvalidParam> invalidParams,
      boolean isFutureSession) {
    Matcher matcher = FLOW_DESC_PATTERN.matcher(flowDesc);
    if (!matcher.find()) {
      // unmatched the regex, missing any part will drop to this one.
      invalidParams.add(InvalidParamFactory.buildFormatNotMatchParam(IP_FLOWS, flowDesc));
      return;
    }
    final String protocol = matcher.group(1);
    final String sourceIpPort = matcher.group(5);
    final String destIpPort = matcher.group(6);
    IpPortBean sourceIpPortBean = extractIpPort(flowDesc, sourceIpPort, invalidParams);
    IpPortBean destIpPortBean = extractIpPort(flowDesc, destIpPort, invalidParams);

    if (sourceIpPortBean.isIpPortNull() || destIpPortBean.isIpPortNull()) {
      return;
    }

    if (DIRECTION_IN.equals(protocol)) {
      validatePermitInFlowDesc(flowDesc, invalidParams, isFutureSession,
          sourceIpPortBean.getIp(), destIpPortBean.getIp());
    } else {
      validatePermitOutFlowDesc(flowDesc, invalidParams, isFutureSession,
          sourceIpPortBean.getIp(), destIpPortBean.getIp());
    }
    validateFlowDescPorts(flowDesc, sourceIpPortBean.getPort(), destIpPortBean.getPort(),
        invalidParams);
  }

  private static void validatePermitInFlowDesc(String flowDesc, List<InvalidParam> invalidParams,
      boolean isFutureSession, String sourceIp, String destIp) {
    if (isFutureSession) {
      if (isInvalidIp4FutureSession(sourceIp)) {
        invalidParams.add(buildValueIncorrect4FlowIpInFutureSession(FIELD_SOURCE_IP, flowDesc));
      }
    } else if (!IpAddressValidateUtil.isValid(sourceIp) && !ANY.equals(sourceIp)) {
      invalidParams.add(buildValueIncorrectInvalidParam(FIELD_SOURCE_IP, flowDesc));
    }

    if (!IpAddressValidateUtil.isValid(destIp) && !ANY.equals(destIp)) {
      invalidParams.add(buildValueIncorrectInvalidParam(FIELD_DEST_IP, flowDesc));
    }
  }

  private static void validatePermitOutFlowDesc(String flowDesc, List<InvalidParam> invalidParams,
      boolean isFutureSession, String sourceIp, String destIp) {
    if (isFutureSession) {
      if (isInvalidIp4FutureSession(destIp)) {
        invalidParams.add(buildValueIncorrect4FlowIpInFutureSession(FIELD_DEST_IP, flowDesc));
      }
    } else if (!IpAddressValidateUtil.isValid(destIp) && !ANY.equals(destIp)) {
      invalidParams.add(buildValueIncorrectInvalidParam(FIELD_DEST_IP, flowDesc));
    }
    if (!IpAddressValidateUtil.isValid(sourceIp) && !ANY.equals(sourceIp)) {
      invalidParams.add(buildValueIncorrectInvalidParam(FIELD_SOURCE_IP, flowDesc));
    }
  }

  protected static void validateFlowDescPorts(String flowDesc, String sourcePort,
      String destPort, List<InvalidParam> invalidParams) {
    if (isInvalidPort(sourcePort)) {
      invalidParams.add(buildValueIncorrectInvalidParam(FIELD_SOURCE_PORT, flowDesc));
    }
    if (isInvalidPort(destPort)) {
      invalidParams.add(buildValueIncorrectInvalidParam(FIELD_DEST_PORT, flowDesc));
    }
  }

  private static boolean isInvalidPort(String sourcePort) {
    return sourcePort != null && !IpAddressValidateUtil.isValidPort(sourcePort);
  }

  protected static boolean isInvalidIp4FutureSession(String ip) {
    return Op.notEqAny(ip, FULL_IP_EXPRESSION, FULL_IP_SIMPLE_EXPRESSION, ANY);
  }

  private static IpPortBean extractIpPort(String flowDesc, String ipPortString,
      List<InvalidParam> invalidParams) {
    String[] sourceIpPortArray = StringUtils.split(ipPortString, StringUtils.SPACE);
    IpPortBean ipPortBean = new IpPortBean();
    // when ipPortString not contains space
    if (sourceIpPortArray.length == 1) {
      ipPortBean.setIp(ipPortString);
      // when ipPortString contains only two parts
    } else if (sourceIpPortArray.length == 2) {
      ipPortBean.setIp(sourceIpPortArray[0]);
      ipPortBean.setPort(sourceIpPortArray[1]);
    } else {
      //when ipPortString contains more than one space
      invalidParams.add(InvalidParamFactory.buildFormatNotMatchParam(IP_FLOWS, flowDesc));
    }
    return ipPortBean;
  }

  static class IpPortBean {
    private String ip;
    private String port;

    public String getIp() {
      return ip;
    }

    public void setIp(String ip) {
      this.ip = ip;
    }

    public String getPort() {
      return port;
    }

    public void setPort(String port) {
      this.port = port;
    }

    public boolean isIpPortNull() {
      return this.ip == null && this.port == null;
    }

  }

}
