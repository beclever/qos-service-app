package com.vincent.sessionwithqos.model;

import com.vincent.nef.pseudonymize.api.Anonymization;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import java.util.List;
import lombok.Data;

@Data
public class AccessConfigResult {

  @Anonymization(type = AnonymizationEnum.REMOVE)
  private List<String> externalIds;

  @Anonymization(type = AnonymizationEnum.REMOVE)
  private List<String> msisdns;

  private ResultReason resultReason;

}
