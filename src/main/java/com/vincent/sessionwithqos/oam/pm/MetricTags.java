
package com.vincent.sessionwithqos.oam.pm;


import com.vincent.sessionwithqos.oam.pm.label.Resource;

public class MetricTags {
  private String operation;
  private Resource resource;
  private Integer statusCode;
  private String detailedInfo;

  public String getOperation() {
    return operation;
  }

  public void setOperation(String operation) {
    this.operation = operation;
  }

  public Resource getResource() {
    return resource;
  }

  public void setResource(Resource resource) {
    this.resource = resource;
  }

  public Integer getStatusCode() {
    return statusCode;
  }

  public void setStatusCode(Integer statusCode) {
    this.statusCode = statusCode;
  }

  public String getDetailedInfo() {
    return detailedInfo;
  }

  public void setDetailedInfo(String detailedInfo) {
    this.detailedInfo = detailedInfo;
  }
}
