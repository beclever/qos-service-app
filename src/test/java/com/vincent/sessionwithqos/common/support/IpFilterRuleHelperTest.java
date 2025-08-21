package com.vincent.sessionwithqos.common.support;

import com.vincent.sessionwithqos.model.SessionWithQoS;
import com.vincent.sessionwithqos.model.SessionWithQosContext;
import com.vincent.sessionwithqos.model.SessionWithQosPatch;
import com.vincent.sessionwithqos.model.SessionWithQosPatchContext;
import com.vincent.sessionwithqos.util.JsonUtil;
import java.util.ArrayList;
import java.util.List;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class IpFilterRuleHelperTest {

  @InjectMocks private IpFilterRuleHelper ipFilterRuleHelper;

  @Test
  public void replaceSrcIpByUeIpTest0() {
    SessionWithQosContext context = getSessionWithQosContext();
    context = ipFilterRuleHelper.replaceSrcIpByUeIp(context);
    for (String flowDesc : context.getRequest().getIpFlows()) {
      String[] fields = flowDesc.split(" ");
      Assert.assertTrue(fields.length < 10);
      if ("in".equals(fields[1])) {
        Assert.assertEquals("110.110.110.110", fields[4]);
      }
      if ("out".equals(fields[1])) {
        if ("to".equals(fields[5])) {
          Assert.assertEquals("110.110.110.110", fields[6]);
        } else {
          Assert.assertEquals("110.110.110.110", fields[7]);
        }
      }
    }
  }

  @Test
  public void replaceSrcIpByUeIpTest1() {
    SessionWithQosPatchContext context = getSessionWithQosPatchContext();
    SessionWithQoS sessionWithQoS = new SessionWithQoS();
    sessionWithQoS.setUeIpv6Addr("a001:1000:6:0:0:0:0:1000");
    SessionWithQosPatch request = JsonUtil.toJavaObj(context.getRequest(), SessionWithQosPatch.class);
    ipFilterRuleHelper.replaceSrcIpByUeIp(request, sessionWithQoS);
    for (String flowDesc : request.getIpFlows()) {
      String[] fields = flowDesc.split(" ");
      Assert.assertTrue(fields.length < 10);
      if ("in".equals(fields[1])) {
        Assert.assertEquals("a001:1000:6:0:0:0:0:1000", fields[4]);
      }
      if ("out".equals(fields[1])) {
        if ("to".equals(fields[5])) {
          Assert.assertEquals("a001:1000:6:0:0:0:0:1000", fields[6]);
        } else {
          Assert.assertEquals("a001:1000:6:0:0:0:0:1000", fields[7]);
        }
      }
    }
  }

  private SessionWithQosContext getSessionWithQosContext() {
    SessionWithQosContext context = new SessionWithQosContext();
    SessionWithQoS sessionWithQoS = new SessionWithQoS();
    context.setRequest(sessionWithQoS);
    sessionWithQoS.setIpFlows(getIpFlows());
    sessionWithQoS.setUeIpv4Addr("110.110.110.110");
    return context;
  }

  private SessionWithQosPatchContext getSessionWithQosPatchContext() {
    SessionWithQosPatchContext context = new SessionWithQosPatchContext();
    SessionWithQosPatch sessionWithQosPatch = new SessionWithQosPatch();
    sessionWithQosPatch.setIpFlows(getIpFlows());
    context.setRequest(JsonUtil.toJsonNode(sessionWithQosPatch));
    return context;
  }

  private List<String> getIpFlows() {
    List<String> ipFlows = new ArrayList<>();
    ipFlows.add("permit in 6 from 10.10.20.1 2000 to 132.120.21.1 80");
    ipFlows.add("deny in 6 from 10.10.20.1 2000 to 132.120.21.1 80");
    ipFlows.add("permit out 6 from 10.10.30.1 3000 to 132.120.22.1 80");
    ipFlows.add("deny out 6 from 10.10.30.1 3000 to 132.120.22.1 80");
    ipFlows.add("permit out 5 from 10.10.30.1 3000 to 132.120.22.1 80");
    ipFlows.add("permit in ip from 10.10.20.1 2000 to 132.120.21.1 80");
    ipFlows.add("permit in 6 from 192.0.2.10/24 2000 to 132.120.21.1 80");
    ipFlows.add("permit in 6 from a001:1000:6:0:0:0:0:1004 2000 to 132.120.21.1 80");
    ipFlows.add("permit in 6 from a001:1000:6:0:0:0:0:1004/64 2000 to 132.120.21.1 80");
    ipFlows.add("permit out 5 from 10.10.30.1 3000,3001 to 132.120.22.1 80");
    ipFlows.add("permit out 5 from 10.10.30.1 3000-3012 to 132.120.22.1 80");
    ipFlows.add("permit out 5 from 10.10.30.1 2000,2002,3000-3012 to 132.120.22.1 80");
    ipFlows.add("permit out 5 from 10.10.30.1 to 132.120.22.1 80");
    ipFlows.add("permit in 6 from 192.0.2.10/24 2000 to 132.120.21.1/24 80");
    ipFlows.add("permit in 6 from a001:1000:6:0:0:0:0:1004 2000 to a001:1000:6:0:0:0:0:8004 80");
    ipFlows.add(
        "permit in 6 from a001:1000:6:0:0:0:0:1004/64 2000 to a001:1000:6:0:0:0:0:8004/64 80");
    ipFlows.add("permit out 5 from 10.10.30.1 2000 to 132.120.22.1 80,81");
    ipFlows.add("permit out 5 from 10.10.30.1 2000,2001 to 132.120.22.1 80-88");
    ipFlows.add("permit out 5 from 10.10.30.1 2000,2001 to 132.120.22.1 80-88,90");
    ipFlows.add("permit out 5 from 10.10.30.1 to 132.120.22.1");
    ipFlows.add("permit in 6 from 10.10.20.1 2000 to 132.120.21.1 80 flag ssrr mss");
    ipFlows.add("permit out 5 from 10.10.30.1 to 132.120.22.1 80 flag ssrr mss");
    ipFlows.add("permit out 5 from 10.10.30.1 to 132.120.22.1 flag ssrr mss");
    ipFlows.add("permit out 5 from 10.10.30.1 to 132.120.22.1 80,81 flag ssrr mss");
    ipFlows.add("permit out 5 from 10.10.30.1 to 132.120.22.1 80-88 flag ssrr mss");
    ipFlows.add("permit out 5 from 10.10.30.1 2000,2001 to 132.120.22.1 80-88,90 flag ssrr mss");
    return ipFlows;
  }
}
