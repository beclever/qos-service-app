package com.vincent.sessionwithqos.access.impl.v1;

import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_GUARANTEED;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_NOT_GUARANTEED;
import static com.vincent.sessionwithqos.model.monte.InterfaceIndication.PDN_GATEWAY;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import com.vincent.sessionwithqos.access.support.QosSubscriptionValidator;
import com.vincent.sessionwithqos.access.support.ReporterParameterValidator;
import com.vincent.sessionwithqos.business.api.MonitoringEventReportService;
import com.vincent.sessionwithqos.business.api.NefSessionEventReportService;
import com.vincent.sessionwithqos.model.AccessConfigResult;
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
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class CallBackEndPointV1ImplTest {

  @InjectMocks
  CallBackEndPointV1Impl callBackImpl;
  @Mock
  private ReporterParameterValidator validator;
  @Mock
  private QosSubscriptionValidator subIdValidator;
  @Mock
  private NefSessionEventReportService eventReportService;
  @Mock
  private MonitoringEventReportService monitoringEventReportService;
  private NefQosUserPlaneNotificationData data = getNotifyData();
  private MonitoringNotification monteData = getMonitoringNotificationData();
  String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";
  String easId = "easId";


  @Before
  public void before() {

    Mockito.doNothing().when(subIdValidator).validateSessionId(sessionId);
    Mockito.when(validator.validate(any())).thenReturn(Mono.just(data));
    Mockito.when(validator.validateMonitoringNotificationData(any())).thenReturn(Mono.just(monteData));
  }

  @Test
  public void testSessionEventReport(){
    Mockito.when(eventReportService.sessionEventReport(any(),eq(easId),eq(sessionId))).thenReturn(Mono.just(true));
    ServerWebExchange exchange = Mockito.mock(ServerWebExchange.class);
    StepVerifier.create(
        callBackImpl.sessionEventReport(getNotifyData(),easId,sessionId,exchange))
        .verifyComplete();
  }

  @Test
  public void testSessionEventReportError(){
    Mockito.when(eventReportService.sessionEventReport(any(),eq(easId),eq(sessionId)))
        .thenReturn(Mono.error(new RuntimeException("test-error")));
    ServerWebExchange exchange = Mockito.mock(ServerWebExchange.class);
    StepVerifier.create(
        callBackImpl.sessionEventReport(getNotifyData(),easId,sessionId,exchange))
        .verifyError();
  }

  @Test
  public void testNefMonteEventReport(){
    Mockito.when(monitoringEventReportService.monitoringEventReport(any(),eq(easId),eq(sessionId)))
        .thenReturn(Mono.just(true));
    ServerWebExchange exchange = Mockito.mock(ServerWebExchange.class);
    StepVerifier.create(
            callBackImpl.nefMonteSessionEventReport(
                getMonitoringNotificationData(),easId,sessionId,exchange)).verifyComplete();
  }

  @Test
  public void testNefMonteEventReportError(){
    Mockito.when(monitoringEventReportService.monitoringEventReport(any(),eq(easId),eq(sessionId)))
        .thenReturn(Mono.error(new RuntimeException("test-error")));
    ServerWebExchange exchange = Mockito.mock(ServerWebExchange.class);
    StepVerifier.create(
        callBackImpl.nefMonteSessionEventReport(
            getMonitoringNotificationData(),easId,sessionId,exchange)).verifyError();
  }

  private NefQosUserPlaneNotificationData getNotifyData() {
    NefQosUserPlaneNotificationData data = new NefQosUserPlaneNotificationData();
    // event1
    UserPlaneEventReport report1 = new UserPlaneEventReport();
    report1.setEvent(QOS_NOT_GUARANTEED);
    report1.setFlowIds(Lists.newArrayList(1, 2));
    report1.setAppliedQosRef("testAppliedQosRef1");
    AccumulatedUsage accumulatedUsage = new AccumulatedUsage();
    accumulatedUsage.setDuration(100L);
    accumulatedUsage.setTotalVolume(100L);
    report1.setAccumulatedUsage(accumulatedUsage);
    QosMonitoringReport monitoringReport = new QosMonitoringReport();
    monitoringReport.setDlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setUlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setRtDelays(Lists.newArrayList(10L, 10L));
    report1.setQosMonReports(Lists.newArrayList(monitoringReport));
    // event2
    UserPlaneEventReport report2 = new UserPlaneEventReport();
    report2.setEvent(QOS_GUARANTEED);
    report2.setFlowIds(Lists.newArrayList(0));
    // set
    data.setEventReports(Lists.newArrayList(report1, report2));
    data.setTransaction("https://ees-qos.com/" + sessionId);
    return data;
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
    pdn1.setIpv4Addr("127.1.1.1");
    // pdn2
    PdnConnectionInformation pdn2 = new PdnConnectionInformation();
    pdn2.setApn("apn2");
    pdn2.setPdnType(PdnType.IPV4V6);
    pdn2.setStatus(PdnConnectionStatus.RELEASED);
    pdn2.setInterfaceInd(PDN_GATEWAY);
    pdn2.setIpv6Addrs(List.of("a001:4000:6:0:0:0:0:1000"));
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
    data.setSubscription("subscription1");
    data.setMonitoringEventReports(List.of(report1, report2));
    data.setConfigResults(List.of(new AccessConfigResult()));
    data.setMtcProviderId("mtcProviderId");
    data.setCancelInd(false);
    return data;
  }

}
