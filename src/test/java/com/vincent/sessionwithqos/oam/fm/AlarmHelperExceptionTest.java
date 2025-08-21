
package com.vincent.sessionwithqos.oam.fm;

import static org.mockito.ArgumentMatchers.any;

import ch.qos.logback.classic.Logger;
import com.vincent.sessionwithqos.util.RecordingAppender;
import com.vincent.nef.fm.Result;
import com.vincent.nef.fm.alarm.Alarm;
import com.vincent.nef.fm.spi.FmClient;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import lombok.extern.slf4j.Slf4j;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.LoggerFactory;
import org.springframework.test.util.ReflectionTestUtils;

@Slf4j
@RunWith(MockitoJUnitRunner.class)
public class AlarmHelperExceptionTest {
  private final Logger logger = (Logger) LoggerFactory.getLogger(AlarmHelper.class);
  @InjectMocks
  private AlarmHelper  alarmHelper;

  @Mock
  private FmClient fmClient;

  private RecordingAppender appender;
  @Before
  public void setUp() {
    ReflectionTestUtils.setField(alarmHelper, "fmClient", fmClient);

    appender = new RecordingAppender();
    appender.start();
    logger.addAppender(appender);
  }

  @After
  public void tearDown() {
    logger.detachAppender(appender);
  }


  @Test
  public void raiseAsyn_and_raiseAsyn_with_exception() {
    CompletionStage<Result> resultAsync1 =
        CompletableFuture.failedFuture(new RuntimeException("send error"));
    CompletionStage<Result> resultAsync2 =
        CompletableFuture.failedFuture(new RuntimeException("send error"));
    Mockito.when(fmClient.raiseAsync(any())).thenReturn(resultAsync1);
    Mockito.when(fmClient.ceaseAsync(any())).thenReturn(resultAsync2);

    alarmHelper.raiseAsyn(buildDBAlarm());
    alarmHelper.ceaseAsyn(buildDBAlarm());

    appender.assertReceivedLog( "Failed to raise alarm");;
    appender.assertReceivedLog( "Failed to cease alarm");;
  }

  @Test
  public void ceaseAsyn_with_resultError() {
    Result result =  Result.withError(new RuntimeException("send error"), new RuntimeException("send error"));
    CompletionStage<Result> resultAsync = CompletableFuture.completedStage(result);

    Mockito.when(fmClient.ceaseAsync(any())).thenReturn(resultAsync);
    alarmHelper.ceaseAsyn(buildDBAlarm());

    appender.assertReceivedLog( "Cease eesDbConnectionFailure alarm failed");
  }

  @Test
  public void raiseAsyn_with_resultError() {
    Result result =
        Result.withError(new RuntimeException("send error"), new RuntimeException("send error"));
    CompletionStage<Result> resultAsync = CompletableFuture.completedStage(result);
    Mockito.when(fmClient.raiseAsync(any())).thenReturn(resultAsync);
    alarmHelper.raiseAsyn(buildDBAlarm());

    appender.assertReceivedLog( "Raise eesDbConnectionFailure alarm failed");
  }

  @Test
  public void raiseAsyn_with_exception() {
    Mockito.when(fmClient.raiseAsync(any())).thenThrow(NullPointerException.class);
    alarmHelper.raiseAsyn(buildDBAlarm());

    appender.assertReceivedLog( "Fail to raise alarm");
  }

  @Test
  public void ceaseAsyn_with_Exception() {
    Mockito.when(fmClient.ceaseAsync(any())).thenThrow(NullPointerException.class);
    alarmHelper.ceaseAsyn(buildDBAlarm());

    appender.assertReceivedLog( "Fail to cease alarm");
  }

  @Test
  public void raiseAndCeaseError() {
    alarmHelper.raiseAsyn(buildDBAlarm());
    alarmHelper.ceaseAsyn(buildDBAlarm());

    appender.assertReceivedLog( "Fail to raise alarm");
    appender.assertReceivedLog( "Fail to cease alarm");
  }

  private Alarm buildDBAlarm() {
    return new Alarm(
        AlarmType.DB_CONN_ERROR.getServiceName(),
        AlarmType.DB_CONN_ERROR.getFaultName(),
        AlarmType.DB_CONN_ERROR.getSeverity(),
        AlarmType.DB_CONN_ERROR.getDescription(),
        AlarmType.DB_CONN_ERROR.getFaultyResource(),
        600,
        null);
  }
}
