package com.vincent.sessionwithqos.business.api.impl.handler;

import static com.vincent.sessionwithqos.common.constants.Constants.ATTR_START_TIME;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_GUARANTEED;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_NOT_GUARANTEED;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.SESSION_TERMINATION;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.vincent.sessionwithqos.business.impl.handler.AsyncNotifyEasHandler;
import com.vincent.sessionwithqos.client.EasNotifyEventClient;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.common.util.TrafficProfileMockUtils;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.notification.AccumulatedUsage;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.QosMonitoringReport;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
import com.vincent.sessionwithqos.oam.pm.MetricService;
import com.vincent.sessionwithqos.oam.pm.label.Operation;
import com.vincent.sessionwithqos.oam.pm.label.Resource;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.BucketIdUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.util.context.Context;
import se.vincent.nrg.ws.common.propertyprofile.PropertyProfileFactory;

@RunWith(MockitoJUnitRunner.class)
public class AsyncNotifyEasHandlerTest {

  @InjectMocks
  private AsyncNotifyEasHandler notifyEasHandler;
  @Mock
  EasNotifyEventClient sender;
  @Mock
  MetricService metricService;
  String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";
  String easId = "easId";
  int bucketId = BucketIdUtil.getBucketId(sessionId);
  private final ObjectMapper objectMapper =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
  PropertyProfileFactory propertyProfileFactory;

  @Before
  public void setupMock() {
    propertyProfileFactory = TrafficProfileMockUtils.getPropertyProfileFactory();
  }

  @Test
  public void testNotify() throws JsonProcessingException {
    List<UserPlaneEventReport> needReportEvents = getNotifyData().getEventReports();
    QosSubscriptionBean subBean = getSubBean();
    subBean.setNotiDest("http://eas.dest.com");
    SessionWithQoS qos = new SessionWithQoS();
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(SESSION_TERMINATION, QOS_GUARANTEED,
        QOS_NOT_GUARANTEED);
    qos.setEvents(events);
    subBean.setDetailedSubInfo(objectMapper.writeValueAsString(qos));
    ClientResponse<String> response = new ClientResponse<>();
    response.setHttpStatus(HttpStatus.NO_CONTENT);
    Mockito.when(sender.sendSessionEventNotifyRequest(any())).thenReturn(Mono.just(response));
    StepVerifier.create(notifyEasHandler.notify(needReportEvents, subBean)
            .contextWrite(Context.of(ATTR_START_TIME, System.currentTimeMillis() - 1000)))
        .expectNextMatches(r -> 204 == r.getHttpStatus().value())
        .verifyComplete();

    verify(metricService).recordInternalDurationForNotification(anyLong(), eq(Operation.POST), eq(
        Resource.QOS_NOTIFY));
  }

  @Test
  public void testNotifyError() throws JsonProcessingException {
    List<UserPlaneEventReport> needReportEvents = getNotifyData().getEventReports();
    QosSubscriptionBean subBean = getSubBean();
    subBean.setNotiDest("http://eas.dest.com");
    SessionWithQoS qos = new SessionWithQoS();
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(SESSION_TERMINATION, QOS_GUARANTEED,
        QOS_NOT_GUARANTEED);
    qos.setEvents(events);
    subBean.setDetailedSubInfo(objectMapper.writeValueAsString(qos));
    ClientResponse<String> response = new ClientResponse<>();
    response.setHttpStatus(HttpStatus.NO_CONTENT);
    Mockito.when(sender.sendSessionEventNotifyRequest(any()))
        .thenReturn(Mono.error(new RuntimeException("test-error")));
    StepVerifier.create(notifyEasHandler.notify(needReportEvents, subBean)
            .contextWrite(Context.of(ATTR_START_TIME, System.currentTimeMillis() - 1000)))
        .verifyError();
  }

  private NefQosUserPlaneNotificationData getNotifyData() {
    NefQosUserPlaneNotificationData data = new NefQosUserPlaneNotificationData();
    // event1
    UserPlaneEventReport report1 = new UserPlaneEventReport();
    report1.setEvent(SESSION_TERMINATION);
    report1.setFlowIds(Lists.newArrayList(1, 2));
    report1.setAppliedQosRef("testAppliedQosRef1");
    // event2
    UserPlaneEventReport report2 = new UserPlaneEventReport();
    report2.setEvent(UserPlaneEvent.QOS_GUARANTEED);
    report2.setFlowIds(Lists.newArrayList(0));
    QosMonitoringReport monitoringReport = new QosMonitoringReport();
    monitoringReport.setDlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setUlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setRtDelays(Lists.newArrayList(10L, 10L));
    report2.setQosMonReports(Lists.newArrayList(monitoringReport));
    AccumulatedUsage accumulatedUsage = new AccumulatedUsage();
    accumulatedUsage.setDuration(100L);
    accumulatedUsage.setTotalVolume(100L);
    report2.setAccumulatedUsage(accumulatedUsage);
    // set
    data.setEventReports(Lists.newArrayList(report1, report2));
    data.setTransaction("https://ees-qos.com/" + sessionId);
    return data;
  }

  private QosSubscriptionBean getSubBean() {
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setBucketId(bucketId);
    bean.setEasId(easId);
    bean.setSubId(sessionId);
    return bean;
  }

}
