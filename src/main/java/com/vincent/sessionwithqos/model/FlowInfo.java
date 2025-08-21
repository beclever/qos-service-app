
package com.vincent.sessionwithqos.model;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Describe the data flow which requires QoS.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class FlowInfo {

  /**
   * Indicates the IP flow.
   */
  private Integer flowId;
  /**
   * Indicates the packet filters of the IP flow. Refer to subclauseÂ 5.3.8 of 3GPPÂ TSÂ 29.214 for
   * encoding. It shall contain UL and/or DL IP flow description.
   */
  @Anonymization(type = AnonymizationEnum.REMOVE)
  private List<String> flowDescriptions;

}
