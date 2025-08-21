
package com.vincent.sessionwithqos.model;

import java.util.List;
import lombok.Data;

/**
 * Represents QoS monitoring information.
 */
@Data
public class QosMonitoringInformation {

  private List<RequestedQosMonitoringParameter> reqQosMonParams;
  private List<ReportingFrequency> repFreqs;
  /**
   * Unsigned Integer, i.e. only value 0 and integers above 0 are permissible.
   */
  private Integer repThreshDl;
  /**
   * Unsigned Integer, i.e. only value 0 and integers above 0 are permissible.
   */
  private Integer repThreshUl;
  /**
   * Unsigned Integer, i.e. only value 0 and integers above 0 are permissible.
   */
  private Integer repThreshRp;
  /**
   * indicating a time in seconds.
   */
  private Integer waitTime;
  /**
   * indicating a time in seconds.
   */
  private Integer repPeriod;
}
