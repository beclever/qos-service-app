package com.vincent.sessionwithqos.access.support;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.StringTokenizer;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.validator.routines.InetAddressValidator;

@Slf4j
public class IpAddressValidateUtil {

  private static final InetAddressValidator ADDRESS_VALIDATOR = InetAddressValidator.getInstance();
  private static final int PORT_MIN = 0;
  private static final int PORT_MAX = 65535;

  private IpAddressValidateUtil() {}

  public static boolean isValid(String ipAddr) {
    int p = ipAddr.indexOf('/');
    if (p < 0) {
      return ADDRESS_VALIDATOR.isValid(ipAddr);
    }
    String addrString = ipAddr.substring(0, p);
    String maskString = ipAddr.substring(p + 1);

    try {
      InetAddress addr = InetAddress.getByName(addrString);

      int mask;
      if (maskString.indexOf('.') < 0) {
        mask = parseInt(maskString);
      } else {
        mask = getNetMask(maskString);
        if (addr instanceof Inet6Address) {
          mask += 96;
        }
      }
      if (mask < 0) {
        log.warn("Invalid mask length used:{}", maskString);
        return false;
      }
      return isValid(addr, mask);
    } catch (Exception e) {
      return false;
    }
  }

  private static boolean isValid(InetAddress baseAddress, int cidrMask) {
    if (cidrMask < 0) {
      return false;
    }
    if (baseAddress instanceof Inet4Address) {
      return cidrMask <= 32;
    }
    // IPv6.
    return cidrMask <= 128;
  }

  private static int getNetMask(String netMask) {
    StringTokenizer nm = new StringTokenizer(netMask, ".");
    int i = 0;
    int[] maskArray = new int[4];
    while (nm.hasMoreTokens()) {
      maskArray[i] = Integer.parseInt(nm.nextToken());
      i++;
    }
    int mask = 0;
    for (i = 0; i < 4; i++) {
      mask += Integer.bitCount(maskArray[i]);
    }
    return mask;
  }

  private static int parseInt(String intStr) {
    Integer res;
    if (intStr == null) {
      return -1;
    }
    try {
      res = Integer.decode(intStr);
    } catch (Exception e) {
      res = -1;
    }
    return res;
  }

  public static boolean isValidPort(String portStr) {
    if (!StringUtils.isNumvincent(portStr)) {
      return false;
    }
    int port = parseInt(portStr);

    return port > PORT_MIN && port <= PORT_MAX;
  }
}
