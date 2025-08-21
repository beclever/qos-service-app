package com.vincent.sessionwithqos.business.api.impl.handler;


import static org.mockito.ArgumentMatchers.any;

import com.vincent.sessionwithqos.business.api.AsyncNotifyEasService;
import com.vincent.sessionwithqos.business.impl.handler.NefSessionEventReportHandler;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class NefSessionEventReportHandlerTest {

  @InjectMocks
  NefSessionEventReportHandler reportHandler;

  @Mock
  AsyncNotifyEasService notifyEasHandler;

  @Test
  public void testHandleSessionEventReport() {
    Mockito.when(notifyEasHandler.notify(any(), any()))
        .thenReturn(Mono.just(true));
    StepVerifier.create(reportHandler.handleSessionEventReport(
        new NefQosUserPlaneNotificationData(),
        new QosSubscriptionBean()))
        .expectNext(true)
        .verifyComplete();
  }

}
