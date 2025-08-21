

package com.vincent.sessionwithqos.common.support;

import static com.vincent.sessionwithqos.model.monte.MonitoringType.PDN_CONNECTIVITY_STATUS;

.ees.common.util.IpAddressUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.access.support.DnnValidator;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReport;
import com.vincent.sessionwithqos.model.monte.PdnConnectionInformation;
import com.vincent.sessionwithqos.model.monte.PdnConnectionStatus;
import com.vincent.sessionwithqos.model.monte.PdnType;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import com.google.common.annotations.VisibleForTesting;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.ObjectUtils;

@Slf4j
@Component
public class PdnConnectEventHelper {

  @Autowired private DnnValidator dnnValidator;

  public AfSessionWithQoSSubscription filterAndGetAfSessionWithQosSubscription(
      List<MonitoringEventReport> eventReports,
      QosSubscriptionBean bean,
      Supplier<AfSessionWithQoSSubscription> subscribeReqSupplier) {

    if (Objects.isNull(subscribeReqSupplier)
        || Objects.isNull(bean)
        || CollectionUtils.isEmpty(eventReports)) {
      log.debug("null parameter to get subscription request, abort create qos subscription");
      return null;
    }

    return doFilterAndGet(eventReports, bean, subscribeReqSupplier);
  }

  public AfSessionWithQoSSubscription filterAndGetAfSessionWithQosSubscription(
      MonitoringEventReport report,
      QosSubscriptionBean bean,
      Supplier<AfSessionWithQoSSubscription> subscribeReqSupplier) {

    if (Objects.isNull(report) || Op.empty(report.getPdnConnInfoList())) {
      log.debug("No valid pdn connection info in the report, abort creation of QoS subscription.");
      return null;
    }

    if (Objects.isNull(subscribeReqSupplier) || Objects.isNull(bean)) {
      log.debug("Invalid QosSubscriptionBean in request, abort creation of QoS subscription.");
      return null;
    }

    List<MonitoringEventReport> reports = new ArrayList<>();
    reports.add(report);
    return doFilterAndGet(reports, bean, subscribeReqSupplier);
  }

  private AfSessionWithQoSSubscription doFilterAndGet(
      List<MonitoringEventReport> eventReports,
      QosSubscriptionBean bean,
      Supplier<AfSessionWithQoSSubscription> subscribeReqSupplier) {

    if (log.isDebugEnabled()) { //NOSONAR
      log.debug("Try to filter PDN session events: {}.", PdpHelper.protect(eventReports));
    }

    AfSessionWithQoSSubscription qosSubscription = subscribeReqSupplier.get();
    if (Objects.isNull(qosSubscription)) {
      log.debug("Fail to convert AfSessionWithQoSSubscription, abort creation of QoS subscription");
      return null;
    }

    Optional<PdnConnectionInformation> optionalPdnConnInfo =
        eventReports.stream()
            .filter(eventReport -> eventReport.getMonitoringType() == PDN_CONNECTIVITY_STATUS)
            .filter(eventReport -> Op.notEmpty(eventReport.getPdnConnInfoList()))
            .flatMap(eventReport -> eventReport.getPdnConnInfoList().stream())
            .filter(pdnConnInfo -> PdnConnectionStatus.CREATED.equals(pdnConnInfo.getStatus()))
            .filter(pdnConnInfo -> dnnValidator.validateDnnInNotify(pdnConnInfo.getApn(), bean))
            .filter(pdnConnInfo -> fillUeIpAddr(qosSubscription, pdnConnInfo))
            .findFirst();

    return optionalPdnConnInfo.isPresent() ? qosSubscription : null;
  }

  private boolean fillUeIpAddr(
      AfSessionWithQoSSubscription qosSubReq, PdnConnectionInformation pdnCon) {
    if (isPdnTypeIpv6(pdnCon.getPdnType()) && !ObjectUtils.isEmpty(pdnCon.getIpv6Addrs())) {
      for (String ueIpv6Addr : pdnCon.getIpv6Addrs()) {
        if (IpAddressUtil.isIpv6WithRfc5952(ueIpv6Addr)) {
          qosSubReq.setUeIpv6Addr(ueIpv6Addr);
          return true;
        }
      }
    }
    if (isPdnTypeIpv4(pdnCon.getPdnType()) && IpAddressUtil.isIpv4(pdnCon.getIpv4Addr())) {
      qosSubReq.setUeIpv4Addr(pdnCon.getIpv4Addr());
      return true;
    }
    return false;
  }

  private boolean isPdnTypeIpv6(PdnType type) {
    return PdnType.IPV6.equals(type) || PdnType.IPV4V6.equals(type);
  }

  private boolean isPdnTypeIpv4(PdnType type) {
    return PdnType.IPV4.equals(type) || PdnType.IPV4V6.equals(type);
  }

  @VisibleForTesting
  public void setDnnValidator(DnnValidator dnnValidator) {
    this.dnnValidator = dnnValidator;
  }
}
