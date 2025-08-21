package com.vincent.sessionwithqos.oam.pm;

import static com.vincent.sessionwithqos.oam.pm.MetricConstants.CLIENT_RTT_DURATION_SECONDS;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.NOTIFICATION;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.PREFIX_EEES;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.REQUESTS_DURATION_SECONDS;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.REQUESTS_INTERNAL_DURATION_SECONDS;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.REQUESTS_RECV;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.REQUESTS_SENT;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.SUCCESSFUL_RESPONSES_RECV;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.SUCCESSFUL_RESPONSES_SENT;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.UNDERSCORE;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.UNSUCCESSFUL_RESPONSES_RECV;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.UNSUCCESSFUL_RESPONSES_SENT;

import com.vincent.sessionwithqos.common.util.MetricUtil;
import com.vincent.sessionwithqos.oam.pm.label.Operation;
import com.vincent.sessionwithqos.oam.pm.label.Resource;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import java.time.Duration;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MetricServiceImpl implements MetricService {

  @Autowired
  private MeterRegistry meterRegistry;

  @Override
  public void countRequestsRecv(StreamFlow streamFlow, Iterable<Tag> tags) {
    counter(MetricUtil.getMetricFullName(streamFlow, REQUESTS_RECV), tags);
  }

  @Override
  public void countReqSent(StreamFlow streamFlow, Operation operation, Resource resource) {
    List<Tag> tags =
        MetricUtil.getTags(
            operation.name(),
            resource.name());
    counter(MetricUtil.getMetricFullName(streamFlow, REQUESTS_SENT), tags);
  }

  @Override
  public void countSuccResponseRecv(StreamFlow streamFlow, Operation operation, Resource resource) {
    List<Tag> tags =
        MetricUtil.getTags(
            operation.name(),
            resource.name());
    counter(MetricUtil.getMetricFullName(streamFlow, SUCCESSFUL_RESPONSES_RECV), tags);
  }

  @Override
  public void countUnsuccResponseRecv(
      StreamFlow streamFlow,
      Operation operation,
      Resource resource,
      Integer statusCode,
      String detailedInfo) {
    List<Tag> tags =
        MetricUtil.getUnsuccResponseTags(
            operation.name(),
            resource.name(),
            statusCode,
            detailedInfo);
    counter(MetricUtil.getMetricFullName(streamFlow, UNSUCCESSFUL_RESPONSES_RECV), tags);
  }

  @Override
  public void countSuccResponseSent(StreamFlow streamFlow, Iterable<Tag> tags) {
    counter(MetricUtil.getMetricFullName(streamFlow, SUCCESSFUL_RESPONSES_SENT), tags);
  }

  @Override
  public void countUnsuccResponseSent(StreamFlow streamFlow, Iterable<Tag> tags) {
    counter(MetricUtil.getMetricFullName(streamFlow, UNSUCCESSFUL_RESPONSES_SENT), tags);
  }

  @Override
  public void recordDurationForRequestRecv(
      long milliSec, StreamFlow streamFlow, Iterable<Tag> tags) {
    timer(MetricUtil.getMetricFullName(streamFlow, REQUESTS_DURATION_SECONDS), milliSec, tags);
  }

  @Override
  public void recordInternalDurationForRequestRecv(
      long milliSec, Operation operation, Resource resource, Integer statusCode) {
    List<Tag> tags =
        MetricUtil.getDurationTags(
            operation.name(),
            resource.name(),
            statusCode);
    timer(PREFIX_EEES + UNDERSCORE + REQUESTS_INTERNAL_DURATION_SECONDS, milliSec, tags);
  }

  @Override
  public void recordInternalDurationForNotification(long milliSec, Operation operation,
      Resource resource) {
    List<Tag> tags =
        MetricUtil.addCommonTags(
            operation.name(),
            resource.name());
    timer(PREFIX_EEES + UNDERSCORE + NOTIFICATION + UNDERSCORE + REQUESTS_INTERNAL_DURATION_SECONDS,
        milliSec, tags);

  }

  @Override
  public void recordClientRttDuration(
      long milliSec,
      StreamFlow streamFlow,
      Operation operation,
      Resource resource,
      Integer statusCode) {
    List<Tag> tags =
        MetricUtil.getDurationTags(
            operation.name(),
            resource.name(),
            statusCode);
    timer(MetricUtil.getMetricFullName(streamFlow, CLIENT_RTT_DURATION_SECONDS), milliSec, tags);
  }

  @Override
  public void counter(String fullName, Iterable<Tag> tags) {
    try {
      meterRegistry.counter(fullName, tags).increment();
    } catch (Exception e) {
      if (log.isDebugEnabled()) {
        log.debug(
            "record pm with meterRegistry {}, metric {}, tags{}", meterRegistry, fullName, tags, e);
      }
      log.error(
          "record pm with meterRegistry {}, metric {}, tags{}, failed: {}",
          meterRegistry,
          fullName,
          tags,
          e.getMessage());
    }
  }

  @Override
  public void timer(String fullName, long milliSec, Iterable<Tag> tags) {
    try {
      meterRegistry.timer(fullName, tags).record(Duration.ofMillis(milliSec));
    } catch (Exception e) {
      if (log.isDebugEnabled()) {
        log.debug(
            "record timer with meterRegistry {}, metric {}, tags{}",
            meterRegistry,
            fullName,
            tags,
            e);
      }
      log.error(
          "record timer with meterRegistry {}, metric {}, tags{}, failed: {}",
          meterRegistry,
          fullName,
          tags,
          e.getMessage());
    }
  }
}
