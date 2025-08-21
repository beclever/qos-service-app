package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.PARAM_MISSING_EVENT_REPORTS;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.PARAM_MISSING_TRANSACTION;
import static com.vincent.sessionwithqos.model.monte.InterfaceIndication.PDN_GATEWAY;
import static com.vincent.sessionwithqos.util.ExceptionCapture.onException;
import static org.junit.Assert.assertEquals;

import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.model.AccessConfigResult;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReport;
import com.vincent.sessionwithqos.model.monte.MonitoringType;
import com.vincent.sessionwithqos.model.monte.PdnConnectionInformation;
import com.vincent.sessionwithqos.model.monte.PdnConnectionStatus;
import com.vincent.sessionwithqos.model.monte.PdnType;
import com.vincent.sessionwithqos.model.monte.PlmnId;
import com.vincent.sessionwithqos.model.notification.AccumulatedUsage;
import com.vincent.sessionwithqos.model.notification.MonitoringNotification;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.QosMonitoringReport;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ReporterParameterValidatorTest {

  @InjectMocks
  ReporterParameterValidator validator;
  NefQosUserPlaneNotificationData data = getNotifyData();
  MonitoringNotification notification = getMonitoringNotificationData();
  String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";

  @Test
  public void testOriginData() {
    // origin data is normal.
    data = getNotifyData();
    assertEquals(getNotifyData(), validator.validate(data).block());
  }

  @Test
  public void testMissingTransaction() {
    data = getNotifyData();
    data.setTransaction(null);
    assertMandatoryItemMissing("transaction", PARAM_MISSING_TRANSACTION);

  }

  @Test
  public void testMissingEventReports() {
    data = getNotifyData();
    data.setEventReports(null);
    assertMandatoryItemMissing("eventReports", PARAM_MISSING_EVENT_REPORTS);
  }

  @Test
  public void testEventReportsEmpty() {
    data = getNotifyData();
    data.setEventReports(Lists.newArrayList());
    Assert.assertTrue(paramFormatCheck("eventReports", ErrorMsgConstants.INVALID_EVENT_REPORTS));
  }

  @Test
  public void testEventNull() {
    data = getNotifyData();
    data.getEventReports().get(0).setEvent(null);
    assertMandatoryItemMissing("event", ErrorMsgConstants.PARAM_MISSING_EVENT);
  }

  @Test
  public void testEventUnknown() {
    data = getNotifyData();
    data.getEventReports().get(0).setEvent(UserPlaneEvent.UNKNOWN);
    Assert.assertTrue(paramFormatCheck("event", ErrorMsgConstants.INVALID_EVENT));
  }

  @Test
  public void testFlowIdsEmpty() {
    // empty list is error
    data = getNotifyData();
    data.getEventReports().get(0).setFlowIds(new ArrayList<>());
    Assert.assertTrue(paramFormatCheck(
        "flowIds", ErrorMsgConstants.INVALID_FLOW_IDS));
    // null is ok
    data.getEventReports().get(0).setFlowIds(null);
    validator.validate(data);
  }

  @Test
  public void testAppliedQosRef() {
    data = getNotifyData();
    data.getEventReports().get(0).setEvent(UserPlaneEvent.FAILED_RESOURCES_ALLOCATION);
    Assert.assertTrue(paramFormatCheck("appliedQosRef", ErrorMsgConstants.INVALID_APPLIED_QOS_REF));
  }

  @Test
  public void testAccumulatedUsage() {
    data = getNotifyData();
    UserPlaneEventReport eventReport = data.getEventReports().get(0);
    eventReport.getAccumulatedUsage().setTotalVolume(-1L);
    Assert.assertTrue(paramFormatCheck(
        "accumulatedUsage", ErrorMsgConstants.INVALID_ACCUMULATED_USAGE));
    eventReport.getAccumulatedUsage().setTotalVolume(10L);
    eventReport.getAccumulatedUsage().setDownlinkVolume(-1L);
    Assert.assertTrue(paramFormatCheck(
        "accumulatedUsage", ErrorMsgConstants.INVALID_ACCUMULATED_USAGE));
    eventReport.getAccumulatedUsage().setDownlinkVolume(10L);
    eventReport.getAccumulatedUsage().setUplinkVolume(-1L);
    Assert.assertTrue(paramFormatCheck(
        "accumulatedUsage", ErrorMsgConstants.INVALID_ACCUMULATED_USAGE));
    // but null is ok
    eventReport.getAccumulatedUsage().setTotalVolume(null);
    eventReport.getAccumulatedUsage().setDownlinkVolume(null);
    eventReport.getAccumulatedUsage().setUplinkVolume(null);
    validator.validate(data);
  }

  @Test
  public void testQosMonReports() {
    data = getNotifyData();
    QosMonitoringReport monitoringReport = data.getEventReports().get(0).getQosMonReports()
        .get(0);
    monitoringReport.setRtDelays(new ArrayList<>());
    Assert.assertTrue(paramFormatCheck("qosMonReports", ErrorMsgConstants.INVALID_QOS_MON_REPORTS));
    monitoringReport.setRtDelays(null);
    monitoringReport.setUlDelays(new ArrayList<>());
    Assert.assertTrue(paramFormatCheck("qosMonReports", ErrorMsgConstants.INVALID_QOS_MON_REPORTS));
    monitoringReport.setUlDelays(null);
    monitoringReport.setDlDelays(new ArrayList<>());
    Assert.assertTrue(paramFormatCheck("qosMonReports", ErrorMsgConstants.INVALID_QOS_MON_REPORTS));
    monitoringReport.setDlDelays(Lists.newArrayList(-1L));
    Assert.assertTrue(paramFormatCheck("qosMonReports", ErrorMsgConstants.INVALID_QOS_MON_REPORTS));
  }

  @Test
  public void testMonteNotifyData() {
    // origin data is normal.
    notification = getMonitoringNotificationData();
    assertEquals(getMonitoringNotificationData(),
        validator.validateMonitoringNotificationData(notification).block());
  }

  @Test
  public void testMissingSubscription() {
    notification = getMonitoringNotificationData();
    notification.setSubscription(null);
    assertMissingParameter("subscription", ErrorMsgConstants.PARAM_MISSING_SUBSCRIPTION);
  }

  @Test
  public void testMissingMonitoringEventReports() {
    notification = getMonitoringNotificationData();
    notification.setMonitoringEventReports(null);
    assertMissingParameter("monitoringEventReports", ErrorMsgConstants.PARAM_MISSING_MONTE_EVENT_REPORTS);
  }

  @Test
  public void testMissingMonitoringEventReport() {
    notification = getMonitoringNotificationData();
    List<MonitoringEventReport> monitoringEventReports = new ArrayList<>();
    MonitoringEventReport monitoringEventReport = new MonitoringEventReport();
    monitoringEventReport.setMonitoringType(null);
    monitoringEventReports.add(monitoringEventReport);
    notification.setMonitoringEventReports(monitoringEventReports);
    assertMissingParameter("monitoringEventReport", ErrorMsgConstants.PARAM_MISSING_MONTE_EVENT);
  }

  @Test
  public void isInvalidDelay() {
    Assert.assertTrue(validator.isInvalidDelay(Lists.newArrayList()));
    Assert.assertTrue(validator.isInvalidDelay(Lists.newArrayList(1L, 2L, -1L)));

    Assert.assertFalse(validator.isInvalidDelay(Lists.newArrayList(1L, 2L, 3L)));
    //no idea why just keep the old code logic
    Assert.assertFalse(validator.isInvalidDelay(Lists.newArrayList(1L, 2L, null)));
  }

  private boolean paramFormatCheck(String name, String message) {
    boolean result = false;
    try {
      validator.validate(data);
    } catch (BusinessException e) {
      if("event".equals(name) || "eventReports".equals(name)) {
        assertEquals(ErrorMsgConstants.MANDATORY_IE_INCORRECT, e.getMessage());
        assertEquals(BusinessReasonCode.MANDATORY_IE_INCORRECT, e.getReasonCode());
      }else {
        assertEquals(ErrorMsgConstants.OPTIONAL_IE_INCORRECT, e.getMessage());
        assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, e.getReasonCode());
      }
      assertEquals(name, e.getInvalidParams().get(0).getParam());
      assertEquals(message, e.getInvalidParams().get(0).getReason());
      result = true;
    }
    return result;
  }

  private void assertMandatoryItemMissing(String name, String message) {
    onException(()-> validator.validate(data))
        .expect(BusinessException.class, e-> {
          assertEquals(BusinessReasonCode.MANDATORY_IE_MISSING, e.getReasonCode());
          assertEquals(name, e.getInvalidParams().get(0).getParam());
          assertEquals(message, e.getInvalidParams().get(0).getReason());
        });
  }

  private NefQosUserPlaneNotificationData getNotifyData() {
    NefQosUserPlaneNotificationData data = new NefQosUserPlaneNotificationData();
    // event1
    UserPlaneEventReport report1 = new UserPlaneEventReport();
    report1.setEvent(UserPlaneEvent.QOS_NOT_GUARANTEED);
    report1.setFlowIds(List.of(1, 2));
    report1.setAppliedQosRef("testAppliedQosRef1");
    AccumulatedUsage accumulatedUsage = new AccumulatedUsage();
    accumulatedUsage.setDuration(100L);
    accumulatedUsage.setTotalVolume(100L);
    report1.setAccumulatedUsage(accumulatedUsage);
    QosMonitoringReport monitoringReport = new QosMonitoringReport();
    monitoringReport.setDlDelays(List.of(10L, 10L));
    monitoringReport.setUlDelays(List.of(10L, 10L));
    monitoringReport.setRtDelays(List.of(10L, 10L));
    report1.setQosMonReports(List.of(monitoringReport));
    // event2
    UserPlaneEventReport report2 = new UserPlaneEventReport();
    report2.setEvent(UserPlaneEvent.QOS_GUARANTEED);
    report2.setFlowIds(Lists.newArrayList(0));
    // set
    data.setEventReports(List.of(report1, report2));
    data.setTransaction("https://ees-qos.com/" + sessionId);
    return data;
  }

  private void assertMissingParameter(String name, String message) {
    onException(()-> validator.validateMonitoringNotificationData(notification))
        .expect(BusinessException.class, e-> {
          assertEquals(BusinessReasonCode.MANDATORY_IE_MISSING, e.getReasonCode());
          assertEquals(name, e.getInvalidParams().get(0).getParam());
          assertEquals(message, e.getInvalidParams().get(0).getReason());
        });
  }

  private MonitoringNotification getMonitoringNotificationData() {
    MonitoringNotification data = new MonitoringNotification();
    // pdn1
    PdnConnectionInformation pdn1 = new PdnConnectionInformation();
    pdn1.setApn("apn1");
    pdn1.setPdnType(PdnType.IPV4V6);
    pdn1.setStatus(PdnConnectionStatus.CREATED);
    pdn1.setInterfaceInd(PDN_GATEWAY);
    pdn1.setIpv6Addrs(List.of("a001:4000:6:0:0:0:0:1000"));
    // pdn2
    PdnConnectionInformation pdn2 = new PdnConnectionInformation();
    pdn2.setStatus(PdnConnectionStatus.RELEASED);
    // event1
    MonitoringEventReport report1 = new MonitoringEventReport();
    report1.setExternalId("100000001@vincent.com");
    report1.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
    report1.setMsisdn("8613912345678");
    report1.setPlmnId(new PlmnId());
    report1.setEventTime("mock eventTime");
    report1.setLossOfConnectReason(1);
    report1.setPdnConnInfoList(List.of(pdn1, pdn2));

    // event2
    MonitoringEventReport report2 = new MonitoringEventReport();
    report2.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
    // set
    data.setSubscription("subscription1");
    data.setMonitoringEventReports(List.of(report1, report2));
    data.setConfigResults(List.of(new AccessConfigResult()));
    data.setMtcProviderId("mtcProviderId");
    data.setCancelInd(false);
    return data;
  }
}
