
package com.vincent.sessionwithqos.model;

.ees.common.util.GsonUtil;
import com.vincent.sessionwithqos.model.monte.PdnConnectionInformation;
import java.io.Serializable;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PdnConnInfoList implements Serializable {

  private List<PdnConnectionInformation> pdnConnectionInformation;

  @Override
  public String toString() {
    return GsonUtil.toString(this);
  }
}
