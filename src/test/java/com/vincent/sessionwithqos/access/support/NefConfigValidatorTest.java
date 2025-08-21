package com.vincent.sessionwithqos.access.support;

import static com.vincent.sessionwithqos.common.constants.ErrorMsgConstants.NEF_INCORRECT_CONFIG;
import static org.junit.Assert.assertEquals;

import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.util.CmConfigurationBuilder;
import com.vincent.sessionwithqos.util.ExceptionCapture;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class NefConfigValidatorTest {

  @InjectMocks private NefConfigValidator validator;

  @Test
  public void validateNefConfigAvailable() {
    CmConfigurationBuilder.mockNefConfiguration(generateUnavailableNefConfiguration());
    SessionWithQoS request = new SessionWithQoS();
    request.setUeId("msisdn-111111111");
    ExceptionCapture.on(() -> validator.validateNefConfigurationApiRootsAvailable(request))
        .expect(BusinessException.class, NEF_INCORRECT_CONFIG);

    CmConfigurationBuilder.mockNefConfiguration(generateAvailableNefConfiguration());
    SessionWithQoS validateRequest = validator.validateNefConfigurationApiRootsAvailable(request);
    assertEquals(request.getUeId(), validateRequest.getUeId());
  }

  private NefConfigurations generateAvailableNefConfiguration() {
    NefConfigurations nefConfigurations = new NefConfigurations();
    nefConfigurations.setAvailable(true);
    return nefConfigurations;
  }

  private NefConfigurations generateUnavailableNefConfiguration() {
    NefConfigurations nefConfigurations = new NefConfigurations();
    nefConfigurations.setAvailable(false);
    return nefConfigurations;
  }
}
