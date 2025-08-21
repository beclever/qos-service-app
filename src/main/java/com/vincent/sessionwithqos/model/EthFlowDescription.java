
package com.vincent.sessionwithqos.model;

import java.util.List;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import lombok.Data;


/**
 * Identifies Ethernet packet flows.
 */
@Data
public class EthFlowDescription {

  /**
   * ^([0-9a-fA-F]{2})((-[0-9a-fA-F]{2}){5})$ .
   */
  @Anonymization(type = AnonymizationEnum.MAC)
  public String destMacAddr;
  public String ethType;
  /**
   * Defines a packet filter of an IP flow.
   */
  public String fDesc;
  public FlowDirection fDir;
  /**
   * ^([0-9a-fA-F]{2})((-[0-9a-fA-F]{2}){5})$ .
   */
  @Anonymization(type = AnonymizationEnum.MAC)
  public String sourceMacAddr;
  /**
   * minItems: 1 maxItems: 2.
   */
  public List<String> vlanTags;
  /**
   * ^([0-9a-fA-F]{2})((-[0-9a-fA-F]{2}){5})$ .
   */
  @Anonymization(type = AnonymizationEnum.REMOVE)
  public String srcMacAddrEnd;
  /**
   * ^([0-9a-fA-F]{2})((-[0-9a-fA-F]{2}){5})$ .
   */
  @Anonymization(type = AnonymizationEnum.REMOVE)
  public String destMacAddrEnd;
}
