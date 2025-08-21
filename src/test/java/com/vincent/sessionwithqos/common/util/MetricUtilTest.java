package com.vincent.sessionwithqos.common.util;

import io.micrometer.core.instrument.Tag;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static com.vincent.sessionwithqos.oam.pm.MetricConstants.*;

public class MetricUtilTest {

    @Test
    public void getTags(){
        List<Tag> tags = new ArrayList<>();
        tags = MetricUtil.getTags("POST", "NEF_QOS_SUB");
        Assert.assertEquals(3, tags.size());
        Assert.assertEquals(Tag.of(LABEL_OP, "POST"),  tags.get(0));
        Assert.assertEquals(Tag.of(LABEL_RESOURCE, "NEF_QOS_SUB"),  tags.get(1));
        Assert.assertEquals(Tag.of(LABEL_SERVICE, SERVICE_TAG),  tags.get(2));

        tags = MetricUtil.getTags("PATCH", "NEF_QOS_NOTIFY");
        Assert.assertEquals(3, tags.size());
        Assert.assertEquals(Tag.of(LABEL_OP, "PATCH"),  tags.get(0));
        Assert.assertEquals(Tag.of(LABEL_RESOURCE, "NEF_QOS_NOTIFY"),  tags.get(1));
        Assert.assertEquals(Tag.of(LABEL_SERVICE, SERVICE_TAG),  tags.get(2));

        tags = MetricUtil.getTags("PUT", "NEF_MONTE_SUB");
        Assert.assertEquals(3, tags.size());
        Assert.assertEquals(Tag.of(LABEL_OP, "PUT"),  tags.get(0));
        Assert.assertEquals(Tag.of(LABEL_RESOURCE, "NEF_MONTE_SUB"),  tags.get(1));
        Assert.assertEquals(Tag.of(LABEL_SERVICE, SERVICE_TAG),  tags.get(2));

        tags = MetricUtil.getTags("DELETE", "NEF_MONTE_NOTIFY");
        Assert.assertEquals(3, tags.size());
        Assert.assertEquals(Tag.of(LABEL_OP, "DELETE"),  tags.get(0));
        Assert.assertEquals(Tag.of(LABEL_RESOURCE, "NEF_MONTE_NOTIFY"),  tags.get(1));
        Assert.assertEquals(Tag.of(LABEL_SERVICE, SERVICE_TAG),  tags.get(2));

        tags = MetricUtil.getTags("POST", "QOS_SUB");
        Assert.assertEquals(2, tags.size());
        Assert.assertEquals(Tag.of(LABEL_OP, "POST"),  tags.get(0));
        Assert.assertEquals(Tag.of(LABEL_RESOURCE, "QOS_SUB"),  tags.get(1));
    }

}
