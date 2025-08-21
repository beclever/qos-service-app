
package com.vincent.sessionwithqos.model.monte;

import lombok.Data;

@Data
public class PlmnId {

  /** mandatory. */
  private String mcc;

  /** mandatory. */
  private String mnc;
}
