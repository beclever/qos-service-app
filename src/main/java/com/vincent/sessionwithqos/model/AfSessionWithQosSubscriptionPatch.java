
package com.vincent.sessionwithqos.model;

.ees.common.util.GsonUtil;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;
import lombok.Data;

@Data
public class AfSessionWithQosSubscriptionPatch {

  @JsonIgnore
  private transient String nefQosSubId;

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
  private UsageThreshold usageThreshold;
  private QosMonitoringInformation qosMonInfo;
  private List<String> events;


  @Override
  public String toString() {
    return GsonUtil.toString(this);
  }

}
