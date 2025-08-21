package com.vincent.sessionwithqos.model.notification;

import java.util.List;
import lombok.Data;

@Data
public class QosMonitoringReport {

  /** Uplink packet delay in units of milliseconds(Uinteger 64). */
  private List<Long> ulDelays;

  /** Downlink packet delay in units of milliseconds(Uinteger 64). */
  private List<Long> dlDelays;

  /** Round trip delay in units of milliseconds(Uinteger 64). */
  private List<Long> rtDelays;

}
