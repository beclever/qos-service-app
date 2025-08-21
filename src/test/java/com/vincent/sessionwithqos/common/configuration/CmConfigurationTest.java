package com.vincent.sessionwithqos.common.configuration;

import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.APIGW_FORWARD_ENABLE;
import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.SERVICE_API_ROOT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

.ees.common.util.GsonUtil;
import com.vincent.sessionwithqos.common.model.HttpError;
import com.vincent.sessionwithqos.common.model.NefConfigurations;
import com.vincent.sessionwithqos.util.CmConfigurationBuilder;
import com.vincent.jigsaw.configuration.ConfigurationAlterEvent;
import com.vincent.jigsaw.configuration.impl.listener.ConfigurationAlterEventPOJO;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Test;


public class CmConfigurationTest {


  @AfterClass
  public static void afterClass() {
    //reset the value to default value from service loader
    CmConfigurationBuilder.update(APIGW_FORWARD_ENABLE, "" + true);
    CmConfigurationBuilder.update(SERVICE_API_ROOT, "");

    //clean cache so that it can reload value from configuration
    CmConfigurationBuilder.mockFailOverErrorCode(null);
    CmConfigurationBuilder.mockNefConfiguration(null);
  }
  @Test
  public void getLicenseConfig() {
    Assert.assertEquals("vincent-cces-license-handler-ees:8080",CmConfiguration.getLicenseAddress());
    Assert.assertEquals("vincent-ees-sessionwithqos",CmConfiguration.getServiceName());
    Assert.assertEquals("/license-usage/v1/licenses",CmConfiguration.getLicenseUrlSuffix());
    Assert.assertEquals("CCES",CmConfiguration.getLicenseProductType());
    Assert.assertEquals("5",CmConfiguration.getLicenseRequestPeriod());
    Assert.assertEquals("VALID,EXPIRED,VALID_IN_FUTURE",CmConfiguration.getLicenseValidStatus());
    Assert.assertEquals("15",CmConfiguration.getLchConnectTimeout());
    Assert.assertEquals("10",CmConfiguration.getLchReadTimeout());
    Assert.assertEquals("10",CmConfiguration.getLchWriteTimeout());
    Assert.assertEquals("CAPACITY_PEAK,CAPACITY_PEAK",CmConfiguration.getLicenseKeyTypes());
    Assert.assertEquals("FAT1024206/1,FAT1024206/2",CmConfiguration.getLicenseKeyIds());
  }




  @Test
  public void getNefConfigurations() {
    Map<String, Object> nefConfig = buildTestNefConfiguration();
    CmConfiguration.updateCachedNefConfiguration(nefConfig);

    NefConfigurations netConfiguration = CmConfiguration.getNefConfigurations();
    assertEquals(List.of("http://www.site1.com:443", "http://www.site2.com:443"), netConfiguration.getApiRootList());
    assertEquals("id", netConfiguration.getMonteConsumerId());
    assertEquals("pwd", netConfiguration.getMonteConsumerPwd());
    assertEquals("id2", netConfiguration.getQosConsumerId());
    assertEquals("pwd2", netConfiguration.getQosConsumerPwd());
    assertTrue(netConfiguration.isAvailable());

    // test update nefConfiguration cache to null
    CmConfiguration.updateCachedNefConfiguration(null);
    assertNull(CmConfiguration.getNefConfigurations());
    assertTrue(netConfiguration.isAvailable());
    //update cache, confirm cache can work
    CmConfigurationBuilder.mockNefConfiguration(netConfiguration);
    assertEquals("id", netConfiguration.getMonteConsumerId());
    assertTrue(netConfiguration.isAvailable());

    CmConfiguration.updateCachedNefConfiguration(nefConfig);
    netConfiguration = CmConfiguration.getNefConfigurations();
    assertEquals(List.of("http://www.site1.com:443", "http://www.site2.com:443"), netConfiguration.getApiRootList());

    assertEquals("id", netConfiguration.getMonteConsumerId());
    assertEquals("pwd", netConfiguration.getMonteConsumerPwd());
    assertTrue(netConfiguration.isAvailable());

    nefConfig.put("api-root-list", null);
    CmConfiguration.updateCachedNefConfiguration(nefConfig);
    netConfiguration = CmConfiguration.getNefConfigurations();
    assertEquals("id", netConfiguration.getMonteConsumerId());
    assertEquals("pwd", netConfiguration.getMonteConsumerPwd());
    assertEquals("id2", netConfiguration.getQosConsumerId());
    assertEquals("pwd2", netConfiguration.getQosConsumerPwd());
    assertFalse(netConfiguration.isAvailable());
  }

  private static Map buildTestNefConfiguration() {
    String netConfigurationStr =
        "{\n"
            + "  \"api-root-list\": [\n"
            + "    \"https://www.site1.com\", \n"
            + "    \"https://www.site2.com\"\n"
            + "  ],\n"
            + "  \"event-exposure\": {\n"
            + "    \"consumer-id\": \"id\",\n"
            + "    \"consumer-password\": \"pwd\"\n"
            + "  },\n"
            + "  \"af-session-with-qos\": {\n"
            + "    \"consumer-id\": \"id2\",\n"
            + "    \"consumer-password\": \"pwd2\"\n"
            + "  }\n"
            + "}";

    Map nefConfig = GsonUtil.fromJson(netConfigurationStr, Map.class);
    return nefConfig;
  }

  @Test
  public void getFailoverHttpErrorCodes()  {
    List<Map<String, Map<String, String>>> data = new ArrayList<>();
    data.add(Map.of("500", Map.of("cause", "*")));
    data.add(Map.of("503", Map.of("cause", "NF_FAILOVER,SYSTEM_FAILURE")));
    data.add(Map.of("504", Map.of("cause", "*")));

    CmConfiguration.updateFailoverHttpErrorCodes(new ConfigurationAlterEventPOJO(null, null, data));

    Map<String, HttpError> httpErrors = CmConfiguration.getFailoverHttpErrorCodes();

    assertEquals("500", httpErrors.get("500").getErrorCode());
    assertEquals(Set.of("*"), httpErrors.get("500").getCauses());

    assertTrue(httpErrors.get("503").getCauses().contains("NF_FAILOVER"));
    assertTrue(httpErrors.get("503").getCauses().contains("SYSTEM_FAILURE"));
    assertFalse(httpErrors.get("503").getCauses().contains("NF_FAILOVER,SYSTEM_FAILURE"));


    // test failoverHttpErrorCodes cache is set to null, then go to default value.
    CmConfigurationBuilder.mockFailOverErrorCode(null);
    httpErrors = CmConfiguration.getFailoverHttpErrorCodes();
    assertEquals("500", httpErrors.get("500").getErrorCode());
    assertEquals(Set.of("*"), httpErrors.get("500").getCauses());

    // test update failoverHttpErrorCodes cache
    data = List.of(Map.of("503", Map.of("cause", "*")));
    ConfigurationAlterEvent event = new ConfigurationAlterEventPOJO(null, null, data);
    CmConfiguration.updateFailoverHttpErrorCodes(event);
    httpErrors = CmConfiguration.getFailoverHttpErrorCodes();
    assertEquals("503", httpErrors.get("503").getErrorCode());
    assertEquals(Set.of("*"), httpErrors.get("503").getCauses());
    assertNull(httpErrors.get("500"));
  }

  @Test
  public void getSubscriptionSelfAddress() {
    String subId = "subId";
    String serviceApiRoot = "http://example.com";


    CmConfigurationBuilder.update(SERVICE_API_ROOT, "" + serviceApiRoot);
    CmConfigurationBuilder.update(APIGW_FORWARD_ENABLE, "" + true);

    String expected = "http://example.com/hub/eees-session-with-qos/v1/sessions/subId";
    Assert.assertEquals(expected, CmConfiguration.getSubscriptionSelfAddress(subId));

    CmConfigurationBuilder.update(APIGW_FORWARD_ENABLE, "" + false);

    expected = "http://example.com/eees-session-with-qos/v1/sessions/subId";
    Assert.assertEquals(expected, CmConfiguration.getSubscriptionSelfAddress(subId));
  }
}
