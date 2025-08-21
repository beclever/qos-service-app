package com.vincent.sessionwithqos.oam.lm;

import static org.junit.Assert.fail;
import static org.mockito.Mockito.when;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;

@RunWith(MockitoJUnitRunner.class)
public class LicenseFilterTest {

  @Mock
  private WebFilterChain chain;
  @Mock
  private LicenseHelper licenseHelper;
  @InjectMocks
  LicenseFilter licenseFilter;

  @Test
  public void filterTest(){
    when(licenseHelper.hasInvalidLicense()).thenReturn(true);
    //path not match
    String accessUrl = "http://localhost:8080/eees-session-with-qos/v1/sessions/xxx/xxx";
    MockServerWebExchange serverWebExchange =
        MockServerWebExchange.from(
            MockServerHttpRequest.get(accessUrl));
    licenseFilter.filter(serverWebExchange, chain);

    //create qos
    accessUrl = "http://localhost:8080/eees-session-with-qos/v1/sessions";
    serverWebExchange = MockServerWebExchange.from(MockServerHttpRequest.get(accessUrl));
    try {
      licenseFilter.filter(serverWebExchange, chain);
      fail();
    } catch(LicenseErrorException e){
      Assert.assertEquals("License is not found", e.getMessage());
    }

    //update/delete qos
    accessUrl = "http://localhost:8080/eees-session-with-qos/v1/sessions/xxx";
    serverWebExchange = MockServerWebExchange.from(MockServerHttpRequest.get(accessUrl));
    try {
      licenseFilter.filter(serverWebExchange, chain);
      fail();
    } catch(LicenseErrorException e){
      Assert.assertEquals("License is not found", e.getMessage());
    }

    //monte callback
    accessUrl = "http://localhost:8080/sessionwithqos/callback/v1/nef-monte/easId/eesQoSSubId";
    serverWebExchange = MockServerWebExchange.from(MockServerHttpRequest.get(accessUrl));
    try {
      licenseFilter.filter(serverWebExchange, chain);
      fail();
    } catch(LicenseErrorException e){
      Assert.assertEquals("License is not found", e.getMessage());
    }

    //qos callback
    accessUrl = "http://localhost:8080/sessionwithqos/callback/v1/nef-qos/easId/eesQoSSubId";
    serverWebExchange = MockServerWebExchange.from(MockServerHttpRequest.get(accessUrl));
    try {
      licenseFilter.filter(serverWebExchange, chain);
      fail();
    } catch(LicenseErrorException e){
      Assert.assertEquals("License is not found", e.getMessage());
    }

    //readiness
    accessUrl = "http://localhost:8080/actuator/health/liveness";
    serverWebExchange = MockServerWebExchange.from(MockServerHttpRequest.get(accessUrl));
    try {
      licenseFilter.filter(serverWebExchange, chain);
    } catch(LicenseErrorException e){
      fail();
    }

    //no exception
    when(licenseHelper.hasInvalidLicense()).thenReturn(false);
    licenseFilter.filter(serverWebExchange, chain);
  }
}
