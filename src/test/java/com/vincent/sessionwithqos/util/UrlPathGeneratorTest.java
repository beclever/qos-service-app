package com.vincent.sessionwithqos.util;

import org.junit.Assert;
import org.junit.Test;

public class UrlPathGeneratorTest {

  private String subId = "subId";
  private final String appId = "appId";


  @Test
  public void nefQosPath() {
    String postPath =
        "/3gpp-as-session-with-qos/v1/" + appId + "/subscriptions";
    Assert.assertEquals(postPath, UrlPathGenerator.getNefQosPath(appId, null));

    String deletePath =
        "/3gpp-as-session-with-qos/v1/" + appId + "/subscriptions/" + subId;
    Assert.assertEquals(deletePath, UrlPathGenerator.getNefQosPath(appId, subId));
  }

  @Test
  public void nefMontePath() {
    String postPath =
        "/3gpp-monitoring-event/v1/" + appId + "/subscriptions";
    Assert.assertEquals(postPath, UrlPathGenerator.getNefMontePath(appId, null));

    String deletePath =
        "/3gpp-monitoring-event/v1/" + appId + "/subscriptions/" + subId;
    Assert.assertEquals(deletePath, UrlPathGenerator.getNefMontePath(appId, subId));
  }
}