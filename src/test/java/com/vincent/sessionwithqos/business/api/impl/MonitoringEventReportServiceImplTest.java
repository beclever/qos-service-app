package com.vincent.sessionwithqos.business.api.impl;


import static org.mockito.ArgumentMatchers.any;

import com.vincent.sessionwithqos.business.impl.MonitoringEventReportServiceImpl;
import com.vincent.sessionwithqos.business.impl.handler.MonitoringEventReportHandler;
import com.vincent.sessionwithqos.model.AccessConfigResult;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReport;
import com.vincent.sessionwithqos.model.monte.MonitoringType;
import com.vincent.sessionwithqos.model.notification.MonitoringNotification;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@RunWith(MockitoJUnitRunner.class)
public class MonitoringEventReportServiceImplTest {

  @InjectMocks
  private MonitoringEventReportServiceImpl service;
  @Mock
  MonitoringEventReportHandler handler;
  String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";
  String easId = "easId";


  @Test
  public void monitoringEventReport() {
    Mockito.when(handler.handleMonitoringEventReport(any(), any(), any()))
        .thenReturn(Mono.just(true));
    StepVerifier.create(service.monitoringEventReport(getMonitoringNotificationData(), easId, sessionId))
        .expectNext(true)
        .verifyComplete();
  }

  private MonitoringNotification getMonitoringNotificationData() {
    MonitoringNotification data = new MonitoringNotification();
    // event1
    MonitoringEventReport report1 = new MonitoringEventReport();
    report1.setMonitoringType(MonitoringType.LOSS_OF_CONNECTIVITY);

    // event2
    MonitoringEventReport report2 = new MonitoringEventReport();
    report2.setMonitoringType(MonitoringType.LOSS_OF_CONNECTIVITY);
    // set
    data.setSubscription("subscription0");
    data.setMonitoringEventReports(List.of(report1, report2));
    data.setConfigResults(List.of(new AccessConfigResult()));
    data.setMtcProviderId("mtcProviderId");
    data.setCancelInd(false);
    return data;
  }

}
