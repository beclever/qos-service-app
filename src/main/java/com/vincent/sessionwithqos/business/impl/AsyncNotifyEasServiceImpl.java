package com.vincent.sessionwithqos.business.impl;

import com.datastax.oss.driver.shaded.guava.common.collect.Sets;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.business.api.AsyncNotifyEasService;
import com.vincent.sessionwithqos.business.impl.handler.AsyncNotifyEasHandler;
import com.vincent.sessionwithqos.business.scheduler.BusinessScheduler;
import com.vincent.sessionwithqos.common.util.MDCHelper;
import com.vincent.sessionwithqos.model.DetailedSubInfo;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.LogHelper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class AsyncNotifyEasServiceImpl implements AsyncNotifyEasService {

  /*
   * why not use the JsonUtils to handle this ?
   */
  private final ObjectMapper objectMapper =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
  @Autowired
  private AsyncNotifyEasHandler handler;

  @Override
  public Mono<Boolean> notify(NefQosUserPlaneNotificationData request, QosSubscriptionBean bean) {
    log.debug("Send notification to EAS, subId: {}.", bean.getSubId());
    List<UserPlaneEventReport> needReportEvents = handleNotifyEvents(bean, request);

    if (Op.empty(needReportEvents)) {
      return Mono.just(true);
    }

    return Mono.fromSupplier(() -> needReportEvents)
        .flatMap(events ->
            Mono.deferContextual(contextView -> {
              BusinessScheduler.NOTIFY_SCHEDULER.schedule(() ->
                  Mono.just(events)
                      .flatMap(e -> {
                        MDCHelper.copyContextToMDC(contextView);
                        return handler.notify(e, bean);
                      })
                      .contextWrite(contextView)
                      .subscribe());
              return Mono.just(true);
            }));
  }

  public List<UserPlaneEventReport> handleNotifyEvents(
      QosSubscriptionBean bean, NefQosUserPlaneNotificationData data) {
    String subId = bean.getSubId();
    String detailedSubInfo = bean.getDetailedSubInfo();
    if (detailedSubInfo == null) {
      log.debug("The detailedSubInfo for sub: {} is null, abort notification.", subId);
      return  Collections.emptyList();
    }

    SessionWithQoS sessionWithQoS = null;
    try {
      DetailedSubInfo subInfo = objectMapper.readValue(detailedSubInfo, DetailedSubInfo.class);
      sessionWithQoS = subInfo.getSessionWithQoS();
    } catch (JsonProcessingException e) {
      LogHelper.error(log, e, "Fail to parse the DetailedSubInfo.");
      return Collections.emptyList();
    }

    if (sessionWithQoS == null) {
      log.debug("The sessionWithQoS for sub: {} is null, abort notification.", subId);
      return Collections.emptyList();
    }

    List<UserPlaneEvent> eventsFromEas = sessionWithQoS.getEvents();
    if (CollectionUtils.isEmpty(eventsFromEas)) {
      log.debug("No events were subscribed for sub: {} by EAS , abort notification.", subId);
      return Collections.emptyList();
    }

    List<UserPlaneEventReport> eventsFromNef = data.getEventReports();
    if (CollectionUtils.isEmpty(eventsFromNef)) {
      log.debug("No events in nef report for sub: {}, abort notification.", subId);
      return Collections.emptyList();
    }

    // check which kinds of event were subscribed, and if not subscribe this event, remove it
    Set<UserPlaneEvent> set = Sets.newHashSet(eventsFromEas);
    eventsFromNef.removeIf(report -> !set.contains(report.getEvent()));
    log.debug("These events < {} > will be notified.", eventsFromNef);
    return eventsFromNef;
  }
}
