package com.vincent.sessionwithqos.common.support;

.ees.common.oam.overload.OverloadManager;
import com.vincent.sessionwithqos.oam.pm.MetricService;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class AfSessionWithQosSenderTest {
    @InjectMocks
    AfSessionWithQosSender sender;

    @Mock
    private MetricService metricService;
    @Mock
    private LatencyCache latencyCache;
    @Mock
    private OverloadManager overloadManager;
    @Before
    public void setup() {

    }

    @Test
    public void init(){

        sender.init();
        Assert.assertEquals(1, sender.requestInterceptors.size());
        Assert.assertEquals(1, sender.responseInterceptors.size());
        Assert.assertTrue(sender.responseInterceptors.get(0) instanceof WebClientMetricRecorder);
        Assert.assertTrue(sender.requestInterceptors.get(0) instanceof WebClientMetricRecorder);
    }
}
