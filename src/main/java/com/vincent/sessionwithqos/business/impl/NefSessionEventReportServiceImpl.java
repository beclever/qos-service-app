package com.vincent.sessionwithqos.business.impl;

import static com.vincent.sessionwithqos.util.BucketIdUtil.getBucketId;

.ees.common.util.GsonUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.business.api.NefSessionEventReportService;
import com.vincent.sessionwithqos.business.impl.handler.NefSessionEventReportHandler;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.util.MDCHelper;
import com.vincent.sessionwithqos.model.DetailedSubInfo;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
.sessionwithqos.resource.dao.api.QosSubscriptionDao;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * @author etanrui
 */
@Slf4j
@Component
public class NefSessionEventReportServiceImpl implements NefSessionEventReportService {

  @Autowired
  private NefSessionEventReportHandler handler;
  @Autowired
  private QosSubscriptionDao qosSubscriptionDao;

  @Override
  public Mono<Boolean> sessionEventReport(
      NefQosUserPlaneNotificationData request, String easId, String sessionId) {
    int bucketId = getBucketId(sessionId);
    log.debug("Received nef event report for bucket id {}", bucketId);
    return qosSubscriptionDao.getByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId)
        .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
        .switchIfEmpty(buildNotFoundError())
        .flatMap(bean ->
            Mono.fromSupplier(() -> filterReportByFlowIds(request, bucketId))
              .flatMap(data -> handleSessionTerminationEvent(data, bean, bucketId))
              .flatMap(data -> handler.handleSessionEventReport(data, bean))
        );
  }

  protected Mono<NefQosUserPlaneNotificationData> handleSessionTerminationEvent(
      NefQosUserPlaneNotificationData notificationData,
      QosSubscriptionBean bean, int bucketId) {

    if (!notificationData.hasSessionTerminationEvent()) {
      return Mono.just(notificationData);
    }
    log.debug("Received a nef event report, event: SESSION_TERMINATION, bucketId: {}.", bucketId);
    DetailedSubInfo detailedSubInfo = GsonUtil
        .fromJson(bean.getDetailedSubInfo(), DetailedSubInfo.class);
    if (Op.empty(detailedSubInfo) || Op.empty(detailedSubInfo.getSessionWithQoS())) {
      return Mono.just(notificationData);
    }
    String ueId = detailedSubInfo.getSessionWithQoS().getUeId();
    if (Op.notEmpty(ueId)) {
      //for future session, remove nef QoS subId
      String subInfo = DetailedSubInfo.of(detailedSubInfo.getSessionWithQoS()).toString();
      return qosSubscriptionDao
          .updateSubscriptionInfo(bean.getEasId(), bucketId, bean.getSubId(), null,
              subInfo)
          .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
          .thenReturn(notificationData);
    } else {
      //for ongoing session, delete the ees QoS record
      return qosSubscriptionDao
          .deleteByEasIdAndBucketIdAndSubId(bean.getEasId(), bucketId, bean.getSubId())
          .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
          .thenReturn(notificationData);
    }
  }

  protected NefQosUserPlaneNotificationData filterReportByFlowIds(
      NefQosUserPlaneNotificationData notificationData, int bucketId) {
    List<UserPlaneEvent> invalidFlowIdEvents = new ArrayList<>();
    List<UserPlaneEventReport> allReports = notificationData.getEventReports();
    List<UserPlaneEventReport> validReports = Op.filter(allReports, report -> {
      if (report.withValidFlowIds()) {
        return true;
      }
      invalidFlowIdEvents.add(report.getEvent());
      return false;
    });

    if (Op.notEmpty(invalidFlowIdEvents)) {
      log.warn("Received nef {} events with unexpected flowIds for bucket id {}. "
          + "Ignore these events handling.", invalidFlowIdEvents, bucketId);
    }

    notificationData.setEventReports(validReports);
    return notificationData;
  }

  private Mono<QosSubscriptionBean> buildNotFoundError() {
    return Mono.defer(
        () -> {
          log.warn(ErrorMsgConstants.QOS_SUB_NOT_FOUND_404_DETAIL);
          return Mono.error(new BusinessException(CommonReasonCode.NOT_FOUND,
              ErrorMsgConstants.QOS_SUB_NOT_FOUND_404_DETAIL));
        });
  }

}
