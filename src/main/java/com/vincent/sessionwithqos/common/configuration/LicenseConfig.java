

package com.vincent.sessionwithqos.common.configuration;

.license.client.LicenseService;
.license.client.LicenseServiceImpl;
.license.client.api.LicenseClient;
.license.client.api.model.LicenseConfigItem;
import com.vincent.sessionwithqos.oam.lm.LicenseConfigItemsBuilder;
import com.vincent.sessionwithqos.oam.lm.LicenseRequestListener;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class LicenseConfig {

  @Bean
  public LicenseService licenseService() {
    return new LicenseServiceImpl();
  }

  @Bean
  public LicenseClient licenseClient(LicenseService service, LicenseRequestListener listener) {
    LicenseClient licenseClient = service.getClient(loadLicenseConfig());
    licenseClient.registerListener(listener);
    return licenseClient;
  }

  private Map<LicenseConfigItem, String> loadLicenseConfig() {
    return buildBaseLicenseConfig()
        .setLicenseKeyIds(CmConfiguration.getLicenseKeyIds())
        .setLicenseKeyTypes(CmConfiguration.getLicenseKeyTypes())
        .build();
  }

  private LicenseConfigItemsBuilder buildBaseLicenseConfig() {
    return new LicenseConfigItemsBuilder()
        .setLicenseAddress(CmConfiguration.getLicenseAddress())
        .setLicenseProductType(CmConfiguration.getLicenseProductType())
        .setLicenseRequestPeriod(CmConfiguration.getLicenseRequestPeriod())
        .setLicenseValidStatus(CmConfiguration.getLicenseValidStatus())
        .setLchConnectTimeout(CmConfiguration.getLchConnectTimeout())
        .setLchReadTimeout(CmConfiguration.getLchReadTimeout())
        .setLchWriteTimeout(CmConfiguration.getLchWriteTimeout())
        .setServiceName().setLmUrlSuffix(CmConfiguration.getLicenseUrlSuffix());
  }
}
