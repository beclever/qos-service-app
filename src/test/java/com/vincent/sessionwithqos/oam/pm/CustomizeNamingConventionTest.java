package com.vincent.sessionwithqos.oam.pm;

import io.micrometer.core.instrument.Meter;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class CustomizeNamingConventionTest {

  private String systemMetric = "system.cpu.count";
  private String jvmMetric = "jvm.memory.used";
  private String processMetric = "process.start.time";
  private String springMetric = "spring.data.invocation";
  private String processorMetric = "processor.test.count";
  private String uptimeMetric = "uptime.test.time";
  private String httpMetric = "http.call.count";
  private String customizeMetric1 = "vincent_sbi_keeper_recv";
  private String customizeMetric2 = "vincent_nib_keeper_time";

  @InjectMocks CustomizeNamingConvention customizeNamingConvention;

  @Test
  public void renameTest() {
    Assert.assertEquals(
        "vincent_sessionwithqos_system_cpu_count_total",
        customizeNamingConvention.name(systemMetric, Meter.Type.COUNTER, null));

    Assert.assertEquals(
        "vincent_sessionwithqos_jvm_memory_used",
        customizeNamingConvention.name(jvmMetric, Meter.Type.GAUGE, null));

    Assert.assertEquals(
        "vincent_sessionwithqos_process_start_time",
        customizeNamingConvention.name(processMetric, Meter.Type.GAUGE, null));

    Assert.assertEquals(
        "vincent_sessionwithqos_spring_data_invocation_seconds",
        customizeNamingConvention.name(springMetric, Meter.Type.TIMER, null));

    Assert.assertEquals(
        "vincent_sessionwithqos_processor_test_count_total",
        customizeNamingConvention.name(processorMetric, Meter.Type.COUNTER, null));

    Assert.assertEquals(
        "vincent_sessionwithqos_uptime_test_time_seconds",
        customizeNamingConvention.name(uptimeMetric, Meter.Type.TIMER, null));

    Assert.assertEquals(
        "vincent_sessionwithqos_http_call_count_total",
        customizeNamingConvention.name(httpMetric, Meter.Type.COUNTER, null));

    Assert.assertEquals(
        "vincent_sbi_keeper_recv_total",
        customizeNamingConvention.name(customizeMetric1, Meter.Type.COUNTER, null));

    Assert.assertEquals(
        "vincent_nib_keeper_time_seconds",
        customizeNamingConvention.name(customizeMetric2, Meter.Type.TIMER, null));
  }

  @Test
  public void tagKeyTest() {
    Assert.assertEquals("tag_for_test", customizeNamingConvention.tagKey("tag.for.test"));
  }
}
