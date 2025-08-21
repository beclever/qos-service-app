package com.vincent.sessionwithqos.business.api.impl;

import static com.vincent.sessionwithqos.model.UserPlaneEvent.FAILED_RESOURCES_ALLOCATION;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_GUARANTEED;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_NOT_GUARANTEED;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.SESSION_TERMINATION;
import static org.mockito.ArgumentMatchers.any;

import com.vincent.sessionwithqos.business.impl.AsyncNotifyEasServiceImpl;
import com.vincent.sessionwithqos.business.impl.handler.AsyncNotifyEasHandler;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.model.DetailedSubInfo;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.notification.AccumulatedUsage;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.QosMonitoringReport;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.BucketIdUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class AsyncNotifyEasServiceImplTest {

  @InjectMocks
  private AsyncNotifyEasServiceImpl notifyService;
  @Mock
  AsyncNotifyEasHandler handler;
  String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";
  String easId = "easId";
  int bucketId = BucketIdUtil.getBucketId(sessionId);
  private final ObjectMapper objectMapper =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

  @Test
  public void testSubInfoNull() {
    Assert.assertEquals(0, notifyService.handleNotifyEvents(getSubBean(), getNotifyData()).size());
  }

  @Test
  public void testJsonParseFailed() {
    QosSubscriptionBean subBean = getSubBean();
    subBean.setDetailedSubInfo("{resr:sdsd");
    Assert.assertEquals(0, notifyService.handleNotifyEvents(subBean, getNotifyData()).size());
  }

  @Test
  public void testEventsFromEasNull() {
    QosSubscriptionBean subBean = getSubBean();
    subBean.setDetailedSubInfo("{}");
    Assert.assertEquals(0, notifyService.handleNotifyEvents(subBean, getNotifyData()).size());
  }

  @Test
  public void testEventsFromEasEmpty() throws JsonProcessingException {
    QosSubscriptionBean subBean = getSubBean();
    SessionWithQoS qos = new SessionWithQoS();
    qos.setEvents(new ArrayList<>());
    subBean.setDetailedSubInfo(objectMapper.writeValueAsString(qos));
    Assert.assertEquals(0, notifyService.handleNotifyEvents(subBean, getNotifyData()).size());
  }

  @Test
  public void testSameEvents() throws JsonProcessingException {
    QosSubscriptionBean subBean = getSubBean();
    SessionWithQoS qos = new SessionWithQoS();
    DetailedSubInfo info = new DetailedSubInfo();
    info.setSessionWithQoS(qos);
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(QOS_NOT_GUARANTEED, QOS_GUARANTEED);
    qos.setEvents(events);
    subBean.setDetailedSubInfo(objectMapper.writeValueAsString(info));
    List<UserPlaneEventReport> needReportEvents = notifyService.handleNotifyEvents(subBean, getNotifyData());
    Assert.assertEquals(2, needReportEvents.size());
    Set<UserPlaneEvent> set = Sets.newHashSet(events);
    for (UserPlaneEventReport eventReport : needReportEvents) {
      Assert.assertTrue(set.contains(eventReport.getEvent()));
    }
  }

  @Test
  public void testDifferentEvents1() throws JsonProcessingException {
    QosSubscriptionBean subBean = getSubBean();
    SessionWithQoS qos = new SessionWithQoS();
    DetailedSubInfo info = new DetailedSubInfo();
    info.setSessionWithQoS(qos);
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(QOS_NOT_GUARANTEED, FAILED_RESOURCES_ALLOCATION);
    qos.setEvents(events);
    subBean.setDetailedSubInfo(objectMapper.writeValueAsString(info));
    List<UserPlaneEventReport> needReportEvents = notifyService.handleNotifyEvents(subBean, getNotifyData());
    Assert.assertEquals(1, needReportEvents.size());
    Assert.assertSame(QOS_NOT_GUARANTEED, needReportEvents.get(0).getEvent());
  }

  @Test
  public void testDifferentEvents2() throws JsonProcessingException {
    QosSubscriptionBean subBean = getSubBean();
    SessionWithQoS qos = new SessionWithQoS();
    DetailedSubInfo info = new DetailedSubInfo();
    info.setSessionWithQoS(qos);
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(QOS_NOT_GUARANTEED, QOS_GUARANTEED, FAILED_RESOURCES_ALLOCATION);
    qos.setEvents(events);
    subBean.setDetailedSubInfo(objectMapper.writeValueAsString(info));
    List<UserPlaneEventReport> needReportEvents = notifyService.handleNotifyEvents(subBean, getNotifyData());
    Assert.assertEquals(2, needReportEvents.size());
    Set<UserPlaneEvent> set = Sets.newHashSet(events);
    for (UserPlaneEventReport eventReport : needReportEvents) {
      Assert.assertTrue(set.contains(eventReport.getEvent()));
    }
  }

  @Test
  public void testDifferentEvents3() throws JsonProcessingException {
    QosSubscriptionBean subBean = getSubBean();
    SessionWithQoS qos = new SessionWithQoS();
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(SESSION_TERMINATION, FAILED_RESOURCES_ALLOCATION);
    qos.setEvents(events);
    subBean.setDetailedSubInfo(objectMapper.writeValueAsString(qos));
    List<UserPlaneEventReport> needReportEvents = notifyService.handleNotifyEvents(subBean, getNotifyData());
    Assert.assertEquals(0, needReportEvents.size());
  }

  @Test
  public void testNotify() throws JsonProcessingException, InterruptedException {
    NefQosUserPlaneNotificationData notifyData = getNotifyData();
    QosSubscriptionBean subBean = getSubBean();
    SessionWithQoS qos = new SessionWithQoS();
    DetailedSubInfo info = new DetailedSubInfo();
    info.setSessionWithQoS(qos);
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(SESSION_TERMINATION, QOS_GUARANTEED, QOS_NOT_GUARANTEED);
    qos.setEvents(events);
    subBean.setDetailedSubInfo(objectMapper.writeValueAsString(info));
    Mockito.when(handler.notify(any(), any())).thenReturn(Mono.just(new ClientResponse<>()));
    StepVerifier.create(notifyService.notify(notifyData, subBean))
        .expectNext(true)
        .verifyComplete();
    TimeUnit.SECONDS.sleep(1);

    Mockito.verify(handler, Mockito.times(1)).notify(any(), any());
  }

  @Test
  public void testNotNotify() throws JsonProcessingException {
    NefQosUserPlaneNotificationData notifyData = getNotifyData();
    QosSubscriptionBean subBean = getSubBean();
    SessionWithQoS qos = new SessionWithQoS();
    ArrayList<UserPlaneEvent> events = Lists.newArrayList(SESSION_TERMINATION);
    qos.setEvents(events);
    subBean.setDetailedSubInfo(objectMapper.writeValueAsString(qos));

    StepVerifier.create(notifyService.notify(notifyData, subBean))
        .expectNext(true)
        .verifyComplete();
    Mockito.verify(handler, Mockito.never()).notify(any(), any());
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

  private QosSubscriptionBean getSubBean() {
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setBucketId(bucketId);
    bean.setEasId(easId);
    bean.setSubId(sessionId);
    return bean;
  }

}
