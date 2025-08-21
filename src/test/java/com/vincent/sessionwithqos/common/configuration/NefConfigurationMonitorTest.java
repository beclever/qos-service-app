
package com.vincent.sessionwithqos.common.configuration;

import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.NEF_CONFIGURATIONS;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

.common.kms.VaultHelper;
import com.vincent.sessionwithqos.util.CmConfigurationBuilder;
import com.vincent.jigsaw.configuration.impl.listener.ConfigurationAlterEventPOJO;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class NefConfigurationMonitorTest {

  @InjectMocks private NefConfigurationMonitor nefConfigurationMonitor;
  @Mock private VaultHelper vaultHelper;


  private String monteCustomerId = "monteCustomerId";
  private String monteCustomerPwd = "monteCustomerPwd";
  private String qosCustomerId = "qosCustomerId";
  private String qosCustomerPwd = "qosCustomerPwd";

  @Before
  public void before() {
    CmConfigurationBuilder.buildNefConfiguration();
    nefConfigurationMonitor.init();
    when(vaultHelper.decrypt(anyString())).then(call -> call.getArgument(0) + "_decoded");
  }

  @Test
  public void decryptByKms() {
    when(vaultHelper.decrypt("error")).thenThrow(new RuntimeException("Decrypt cipher error"));
    assertNull(nefConfigurationMonitor.decryptByKms("error"));


    assertEquals("abcdefg_decoded", nefConfigurationMonitor.decryptByKms("abcdefg"));
  }
  @Test
  public void  getMonteConsumerId() {
    assertEquals(monteCustomerId, nefConfigurationMonitor.getMonteConsumerId());
  }
  @Test
  public void  getMonteConsumerPassword() {
    assertEquals(monteCustomerPwd, nefConfigurationMonitor.getMonteConsumerPassword());
  }

  @Test
  public void  getQosConsumerId() {
    assertEquals(qosCustomerId, nefConfigurationMonitor.getQosConsumerId());
  }
  @Test
  public void  getQosConsumerPassword() {
    assertEquals(qosCustomerPwd, nefConfigurationMonitor.getQosConsumerPassword());
  }

  @Test
  public void getDecryptText(){
    assertEquals(monteCustomerPwd+"_decoded", nefConfigurationMonitor.getMonteDecryptText());
    assertEquals(qosCustomerPwd+"_decoded", nefConfigurationMonitor.getQosDecryptText());
  }

  @Test
  public void handleConfigChangeEvent_decryptText() {
    //update empty event, no NPE
    ConfigurationAlterEventPOJO event = new ConfigurationAlterEventPOJO(NEF_CONFIGURATIONS, null, null);
    nefConfigurationMonitor.handleConfigChangeEvent(event);

    //verify config have been rest to null
    assertNull(nefConfigurationMonitor.getNefConfigurations());


    Map<String, Object> newConfig = CmConfigurationBuilder.getDefaultNefConfiguration();
    Map<String, String> qos = (Map<String, String>) newConfig.get("af-session-with-qos");
    qos.put("consumer-password", "qosV2:password");
    Map<String, String> monte = (Map<String, String>) newConfig.get("event-exposure");
    monte.put("consumer-password", "monteV2:password");

    event = new ConfigurationAlterEventPOJO(NEF_CONFIGURATIONS, null, newConfig);
    nefConfigurationMonitor.handleConfigChangeEvent(event);

    assertEquals("monteV2:password_decoded", nefConfigurationMonitor.getMonteDecryptText());
    assertEquals("qosV2:password_decoded", nefConfigurationMonitor.getQosDecryptText());

    //remove monte
    newConfig.remove("event-exposure");
    event = new ConfigurationAlterEventPOJO(NEF_CONFIGURATIONS, null, newConfig);
    nefConfigurationMonitor.handleConfigChangeEvent(event);

    assertNull(nefConfigurationMonitor.getMonteDecryptText());
    assertEquals("qosV2:password_decoded", nefConfigurationMonitor.getQosDecryptText());

    //then also remove qos
    newConfig.remove("af-session-with-qos");
    event = new ConfigurationAlterEventPOJO(NEF_CONFIGURATIONS, null, newConfig);
    nefConfigurationMonitor.handleConfigChangeEvent(event);

    assertNull(nefConfigurationMonitor.getMonteDecryptText());
    assertNull(nefConfigurationMonitor.getQosDecryptText());
  }

}
