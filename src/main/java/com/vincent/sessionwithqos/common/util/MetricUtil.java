
package com.vincent.sessionwithqos.common.util;

import static com.vincent.sessionwithqos.common.constants.Constants.INDIVIDUAL_SUBSCRIPTION_PATH_PATTERN;
import static com.vincent.sessionwithqos.common.constants.Constants.SBI_CALLBACK_NEFMONTE_PATH_PATTERN;
import static com.vincent.sessionwithqos.common.constants.Constants.SBI_CALLBACK_NEFQOS_PATH_PATTERN;
import static com.vincent.sessionwithqos.common.constants.Constants.SUBSCRIPTION_PATH_PATTERN;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_DETAILED_INFO;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_OP;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_RESOURCE;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_SERVICE;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_STATUS_CODE;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.SERVICE_TAG;

.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.oam.pm.MetricConstants;
import com.vincent.sessionwithqos.oam.pm.MetricEntity;
import com.vincent.sessionwithqos.oam.pm.MetricTags;
import com.vincent.sessionwithqos.oam.pm.StreamFlow;
import com.vincent.sessionwithqos.oam.pm.label.Resource;
import io.micrometer.core.instrument.Tag;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.PathContainer;
import org.springframework.web.server.ServerWebExchange;

@Slf4j
public class MetricUtil {
  private MetricUtil() {
  }

  public static final List<String> EXTERNAL_FLOW_RESOURCES =
         List.of(Resource.NEF_QOS_SUB.name(), Resource.NEF_QOS_NOTIFY.name(),
                  Resource.NEF_MONTE_SUB.name(), Resource.NEF_MONTE_NOTIFY.name());

  public static MetricEntity getMetricEntity(ServerWebExchange exchange) {
    MetricEntity metricEntity = new MetricEntity();
    MetricTags metricTags = new MetricTags();
    metricEntity.setMetricTags(metricTags);
    handleRequestUrl(exchange, metricEntity);
    metricTags.setOperation(exchange.getRequest().getMethodValue());
    metricTags.setStatusCode(exchange.getResponse().getRawStatusCode());
    metricTags.setDetailedInfo(exchange.getAttribute(LABEL_DETAILED_INFO));
    return metricEntity;
  }

  public static void handleRequestUrl(ServerWebExchange exchange, MetricEntity metricEntity) {
    PathContainer pathContainer = exchange.getRequest().getPath().pathWithinApplication();

    if (SUBSCRIPTION_PATH_PATTERN.matches(pathContainer)
        || INDIVIDUAL_SUBSCRIPTION_PATH_PATTERN.matches(pathContainer)) {
      metricEntity.setStreamFlow(StreamFlow.EEESBOUND);
      metricEntity.getMetricTags().setResource(Resource.QOS_SUB);
    } else if (SBI_CALLBACK_NEFQOS_PATH_PATTERN.matches(pathContainer)) {
      metricEntity.setStreamFlow(StreamFlow.NNEFQOSBOUND);
      metricEntity.getMetricTags().setResource(Resource.NEF_QOS_NOTIFY);
    } else if (SBI_CALLBACK_NEFMONTE_PATH_PATTERN.matches(pathContainer)) {
      metricEntity.setStreamFlow(StreamFlow.NNEFMONTEBOUND);
      metricEntity.getMetricTags().setResource(Resource.NEF_MONTE_NOTIFY);
    } else {
      // url is not matched, need not record metrics
      metricEntity.setStreamFlow(StreamFlow.UNKNOWN_API);
      metricEntity.getMetricTags().setResource(Resource.UNKNOWN);
    }
  }

  public static List<Tag> getTags(String operation, String resource) {
    return addCommonTags(operation, resource);
  }

  public static List<Tag> getReqRecvTags(MetricEntity metricEntity) {
    return getTags(metricEntity.getMetricTags().getOperation(),
        metricEntity.getMetricTags().getResource() == null
            ? "" : metricEntity.getMetricTags().getResource().name());
  }

  public static List<Tag> getRespSentTags(
      String operation,
      String resource) {
    return  addCommonTags(operation, resource);
  }

  public static List<Tag> getRespSentTags(MetricEntity metricEntity) {
    return getRespSentTags(metricEntity.getMetricTags().getOperation(),
        metricEntity.getMetricTags().getResource() == null
            ? "" : metricEntity.getMetricTags().getResource().name());
  }

  public static List<Tag> getUnsuccResponseTags(
      String operation,
      String resource,
      Integer statusCode,
      String detailedInfo) {
    // when fill common tags, both request-sent and response-receive should be consistent
    List<Tag> tags = addCommonTags(operation, resource);
    addTag(tags, LABEL_STATUS_CODE, statusCode);
    addTag(tags, LABEL_DETAILED_INFO, detailedInfo);
    return tags;
  }

  public static List<Tag> getUnsuccResponseSentTags(MetricEntity entity) {
    return getUnsuccResponseTags(
        entity.getMetricTags().getOperation(),
        entity.getMetricTags().getResource().name(),
        entity.getMetricTags().getStatusCode(),
        entity.getMetricTags().getDetailedInfo());
  }

  public static List<Tag> getDurationRecvTags(MetricEntity entity) {
    return getDurationTags(
        entity.getMetricTags().getOperation(),
        entity.getMetricTags().getResource().name(),
        entity.getMetricTags().getStatusCode());
  }

  public static List<Tag> getDurationTags(
      String operation,
      String resource,
      Integer statusCode) {
    // when fill common tags, both request-recv and duration-recv should be consistent
    List<Tag> tags = addCommonTags(operation, resource);
    addTag(tags, LABEL_STATUS_CODE, statusCode);
    return tags;
  }

  public static List<Tag> addCommonTags(
      String operation,
      String resource) {
    List<Tag> tags = new ArrayList<>(4);
    addTag(tags, LABEL_OP, operation);
    addTag(tags, LABEL_RESOURCE, resource);
    if (Op.has(EXTERNAL_FLOW_RESOURCES, resource)) {
      addTag(tags, LABEL_SERVICE, SERVICE_TAG);
    }
    return tags;
  }

  private static void addTag(List<Tag> tags, String key, Object value) {
    tags.add(Tag.of(key, value == null ? "" : value.toString()));
  }

  public static String getMetricFullName(StreamFlow streamFlow, String metricName) {
    String prefix = getPrefix(streamFlow);
    return prefix + MetricConstants.UNDERSCORE + metricName;
  }

  private static String getPrefix(StreamFlow streamFlow) {
    switch (streamFlow) {
      case NNEFQOSBOUND:
        return MetricConstants.PREFIX_NNEF_QOS;
      case EEESBOUND:
        return MetricConstants.PREFIX_EEES;
      case NNEFMONTEBOUND:
        return MetricConstants.PREFIX_NNEF_MONTE;
      case UNKNOWN_API:
      default:
        return MetricConstants.PREFIX_UNKNOWN;
    }
  }
}
