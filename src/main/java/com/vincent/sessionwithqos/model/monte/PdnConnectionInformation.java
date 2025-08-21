
package com.vincent.sessionwithqos.model.monte;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import java.io.Serializable;
import java.util.List;
import lombok.Data;

@Data
public class PdnConnectionInformation implements Serializable {

  /** mandatory. */
  private PdnConnectionStatus status;

  private String apn;

  private PdnType pdnType;

  private InterfaceIndication interfaceInd;

  @Anonymization(type = AnonymizationEnum.IPV4)
  private String ipv4Addr;

  /** minItems: 1. */
  @Anonymization(type = AnonymizationEnum.REMOVE)
  private List<String> ipv6Addrs;
}
