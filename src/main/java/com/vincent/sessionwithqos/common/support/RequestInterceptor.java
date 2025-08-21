package com.vincent.sessionwithqos.common.support;

import com.vincent.sessionwithqos.common.support.model.ClientRequest;

public interface RequestInterceptor {

  void onSentRequest(ClientRequest<?> clientRequest);

  void onError(ClientRequest<?> clientRequest, Throwable throwable);
}
