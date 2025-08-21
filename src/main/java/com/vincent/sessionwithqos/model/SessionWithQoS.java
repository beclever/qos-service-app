
package com.vincent.sessionwithqos.model;

import java.util.List;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import lombok.Data;

/**Represents an Individual Session with QoS Subscription.*/
@Data
public class SessionWithQoS {

  /**
   * string providing an URI formatted according to IETF RFC 3986.
   */
  private String self;
  /**
   * Identifier of an EAS.
   */
  private String easId;
  /**
   * String identifying a Ipv4 address formatted in the "dotted decimal" notation as defined in IETF
   * RFC 1166. The body of POST message shall include only one of the ueIpv4Addr, ueIpv6Addr or
   * ueId.
   */
  @Anonymization(type = AnonymizationEnum.IPV4)
  private String ueIpv4Addr;
  /**
   * String identifying a Ipv6 address formatted according to clause 4 in IETF RFC 5952. The mixed
   * Ipv4 Ipv6 notation according to clause 5 of IETF RFC 5952 shall not be used. The body of POST
   * message shall include only one of the ueIpv4Addr, ueIpv6Addr or ueId.
   */
  @Anonymization(type = AnonymizationEnum.IPV6)
  private String ueIpv6Addr;

  @Anonymization(type = AnonymizationEnum.REMOVE)
  private String ipDomain;
  /**
   * ^(msisdn-[0-9]{5,15}|extid-[^@]+@[^@]+|.+)$ The body of POST message shall include only one of
   * the ueIpv4Addr, ueIpv6Addr or ueId.
   */
  @Anonymization(type = AnonymizationEnum.REMOVE)
  private String ueId;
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
   * Represents a sponsor information.
   */
  private SponsorInformation sponsorInformation;
  /**
   * Represents QoS monitoring information.
   */
  private QosMonitoringInformation qosMonInfo;
  /**
   * The body of POST message may include a list of associated events which the EAS subscribes, and
   * if the event list is included, a Notification Destination URI shall also be provided.
   */
  private String notificationDestination;

  /**
   * String representing a Data Network as defined in clause 9A of 3GPP TS 23.003; it shall contain
   * either a DNN Network Identifier, or a full DNN with both the Network Identifier and Operator
   * Identifier, as specified in 3GPP TS 23.003 clause 9.1.1 and 9.1.2. It shall be coded as string
   * in which the labels are separated by dots (e.g. "Label1.Label2.Label3").
   */
  private String dnn;
  /**
   * Data Network Name.
   * A string used to indicate the features supported by an API that is used as defined in clause
   * 6.6 in 3GPP TS 29.500. The string shall contain a bitmask indicating supported features in
   * hexadecimal representation Each character in the string shall take a value of "0" to "9", "a"
   * to "f" or "A" to "F" and shall represent the support of 4 features as described in table
   * 5.2.2-3. The most significant character representing the highest-numbered features shall appear
   * first in the string, and the character representing features 1 to 4 shall appear last in the
   * string. The list of features and their numbering (starting with 1) are defined separately for
   * each API. If the string contains a lower number of characters than there are defined features
   * for an API, all features that would be represented by characters that are not present in the
   * string are not supported
   */
  private String suppFeat;

}
