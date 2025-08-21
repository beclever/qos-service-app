package com.vincent.sessionwithqos.util;

import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.NOTIFICATION_URI_ROOT;
import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.SERVICE_API_ROOT;
import static com.vincent.sessionwithqos.common.constants.Constants.DEFAULT_MONTE_EXPIRE_TIME_FORMAT;
import static com.vincent.sessionwithqos.common.constants.Constants.NEF_MONTE_SUPP_FEAT;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.SESSION_TERMINATION;
import static com.vincent.sessionwithqos.util.BeanConverter.APN_EXT_SLA_ENABLED;
import static com.vincent.sessionwithqos.util.BeanConverter.NEF_EVENT_EXPOSURE_APN_EXT;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.sessionwithqos.common.util.TrafficProfileMockUtils;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.QosMonitoringInformation;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SubscriptionInfoBean;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.monte.MonitoringEventSubscription;
import com.vincent.sessionwithqos.model.monte.MonitoringType;
import com.vincent.sessionwithqos.model.monte.PdnConnectionInformation;
import com.vincent.sessionwithqos.model.monte.PdnConnectionStatus;
import com.vincent.sessionwithqos.model.monte.PdnType;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.gson.Gson;
import edu.emory.mathcs.backport.java.util.Arrays;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import se.vincent.nrg.ws.common.propertyprofile.PropertyProfileFactory;
import se.vincent.nrg.ws.common.propertyprofile.TrafficProfile;

public class BeanConverterTest {

  private String appId = "appId";
  private String scId = "scId";
  private String spId = "spId";
  private String sessionId = "sessionId";

  private String monteCustomerId = "monteCustomerId";
  private String monteCustomerPwd = "monteCustomerPwd";
  private String monteSubId = "c23f2f40-e583-11ec-ba49-395067c29777_monte";
  private String nefApiRoot1 = "http://example1.com";
  private String nefApiRoot2 = "http://example2.com";

  ObjectMapper objectMapper = new ObjectMapper();
  TrafficProfile trafficProfile;
  @Before
  public void setUp() throws Exception {

    CmConfigurationBuilder.mockNefConfiguration(generateNefConfiguration());
    CmConfigurationBuilder.update(SERVICE_API_ROOT, "http://example.com");
    CmConfigurationBuilder.update(NOTIFICATION_URI_ROOT, "http://notify.com");


    PropertyProfileFactory profileFactory = TrafficProfileMockUtils.getPropertyProfileFactory();
    trafficProfile = mock(TrafficProfile.class);
    when(profileFactory.createTrafficProfile(scId, spId, appId)).thenReturn(trafficProfile);
    when(trafficProfile.getProperty(NEF_EVENT_EXPOSURE_APN_EXT, APN_EXT_SLA_ENABLED))
        .thenReturn(APN_EXT_SLA_ENABLED);
  }

  @After
  public void tearDown() throws Exception {
    CmConfigurationBuilder.update(SERVICE_API_ROOT, "");
    CmConfigurationBuilder.update(NOTIFICATION_URI_ROOT, "");
  }

  private NefConfigurations generateNefConfiguration() {
    NefConfigurations nefConfigurations =
        new Gson()
            .fromJson(
                "{\n"
                    + "  \"api-root-list\": [\n"
                    + "    \""
                    + nefApiRoot1
                    + "\",\n"
                    + "    \""
                    + nefApiRoot2
                    + "\"\n"
                    + "  ],\n"
                    + "  \"event-exposure\": {\n"
                    + "    \"consumer-id\": \""
                    + monteCustomerId
                    + "\",\n"
                    + "    \"consumer-password\": \""
                    + monteCustomerPwd
                    + "\"\n"
                    + "  },\n"
                    + "  \"af-session-with-qos\": {\n"
                    + "    \"consumer-id\": \""
                    + monteCustomerId
                    + "\",\n"
                    + "    \"consumer-password\": \""
                    + monteCustomerPwd
                    + "\"\n"
                    + "  }\n"
                    + "}",
                NefConfigurations.class);
    return nefConfigurations;
  }



  @Test
  public void convert2SessionWithQoS_detailedSubInfoIsNull() {
    QosSubscriptionBean bean = mock(QosSubscriptionBean.class);
    when(bean.getDetailedSubInfo()).thenReturn("error json string");
    SessionWithQoS actual = BeanConverter.convert2SessionWithQoS(bean);
    Assert.assertNull(actual.getEvents());
  }

  @Test
  public void testConvert2SubInfoBean(){
    QosSubscriptionBean bean = mock(QosSubscriptionBean.class);
    when(bean.getDetailedSubInfo()).thenReturn("error json string");
    when(bean.getSubId()).thenReturn("subId");
    when(bean.getNefQosSubId()).thenReturn("nefQosSubId");
    SubscriptionInfoBean subscriptionInfoBean = BeanConverter.convert2SubInfoBean(bean);
    Assert.assertEquals("subId", subscriptionInfoBean.getSubId());
    Assert.assertEquals("nefQosSubId", subscriptionInfoBean.getNefQosSubId());
    Assert.assertNull(subscriptionInfoBean.getAfSessionWithQosSubscription());
    Assert.assertNotNull(subscriptionInfoBean.getSessionWithQoS());
    Assert.assertNull(subscriptionInfoBean.getSessionWithQoS().getEvents());
  }

  @Test
  public void combine2SessionWithQoS_sessionPatchIsNull() {
    SessionWithQoS session = mock(SessionWithQoS.class);
    SessionWithQoS actual = BeanConverter.combine2SessionWithQoS(session, MissingNode.getInstance());
    Assert.assertEquals(session, actual);
  }

  @Test
  public void combine2SessionWithQoS_ongoingSessionIpdomainMerge() {
    SessionWithQoS sesssionWithQos = new SessionWithQoS();
    AfSessionWithQoSSubscription afSessionWithQoSSubscription = new AfSessionWithQoSSubscription();
    afSessionWithQoSSubscription.setIpDomain("ipDomain");
    afSessionWithQoSSubscription.setFlowInfo(new ArrayList<>());
    BeanConverter.combine2SessionWithQoS(sesssionWithQos, afSessionWithQoSSubscription);
    Assert.assertEquals("ipDomain", sesssionWithQos.getIpDomain());
  }

  @Test
  public void testConvert2DetailedSubInfo(){
    SessionWithQoS sesssionWithQos = new SessionWithQoS();
    AfSessionWithQoSSubscription afSessionWithQoSSubscription = new AfSessionWithQoSSubscription();
    afSessionWithQoSSubscription.setIpDomain("ipDomain");
    afSessionWithQoSSubscription.setFlowInfo(new ArrayList<>());
    BeanConverter.convert2DetailedSubInfo(sesssionWithQos, afSessionWithQoSSubscription);
    Assert.assertEquals("ipDomain", sesssionWithQos.getIpDomain());
  }

  @Test
  public void combine2SessionWithQoS_FieldIsNull() throws JsonProcessingException {
    SessionWithQoS session = new SessionWithQoS();

    String qosMonInfo = "{\"reqQosMonParams\":[\"UPLINK\"],\"repFreqs\":[\"EVENT_TRIGGERED\"],\"repThreshDl\":10,\"repThreshRp\":10,\"waitTime\":10,\"repPeriod\":20}";
    String qosReference = "qosReferencePatch";
    String altQosReference = "altQosReference";
    String notificationDestination = "notificationDestination";
    JsonNode patchJson = objectMapper.readValue(
        "{\"ipFlows\":[\"ipflow1\",\"ipflow2\"],\"qosReference\":\""+qosReference+"\",\"altQosReference\":[\""+altQosReference+"\"],\"events\":[\"SESSION_TERMINATION\"],\"notificationDestination\":\""+notificationDestination+"\",\"qosMonInfo\":"+qosMonInfo+"}",
        JsonNode.class);

    SessionWithQoS actual = BeanConverter.combine2SessionWithQoS(session, patchJson);

    Assert.assertTrue(actual.getIpFlows().contains("ipflow1"));
    Assert.assertTrue(actual.getIpFlows().contains("ipflow2"));
    Assert.assertEquals(qosReference, actual.getQosReference());
    Assert.assertTrue(actual.getAltQosReference().contains(altQosReference));
    Assert.assertTrue(actual.getEvents().contains(SESSION_TERMINATION));
    Assert.assertEquals(notificationDestination, actual.getNotificationDestination());
    Assert.assertEquals(objectMapper.readValue(qosMonInfo, QosMonitoringInformation.class), actual.getQosMonInfo());

    JsonNode nothingPatchJson = objectMapper.readValue(
        "{\"ipFlows\":[\"ipflow3\"]}",
        JsonNode.class);
    SessionWithQoS actualNothingToPatch = BeanConverter.combine2SessionWithQoS(session, nothingPatchJson);

    Assert.assertTrue(actualNothingToPatch.getIpFlows().contains("ipflow3"));
    Assert.assertFalse(actualNothingToPatch.getIpFlows().contains("ipflow1"));
    Assert.assertFalse(actualNothingToPatch.getIpFlows().contains("ipflow2"));
    Assert.assertEquals(qosReference, actualNothingToPatch.getQosReference());
    Assert.assertTrue(actualNothingToPatch.getAltQosReference().contains(altQosReference));
    Assert.assertTrue(actualNothingToPatch.getEvents().contains(SESSION_TERMINATION));
    Assert.assertEquals(notificationDestination, actualNothingToPatch.getNotificationDestination());
    Assert.assertEquals(objectMapper.readValue(qosMonInfo, QosMonitoringInformation.class), actualNothingToPatch.getQosMonInfo());

    JsonNode nullPatchJson = objectMapper.readValue(
        "{\"ipFlows\":[\"ipflow4\",\"ipflow5\"],\"altQosReference\":null,\"events\":null,\"notificationDestination\":null,\"qosMonInfo\":null}",
        JsonNode.class);
    SessionWithQoS actualNull = BeanConverter.combine2SessionWithQoS(session, nullPatchJson);
    Assert.assertTrue(actualNull.getIpFlows().contains("ipflow4"));
    Assert.assertTrue(actualNull.getIpFlows().contains("ipflow5"));
    Assert.assertFalse(actualNull.getIpFlows().contains("ipflow1"));
    Assert.assertFalse(actualNull.getIpFlows().contains("ipflow2"));
    Assert.assertFalse(actualNull.getIpFlows().contains("ipflow3"));
    Assert.assertEquals(qosReference, actualNull.getQosReference());
    Assert.assertNull(actualNull.getAltQosReference());
    Assert.assertNull(actualNull.getEvents());
    Assert.assertNull(actualNull.getNotificationDestination());
    Assert.assertNull(actualNull.getQosMonInfo());
  }

  @Test
  public void buildMonitoringEventSubscription() throws ParseException {
    SessionWithQoS session = new SessionWithQoS();
    session.setUeId("msisdn-123456");
    session.setDnn("dnn1");
    session.setEasId("aEas");
    SessionWithQosContext context = new SessionWithQosContext(session, scId, spId, appId);
    Calendar calendar = Calendar.getInstance();
    calendar.setTime(new Date());
    calendar.add(Calendar.DATE, 3650);
    MonitoringEventSubscription monteSub = BeanConverter.buildMonteSubscription(
        context, "subId");
    Assert.assertEquals(NEF_MONTE_SUPP_FEAT, monteSub.getSupportedFeatures());
    Assert.assertEquals(MonitoringType.PDN_CONNECTIVITY_STATUS, monteSub.getMonitoringType());
    SimpleDateFormat simpFormat = new SimpleDateFormat(DEFAULT_MONTE_EXPIRE_TIME_FORMAT);
    Date expDate = simpFormat.parse(monteSub.getMonitorExpireTime());
    Assert.assertTrue("wrong monitorExpireTime :"+monteSub.getMonitorExpireTime(),Math.abs(expDate.getTime() - calendar.getTimeInMillis()) < 1000);
    Assert.assertEquals(session.getDnn(), monteSub.getApn());
    Assert.assertEquals("123456", monteSub.getMsisdn());
    Assert.assertEquals(null, monteSub.getExternalId());
    Assert.assertEquals("http://notify.com/sessionwithqos/callback/v1/nef-monte/aEas/subId", monteSub.getNotificationDestination());
  }

  @Test
  public void apnExtBuildMonitorEventSubTest() {
    SessionWithQoS session = new SessionWithQoS();
    session.setUeId("msisdn-123456");
    session.setDnn("dnn1");
    session.setEasId("aEas");
    SessionWithQosContext context = new SessionWithQosContext(session, scId, spId, appId);
    MonitoringEventSubscription monteSub = BeanConverter.buildMonteSubscription(
            context, "subId");
    Assert.assertEquals(session.getDnn(), monteSub.getApn());


    when(trafficProfile.getProperty(NEF_EVENT_EXPOSURE_APN_EXT, APN_EXT_SLA_ENABLED))
        .thenReturn("DISABLED");

    monteSub = BeanConverter.buildMonteSubscription(context, "subId");
    Assert.assertNull(monteSub.getApn());

  }

  @Test
  public void convert2AfQosSubscriptionTest() {
    SessionWithQoS session = new SessionWithQoS();
    session.setEvents(new ArrayList<>(List.of(SESSION_TERMINATION, UserPlaneEvent.QOS_MONITORING)));
    AfSessionWithQoSSubscription qosSubs = BeanConverter.convert2AfQosSubscription(session, "subId");
    Assert.assertEquals(List.of(SESSION_TERMINATION.name(),
        UserPlaneEvent.QOS_MONITORING.name()), qosSubs.getEvents());

    session.setEvents(new ArrayList<>(List.of(UserPlaneEvent.QOS_MONITORING)));
    qosSubs = BeanConverter.convert2AfQosSubscription(session, "subId");
    Assert.assertEquals(List.of(UserPlaneEvent.QOS_MONITORING.name(),
        SESSION_TERMINATION.name()), qosSubs.getEvents());
  }

  @Test
  public void convert2AfQosSubscriptionPatchTest() {
    ObjectNode session = objectMapper.createObjectNode();
    ArrayNode events = objectMapper.createArrayNode().add(UserPlaneEvent.QOS_MONITORING.name());
    session.put("qosReference", "qosReferenceOrigin");

    session.set("events", events);
    JsonNode qosSubs = BeanConverter.convert2AfQosSubscriptionPatch(session);
    JsonNode actualWithoutTerminationEvent = qosSubs.get("events");
    Assert.assertTrue(actualWithoutTerminationEvent.toString().contains(SESSION_TERMINATION.name()));
    Assert.assertTrue(actualWithoutTerminationEvent.toString().contains(UserPlaneEvent.QOS_MONITORING.name()));

    session.set("events", null);
    qosSubs = BeanConverter.convert2AfQosSubscriptionPatch(session);
    JsonNode actualNullEvent = qosSubs.get("events");
    Assert.assertTrue(actualNullEvent.toString().contains(SESSION_TERMINATION.name()));

    session.remove("events");
    qosSubs = BeanConverter.convert2AfQosSubscriptionPatch(session);
    JsonNode actualWithoutAnyEvents = qosSubs.get("events");
    Assert.assertNull(actualWithoutAnyEvents);

    session.set("altQosReference", objectMapper.createArrayNode().add("alt_QoS1"));
    qosSubs = BeanConverter.convert2AfQosSubscriptionPatch(session);
    JsonNode actualAltQos = qosSubs.get("altQoSReferences");
    Assert.assertTrue(actualAltQos.toString().contains("alt_QoS1"));

    session.set("altQosReference", objectMapper.createArrayNode().add("alt_QoS2"));
    qosSubs = BeanConverter.convert2AfQosSubscriptionPatch(session);
    actualAltQos = qosSubs.get("altQoSReferences");
    Assert.assertFalse(actualAltQos.toString().contains("alt_QoS1"));
    Assert.assertTrue(actualAltQos.toString().contains("alt_QoS2"));

    session.remove("altQosReference");
    qosSubs = BeanConverter.convert2AfQosSubscriptionPatch(session);
    actualAltQos = qosSubs.get("altQoSReferences");
    Assert.assertNull(actualAltQos);

    session.set("altQosReference", null);
    qosSubs = BeanConverter.convert2AfQosSubscriptionPatch(session);
    actualAltQos = qosSubs.get("altQoSReferences");
    Assert.assertTrue(actualAltQos.isNull());
  }

  public PdnConnectionInformation pdnConn(PdnConnectionStatus status, PdnType pdnType,  String apn, String ipv4, String... ipv6s){
    PdnConnectionInformation pdnCon = new PdnConnectionInformation();
    pdnCon.setStatus(status);
    pdnCon.setPdnType(pdnType);
    pdnCon.setApn(apn);
    pdnCon.setIpv4Addr(ipv4);
    if (ipv6s != null) {
      pdnCon.setIpv6Addrs(Arrays.asList(ipv6s));
    }
    return pdnCon;
  }
}