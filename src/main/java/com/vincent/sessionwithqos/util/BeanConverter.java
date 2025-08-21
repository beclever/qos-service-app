
package com.vincent.sessionwithqos.util;

import static com.vincent.sessionwithqos.common.constants.Constants.AF_SESSION_WITH_QOS_CALLBACK_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.DEFAULT_FLOW_ID;
import static com.vincent.sessionwithqos.common.constants.Constants.MONTE_CALLBACK_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.NEF_MONTE_SUPP_FEAT;
import static com.vincent.sessionwithqos.common.constants.Constants.NEF_QOS_SUPP_FEAT;
import static com.vincent.sessionwithqos.common.constants.Constants.SLASH;
import static com.vincent.sessionwithqos.model.monte.PdnType.IPV4;
import static com.vincent.sessionwithqos.model.monte.PdnType.IPV4V6;
import static com.vincent.sessionwithqos.model.monte.PdnType.IPV6;

.ees.common.util.GsonUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.sessionwithqos.common.support.TrafficProfileHelper;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.DetailedSubInfo;
import com.vincent.sessionwithqos.model.FlowInfo;
import com.vincent.sessionwithqos.model.QosMonitoringInformation;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatch;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.model.SubscriptionInfoBean;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.monte.MonitoringEventSubscription;
import com.vincent.sessionwithqos.model.monte.MonitoringType;
import com.vincent.sessionwithqos.model.monte.PdnType;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.Lists;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

@Slf4j
public class BeanConverter {

  public static final List<PdnType> VALID_PDN_TYPES = List.of(IPV4, IPV6, IPV4V6);
  public static final String NEF_EVENT_EXPOSURE_APN_EXT = "NefEventExposureApnExtension";
  public static final String APN_EXT_SLA_ENABLED = "ENABLED";

  private BeanConverter() {}

  public static SessionWithQoS convert2SessionWithQoS(QosSubscriptionBean bean) {
    String detailedSubInfo = bean.getDetailedSubInfo();
    AfSessionWithQoSSubscription afSessionWithQoSSubscription = null;
    SessionWithQoS sessionWithQoS = null;
    try {
      DetailedSubInfo detailedSubInfoObj = GsonUtil.fromJson(detailedSubInfo, DetailedSubInfo.class);
      afSessionWithQoSSubscription = detailedSubInfoObj.getAfSessionWithQoSSubscription();
      sessionWithQoS = detailedSubInfoObj.getSessionWithQoS();
    } catch (JsonParseException exception) {
      log.warn("The format of detailedSubInfo is wrong.");
    }
    if(sessionWithQoS == null){
      sessionWithQoS = new SessionWithQoS();
    }
    combine2SessionWithQoS(sessionWithQoS, afSessionWithQoSSubscription);
    sessionWithQoS.setNotificationDestination(bean.getNotiDest());

    return sessionWithQoS;
  }

  public static SubscriptionInfoBean convert2SubInfoBean(QosSubscriptionBean bean){
    String detailedSubInfo = bean.getDetailedSubInfo();

    SubscriptionInfoBean subInfoBean = new SubscriptionInfoBean();
    SessionWithQoS sessionWithQoS = null;
    AfSessionWithQoSSubscription afSessionWithQoSSubscription = null;
    DetailedSubInfo detailedSubInfoObj;
    try {
      detailedSubInfoObj = GsonUtil.fromJson(detailedSubInfo, DetailedSubInfo.class);
      afSessionWithQoSSubscription = detailedSubInfoObj.getAfSessionWithQoSSubscription();
      sessionWithQoS = detailedSubInfoObj.getSessionWithQoS();
      subInfoBean.setSessionWithQoS(sessionWithQoS);
      subInfoBean.setAfSessionWithQosSubscription(afSessionWithQoSSubscription);
    } catch (JsonParseException exception) {
      log.warn("The format of detailedSubInfo is wrong.");
    }
    if (sessionWithQoS == null) {
      subInfoBean.setSessionWithQoS(new SessionWithQoS());
    }
    subInfoBean.setNefQosSubId(bean.getNefQosSubId());
    subInfoBean.setSubId(bean.getSubId());
    return subInfoBean;
  }

  public static SessionWithQoS combine2SessionWithQoS(
      SessionWithQoS sessionWithQoS,
      AfSessionWithQoSSubscription subscription) {
    // for future session or nef-qos response is null
    if(StringUtils.isNotBlank(sessionWithQoS.getUeId()) || (subscription == null)){
      return sessionWithQoS;
    }
    sessionWithQoS.setUeIpv4Addr(subscription.getUeIpv4Addr());
    sessionWithQoS.setUeIpv6Addr(subscription.getUeIpv6Addr());
    sessionWithQoS.setIpDomain(subscription.getIpDomain());
    if(subscription.getFlowInfo() != null){
      List<String> ipFlows = new ArrayList<>();
      for (int i = 0; i < subscription.getFlowInfo().size(); i++) {
        ipFlows.addAll(subscription.getFlowInfo().get(i).getFlowDescriptions());
      }
      sessionWithQoS.setIpFlows(ipFlows);
    }
    sessionWithQoS.setQosReference(subscription.getQosReference());
    sessionWithQoS.setAltQosReference(subscription.getAltQoSReferences());
    sessionWithQoS.setSponsorInformation(subscription.getSponsorInfo());
    sessionWithQoS.setDnn(subscription.getDnn());
    return sessionWithQoS;
  }

  public static SessionWithQoS combine2SessionWithQoS(
      SessionWithQoS session, JsonNode patchJson) {
    if (patchJson == null || patchJson.isMissingNode()) {
      return session;
    }
    SessionWithQosPatch sessionPatch = JsonUtil.toJavaObj(patchJson, SessionWithQosPatch.class);
    if (log.isDebugEnabled()) {
      log.debug("SessionWithOosPath request: {}", PdpHelper.protect(sessionPatch));
    }
    JsonNode ipFlows = patchJson.get(SessionWithQosPatchContext.IP_FLOWS);
    if (ipFlows != null && !ipFlows.isMissingNode()) {
      session.setIpFlows(sessionPatch.getIpFlows());
    }
    JsonNode qosReference = patchJson.get(SessionWithQosPatchContext.QOS_REFERENCE);
    if (qosReference != null && !qosReference.isMissingNode()) {
      session.setQosReference(sessionPatch.getQosReference());
    }
    JsonNode altQosReference = patchJson.get(SessionWithQosPatchContext.ALT_QOS_REFERENCE);
    if (altQosReference != null && !altQosReference.isMissingNode()) {
      session.setAltQosReference(sessionPatch.getAltQosReference());
    }
    mergeEvents(session, patchJson, sessionPatch);
    mergeQosMonInfo(session, patchJson);
    JsonNode notificationDestination = patchJson.get(SessionWithQosPatchContext.NOTIFICATION_DESTINATION);
    if (notificationDestination != null && !notificationDestination.isMissingNode()) {
      session.setNotificationDestination(sessionPatch.getNotificationDestination());
    }
    return session;
  }

  private static void mergeEvents(SessionWithQoS session,
      JsonNode patchJson, SessionWithQosPatch sessionPatch) {
    JsonNode events = patchJson.get(SessionWithQosPatchContext.EVENTS);
    // for creation/patch, whatever events in request, it will be included in response without extra
    if (events != null && !events.isMissingNode()) {
      session.setEvents(sessionPatch.getEvents());
    }
  }

  private static void mergeQosMonInfo(SessionWithQoS session, JsonNode patchJson) {
    JsonNode qosMonInfo = patchJson.get(SessionWithQosPatchContext.QOS_MON_INFO);
    if (qosMonInfo != null && !qosMonInfo.isMissingNode()) {
      JsonNode mergeQosMonInfo
          = JsonUtil.mergePatch(JsonUtil.toJsonNode(session.getQosMonInfo()), qosMonInfo);
      QosMonitoringInformation qosMonitoringInformation
          = JsonUtil.toJavaObj(mergeQosMonInfo, QosMonitoringInformation.class);
      session.setQosMonInfo(qosMonitoringInformation);
    }
  }

  public static QosSubscriptionBean convertFromSessionWithQoS(
      SessionWithQosContext context, String subId) {
    QosSubscriptionBean bean = new QosSubscriptionBean();
    SessionWithQoS request = context.getRequest();
    bean.setEasId(request.getEasId());
    bean.setScId(context.getScId());
    bean.setSpId(context.getSpId());
    bean.setBucketId(BucketIdUtil.getBucketId(subId));
    bean.setSubId(subId);
    bean.setNotiDest(request.getNotificationDestination());
    bean.setDnn(request.getDnn());
    DetailedSubInfo detailedSubInfo = new DetailedSubInfo();
    detailedSubInfo.setSessionWithQoS(request);
    bean.setDetailedSubInfo(detailedSubInfo.toString());
    return bean;
  }

  public static DetailedSubInfo convert2DetailedSubInfo(
      SessionWithQoS sessionWithQoS, AfSessionWithQoSSubscription subscription) {

    DetailedSubInfo detailedSubInfo = new DetailedSubInfo();
    //ongoing session. use nef-qos response ipDomain.
    if(StringUtils.isBlank(sessionWithQoS.getUeId()) &&
      StringUtils.isNotBlank(subscription.getIpDomain())) {
      sessionWithQoS.setIpDomain(subscription.getIpDomain());
    }
    detailedSubInfo.setSessionWithQoS(sessionWithQoS);
    detailedSubInfo.setAfSessionWithQoSSubscription(subscription);
    return detailedSubInfo;
  }

  public static AfSessionWithQoSSubscription convert2AfQosSubscription(
      SessionWithQoS session, String subId) {
    AfSessionWithQoSSubscription afQosSub = new AfSessionWithQoSSubscription();
    afQosSub.setSupportedFeatures(NEF_QOS_SUPP_FEAT);
    String destination = CmConfiguration.getNotificationUriRoot()
        + AF_SESSION_WITH_QOS_CALLBACK_BASE_PATH
        + SLASH
        + session.getEasId()
        + SLASH
        + subId;
    afQosSub.setNotificationDestination(destination);
    List<FlowInfo> flows = Lists.newArrayList(new FlowInfo(DEFAULT_FLOW_ID, session.getIpFlows()));
    afQosSub.setFlowInfo(flows);
    afQosSub.setQosReference(session.getQosReference());
    afQosSub.setAltQoSReferences(session.getAltQosReference());
    afQosSub.setUeIpv4Addr(session.getUeIpv4Addr());
    afQosSub.setIpDomain(session.getIpDomain());
    afQosSub.setUeIpv6Addr(session.getUeIpv6Addr());
    afQosSub.setSponsorInfo(session.getSponsorInformation());
    List<UserPlaneEvent> events = Op.of(session.getEvents());
    afQosSub.setEvents(convertToAfQosSubEvents(events));
    afQosSub.setQosMonInfo(session.getQosMonInfo());
    afQosSub.setDnn(session.getDnn());
    return afQosSub;
  }

  private static List<String> convertToAfQosSubEvents(List<UserPlaneEvent> events) {
    if (!Op.has(events, UserPlaneEvent.SESSION_TERMINATION)) {
      events.add(UserPlaneEvent.SESSION_TERMINATION);
    }
    return Op.map(events, Enum::name);
  }

  public static JsonNode convert2AfQosSubscriptionPatch(JsonNode patchJson) {

    ObjectMapper mapper = new ObjectMapper();
    ObjectNode afQosSub = mapper.createObjectNode();
    //set ipFlows
    convertIpFlows(patchJson, mapper, afQosSub);
    // set qosReference
    convertField(patchJson, afQosSub, "qosReference", "qosReference");

    // set altQosReference
    convertField(patchJson, afQosSub, "altQosReference", "altQoSReferences");

    // set qosMonInfo
    convertField(patchJson, afQosSub, "qosMonInfo", "qosMonInfo");

    convertEvents(patchJson, mapper, afQosSub);
    return afQosSub;
  }

  private static void convertEvents(JsonNode patchJson, ObjectMapper mapper, ObjectNode afQosSub) {
    JsonNode events = patchJson.get("events");
    if (events != null) {
      ArrayNode eventArrayNode = mapper.createArrayNode();
      if (events.isNull()) {
        eventArrayNode.add(UserPlaneEvent.SESSION_TERMINATION.name());
      } else {
        eventArrayNode.addAll((ArrayNode) events);
        if (!events.toString().contains(UserPlaneEvent.SESSION_TERMINATION.name())) {
          eventArrayNode.add(UserPlaneEvent.SESSION_TERMINATION.name());
        }
      }
      afQosSub.set("events", eventArrayNode);
    }
  }

  private static void convertField(JsonNode patchJson, ObjectNode afQosSub,
      String getKey, String setKey) {
    JsonNode jsonNode = patchJson.get(getKey);
    if (jsonNode != null) {
      if (jsonNode.isNull()) {
        afQosSub.set(setKey, null);
      } else {
        afQosSub.set(setKey, jsonNode);
      }
    }
  }

  private static void convertIpFlows(JsonNode patchJson, ObjectMapper mapper, ObjectNode afQosSub) {
    JsonNode ipFlows = patchJson.get("ipFlows");
    if (ipFlows != null) {
      if (ipFlows.isNull()) {
        afQosSub.set("flowInfo", null);
      } else {
        ArrayNode flowDescriptions = mapper.createArrayNode();
        for(int i = 0; i < ipFlows.size(); i++) {
          flowDescriptions.add(ipFlows.get(i));
        }
        ArrayNode flowInfos = mapper.createArrayNode();
        ObjectNode flowInfo = mapper.createObjectNode();
        flowInfo.put("flowId", DEFAULT_FLOW_ID);
        flowInfo.set("flowDescriptions", flowDescriptions);
        flowInfos.add(flowInfo);
        afQosSub.set("flowInfo", flowInfos);
      }
    }
  }

  public static MonitoringEventSubscription buildMonteSubscription(
      SessionWithQosContext context, String subId) {

    SessionWithQoS session = context.getRequest();
    MonitoringEventSubscription subscription = new MonitoringEventSubscription();
    subscription.setSupportedFeatures(NEF_MONTE_SUPP_FEAT);
    subscription.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
    NefConfigurations.ConsumerInfo monteConfig = CmConfiguration.getNefConfigurations().getMonte();
    subscription.setMonitorExpireTime(monteConfig.getMonteExpireTime());
    handleReqApnExt(context, subscription);
    String destination = CmConfiguration.getNotificationUriRoot()
        + MONTE_CALLBACK_BASE_PATH + SLASH + session.getEasId() + SLASH  + subId;
    subscription.setNotificationDestination(destination);

    String ueId = session.getUeId();
    if (UeIdUtil.isMsisdn(ueId)) {
      subscription.setMsisdn(UeIdUtil.getMsisdnFromGpsi(ueId));
    } else if (UeIdUtil.isExternalId(ueId)) {
      subscription.setExternalId(UeIdUtil.getExternalIdFromGpsi(ueId));
    }

    if (log.isDebugEnabled()) {
      log.debug("[TRAFFIC] Build MonitoringEventSubscription: {}", PdpHelper.protect(subscription));
    }

    return subscription;
  }

  private static void handleReqApnExt(SessionWithQosContext context, MonitoringEventSubscription subscription) {
    String apnExt =
        TrafficProfileHelper.getProperty(
            context.getScId(), context.getSpId(), context.getAppId(), NEF_EVENT_EXPOSURE_APN_EXT, APN_EXT_SLA_ENABLED);
    if (APN_EXT_SLA_ENABLED.equals(apnExt)) {
      subscription.setApn(context.getRequest().getDnn());
    }
  }
}
