
package com.vincent.sessionwithqos.util;

import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

public class UeIdUtil {

  private UeIdUtil() {}

  public static final Pattern EXTERNAL_ID_PATTERN = Pattern.compile("^extid-[^@]+@[^@]+$");

  public static final Pattern MSISDN_ID_PATTERN = Pattern.compile("^msisdn-[0-9]{5,15}$");

  public static boolean isExternalId(String ueId) {
    return EXTERNAL_ID_PATTERN.matcher(ueId).find();
  }

  public static boolean isMsisdn(String ueId) {
    return MSISDN_ID_PATTERN.matcher(ueId).find();
  }

  public static String getExternalIdFromGpsi(String gpsi) {
    if (StringUtils.hasLength(gpsi) && isExternalId(gpsi)) {
      return gpsi.substring("extid-".length());
    }
    return "";
  }

  public static String getMsisdnFromGpsi(String gpsi) {
    if (StringUtils.hasLength(gpsi) && isMsisdn(gpsi)) {
      return gpsi.substring("msisdn-".length());
    }
    return "";
  }
}
