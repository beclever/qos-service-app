
package com.vincent.sessionwithqos.oam.pm.label;

import com.vincent.sessionwithqos.common.support.model.ClientRequest;

public enum Operation {
  POST,
  PATCH,
  DELETE,
  GET;

  public static Operation of(ClientRequest<?> clientRequest) {
    if (clientRequest == null || clientRequest.getHttpMethod() == null) {
      return null;
    }
    return Operation.valueOf(clientRequest.getHttpMethod().name());
  }
}
