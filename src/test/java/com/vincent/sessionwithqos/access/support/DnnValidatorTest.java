package com.vincent.sessionwithqos.access.support;

import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.support.TrafficProfileHelper;
import com.vincent.sessionwithqos.common.util.TrafficProfileMockUtils;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
.sessionwithqos.resource.dao.model.QosSubscriptionBean;
import com.vincent.sessionwithqos.util.ExceptionCapture;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import se.vincent.nrg.ws.common.propertyprofile.PropertyProfileFactory;
import se.vincent.nrg.ws.common.propertyprofile.TrafficProfile;
import se.vincent.nrg.wsf.NotFoundException;

@RunWith(MockitoJUnitRunner.class)
public class DnnValidatorTest {
  PropertyProfileFactory propertyProfileFactory;
  public static final String DNN_LIST = "DnnList";

  @InjectMocks private DnnValidator dnnValidator;
  @Mock
  TrafficProfile trafficProfile;
  @Before
  public void setUp() throws Exception {
    propertyProfileFactory = TrafficProfileMockUtils.getPropertyProfileFactory();

  }

  @Test
  public void validate_with_OnNull() throws Exception {
    String scId = "scId";
    String spId = "spId";
    String appId = "appId";

    // dnn and dnnList both empty

    when(propertyProfileFactory.createTrafficProfile(scId, spId, appId)).thenReturn(null);


    SessionWithQosContext context = new SessionWithQosContext();
    SessionWithQoS sessionWithQoS = new SessionWithQoS();
    context.setRequest(sessionWithQoS);
    context.setScId(scId);
    context.setSpId(spId);
    context.setAppId(appId);
    Assert.assertEquals(context, dnnValidator.validate(context));

    // dnn empty

    when(propertyProfileFactory.createTrafficProfile(scId, spId, appId)).thenReturn(trafficProfile);
    when(trafficProfile.getProperty(DNN_LIST, null)).thenReturn("internet.mnc012.mcc345.gprs");

    Assert.assertEquals(context, dnnValidator.validate(context));

    // dnnList empty
    sessionWithQoS.setDnn("internet.mnc012.mcc345.gprs");

    Assert.assertEquals(context, dnnValidator.validate(context));
  }

  @Test
  public void validate() throws NotFoundException {
    String scId = "scId";
    String spId = "spId";
    String appId = "appId";

    // dnn not in dnnList
    SessionWithQosContext context = new SessionWithQosContext();
    SessionWithQoS sessionWithQoS = new SessionWithQoS();
    sessionWithQoS.setDnn("internet.mnc012.mcc345.gprs");
    context.setRequest(sessionWithQoS);
    context.setScId(scId);
    context.setSpId(spId);
    context.setAppId(appId);


    when(propertyProfileFactory.createTrafficProfile(scId, spId, appId)).thenReturn(trafficProfile);
    when(trafficProfile.getProperty(DNN_LIST, null))
        .thenReturn("internet.mnc012.mcc666.gprs,internet.mnc012.mcc888.gprs");

    ExceptionCapture.on(()-> dnnValidator.validate(context))
        .expect(BusinessException.class, "DNN validation failed");

    // dnn in dnnList
    sessionWithQoS.setDnn("internet.mnc012.mcc666.gprs");
    Assert.assertEquals(context, dnnValidator.validate(context));
  }

  @Test
  public void validateDnnInNotifyTestOnNull() throws Exception {
    String scId = "scId";
    String spId = "spId";
    String appId = "easId";

    // dnn in notify empty, dnnList both empty, dnn in EAS qos request empty
    when(TrafficProfileHelper.getProperty(scId, spId, appId, DNN_LIST, null))
            .thenReturn(null);
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setScId(scId);
    bean.setSpId(spId);
    bean.setEasId(appId);
    bean.setSubId("sessionId");
    Assert.assertEquals(true, dnnValidator.validateDnnInNotify("", bean));

    // dnn list not empty
    TrafficProfile trafficProfile = Mockito.mock(TrafficProfile.class);

    when(propertyProfileFactory.createTrafficProfile(scId, spId, appId))
        .thenReturn(trafficProfile);
    Assert.assertEquals(true, dnnValidator.validateDnnInNotify(null, bean));

    // dnn in notify not empty
    when(propertyProfileFactory.createTrafficProfile(scId, spId, appId))
        .thenReturn(null);
    String dnn = "internet.mnc012.mcc666.gprs";
    Assert.assertEquals(true, dnnValidator.validateDnnInNotify(dnn, bean));

    // dnn in EAS qos request not empty
    bean.setDnn(dnn);
    Assert.assertEquals(true, dnnValidator.validateDnnInNotify("", bean));

    // dnn in EAS qos request not empty, dnn in notify not empty
    Mockito.when(propertyProfileFactory.createTrafficProfile(scId, spId, appId))
            .thenReturn(null);
    Assert.assertEquals(true, dnnValidator.validateDnnInNotify(dnn, bean));

    // dnn list not empty, dnn in EAS qos request not empty

    when(propertyProfileFactory.createTrafficProfile(scId, spId, appId))
            .thenReturn(trafficProfile);
    Assert.assertEquals(true, dnnValidator.validateDnnInNotify("", bean));

    // dnn list not empty, dnn in notify not empty
    bean.setDnn(null);
    Assert.assertEquals(true, dnnValidator.validateDnnInNotify(dnn, bean));
  }
  @Test
  public void validateDnnInNotifyTest() throws Exception {
    String scId = "scId";
    String spId = "spId";
    String appId = "easId";

    // dnn in notify not in dnnList
    String dnn = "internet.mnc012.mcc345.gprs";
    QosSubscriptionBean bean = new QosSubscriptionBean();
    bean.setScId(scId);
    bean.setSpId(spId);
    bean.setEasId(appId);
    bean.setDnn(dnn);

    when(propertyProfileFactory.createTrafficProfile(scId, spId, appId)).thenReturn(trafficProfile);
    when(trafficProfile.getProperty(DNN_LIST, null)).thenReturn("internet.mnc012.mcc666.gprs,internet.mnc012.mcc888.gprs");

    Assert.assertEquals(false, dnnValidator.validateDnnInNotify(dnn, bean));

    // dnn in notify not match dnn in EAS qos request
    when(TrafficProfileHelper.getProperty(scId, spId, appId, DNN_LIST, null))
            .thenReturn("internet.mnc012.mcc666.gprs,internet.mnc012.mcc888.gprs ," + dnn + " ");
    bean.setDnn("internet.mnc012.mcc666.gprs,internet.mnc012.mcc888.gprs");
    Assert.assertEquals(false, dnnValidator.validateDnnInNotify(dnn, bean));

    // dnn in notify in dnnList and match EAS qos request
    bean.setDnn(dnn);
    Assert.assertEquals(true, dnnValidator.validateDnnInNotify(dnn, bean));
  }
}
