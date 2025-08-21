
package com.vincent.sessionwithqos.model;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SessionWithQosPatchContext {
  public static final String IP_FLOWS = "ipFlows";
  public static final String QOS_REFERENCE = "qosReference";
  public static final String ALT_QOS_REFERENCE = "altQosReference";
  public static final String EVENTS = "events";
  public static final String QOS_MON_INFO = "qosMonInfo";
  public static final String NOTIFICATION_DESTINATION = "notificationDestination";

  @Anonymization(type = AnonymizationEnum.REMOVE)
  private JsonNode request;
  private String subId;
  private String scId;
  private String spId;
  private String appId;
}
