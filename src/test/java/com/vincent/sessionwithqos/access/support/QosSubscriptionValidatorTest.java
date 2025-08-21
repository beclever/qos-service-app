package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.access.support.QosSubscriptionValidator.ANY;
import static com.vincent.sessionwithqos.access.support.QosSubscriptionValidator.FULL_IP_EXPRESSION;
import static com.vincent.sessionwithqos.access.support.QosSubscriptionValidator.FULL_IP_SIMPLE_EXPRESSION;
import static com.vincent.sessionwithqos.common.constants.Constants.EMPTY_STRING;
import static com.vincent.sessionwithqos.model.ReportingFrequency.EVENT_TRIGGERED;
import static com.vincent.sessionwithqos.model.RequestedQosMonitoringParameter.DOWNLINK;
import static com.vincent.sessionwithqos.model.SessionWithQosPatchContext.ALT_QOS_REFERENCE;
import static org.assertj.core.api.Fail.fail;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.datastax.oss.driver.api.core.uuid.Uuids;
.ees.common.api.model.InvalidParam;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.model.QosMonitoringInformation;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatch;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.model.SponsorInformation;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.vincent.sessionwithqos.util.ExceptionCapture;
import com.vincent.sessionwithqos.util.JsonUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import org.apache.commons.compress.utils.Lists;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.util.StringUtils;

@RunWith(MockitoJUnitRunner.class)
public class QosSubscriptionValidatorTest {

  @InjectMocks
  QosSubscriptionValidator validator;
  @Mock
  SessionWithQoS session;
  @Mock
  SessionWithQosContext context;
  @Mock
  SessionWithQosPatchContext patchContext;
  SessionWithQosPatch sessionPatch = new SessionWithQosPatch();
  JsonNode sessionPatchJson;


  private static final String SESSION_ID = "sessionId";
  private static final String IP_FLOWS = "ipFlows";
  private static final String QOS_REFERENCE = "qosReference";
  private static final String UE_IPV4_ADDR = "ueIpv4Addr";
  private static final String UE_IPV6_ADDR = "ueIpv6Addr";
  private static final String UE_ID = "ueId";
  private static final String SPONSOR_INFORMATION = "sponsorInformation";
  private static final String QOS_MON_INFO = "qosMonInfo";
  private static final String NOTIFICATION_DESTINATION = "notificationDestination";
  private static final String SUPP_FEAT = "suppFeat";
  private static final String EVENTS = "events";

  @Before
  public void setUp() throws Exception {
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add("permit in 6 from 10.10.20.1 2000 to 132.120.21.1 80");
    when(session.getIpFlows()).thenReturn(ipFlows);
    sessionPatch.setIpFlows(ipFlows);
    when(patchContext.getSubId()).thenReturn(Uuids.startOf(System.currentTimeMillis() - 60000).toString());
    when(session.getQosReference()).thenReturn("qosReference");
  }

  @After
  public void tearDown() throws Exception {
  }


  @Test
  public void validate_post_invalidParams() {
    boolean exceptionFlag = false;
    //invalid ipv4
    when(session.getUeIpv4Addr()).thenReturn("wrong ipv4");
    when(session.getUeIpv6Addr()).thenReturn(null);
    try {
      validator.validate(session);
    } catch (BusinessException e) {
      assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, e.getReasonCode());
      assertEquals(UE_IPV4_ADDR, e.getInvalidParams().get(0).getParam());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
    exceptionFlag = false;
    //invalid ipv6
    when(session.getUeIpv4Addr()).thenReturn(null);
    when(session.getUeIpv6Addr()).thenReturn("wrong ipv6");
    try {
      validator.validate(session);
    } catch (BusinessException e) {
      assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, e.getReasonCode());
      assertEquals(UE_IPV6_ADDR, e.getInvalidParams().get(0).getParam());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
    exceptionFlag = false;
    //invalid notificationDestination
    when(session.getUeIpv4Addr()).thenReturn("127.0.0.1");
    when(session.getUeIpv6Addr()).thenReturn(null);
    when(session.getNotificationDestination()).thenReturn("---wrong notification destination---");
    try {
      validator.validate(session);
    } catch (BusinessException e) {
      assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, e.getReasonCode());
      assertEquals(NOTIFICATION_DESTINATION, e.getInvalidParams().get(0).getParam());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
    exceptionFlag = false;
    //invalid suppFeat
    when(session.getNotificationDestination()).thenReturn("http://example.com");
    when(session.getSuppFeat()).thenReturn("---wrong support feature---");
    try {
      validator.validate(session);
    } catch (BusinessException e) {
      assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, e.getReasonCode());
      assertEquals(SUPP_FEAT, e.getInvalidParams().get(0).getParam());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
    //invalid ip flows
    when(session.getSuppFeat()).thenReturn("3");
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(EMPTY_STRING);
    when(session.getIpFlows()).thenReturn(ipFlows);
    try {
      validator.validate(session);
    } catch (BusinessException e) {
      assertEquals(ErrorMsgConstants.MANDATORY_IE_INCORRECT, e.getMessage());
      assertEquals(BusinessReasonCode.MANDATORY_IE_INCORRECT, e.getReasonCode());
      assertEquals(IP_FLOWS, e.getInvalidParams().get(0).getParam());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
  }

  @Test
  public void validate_patch_invalidParams() throws JsonProcessingException {
    boolean exceptionFlag = false;
    //invalid qosReference
    when(patchContext.getRequest()).thenReturn(JsonUtil.read("{\"qosReference\":null}"));
    try {
      validator.validate(patchContext);
    } catch (BusinessException e) {
      assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, e.getReasonCode());
      assertEquals(QOS_REFERENCE, e.getInvalidParams().get(0).getParam());
      exceptionFlag = true;
    }

    //invalid notificationDestination
    sessionPatch.setNotificationDestination("---wrong notification destination---");
    sessionPatchJson = JsonUtil.toJsonNode(sessionPatch);
    when(patchContext.getRequest()).thenReturn(sessionPatchJson);
    try {
      validator.validate(patchContext);
    } catch (BusinessException e) {
      assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, e.getReasonCode());
      assertEquals(NOTIFICATION_DESTINATION, e.getInvalidParams().get(0).getParam());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
    exceptionFlag = false;
    //invalid event
    sessionPatch.setNotificationDestination("http://example.com");
    sessionPatch.setEvents(List.of(UserPlaneEvent.UNKNOWN));
    sessionPatchJson = JsonUtil.toJsonNode(sessionPatch);
    when(patchContext.getRequest()).thenReturn(sessionPatchJson);
    try {
      validator.validate(patchContext);
    } catch (BusinessException e) {
      assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, e.getReasonCode());
      assertEquals(EVENTS, e.getInvalidParams().get(0).getParam());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
    //invalid ip flows
    sessionPatch.setEvents(List.of(UserPlaneEvent.QOS_MONITORING));
    sessionPatch.setIpFlows(Collections.emptyList());
    sessionPatchJson = JsonUtil.toJsonNode(sessionPatch);
    when(patchContext.getRequest()).thenReturn(sessionPatchJson);
    try {
      validator.validate(patchContext);
    } catch (BusinessException e) {
      assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, e.getReasonCode());
      assertEquals(IP_FLOWS, e.getInvalidParams().get(0).getParam());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
  }

  @Test
  public void validateSessionId() {
    boolean exceptionFlag = false;

    //empty sessionId
    try {
      validator.validateSessionId(null);
    } catch (BusinessException e) {
      assertEquals(ErrorMsgConstants.MANDATORY_IE_INCORRECT, e.getMessage());
      assertEquals(BusinessReasonCode.MANDATORY_IE_INCORRECT, e.getReasonCode());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
    exceptionFlag = false;
    //feature sessionId
    try {
      validator.validateSessionId(Uuids.startOf(System.currentTimeMillis() + 3600000).toString());
    } catch (BusinessException e) {
      assertEquals(ErrorMsgConstants.MANDATORY_IE_INCORRECT, e.getMessage());
      assertEquals(BusinessReasonCode.MANDATORY_IE_INCORRECT, e.getReasonCode());
      exceptionFlag = true;
    }
    Assert.assertTrue("It should catch exception, but not.", exceptionFlag);
  }


  @Test
  public void validateUEKeys(){
    validateUEKeys_("1.1.1.1", null, null, null);
    validateUEKeys_(null, "a001:1000:6:0:0:0:0:1000", null, null);
    validateUEKeys_(null, null, "msisdn-15555", null);
    validateUEKeys_(null, null, "msisdn-123456789012345", null);
    validateUEKeys_(null, null, "extid-15555@tt", null);
    validateUEKeys_(null, null, "extid-1@23456789012345", null);
    validateUEKeys_(null, null, "1234", "ueId");
    validateUEKeys_("11", null, null, "ueIpv4Addr");
    validateUEKeys_(null, "xx", null, "ueIpv6Addr");
    validateUEKeys_("1.1.1.1", "a001:1000:6:0:0:0:0:1000", null, "ueIpv4Addr/ueIpv6Addr/ueId");
    validateUEKeys_("1.1.1.1", null, "msisdn-15555", "ueIpv4Addr/ueIpv6Addr/ueId");
    validateUEKeys_(null, "a001:1000:6:0:0:0:0:1000", "msisdn-15555", "ueIpv4Addr/ueIpv6Addr/ueId");
    validateUEKeys_("1.1.1.1", "a001:1000:6:0:0:0:0:1000", "msisdn-15555", "ueIpv4Addr/ueIpv6Addr/ueId");
  }

  public void validateUEKeys_(String ipv4, String ipv6, String ueId, String errorParam) {
    SessionWithQoS request = new SessionWithQoS();
    request.setUeIpv4Addr(ipv4);
    request.setUeIpv6Addr(ipv6);
    request.setUeId(ueId);
    if (!StringUtils.hasLength(errorParam)) {
      QosSubscriptionValidator.validateInvalidateParameter(request);
    } else {
      try {
        QosSubscriptionValidator.validateInvalidateParameter(request);
      } catch (Exception e) {
        Assert.assertTrue(e instanceof  BusinessException);
        BusinessException be = (BusinessException) e;
        assertEquals(be.getInvalidParams().get(0).getParam(), errorParam);
        return;
      }
      fail("Should get error:" + errorParam);
    }
  }
  @Test
  public void mandantoryUeKey(){
    mandantoryUeKey_("1.1.1.1", null, null, null);
    mandantoryUeKey_(null, "a001:1000:6:0:0:0:0:1000", null, null);
    mandantoryUeKey_(null, null, "12345", null);
    mandantoryUeKey_(null, null, null, "ueIpv4Addr/ueIpv6Addr/ueId");
  }

  public void mandantoryUeKey_(String ipv4, String ipv6, String ueId, String errorParam) {
    SessionWithQoS request = new SessionWithQoS();
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add("permit in 6 from 10.10.20.1 2000 to 132.120.21.1 80");
    request.setIpFlows(ipFlows);
    request.setQosReference("qosRefer");
    request.setUeIpv4Addr(ipv4);
    request.setUeIpv6Addr(ipv6);
    request.setUeId(ueId);
    if (!StringUtils.hasLength(errorParam)) {
      QosSubscriptionValidator.validateMandatoryParameter(request);
    } else {
      try {
        QosSubscriptionValidator.validateMandatoryParameter(request);
      } catch (Exception e) {
        Assert.assertTrue(e instanceof  BusinessException);
        BusinessException be = (BusinessException) e;
        assertEquals(be.getInvalidParams().get(0).getParam(), errorParam);
        return;
      }
      fail("Should get error:" + errorParam);
    }
  }

  @Test
  public void testValidateInvalidRequestBody() throws JsonProcessingException {
    JsonNode patchRequestJson = mockRequestBody();
    try{
      QosSubscriptionValidator.validateInvalidRequestBody(patchRequestJson);
      Assert.fail("should throw an exception");
    }catch (BusinessException ex){
      assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, ex.getReasonCode());
    }

    patchRequestJson = mockRequestBody();
    when(patchRequestJson.get(IP_FLOWS)).thenReturn((JsonUtil.read("[]")));
    try{
      QosSubscriptionValidator.validateInvalidRequestBody(patchRequestJson);
    }catch (BusinessException ex){
      Assert.fail("should not throw an exception");
    }

    patchRequestJson = mockRequestBody();
    when(patchRequestJson.get(QOS_REFERENCE)).thenReturn((JsonUtil.read("{\"qosReference\": \"xxx\"}")));
    try{
      QosSubscriptionValidator.validateInvalidRequestBody(patchRequestJson);
    }catch (BusinessException ex){
      Assert.fail("should not throw an exception");
    }

    patchRequestJson = mockRequestBody();
    when(patchRequestJson.get(QOS_REFERENCE)).thenReturn((JsonUtil.read("{\"qosReference\": \"xxx\"}")));
    try{
      QosSubscriptionValidator.validateInvalidRequestBody(patchRequestJson);
    }catch (BusinessException ex){
      Assert.fail("should not throw an exception");
    }

    patchRequestJson = mockRequestBody();
    when(patchRequestJson.get(QOS_REFERENCE)).thenReturn((JsonUtil.read("{\"qosReference\": \"xxx\"}")));
    try{
      QosSubscriptionValidator.validateInvalidRequestBody(patchRequestJson);
    }catch (BusinessException ex){
      Assert.fail("should not throw an exception");
    }

    patchRequestJson = mockRequestBody();
    when(patchRequestJson.get(ALT_QOS_REFERENCE)).thenReturn((JsonUtil.read("{\"altQosReference\": \"xxx\"}")));
    try{
      QosSubscriptionValidator.validateInvalidRequestBody(patchRequestJson);
    }catch (BusinessException ex){
      Assert.fail("should not throw an exception");
    }

    patchRequestJson = mockRequestBody();
    when(patchRequestJson.get(EVENTS)).thenReturn((JsonUtil.read("{\"events\": \"xxx\"}")));
    try{
      QosSubscriptionValidator.validateInvalidRequestBody(patchRequestJson);
    }catch (BusinessException ex){
      Assert.fail("should not throw an exception");
    }

    patchRequestJson = mockRequestBody();
    when(patchRequestJson.get(QOS_MON_INFO)).thenReturn((JsonUtil.read("{\"qosMonInfo\": \"xxx\"}")));
    try{
      QosSubscriptionValidator.validateInvalidRequestBody(patchRequestJson);
    }catch (BusinessException ex){
      Assert.fail("should not throw an exception");
    }

    patchRequestJson = mockRequestBody();
    when(patchRequestJson.get(NOTIFICATION_DESTINATION)).thenReturn((JsonUtil.read("{\"notificationDestination\": \"xxx\"}")));
    try{
      QosSubscriptionValidator.validateInvalidRequestBody(patchRequestJson);
    }catch (BusinessException ex){
      Assert.fail("should not throw an exception");
    }

  }

  private static JsonNode mockRequestBody(){
    JsonNode patchRequestJson = mock(JsonNode.class);
    when(patchRequestJson.get(IP_FLOWS)).thenReturn(null);
    when(patchRequestJson.get(QOS_REFERENCE)).thenReturn(null);
    when(patchRequestJson.get(ALT_QOS_REFERENCE)).thenReturn(null);
    when(patchRequestJson.get(EVENTS)).thenReturn(null);
    when(patchRequestJson.get(QOS_MON_INFO)).thenReturn(null);
    when(patchRequestJson.get(NOTIFICATION_DESTINATION)).thenReturn(null);
    return patchRequestJson;
  }

  @Test
  public void testValidateIpFlows_1(){
    String ipFlow1 = "permit in 6 from 10.175.188.23 1234 to 10.175.188.24 4321";
    String ipFlow2 = "permit out 6 from 10.175.188.24 4321 to 10.175.188.23 1234";
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow1);
    ipFlows.add(ipFlow2);

    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, false);
    Assert.assertTrue(invalidParams.size() ==0);

    String ipFlow3 = "permit in 6 from 10.175.188.256 1234 to 10.175.188.24 4321";
    ipFlows.clear();
    ipFlows.add(ipFlow3);
    ipFlows.add(ipFlow2);
    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());

  }

  @Test
  public void testValidateIpFlows_2(){
    String ipFlow1 = "permit in 6 from 10.175.188.256 1234 to 10.175.188.24 4321";
    String ipFlow2 = "permit out 6 from 10.175.188.24 4321 to 10.175.188.23 1234";
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow1);
    ipFlows.add(ipFlow2);
    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("sourceIpAddr", invalidParams.get(0).getParam());
    assertEquals("The field sourceIpAddr in FlowDescription <permit in 6 from 10.175.188.256 1234 to 10.175.188.24 4321> is not correct",
        invalidParams.get(0).getReason());

    ipFlow1 = "permit in 6 from 10.175.188.23 1234 to 10.175.188.24 4321";
    ipFlow2 = "permit out 6 from 10.175.188.256 4321 to 10.175.188.23 1234";
    ipFlows.clear();
    ipFlows.add(ipFlow1);
    ipFlows.add(ipFlow2);

    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("sourceIpAddr", invalidParams.get(0).getParam());
    assertEquals("The field sourceIpAddr in FlowDescription <permit out 6 from 10.175.188.256 4321 to 10.175.188.23 1234> is not correct",
        invalidParams.get(0).getReason());
  }

  @Test
  public void testValidateIpFlows_3(){
    String ipFlow1 = "permit in 6 from ::/0 1234 to 0.0.0.0/0 4321";
    String ipFlow2 = "permit out 6 from 0.0.0.0/0 4321 to ::/0 1234";
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow1);
    ipFlows.add(ipFlow2);
    List<InvalidParam> invalidParams =
        validateIpFlows(ipFlows, false);
    assertEquals(0, invalidParams.size());
  }

  @Test
  public void testValidateIpFlows_4(){
    List<String> ipFlows = List.of("permit in 6 from ::/0 65535 to 0.0.0.0/0 65536");

    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("destIpPort", invalidParams.get(0).getParam());
    assertEquals("The field destIpPort in FlowDescription <permit in 6 from ::/0 65535 to 0.0.0.0/0 65536> is not correct",
        invalidParams.get(0).getReason());

    ipFlows = List.of("permit out 6 from 0.0.0.0/0 65536 to ::/0 65535");

    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("sourceIpPort", invalidParams.get(0).getParam());
    assertEquals("The field sourceIpPort in FlowDescription <permit out 6 from 0.0.0.0/0 65536 to ::/0 65535> is not correct",
        invalidParams.get(0).getReason());
  }

  @Test
  public void testValidateIpFlows_5(){
    // ongoing session, no restrict for sourceIP.
    String ipFlow = "permit in 6 from ::/0 65535 to 10.175.188.24/16 22";
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow);

    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(0, invalidParams.size());

    // future session, sourceIP must be 0.0.0.0/0 or ::/0
    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(0, invalidParams.size());

    // ongoing session, no restrict for sourceIP.
    ipFlow = "permit in 6 from ::/0 65535 to 10.175.188.220 22";
    ipFlows.clear();
    ipFlows.add(ipFlow);
    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(0, invalidParams.size());

    // future session, sourceIP must be 0.0.0.0/0 or ::/0

    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(0, invalidParams.size());

    // ongoing session, no restrict for sourceIP.
    ipFlow = "permit in 6 from 10.192.11.33/32 65535 to 10.175.188.220 22";
    ipFlows.add(ipFlow);
    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(0, invalidParams.size());

    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(1, invalidParams.size());
  }

  @Test
  public void testValidateIpFlows_6(){
    String ipFlow = "permit in 6 from 10.192.11.33/32 65535 to 10.175.188.220 22";
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow);
    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(1, invalidParams.size());
    assertEquals("sourceIpAddr", invalidParams.get(0).getParam());
    assertEquals("The field sourceIpAddr in FlowDescription <permit in 6 "
            + "from 10.192.11.33/32 65535 to 10.175.188.220 22> is not correct, it should be "
            + "0.0.0.0/0, ::/0 or any when ueIpv4Addr/ueIpv6Addr not provided",
        invalidParams.get(0).getReason());


    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(0, invalidParams.size());

    // ongoing session, no restrict for sourceIP.
    ipFlow = "permit out 6 from 10.192.11.33/32 65535 to 10.192.11.30/24 33";
    ipFlows.clear();
    ipFlows.add(ipFlow);

    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(0, invalidParams.size());

    // future session, sourceIP must be 0.0.0.0/0 or ::/0
    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(1, invalidParams.size());
    assertEquals("destIpAddr", invalidParams.get(0).getParam());
    assertEquals("The field destIpAddr in FlowDescription <permit out 6 from "
            + "10.192.11.33/32 65535 to 10.192.11.30/24 33> is not correct, it should be 0.0.0.0/0,"
            + " ::/0 or any when ueIpv4Addr/ueIpv6Addr not provided",
        invalidParams.get(0).getReason());
  }

  @Test
  public void testValidateIpFlows_7(){
    String ipFlow = "in 6 from 10.192.11.33/32 65535 to 10.175.188.220 22";
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow);

    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("ipFlows", invalidParams.get(0).getParam());
    assertEquals("The field ipFlows <in 6 from 10.192.11.33/32 65535 to "
            + "10.175.188.220 22> format is invalid",
        invalidParams.get(0).getReason());

    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals("ipFlows", invalidParams.get(0).getParam());
    assertEquals("The field ipFlows <in 6 from 10.192.11.33/32 65535 to "
            + "10.175.188.220 22> format is invalid",
        invalidParams.get(0).getReason());


    ipFlow = "permit 6 from 10.192.11.33/32 65535 to 10.175.188.220 22";
    ipFlows.clear();
    ipFlows.add(ipFlow);

    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("ipFlows", invalidParams.get(0).getParam());

    ipFlow = "permit in from 10.192.11.33/32 65535 to 10.175.188.220 22";
    ipFlows.clear();
    ipFlows.add(ipFlow);
    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("ipFlows", invalidParams.get(0).getParam());

    ipFlow = "permit 6 in from 10.192.11.33/32 to 10.175.188.220 22";
    ipFlows.clear();
    ipFlows.add(ipFlow);
    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("ipFlows", invalidParams.get(0).getParam());

  }

  @Test
  public void testValidateIpFlows_8(){
    String ipFlow1 = "in 6 from 10.192.11.33/32 65535 to 10.175.188.220 22";
    String ipFlow2 = "in 6 from 10.192.11.33/32 65535 to 10.175.188.220 22";
    String ipFlow3 = "in 6 from 10.192.11.33/32 65535 to 10.175.188.220 22";

    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow1);
    ipFlows.add(ipFlow2);
    ipFlows.add(ipFlow3);

    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("ipFlows", invalidParams.get(0).getParam());
    assertEquals("ipFlows", invalidParams.get(0).getParam());
    assertEquals("The field ipFlows size <3> can not be greater than 2",
        invalidParams.get(0).getReason());
  }

  @Test
  public void testValidateIpFlows_9(){
    String ipFlow1 = " ";
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow1);
    List<InvalidParam> invalidParams =
        validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("ipFlows", invalidParams.get(0).getParam());
    assertEquals("The field ipFlows < > format is invalid",
        invalidParams.get(0).getReason());

    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
  }

  @Test
  public void testValidateIpFlows_10(){
    String ipFlow1 = " ";
    String ipFlow2 = "in 6 from 10.192.11.33/32 65535 to 10.175.188.220 22";

    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow1);
    ipFlows.add(ipFlow2);

    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(2, invalidParams.size());

    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(2, invalidParams.size());
  }

  @Test
  public void testValidateIpFlows_11(){
    String ipFlow = "permit in assigned 10.192.11.33/32 65535 to 10.175.188.220 22";

    List<String> ipFlows = new ArrayList<>();
    ipFlows.add(ipFlow);
    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("flowDescription", invalidParams.get(0).getParam());

    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(1, invalidParams.size());

    ipFlows.clear();
    ipFlow = "permit in deny 10.192.11.33/32 65535 to 10.175.188.220 22";
    ipFlows.add(ipFlow);
    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("flowDescription", invalidParams.get(0).getParam());

    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(1, invalidParams.size());

    ipFlows.clear();
    ipFlow = "permit in from 10.192.11.33/32 !65535 to 10.175.188.220 22";
    ipFlows.add(ipFlow);
    invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(1, invalidParams.size());
    assertEquals("flowDescription", invalidParams.get(0).getParam());

    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(1, invalidParams.size());

  }

  @Test
  public void testValidateIpFlows_12(){
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add("permit in 6 from 10.10.20.1 2000 to 132.120.21.1 80");
    ipFlows.add("permit out 6 from 10.175.188.220 65535 to 10.192.11.44 22");

    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(2,invalidParams.size());
  }

  @Test
  public void testValidateIpFlows_13(){
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add("permit in 6 from 10.10.20.1 2000 to 132.120.21.1 80");
    ipFlows.add("permit out 6 from 10.175.188.220 65535 to 10.192.11.44 22");

    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, false);
    assertEquals(0, invalidParams.size());
  }

  @Test
  public void testValidateIpFlows_14(){
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add("permit in 6 from any to  132.120.21.1   80 ");
    ipFlows.add("permit out 6 from 10.175.188.220   65535 to any     22  ");


    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(0,invalidParams.size());

    ipFlows.clear();
    ipFlows.add("permit in 6 from 0.0.0.0/0 to 132.120.21.1 80");
    ipFlows.add("permit out 6 from 10.175.188.220 65535 to ::/0 22");
    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(0,invalidParams.size());

    ipFlows.clear();
    ipFlows.add("permit in 6 from 0.0.0.0/0 to 132.120.21.1 22 80");
    ipFlows.add("permit out 6 from 10.175.188.220 6553 8 to ::/0 22");
    invalidParams = validateIpFlows(ipFlows, true);
    assertEquals(2,invalidParams.size());
  }

  @Test
  public void testValidateIpFlows_15(){

    List<String> ipFlows = new ArrayList<>();
    ipFlows.add("permit in 6 from any 2000 to 132.120.21.1 80");
    ipFlows.add("permit out 6 from 10.175.188.220 65535 to any 22");

    boolean isFutureSession = false;
    List<InvalidParam> invalidParams = validateIpFlows(ipFlows, isFutureSession);
    assertEquals(0,invalidParams.size());


    ipFlows.clear();
    ipFlows.add("permit in 6 from 132.120.21.1 2000 to any 80");
    ipFlows.add("permit out 6 from any 65535 to 132.120.21.1 22");
    invalidParams = validateIpFlows(ipFlows, isFutureSession);
    assertEquals(0,invalidParams.size());


    ipFlows.clear();
    ipFlows.add("permit in 6 from any 2000 to any 80");
    ipFlows.add("permit out 6 from any 65535 to any 22");
    invalidParams = validateIpFlows(ipFlows, isFutureSession);
    assertEquals(0,invalidParams.size());


    ipFlows.clear();
    ipFlows.add("permit in 6 from 0.0.0.0/0 2000 to 0.0.0.0/0 80");
    ipFlows.add("permit out 6 from ::/0 65535 to ::/0 22");
    invalidParams = validateIpFlows(ipFlows, isFutureSession);
    assertEquals(0, invalidParams.size());

    isFutureSession = true;
    ipFlows.clear();
    ipFlows.add("permit in 6 from 0.0.0.0/0 2000 to ::/0 80");
    ipFlows.add("permit out 6 from ::/0 65535 to 0.0.0.0/0 22");
    invalidParams = validateIpFlows(ipFlows, isFutureSession);
    assertEquals(0, invalidParams.size());

  }

  private static List<InvalidParam> validateIpFlows(List<String> ipFlows, boolean isFutureSession) {
    return QosSubscriptionValidator.validateIpFlows(ipFlows, isFutureSession);
  }


  @Test
  public void testRegEx_1(){
    String ipFlow = "permit in 6 from 10.10.20.1 to 132.120.21.1 80";
    Matcher matcher = QosSubscriptionValidator.FLOW_DESC_PATTERN.matcher(ipFlow);
    if(matcher.find()){
      int cnt = matcher.groupCount();
      assertEquals(6, cnt);
    }else{
      Assert.fail("should be valid ipFlow");
    }

    String ipFlow1 = "permit in 6 from 10.10.20.1 to 132.120.21.1";
    matcher = QosSubscriptionValidator.FLOW_DESC_PATTERN.matcher(ipFlow1);
    if(matcher.find()){
      int cnt = matcher.groupCount();
      assertEquals(6, cnt);
    }else{
      Assert.fail("should be valid ipFlow");
    }

    String ipFlow2 = "permit in 6 from 10.10.20.1 to 132.120.21.1 22";
    matcher = QosSubscriptionValidator.FLOW_DESC_PATTERN.matcher(ipFlow2);
    if(matcher.find()){
      int cnt = matcher.groupCount();
      assertEquals(6, cnt);
    }else{
      Assert.fail("should be valid ipFlow");
    }
  }
  @Test
  public void validateSponsorInformation(){
    ArrayList<InvalidParam> invalidParams = Lists.newArrayList();
    SponsorInformation sponsorInfo = new SponsorInformation();
    sponsorInfo.setSponsorId("s90");
    sponsorInfo.setAspId("as01");
    QosSubscriptionValidator.validateSponsorInformation(sponsorInfo, invalidParams);
    assertEquals(0, invalidParams.size());

    sponsorInfo.setSponsorId(null);
    QosSubscriptionValidator.validateSponsorInformation(sponsorInfo, invalidParams);
    assertEquals(1, invalidParams.size());
    assertEquals("The field sponsorInformation is invalid", invalidParams.get(0).getReason());
  }

  @Test
  public void isNegative(){
    assertTrue(QosSubscriptionValidator.isNegative(-1));
    assertFalse(QosSubscriptionValidator.isNegative(21));
    assertFalse(QosSubscriptionValidator.isNegative(null));
  }

  @Test
  public void validateMandatoryParameter_with_empty_mandatory_value() {
    SessionWithQoS request = new SessionWithQoS();
    ExceptionCapture.on(()-> QosSubscriptionValidator.validateMandatoryParameter(request))
        .expect(BusinessException.class, "The required parameter(s) ipFlows,qosReference,ueIpv4Addr/ueIpv6Addr/ueId is missing");

  }
  @Test
  public void validateQosMonitoringInformation_with_invalid_repperiod() {
    ArrayList<InvalidParam> invalidParams = Lists.newArrayList();
    QosMonitoringInformation qosInfo = new QosMonitoringInformation();
    qosInfo.setReqQosMonParams(List.of(DOWNLINK));
    qosInfo.setRepFreqs(List.of(EVENT_TRIGGERED));

    QosSubscriptionValidator.validateQosMonitoringInformation(qosInfo, invalidParams);
    assertEquals(0, invalidParams.size());

    qosInfo.setRepPeriod(-1);
    QosSubscriptionValidator.validateQosMonitoringInformation(qosInfo, invalidParams);
    assertEquals(1, invalidParams.size());
    assertEquals("The field qosMonInfo is invalid", invalidParams.get(0).getReason());

  }

  @Test
  public void isInvalidIp4FutureSession() {
    assertTrue(QosSubscriptionValidator.isInvalidIp4FutureSession(null));
    assertTrue(QosSubscriptionValidator.isInvalidIp4FutureSession("127.0.0.1"));


    assertFalse(QosSubscriptionValidator.isInvalidIp4FutureSession(FULL_IP_EXPRESSION));
    assertFalse(QosSubscriptionValidator.isInvalidIp4FutureSession(FULL_IP_SIMPLE_EXPRESSION));
    assertFalse(QosSubscriptionValidator.isInvalidIp4FutureSession(ANY));

  }
}