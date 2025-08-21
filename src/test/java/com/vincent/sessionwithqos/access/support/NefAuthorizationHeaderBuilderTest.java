package com.vincent.sessionwithqos.access.support;

import com.vincent.sessionwithqos.common.configuration.NefConfigurationMonitor;
import com.vincent.sessionwithqos.common.constants.ErrorMsgConstants;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import java.util.Map;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class NefAuthorizationHeaderBuilderTest {
  private final String qosCustomerId = "qosCustomerId";
  private final String monteCustomerId = "monteCustomerId";


  @InjectMocks private NefAuthorizationHeaderBuilder nefAuthorizationHeaderBuilder;
  @Mock private NefConfigurationMonitor nefConfigurationMonitor;


  @Before
  public void setUp() throws Exception {
    Mockito.when(nefConfigurationMonitor.getQosConsumerId()).thenReturn(qosCustomerId);
    Mockito.when(nefConfigurationMonitor.getMonteConsumerId()).thenReturn(monteCustomerId);
  }

  @Test
  public void buildNefQosAuthorizationHeader() {
    String authBase64Str = "Basic cW9zQ3VzdG9tZXJJZDpRb3NEZWNyeXB0UHdk";
    Mockito.when(nefConfigurationMonitor.getQosDecryptText()).thenReturn("QosDecryptPwd");
    Map<String, String> header = nefAuthorizationHeaderBuilder.buildNefQosAuthorizationHeader();
    Assert.assertEquals(authBase64Str, header.get("Authorization"));
  }

  @Test
  public void buildMonteAuthorizationHeader() {
    String authBase64Str = "Basic bW9udGVDdXN0b21lcklkOk1vbnRlRGVjcnlwdFB3ZA==";
    Mockito.when(nefConfigurationMonitor.getMonteDecryptText()).thenReturn("MonteDecryptPwd");
    Map<String, String> header = nefAuthorizationHeaderBuilder.buildMonteAuthorizationHeader();
    Assert.assertEquals(authBase64Str, header.get("Authorization"));
  }

  @Test
  public void ignoreQosAuthorizationHeader() {
    Mockito.when(nefConfigurationMonitor.getQosDecryptText()).thenReturn(null);
    Map<String, String> header = nefAuthorizationHeaderBuilder.buildNefQosAuthorizationHeader();
    Assert.assertNull(header.get("Authorization"));
  }

  @Test
  public void ignoreMonteAuthorizationHeader() {
    Mockito.when(nefConfigurationMonitor.getMonteDecryptText()).thenReturn(null);
    Map<String, String> header = nefAuthorizationHeaderBuilder.buildMonteAuthorizationHeader();
    Assert.assertNull(header.get("Authorization"));
  }

  @Test
  public void buildNefQosAuthorizationHeader_with_error() {
    Mockito.when(nefConfigurationMonitor.getQosConsumerId()).thenReturn(null);
    Mockito.when(nefConfigurationMonitor.getQosDecryptText()).thenReturn(null);
    Map<String, String> header = nefAuthorizationHeaderBuilder.buildNefQosAuthorizationHeader();
    Assert.assertNull(header.get("Authorization"));

    Mockito.when(nefConfigurationMonitor.getQosConsumerId()).thenReturn(qosCustomerId);
    Mockito.when(nefConfigurationMonitor.getQosDecryptText()).thenReturn(null);
    header = nefAuthorizationHeaderBuilder.buildNefQosAuthorizationHeader();
    Assert.assertNull(header.get("Authorization"));
  }

  private void assertQosAuthBuildFailure() {
    try {
      nefAuthorizationHeaderBuilder.buildNefQosAuthorizationHeader();
      Assert.fail("should throw BusinessException for authorization header");
    } catch (BusinessException e) {
      Assert.assertEquals(CommonReasonCode.BACKEND_SERVICE_ERROR, e.getReasonCode());
      Assert.assertEquals(ErrorMsgConstants.NEF_INCORRECT_CONFIG, e.getMessage());
    }
  }

  @Test
  public void buildMonteAuthorizationHeader_with_error() {
    Mockito.when(nefConfigurationMonitor.getMonteConsumerId()).thenReturn(null);
    Mockito.when(nefConfigurationMonitor.getMonteDecryptText()).thenReturn(null);
    Map<String, String> header = nefAuthorizationHeaderBuilder.buildMonteAuthorizationHeader();
    Assert.assertNull(header.get("Authorization"));

    Mockito.when(nefConfigurationMonitor.getMonteConsumerId()).thenReturn(qosCustomerId);
    Mockito.when(nefConfigurationMonitor.getMonteDecryptText()).thenReturn(null);
    header = nefAuthorizationHeaderBuilder.buildMonteAuthorizationHeader();
    Assert.assertNull(header.get("Authorization"));
  }

  private void assertNefAuthBuildFailure() {
    try {
      nefAuthorizationHeaderBuilder.buildMonteAuthorizationHeader();
      Assert.fail("should throw BusinessException for authorization header");
    } catch (BusinessException e) {
      Assert.assertEquals(CommonReasonCode.BACKEND_SERVICE_ERROR, e.getReasonCode());
      Assert.assertEquals(ErrorMsgConstants.NEF_INCORRECT_CONFIG, e.getMessage());
    }
  }

}
