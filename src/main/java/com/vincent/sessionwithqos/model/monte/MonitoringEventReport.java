
package com.vincent.sessionwithqos.model.monte;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import java.util.List;
import lombok.Data;

@Data
public class MonitoringEventReport {

  @Anonymization(type = AnonymizationEnum.EXTID)
  private String externalId;

  /**
   * If "monitoringType" is "LOSS_OF_CONNECTIVITY", this parameter shall be included if available to
   * identify the reason why loss of connectivity is reported. The following values are defined: -
   * UE_DETACHED_MME (0) - UE_DETACHED_SGSN (1) - MAX_DETECTION_TIME_EXPIRED_MME (2) -
   * MAX_DETECTION_TIME_EXPIRED_SGSN (3) - UE_PURGED_MME (4) - UE_PURGED_SGSN (5) - DEREGISTERED
   * (6): applicable for AMF - MAX_DETECTION_TIME_EXPIRED (7): applicable for AMF - PURGED (8):
   * applicable for AMF
   */
  private Integer lossOfConnectReason;

  @Anonymization(type = AnonymizationEnum.MSISDN)
  private String msisdn;

  /** mandatory. */
  @Anonymization(type = AnonymizationEnum.REMOVE)
  private MonitoringType monitoringType;

  private PlmnId plmnId;

  /** Indicates the time of the event is detected or received. */
  private String eventTime;

  private List<PdnConnectionInformation> pdnConnInfoList;
}
