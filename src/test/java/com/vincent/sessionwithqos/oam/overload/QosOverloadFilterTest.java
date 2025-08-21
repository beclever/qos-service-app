package com.vincent.sessionwithqos.oam.overload;

import static com.vincent.sessionwithqos.common.constants.Constants.INDIVIDUAL_SUBSCRIPTION_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.SBI_CALLBACK_NEFMONTE_FULL_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.SBI_CALLBACK_NEFQOS_FULL_PATH;
import static com.vincent.sessionwithqos.common.constants.Constants.SUBSCRIPTION_PATH;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.vincent.sessionwithqos.common.support.LatencyCache;
import com.google.common.collect.Lists;
import java.util.List;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;


@RunWith(MockitoJUnitRunner.class)
public class QosOverloadFilterTest {

  @Mock private LatencyCache latencyCache;

  @InjectMocks private QosOverloadFilter qosOverloadFilter;

  @Test
  public void getProtectPaths() {
    List<String> paths = Lists.newArrayList(qosOverloadFilter.getProtectPaths());
    Assert.assertFalse(paths.contains("/actuator"));
    Assert.assertTrue(paths.contains(SUBSCRIPTION_PATH));
    Assert.assertTrue(paths.contains(INDIVIDUAL_SUBSCRIPTION_PATH));
    Assert.assertTrue(paths.contains(SBI_CALLBACK_NEFQOS_FULL_PATH));
    Assert.assertTrue(paths.contains(SBI_CALLBACK_NEFMONTE_FULL_PATH));
  }

  @Test
  public void getInternalLatency() {
    Assert.assertEquals(0, qosOverloadFilter.getInternalLatency("request-id", 10));
    verify(latencyCache, times(1)).getInternalLatency("request-id", 10);
  }
}
