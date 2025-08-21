

package com.vincent.sessionwithqos.common.support;

import static com.vincent.sessionwithqos.model.monte.PdnConnectionStatus.CREATED;
import static com.vincent.sessionwithqos.model.monte.PdnConnectionStatus.RELEASED;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.access.support.DnnValidator;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReport;
import com.vincent.sessionwithqos.model.monte.MonitoringType;
import com.vincent.sessionwithqos.model.monte.PdnConnectionInformation;
import com.vincent.sessionwithqos.model.monte.PdnConnectionStatus;
import com.vincent.sessionwithqos.model.monte.PdnType;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class PdnConnectEventHelperTest {
  @Mock private DnnValidator dnnValidator;
  @InjectMocks private PdnConnectEventHelper eventHelper;

  @Before
  public void setUp() {
    when(dnnValidator.validateDnnInNotify(any(), any())).thenReturn(true);
  }

  @Test
  public void null_param_test() {
    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            (MonitoringEventReport) null, null, () -> null));
    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            new MonitoringEventReport(), null, null));
    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            new MonitoringEventReport(), null, () -> null));
    MonitoringEventReport monitoringEventReport = new MonitoringEventReport();
    monitoringEventReport.setPdnConnInfoList(new ArrayList<>());
    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            monitoringEventReport, null, () -> null));
    monitoringEventReport.setPdnConnInfoList(List.of(new PdnConnectionInformation()));
    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            monitoringEventReport, null, () -> null));
    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            (MonitoringEventReport) null, new QosSubscriptionBean(), () -> null));
    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            monitoringEventReport, new QosSubscriptionBean(), null));

    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            (List<MonitoringEventReport>) null, null, () -> null));
    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            new ArrayList<>(), null, () -> null));

    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            (List<MonitoringEventReport>) null, new QosSubscriptionBean(), () -> null));

    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            (List<MonitoringEventReport>) null, new QosSubscriptionBean(), null));

    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            new ArrayList<>(), new QosSubscriptionBean(), null));

    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            List.of(monitoringEventReport), new QosSubscriptionBean(), null));

    monitoringEventReport.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
    monitoringEventReport.setPdnConnInfoList(new ArrayList<>());
    Assert.assertNull(
        eventHelper.filterAndGetAfSessionWithQosSubscription(
            List.of(monitoringEventReport), new QosSubscriptionBean(), () -> null));
  }

  @Test
  public void validate_loop_count_test() {
    MonitoringEventReport m1 = new MonitoringEventReport();
    MonitoringEventReport m2 = new MonitoringEventReport();
    MonitoringEventReport m3 = new MonitoringEventReport();
    m1.setMonitoringType(MonitoringType.LOSS_OF_CONNECTIVITY);
    m2.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
    m3.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);

    m1.setPdnConnInfoList(List.of(buildPdn(RELEASED)));
    m2.setPdnConnInfoList(List.of(buildPdn(RELEASED), buildPdn(CREATED), buildPdn(RELEASED)));
    m3.setPdnConnInfoList(List.of(buildPdn("191.0.0.1"), buildPdn(CREATED)));

    // no PDN_CONNECTIVITY_STATUS event
    Assert.assertNull(getQoSSubscription(m1));
    Mockito.verify(dnnValidator, Mockito.never()).validateDnnInNotify(any(), any());

    // PDN_CONNECTIVITY_STATUS event, but empty pdnConnInfoList
    MonitoringEventReport m4 = new MonitoringEventReport();
    m4.setMonitoringType(MonitoringType.LOSS_OF_CONNECTIVITY);
    Assert.assertNull(getQoSSubscription(m4));

    Mockito.verify(dnnValidator, Mockito.never()).validateDnnInNotify(any(), any());

    Assert.assertNotNull(getQoSSubscription(m1, m2, m3));
    Mockito.verify(dnnValidator, Mockito.times(2)).validateDnnInNotify(any(), any());
  }



  @Test
  public void validate_dnn_test() {
    MonitoringEventReport m1 = new MonitoringEventReport();
    MonitoringEventReport m2 = new MonitoringEventReport();
    MonitoringEventReport m3 = new MonitoringEventReport();
    m1.setMonitoringType(MonitoringType.LOSS_OF_CONNECTIVITY);
    m2.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
    m3.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);

    m1.setPdnConnInfoList(List.of(buildPdn(RELEASED)));
    m2.setPdnConnInfoList(List.of(buildPdn(RELEASED), buildPdn(CREATED), buildPdn(RELEASED)));
    m3.setPdnConnInfoList(List.of(buildPdn("191.0.0.1"), buildPdn(CREATED)));

    when(dnnValidator.validateDnnInNotify(any(), any())).thenReturn(false);
    Assert.assertNull(getQoSSubscription(m1, m2, m3));
    // Here invoke DnnValidator.validateDnnInNofity() for 3 times. Because DNN validate always
    // return false, and
    // there are 3 create events.
    Mockito.verify(dnnValidator, Mockito.times(3)).validateDnnInNotify(any(), any());
  }



  @Test
  public void ue_ip_test() {
    MonitoringEventReport m1 = new MonitoringEventReport();
    m1.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
    m1.setPdnConnInfoList(List.of(buildPdn("191.0.0.1")));

    // normal ipv4
    AfSessionWithQoSSubscription sub = getQoSSubscription(m1);
    Assert.assertNotNull(sub);
    Assert.assertEquals("191.0.0.1", sub.getUeIpv4Addr());
    Assert.assertNull(sub.getUeIpv6Addr());

    // normal ipv6
    m1.setPdnConnInfoList(List.of(buildPdn(List.of("2001:1b70:8fd:1800::51", "2001:1b70:8fd:1800::53"))));
    sub =   getQoSSubscription(m1);
    Assert.assertNotNull(sub);
    Assert.assertEquals("2001:1b70:8fd:1800::51", sub.getUeIpv6Addr());
    Assert.assertNull(sub.getUeIpv4Addr());

    // normal ipv4v6

    m1.setPdnConnInfoList(new PdnBuilder()
            .pdnConnectionStatus(CREATED)
            .pdnType(PdnType.IPV4V6)
            .ipv6List(List.of("192.168.1.1", "2001:1b70:8fd:1800::53"))
            .buildList());
    sub =   getQoSSubscription(m1);

    Assert.assertNotNull(sub);
    Assert.assertEquals("2001:1b70:8fd:1800::53", sub.getUeIpv6Addr());
    Assert.assertNull(sub.getUeIpv4Addr());

    // normal ipv4v6 -> ipv6
    m1.setPdnConnInfoList(new PdnBuilder()
            .pdnConnectionStatus(CREATED)
            .pdnType(PdnType.IPV4V6)
            .ipv6List(List.of("2001:1b70:8fd:1800::51", "2001:1b70:8fd:1800::53"))
            .ipv4("192.168.1.1")
            .buildList());
    sub =   getQoSSubscription(m1);
    Assert.assertNotNull(sub);
    Assert.assertEquals("2001:1b70:8fd:1800::51", sub.getUeIpv6Addr());
    Assert.assertNull(sub.getUeIpv4Addr());

    // normal ipv4v6 -> ipv4

    m1.setPdnConnInfoList(new PdnBuilder()
            .pdnConnectionStatus(CREATED)
            .pdnType(PdnType.IPV4V6)
            .ipv6List(List.of("192.168.1.2", "192.168.1.3"))
            .ipv4("192.168.1.1")
            .buildList());
    sub = getQoSSubscription(m1);
    Assert.assertNotNull(sub);
    Assert.assertEquals("192.168.1.1", sub.getUeIpv4Addr());
    Assert.assertNull(sub.getUeIpv6Addr());

    // normal ipv4v6 -> ipv4
    m1.setPdnConnInfoList(new PdnBuilder()
            .pdnConnectionStatus(CREATED)
            .pdnType(PdnType.IPV4V6)
            .ipv6List(Collections.emptyList())
            .ipv4("192.168.1.1")
            .buildList());
    sub =  getQoSSubscription(m1);
    Assert.assertNotNull(sub);
    Assert.assertEquals("192.168.1.1", sub.getUeIpv4Addr());
    Assert.assertNull(sub.getUeIpv6Addr());

    // invalid ipv4v6 -> null

    m1.setPdnConnInfoList(new PdnBuilder()
            .pdnConnectionStatus(CREATED)
            .pdnType(PdnType.IPV4V6)
            .ipv6List(List.of("192.168.1.1"))
            .ipv4("2001:1b70:8fd:1800::51")
            .buildList());
    sub =  getQoSSubscription(m1);
    Assert.assertNull(sub);

    // invalid ipv4
    m1.setPdnConnInfoList(List.of(buildPdn("2001:1b70:8fd:1800::51")));
    sub =  getQoSSubscription(m1);
    Assert.assertNull(sub);

    // invalid ipv6
    m1.setPdnConnInfoList(new PdnBuilder()
            .pdnConnectionStatus(CREATED)
            .pdnType(PdnType.IPV6)
            .ipv4("192.168.1.1")
            .buildList());
    sub =  getQoSSubscription(m1);
    Assert.assertNull(sub);

    // invalid pdn type
    m1.setPdnConnInfoList(new PdnBuilder()
            .pdnConnectionStatus(CREATED)
            .pdnType(PdnType.ETHERNET)
            .ipv4("192.168.1.1")
            .buildList());
    sub =  getQoSSubscription(m1);
    Assert.assertNull(sub);
  }

  private AfSessionWithQoSSubscription getQoSSubscription(MonitoringEventReport m1) {
    return eventHelper.filterAndGetAfSessionWithQosSubscription(
        List.of(m1), new QosSubscriptionBean(), AfSessionWithQoSSubscription::new);
  }
  private AfSessionWithQoSSubscription getQoSSubscription(MonitoringEventReport ... reports) {
    return eventHelper.filterAndGetAfSessionWithQosSubscription(
        List.of(reports), new QosSubscriptionBean(), AfSessionWithQoSSubscription::new);
  }
  private static PdnConnectionInformation buildPdn(List<String> ipv6Addrs) {
    return new PdnBuilder()
        .pdnConnectionStatus(CREATED)
        .pdnType(PdnType.IPV6)
        .ipv6List(ipv6Addrs)
        .build();
  }
  private static PdnConnectionInformation buildPdn(String ipv4) {
    return new PdnBuilder()
        .pdnConnectionStatus(CREATED)
        .pdnType(PdnType.IPV4)
        .ipv4(ipv4)
        .build();
  }
  private static PdnConnectionInformation buildPdn(PdnConnectionStatus status) {
    return new PdnBuilder()
        .pdnConnectionStatus(status)
        .build();
  }
  static class PdnBuilder {
    private PdnConnectionInformation info;

    public PdnBuilder() {
      info = new PdnConnectionInformation();
    }

    public PdnBuilder pdnConnectionStatus(PdnConnectionStatus status) {
      info.setStatus(status);
      return this;
    }

    public PdnBuilder apn(String apn) {
      info.setApn(apn);
      return this;
    }

    public PdnBuilder pdnType(PdnType type) {
      info.setPdnType(type);
      return this;
    }

    public PdnBuilder ipv4(String ipv4) {
      info.setIpv4Addr(ipv4);
      return this;
    }

    public PdnBuilder ipv6List(List<String> ipv6Addrs) {
      info.setIpv6Addrs(ipv6Addrs);
      return this;
    }

    public PdnConnectionInformation build() {
      return this.info;
    }

    public List<PdnConnectionInformation> buildList() {
      return List.of(this.info);
    }
  }
}
