
package com.vincent.sessionwithqos.oam.pm;

import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_DETAILED_INFO;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_OP;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_RESOURCE;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_SERVICE;
import static com.vincent.sessionwithqos.oam.pm.MetricConstants.LABEL_STATUS_CODE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vincent.sessionwithqos.oam.pm.label.DetailedInfo;
import com.vincent.sessionwithqos.oam.pm.label.Operation;
import com.vincent.sessionwithqos.oam.pm.label.Resource;
import com.google.common.collect.Sets;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.HttpStatus;

@RunWith(MockitoJUnitRunner.class)
public class MetricServiceImplTest {

  @Mock
  private MeterRegistry meterRegistry;
  @Mock
  private Counter counter;
  @InjectMocks
  private MetricServiceImpl metricService;

  @Before
  public void setUp() throws Exception {
    when(meterRegistry.counter(anyString(), any(List.class))).thenReturn(counter);
  }

  @After
  public void tearDown() throws Exception {
  }

  @Test
  public void countReqSent() {
    metricService.countReqSent(StreamFlow.EEESBOUND, Operation.POST, Resource.QOS_NOTIFY);
    List<Tag> tags =
        getTags(Operation.POST.name(), Resource.QOS_NOTIFY.name(), null, null, false);
    Set<String> set = getExceptedTagsSet(tags);
    Assert.assertTrue(set.contains(LABEL_OP));
    Assert.assertTrue(set.contains(LABEL_RESOURCE));
    Assert.assertEquals(2, tags.size());
    verify(meterRegistry, atLeast(1))
        .counter(
            eq(
                MetricConstants.PREFIX_EEES
                    + MetricConstants.UNDERSCORE
                    + MetricConstants.REQUESTS_SENT),
            eq(tags));
    verify(counter).increment();
  }

  @Test
  public void countSuccResponseRecv() {
    metricService.countSuccResponseRecv(StreamFlow.EEESBOUND, Operation.POST, Resource.QOS_NOTIFY);
    List<Tag> tags =
        getTags(Operation.POST.name(), Resource.QOS_NOTIFY.name(), null, null, false);
    Set<String> set = getExceptedTagsSet(tags);
    Assert.assertTrue(set.contains(LABEL_OP));
    Assert.assertTrue(set.contains(LABEL_RESOURCE));
    Assert.assertEquals(2, tags.size());
    verify(meterRegistry, atLeast(1))
        .counter(
            eq(
                MetricConstants.PREFIX_EEES
                    + MetricConstants.UNDERSCORE
                    + MetricConstants.SUCCESSFUL_RESPONSES_RECV),
            eq(tags));
    verify(counter).increment();
  }

  @Test
  public void countUnsuccResponseRecv() {
    int statusCode = 500;
    metricService.countUnsuccResponseRecv(
        StreamFlow.EEESBOUND, Operation.POST, Resource.QOS_NOTIFY, statusCode,
        DetailedInfo.SYSTEM_FAILURE.name());
    List<Tag> tags =
        getTags(
            Operation.POST.name(),
            Resource.QOS_NOTIFY.name(),
            statusCode,
            DetailedInfo.SYSTEM_FAILURE.name(),
            false);
    Set<String> set = getExceptedTagsSet(tags);
    Assert.assertTrue(set.contains(LABEL_OP));
    Assert.assertTrue(set.contains(LABEL_RESOURCE));
    Assert.assertTrue(set.contains(LABEL_DETAILED_INFO));
    Assert.assertTrue(set.contains(LABEL_STATUS_CODE));
    Assert.assertEquals(4, tags.size());
    verify(meterRegistry, atLeast(1))
        .counter(
            eq(
                MetricConstants.PREFIX_EEES
                    + MetricConstants.UNDERSCORE
                    + MetricConstants.UNSUCCESSFUL_RESPONSES_RECV),
            eq(tags));
    verify(counter).increment();
  }

  @Test
  public void recordInternalDurationForRequestRecv() throws InterruptedException {
    int statusCode = 200;
    long duration = anyLong();
    metricService.recordInternalDurationForRequestRecv(
        duration, Operation.POST, Resource.QOS_SUB, statusCode);
    List<Tag> tags =
        getTags(Operation.POST.name(), Resource.QOS_SUB.name(), statusCode, null, true);
    Set<String> set = getExceptedTagsSet(tags);
    Assert.assertTrue(set.contains(LABEL_OP));
    Assert.assertTrue(set.contains(LABEL_RESOURCE));
    Assert.assertTrue(set.contains(LABEL_STATUS_CODE));
    Assert.assertEquals(3, tags.size());
  }

  @Test
  public void recordInternalDurationForNotification() {
    long duration = anyLong();
    metricService.recordInternalDurationForNotification(duration, Operation.POST, Resource.QOS_SUB);
    List<Tag> tags = List.of(Tag.of(LABEL_OP, Operation.POST.name()),
        Tag.of(LABEL_RESOURCE, Resource.NEF_QOS_NOTIFY.name()),
        Tag.of(LABEL_SERVICE, MetricConstants.SERVICE_TAG));
    Set<String> set = getExceptedTagsSet(tags);
    Assert.assertTrue(set.contains(LABEL_OP));
    Assert.assertTrue(set.contains(LABEL_RESOURCE));
    Assert.assertTrue(set.contains(LABEL_SERVICE));
    Assert.assertEquals(3, tags.size());
  }

  @Test
  public void recordClientRttDuration() {
    int statusCode = 500;
    long duration = anyLong();
    metricService.recordClientRttDuration(duration, StreamFlow.NNEFQOSBOUND, Operation.POST,
        Resource.QOS_NOTIFY, statusCode);
    List<Tag> tags =
        getTags(Operation.POST.name(), Resource.QOS_NOTIFY.name(), statusCode,
            DetailedInfo.SYSTEM_FAILURE.name(), true);
    Set<String> set = getExceptedTagsSet(tags);
    Assert.assertTrue(set.contains(LABEL_OP));
    Assert.assertTrue(set.contains(LABEL_RESOURCE));
    Assert.assertTrue(set.contains(LABEL_STATUS_CODE));
    Assert.assertEquals(3, tags.size());
  }

  private Set<String> getExceptedTagsSet(List<Tag> tags) {
    Set<String> set = Sets.newHashSet();
    for (Tag tag : tags) {
      set.add(tag.getKey());
    }
    return set;
  }

  private List<Tag> getUnexpectedErrRags(
      String operation,
      String resource,
      Integer statusCode,
      String detailedInfo,
      boolean isRecordDuration) {
    List<Tag> tags = getTags(
        operation, resource, statusCode, detailedInfo, isRecordDuration);
    tags.add(Tag.of(LABEL_STATUS_CODE, ""));
    tags.add(Tag.of(LABEL_DETAILED_INFO, ""));
    return tags;
  }

  private List<Tag> getTags(
      String operation,
      String resource,
      Integer statusCode,
      String detailedInfo,
      boolean isRecordDuration) {

    List<Tag> tags = new ArrayList<>();
    tags.add(getTag(LABEL_OP, operation));
    tags.add(getTag(LABEL_RESOURCE, resource));

    if (isRecordDuration
        || (null != statusCode && !HttpStatus.valueOf(statusCode).is2xxSuccessful())) {
      tags.add(Tag.of(LABEL_STATUS_CODE, String.valueOf(statusCode)));
    }

    // only response is not 2xx and not record duration, should add detailed_info
    if (!isRecordDuration && null != statusCode
        && !HttpStatus.valueOf(statusCode).is2xxSuccessful()) {
      tags.add(Tag.of(MetricConstants.LABEL_DETAILED_INFO, detailedInfo));
    }
    return tags;
  }

  private Tag getTag(String name, String value) {
    return Tag.of(name, value == null ? "" : value);
  }
}
