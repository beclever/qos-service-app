
package com.vincent.sessionwithqos.model;

.ees.common.util.GsonUtil;
import java.io.Serializable;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PdnConnInfo implements Serializable {

  private List<PdnConnInfoList> pdnConnInfoListList;

  @Override
  public String toString() {
    return GsonUtil.toString(this);
  }
}
