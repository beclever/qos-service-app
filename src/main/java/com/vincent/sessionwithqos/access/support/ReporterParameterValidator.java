package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.INVALID_ACCUMULATED_USAGE;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.INVALID_APPLIED_QOS_REF;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.INVALID_EVENT;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.INVALID_EVENT_REPORTS;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.INVALID_FLOW_IDS;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.INVALID_QOS_MON_REPORTS;

.ees.common.api.model.InvalidParam;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReport;
import com.vincent.sessionwithqos.model.notification.AccumulatedUsage;
import com.vincent.sessionwithqos.model.notification.MonitoringNotification;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.QosMonitoringReport;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
import com.google.common.collect.Lists;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class ReporterParameterValidator {

  private static final String TRANSACTION = "transaction";
  private static final String EVENT_REPORTS = "eventReports";
  private static final String EVENT = "event";
  private static final String FLOW_IDS = "flowIds";
  private static final String APPLIED_QOS_REF = "appliedQosRef";
  private static final String ACCUMULATED_USAGE = "accumulatedUsage";
  private static final String QOS_MON_REPORTS = "qosMonReports";

  private static final String SUBSCRIPTION = "subscription";
  private static final String MONITORING_EVENT_REPORTS = "monitoringEventReports";
  private static final String MONTE_EVENT = "monitoringEventReport";


  public Mono<NefQosUserPlaneNotificationData> validate(
      NefQosUserPlaneNotificationData notificationData) {
    checkMandatoryParameters(notificationData);
    checkInvalidParameters(notificationData);
    return Mono.just(notificationData);
  }

  public Mono<MonitoringNotification> validateMonitoringNotificationData(
      MonitoringNotification notificationData) {
    checkMonitoringNotificationParameters(notificationData);
    return Mono.just(notificationData);
  }

  /**
   * Check mandatory parameter.
   * if find error, Throw an exception immediately
   *
   * @param data event report data
   */
  private void checkMandatoryParameters(NefQosUserPlaneNotificationData data) {

    nonNullCheck(
        StringUtils.isBlank(data.getTransaction()),
        TRANSACTION,
        ErrorMsgConstants.PARAM_MISSING_TRANSACTION);

    nonNullCheck(
        data.getEventReports() == null,
        EVENT_REPORTS,
        ErrorMsgConstants.PARAM_MISSING_EVENT_REPORTS);

    nonNullCheck(missingEvent(data.getEventReports()),
        EVENT,
        ErrorMsgConstants.PARAM_MISSING_EVENT);

  }

  /**
   * Check parameter format.
   *
   * @param data event report data
   */
  private void checkInvalidParameters(NefQosUserPlaneNotificationData data) {

    formatCheck(invalidEventReports(data.getEventReports()));

  }

  private void checkMonitoringNotificationParameters(MonitoringNotification data) {

    nonNullCheck(
        StringUtils.isBlank(data.getSubscription()),
        SUBSCRIPTION,
        ErrorMsgConstants.PARAM_MISSING_SUBSCRIPTION);

    nonNullCheck(
        data.getMonitoringEventReports() == null,
        MONITORING_EVENT_REPORTS,
        ErrorMsgConstants.PARAM_MISSING_MONTE_EVENT_REPORTS);

    nonNullCheck(missingMonitoringType(data.getMonitoringEventReports()),
        MONTE_EVENT,
        ErrorMsgConstants.PARAM_MISSING_MONTE_EVENT);

  }

  private boolean missingEvent(List<UserPlaneEventReport> eventReports) {
    return Op.any(eventReports, event -> event.getEvent() == null);
  }

  private boolean missingMonitoringType(List<MonitoringEventReport> eventReports) {
    return  Op.any(eventReports,  event -> event.getMonitoringType() == null);
  }

  private FormatCheckResult invalidEventReports(List<UserPlaneEventReport> eventReports) {
    if (eventReports != null && eventReports.isEmpty()) {
      return new FormatCheckResult(true, EVENT_REPORTS, INVALID_EVENT_REPORTS);
    }
    for (UserPlaneEventReport report : eventReports) {
      if (report.getEvent() == UserPlaneEvent.UNKNOWN) {
        return new FormatCheckResult(true, EVENT, INVALID_EVENT);
      }
      if (report.getFlowIds() != null && report.getFlowIds().isEmpty()) {
        return new FormatCheckResult(true, FLOW_IDS, INVALID_FLOW_IDS);
      }
      if (invalidAppliedQosRef(report.getAppliedQosRef(), report.getEvent())) {
        return new FormatCheckResult(true, APPLIED_QOS_REF, INVALID_APPLIED_QOS_REF);
      }
      if (invalidAccumulatedUsage(report.getAccumulatedUsage())) {
        return new FormatCheckResult(true, ACCUMULATED_USAGE, INVALID_ACCUMULATED_USAGE);
      }
      if (invalidQosMonReports(report.getQosMonReports())) {
        return new FormatCheckResult(true, QOS_MON_REPORTS, INVALID_QOS_MON_REPORTS);
      }
    }
    return new FormatCheckResult(false, null, null);
  }

  private boolean invalidAppliedQosRef(String appliedQosRef, UserPlaneEvent event) {
    return StringUtils.isNotBlank(appliedQosRef)
        && event != UserPlaneEvent.QOS_NOT_GUARANTEED
        && event != UserPlaneEvent.SUCCESSFUL_RESOURCES_ALLOCATION;
  }

  private boolean invalidQosMonReports(List<QosMonitoringReport> reports) {
    if (reports == null) {
      return false;
    }
    // not allow empty list
    return Op.empty(reports) || Op.any(reports, this::isInvalidReport);
  }

  private boolean isInvalidReport(QosMonitoringReport report) {
    return isInvalidDelay(report.getDlDelays())
        || isInvalidDelay(report.getRtDelays())
        || isInvalidDelay(report.getUlDelays());
  }

  protected boolean isInvalidDelay(List<Long> delays) {
    return Op.empty(delays) || Op.any(delays, delay -> delay != null && delay < 0);
  }

  private boolean invalidAccumulatedUsage(AccumulatedUsage usage) {
    return usage != null
        && ((usage.getTotalVolume() != null && usage.getTotalVolume() < 0)
        || (usage.getDownlinkVolume() != null && usage.getDownlinkVolume() < 0)
        || (usage.getUplinkVolume() != null && usage.getUplinkVolume() < 0));
  }

  private void nonNullCheck(boolean checkResult, String param, String reason) {
    if (checkResult) {
      log.error("Required param needed: {}", param);
      throw new BusinessException(
          reason,
          BusinessReasonCode.MANDATORY_IE_MISSING,
          Lists.newArrayList(new InvalidParam(param, reason)));
    }
  }

  private void formatCheck(FormatCheckResult result) {
    String param = result.getParam();
    String reason = result.getReason();
    if (result.isCheckResult()) {
      log.error("formatCheck error, param: {}, reason: {}", param, reason);
      List<InvalidParam> invalidParams = List.of(new InvalidParam(param, reason));
      if (EVENT_REPORTS.equals(param) || EVENT.equals(param)) {
        throw new BusinessException(
                ErrorMsgConstants.MANDATORY_IE_INCORRECT,
                BusinessReasonCode.MANDATORY_IE_INCORRECT,
            invalidParams);
      } else {
        throw new BusinessException(
                ErrorMsgConstants.OPTIONAL_IE_INCORRECT,
                BusinessReasonCode.OPTIONAL_IE_INCORRECT,
            invalidParams);
      }
    }
  }


  static class FormatCheckResult {
    private boolean checkResult;
    private String param;
    private String reason;

    public FormatCheckResult(boolean checkResult, String param, String reason) {
      this.checkResult = checkResult;
      this.param = param;
      this.reason = reason;
    }

    public boolean isCheckResult() {
      return checkResult;
    }

    public String getParam() {
      return param;
    }


    public String getReason() {
      return reason;
    }

  }
}
