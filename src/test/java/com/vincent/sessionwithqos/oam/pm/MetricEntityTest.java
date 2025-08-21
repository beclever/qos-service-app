package com.vincent.sessionwithqos.oam.pm;

import org.junit.Assert;
import org.junit.Test;

public class MetricEntityTest {

    @Test
    public void isNeedRecordInternalDuration(){
        MetricEntity entity = new MetricEntity();
        entity.setStreamFlow(StreamFlow.EEESBOUND);
        Assert.assertTrue(entity.isNeedRecordInternalDuration());
        entity.setStreamFlow(StreamFlow.NNEFQOSBOUND);
        Assert.assertFalse(entity.isNeedRecordInternalDuration());
    }
}
