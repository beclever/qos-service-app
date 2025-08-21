package com.vincent.sessionwithqos.util;

import com.vincent.ees.common.util.HttpUrlUtil;
import com.vincent.ees.common.util.lang.Op;
import java.net.URL;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

@Slf4j
public class UrlUtil {

  private static final String HTTP_PREFIX = "http://";
  private static final String HTTPS_PREFIX = "https://";
  public static final String SLASH = "/";

  private UrlUtil() {}

  public static String normalize(String url) {
    String normalizedUrl = Op.of(url, "").trim();
    if (!StringUtils.startsWithAny(normalizedUrl, HTTP_PREFIX, HTTPS_PREFIX)) {
      normalizedUrl = HTTP_PREFIX + normalizedUrl;
    }
    if (!HttpUrlUtil.isValid(normalizedUrl)) {
      log.error("Invalid url {}.", url);
      return "";
    }
    return HttpUrlUtil.normalizeRootUrl(normalizedUrl);
  }

  /**
   * A quick way to return the path in url, it will return null when the url is invalid.
   * 
   */
  public static String getPath(String value, String defaultValue) {
    try {
      return new URL(value).getPath();
    } catch (Exception e) { //NOSONAR
      return defaultValue;
    }
  }
}
