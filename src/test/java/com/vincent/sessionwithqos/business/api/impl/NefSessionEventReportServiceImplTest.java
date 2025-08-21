package com.vincent.sessionwithqos.business.api.impl;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.business.impl.NefSessionEventReportServiceImpl;
import com.vincent.sessionwithqos.business.impl.handler.NefSessionEventReportHandler;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.model.DetailedSubInfo;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.notification.AccumulatedUsage;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.QosMonitoringReport;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
.sessionwithqos.resource.dao.api.QosSubscriptionDao;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.BucketIdUtil;
import com.google.common.collect.Lists;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class NefSessionEventReportServiceImplTest {

  @InjectMocks
  NefSessionEventReportServiceImpl reportService;
  @Mock
  NefSessionEventReportHandler reportHandler;
  @Mock
  QosSubscriptionDao qoSSubscriptionDao;

  String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";
  String easId = "easId";
  int bucketId = BucketIdUtil.getBucketId(sessionId);

  @Test
  public void handleReportForOngoingSession() {
    initMock(false);
    StepVerifier.create(reportService.sessionEventReport(initNotifyData(true, 0), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
    verify(qoSSubscriptionDao, times(1))
        .deleteByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId);
    verify(qoSSubscriptionDao, times(0)).updateSubscriptionInfo(
        eq(easId), eq(bucketId), eq(sessionId), eq(null), any());
  }

  @Test
  public void handleReportForFutureSession() {
    initMock(true);
    StepVerifier.create(reportService.sessionEventReport(initNotifyData(true, 0), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
    verify(qoSSubscriptionDao, times(1)).updateSubscriptionInfo(
        eq(easId), eq(bucketId), eq(sessionId), eq(null), any());

    verify(qoSSubscriptionDao, times(0))
        .deleteByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId);
  }

  @Test
  public void handReportForNotExistSession() {
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId))
        .thenReturn(Mono.empty());
    StepVerifier.create(reportService.sessionEventReport(initNotifyData(false, 0), easId, sessionId))
        .expectErrorMatches(e -> {
          Assert.assertEquals(ErrorMsgConstants.QOS_SUB_NOT_FOUND_404_DETAIL, e.getMessage());
          return e instanceof BusinessException;
        }).verify();
  }

  @Test
  public void handleSessionTerminationEvent_withoutTermination() {
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId))
        .thenReturn(Mono.just(initSessionWithDetail(true)));
    when(reportHandler.handleSessionEventReport(any(), any()))
        .thenReturn(Mono.just(true));
    StepVerifier.create(reportService.sessionEventReport(initNotifyData(false, 0), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
    verify(qoSSubscriptionDao, times(0)).updateSubscriptionInfo(
        eq(easId), eq(bucketId), eq(sessionId), eq(null), any());
    verify(qoSSubscriptionDao, times(0))
        .deleteByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId);
  }

  @Test
  public void handleSessionTerminationEvent_verifyFlowId() {
    initMock(true);
    //flowIds is invalid
    StepVerifier.create(reportService.sessionEventReport(initNotifyData(true, 1), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
    verify(qoSSubscriptionDao, times(0)).updateSubscriptionInfo(
        eq(easId), eq(bucketId), eq(sessionId), eq(null), any());

    verify(qoSSubscriptionDao, times(0)).deleteByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId);

    //flowIds is null
    StepVerifier.create(reportService.sessionEventReport(initNotifyData(true, -1), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
    verify(qoSSubscriptionDao, times(1)).updateSubscriptionInfo(
        eq(easId), eq(bucketId), eq(sessionId), eq(null), any());

    verify(qoSSubscriptionDao, times(0))
        .deleteByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId);
  }
  @Test
  public void handleSessionTerminationEvent_SubDetailEmpty() {
    //DetailSubInfo is null
    QosSubscriptionBean bean = initSession();
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId))
        .thenReturn(Mono.just(bean));
    when(reportHandler.handleSessionEventReport(any(), any()))
        .thenReturn(Mono.just(true));

    StepVerifier.create(reportService.sessionEventReport(initNotifyData(true, 0), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
    verify(qoSSubscriptionDao, times(0)).updateSubscriptionInfo(
        eq(easId), eq(bucketId), eq(sessionId), eq(null), any());
    verify(qoSSubscriptionDao, times(0))
        .deleteByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId);
    //SessionWithQoS is null
    bean.setDetailedSubInfo(new DetailedSubInfo().toString());
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId))
        .thenReturn(Mono.just(bean));
    when(reportHandler.handleSessionEventReport(any(), any()))
        .thenReturn(Mono.just(true));
    StepVerifier.create(reportService.sessionEventReport(initNotifyData(true, 0), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
    verify(qoSSubscriptionDao, times(0)).updateSubscriptionInfo(
        eq(easId), eq(bucketId), eq(sessionId), eq(null), any());

    verify(qoSSubscriptionDao, times(0))
        .deleteByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId);
  }


  private void initMock(boolean futureSession) {
    QosSubscriptionBean bean = initSessionWithDetail(futureSession);

    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId))
        .thenReturn(Mono.just(bean));
    when(qoSSubscriptionDao.updateSubscriptionInfo(
        eq(easId), eq(bucketId), eq(sessionId), eq(null), eq(bean.getDetailedSubInfo())))
        .thenReturn(Mono.empty());

    when(qoSSubscriptionDao.deleteByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId))
        .thenReturn(Mono.just(true));
    when(reportHandler.handleSessionEventReport(any(), any()))
        .thenReturn(Mono.just(true));
  }

  private NefQosUserPlaneNotificationData initNotifyData(boolean withTerminationEvent, int flowId) {
    NefQosUserPlaneNotificationData data = new NefQosUserPlaneNotificationData();
    data.setTransaction("https://ees-qos.com/" + sessionId);
    data.setEventReports(Lists.newArrayList());
    // event1
    UserPlaneEventReport report1 = new UserPlaneEventReport();
    report1.setEvent(UserPlaneEvent.SESSION_TERMINATION);
    report1.setFlowIds(Lists.newArrayList(1, 2));
    report1.setAppliedQosRef("testAppliedQosRef1");
    // event2
    UserPlaneEventReport report2 = new UserPlaneEventReport();
    report2.setEvent(UserPlaneEvent.QOS_GUARANTEED);
    QosMonitoringReport monitoringReport = new QosMonitoringReport();
    monitoringReport.setDlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setUlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setRtDelays(Lists.newArrayList(10L, 10L));
    report2.setQosMonReports(Lists.newArrayList(monitoringReport));
    AccumulatedUsage accumulatedUsage = new AccumulatedUsage();
    accumulatedUsage.setDuration(100L);
    accumulatedUsage.setTotalVolume(100L);
    report2.setAccumulatedUsage(accumulatedUsage);
    if (flowId >= 0 ){
      report1.setFlowIds(Lists.newArrayList(flowId));
      report2.setFlowIds(Lists.newArrayList(flowId));
    } else {
      report1.setFlowIds(null);
      report2.setFlowIds(null);
    }
    if (withTerminationEvent) {
      data.getEventReports().add(report1);
    }
    data.getEventReports().add(report2);
    return data;
  }



  private QosSubscriptionBean initSession() {
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setBucketId(bucketId);
    bean.setEasId(easId);
    bean.setSubId(sessionId);
    bean.setNefMonteSubId("nefMonteId");
    bean.setNefQosSubId("nefQosSubId");
    return bean;
  }

  private QosSubscriptionBean initSessionWithDetail(boolean futureSession) {
    QosSubscriptionBean bean = initSession();
    DetailedSubInfo detailedSubInfo = new DetailedSubInfo();
    SessionWithQoS sessionWithQoS = new SessionWithQoS();
    if (futureSession) {
      sessionWithQoS.setUeId("msisdn-32432432");
    } else {
      sessionWithQoS.setUeIpv4Addr("127.0.0.1");
    }
    detailedSubInfo.setSessionWithQoS(sessionWithQoS);
    bean.setDetailedSubInfo(detailedSubInfo.toString());
    return bean;
  }

}
