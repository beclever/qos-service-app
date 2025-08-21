
package com.vincent.sessionwithqos.oam.lm;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.vincent.sessionwithqos.oam.fm.AlarmHelper;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class LicenseRequestListenerTest {

  @InjectMocks LicenseRequestListener licenseRequestListener;
  @Mock
  AlarmHelper alarmHelper;


  @Test
  public void testOnLicenseFound() {
    licenseRequestListener.onLicenseFound();
    verify(alarmHelper,   times(1)).ceaseLhAlarm();
  }

  @Test
  public void testOnLicenseNotFound() {
    licenseRequestListener.onLicenseNotFound();
    verify(alarmHelper,   times(1)).ceaseLhAlarm();
  }

  @Test
  public void testOnConnectionFailure() {
    licenseRequestListener.onConnectionFailure(new Exception());
    verify(alarmHelper,   times(1)).raiseLhAlarm();
  }

  @Test
  public void testOnNon2xx() {
    licenseRequestListener.onNon2xx(400);
    verify(alarmHelper,   times(1)).raiseLhAlarm();
  }
}
