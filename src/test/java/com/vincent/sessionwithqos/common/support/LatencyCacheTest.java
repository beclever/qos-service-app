
package com.vincent.sessionwithqos.common.support;

.ees.common.oam.overload.OverloadCmConfiguration;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class LatencyCacheTest {
  private static final long TEST_TIMESTAMP = System.currentTimeMillis();
  @InjectMocks private LatencyCache latencyCache;
  @Mock
  private OverloadCmConfiguration overloadCmConfiguration;

  @Before
  public void setup() {
    Mockito.when(overloadCmConfiguration.getMaxConcurrentRequestSent()).thenReturn(10);
    latencyCache.init();
  }

  @Test
  public void cacheTest() {
    Assert.assertEquals(0, latencyCache.getTotalExternalLatency("trace-id-1"));
    Assert.assertEquals(0, latencyCache.getValue(null).get());
    latencyCache.addLatency("trace-id-1", 10);
    Assert.assertEquals(10, latencyCache.getTotalExternalLatency("trace-id-1"));
    latencyCache.addLatency("trace-id-1", 15);
    Assert.assertEquals(25, latencyCache.getTotalExternalLatency("trace-id-1"));

    Assert.assertEquals(5, latencyCache.getInternalLatency("trace-id-1", 30));

    latencyCache.invalidate("trace-id-1");
    Assert.assertEquals(0, latencyCache.getTotalExternalLatency("trace-id-1"));

    latencyCache.addLatency("trace-id-1", 100);
    Assert.assertEquals(100, latencyCache.getTotalExternalLatency("trace-id-1"));
  }
}
