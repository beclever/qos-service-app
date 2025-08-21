
package com.vincent.sessionwithqos.common.support;

import com.vincent.sessionwithqos.model.IpFilterRule;
import com.vincent.sessionwithqos.model.IpFilterRule.Address;
import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatch;
import com.vincent.nef.pseudonymize.model.AnonymizationEnum;
import com.vincent.nef.pseudonymize.util.PdpHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * Please refer to 29.558 -> 29.514 -> RFC6733 for definition of IPFilterRule. And Refer to clause
 * 5.3.8 of 29.214 for encoding. Option fields are not included.
 */
@Slf4j
@Component
public class IpFilterRuleHelper {
  private static final int OFFSET_0 = 0;
  private static final int OFFSET_1 = 1;
  private static final int OFFSET_2 = 2;
  private static final int OFFSET_3 = 3;
  private static final int OFFSET_4 = 4;
  private static final int OFFSET_5 = 5;
  private static final int OFFSET_6 = 6;
  private static final int OFFSET_7 = 7;
  private static final int OFFSET_8 = 8;
  private static final int LENGTH_7 = 7;
  private static final int LENGTH_8 = 8;
  private static final Pattern NUMBER_PATTERN = Pattern.compile("^\\d+");
  private static final String FROM = "from";
  private static final String TO = "to";
  public static final String OUT = "out";
  public static final String IN = "in";
  private static final String EMPTY = "";
  private static final String BLANK = " ";

  public SessionWithQosContext replaceSrcIpByUeIp(SessionWithQosContext context) {
    SessionWithQoS sessionWithQoS = context.getRequest();
    String ueIp = getUeIp(sessionWithQoS);
    if (StringUtils.isEmpty(ueIp)) {
      return context;
    }
    sessionWithQoS.setIpFlows(replaceEachSrcIp(sessionWithQoS.getIpFlows(), ueIp));
    if (log.isDebugEnabled()) {
      log.debug("After source ip replace, sessionWithQos: {}", PdpHelper.protect(sessionWithQoS));
    }
    return context;
  }

  public void replaceSrcIpByUeIp(
      SessionWithQosPatch sessionWithQosPatch, SessionWithQoS sessionWithQoS) {
    String ueIp = getUeIp(sessionWithQoS);
    if (StringUtils.isEmpty(ueIp)) {
      return;
    }
    sessionWithQosPatch.setIpFlows(replaceEachSrcIp(sessionWithQosPatch.getIpFlows(), ueIp));
    if (log.isDebugEnabled()) {
      log.debug(
          "After source ip replace, ueIp: {}, SessionWithQosPatch: {}",
          PdpHelper.protect(AnonymizationEnum.REMOVE, ueIp),
          PdpHelper.protect(sessionWithQoS));
    }
  }

  private List<String> replaceEachSrcIp(List<String> originalIpFlows, String ueIp) {
    List<String> replaceIpFlows = new ArrayList<>();
    for (String flowDesc : originalIpFlows) {
      IpFilterRule ipFilterRule = parse(flowDesc);
      if (null == ipFilterRule) {
        continue;
      }
      if (OUT.equals(ipFilterRule.getDir())) {
        ipFilterRule.getDst().setHost(ueIp);
      }
      if (IN.equals(ipFilterRule.getDir())) {
        ipFilterRule.getSrc().setHost(ueIp);
      }
      replaceIpFlows.add(ipFilterRule.toString());
    }
    return replaceIpFlows;
  }

  private String getUeIp(SessionWithQoS sessionWithQoS) {
    return sessionWithQoS.getUeIpv4Addr() == null
        ? sessionWithQoS.getUeIpv6Addr()
        : sessionWithQoS.getUeIpv4Addr();
  }

  /**
   * Parse flow description string to object IpFilterRule
   *
   * @param flowDesc flow description string, format: action dir proto from src to dst [options]
   * @return IpFilterRule
   */
  public static IpFilterRule parse(String flowDesc) {
    if (StringUtils.isEmpty(flowDesc)) {
      return null;
    }
    // According to rfc6733 fields are separated by blank in flow description string
    String[] fields = flowDesc.trim().split(BLANK);
    // Offset of "from" is always 3 of a valid flow desc
    if (!FROM.equals(fields[OFFSET_3])) {
      return null;
    }
    IpFilterRule ipFilterRule = new IpFilterRule();
    // action, dir, proto are fixed at offset 0,1,2 of a valid flow desc
    ipFilterRule.setAction(fields[OFFSET_0]);
    ipFilterRule.setDir(fields[OFFSET_1]);
    ipFilterRule.setProto(fields[OFFSET_2]);
    // The offset of "to" must be 5 or 6 of a valid flow desc
    if (TO.equals(fields[OFFSET_5])) {
      // The offset of "to" is 5 indicates that src without port
      ipFilterRule.setSrc(new Address(fields[OFFSET_4], EMPTY));
      if (fields.length > LENGTH_7 && NUMBER_PATTERN.matcher(fields[OFFSET_7]).find()) {
        // dst with port
        ipFilterRule.setDst(new Address(fields[OFFSET_6], fields[OFFSET_7]));
      } else {
        // dst without port
        ipFilterRule.setDst(new Address(fields[OFFSET_6], EMPTY));
      }
    } else {
      // The offset of "to" is 6 indicates that src with port
      ipFilterRule.setSrc(new Address(fields[OFFSET_4], fields[OFFSET_5]));
      if (fields.length > LENGTH_8 && NUMBER_PATTERN.matcher(fields[OFFSET_8]).find()) {
        // dst with port
        ipFilterRule.setDst(new Address(fields[OFFSET_7], fields[OFFSET_8]));
      } else {
        // dst without port
        ipFilterRule.setDst(new Address(fields[OFFSET_7], EMPTY));
      }
    }
    return ipFilterRule;
  }
}
