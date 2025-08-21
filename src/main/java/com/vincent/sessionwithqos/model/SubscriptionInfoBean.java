package com.vincent.sessionwithqos.model;

.ees.common.util.GsonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubscriptionInfoBean {

  private String nefQosSubId;
  private String subId;
  private AfSessionWithQoSSubscription afSessionWithQosSubscription;
  private SessionWithQoS sessionWithQoS;

  @Override
  public String toString() {
    return GsonUtil.toString(this);
  }
}
