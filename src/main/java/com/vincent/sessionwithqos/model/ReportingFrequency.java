
package com.vincent.sessionwithqos.model;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

/**
 * Indicates the frequency for the reporting.
 */
public enum ReportingFrequency {
  EVENT_TRIGGERED,
  PERIODIC,
  SESSION_RELEASE,
  @JsonEnumDefaultValue
  UNKNOWN
}
