
package com.vincent.sessionwithqos.util;


import java.util.UUID;

public class UuidUtils {

  // According to RFC4122, UUID timestamp is  100-nanoseconds intervals since 15 October 1582
  private static final long NUM_100NS_INTERVALS_SINCE_UUID_EPOCH = 0x01b21dd213814000L;

  private UuidUtils() {
    // Utility class
  }

  /**
   * Generate Unix timestamp from UUID timestamp.
   *
   * @param uuid uuid
   * @return Unix timestamp
   */
  public static long getTimestampFromUuid(UUID uuid) {
    return (uuid.timestamp() - NUM_100NS_INTERVALS_SINCE_UUID_EPOCH) / 10000;
  }
}
