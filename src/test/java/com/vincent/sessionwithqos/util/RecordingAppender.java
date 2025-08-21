package com.vincent.sessionwithqos.util;

import static org.awaitility.Awaitility.with;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import com.vincent.ees.common.util.lang.Op;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.awaitility.core.ConditionTimeoutException;
import org.junit.Assert;

public class RecordingAppender extends AppenderBase<ILoggingEvent> {
  private static final String NOT_FOUND_MSG = "Failed to find \"{}\" in the current logs";
  private List<ILoggingEvent> logs = new CopyOnWriteArrayList<>();

  protected void append(ILoggingEvent e) {
    e.getMDCPropertyMap();
    logs.add(e);
  }

  public boolean findLog(String keyword) {
    blockUtilFind(keyword, 1000);
    return Op.any(logs, e -> e.getFormattedMessage().contains(keyword));
  }

  public void assertReceivedLog(String keyword) {
    Assert.assertTrue(Op.str(NOT_FOUND_MSG, keyword), findLog(keyword));
  }

  public List<ILoggingEvent> filter(String keyword, long timeoutMs) {
    blockUtilFind(keyword, timeoutMs);
    return Op.filter(logs, e-> e.getFormattedMessage().contains(keyword));
  }
  private void blockUtilFind(String keyword, long timeoutMs) {
    try {
      with().pollInSameThread()
          .await()
          .with()
          .pollDelay(Duration.ofMillis(50))
          .pollInterval(Duration.ofMillis(50))
          .atMost(Duration.ofMillis(timeoutMs))
          .until(() ->  Op.any(logs, e-> e.getFormattedMessage().contains(keyword)));
    } catch (ConditionTimeoutException e) {
      logs.forEach(event-> System.out.println(event.getFormattedMessage()));
    }
  }
}
