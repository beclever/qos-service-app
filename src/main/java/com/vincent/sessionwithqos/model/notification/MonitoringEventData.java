package com.vincent.sessionwithqos.model.notification;

import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReportOperation;
import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MonitoringEventData {

  /** Operation when ees qos receive nef monte notify:
   * Operation = 0: no operation need to do.
   * Operation = 1: receive pdn create connect but DB nefQosSubId absent
   *                need create Qos Subscription and update DB.
   * Operation = 2: receive pdn release connect
   *                need update DB to remove pdnInfo. */
  private MonitoringEventReportOperation operation;
  private AfSessionWithQoSSubscription subscription;
  private SessionWithQoS sessionWithQoS;

  @Anonymization(type = AnonymizationEnum.REMOVE)
  private String pdnConnInfo;

  public MonitoringEventData(MonitoringEventReportOperation operation) {
    this.operation = operation;
  }

}
