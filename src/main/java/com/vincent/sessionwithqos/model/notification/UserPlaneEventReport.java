package com.vincent.sessionwithqos.model.notification;

import static com.vincent.sessionwithqos.common.constants.Constants.DEFAULT_FLOW_ID;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.SESSION_TERMINATION;

.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserPlaneEventReport {
  public static final List<Integer> EXPECTED_FLOW_IDS = List.of(DEFAULT_FLOW_ID);

  private UserPlaneEvent event;
  private AccumulatedUsage accumulatedUsage;
  private List<Integer> flowIds;
  private String appliedQosRef;
  private List<QosMonitoringReport> qosMonReports;

  public boolean withValidFlowIds() {
    return Op.empty(flowIds) || Op.eq(flowIds, EXPECTED_FLOW_IDS);
  }

  @JsonIgnore
  public boolean isSessionTerminationEvent() {
    return Op.eq(event, SESSION_TERMINATION);
  }
}

