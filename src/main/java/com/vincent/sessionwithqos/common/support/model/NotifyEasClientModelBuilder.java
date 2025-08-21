package com.vincent.sessionwithqos.common.support.model;

import static com.vincent.sessionwithqos.common.constants.Constants.TRACE_ID;

import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.constants.Constants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.support.TrafficProfileHelper;
import com.vincent.sessionwithqos.common.util.TraceIdUtils;
import com.vincent.sessionwithqos.model.notification.EasUserPlaneEventNotificationRequest;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@Slf4j
public class NotifyEasClientModelBuilder {

  private NotifyEasClientModelBuilder() {
  }

  private static final String SLA_CALLBACKAPI_USERNAME = "CallbackApiUserName";
  private static final String SLA_CALLBACKAPI_PASSWORD = "CallbackApiPassword";

  public static ClientRequest<EasUserPlaneEventNotificationRequest> buildClientRequest(
      EasUserPlaneEventNotificationRequest request,
      QosSubscriptionBean subscriptionBean) {
    return buildClientRequestWithAa(
        MediaType.APPLICATION_JSON, request, subscriptionBean);
  }

  public static ClientRequest<EasUserPlaneEventNotificationRequest> buildClientRequestWithAa(
      MediaType mediaType,
      EasUserPlaneEventNotificationRequest request,
      QosSubscriptionBean subscriptionBean) {
    HashMap<String, String> headerMap = new HashMap<>();
    String destUrl = subscriptionBean.getNotiDest();

    if (StringUtils.isBlank(destUrl)) {
      log.error("notification destination is blank");
      throw new BusinessException(
          CommonReasonCode.PARAMETER_MISSING, "notification destination is blank");
    }

    if (CmConfiguration.isApigmForwardEnable()) {
      headerMap.put(TraceIdUtils.getTraceIdHeaderKey(), MDC.get(TRACE_ID));
      headerMap.put(Constants.HEADER_API_NAME, CmConfiguration.getApigmForwardApi());
      if (destUrl.startsWith(Constants.HTTPS_PREFIX)) {
        headerMap.put(Constants.HEADER_HTTP_SCHEME, Constants.HTTPS_SCHEME);
      }
    }

    headerMap.put(HttpHeaders.ACCEPT.toLowerCase(), Constants.HEADER_ACCEPT_ALL);
    headerMap.put(HttpHeaders.ACCEPT_ENCODING.toLowerCase(), Constants.HEADER_ACCEPT_ENCODING_GZIP);

    String scId = subscriptionBean.getScId();
    String spId = subscriptionBean.getSpId();
    String appId = subscriptionBean.getEasId();
    addAuthorizationHttpHeaders(scId, spId, appId, headerMap);
    return ClientModelBuilder.buildClientRequest(
        mediaType, destUrl, request, headerMap);
  }

  private static void addAuthorizationHttpHeaders(
      String scId, String spId, String appId, Map<String, String> headerMap) {
    String callbackApiUsername = getSla(scId, spId, appId, SLA_CALLBACKAPI_USERNAME);
    String callbackApiPassword = getSla(scId, spId, appId, SLA_CALLBACKAPI_PASSWORD);

    if (StringUtils.isNotBlank(callbackApiUsername)
        && StringUtils.isNotBlank(callbackApiPassword)) {
      headerMap.put(HttpHeaders.AUTHORIZATION, buildAuthorization(callbackApiUsername,
          callbackApiPassword));
    }
  }

  private static String buildAuthorization(
      String callbackApiUsername, String callbackApiPassword) {
    return Constants.HEADER_VALUE_PREFIX_OF_AUTHORIZATION
        + Base64.getEncoder()
        .encodeToString((callbackApiUsername + ":" + callbackApiPassword).getBytes());
  }

  private static String getSla(String scId, String spId, String appId, String slaPropertyName) {
    return TrafficProfileHelper.getProperty(scId, spId, appId, slaPropertyName, null);
  }
}
