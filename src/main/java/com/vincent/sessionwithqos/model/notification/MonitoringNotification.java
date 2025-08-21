package com.vincent.sessionwithqos.model.notification;


import com.vincent.sessionwithqos.model.AccessConfigResult;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReport;
import java.util.List;
import lombok.Data;

@Data
public class MonitoringNotification {

  /** string formatted according to IETF RFC 3986 identifying a referenced resource. */
  private String subscription;

  /** Monitoring event reports. */
  private List<MonitoringEventReport> monitoringEventReports;

  /** Each element identifies a notification of grouping configuration result. */
  private List<AccessConfigResult> configResults;

  /** Indicates whether to request to cancel the corresponding monitoring subscription.
   * Set to false or omitted otherwise. */
  private boolean cancelInd;

  /** [vincent extension] Identifies the MTC Service Provider and/or MTC Application. */
  private String mtcProviderId;

  /** [vincent extension] Indicates whether the group configuration is done
   * for all individual group member UEs. not present means this is not group
   * configuration result notification. */
  private boolean groupConfigurationCompleted;

}
