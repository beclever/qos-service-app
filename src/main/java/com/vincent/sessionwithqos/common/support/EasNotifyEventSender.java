package com.vincent.sessionwithqos.common.support;

import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.getEasNotifyHttpClientConnectTimeout;
import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.getEasNotifyHttpClientSocketTimeout;
import static com.vincent.sessionwithqos.common.configuration.CmConfiguration.getEasNotifyHttpClientThreadNumber;

.ees.common.oam.overload.OverloadManager;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.support.model.ClientRequest;
import com.vincent.sessionwithqos.oam.pm.MetricService;
import com.vincent.sessionwithqos.oam.pm.StreamFlow;
import com.vincent.sessionwithqos.oam.pm.label.Resource;
import com.vincent.nef.http.HttpRequest;
import javax.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class EasNotifyEventSender extends AbstractWebClientSender {

  @Autowired
  private MetricService metricService;

  @Autowired
  private LatencyCache latencyCache;

  @Autowired private OverloadManager overloadManager;

  private String proxyHost;
  private int proxyPort;

  public EasNotifyEventSender() {
    super(getEasNotifyHttpClientConnectTimeout(), getEasNotifyHttpClientSocketTimeout(),
        getEasNotifyHttpClientThreadNumber(), "eas-notify-client");
  }

  @PostConstruct
  public void init() {
    WebClientMetricRecorder metricRecorder =
            new WebClientMetricRecorder(
                    metricService, latencyCache, StreamFlow.EEESBOUND,
                    Resource.QOS_NOTIFY, overloadManager);
    registerRequestInterceptor(metricRecorder);
    registerResponseInterceptor(metricRecorder);

    if (CmConfiguration.isApigmForwardEnable()) {
      proxyHost = CmConfiguration.getApigmForwardService();
      proxyPort = CmConfiguration.getApigmForwardPort();
      log.debug("[HttpClient] Send af notify request on API:{} with proxyHost:{} proxyPort:{}",
          CmConfiguration.getApigmForwardApi(), proxyHost, proxyPort);
    }
  }

  @Override
  protected HttpRequest.Builder buildRequestBuilder(ClientRequest<?> request) {
    HttpRequest.Builder builder = super.buildRequestBuilder(request);
    if (CmConfiguration.isApigmForwardEnable()) {
      builder.proxyAddress(proxyHost, proxyPort);
    }
    return builder;
  }
}
