package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.common.constants.Constants.SLA_NAME_USER_PLANE_EVENT;
import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.USER_PLANE_SLA_VALIDATION_FAILED;
import static org.junit.Assert.fail;

import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.BusinessReasonCode;
import com.vincent.sessionwithqos.common.util.TrafficProfileMockUtils;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.model.UserPlaneEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.List;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import se.vincent.nrg.ws.common.propertyprofile.PropertyProfileFactory;
import se.vincent.nrg.ws.common.propertyprofile.TrafficProfile;

@RunWith(MockitoJUnitRunner.class)
public class UserPlaneEventValidatorTest {

  ObjectMapper objectMapper = new ObjectMapper();
  @InjectMocks private UserPlaneEventValidator userPlaneEventValidator;
  PropertyProfileFactory propertyProfileFactory;
  @Before
  public  void setupMock() {
    propertyProfileFactory = TrafficProfileMockUtils.getPropertyProfileFactory();
  }

  @Test
  public void validateTestOnNull() throws Exception {
    //1. events and SLA both empty
    //1.1 create
    Mockito.when(propertyProfileFactory.createTrafficProfile("scId", "spId", "appId"))
        .thenReturn(null);
    SessionWithQosContext context = new SessionWithQosContext();
    SessionWithQoS sessionWithQoS = new SessionWithQoS();
    context.setRequest(sessionWithQoS);
    context.setScId("scId");
    context.setSpId("spId");
    context.setAppId("appId");
    SessionWithQosContext postResult = userPlaneEventValidator.validate(context);
    Assert.assertEquals(context, postResult);
    //1.2 patch
    SessionWithQosPatchContext patchContext = new SessionWithQosPatchContext();
    ObjectNode patchRequest = objectMapper.createObjectNode();
    patchContext.setRequest(patchRequest);
    patchContext.setScId("scId");
    patchContext.setSpId("spId");
    patchContext.setAppId("appId");
    SessionWithQosPatchContext patchResult = userPlaneEventValidator.validate(patchContext);
    Assert.assertEquals(patchContext, patchResult);

    // events empty
    TrafficProfile trafficProfile = Mockito.mock(TrafficProfile.class);
    Mockito.when(trafficProfile.getProperty(SLA_NAME_USER_PLANE_EVENT, null))
        .thenReturn("SESSION_TERMINATION,RELEASE_OF_BEARER,FAILED_RESOURCES_ALLOCATION,SUCCESSFUL_RESOURCES_ALLOCATION");
    Mockito.when(propertyProfileFactory.createTrafficProfile("scId", "spId", "appId"))
        .thenReturn(trafficProfile);
    postResult = userPlaneEventValidator.validate(context);
    Assert.assertEquals(context, postResult);
    //patch
    patchResult = userPlaneEventValidator.validate(patchContext);
    Assert.assertEquals(patchContext, patchResult);

    // SLA empty
    //post
    sessionWithQoS.setEvents(new ArrayList<>(List.of(UserPlaneEvent.RELEASE_OF_BEARER)));
    Mockito.when(propertyProfileFactory.createTrafficProfile("scId", "spId", "appId"))
        .thenReturn(null);
    try {
      userPlaneEventValidator.validate(context);
      fail();
    } catch (BusinessException e) {
      Assert.assertEquals(ErrorMsgConstants.OPTIONAL_IE_INCORRECT, e.getMessage());
    }
    //patch
    patchRequest.set("events", objectMapper.createArrayNode().add(UserPlaneEvent.RELEASE_OF_BEARER.name()));
    try {
      userPlaneEventValidator.validate(patchContext);
      fail();
    } catch (BusinessException e) {
      Assert.assertEquals(ErrorMsgConstants.OPTIONAL_IE_INCORRECT, e.getMessage());
    }
  }

  @Test
  public void validate() throws Exception {
    // events not in SLA
    SessionWithQosContext context = new SessionWithQosContext();
    context.setScId("scId");
    context.setSpId("spId");
    context.setAppId("appId");
    SessionWithQoS sessionWithQoS = new SessionWithQoS();
    sessionWithQoS.setEvents(Lists.newArrayList(UserPlaneEvent.QOS_GUARANTEED));

    context.setRequest(sessionWithQoS);
    //post
    TrafficProfile trafficProfile = Mockito.mock(TrafficProfile.class);
    Mockito.when(trafficProfile.getProperty(SLA_NAME_USER_PLANE_EVENT, null))
        .thenReturn("RELEASE_OF_BEARER,FAILED_RESOURCES_ALLOCATION");
    Mockito.when(propertyProfileFactory.createTrafficProfile("scId", "spId", "appId"))
        .thenReturn(trafficProfile);
    try {
      userPlaneEventValidator.validate(context);
      fail();
    } catch (BusinessException e) {
      Assert.assertEquals(ErrorMsgConstants.OPTIONAL_IE_INCORRECT, e.getMessage());
    }
    //patch
    SessionWithQosPatchContext patchContext = new SessionWithQosPatchContext();
    ObjectNode patchRequest = objectMapper.createObjectNode();
    patchContext.setRequest(patchRequest);
    patchContext.setScId("scId");
    patchContext.setSpId("spId");
    patchContext.setAppId("appId");

    patchRequest.set("events", objectMapper.createArrayNode().add(UserPlaneEvent.QOS_GUARANTEED.name()));
    patchContext.setRequest(patchRequest);
    try {
      userPlaneEventValidator.validate(patchContext);
      fail();
    } catch (BusinessException e) {
      Assert.assertEquals(ErrorMsgConstants.OPTIONAL_IE_INCORRECT, e.getMessage());
    }

    // events in SLA
    sessionWithQoS.setEvents(Lists.newArrayList(UserPlaneEvent.RELEASE_OF_BEARER));

    Assert.assertEquals(List.of(UserPlaneEvent.RELEASE_OF_BEARER),
        userPlaneEventValidator.validate(context).getRequest().getEvents());
    //patch
    patchRequest.set("events", objectMapper.createArrayNode().add(UserPlaneEvent.RELEASE_OF_BEARER.name()));

    Assert.assertTrue(userPlaneEventValidator.validate(patchContext).getRequest().get("events")
        .toString().contains(UserPlaneEvent.RELEASE_OF_BEARER.name()));
  }

  @Test
  public void validateEventFormatError() throws Exception {

    TrafficProfile trafficProfile = Mockito.mock(TrafficProfile.class);
    String supportEventStr = "RELEASE_OF_BEARER,FAILED_RESOURCES_ALLOCATION";
    Mockito.when(trafficProfile.getProperty(SLA_NAME_USER_PLANE_EVENT, null))
        .thenReturn(supportEventStr);
    Mockito.when(propertyProfileFactory.createTrafficProfile("scId", "spId", "appId"))
        .thenReturn(trafficProfile);
    SessionWithQosPatchContext patchContext = new SessionWithQosPatchContext();

    ObjectNode patchRequest = objectMapper.createObjectNode();
    patchContext.setRequest(patchRequest);
    userPlaneEventValidator.validate(patchContext);

    patchContext.setScId("scId");
    patchContext.setSpId("spId");
    patchContext.setAppId("appId");
    patchRequest.set("events", objectMapper.createArrayNode().add("error_event"));
    try {
      userPlaneEventValidator.validate(patchContext);
      Assert.fail("No exception is thrown but should be.");
    } catch (BusinessException eventErrorException) {
      Assert.assertEquals(BusinessReasonCode.OPTIONAL_IE_INCORRECT, eventErrorException.getReasonCode());
      Assert.assertEquals(ErrorMsgConstants.OPTIONAL_IE_INCORRECT, eventErrorException.getMessage());
      Assert.assertEquals(String.format(USER_PLANE_SLA_VALIDATION_FAILED, supportEventStr), eventErrorException.getInvalidParams().get(0).getReason());
    }
  }
}
