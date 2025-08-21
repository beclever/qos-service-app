
package com.vincent.sessionwithqos.model;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

/**
 * Indicates the requested QoS monitoring parameters to be measured.
 */
public enum RequestedQosMonitoringParameter {
  DOWNLINK,
  UPLINK,
  ROUND_TRIP,
  @JsonEnumDefaultValue
  UNKNOWN
}
