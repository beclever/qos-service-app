
package com.vincent.sessionwithqos.oam.fm;

import static com.vincent.sessionwithqos.oam.fm.AlarmType.NEF_MONTE_CONNECTION_ERROR;
import static com.vincent.sessionwithqos.util.MockHttpServerBuilder.startMockHttpServer;
import static com.vincent.nef.http.Utils.HTTP2_CONTENT_TYPE;
import static org.junit.Assert.assertEquals;

import ch.qos.logback.classic.Logger;
import com.datastax.oss.driver.internal.core.metadata.DefaultEndPoint;
.ees.common.util.lang.DataTypeUtils;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.configuration.NefConfigurationMonitor;
import com.vincent.sessionwithqos.util.CmConfigurationBuilder;
import com.vincent.sessionwithqos.util.JsonUtil;
import com.vincent.sessionwithqos.util.RecordingAppender;
import com.vincent.nef.fm.alarm.Alarm;
import com.fasterxml.jackson.core.JsonProcessingException;
import io.vertx.core.Handler;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpServer;
import io.vertx.core.http.HttpServerRequest;
import java.io.IOException;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpStatus;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.MethodSorters;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.cassandra.CassandraAuthenticationException;

@Slf4j
@RunWith(MockitoJUnitRunner.class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class AlarmHelperTest {

  private RecordingAppender  appender;
  private final Logger logger = (Logger) LoggerFactory.getLogger(AlarmHelper.class);


  @InjectMocks
  private AlarmHelper  alarmHelper;

  @Mock
  private NefConfigurationMonitor  nefConfigurationMonitor;

  private static HttpServer httpServer;

  @Before
  public void setUp() throws IOException {

    CmConfigurationBuilder.update(
        "ADP_FI_POST_URL", "http://localhost:6005/alarm-handler/v1/fault-indications");

    alarmHelper.init();

    appender = new RecordingAppender();
    appender.start();
    logger.addAppender(appender);

    if (httpServer == null) {
      httpServer = startMockHttpServer(6005, req-> req.bodyHandler(handleResponse(req)));
    }

  }


  @After
  public void tearDown() {
    logger.detachAppender(appender);
  }

  @AfterClass
  public static void close() {
    CmConfigurationBuilder.update(
        "ADP_FI_POST_URL", "http://vincent-fh-alarm-handler:6005/alarm-handler/v1/fault-indications");
    if (httpServer != null) {
      httpServer.close();
    }
  }
  @Test
  public void raiseAndCeaseNefConnAlarm() {
    alarmHelper.raiseNefConnAlarm(new ConnectException("nef-error"), NEF_MONTE_CONNECTION_ERROR, "nef.com");
    alarmHelper.ceaseNefConnAlarm(NEF_MONTE_CONNECTION_ERROR, "nef.com");

    appender.assertReceivedLog( "Raise eesNefConnectionFailure alarm success");
    appender.assertReceivedLog( "Cease eesNefConnectionFailure alarm success");

  }

  @Test
  public void raiseAndCeaseLhAlarm() throws InterruptedException {
    alarmHelper.raiseLhAlarm();
    alarmHelper.ceaseLhAlarm();

    appender.assertReceivedLog( "Raise eesLhConnectionFailure alarm success");
    appender.assertReceivedLog( "Cease eesLhConnectionFailure alarm success");
  }

  @Test
  public void raiseAndCeaseDbAlarm() {
    CassandraAuthenticationException cassandraAuthenticationException = new CassandraAuthenticationException(
        new DefaultEndPoint(new InetSocketAddress(8888)),
        "error",
        new RuntimeException("error"));
    alarmHelper.raiseDbAlarm(cassandraAuthenticationException);
    alarmHelper.ceaseDbAlarm();

    appender.assertReceivedLog("Raise eesDbConnectionFailure alarm success");
    appender.assertReceivedLog("Cease eesDbConnectionFailure alarm success");
  }

  @Test
  public void raiseAndCeaseDbAlarm1()  {
    alarmHelper.raiseDbAlarm();
    alarmHelper.ceaseDbAlarm();

    boolean raiseRes = appender.findLog("Raise eesDbConnectionFailure alarm success");
    boolean ceaseRes = appender.findLog("Cease eesDbConnectionFailure alarm success");
    Assert.assertTrue(raiseRes && ceaseRes);
  }

  @Test
  public void raiseAlarm()  {
    Alarm alarm = buildAlarm(AlarmType.DB_CONN_ERROR, "db alarm resource", 600);
    alarmHelper.raiseAsyn(alarm);

    appender.assertReceivedLog("Raise eesDbConnectionFailure alarm success");
  }

  @Test
  public void raiseAlarm_with_Not2xx()  {
    //matic here, use expiration to replace http response code in response
    Alarm alarm = buildAlarm(AlarmType.DB_CONN_ERROR, "db alarm resource", HttpStatus.SC_NOT_FOUND);

    alarmHelper.raiseAsyn(alarm);

    appender.assertReceivedLog( "Raise eesDbConnectionFailure alarm failed");
  }

  @Test
  public void ceaseAlarm() {
    Alarm alarm = buildAlarm(AlarmType.DB_CONN_ERROR, "db alarm resource", 600);
    alarmHelper.raiseAsyn(alarm);
    alarm.setSeverity("Clear");
    alarmHelper.ceaseAsyn("db", alarm);
    appender.assertReceivedLog( "Cease eesDbConnectionFailure alarm success");
  }

  @Test
  public void ceaseAlarm_with_Not2xx_from_alarmServe() {
    MDC.put("trace_id", "xman");
    //magic logic here, set alarm service response is 404
    Alarm alarm = buildAlarm(AlarmType.DB_CONN_ERROR, "db alarm resource", HttpStatus.SC_NOT_FOUND);
    alarmHelper.raiseAsyn(alarm);
    alarm.setSeverity("Clear");
    alarmHelper.ceaseAsyn("db", alarm);
    appender.assertReceivedLog( "Cease eesDbConnectionFailure alarm success");
  }


  @Test
  public void buildAlarm_with_nef_conn_error() {
    String fqdnApiRoot = "http://example1.com:443";
    String ipv4 = "http://10.120.12.9:80/test";
    String ipv6 = "http://[2001:0db8::]:80/test";

    //raise then clear asSessionwithQos alarm with fqdn apiRoot
    String resource = alarmHelper.buildNefConnAlarmResource(AlarmType.NEF_QOS_CONNECTION_ERROR,
        fqdnApiRoot);
    Alarm result = alarmHelper.buildAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, resource, false);
    assertEquals("eesNefConnectionFailure", result.getFaultName());
    assertEquals("Major", result.getSeverity());
    String expected = "/eese:ees/non_modeled/local[service-name=vincent-ees-sessionwithqos]/remote[service-name=Nnef-assessionwithqos][id=example1.com]";
    assertEquals(expected, result.getFaultyResource());
    assertEquals(600, result.getExpiration());

    resource = alarmHelper.buildNefConnAlarmResource(AlarmType.NEF_QOS_CONNECTION_ERROR,
        fqdnApiRoot);
    result = alarmHelper.buildAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR, resource, true);
    assertEquals(expected, result.getFaultyResource());
    assertEquals("Clear", result.getSeverity());

    //raise nef monte alarm with ipv4 apiRoot
    resource = alarmHelper.buildNefConnAlarmResource(NEF_MONTE_CONNECTION_ERROR, ipv4);
    result = alarmHelper.buildAlarm(NEF_MONTE_CONNECTION_ERROR, resource, false);

    expected = "/eese:ees/non_modeled/local[service-name=vincent-ees-sessionwithqos]/remote[service-name=Nnef-eventexposure][ips=cf037506b4f44562e12f041216c58a6b]";
    assertEquals(expected, result.getFaultyResource());

    //raise nef monte alarm with ipv6 apiRoot
    resource = alarmHelper.buildNefConnAlarmResource(NEF_MONTE_CONNECTION_ERROR, ipv6);
    result = alarmHelper.buildAlarm(NEF_MONTE_CONNECTION_ERROR, resource, false);

    expected = "/eese:ees/non_modeled/local[service-name=vincent-ees-sessionwithqos]/remote[service-name=Nnef-eventexposure][ips=73ca78ec7102063897157d10ed9cd6d]";
    assertEquals(expected, result.getFaultyResource());

    result = alarmHelper.buildAlarm(AlarmType.NEF_QOS_CONNECTION_ERROR,null, false);
    Assert.assertNull(result);
  }

  @Test
  public void buildAlarm_with_db_error() {
    Alarm result = alarmHelper.buildAlarm(AlarmType.DB_CONN_ERROR, false);

    assertEquals("eesDbConnectionFailure", result.getFaultName());
    assertEquals("Major", result.getSeverity());
    assertEquals("/eese:ees/non_modeled/local[service-name=vincent-ees-sessionwithqos]/remote[service-name=vincent-data-wide-column-database-cd]", result.getFaultyResource());
    assertEquals(600, result.getExpiration());
  }


  private Handler<Buffer> handleResponse(HttpServerRequest req) {
    String responseBody =
        "{\"cause\":\"alarm handler service down\",\"type\":\"about:blank\",\"title\":\"alarm handler service down\",\"status\":{}}";

    return buf -> {
      Map body = toMap(buf.toString());
      /**
       * use expiration as key to control the response code to avoid restart alarm service.
       */
      int controlCode = DataTypeUtils.toInt(body.get("expiration"));
      int status = controlCode < 600 ? controlCode : HttpStatus.SC_NO_CONTENT;

      req.response()
          .setStatusCode(status)
          .putHeader(HTTP2_CONTENT_TYPE, "application/json")
          .end(Op.str(responseBody, status));
    };
  }



  private Alarm buildAlarm(AlarmType qosAlarm, String resource, int expiration) {
    return new Alarm(
        qosAlarm.getServiceName(),
        qosAlarm.getFaultName(),
        qosAlarm.getSeverity(),
        qosAlarm.getDescription(),
        resource,
        expiration,
        null);
  }


  private static Map toMap(String requestBodyString) {
    try {
      return JsonUtil.fromJson(requestBodyString, Map.class);
    } catch (JsonProcessingException e) {
      e.printStackTrace();
      throw new RuntimeException(e);
    }
  }
}
