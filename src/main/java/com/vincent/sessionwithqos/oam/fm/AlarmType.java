
package com.vincent.sessionwithqos.oam.fm;

import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.constants.Constants;

public enum AlarmType {
  DB_CONN_ERROR(
      CmConfiguration.getServiceName(),
      "eesDbConnectionFailure",
      Constants.ALARM_TYPE_MAJOR,
      "EES " + CmConfiguration.getServiceName() + " failed to connect or query DB",
      "/"
          + Constants.ALARM_TYPE_RESOURCE
          + CmConfiguration.getServiceName()
          + "]"
          + "/remote[service-name=vincent-data-wide-column-database-cd]"),

  LICENSE_SERVICE_CONN_ERROR(
      CmConfiguration.getServiceName(),
      "eesLhConnectionFailure",
      Constants.ALARM_TYPE_MAJOR,
      "EES " + CmConfiguration.getServiceName() + " failed to connect to LH",
      "/"
          + Constants.ALARM_TYPE_RESOURCE
          + CmConfiguration.getServiceName()
          + "]"
          + "/remote[service-name=vincent-cces-license-handler]"),

  NEF_MONTE_CONNECTION_ERROR(
      CmConfiguration.getServiceName(),
      "eesNefConnectionFailure",
      Constants.ALARM_TYPE_MAJOR,
      "EES " + CmConfiguration.getServiceName() + " failed to connect to NEF",
      "/"
          + Constants.ALARM_TYPE_RESOURCE
          + CmConfiguration.getServiceName()
          + "]"
          + "/remote[service-name=Nnef-eventexposure][%s]"),

  NEF_QOS_CONNECTION_ERROR(
      CmConfiguration.getServiceName(),
      "eesNefConnectionFailure",
      Constants.ALARM_TYPE_MAJOR,
      "EES " + CmConfiguration.getServiceName() + " failed to connect to NEF",
      "/"
          + Constants.ALARM_TYPE_RESOURCE
          + CmConfiguration.getServiceName()
          + "]"
          + "/remote[service-name=Nnef-assessionwithqos][%s]"),

  AF_UNREACHABLE_ERROR(
      CmConfiguration.getServiceName(),
      "eesAfConnectionFailure",
      Constants.ALARM_TYPE_MAJOR,
      "EES " + CmConfiguration.getServiceName() + " failed to connect or report to AF",
      "/"
          + Constants.ALARM_TYPE_RESOURCE
          + CmConfiguration.getServiceName()
          + "]"
  );

  private String serviceName;
  private String faultName;
  private String severity;
  private String description;
  private String faultyResource;

  AlarmType(
      String serviceName,
      String faultName,
      String severity,
      String description,
      String faultyResource) {
    this.serviceName = serviceName;
    this.faultName = faultName;
    this.severity = severity;
    this.description = description;
    this.faultyResource = faultyResource;
  }

  public String getServiceName() {
    return serviceName;
  }

  public String getFaultName() {
    return faultName;
  }

  public String getSeverity() {
    return severity;
  }

  public String getDescription() {
    return description;
  }

  public String getFaultyResource() {
    return faultyResource;
  }
}
