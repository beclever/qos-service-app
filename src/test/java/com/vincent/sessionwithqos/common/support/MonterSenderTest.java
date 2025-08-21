package com.vincent.sessionwithqos.common.support;

import org.junit.Assert;
import org.junit.Test;

public class MonterSenderTest {

    @Test
    public void init(){
        MonteSender sender = new MonteSender();
        sender.init();
        Assert.assertEquals(1, sender.requestInterceptors.size());
        Assert.assertEquals(1, sender.responseInterceptors.size());
        Assert.assertTrue(sender.responseInterceptors.get(0) instanceof WebClientMetricRecorder);
        Assert.assertTrue(sender.requestInterceptors.get(0) instanceof WebClientMetricRecorder);
    }
}
