package com.vincent.sessionwithqos.common.support;

import com.vincent.sessionwithqos.common.support.model.ClientResponse;

public interface ResponseInterceptor {

  void onReceivedResponse(ClientResponse<?> clientResponse);
}
