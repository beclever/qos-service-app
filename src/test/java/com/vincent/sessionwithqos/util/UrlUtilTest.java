package com.vincent.sessionwithqos.util;


import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class UrlUtilTest {
  @Test
  public void normalize() {
    assertEquals("", UrlUtil.normalize(" "));
    assertEquals("", UrlUtil.normalize(null));
    assertEquals("http://test.com:80", UrlUtil.normalize("http://test.com"));
    assertEquals("http://test.com:80/test", UrlUtil.normalize("test.com/test/"));
    assertEquals("http://test.com:443/test", UrlUtil.normalize("https://test.com/test/"));
  }

  @Test
  public void getPath() {
    assertNull(UrlUtil.getPath(" ", null));
    assertNull("", UrlUtil.getPath(null, null));
    assertEquals("/abc", UrlUtil.getPath("test.com", "/abc"));
    assertEquals("/test/", UrlUtil.getPath("http://test.com/test/", null));
    assertEquals("/3gpp-monitoring-event/v1/monConsumerId/subscriptions", UrlUtil.getPath("http://localhost:8201/3gpp-monitoring-event/v1/monConsumerId/subscriptions", null));
  }

}
