
package com.vincent.sessionwithqos.model;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

/**
 * Possible values are
 * - SESSION_TERMINATION: Indicates that Rx session is terminated.
 * - RELEASE_OF_BEARER: Indicates a release of a bearer.
 * - FAILED_RESOURCES_ALLOCATION: Indicates the resource allocation is failed.
 * - QOS_GUARANTEED: The QoS targets of one or more SDFs are guaranteed again.
 * - QOS_NOT_GUARANTEED: The QoS targets of one or more SDFs are not being guaranteed.
 * - QOS_MONITORING: Indicates a QoS monitoring event.
 * - SUCCESSFUL_RESOURCES_ALLOCATION: Indicates the resource allocation is successful.
 */
public enum UserPlaneEvent {
  SESSION_TERMINATION,
  RELEASE_OF_BEARER,
  FAILED_RESOURCES_ALLOCATION,
  QOS_GUARANTEED,
  QOS_NOT_GUARANTEED,
  QOS_MONITORING,
  SUCCESSFUL_RESOURCES_ALLOCATION,
  @JsonEnumDefaultValue
  UNKNOWN;
  UserPlaneEvent() {
  }

  public static UserPlaneEvent fromName(String name) {
    try {
      return valueOf(name);
    } catch (IllegalArgumentException exception) {
      return UNKNOWN;
    }
  }

}
