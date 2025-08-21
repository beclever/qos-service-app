package com.vincent.sessionwithqos.client.sender;

import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.APIGW_FORWARD_ENABLE;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_GUARANTEED;
import static com.vincent.sessionwithqos.model.UserPlaneEvent.QOS_NOT_GUARANTEED;
import static com.vincent.nef.http.Utils.HTTP2_CONTENT_TYPE;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

.ees.common.util.lang.DataTypeUtils;
import com.vincent.sessionwithqos.client.EasNotifyEventClient;
import com.vincent.sessionwithqos.common.support.EasNotifyEventSender;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.ClientResponse;
import com.vincent.sessionwithqos.model.notification.AccumulatedUsage;
import com.vincent.sessionwithqos.model.notification.EasUserPlaneEventNotificationRequest;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.QosMonitoringReport;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import com.vincent.sessionwithqos.util.CmConfigurationBuilder;
import com.vincent.sessionwithqos.util.MockHttpServerBuilder;
import com.vincent.nef.http.HttpClientException;
import com.google.common.collect.Lists;
import io.vertx.core.http.HttpServer;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpHeaders;
import org.apache.http.HttpStatus;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.MediaType;
import reactor.test.StepVerifier;

@Slf4j
@RunWith(MockitoJUnitRunner.class)

public class EasNotifyEventClientTest {

  @InjectMocks
  private EasNotifyEventClient sender;

  @Mock
  private AlarmHelper alarmHelper;

  @Spy
  EasNotifyEventSender webClient = new EasNotifyEventSender();

  static final int EAS_PORT = 27441;
  static final String EAS_ADDR = "localhost";
  static final String EAS_URL = "http://" + EAS_ADDR + ":" + EAS_PORT;
  private static HttpServer httpServer;
  String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";

  boolean started = false;

  @Before
  public void setup() throws InterruptedException {
    //not go proxy mode.
    CmConfigurationBuilder.update(APIGW_FORWARD_ENABLE, "" + false);

    if (!started) {
      httpServer = MockHttpServerBuilder.startMockHttpServer(EAS_PORT, req -> {
        final int status = DataTypeUtils.toInt(req.getHeader("code"), -1);
        if (status <= 0) {
          throw new RuntimeException("");
        }

        req.response()
            .setStatusCode(status)
            .putHeader(HTTP2_CONTENT_TYPE, "application/json")
            .end();
      });
    }
  }

  @AfterClass
  public static void shutdown() {
    if (httpServer != null) {
      httpServer.close();
    }
    CmConfigurationBuilder.update(APIGW_FORWARD_ENABLE, "" + true);
  }

  @Test
  public void sendSessionEventNotifyRequestReturnOkStatus() {
    EasUserPlaneEventNotificationRequest notificationRequest = new EasUserPlaneEventNotificationRequest();
    notificationRequest.setSessionId(sessionId);
    notificationRequest.setEventReports(getNotifyData().getEventReports());
    ClientRequest<EasUserPlaneEventNotificationRequest> request = new ClientRequest<>();
    Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON.toString());
    headers.put("code", "" + HttpStatus.SC_NO_CONTENT);
    request.setHeaders(headers);
    request.setBody(notificationRequest);
    request.setUrl(EAS_URL);

    ClientResponse<String> clientResponse = sender.sendSessionEventNotifyRequest(request).block();
    Assert.assertEquals(HttpStatus.SC_NO_CONTENT, clientResponse.getHttpStatus().value());
    Assert.assertTrue(request.isEnableRedirect());
  }


  @Test
  public void sendSessionEventNotifyRequestReturn503Status() {
    EasUserPlaneEventNotificationRequest notificationRequest = new EasUserPlaneEventNotificationRequest();
    notificationRequest.setSessionId(sessionId);
    notificationRequest.setEventReports(getNotifyData().getEventReports());
    ClientRequest<EasUserPlaneEventNotificationRequest> clientRequest = new ClientRequest<>();
    Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON.toString());
    //use header to trigger different response
    headers.put("code", "" + HttpStatus.SC_SERVICE_UNAVAILABLE);
    clientRequest.setHeaders(headers);
    clientRequest.setBody(notificationRequest);
    clientRequest.setUrl(EAS_URL);

    StepVerifier.create(
        sender.sendSessionEventNotifyRequest(clientRequest))
        .expectNextMatches(r -> r.getHttpStatus().is5xxServerError())
        .verifyComplete();

  }

  @Test
  public void sendSessionEventNotifyRequestReturn503StatusWithAlarm()  {
    EasUserPlaneEventNotificationRequest notificationRequest = new EasUserPlaneEventNotificationRequest();
    notificationRequest.setSessionId(sessionId);
    notificationRequest.setEventReports(getNotifyData().getEventReports());
    ClientRequest<EasUserPlaneEventNotificationRequest> clientRequest = new ClientRequest<>();
    Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON.toString());
    //use header to trigger different response
    headers.put("code", "" + HttpStatus.SC_SERVICE_UNAVAILABLE);
    clientRequest.setHeaders(headers);
    clientRequest.setBody(notificationRequest);
    clientRequest.setUrl(EAS_URL);

    doNothing().when(alarmHelper).raiseAfUnreachableAlarm();

    sender.sendSessionEventNotifyRequest(clientRequest).block();

    Mockito.verify(alarmHelper, times(1)).raiseAfUnreachableAlarm();

  }

  @Test
  public void sendSessionEventNotifyRequestWithErrorAlarm()  {
    EasUserPlaneEventNotificationRequest notificationRequest = new EasUserPlaneEventNotificationRequest();
    notificationRequest.setSessionId(sessionId);
    notificationRequest.setEventReports(getNotifyData().getEventReports());

    ClientRequest<EasUserPlaneEventNotificationRequest> clientRequest = new ClientRequest<>();
    Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON.toString());

    clientRequest.setHeaders(headers);
    clientRequest.setBody(notificationRequest);
    clientRequest.setUrl(EAS_URL);


    sender.sendSessionEventNotifyRequest(clientRequest).doOnError(throwable -> {
      verify(alarmHelper, times(1)).raiseAfUnreachableAlarm();
    });

  }

  @Test
  public void sendSessionEventNotifyRequestWhenReadTimeout() {

    EasUserPlaneEventNotificationRequest notificationRequest = new EasUserPlaneEventNotificationRequest();
    notificationRequest.setSessionId(sessionId);
    notificationRequest.setEventReports(getNotifyData().getEventReports());
    ClientRequest<EasUserPlaneEventNotificationRequest> clientRequest = new ClientRequest<>();
    Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON.toString());
    clientRequest.setHeaders(headers);
    clientRequest.setBody(notificationRequest);
    clientRequest.setUrl(EAS_URL);
    StepVerifier.create(
        sender.sendSessionEventNotifyRequest(clientRequest))
        .expectErrorMatches(
            e -> {
              Assert.assertEquals(HttpClientException.class, e.getClass());
              Assert.assertTrue(e.getMessage().contains("ReadTimeoutException"));
              return true;
            });
  }

  @Test
  public void sendSessionEventNotifyRequestWhenConnectTimeout() {
    EasUserPlaneEventNotificationRequest notificationRequest = new EasUserPlaneEventNotificationRequest();
    notificationRequest.setSessionId(sessionId);
    notificationRequest.setEventReports(getNotifyData().getEventReports());
    ClientRequest<EasUserPlaneEventNotificationRequest> clientRequest = new ClientRequest<>();
    Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON.toString());
    clientRequest.setHeaders(headers);
    clientRequest.setBody(notificationRequest);
    clientRequest.setUrl(EAS_URL);
    StepVerifier.create(
        sender.sendSessionEventNotifyRequest(clientRequest))
        .expectErrorMatches(
            e -> {
              Assert.assertEquals(HttpClientException.class, e.getClass());
              Assert.assertTrue(e.getMessage().contains("Connection refused"));
              return true;
            });
  }


  private NefQosUserPlaneNotificationData getNotifyData() {
    NefQosUserPlaneNotificationData data = new NefQosUserPlaneNotificationData();
    // event1
    UserPlaneEventReport report1 = new UserPlaneEventReport();
    report1.setEvent(QOS_NOT_GUARANTEED);
    report1.setFlowIds(Lists.newArrayList(1, 2));
    report1.setAppliedQosRef("testAppliedQosRef1");
    AccumulatedUsage accumulatedUsage = new AccumulatedUsage();
    accumulatedUsage.setDuration(100L);
    accumulatedUsage.setTotalVolume(100L);
    report1.setAccumulatedUsage(accumulatedUsage);
    QosMonitoringReport monitoringReport = new QosMonitoringReport();
    monitoringReport.setDlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setUlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setRtDelays(Lists.newArrayList(10L, 10L));
    report1.setQosMonReports(Lists.newArrayList(monitoringReport));
    // event2
    UserPlaneEventReport report2 = new UserPlaneEventReport();
    report2.setEvent(QOS_GUARANTEED);
    report2.setFlowIds(Lists.newArrayList(0));
    // set
    data.setEventReports(Lists.newArrayList(report1, report2));
    data.setTransaction("https://ees-qos.com/" + sessionId);
    return data;
  }

  @Test
  public void sendSessionEventNotifyRequestReturn307Status() {
    EasUserPlaneEventNotificationRequest notificationRequest = new EasUserPlaneEventNotificationRequest();
    notificationRequest.setSessionId(sessionId);
    notificationRequest.setEventReports(getNotifyData().getEventReports());
    ClientRequest<EasUserPlaneEventNotificationRequest> request = new ClientRequest<>();
    Map<String, String> headers = new HashMap<>();
    headers.put(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON.toString());
    headers.put("code", "" + HttpStatus.SC_TEMPORARY_REDIRECT);
    request.setHeaders(headers);
    request.setBody(notificationRequest);
    request.setUrl(EAS_URL);

    ClientResponse<String> clientResponse = sender.sendSessionEventNotifyRequest(request).block();
    Assert.assertEquals(HttpStatus.SC_TEMPORARY_REDIRECT, clientResponse.getHttpStatus().value());
    Assert.assertFalse(request.isEnableRedirect());
  }
}
