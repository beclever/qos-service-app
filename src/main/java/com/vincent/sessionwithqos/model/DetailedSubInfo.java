
package com.vincent.sessionwithqos.model;

.ees.common.util.GsonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DetailedSubInfo {

  private AfSessionWithQoSSubscription afSessionWithQoSSubscription; //NOSONAR
  private SessionWithQoS sessionWithQoS;

  public static DetailedSubInfo of(SessionWithQoS sessionWithQoS) {
    return new DetailedSubInfo(null, sessionWithQoS);
  }

  @Override
  public String toString() {
    return GsonUtil.toString(this);
  }
}
