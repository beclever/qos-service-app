

package com.vincent.sessionwithqos.oam.lm;

.license.client.api.model.LicenseConfigItem;
import com.vincent.sessionwithqos.common.constants.Constants;
import java.util.EnumMap;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class LicenseConfigItemsBuilder {

  private final Map<LicenseConfigItem, String> properties = new EnumMap<>(LicenseConfigItem.class);

  private void put(LicenseConfigItem item, String cf) {
    if (StringUtils.isBlank(cf)) {
      return;
    }
    properties.put(item, cf);
  }

  public LicenseConfigItemsBuilder setLicenseAddress(String licenseAddress) {
    this.put(LicenseConfigItem.ADDRESS, licenseAddress);
    return this;
  }

  public LicenseConfigItemsBuilder setLicenseProductType(String licenseProductType) {
    this.put(LicenseConfigItem.PRODUCT_TYPE, licenseProductType);
    return this;
  }

  public LicenseConfigItemsBuilder setLicenseRequestPeriod(String licenseRequestPeriod) {
    this.put(LicenseConfigItem.DEFAULT_REQUEST_PERIOD_AS_SECONDS, licenseRequestPeriod);
    return this;
  }

  public LicenseConfigItemsBuilder setLicenseValidStatus(String licenseValidStatus) {
    this.put(LicenseConfigItem.VALID_STATUS, licenseValidStatus);
    return this;
  }

  public LicenseConfigItemsBuilder setLicenseKeyIds(String licenseKeyIds) {
    this.put(LicenseConfigItem.KEY_ID, licenseKeyIds);
    return this;
  }

  public LicenseConfigItemsBuilder setLicenseKeyTypes(String keyTypes) {
    this.put(LicenseConfigItem.KEY_TYPE, keyTypes);
    return this;
  }

  public LicenseConfigItemsBuilder setLchConnectTimeout(String connectTimeout) {
    this.put(LicenseConfigItem.HTTP_CONNECT_TIMEOUT, connectTimeout);
    return this;
  }

  public LicenseConfigItemsBuilder setLchReadTimeout(String licenseReadTimeout) {
    this.put(LicenseConfigItem.HTTP_READ_TIMEOUT, licenseReadTimeout);
    return this;
  }

  public LicenseConfigItemsBuilder setLchWriteTimeout(String licenseWriteTimeout) {
    this.put(LicenseConfigItem.HTTP_WRITE_TIMEOUT, licenseWriteTimeout);
    return this;
  }

  public LicenseConfigItemsBuilder setServiceName() {
    this.put(LicenseConfigItem.SERVICE_NAME, Constants.QOS_SERVICE_NAME);
    return this;
  }

  public LicenseConfigItemsBuilder setLmUrlSuffix(String lmUrlSuffix) {
    this.put(LicenseConfigItem.URL_SUFFIX, lmUrlSuffix);
    return this;
  }

  public Map<LicenseConfigItem, String> build() {
    return properties;
  }
}
