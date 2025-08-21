
package com.vincent.sessionwithqos.model;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import java.util.List;
import lombok.Data;

/**
 * Represents a modification request of Individual Session with QoS Subscription.
 */
@Data
public class SessionWithQosPatch {

  /**
   * Contains the flow description for the Uplink and/or Downlink IP flows.
   */
  @Anonymization(type = AnonymizationEnum.REMOVE)
  private List<String> ipFlows;
  /**
   * Identifies a pre-defined QoS information.
   */
  private String qosReference;
  /**
   * Identifies an ordered list of pre-defined QoS information. The lower the index of the array for
   * a given entry, the higher the priority.
   */
  private List<String> altQosReference;
  /**
   * Indicates the events subscribed by the EAS.
   */
  private List<UserPlaneEvent> events;
  /**
   * Represents QoS monitoring information.
   */
  private QosMonitoringInformation qosMonInfo;
  /**
   * The body of POST message may include a list of associated events which the EAS subscribes, and
   * if the event list is included, a Notification Destination URI shall also be provided.
   */
  private String notificationDestination;

}
