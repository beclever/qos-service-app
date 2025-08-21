
package com.vincent.sessionwithqos.oam.pm;


.ees.common.util.lang.Op;

public class MetricEntity {
  private String name;
  private StreamFlow streamFlow;
  private MetricTags metricTags;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public StreamFlow getStreamFlow() {
    return streamFlow;
  }

  public void setStreamFlow(StreamFlow streamFlow) {
    this.streamFlow = streamFlow;
  }

  public MetricTags getMetricTags() {
    return metricTags;
  }

  public void setMetricTags(MetricTags metricTags) {
    this.metricTags = metricTags;
  }

  public boolean isNeedRecordInternalDuration() {
    return Op.eqAny(streamFlow, StreamFlow.EEESBOUND);
  }
}
