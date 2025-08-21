package com.vincent.sessionwithqos.business.impl;

import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.NEF_MONTE_SUB_FAIL;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.NEF_QOS_SUB_FAIL;
import static com.vincent.sep.common.api.compatibility.code.CommonReasonCode.BACKEND_SERVICE_ERROR;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

.commonentity.client.exceptions.NotFoundException;
.ees.common.util.GsonUtil;
import com.vincent.sessionwithqos.access.support.DnnValidator;
import com.vincent.sessionwithqos.client.AfSessionWithQosClient;
import com.vincent.sessionwithqos.client.MonteClient;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.sessionwithqos.common.support.PdnConnectEventHelper;
import com.vincent.sessionwithqos.common.util.TrafficProfileMockUtils;
import com.vincent.sessionwithqos.model.AfSessionWithQoSSubscription;
import com.vincent.sessionwithqos.model.DetailedSubInfo;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatch;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.model.monte.MonitoringEventReport;
import com.vincent.sessionwithqos.model.monte.MonitoringEventSubscription;
import com.vincent.sessionwithqos.model.monte.MonitoringType;
import com.vincent.sessionwithqos.model.monte.PdnConnectionInformation;
import com.vincent.sessionwithqos.model.monte.PdnConnectionStatus;
import com.vincent.sessionwithqos.model.monte.PdnType;
.sessionwithqos.resource.dao.api.QosSubscriptionDao;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.BeanConverter;
import com.vincent.sessionwithqos.util.BucketIdUtil;
import com.vincent.sessionwithqos.util.JsonUtil;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import java.net.http.HttpConnectTimeoutException;
import java.util.ArrayList;
import java.util.List;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.test.publisher.PublisherProbe;
import se.vincent.nrg.ws.common.propertyprofile.PropertyProfileFactory;

@RunWith(MockitoJUnitRunner.class)
public class SessionWithQoSSubscriptionServiceImplTest {
  private String qosCustomerId = "qosCustomerId";
  private String qosCustomerPwd = "qosCustomerPwd";
  private String monteCustomerId = "monteCustomerId";
  private String monteCustomerPwd = "monteCustomerPwd";
  private String monteSubId = "c23f2f40-e583-11ec-ba49-395067c29777_monte";
  private String nefApiRoot1 = "http://example1.com";
  private String nefApiRoot2 = "http://example2.com";

  @Mock
  private AfSessionWithQosClient qoSClient;
  @Mock
  private MonteClient monteClient;
  @Mock
  private QosSubscriptionDao qoSSubscriptionDao;

  @Mock
  private PdnConnectEventHelper pdnConnectEventHelper;
  @Mock
  private DnnValidator dnnValidator;
  @InjectMocks
  private SessionWithQosSubscriptionServiceImpl serviceImpl;

  //mock data
  @Mock
  private Exception ex;
  private String nefSubId = "c23f2f40-e583-11ec-ba49-395067c29777";
  private String afSubSelf =
      "http://localhost:8201/3gpp-as-session-with-qos/v1/subscriptions/" + nefSubId;

  private String monteSubSelf =
      "http://localhost:8201/3gpp-as-session-with-qos/v1/subscriptions/" + monteSubId;
  private final String qosReferencePatch = "qosReferencePatch";
  private final String ipFlowsPatch = "permit in 6 from 10.10.20.1 to 132.120.21.1 22";


  private String appId = "appId";
  private String scId = "scId";
  private String spId = "spId";
  private String sessionId = "sessionId";
  private SessionWithQosContext context = generateContext();
  private SessionWithQosPatchContext patchContext = generatePatchContext();


  private ObjectMapper objectMapper = new ObjectMapper();

  public PropertyProfileFactory propertyProfileFactory;



  @Before
  public void before() throws NotFoundException {
    propertyProfileFactory = TrafficProfileMockUtils.getPropertyProfileFactory();
    ReflectionTestUtils.setField(CmConfiguration.class, "cachedNefConfiguration", generateNefConfiguration());
  }

  private NefConfigurations generateNefConfiguration() {
    NefConfigurations nefConfigurations =
        new Gson()
            .fromJson(
                "{\n"
                    + "  \"api-root-list\": [\n"
                    + "    \""
                    + nefApiRoot1
                    + "\",\n"
                    + "    \""
                    + nefApiRoot2
                    + "\"\n"
                    + "  ],\n"
                    + "  \"event-exposure\": {\n"
                    + "    \"consumer-id\": \""
                    + monteCustomerId
                    + "\",\n"
                    + "    \"consumer-password\": \""
                    + monteCustomerPwd
                    + "\"\n"
                    + "  },\n"
                    + "  \"af-session-with-qos\": {\n"
                    + "    \"consumer-id\": \""
                    + monteCustomerId
                    + "\",\n"
                    + "    \"consumer-password\": \""
                    + monteCustomerPwd
                    + "\"\n"
                    + "  }\n"
                    + "}",
                NefConfigurations.class);
    return nefConfigurations;
  }
  @Test
  public void createSessionWithQosSubscription() {
    //create
    doAnswer(invocation -> Mono.just(invocation.getArgument(0))).when(qoSSubscriptionDao)
        .save(any());
    doAnswer(invocation -> {
      AfSessionWithQoSSubscription afSub = invocation.getArgument(0);
      afSub.setSelf(afSubSelf);
      return Mono.just(afSub);
    }).when(qoSClient).subscribe(any());
    when(qoSSubscriptionDao
        .updateSubscriptionInfo(eq(context.getRequest().getEasId()), any(), any(), eq(nefSubId),
            any())).thenReturn(Mono.empty());

    StepVerifier.create(serviceImpl.createSessionWithQosSubscription(context))
        .expectNextMatches(actual -> {
          assertEquals(context.getRequest().getEasId(), actual.getEasId());
          assertEquals(context.getRequest().getUeId(), actual.getUeId());
          assertEquals(context.getRequest().getIpFlows(), actual.getIpFlows());
          assertEquals(context.getRequest().getQosReference(), actual.getQosReference());
          verify(qoSSubscriptionDao).save(any());
          verify(qoSClient).subscribe(any());
          verify(qoSSubscriptionDao).updateSubscriptionInfo(any(), any(), any(), any(), any());
          verify(qoSSubscriptionDao, never()).deleteByEasIdAndBucketIdAndSubId(any(), any(), any());
          return true;
        }).verifyComplete();
  }

  @Test
  public void createSessionWith_UeId_WithoutMonteReport() {
    //create
    doAnswer(invocation -> Mono.just(invocation.getArgument(0))).when(qoSSubscriptionDao)
        .save(any());
    doAnswer(invocation -> {
      MonitoringEventSubscription monteSub = invocation.getArgument(0);
      monteSub.setSelf(monteSubSelf);
      return Mono.just(monteSub);
    }).when(monteClient).subscribe(any(MonitoringEventSubscription.class));

    when(qoSSubscriptionDao
        .updateSubscriptionInfo(eq(context.getRequest().getEasId()), any(), any(), eq(monteSubId), any(), any(),
            any())).thenReturn(Mono.empty());

    context.getRequest().setUeId("msidn-11111111111");
    StepVerifier.create(serviceImpl.createSessionWithQosSubscription(context))
        .expectNextMatches(actual -> {
          assertEquals(context.getRequest().getEasId(), actual.getEasId());
          assertEquals(context.getRequest().getUeId(), actual.getUeId());
          assertEquals(context.getRequest().getIpFlows(), actual.getIpFlows());
          assertEquals(context.getRequest().getQosReference(), actual.getQosReference());
          verify(qoSSubscriptionDao).save(any());
          verify(qoSClient, never()).subscribe(any());
          verify(qoSSubscriptionDao).updateSubscriptionInfo(any(), any(), any(), eq(monteSubId), isNull(), any(), any());
          verify(qoSSubscriptionDao, never()).deleteByEasIdAndBucketIdAndSubId(any(), any(), any());
          return true;
        }).verifyComplete();
  }

  @Test
  public void createSessionWith_UeId_WithImmediateMonteReport() {
    //create
    doAnswer(invocation -> Mono.just(invocation.getArgument(0))).when(qoSSubscriptionDao)
        .save(any());
    doAnswer(
            invocation -> {
              MonitoringEventSubscription monteSub = invocation.getArgument(0);
              monteSub.setSelf(monteSubSelf);
              MonitoringEventReport monReport = new MonitoringEventReport();
              PdnConnectionInformation pdnCon = new PdnConnectionInformation();
              pdnCon.setStatus(PdnConnectionStatus.CREATED);
              pdnCon.setPdnType(PdnType.IPV4);
              pdnCon.setApn("apn");
              pdnCon.setIpv4Addr("4.3.2.1");
              monReport.setPdnConnInfoList(new ArrayList<>());
              monReport.getPdnConnInfoList().add(pdnCon);
              monReport.setMonitoringType(MonitoringType.PDN_CONNECTIVITY_STATUS);
              monteSub.setMonitoringEventReport(monReport);
              return Mono.just(monteSub);
            })
        .when(monteClient)
        .subscribe(any(MonitoringEventSubscription.class));

    doAnswer(invocation -> {
      AfSessionWithQoSSubscription afSub = invocation.getArgument(0);
      afSub.setSelf(afSubSelf);
      return Mono.just(afSub);
    }).when(qoSClient).subscribe(any());

    when(qoSSubscriptionDao
        .updateSubscriptionInfo(eq(context.getRequest().getEasId()), any(), any(), eq(monteSubId), isNull(), any(),
            any())).thenReturn(Mono.empty());
    when(dnnValidator.validateDnnInNotify(any(), any())).thenReturn(true);

    context.getRequest().setUeId("msidn-11111111111");

    PdnConnectEventHelper helper = new PdnConnectEventHelper();
    helper.setDnnValidator(dnnValidator);
    serviceImpl.setPdnConnectEventHelper(helper);

    StepVerifier.create(serviceImpl.createSessionWithQosSubscription(context))
        .expectNextMatches(actual -> {
          assertEquals(context.getRequest().getEasId(), actual.getEasId());
          assertEquals(context.getRequest().getUeId(), actual.getUeId());
          assertEquals(context.getRequest().getIpFlows(), actual.getIpFlows());
          assertEquals(context.getRequest().getQosReference(), actual.getQosReference());
          verify(qoSSubscriptionDao).save(any());
          verify(qoSClient).subscribe(any());
          verify(qoSSubscriptionDao).updateSubscriptionInfo(any(), any(), any(), eq(monteSubId), isNull(), any(), any());
          verify(qoSSubscriptionDao, never()).deleteByEasIdAndBucketIdAndSubId(any(), any(), any());
          return true;
        }).verifyComplete();

    serviceImpl.setPdnConnectEventHelper(pdnConnectEventHelper);
  }

    @Test
    public void createSessionWith_UeId_WithoutImmediateMonteReport() {
        doAnswer(invocation -> Mono.just(invocation.getArgument(0))).when(qoSSubscriptionDao)
                .save(any());
        doAnswer(invocation -> {
            MonitoringEventSubscription monteSub = invocation.getArgument(0);
            monteSub.setSelf(monteSubSelf);
            MonitoringEventReport monReport = new MonitoringEventReport();
            PdnConnectionInformation pdnCon = new PdnConnectionInformation();
            pdnCon.setStatus(PdnConnectionStatus.CREATED);
            pdnCon.setPdnType(PdnType.IPV4);
            pdnCon.setApn("apn");
            pdnCon.setIpv4Addr("4.3.2.1");
            monReport.setPdnConnInfoList(new ArrayList<>());
            monReport.getPdnConnInfoList().add(pdnCon);
            monteSub.setMonitoringEventReport(monReport);
            return Mono.just(monteSub);
        }).when(monteClient).subscribe(any(MonitoringEventSubscription.class));


        when(qoSSubscriptionDao
                .updateSubscriptionInfo(eq(context.getRequest().getEasId()), any(), any(), eq(monteSubId), isNull(), any(),
                        any())).thenReturn(Mono.empty());

        context.getRequest().setUeId("msidn-11111111111");
        when(pdnConnectEventHelper.filterAndGetAfSessionWithQosSubscription(any(MonitoringEventReport.class), any(), any()))
                .thenReturn(null);
        StepVerifier.create(serviceImpl.createSessionWithQosSubscription(context))
                .expectNextMatches(actual -> {
                    assertEquals(context.getRequest().getEasId(), actual.getEasId());
                    assertEquals(context.getRequest().getUeId(), actual.getUeId());
                    assertEquals(context.getRequest().getIpFlows(), actual.getIpFlows());
                    assertEquals(context.getRequest().getQosReference(), actual.getQosReference());
                    verify(qoSSubscriptionDao).save(any());
                    verify(qoSClient, never()).subscribe(any());
                    verify(qoSSubscriptionDao).updateSubscriptionInfo(any(), any(), any(), eq(monteSubId), isNull(), isNull(), any());
                    verify(qoSSubscriptionDao, never()).deleteByEasIdAndBucketIdAndSubId(any(), any(), any());
                    return true;
                }).verifyComplete();
    }

  @Test
  public void createSessionWith_UeId_Exception() {
    //create
    doAnswer(invocation -> Mono.just(invocation.getArgument(0))).when(qoSSubscriptionDao)
        .save(any());
    doAnswer(invocation -> {
      MonitoringEventSubscription monteSub = invocation.getArgument(0);
      monteSub.setSelf(monteSubSelf);
      MonitoringEventReport monReport = new MonitoringEventReport();
      PdnConnectionInformation pdnCon = new PdnConnectionInformation();
      pdnCon.setStatus(PdnConnectionStatus.CREATED);
      pdnCon.setPdnType(PdnType.IPV4);
      pdnCon.setApn("apn");
      pdnCon.setIpv4Addr("4.3.2.1");
      monReport.setPdnConnInfoList(new ArrayList<>());
      monReport.getPdnConnInfoList().add(pdnCon);
      monteSub.setMonitoringEventReport(monReport);
      return Mono.just(monteSub);
    }).when(monteClient).subscribe(any(MonitoringEventSubscription.class));

    doReturn(Mono.error(new HttpConnectTimeoutException("Connection timeout."))).when(qoSClient).subscribe(any());

    when(monteClient.deleteSubscribe(monteSubId)).thenReturn(Mono.empty());

    when(qoSSubscriptionDao.deleteByEasIdAndBucketIdAndSubId(any(), any(), any()))
        .thenReturn(Mono.error(ex));

    context.getRequest().setUeId("msidn-11111111111");
    AfSessionWithQoSSubscription afSessionWithQoSSubscription = BeanConverter.convert2AfQosSubscription(context.getRequest(), "");
    when(pdnConnectEventHelper.filterAndGetAfSessionWithQosSubscription(any(MonitoringEventReport.class), any(), any()))
              .thenReturn(afSessionWithQoSSubscription);
    StepVerifier.create(serviceImpl.createSessionWithQosSubscription(context))
        .expectErrorMatches(actual -> {
          verify(qoSSubscriptionDao).save(any());
          verify(qoSClient).subscribe(any());
          verify(qoSSubscriptionDao, never()).updateSubscriptionInfo(any(), any(), any(), eq(monteSubId), isNull(), any(), any());
          verify(monteClient).deleteSubscribe(monteSubId);
          verify(qoSSubscriptionDao).deleteByEasIdAndBucketIdAndSubId(any(), any(), any());
          return true;
        }).verify();
  }

  @Test
  public void createSessionWithQosSubscription_DbException() {
    when(qoSSubscriptionDao.save(any())).thenReturn(Mono.error(ex));

    StepVerifier.create(serviceImpl.createSessionWithQosSubscription(context))
        .expectErrorMatches(e -> {
          verify(qoSSubscriptionDao).save(any());
          verify(qoSClient, never()).subscribe(any());
          verify(qoSSubscriptionDao, never())
              .updateSubscriptionInfo(any(), any(), any(), any(), any());
          return ex == e;
        }).verify();
  }

  @Test
  public void patchSessionWithQoSSubscription() {
    //patch
    SessionWithQoS sessionWithQoS = generateSessionWithQoS();

    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(), any(), any()))
        .thenReturn(Mono.just(generateBean(sessionWithQoS)));

    doAnswer(invocation -> {
      JsonNode afSub = invocation.getArgument(1);
      AfSessionWithQoSSubscription subscription = generateAfQosSub(afSub);
      return Mono.just(subscription);
    }).when(qoSClient).patchSubscribe(anyString(), any());

    doAnswer(invocation -> {
      String detailInfo = invocation.getArgument(4, String.class);
      detailInfo.contains(ipFlowsPatch);
      detailInfo.contains(qosReferencePatch);
      return Mono.empty();
    }).when(qoSSubscriptionDao)
        .patchSubscriptionInfo(eq(patchContext.getAppId()), any(), any(), any(),
            any(), any());

    StepVerifier.create(serviceImpl.patchSessionWithQosSubscription(patchContext))
        .expectNextMatches(actual -> {
          verify(qoSSubscriptionDao)
              .getByEasIdAndBucketIdAndSubId(anyString(), anyInt(), anyString());
          verify(qoSClient).patchSubscribe(anyString(), any());
          verify(qoSSubscriptionDao).patchSubscriptionInfo(any(), any(), any(), eq("nefQosSubId"), any(), any());
          return actual.getIpFlows().contains(ipFlowsPatch) && actual.getQosReference()
              .equals(qosReferencePatch);
        }).verifyComplete();
  }

//  @Test
//  public void patchSessionWithQoSSubscription2() {
//    //patch
//    SessionWithQoS sessionWithQoS = generateSessionWithQoS();
//
//    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(), any(), any()))
//        .thenReturn(Mono.just(generateBean(sessionWithQoS)));
//
//    doAnswer(invocation -> {
//      JsonNode afSub = invocation.getArgument(1);
//      AfSessionWithQoSSubscription subscription = generateAfQosSub(afSub);
//      subscription.setUeIpv4Addr("1.2.3.4");
//      subscription.setIpDomain("ipDomainx");
//      return Mono.just(subscription);
//    }).when(qoSClient).patchSubscribe(anyString(), any());
//
//    doAnswer(invocation -> {
//      String detailInfo = invocation.getArgument(4, String.class);
//      detailInfo.contains(ipFlowsPatch);
//      detailInfo.contains(qosReferencePatch);
//      return Mono.empty();
//    }).when(qoSSubscriptionDao)
//        .updateSubscriptionInfo(eq(patchContext.getAppId()), any(), any(), eq(nefSubId),
//            any());
//
//    StepVerifier.create(serviceImpl.patchSessionWithQosSubscription(patchContext))
//        .expectNextMatches(actual -> {
//          verify(qoSSubscriptionDao)
//              .getByEasIdAndBucketIdAndSubId(anyString(), anyInt(), anyString());
//          verify(qoSClient).patchSubscribe(anyString(), any());
//          verify(qoSSubscriptionDao).updateSubscriptionInfo(any(), any(), any(), eq("nefQosSubId"), any());
//          Assert.assertEquals(actual.getIpDomain(), "ipDomainx");
//          return actual.getIpFlows().contains(ipFlowsPatch) && actual.getQosReference()
//              .equals(qosReferencePatch);
//        }).verifyComplete();
//  }

  @Test
  public void patchSessionWithQoSSubscription4InvalidIpFlows() {

    //patch
    SessionWithQoS sessionWithQoS = generateSessionWithQoS();

    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(), any(), any()))
        .thenReturn(Mono.just(generateBean(sessionWithQoS)));



    StepVerifier.create(serviceImpl.patchSessionWithQosSubscription(generatePatchContextWithInvalidIpFlows()))
        .expectErrorMatches(e -> {
          verify(qoSSubscriptionDao)
              .getByEasIdAndBucketIdAndSubId(anyString(), anyInt(), anyString());
          verify(qoSSubscriptionDao, never())
              .patchSubscriptionInfo(any(), any(), any(), any(), any(), any());
          Assert.assertTrue(e instanceof BusinessException);
          BusinessException ex = (BusinessException)e;
          assertEquals("4403", ex.getReasonCode().getCode());
          return 2 == ex.getInvalidParams().size();
        }).verify();
  }

  @Test
  public void patchSessionWithQoSSubscription_DbException() {
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(anyString(), anyInt(), anyString()))
        .thenReturn(Mono.error(ex));
    StepVerifier.create(serviceImpl.patchSessionWithQosSubscription(patchContext))
        .expectErrorMatches(e -> {
          verify(qoSSubscriptionDao)
              .getByEasIdAndBucketIdAndSubId(anyString(), anyInt(), anyString());
          verify(qoSClient, never()).patchSubscribe(anyString(), any());
          verify(qoSSubscriptionDao, never())
              .patchSubscriptionInfo(any(), any(), any(), any(), any(),any());
          return ex == e;
        }).verify();
  }

  @Test
  public void testPatchSessionWithQoSSubscription_AuthFail() {
    SessionWithQosPatchContext patchContext = generatePatchContext();
    QosSubscriptionBean bean = generateBean(null);
    bean.setScId("errorScId");
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(anyString(), anyInt(), anyString()))
        .thenReturn(Mono.just(bean));
    StepVerifier.create(serviceImpl.patchSessionWithQosSubscription(patchContext))
        .expectErrorMatches(
            ex -> ex instanceof BusinessException && CommonReasonCode.AUTHORIZATION_FAILED
                .equals(((BusinessException) ex).getReasonCode())
        ).verify();
  }

  @Test
  public void testPatchSessionWithQoSSubscription_NotFound() {
    SessionWithQosPatchContext patchContext = generatePatchContext();
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(), any(), any()))
        .thenReturn(Mono.empty());
    StepVerifier.create(serviceImpl.patchSessionWithQosSubscription(patchContext))
        .expectErrorMatches(
            ex -> ex instanceof BusinessException && CommonReasonCode.NOT_FOUND
                .equals(((BusinessException) ex).getReasonCode())
        ).verify();
  }


  @Test
  public void patchSessionWithQoSSubscription_AfException() {
    SessionWithQoS sessionWithQoS = generateSessionWithQoS();
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(), any(), any()))
        .thenReturn(Mono.just(generateBean(sessionWithQoS)));
    when(qoSClient.patchSubscribe(anyString(), any())).thenReturn(Mono.error(ex));
    StepVerifier.create(serviceImpl.patchSessionWithQosSubscription(patchContext))
        .expectErrorMatches(e -> {
          verify(qoSSubscriptionDao).getByEasIdAndBucketIdAndSubId(any(), any(), any());
          verify(qoSClient).patchSubscribe(anyString(), any());
          verify(qoSSubscriptionDao, never())
              .patchSubscriptionInfo(any(), any(), any(), any(), any(), any());
          return ex == e;
        }).verify();
  }

  @Test
  public void patchSessionWithQoSSubscription_NefQosSubIdEmpty() {
    SessionWithQoS sessionWithQoS = generateSessionWithQoS();
    QosSubscriptionBean bean = generateBean(sessionWithQoS);
    bean.setNefQosSubId(null);
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(), any(), any()))
            .thenReturn(Mono.just(bean));
    when(qoSSubscriptionDao
    .patchSubscriptionInfo(any(), any(), any(), any(),
            any(), any())).thenReturn(Mono.empty());

    StepVerifier.create(serviceImpl.patchSessionWithQosSubscription(patchContext))
            .expectNextMatches(actual -> {
              verify(qoSSubscriptionDao)
                      .getByEasIdAndBucketIdAndSubId(anyString(), anyInt(), anyString());
              verify(qoSSubscriptionDao).patchSubscriptionInfo(any(), any(), any(), any(), any(), any());
              verify(qoSClient, never())
                      .patchSubscribe(anyString(), any());
              return true;
            }).verifyComplete();
  }

  @Test
  public void testGetSessionWithQoSSubscription() {
    SessionWithQoS sessionWithQoS = generateSessionWithQoS();
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(), any(), any()))
        .thenReturn(Mono.just(generateBean(sessionWithQoS)));
    StepVerifier.create(serviceImpl.getSessionWithQosSubscription(sessionId, scId, spId, appId))
        .expectNextMatches(
            session -> {
              assertEquals(sessionWithQoS.getEasId(), session.getEasId());
              assertEquals(sessionWithQoS.getUeId(), session.getUeId());
              assertEquals(sessionWithQoS.getIpFlows(), session.getIpFlows());
              assertEquals(sessionWithQoS.getQosReference(), session.getQosReference());
              verify(qoSSubscriptionDao).getByEasIdAndBucketIdAndSubId(any(), any(), any());
              return true;
            }
        ).verifyComplete();
  }

  @Test
  public void testGetSessionWithQoSSubscription_AuthFail() {
    SessionWithQoS sessionWithQoS = generateSessionWithQoS();
    QosSubscriptionBean bean = generateBean(sessionWithQoS);
    bean.setScId("errorScId");
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(anyString(), anyInt(), anyString()))
        .thenReturn(Mono.just(bean));
    StepVerifier.create(serviceImpl.getSessionWithQosSubscription(sessionId, scId, spId, appId))
        .expectErrorMatches(
            ex -> ex instanceof BusinessException && CommonReasonCode.AUTHORIZATION_FAILED
                .equals(((BusinessException) ex).getReasonCode())
        ).verify();
  }

  @Test
  public void testGetSessionWithQoSSubscription_NotFound() {
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(), any(), any()))
        .thenReturn(Mono.empty());
    StepVerifier.create(serviceImpl.getSessionWithQosSubscription(sessionId, scId, spId, appId))
        .expectErrorMatches(
            ex -> ex instanceof BusinessException && CommonReasonCode.NOT_FOUND
                .equals(((BusinessException) ex).getReasonCode())
        ).verify();
  }


  @Test
  public void deleteSessionWithQoSSubscription() {
    QosSubscriptionBean qoSSubscriptionBean = generateQoSSubscriptionBean();

    //delete
    PublisherProbe<Void> qoSClientProbe = PublisherProbe.of(Mono.empty());
    when(qoSClient.deleteSubscribe(qoSSubscriptionBean.getNefQosSubId()))
        .thenReturn(qoSClientProbe.mono());

    PublisherProbe<Boolean> daoDeleteProbe = PublisherProbe.of(Mono.just(true));
    when(qoSSubscriptionDao
        .deleteByEasIdAndBucketIdAndSubId(qoSSubscriptionBean.getEasId(),
            qoSSubscriptionBean.getBucketId(), qoSSubscriptionBean.getSubId()))
        .thenReturn(daoDeleteProbe.mono());

    PublisherProbe<QosSubscriptionBean> daoGetProbe = PublisherProbe
        .of(Mono.just(qoSSubscriptionBean));
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(qoSSubscriptionBean.getEasId(),
        qoSSubscriptionBean.getBucketId(), qoSSubscriptionBean.getSubId()))
        .thenReturn(daoGetProbe.mono());

    StepVerifier.create(serviceImpl.deleteSessionWithQosSubscription(qoSSubscriptionBean.getSubId(),
        qoSSubscriptionBean.getScId(), qoSSubscriptionBean.getSpId(),
        qoSSubscriptionBean.getEasId()))
        .verifyComplete();

    daoGetProbe.assertWasRequested();
    qoSClientProbe.assertWasRequested();
    daoDeleteProbe.assertWasRequested();
  }

  @Test
  public void deleteSessionWithQoSSubscription_future() {
    // both nefMonteSubId and nefQosSubId exist
    QosSubscriptionBean qoSSubscriptionBean = generateQoSSubscriptionBean();
    qoSSubscriptionBean.setNefMonteSubId("nefMonteSubId");
    PublisherProbe<Void> monteClientProbe = PublisherProbe.of(Mono.empty());
    PublisherProbe<Void> qoSClientProbe = PublisherProbe.of(Mono.empty());
    this.deleteQoSSubscription_future_common_step(
        qoSSubscriptionBean, qoSClientProbe, monteClientProbe);
    monteClientProbe.assertWasRequested();
    qoSClientProbe.assertWasRequested();

    // nefMonteSubId exist and nefQosSubId is null
    qoSSubscriptionBean.setNefQosSubId(null);
    qoSSubscriptionBean.setNefMonteSubId("nefMonteSubId");
    PublisherProbe<Void> monteClientProbe2 = PublisherProbe.of(Mono.empty());
    PublisherProbe<Void> qoSClientProbe2 = PublisherProbe.of(Mono.empty());
    this.deleteQoSSubscription_future_common_step(
        qoSSubscriptionBean, qoSClientProbe2, monteClientProbe2);
    qoSClientProbe2.assertWasNotSubscribed();
    monteClientProbe2.assertWasRequested();

    // nefMonteSubId is null and nefQosSubId exist
    qoSSubscriptionBean.setNefQosSubId("nefQosSubId");
    qoSSubscriptionBean.setNefMonteSubId(null);
    PublisherProbe<Void> monteClientProbe3 = PublisherProbe.of(Mono.empty());
    PublisherProbe<Void> qoSClientProbe3 = PublisherProbe.of(Mono.empty());
    this.deleteQoSSubscription_future_common_step(
        qoSSubscriptionBean, qoSClientProbe3, monteClientProbe3);
    qoSClientProbe3.assertWasRequested();
    monteClientProbe3.assertWasNotSubscribed();
  }

  @Test
  public void deleteSessionWithQoSSubscription_NoFound() {
    QosSubscriptionBean qoSSubscriptionBean = generateQoSSubscriptionBean();

    //delete
    PublisherProbe<Void> qoSClientProbe = PublisherProbe.of(Mono.empty());

    PublisherProbe<Boolean> daoDeleteProbe = PublisherProbe.of(Mono.just(true));


    PublisherProbe<QosSubscriptionBean> daoGetProbe1 = PublisherProbe
        .of(Mono.empty());
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(),
        any(), any()))
        .thenReturn(daoGetProbe1.mono());

    PublisherProbe<QosSubscriptionBean> daoGetProbe2 = PublisherProbe
        .of(Mono.just(qoSSubscriptionBean));


    StepVerifier.create(serviceImpl.deleteSessionWithQosSubscription("anotherSubId",
        qoSSubscriptionBean.getScId(), qoSSubscriptionBean.getSpId(),
        qoSSubscriptionBean.getEasId()))
        .expectErrorMatches(e -> {
          if (e instanceof BusinessException) {
            assertEquals(CommonReasonCode.NOT_FOUND, ((BusinessException) e).getReasonCode());
            assertEquals(ErrorMsgConstants.SESSION_SUBSCRIPTION_FOUND_404_DETAIL,
                e.getMessage());
            return true;
          }
          return false;
        }).verify();

    daoGetProbe1.assertWasRequested();
    daoGetProbe2.assertWasNotSubscribed();
    qoSClientProbe.assertWasNotSubscribed();
    daoDeleteProbe.assertWasNotSubscribed();
  }


  @Test
  public void deleteSessionWithQoSSubscription_AAFailed() {
    QosSubscriptionBean qoSSubscriptionBean = generateQoSSubscriptionBean();

    //delete
    PublisherProbe<Void> qoSClientProbe = PublisherProbe.of(Mono.empty());


    PublisherProbe<Boolean> daoDeleteProbe = PublisherProbe.of(Mono.just(true));


    PublisherProbe<QosSubscriptionBean> daoGetProbe1 = PublisherProbe
        .of(Mono.empty());
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(any(),
        any(), any()))
        .thenReturn(daoGetProbe1.mono());

    PublisherProbe<QosSubscriptionBean> daoGetProbe2 = PublisherProbe
        .of(Mono.just(qoSSubscriptionBean));
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(qoSSubscriptionBean.getEasId(),
        qoSSubscriptionBean.getBucketId(), qoSSubscriptionBean.getSubId()))
        .thenReturn(daoGetProbe2.mono());

    StepVerifier.create(serviceImpl.deleteSessionWithQosSubscription(qoSSubscriptionBean.getSubId(),
        "anotherScId", qoSSubscriptionBean.getSpId(),
        qoSSubscriptionBean.getEasId()))
        .expectErrorMatches(e -> {
          if (e instanceof BusinessException) {
            assertEquals(CommonReasonCode.AUTHORIZATION_FAILED,  ((BusinessException) e).getReasonCode());
            assertEquals(ErrorMsgConstants.INSUFFICIENT_AUTH_INFO, e.getMessage());
            return true;
          }
          return false;
        }).verify();

    daoGetProbe1.assertWasNotSubscribed();
    daoGetProbe2.assertWasRequested();
    qoSClientProbe.assertWasNotSubscribed();
    daoDeleteProbe.assertWasNotSubscribed();
  }

  @Test
  public void deleteSessionWithQoSSubscription_DeleteNefQosError() {
    QosSubscriptionBean qoSSubscriptionBean = generateQoSSubscriptionBean();

    //delete
    PublisherProbe<Void> qoSClientProbe = PublisherProbe
        .of(Mono.error(new BusinessException(BACKEND_SERVICE_ERROR, NEF_QOS_SUB_FAIL)));
    when(qoSClient.deleteSubscribe(qoSSubscriptionBean.getNefQosSubId()))
        .thenReturn(qoSClientProbe.mono());

    PublisherProbe<Boolean> daoDeleteProbe = PublisherProbe.of(Mono.just(true));


    PublisherProbe<QosSubscriptionBean> daoGetProbe = PublisherProbe
        .of(Mono.just(qoSSubscriptionBean));
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(qoSSubscriptionBean.getEasId(),
        qoSSubscriptionBean.getBucketId(), qoSSubscriptionBean.getSubId()))
        .thenReturn(daoGetProbe.mono());

    StepVerifier.create(serviceImpl.deleteSessionWithQosSubscription(qoSSubscriptionBean.getSubId(),
        qoSSubscriptionBean.getScId(), qoSSubscriptionBean.getSpId(),
        qoSSubscriptionBean.getEasId()))
        .expectErrorMatches(e -> {
          if (e instanceof BusinessException) {
            assertEquals(CommonReasonCode.BACKEND_SERVICE_ERROR, ((BusinessException) e).getReasonCode());
            assertEquals(ErrorMsgConstants.NEF_QOS_SUB_FAIL, e.getMessage());
            return true;
          }
          return false;
        }).verify();

    daoGetProbe.assertWasRequested();
    qoSClientProbe.assertWasRequested();
    daoDeleteProbe.assertWasNotSubscribed();
  }

  @Test
  public void deleteSessionWithQoSSubscription_nef_client_error() {
    QosSubscriptionBean qoSSubscriptionBean = generateQoSSubscriptionBean();
    qoSSubscriptionBean.setNefMonteSubId("monteSubId");
    PublisherProbe<Boolean> daoDeleteProbe = PublisherProbe.of(Mono.just(true));


    PublisherProbe<QosSubscriptionBean> daoGetProbe =
        PublisherProbe.of(Mono.just(qoSSubscriptionBean));
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(
            qoSSubscriptionBean.getEasId(),
            qoSSubscriptionBean.getBucketId(),
            qoSSubscriptionBean.getSubId()))
        .thenReturn(daoGetProbe.mono());

    PublisherProbe<Void> qoSClientProbe =
        PublisherProbe.of(
            Mono.error(new BusinessException(BACKEND_SERVICE_ERROR, NEF_QOS_SUB_FAIL)));
    when(qoSClient.deleteSubscribe(qoSSubscriptionBean.getNefQosSubId()))
        .thenReturn(qoSClientProbe.mono());

    PublisherProbe<Void> monteClientProbe = PublisherProbe.of(Mono.empty());
    when(monteClient.deleteSubscribe(qoSSubscriptionBean.getNefMonteSubId()))
        .thenReturn(monteClientProbe.mono());

    StepVerifier.create(
            serviceImpl.deleteSessionWithQosSubscription(
                qoSSubscriptionBean.getSubId(),
                qoSSubscriptionBean.getScId(),
                qoSSubscriptionBean.getSpId(),
                qoSSubscriptionBean.getEasId()))
        .expectErrorMatches(
            e -> {
              if (e instanceof BusinessException) {
                assertEquals(CommonReasonCode.BACKEND_SERVICE_ERROR, ((BusinessException) e).getReasonCode());
                assertEquals(ErrorMsgConstants.NEF_QOS_SUB_FAIL, e.getMessage());
                return true;
              }
              return false;
            })
        .verify();

    daoGetProbe.assertWasRequested();
    qoSClientProbe.assertWasRequested();
    monteClientProbe.assertWasRequested();
    daoDeleteProbe.assertWasNotSubscribed();

    PublisherProbe<Void> qoSClientProbe2 = PublisherProbe.of(Mono.empty());


    PublisherProbe<Void> monteClientProbe2 =
        PublisherProbe.of(
            Mono.error(new BusinessException(BACKEND_SERVICE_ERROR, NEF_MONTE_SUB_FAIL)));
    when(monteClient.deleteSubscribe(qoSSubscriptionBean.getNefMonteSubId()))
        .thenReturn(monteClientProbe2.mono());

    StepVerifier.create(
            serviceImpl.deleteSessionWithQosSubscription(
                qoSSubscriptionBean.getSubId(),
                qoSSubscriptionBean.getScId(),
                qoSSubscriptionBean.getSpId(),
                qoSSubscriptionBean.getEasId()))
        .expectErrorMatches(
            e -> {
              if (e instanceof BusinessException) {
                assertEquals(CommonReasonCode.BACKEND_SERVICE_ERROR, ((BusinessException) e).getReasonCode());
                assertEquals(NEF_MONTE_SUB_FAIL, e.getMessage());
                return true;
              }
              return false;
            })
        .verify();

    daoGetProbe.assertWasRequested();
    qoSClientProbe2.assertWasNotSubscribed();
    monteClientProbe2.assertWasRequested();
    daoDeleteProbe.assertWasNotSubscribed();
  }

  @Test
  public void testIsFutureSession(){
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setDetailedSubInfo("{}");
    Assert.assertFalse(SessionWithQosSubscriptionServiceImpl.isFutureSession(bean));

    DetailedSubInfo detailedSubInfo = new DetailedSubInfo();
    SessionWithQoS sessionWithQoS = new SessionWithQoS();
    sessionWithQoS.setUeId("ueId");
    detailedSubInfo.setSessionWithQoS(sessionWithQoS);
    String detail = GsonUtil.toString(detailedSubInfo);
    bean.setDetailedSubInfo(detail);
    Assert.assertTrue(SessionWithQosSubscriptionServiceImpl.isFutureSession(bean));

    detailedSubInfo = new DetailedSubInfo();
    sessionWithQoS.setUeId(null);
    sessionWithQoS.setUeIpv4Addr("127.0.0.1");
    detailedSubInfo.setSessionWithQoS(sessionWithQoS);
    detail = GsonUtil.toString(detailedSubInfo);
    bean.setDetailedSubInfo(detail);
    Assert.assertFalse(SessionWithQosSubscriptionServiceImpl.isFutureSession(bean));

    bean.setDetailedSubInfo("{ \"ueIpv4Addr\": \"127.0.0.1");
    Assert.assertFalse(SessionWithQosSubscriptionServiceImpl.isFutureSession(bean));
  }

  public QosSubscriptionBean generateQoSSubscriptionBean() {
    QosSubscriptionBean session = new QosSubscriptionBean();
    session.setEasId("easId");
    session.setSubId("subId");
    session.setBucketId(BucketIdUtil.getBucketId(session.getSubId()));
    session.setScId("scId");
    session.setSpId("spId");
    session.setNefQosSubId("nefQosSubId");
    return session;
  }

  private void deleteQoSSubscription_future_common_step(
      QosSubscriptionBean qosSubscriptionBean,
      PublisherProbe<Void> qoSClientProbe,
      PublisherProbe<Void> monteClientProbe) {
    PublisherProbe<QosSubscriptionBean> daoGetProbe =
        PublisherProbe.of(Mono.just(qosSubscriptionBean));
    PublisherProbe<Boolean> daoDeleteProbe = PublisherProbe.of(Mono.just(true));
    when(qoSSubscriptionDao.getByEasIdAndBucketIdAndSubId(
            qosSubscriptionBean.getEasId(),
            qosSubscriptionBean.getBucketId(),
            qosSubscriptionBean.getSubId()))
        .thenReturn(daoGetProbe.mono());
    when(qoSSubscriptionDao.deleteByEasIdAndBucketIdAndSubId(
            qosSubscriptionBean.getEasId(),
            qosSubscriptionBean.getBucketId(),
            qosSubscriptionBean.getSubId()))
        .thenReturn(daoDeleteProbe.mono());
    when(monteClient.deleteSubscribe(qosSubscriptionBean.getNefMonteSubId()))
        .thenReturn(monteClientProbe.mono());
    when(qoSClient.deleteSubscribe(qosSubscriptionBean.getNefQosSubId()))
        .thenReturn(qoSClientProbe.mono());
    StepVerifier.create(
            serviceImpl.deleteSessionWithQosSubscription(
                qosSubscriptionBean.getSubId(),
                qosSubscriptionBean.getScId(),
                qosSubscriptionBean.getSpId(),
                qosSubscriptionBean.getEasId()))
        .verifyComplete();
    daoGetProbe.assertWasRequested();
    daoDeleteProbe.assertWasRequested();
  }

  private QosSubscriptionBean generateBean(SessionWithQoS session) {
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setSubId(sessionId);
    bean.setScId(scId);
    bean.setSpId(spId);
    bean.setEasId(appId);
    bean.setNefQosSubId("nefQosSubId");
    DetailedSubInfo detailedSubInfo = new DetailedSubInfo();
    detailedSubInfo.setSessionWithQoS(session);
    bean.setDetailedSubInfo(detailedSubInfo.toString());
    return bean;
  }

  public SessionWithQoS generateSessionWithQoS() {
    SessionWithQoS session = new SessionWithQoS();
    session.setEasId(appId);
    session.setIpFlows(List.of("ipflows"));
    session.setQosReference("qosReference");
    return session;
  }

  public JsonNode generateSessionWithQoSPatch() {
    SessionWithQosPatch session = new SessionWithQosPatch();
    session.setIpFlows(List.of(ipFlowsPatch));
    session.setQosReference(qosReferencePatch);
    return JsonUtil.toJsonNode(session);
  }

  public JsonNode generateSessionWithQoSPatchWithInvalidIpFlows() {
    SessionWithQosPatch session = new SessionWithQosPatch();
    String ipFlowsPatch1 = "permit in 6 from 10.10.20.1 to 132.120.21.1 65536";
    String ipFlowsPatch2 = "permit out 6 from 10.10.20.1 0 to 132.120.21.1 22";
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlowsPatch1);
    ipFlows.add(ipFlowsPatch2);
    session.setIpFlows(ipFlows);
    session.setQosReference(qosReferencePatch);
    return JsonUtil.toJsonNode(session);
  }

  public SessionWithQosContext generateContext() {
    SessionWithQosContext context = new SessionWithQosContext();
    context.setRequest(generateSessionWithQoS());
    context.setAppId(appId);
    context.setScId(scId);
    context.setSpId(spId);
    return context;
  }

  public SessionWithQosPatchContext generatePatchContext() {
    SessionWithQosPatchContext context = new SessionWithQosPatchContext();
    context.setRequest(generateSessionWithQoSPatch());
    context.setSubId(sessionId);
    context.setAppId(appId);
    context.setScId(scId);
    context.setSpId(spId);
    return context;
  }

  public SessionWithQosPatchContext generatePatchContextWithInvalidIpFlows() {
    SessionWithQosPatchContext context = new SessionWithQosPatchContext();
    context.setRequest(generateSessionWithQoSPatchWithInvalidIpFlows());
    context.setSubId(sessionId);
    context.setAppId(appId);
    context.setScId(scId);
    context.setSpId(spId);
    return context;
  }

  public AfSessionWithQoSSubscription generateAfQosSub(
      JsonNode subscriptionPatch) {
    AfSessionWithQoSSubscription afSub
        = objectMapper.convertValue(subscriptionPatch, AfSessionWithQoSSubscription.class);
    afSub.setSelf(afSubSelf);
    return afSub;
  }

}