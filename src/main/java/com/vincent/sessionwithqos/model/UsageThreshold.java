
package com.vincent.sessionwithqos.model;

import lombok.Data;

@Data
public class UsageThreshold {

  public Long duration;
  public Long totalVolume;
  public Long downlinkVolume;
  public Long uplinkVolume;
}
