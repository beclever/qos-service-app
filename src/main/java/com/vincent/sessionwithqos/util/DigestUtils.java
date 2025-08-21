
package com.vincent.sessionwithqos.util;

import io.netty.util.internal.StringUtil;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/** Created by Stephen on 2022/4/13. */
@Slf4j
public class DigestUtils {

  private DigestUtils() {}

  public static String md5(String uris) {
    log.debug("invoke md5");
    List<String> sorted = new ArrayList<>(2);
    sorted.add(uris);
    String hash = null;
    try {
      // The hash value is used to hash hosts to short the ip list which is not a security
      // vulnerability
      byte[] md5s = MessageDigest.getInstance("MD5").digest(sorted.toString().getBytes());
      hash = StringUtil.toHexString(md5s);
    } catch (NoSuchAlgorithmException e) {
      // cannot happen
      log.warn("transfer md5 error, reason: {}", e.getMessage());
      if (log.isDebugEnabled()) {
        log.warn("transfer md5 error, reason: ", e);
      }
    }
    log.debug("after md5: {}", hash);
    return hash;
  }
}
