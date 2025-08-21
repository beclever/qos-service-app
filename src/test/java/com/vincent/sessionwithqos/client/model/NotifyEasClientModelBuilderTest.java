package com.vincent.sessionwithqos.client.model;

import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.ADMINISTRATIVE_STATE;
import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.APIGW_FORWARD_API;
import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.APIGW_FORWARD_ENABLE;
import static com.vincent.sessionwithqos.common.constants.Constants.TRACE_ID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

.ees.common.bl.model.AdminState;
import com.vincent.sessionwithqos.common.constants.Constants;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.common.support.model.NotifyEasClientModelBuilder;
import com.vincent.sessionwithqos.common.util.TraceIdUtils;
import com.vincent.sessionwithqos.common.util.TrafficProfileMockUtils;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.model.notification.AccumulatedUsage;
import com.vincent.sessionwithqos.model.notification.EasUserPlaneEventNotificationRequest;
import com.vincent.sessionwithqos.model.notification.NefQosUserPlaneNotificationData;
import com.vincent.sessionwithqos.model.notification.QosMonitoringReport;
import com.vincent.sessionwithqos.model.notification.UserPlaneEventReport;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.BucketIdUtil;
import com.vincent.sessionwithqos.util.CmConfigurationBuilder;
import com.google.common.collect.Lists;
import java.util.Map;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import se.vincent.nrg.ws.common.propertyprofile.PropertyProfileFactory;
import se.vincent.nrg.ws.common.propertyprofile.TrafficProfile;
import se.vincent.nrg.wsf.NotFoundException;


@RunWith(MockitoJUnitRunner.class)
public class NotifyEasClientModelBuilderTest {
  private PropertyProfileFactory propertyProfileFactory;
  String sessionId = "04d5ce29-dc21-4c85-82fc-01a2673d5564";
  String easId = "easId";
  String scId = "scId";
  String spId = "spId";
  int bucketId = BucketIdUtil.getBucketId(sessionId);

  @Before
  public void setupMock() {
    mockApiGwForwardApi("ees-sessionwithqos-NBI-callback");
    propertyProfileFactory = TrafficProfileMockUtils.getPropertyProfileFactory();
  }

  @Before
  public void setUp() throws NotFoundException {
    Mockito.reset(propertyProfileFactory);
    TrafficProfile trafficProfile = Mockito.mock(TrafficProfile.class);
    Mockito.when(trafficProfile.getProperty(anyString(), any())).thenReturn("sla");
    Mockito.when(propertyProfileFactory.createTrafficProfile(scId, spId, easId))
        .thenReturn(trafficProfile);
  }

  @Test
  public void testBuildClientRequest() {
    EasUserPlaneEventNotificationRequest notifyRequest = new EasUserPlaneEventNotificationRequest();

    String url = "http://af.example.com";
    MediaType mediaType = MediaType.APPLICATION_JSON;
    QosSubscriptionBean subscriptionBean = getSubBean();

    subscriptionBean.setNotiDest(url);
    ClientRequest<EasUserPlaneEventNotificationRequest> clientRequest =
        NotifyEasClientModelBuilder.buildClientRequest(
            notifyRequest, subscriptionBean);

    Assert.assertEquals(url, clientRequest.getUrl());
    Assert.assertEquals(notifyRequest, clientRequest.getBody());
    Map<String, String> headers = clientRequest.getHeaders();
    Assert.assertEquals(mediaType.toString(), headers.get("Content-Type"));
  }

  @Test
  public void buildNotificationRequestToAfWithAPIGW() {
    mockApiGwForwardEnabled(true);
    MDC.put(TRACE_ID, "traceid000");
    // destination url is plain text
    String destUrl = "http://localhost:3000/path";
    ClientRequest<EasUserPlaneEventNotificationRequest> clientRequest =
        mockNotificationRequest(destUrl);

    Assert.assertEquals(destUrl, clientRequest.getUrl());
    Map<String, String> headers = clientRequest.getHeaders();
    Assert.assertEquals(MediaType.APPLICATION_JSON.toString(), headers.get("Content-Type"));
    Assert.assertEquals("ees-sessionwithqos-NBI-callback", headers.get(Constants.HEADER_API_NAME));
    //    Assert.assertEquals("Basic c2xhOnNsYQ==", headers.get("Authorization"));
    Assert.assertEquals("traceid000", clientRequest.getHeader(TraceIdUtils.getTraceIdHeaderKey()));

    // destination url is over TLS
    destUrl = "https://localhost:8080/notify";
    clientRequest =
        mockNotificationRequest(destUrl);

    // the url is not changed until the httpclientSender buildEgressUrl
    Assert.assertEquals("https://localhost:8080/notify", clientRequest.getUrl());
    headers = clientRequest.getHeaders();
    Assert.assertEquals(MediaType.APPLICATION_JSON.toString(), headers.get("Content-Type"));
    Assert.assertEquals("Basic c2xhOnNsYQ==", headers.get("Authorization"));
    Assert.assertEquals("ees-sessionwithqos-NBI-callback", headers.get(Constants.HEADER_API_NAME));
    Assert.assertEquals(Constants.HTTPS_SCHEME, headers.get(Constants.HEADER_HTTP_SCHEME));
    Assert.assertEquals("traceid000", clientRequest.getHeader(TraceIdUtils.getTraceIdHeaderKey()));

  }


  @Test
  public void testBuildClientRequestWithAA() {
    String notificationDestination = "https://localhost:3000/path";
    mockApiGwForwardEnabled(false);
    MDC.put(TRACE_ID, "traceid000");
    ClientRequest<EasUserPlaneEventNotificationRequest> clientRequest =
      mockNotificationRequest(notificationDestination);

    Assert.assertEquals(notificationDestination, clientRequest.getUrl());

    Map<String, String> headers = clientRequest.getHeaders();
    Assert.assertEquals(MediaType.APPLICATION_JSON.toString(), headers.get("Content-Type"));
    Assert.assertEquals("Basic c2xhOnNsYQ==", headers.get("Authorization"));
    Assert.assertNull(clientRequest.getHeader(TraceIdUtils.getTraceIdHeaderKey()));
  }

  public ClientRequest<EasUserPlaneEventNotificationRequest> mockNotificationRequest(String dest) {
    QosSubscriptionBean subscriptionBean = getSubBean();
    subscriptionBean.setNotiDest(dest);

    EasUserPlaneEventNotificationRequest notifyRequest = new EasUserPlaneEventNotificationRequest();
    notifyRequest.setEventReports(getNotifyData().getEventReports());
    notifyRequest.setSessionId(sessionId);

    MediaType mediaType = MediaType.APPLICATION_JSON;

    return NotifyEasClientModelBuilder.buildClientRequestWithAa(
        mediaType, notifyRequest, subscriptionBean);
  }

  private NefQosUserPlaneNotificationData getNotifyData() {
    NefQosUserPlaneNotificationData data = new NefQosUserPlaneNotificationData();
    // event1
    UserPlaneEventReport report1 = new UserPlaneEventReport();
    report1.setEvent(UserPlaneEvent.SESSION_TERMINATION);
    report1.setFlowIds(Lists.newArrayList(1, 2));
    report1.setAppliedQosRef("testAppliedQosRef1");
    // event2
    UserPlaneEventReport report2 = new UserPlaneEventReport();
    report2.setEvent(UserPlaneEvent.QOS_GUARANTEED);
    report2.setFlowIds(Lists.newArrayList(0));
    QosMonitoringReport monitoringReport = new QosMonitoringReport();
    monitoringReport.setDlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setUlDelays(Lists.newArrayList(10L, 10L));
    monitoringReport.setRtDelays(Lists.newArrayList(10L, 10L));
    report2.setQosMonReports(Lists.newArrayList(monitoringReport));
    AccumulatedUsage accumulatedUsage = new AccumulatedUsage();
    accumulatedUsage.setDuration(100L);
    accumulatedUsage.setTotalVolume(100L);
    report2.setAccumulatedUsage(accumulatedUsage);
    // set
    data.setEventReports(Lists.newArrayList(report1, report2));
    data.setTransaction("https://ees-qos.com/" + sessionId);
    return data;
  }

  private QosSubscriptionBean getSubBean() {
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setBucketId(bucketId);
    bean.setEasId(easId);
    bean.setScId(scId);
    bean.setSpId(spId);
    bean.setSubId(sessionId);
    return bean;
  }

  private void mockApiGwForwardEnabled(boolean enabled) {
    CmConfigurationBuilder.update(APIGW_FORWARD_ENABLE, "" + enabled);
  }

  private void mockApiGwForwardApi(String url) {
    CmConfigurationBuilder.update(APIGW_FORWARD_API, url);
  }

  private void mockLockState(AdminState adminState) {
    CmConfigurationBuilder.update(ADMINISTRATIVE_STATE, adminState.getName());
  }
}
