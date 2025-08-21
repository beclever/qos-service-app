package com.vincent.sessionwithqos.model.notification;

import lombok.Data;

@Data
public class AccumulatedUsage {
  private Long duration;
  private Long totalVolume;
  private Long downlinkVolume;
  private Long uplinkVolume;
}
