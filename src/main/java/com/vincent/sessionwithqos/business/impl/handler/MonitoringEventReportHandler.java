package com.vincent.sessionwithqos.business.impl.handler;

import static com.vincent.sessionwithqos.common.constants.Constants.NEF_QOS_SUPP_FEAT;
import static com.vincent.sessionwithqos.common.constants.Constants.SLASH;
import static com.vincent.sessionwithqos.model.monte.MonitoringEventReportOperation.OPERATION_CREATE;
import static com.vincent.sessionwithqos.model.monte.MonitoringEventReportOperation.OPERATION_NULL;

.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.client.AfSessionWithQosClient;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.support.PdnConnectEventHelper;
import com.vincent.sessionwithqos.common.util.MDCHelper;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.DetailedSubInfo;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.notification.MonitoringEventData;
import com.vincent.sessionwithqos.model.notification.MonitoringNotification;
.sessionwithqos.resource.dao.api.QosSubscriptionDao;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.BeanConverter;
import com.vincent.sessionwithqos.util.BucketIdUtil;
import com.vincent.sessionwithqos.util.JacksonUtil;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import com.google.common.annotations.VisibleForTesting;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Slf4j
@Component
public class MonitoringEventReportHandler {

  @Autowired
  private QosSubscriptionDao qosSubscriptionDao;
  @Autowired
  private AfSessionWithQosClient qosClient;

  private PdnConnectEventHelper pdnConnectEventHelper;

  @Autowired
  public void setPdnConnectEventHelper(PdnConnectEventHelper pdnConnectEventHelper) {
    this.pdnConnectEventHelper = pdnConnectEventHelper;
  }

  public Mono<Boolean> handleMonitoringEventReport(
          MonitoringNotification notificationData, String easId, String sessionId) {
    int bucketId = BucketIdUtil.getBucketId(sessionId);
    log.debug("Handle the received the nef event report, bucketId: {}.", bucketId);
    return qosSubscriptionDao.getByEasIdAndBucketIdAndSubId(easId, bucketId, sessionId)
            .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
            .switchIfEmpty(buildNotFoundError())
            .map(bean -> handleMonitoringNotify(bean, notificationData))
            .filter(data -> data.getOperation().equals(OPERATION_CREATE))
            .transformDeferredContextual(
                    (mono, context) -> mono.map(data -> {
                      qosClient.subscribe(data.getSubscription())
                              .flatMap(subscription ->
                                      qosSubscriptionDao.updateSubscriptionInfo(
                                          easId, bucketId, sessionId,
                                          subscription.getSubId(),
                                          BeanConverter.convert2DetailedSubInfo(
                                                  data.getSessionWithQoS(),
                                                  subscription).toString()))
                              .publishOn(Schedulers.parallel())
                              .doOnEach(MDCHelper::copyContextToMDCFromSignal)
                              .onErrorResume(
                                  throwable -> {
                                    logException("Fail to send to AfSessionWithQoSSubscription",
                                            throwable);
                                    return null;
                                  })
                              .contextWrite(context)
                              .subscribe();
                      return true;
                    })
            )
            .thenReturn(true);
  }

  private Mono<QosSubscriptionBean> buildNotFoundError() {
    return Mono.defer(
            () -> {
              log.warn(ErrorMsgConstants.QOS_SUB_NOT_FOUND_404_DETAIL);
              return Mono.error(new BusinessException(CommonReasonCode.NOT_FOUND,
                      ErrorMsgConstants.QOS_SUB_NOT_FOUND_404_DETAIL));
            });
  }

  private void logException(String message, Throwable throwable) {
    log.warn(message + ". {}", throwable.getMessage());
    log.debug(message, throwable);
  }

  @VisibleForTesting
  public MonitoringEventData handleMonitoringNotify(
      QosSubscriptionBean bean, MonitoringNotification notification) {

    MonitoringEventData monitoringEventData =
        new MonitoringEventData(OPERATION_NULL);

    if (Op.notEmpty(bean.getNefQosSubId())) {
      log.debug("The NefQosSubId is not absent in DB, abort creation of QoS subscription.");
      return monitoringEventData;
    }

    String monteSubId = StringUtils.substringAfterLast(notification.getSubscription(), SLASH);
    if (Op.empty(bean.getNefMonteSubId()) || Op.notEq(bean.getNefMonteSubId(), monteSubId)) {
      log.debug("The NefMonteSubId in request is invalid, abort creation of QoS subscription.");
      return monitoringEventData;
    }

    DetailedSubInfo subInfo = getDetailedSubInfo(bean);
    // Filter PDN connection events, and find the first valid create event. If found, then return
    // subscription request bean.
    AfSessionWithQoSSubscription sub = pdnConnectEventHelper
            .filterAndGetAfSessionWithQosSubscription(
               notification.getMonitoringEventReports(), bean,
                () -> getSubscriptionFromBean(subInfo, bean));

    return Objects.isNull(sub)
            ? monitoringEventData
            : createMonitoringEventData(monitoringEventData, subInfo, sub);
  }

  public DetailedSubInfo getDetailedSubInfo(QosSubscriptionBean bean) {
    try {
      return JacksonUtil.fromJson(bean.getDetailedSubInfo(), DetailedSubInfo.class);
    } catch (Exception e) {
      log.debug("Fail to parse DetailedSubInfo, abort creation of QoS subscription.", e);
      return null;
    }
  }

  @VisibleForTesting
  public AfSessionWithQoSSubscription getSubscriptionFromBean(
      DetailedSubInfo subInfo, QosSubscriptionBean bean) {
    if (subInfo == null || subInfo.getSessionWithQoS() == null) {
      log.debug("Fail to parse DetailedSubInfo, abort creation of QoS subscription.");
      return null;
    }
    SessionWithQoS sessionWithQoS = subInfo.getSessionWithQoS();
    return BeanConverter.convert2AfQosSubscription(sessionWithQoS, bean.getSubId());
  }

  private MonitoringEventData createMonitoringEventData(
      MonitoringEventData data,
      DetailedSubInfo subInfo,
      AfSessionWithQoSSubscription subscription) {
    subscription.setSupportedFeatures(NEF_QOS_SUPP_FEAT);
    data.setOperation(OPERATION_CREATE);
    data.setSubscription(subscription);
    data.setPdnConnInfo(null);
    if (subInfo == null || subInfo.getSessionWithQoS() == null) {
      data.setSessionWithQoS(null);
    } else {
      data.setSessionWithQoS(subInfo.getSessionWithQoS());
    }
    return data;
  }


}
