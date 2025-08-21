
package com.vincent.sessionwithqos.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SessionWithQosContext {

  private SessionWithQoS request;
  private String scId;
  private String spId;
  private String appId;
}
