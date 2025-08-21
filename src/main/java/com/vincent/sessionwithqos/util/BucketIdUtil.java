
package com.vincent.sessionwithqos.util;

public class BucketIdUtil {

  private BucketIdUtil() {
  }

  public static final int BUCKET_SIZE = 256;

  public static int getBucketId(String subscriptionId) {
    return Math.floorMod(subscriptionId.hashCode(), BUCKET_SIZE);
  }

}
