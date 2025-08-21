
package com.vincent.sessionwithqos.common.configuration;


import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.NEF_CONFIGURATIONS;

.common.kms.VaultHelper;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.jigsaw.configuration.ConfigurationAlterEvent;
import com.vincent.jigsaw.configuration.ConfigurationAlterationListener;
import java.util.Map;
import javax.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class NefConfigurationMonitor {

  private String cachedMonteCipherText;
  private String cachedMonteDecryptText;

  private String cachedQosCipherText;
  private String cachedQosDecryptText;

  @Autowired private VaultHelper vaultHelper;

  @PostConstruct
  public void init() {
    registerAlterListener();

    //init the value to reduce concurrent issue.
    if (getNefConfigurations() != null) {
      getMonteDecryptText();
      getQosDecryptText();
    }
  }

  private void registerAlterListener() {
    log.info("Register listener for configuration changes, listen path: {}", NEF_CONFIGURATIONS);
    CmConfiguration.registerAlterListener(
        new ConfigurationAlterationListener() {
          @Override
          public String[] monitorPaths() {
            return new String[] {NEF_CONFIGURATIONS};
          }

          @Override
          public void onChange(ConfigurationAlterEvent event) {
            handleConfigChangeEvent(event);
          }
        });
  }

  protected void handleConfigChangeEvent(ConfigurationAlterEvent event) {
    Map<String, Object> data = (Map<String, Object>) event.getNewConfig();
    NefConfigurations nefConfig = CmConfiguration.updateCachedNefConfiguration(data);
    if (Op.empty(nefConfig)) {
      log.warn("Cannot find valid NefConfigurations from event");
      return;
    }
    updateDecryptText(nefConfig);
  }

  protected void updateDecryptText(NefConfigurations nefConfig) {
    // cache for Qos
    if (Op.notEq(nefConfig.getQosConsumerPwd(), cachedQosCipherText)) {
      cachedQosCipherText = nefConfig.getQosConsumerPwd();
      cachedQosDecryptText = decryptByKms(nefConfig.getQosConsumerPwd());
    }

    // cache for Monte
    if (Op.notEq(nefConfig.getMonteConsumerPwd(), cachedMonteCipherText)) {
      cachedMonteCipherText = nefConfig.getMonteConsumerPwd();
      cachedMonteDecryptText = decryptByKms(nefConfig.getMonteConsumerPwd());
    }
  }

  /**
   * There's potential concurrent access issue to make some thread read null value.
   */
  public String getMonteDecryptText() {
    cachedMonteCipherText = getMonteConsumerPassword();
    if (cachedMonteDecryptText == null && cachedMonteCipherText != null) {
      cachedMonteDecryptText = decryptByKms(cachedMonteCipherText);
    }
    return cachedMonteDecryptText;
  }

  public String getQosDecryptText() {
    cachedQosCipherText = getQosConsumerPassword();
    if (cachedQosDecryptText == null && cachedQosCipherText != null) {
      cachedQosDecryptText = decryptByKms(cachedQosCipherText);
    }
    return cachedQosDecryptText;
  }

  protected String decryptByKms(String cipherText) {
    try {
      return vaultHelper.decrypt(cipherText);
    } catch (Exception e) {
      log.error("Decrypt cipher text by KMS failed, cause: {}", e.getMessage());
      if (log.isDebugEnabled()) {
        log.error("DecryptException info: ", e);
      }
    }
    return null;
  }

  public String getQosConsumerId() {
    return getNefConfigurations().getQosConsumerId();
  }

  public String getQosConsumerPassword() {
    return getNefConfigurations().getQosConsumerPwd();
  }

  public String getMonteConsumerId() {
    return getNefConfigurations().getMonteConsumerId();
  }

  public String getMonteConsumerPassword() {
    return getNefConfigurations().getMonteConsumerPwd();
  }

  protected NefConfigurations getNefConfigurations() {
    return CmConfiguration.getNefConfigurations();
  }
}
