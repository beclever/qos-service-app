
package com.vincent.sessionwithqos.common.support;

.ees.common.oam.overload.OverloadManager;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.oam.pm.MetricService;
import com.vincent.sessionwithqos.oam.pm.StreamFlow;
import com.vincent.sessionwithqos.oam.pm.label.Resource;
import javax.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class AfSessionWithQosSender extends AbstractWebClientSender {

  @Autowired private MetricService metricService;

  @Autowired private LatencyCache latencyCache;
  @Autowired private OverloadManager overloadManager;

  public AfSessionWithQosSender() {
    super(
        CmConfiguration.getAfQosHttpClientConnectTimeout(),
        CmConfiguration.getAfQosHttpClientSocketTimeout(),
        CmConfiguration.getAfQosHttpClientThreadNumber(),
        "af-qos-client");
  }

  @PostConstruct
  public void init() {
    WebClientMetricRecorder metricRecorder =
        new WebClientMetricRecorder(
            metricService, latencyCache, StreamFlow.NNEFQOSBOUND,
                Resource.NEF_QOS_SUB, overloadManager);
    registerRequestInterceptor(metricRecorder);
    registerResponseInterceptor(metricRecorder);
  }
}
