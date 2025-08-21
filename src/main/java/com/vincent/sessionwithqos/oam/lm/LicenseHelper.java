package com.vincent.sessionwithqos.oam.lm;

import com.vincent.license.client.api.LicenseClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class LicenseHelper {

  @Autowired
  private LicenseClient licenseClient;

  public boolean connect2LmSuccessOnce() {
    return licenseClient.getLastLicenseResponse() != null;
  }

  public boolean hasInvalidLicense() {
    return !licenseClient.haveValidLicense();
  }


}
