
package com.vincent.sessionwithqos.common.model;

import com.vincent.ees.common.util.lang.Op;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Data;

/** Created by Stephen on 2022/6/23. */
@Data
@AllArgsConstructor
public class HttpError {

  private String errorCode;
  private Set<String> causes;

  public boolean withFailOverCause() {
    return Op.empty(getCauses()) || Op.has(getCauses(), "*");
  }
}
