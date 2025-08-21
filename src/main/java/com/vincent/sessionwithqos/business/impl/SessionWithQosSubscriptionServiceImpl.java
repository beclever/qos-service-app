
package com.vincent.sessionwithqos.business.impl;

import static com.vincent.sessionwithqos.common.constants.Constants.EES_QOS_SUPP_FEAT;
import static com.vincent.sessionwithqos.common.constants.Constants.SLASH;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.INSUFFICIENT_AUTH_INFO;
import static com.vincent.sessionwithqos.util.BucketIdUtil.getBucketId;

import com.datastax.oss.driver.api.core.uuid.Uuids;
.ees.common.api.model.InvalidParam;
.ees.common.util.GsonUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.access.support.QosSubscriptionValidator;
import com.vincent.sessionwithqos.business.api.SessionWithQosSubscriptionService;
import com.vincent.sessionwithqos.client.AfSessionWithQosClient;
import com.vincent.sessionwithqos.client.MonteClient;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.common.support.PdnConnectEventHelper;
import com.vincent.sessionwithqos.common.util.MDCHelper;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.DetailedSubInfo;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatch;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReport;
.sessionwithqos.resource.dao.api.QosSubscriptionDao;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.BeanConverter;
import com.vincent.sessionwithqos.util.JsonUtil;
import com.vincent.sessionwithqos.util.LogHelper;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import com.vincent.sep.common.api.compatibility.code.ReasonCode;
import com.google.gson.JsonParseException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Slf4j
@Component
public class SessionWithQosSubscriptionServiceImpl implements SessionWithQosSubscriptionService {
  private AfSessionWithQosClient qosClient;

  private QosSubscriptionDao qosSubscriptionDao;

  private MonteClient monteClient;

  private PdnConnectEventHelper pdnConnectEventHelper;

  @Autowired
  public void setQosClient(AfSessionWithQosClient qosClient) {
    this.qosClient = qosClient;
  }

  @Autowired
  public void setQosSubscriptionDao(QosSubscriptionDao qosSubscriptionDao) {
    this.qosSubscriptionDao = qosSubscriptionDao;
  }

  @Autowired
  public void setMonteClient(MonteClient monteClient) {
    this.monteClient = monteClient;
  }


  /**
   * Spring official suggest the constructor  and setter injection which is better to control
   * the dependencies and easy to test.
   *
   */
  @Autowired
  public void setPdnConnectEventHelper(PdnConnectEventHelper pdnConnectEventHelper) {
    this.pdnConnectEventHelper = pdnConnectEventHelper;
  }


  @Override
  public Mono<SessionWithQoS> createSessionWithQosSubscription(SessionWithQosContext context) {
    if (log.isDebugEnabled()) {
      log.debug("Create the SessionWithQoS, context: {}.", PdpHelper.protect(context));
    }
    SessionWithQoS session = context.getRequest();
    String subId = Uuids.timeBased().toString();
    return qosSubscriptionDao
        .save(BeanConverter.convertFromSessionWithQoS(context, subId))
        .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
        .flatMap(
            bean -> {
              if (StringUtils.isNotEmpty(session.getUeId())) {
                return subscribeNefMonte(context, bean, subId);
              } else {
                return subscribeNefQos(context, bean, subId);
              }
            })
        .map(result -> {
          updateResultInfo(subId, result);
          return result;
        });
  }

  protected Mono<SessionWithQoS> subscribeNefQos(
      SessionWithQosContext context, QosSubscriptionBean bean, String subId) {
    SessionWithQoS session = context.getRequest();
    return qosClient
        .subscribe(BeanConverter.convert2AfQosSubscription(session, subId))
        .flatMap(
            subscription ->
                qosSubscriptionDao
                    .updateSubscriptionInfo(
                        session.getEasId(),
                        bean.getBucketId(),
                        subId,
                        subscription.getSubId(),
                        BeanConverter.convert2DetailedSubInfo(context.getRequest(), subscription)
                            .toString())
                    .publishOn(Schedulers.parallel())
                    .doOnEach(MDCHelper::copyContextToMDCFromSignal)
                    .thenReturn(
                        BeanConverter.combine2SessionWithQoS(context.getRequest(), subscription)))
        .onErrorResume(
            throwable -> {
              LogHelper.error(log, throwable, "Fail to send AfSessionWithQoSSubscription");
              return qosSubscriptionDao
                  .deleteByEasIdAndBucketIdAndSubId(session.getEasId(), bean.getBucketId(), subId)
                  .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
                  .then(Mono.error(throwable));
            });
  }


  protected Mono<SessionWithQoS> subscribeNefMonte(
      SessionWithQosContext context, QosSubscriptionBean bean, String subId) {
    SessionWithQoS session = context.getRequest();
    return monteClient
        .subscribe(BeanConverter.buildMonteSubscription(context, subId))
        .flatMap(
            monteSubsResp -> {
              SessionWithQoS request = context.getRequest();
              DetailedSubInfo detailedSubInfo = new DetailedSubInfo();
              detailedSubInfo.setSessionWithQoS(request);
              String monteSubId = StringUtils.substringAfterLast(monteSubsResp.getSelf(), SLASH);
              MonitoringEventReport monteReport = monteSubsResp.getMonitoringEventReport();
              // Filter PDN connection events, and find the first valid create event. If found,
              // then return subscription request bean.
              AfSessionWithQoSSubscription nefQosReq =
                        pdnConnectEventHelper.filterAndGetAfSessionWithQosSubscription(
                                monteReport,
                                bean,
                                () -> BeanConverter.convert2AfQosSubscription(session, subId));
              if (nefQosReq == null) {
                return qosSubscriptionDao.updateSubscriptionInfo(session.getEasId(),
                        bean.getBucketId(),
                        subId,
                        monteSubId,
                        null,
                        null,
                        detailedSubInfo.toString())
                    .publishOn(Schedulers.parallel())
                    .doOnEach(MDCHelper::copyContextToMDCFromSignal)
                    .thenReturn(request);
              }
              return qosClient.subscribe(nefQosReq)
                  .flatMap(
                      subscription -> {
                        SessionWithQoS qosResp =
                            BeanConverter.combine2SessionWithQoS(request, subscription);
                        qosResp.setUeId(session.getUeId());
                        detailedSubInfo.setAfSessionWithQoSSubscription(subscription);
                        return qosSubscriptionDao
                            .updateSubscriptionInfo(
                                session.getEasId(),
                                bean.getBucketId(),
                                subId,
                                monteSubId,
                                null,
                                subscription.getSubId(),
                                detailedSubInfo.toString())
                            .publishOn(Schedulers.parallel())
                            .doOnEach(MDCHelper::copyContextToMDCFromSignal)
                            .thenReturn(qosResp);
                      })
                  .onErrorResume(throwable -> monteClient.deleteSubscribe(monteSubId)
                      .then(Mono.error(throwable)));
            })
        .onErrorResume(
            throwable -> {
              LogHelper.error(log, throwable,
                  "Fail to create future session with QoS subscription");
              return qosSubscriptionDao
                  .deleteByEasIdAndBucketIdAndSubId(session.getEasId(), bean.getBucketId(), subId)
                  .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
                  .then(Mono.error(throwable));
            });
  }

  @Override
  public Mono<SessionWithQoS> patchSessionWithQosSubscription(SessionWithQosPatchContext context) {
    if (log.isDebugEnabled()) {
      log.debug("Patch the subscription, context: {}.", PdpHelper.protect(context));
    }
    int bucketId = getBucketId(context.getSubId());
    return qosSubscriptionDao
                .getByEasIdAndBucketIdAndSubId(context.getAppId(), bucketId, context.getSubId())
                .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
                .switchIfEmpty(buildNotFoundError())
                .flatMap(entity -> validateIpFlows(entity, context))
                .filter(entity -> isOperateAuth(context.getScId(), context.getSpId(),
                        context.getAppId(), entity))
                .switchIfEmpty(buildAuthError())
                .map((BeanConverter::convert2SubInfoBean))
                .flatMap(subInfoBean -> {
                  final SessionWithQoS sessionWithQoS =
                      BeanConverter.combine2SessionWithQoS(
                          subInfoBean.getSessionWithQoS(),
                          context.getRequest());
                  subInfoBean.setSessionWithQoS(sessionWithQoS);
                  //future session
                  if (StringUtils.isEmpty(subInfoBean.getNefQosSubId())) {
                    return qosSubscriptionDao.patchSubscriptionInfo(context.getAppId(),
                            bucketId, context.getSubId(), null,
                            new DetailedSubInfo(null,
                                sessionWithQoS).toString(),
                            sessionWithQoS.getNotificationDestination())
                            .publishOn(Schedulers.parallel())
                            .doOnEach(MDCHelper::copyContextToMDCFromSignal)
                            .thenReturn(subInfoBean);
                  }
                  return qosClient.patchSubscribe(subInfoBean.getNefQosSubId(),
                      BeanConverter.convert2AfQosSubscriptionPatch(context.getRequest()))
                      .map(afQosSub -> {
                        subInfoBean.setAfSessionWithQosSubscription(afQosSub);
                        return subInfoBean;
                      })
                      .flatMap(subInfo ->
                        qosSubscriptionDao
                            .patchSubscriptionInfo(context.getAppId(),
                                bucketId, context.getSubId(),
                                subInfo.getNefQosSubId(),
                                new DetailedSubInfo(subInfo.getAfSessionWithQosSubscription(),
                                    sessionWithQoS).toString(),
                                sessionWithQoS.getNotificationDestination())
                            .publishOn(Schedulers.parallel())
                            .doOnEach(MDCHelper::copyContextToMDCFromSignal)
                            .thenReturn(subInfo));
                })
        .map(subInfo -> {
          SessionWithQoS result = BeanConverter.combine2SessionWithQoS(
              subInfo.getSessionWithQoS(), subInfo.getAfSessionWithQosSubscription());
          updateResultInfo(context.getSubId(), result);
          return result;
        });
  }

  @Override
  public Mono<SessionWithQoS> getSessionWithQosSubscription(String sessionId, String scId,
      String spId, String appId) {
    log.debug("Get the subscription, sessionId: {}, scId: {}, spId: {}, appId: {}.", sessionId,
        scId, spId, appId);
    return qosSubscriptionDao
        .getByEasIdAndBucketIdAndSubId(appId, getBucketId(sessionId), sessionId)
        .publishOn(Schedulers.parallel()).doOnEach(MDCHelper::copyContextToMDCFromSignal)
        .switchIfEmpty(buildNotFoundError())
        .filter(entity -> isOperateAuth(scId, spId, appId, entity))
        .switchIfEmpty(buildAuthError())
        .map(BeanConverter::convert2SessionWithQoS)
        .map(result -> {
          updateResultInfo(sessionId, result);
          return result;
        });
  }

  private static void updateResultInfo(String sessionId, SessionWithQoS result) {
    result.setSuppFeat(EES_QOS_SUPP_FEAT);
    result.setSelf(CmConfiguration.getSubscriptionSelfAddress(sessionId));
  }

  @Override
  public Mono<Void> deleteSessionWithQosSubscription(
      String sessionId, String scId, String spId, String appId) {
    return qosSubscriptionDao
        .getByEasIdAndBucketIdAndSubId(appId, getBucketId(sessionId), sessionId)
        .publishOn(Schedulers.parallel())
        .doOnEach(MDCHelper::copyContextToMDCFromSignal)
        .switchIfEmpty(buildNotFoundError())
        .filter(entity -> isOperateAuth(scId, spId, appId, entity))
        .switchIfEmpty(buildAuthError())
        .flatMap(this::deleteSubscribeOfNefMonte)
        .flatMap(this::deleteSubscribeOfNefQos)
        .flatMap(this::deleteSubscribeOfDb)
        .publishOn(Schedulers.parallel())
        .doOnEach(MDCHelper::copyContextToMDCFromSignal)
        .doOnError(
            throwable -> {
              String msg = Op.str("[BUSINESS] Fail to delete subscription, sessionId: {}, "
                  + "appId: {} .", sessionId, appId);
              LogHelper.error(log, throwable, msg);
            })
        .then();
  }

  private Mono<QosSubscriptionBean> validateIpFlows(QosSubscriptionBean bean,
      SessionWithQosPatchContext context) {
    boolean isFutureSession = isFutureSession(bean);
    SessionWithQosPatch patch = JsonUtil.toJavaObj(context.getRequest(), SessionWithQosPatch.class);
    log.debug("Validate the IpFlows, subId: {}, isFutureSession: {}.", bean.getSubId(),
        isFutureSession);

    List<InvalidParam> errors =
        QosSubscriptionValidator.validateIpFlows(patch.getIpFlows(), isFutureSession);
    if (Op.notEmpty(errors)) {
      return buildIpFlowsError(errors);
    }

    return Mono.just(bean);
  }

  public static boolean isFutureSession(QosSubscriptionBean bean) {
    try {
      DetailedSubInfo detailedSubInfoObj = GsonUtil.fromJson(bean.getDetailedSubInfo(),
          DetailedSubInfo.class);
      SessionWithQoS sessionWithQoS = detailedSubInfoObj.getSessionWithQoS();
      return sessionWithQoS != null && Op.notEmpty(sessionWithQoS.getUeId());
    } catch (JsonParseException exception) {
      log.warn("The format of DetailedSubInfo is invalid, error: {}.", exception.getMessage());
    }
    return false;
  }

  private Mono<QosSubscriptionBean> deleteSubscribeOfNefQos(QosSubscriptionBean bean) {
    if (StringUtils.isEmpty(bean.getNefQosSubId())) {
      return Mono.just(bean);
    }
    return qosClient.deleteSubscribe(bean.getNefQosSubId()).thenReturn(bean);
  }

  private Mono<QosSubscriptionBean> deleteSubscribeOfNefMonte(QosSubscriptionBean bean) {
    if (StringUtils.isEmpty(bean.getNefMonteSubId())) {
      return Mono.just(bean);
    }
    return monteClient.deleteSubscribe(bean.getNefMonteSubId()).thenReturn(bean);
  }

  private Mono<Boolean> deleteSubscribeOfDb(QosSubscriptionBean bean) {
    return qosSubscriptionDao.deleteByEasIdAndBucketIdAndSubId(
        bean.getEasId(), getBucketId(bean.getSubId()), bean.getSubId());
  }

  private boolean isOperateAuth(String scId, String spId, String appId, QosSubscriptionBean bean) {
    return scId.equals(bean.getScId())
        && appId.equals(bean.getEasId())
        && spId.equals(bean.getSpId());
  }

  private Mono<QosSubscriptionBean> buildNotFoundError() {
    return Mono.defer(() -> {
      log.warn(ErrorMsgConstants.SESSION_SUBSCRIPTION_FOUND_404_DETAIL);
      return Mono.error(
          new BusinessException(CommonReasonCode.NOT_FOUND,
              ErrorMsgConstants.SESSION_SUBSCRIPTION_FOUND_404_DETAIL));
    });
  }

  private Mono<QosSubscriptionBean> buildAuthError() {
    return Mono.defer(() -> {
      log.warn(INSUFFICIENT_AUTH_INFO);
      return Mono.error(
          new BusinessException(CommonReasonCode.AUTHORIZATION_FAILED, INSUFFICIENT_AUTH_INFO));
    });
  }

  private Mono<QosSubscriptionBean> buildIpFlowsError(List<InvalidParam> invalidParams) {
    return Mono.defer(() -> {
      log.error("Received request params invalid check: {}",
          PdpHelper.protect(AnonymizationEnum.REMOVE, GsonUtil.toString(invalidParams)));
      ReasonCode code = BusinessReasonCode.OPTIONAL_IE_INCORRECT;
      String errMsg = ErrorMsgConstants.OPTIONAL_IE_INCORRECT;
      return Mono.error(new BusinessException(errMsg, code, invalidParams));
    });
  }



}
