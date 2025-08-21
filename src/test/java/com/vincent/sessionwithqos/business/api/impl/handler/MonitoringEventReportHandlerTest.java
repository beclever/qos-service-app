package com.vincent.sessionwithqos.business.api.impl.handler;

import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_GUARANTEED;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_NOT_GUARANTEED;
import static com.vincent.sessionwithqos.model.monte.InterfaceIndication.PDN_GATEWAY;
import static com.vincent.sessionwithqos.model.monte.MonitoringEventReportOperation.OPERATION_CREATE;
import static com.vincent.sessionwithqos.model.monte.MonitoringEventReportOperation.OPERATION_NULL;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.access.support.DnnValidator;
import com.vincent.sessionwithqos.business.impl.handler.MonitoringEventReportHandler;
import com.vincent.sessionwithqos.client.AfSessionWithQosClient;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.support.PdnConnectEventHelper;
import com.vincent.sessionwithqos.model.AccessConfigResult;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.DetailedSubInfo;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReport;
import com.vincent.sessionwithqos.model.monte.MonitoringType;
import com.vincent.sessionwithqos.model.monte.PdnConnectionInformation;
import com.vincent.sessionwithqos.model.monte.PdnConnectionStatus;
import com.vincent.sessionwithqos.model.monte.PdnType;
import com.vincent.sessionwithqos.model.monte.PlmnId;
import com.vincent.sessionwithqos.model.notification.MonitoringEventData;
import com.vincent.sessionwithqos.model.notification.MonitoringNotification;
.sessionwithqos.resource.dao.api.QosSubscriptionDao;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.BucketIdUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class MonitoringEventReportHandlerTest {

  @InjectMocks private MonitoringEventReportHandler monitoringEventReportHandler;
  @Mock private AfSessionWithQosClient qoSClient;
  @Mock MonitoringEventReportHandler reportHandler;
  @Mock QosSubscriptionDao qoSSubscriptionDao;
  @Mock private PdnConnectEventHelper pdnConnectEventHelper;
  @Mock private DnnValidator dnnValidator;

  private String nefSubId = "c23f2f40-e583-11ec-ba49-395067c29777";
  private String afSubSelf =
      "http://localhost:8201/3gpp-as-session-with-qos/v1/subscriptions/" + nefSubId;
  private final String qosReferencePatch = "qosReferencePatch";
  private final String ipFlowsPatch = "ipFlowsPatch";
  private String appId = "appId";
  private String scId = "scId";
  private String spId = "spId";
  private String sessionId = "sessionId";
  String easId = "easId";
  int bucketId = BucketIdUtil.getBucketId(sessionId);

  @Data
  private static class TestDetailInfo {
    private int testInt;
  }

  private final ObjectMapper objectMapper =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  @Test
  public void testNoPdnConnEventHandle() {
    MonitoringEventData monitoringEventData = new MonitoringEventData(OPERATION_NULL);
    when(
            qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(
                eq(easId), eq(bucketId), eq(sessionId)))
        .thenReturn(Mono.just(getBean()));

    StepVerifier.create(
            monitoringEventReportHandler.handleMonitoringEventReport(
                getMonitoringNotificationData0(), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
  }

  @Test
  public void testMonitoringEventReportCreateNotPassFilter() {
    MonitoringEventData monitoringEventData = new MonitoringEventData(OPERATION_CREATE);
    QosSubscriptionBean bean = getBean();
    bean.setNefMonteSubId("subscription0");


    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(eq(easId), eq(bucketId), eq(sessionId)))
        .thenReturn(Mono.just(bean));

    StepVerifier.create(
            monitoringEventReportHandler.handleMonitoringEventReport(
                getMonitoringNotificationData0(), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
  }

  @Test
  public void testMonitoringEventReportCreate() throws JsonProcessingException {
    MonitoringEventData monitoringEventData = new MonitoringEventData(OPERATION_CREATE);

    QosSubscriptionBean bean = getBean();
    bean.setNefMonteSubId("subscription1");
    DetailedSubInfo info = new DetailedSubInfo();
    SessionWithQoS qos = new SessionWithQoS();
    info.setSessionWithQoS(qos);
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(QOS_NOT_GUARANTEED, QOS_GUARANTEED);
    qos.setEvents(events);
    bean.setDetailedSubInfo(objectMapper.writeValueAsString(info));

    doAnswer(
            invocation -> {
              AfSessionWithQoSSubscription afSub = invocation.getArgument(0);
              afSub.setSelf(afSubSelf);
              return Mono.just(afSub);
            })
        .when(qoSClient)
        .subscribe(any());
    when(qoSSubscriptionDao.updateSubscriptionInfo(eq(easId), any(), any(), eq(nefSubId), any()))
        .thenReturn(Mono.empty());
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(eq(easId), eq(bucketId), eq(sessionId)))
        .thenReturn(Mono.just(bean));

    when(dnnValidator.validateDnnInNotify(any(), any())).thenReturn(true);
    PdnConnectEventHelper helper = new PdnConnectEventHelper();
    helper.setDnnValidator(dnnValidator);
    monitoringEventReportHandler.setPdnConnectEventHelper(helper);

    StepVerifier.create(
            monitoringEventReportHandler.handleMonitoringEventReport(
                getMonitoringNotificationData1(), easId, sessionId))
        .expectNext(true)
        .verifyComplete();

    monitoringEventReportHandler.setPdnConnectEventHelper(pdnConnectEventHelper);
  }

  @Test
  public void testMonitoringEventReportNotFound() {
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(eq(easId), eq(bucketId), eq(sessionId)))
        .thenReturn(Mono.empty());
    StepVerifier.create(
            monitoringEventReportHandler.handleMonitoringEventReport(
                getMonitoringNotificationData0(), easId, sessionId))
        .expectErrorMatches(
            e -> {
              Assert.assertEquals(ErrorMsgConstants.QOS_SUB_NOT_FOUND_404_DETAIL, e.getMessage());
              return e instanceof BusinessException;
            })
        .verify();
  }

  @Test
  public void testNefMonteSubIdCheck() {
    // bean nefSubMonteId null
    Assert.assertEquals(
        OPERATION_NULL,
        monitoringEventReportHandler
            .handleMonitoringNotify(getBean(), getMonitoringNotificationData0())
            .getOperation());

    // bean nefSubMonteId empty
    QosSubscriptionBean bean = getBean();
    bean.setNefMonteSubId("");
    Assert.assertEquals(
        OPERATION_NULL,
        monitoringEventReportHandler
            .handleMonitoringNotify(bean, getMonitoringNotificationData0())
            .getOperation());

    // bean nefSubMonteId and response subscription not match
    bean.setNefMonteSubId("subscription1");
    Assert.assertEquals(
        OPERATION_NULL,
        monitoringEventReportHandler
            .handleMonitoringNotify(bean, getMonitoringNotificationData0())
            .getOperation());
  }

  @Test
  public void testPdnEventFilterFail() {
    QosSubscriptionBean bean = getBean();
    bean.setNefMonteSubId("subscription1");
    when(pdnConnectEventHelper.filterAndGetAfSessionWithQosSubscription(
            anyList(), any(), any()))
        .thenReturn(null);
    Assert.assertEquals(
        OPERATION_NULL,
        monitoringEventReportHandler
            .handleMonitoringNotify(bean, getMonitoringNotificationData1())
            .getOperation());
  }

  @Test
  public void testGetSubscriptionFromBean() throws JsonProcessingException {
    // parse bean to json exception
    QosSubscriptionBean bean = getBean();
    bean.setNefMonteSubId("subscription1");
    Assert.assertNull(monitoringEventReportHandler.getSubscriptionFromBean(null, bean));

    // parse json error
    TestDetailInfo o = new TestDetailInfo();
    o.setTestInt(1);
    bean.setDetailedSubInfo(objectMapper.writeValueAsString(o));
    DetailedSubInfo subInfo = monitoringEventReportHandler.getDetailedSubInfo(bean);
    Assert.assertNull(monitoringEventReportHandler.getSubscriptionFromBean(subInfo, bean));

    // parse bean to json with null result
    DetailedSubInfo info = new DetailedSubInfo();
    bean.setDetailedSubInfo(objectMapper.writeValueAsString(info));
    Assert.assertNull(monitoringEventReportHandler.getSubscriptionFromBean(info, bean));

    // normal case
    SessionWithQoS sub = new SessionWithQoS();
    sub.setDnn("dnn0");
    info.setSessionWithQoS(sub);
    bean.setDetailedSubInfo(objectMapper.writeValueAsString(info));
    AfSessionWithQoSSubscription retSub =
        monitoringEventReportHandler.getSubscriptionFromBean(info, bean);
    Assert.assertEquals(sub.getDnn(), retSub.getDnn());
  }

  @Test
  public void testHandleNormalCreateNotify() throws JsonProcessingException {
    QosSubscriptionBean bean = getBean();
    bean.setNefMonteSubId("subscription1");
    DetailedSubInfo info = new DetailedSubInfo();
    SessionWithQoS qos = new SessionWithQoS();
    info.setSessionWithQoS(qos);
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(QOS_NOT_GUARANTEED, QOS_GUARANTEED);
    qos.setEvents(events);
    bean.setDetailedSubInfo(objectMapper.writeValueAsString(info));

    AfSessionWithQoSSubscription retSub =
        monitoringEventReportHandler.getSubscriptionFromBean(info, bean);
    when(pdnConnectEventHelper.filterAndGetAfSessionWithQosSubscription(
            anyList(), any(), any()))
        .thenReturn(retSub);

    Assert.assertEquals(
        OPERATION_CREATE,
        monitoringEventReportHandler
            .handleMonitoringNotify(bean, getMonitoringNotificationData2())
            .getOperation());
  }

  private QosSubscriptionBean generateBean(SessionWithQoS session) {
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setSubId(sessionId);
    bean.setScId(scId);
    bean.setSpId(spId);
    bean.setEasId(appId);
    bean.setNefQosSubId("nefQosSubId");
    DetailedSubInfo detailedSubInfo = new DetailedSubInfo();
    detailedSubInfo.setSessionWithQoS(session);
    bean.setDetailedSubInfo(detailedSubInfo.toString());
    return bean;
  }

  private MonitoringNotification getMonitoringNotificationData0() {
    MonitoringNotification data = new MonitoringNotification();
    // event1
    MonitoringEventReport report1 = new MonitoringEventReport();
    report1.setMonitoringType(MonitoringType.LOSS_OF_CONNECTIVITY);

    // event2
    MonitoringEventReport report2 = new MonitoringEventReport();
    report2.setMonitoringType(MonitoringType.LOSS_OF_CONNECTIVITY);
    // set
    data.setSubscription("subscription0");
    data.setMonitoringEventReports(List.of(report1, report2));
    data.setConfigResults(List.of(new AccessConfigResult()));
    data.setMtcProviderId("mtcProviderId");
    data.setCancelInd(false);
    return data;
  }

  private MonitoringNotification getMonitoringNotificationData1() {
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
    data.setSubscription("http://localhost:8080/3gpp-monitoring-event/v1/EventMonitorApId/subscriptions/subscription1");
    data.setMonitoringEventReports(List.of(report1, report2));
    data.setConfigResults(List.of(new AccessConfigResult()));
    data.setMtcProviderId("mtcProviderId");
    data.setCancelInd(false);
    return data;
  }

  private MonitoringNotification getMonitoringNotificationData2() {
    MonitoringNotification data = new MonitoringNotification();
    // pdn1
    PdnConnectionInformation pdn1 = new PdnConnectionInformation();
    pdn1.setStatus(PdnConnectionStatus.CREATED);
    // pdn2
    PdnConnectionInformation pdn2 = new PdnConnectionInformation();
    pdn2.setApn("apn2");
    pdn2.setPdnType(PdnType.IPV4);
    pdn2.setStatus(PdnConnectionStatus.CREATED);
    pdn2.setInterfaceInd(PDN_GATEWAY);
    pdn2.setIpv4Addr("127.1.1.1");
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
    data.setSubscription("http://localhost:8080/3gpp-monitoring-event/v1/EventMonitorApId/subscriptions/subscription1");
    data.setMonitoringEventReports(List.of(report1, report2));
    data.setConfigResults(List.of(new AccessConfigResult()));
    data.setMtcProviderId("mtcProviderId");
    data.setCancelInd(false);
    return data;
  }

  private QosSubscriptionBean getBean() {
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setBucketId(bucketId);
    bean.setEasId(easId);
    bean.setSubId(sessionId);
    return bean;
  }
}
