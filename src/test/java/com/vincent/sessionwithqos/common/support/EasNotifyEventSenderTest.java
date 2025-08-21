package com.vincent.sessionwithqos.common.support;

import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_GUARANTEED;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_NOT_GUARANTEED;

import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.model.notification.AccumulatedUsage;
import com.vincent.sessionwithqos.model.notification.EasUserPlaneEventNotificationRequest;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.QosMonitoringReport;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
import com.vincent.nef.http.HttpRequest;
import com.google.common.collect.Lists;
import java.util.HashMap;
import java.util.Map;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.HttpMethod;

@RunWith(MockitoJUnitRunner.class)
public class EasNotifyEventSenderTest {

  private EasNotifyEventSender sender;
  String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";


  @Before
  public void setUp() {
    sender = new EasNotifyEventSender();
  }

  @Test
  public void init(){
    sender.init();
    Assert.assertEquals(1, sender.requestInterceptors.size());
    Assert.assertEquals(1, sender.responseInterceptors.size());
    Assert.assertTrue(sender.responseInterceptors.get(0) instanceof WebClientMetricRecorder);
    Assert.assertTrue(sender.requestInterceptors.get(0) instanceof WebClientMetricRecorder);
  }

  @Test
  public void notify_with_proxyServer() {
    sender.init();
    EasUserPlaneEventNotificationRequest notificationRequest = new EasUserPlaneEventNotificationRequest();
    notificationRequest.setSessionId(sessionId);
    notificationRequest.setEventReports(getNotifyData().getEventReports());
    ClientRequest<EasUserPlaneEventNotificationRequest> notifyReq = new ClientRequest<>();
    notifyReq.setBody(notificationRequest);
    notifyReq.setUrl("http://af.endpoint/notification");
    Map<String, String> headers = new HashMap<>();
    headers.put("Content-Type", "application/json");
    notifyReq.setHeaders(headers);
    notifyReq.setHttpMethod(HttpMethod.POST);
    HttpRequest httpRequest = sender.buildRequestBuilder(notifyReq).build();
    Assert.assertTrue(httpRequest.headers().names().contains("content-type"));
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
}
