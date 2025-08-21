
package com.vincent.sessionwithqos.model;


import static com.vincent.sessionwithqos.common.constants.Constants.AF_SESSION_WITH_QOS_SUB_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.SLASH;

.ees.common.util.GsonUtil;
import java.util.List;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

/**
 * AsSessionWithQoSSubscription.
 */
@Data
@Slf4j
public class AfSessionWithQoSSubscription {

  private String self;
  /**
   * ^[A-Fa-f0-9]*$ .
   */
  private String supportedFeatures;
  private String notificationDestination;
  private List<FlowInfo> flowInfo;
  private List<EthFlowDescription> ethFlowInfo;
  /**
   * Identifies a pre-defined QoS information.
   */
  private String qosReference;
  /**
   * Identifies an ordered list of pre-defined QoS information. The lower the index of the array for
   * a given entry, the higher the priority.
   */
  private List<String> altQoSReferences;

  @Anonymization(type = AnonymizationEnum.IPV4)
  private String ueIpv4Addr;

  @Anonymization(type = AnonymizationEnum.REMOVE)
  private String ipDomain;

  @Anonymization(type = AnonymizationEnum.IPV6)
  private String ueIpv6Addr;

  @Anonymization(type = AnonymizationEnum.MAC)
  private String macAddr;
  private UsageThreshold usageThreshold;
  private SponsorInformation sponsorInfo;
  private QosMonitoringInformation qosMonInfo;
  private String dnn;

  @Anonymization(type = AnonymizationEnum.REMOVE)
  private List<String> events;

  public String getSubId() {
    if (StringUtils.hasLength(self)) {
      try {
        return self.split(AF_SESSION_WITH_QOS_SUB_PATH + SLASH)[1];
      } catch (Exception e) {
        log.warn("The format of AfSessionWithQoSSubscription.self is wrong.");
      }
    }
    return null;
  }

  @Override
  public String toString() {
    return GsonUtil.toString(this);
  }
}
