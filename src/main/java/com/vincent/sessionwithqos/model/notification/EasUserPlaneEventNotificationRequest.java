package com.vincent.sessionwithqos.model.notification;


import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class EasUserPlaneEventNotificationRequest {
  /** string formatted according to IETF RFC 3986 identifying a referenced resource. */
  private String sessionId;
  /** Contains the reported event and applicable information. */
  private List<UserPlaneEventReport> eventReports;
}
