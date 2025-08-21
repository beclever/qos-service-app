
package com.vincent.sessionwithqos.util;

import static com.vincent.sessionwithqos.common.constants.Constants.AF_SESSION_WITH_QOS_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.AF_SESSION_WITH_QOS_SUB_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.MONTE_BASE_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.MONTE_SUB_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.SLASH;.ees.common.util.lang.Op;

public class UrlPathGenerator {

  private UrlPathGenerator() {}



  public static String getNefQosPath(String appId, String qosSubId) {
    String path = AF_SESSION_WITH_QOS_BASE_PATH + SLASH + appId + AF_SESSION_WITH_QOS_SUB_PATH;
    return Op.empty(qosSubId) ? path : path + SLASH + qosSubId;
  }

  public static String getNefMontePath(String appId, String monteSubId) {
    String path = MONTE_BASE_PATH + SLASH + appId + MONTE_SUB_PATH;
    return Op.empty(monteSubId) ? path : path + SLASH + monteSubId;
  }
}
