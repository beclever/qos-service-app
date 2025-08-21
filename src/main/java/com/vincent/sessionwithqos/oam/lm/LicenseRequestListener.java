
package com.vincent.sessionwithqos.oam.lm;

.license.client.api.LicenseClient;
import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LicenseRequestListener implements LicenseClient.LicenseListener {

  @Autowired private AlarmHelper alarmHelper;

  @Override
  public void onLicenseFound() {
    log.debug("Find license, cease alarm");
    alarmHelper.ceaseLhAlarm();
  }

  @Override
  public void onLicenseNotFound() {
    log.warn("No license was found, cease alarm");
    alarmHelper.ceaseLhAlarm();
  }

  @Override
  public void onConnectionFailure(Throwable e) {
    log.error("Fail to connect to the license server.");
    alarmHelper.raiseLhAlarm();
  }

  @Override
  public void onNon2xx(int code) {
    log.error("License response with code non2xx: {}", code);
    alarmHelper.raiseLhAlarm();
  }
}
