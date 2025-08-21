package com.vincent.sessionwithqos.model.notification;






.ees.common.util.lang.Op;
import java.util.List;
import lombok.Data;

@Data
public class NefQosUserPlaneNotificationData {
  /** string formatted according to IETF RFC 3986 identifying a referenced resource. */
  private String transaction;
  /** Contains the reported event and applicable information. */
  private List<UserPlaneEventReport> eventReports;

  public boolean hasSessionTerminationEvent() {
    return Op.any(this.getEventReports(),
        UserPlaneEventReport::isSessionTerminationEvent);
  }
}
