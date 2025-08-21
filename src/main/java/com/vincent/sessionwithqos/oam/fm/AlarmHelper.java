
package com.vincent.sessionwithqos.oam.fm;

import static com.vincent.sessionwithqos.util.DigestUtils.md5;
import static com.vincent.sessionwithqos.util.LogHelper.deduplicateDebug;
import static org.apache.commons.lang3.StringUtils.capitalize;

.ees.common.util.IpAddressUtil;
.ees.common.util.lang.Op;
import com.vincent.sessionwithqos.common.configuration.CmConfiguration;
import com.vincent.sessionwithqos.common.exception.BusinessException;
import com.vincent.sessionwithqos.common.exception.ExceptionHelper;
import com.vincent.sessionwithqos.common.support.BusinessScheduler;
import com.vincent.nef.fm.Errors;
import com.vincent.nef.fm.Result;
import com.vincent.nef.fm.alarm.Alarm;
import com.vincent.nef.fm.alarm.Alarm.Builder;
import com.vincent.nef.fm.spi.FmClient;
import com.vincent.nef.fm.spi.FmClientBuilder;
import com.vincent.nef.fm.spi.FmClientProvider;
import com.vincent.sep.common.api.compatibility.code.CommonReasonCode;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * we should refactor this to a normal component to decouple the dependencies with config and code.
 * it's a typical bad pattern to put everything into a static class.
 */
@Slf4j
@Component
public class AlarmHelper {
  private static final int DEFAULT_EXPIRATION = 600;
  private static final String AH_ADDRESS_KEY = "faultIndicationPostUrl";
  private static final String ALARM_CLEAN_KEY = "Clear";
  private static Map<String, String> apiRootHostMap = new ConcurrentHashMap<>();

  @Autowired(required = false)
  private FmClient fmClient;

  @PostConstruct
  public void init() {
    //to make code compatible.
    if (fmClient == null) {
      fmClient = buildClient(CmConfiguration.getFhFiPostUrl());
    }
  }

  public void raiseDbAlarm(Throwable throwable) {
    log.warn("Caught exception when operation DB.");
    if (log.isDebugEnabled()) {
      log.debug("Caught exception when operation DB.", throwable);
    }
    if (ExceptionHelper.isCassandraAccessError(throwable)) {
      raiseDbAlarm();
    }
  }

  public void raiseDbAlarm() {
    log.debug("Raise db alarm");
    raiseAsyn(buildAlarm(AlarmType.DB_CONN_ERROR, false));
  }

  public void ceaseDbAlarm() {
    ceaseAsyn("db", buildAlarm(AlarmType.DB_CONN_ERROR, true));
  }

  public void raiseLhAlarm() {
    log.debug("Raise license alarm");
    raiseAsyn(buildAlarm(AlarmType.LICENSE_SERVICE_CONN_ERROR, false));
  }

  public void ceaseLhAlarm() {
    ceaseAsyn("license", buildAlarm(AlarmType.LICENSE_SERVICE_CONN_ERROR, true));
  }

  public void raiseNefConnAlarm(Throwable throwable, AlarmType alarmType, String url) {
    if (log.isDebugEnabled()) {
      log.debug(Op.str("Raise nef conn alarm, url: {}.", url), throwable);
    }
    if (ExceptionHelper.isHttpConnectException(throwable)) {
      log.debug("invoke raise nef conn alarm");
      raiseNefConnAlarm(alarmType, url);
    }
  }

  public void raiseNefConnAlarm(AlarmType alarmType, String url) {
    raiseAsyn(buildAlarm(alarmType, buildNefConnAlarmResource(alarmType, url), false));
  }

  public void ceaseNefConnAlarm(AlarmType alarmType, String url) {
    ceaseAsyn(buildAlarm(alarmType, buildNefConnAlarmResource(alarmType, url), true));
  }

  public void raiseAfUnreachableAlarm() {
    raiseAsyn(buildAlarm(AlarmType.AF_UNREACHABLE_ERROR, false));
  }

  public void ceaseAfUnreachableAlarm() {
    ceaseAsyn(buildAlarm(AlarmType.AF_UNREACHABLE_ERROR, true));
  }

  public void raiseAsyn(Alarm alarm) {
    if (null == alarm) {
      log.debug("alarm is null, abort raise alarm.");
      return;
    }
    log.debug("Raise alarm ({})", alarm);
    try {
      CompletionStage<Result> stage = fmClient.raiseAsync(alarm);
      stage.whenCompleteAsync((res, e) -> handleMessageResponse("raise", res, e, alarm),
          BusinessScheduler.ALARM_SCHEDULER);
    } catch (Exception e) {
      log.warn("Fail to raise alarm ({}), cause: {}.", alarm, e.getMessage());
      if (log.isDebugEnabled()) {
        log.warn("Fail to raise alarm, cause: ", e);
      }
    }
  }

  public void ceaseAsyn(Alarm alarm) {
    //use faultName as alarm if not specified it by default.
    ceaseAsyn(alarm.getFaultName(), alarm);
  }

  protected void ceaseAsyn(String alarmName, Alarm alarm) {
    if (null == alarm) {
      log.debug("alarm is null, abort raise alarm.");
      return;
    }
    deduplicateDebug(log, "AlarmHelper." + alarmName, "Cease {} alarm ({})", alarmName, alarm);
    try {
      CompletionStage<Result> stage = fmClient.ceaseAsync(alarm);
      stage.whenCompleteAsync((res, e) -> handleMessageResponse("cease", res, e, alarm),
          BusinessScheduler.ALARM_SCHEDULER);
    } catch (Exception e) {
      log.warn("Fail to cease alarm ({}), cause: {}", alarm, e.getMessage());
      if (log.isDebugEnabled()) {
        log.warn("Fail to cease alarm, cause: ", e);
      }
    }
  }

  private void handleMessageResponse(String action, Result res, Throwable e, Alarm alarm) {
    if (res == null) {
      logError(e, Op.str("Failed to {} alarm", action), alarm);
      return;
    }
    String operation = capitalize(action);
    if (res.success() || Errors.IGNORABLE.containsKey(res.cause())) {
      log.debug("{} {} alarm success.", operation, alarm.getFaultName());
    } else {
      String msg = Op.str("{} {} alarm failed:, ({}):", operation, alarm.getFaultName(),
          alarm);
      log.warn(msg, res.cause());
    }
  }

  protected FmClient buildClient(String fhfiPostUrl) {
    Map<String, Object> props = new HashMap<>();
    props.put(AH_ADDRESS_KEY, fhfiPostUrl);
    ServiceLoader<FmClientProvider> providers = ServiceLoader.load(FmClientProvider.class);
    for (FmClientProvider provider : providers) {
      try {
        FmClientBuilder builder = provider.withConfigs(props).enableGuard();
        FmClient client = builder.build();
        log.info("FM Client ({}) initialization success using the provider ({}) and builder ({}).",
              getName(client),  getName(provider), getName(builder));
        return client;
      } catch (Exception e) {
        logError(e, "FM Client (provider {}) initialization failed: {}", provider);
      }
    }
    throw new BusinessException(CommonReasonCode.BACKEND_SERVICE_ERROR, "build alarm client error");
  }

  protected Alarm buildAlarm(AlarmType alarmType, boolean clear) {
    return buildAlarm(alarmType, alarmType.getFaultyResource(), clear);
  }

  protected Alarm buildAlarm(AlarmType alarmType, String resource, boolean clear) {
    if (Op.empty(resource)) {
      log.warn("Fail to build alarm, please check configuration: resource is null.");
      return null;
    }
    return new Builder()
        .serviceName(alarmType.getServiceName())
        .faultName(alarmType.getFaultName())
        .severity(clear ? ALARM_CLEAN_KEY : alarmType.getSeverity())
        .description(alarmType.getDescription())
        .faultyResource(resource)
        .expiration(DEFAULT_EXPIRATION).build();
  }

  protected String buildNefConnAlarmResource(AlarmType alarmType, String url) {
    String formattedUrl = apiRootHostMap.computeIfAbsent(url, f -> {
      try {
        String host = new URL(url).getHost();
        host = host.replace("[", "").replace("]", "");
        boolean withIp = IpAddressUtil.isValidIpAddress(host);
        String name = withIp ? "ips" : "id";
        String value = withIp ? md5(host) : host;
        return Op.str("{}={}", name, value);
      } catch (MalformedURLException e) {
        //it should not go here, since url is validate in CM configuration
        log.error("Malformed URL {}, exception: {}", url, e.getMessage());
        return "invalidUrl";
      }
    });
    return String.format(alarmType.getFaultyResource(), formattedUrl);
  }

  private static void logError(Exception e, String template, Object sourceEntity) {
    log.error(template, getName(sourceEntity), e.getMessage());
    if (log.isDebugEnabled()) {
      log.error(Op.str(template, getName(sourceEntity)), e);
    }
  }

  private static void logError(Throwable e, String messagePrefix, Object alarm) {
    String template = messagePrefix + " ({}), cause: {}";
    log.warn(template, alarm, e.getMessage());
    if (log.isDebugEnabled()) {
      log.warn(Op.str(template, alarm), e);
    }
  }

  private static String getName(Object provider) {
    return provider.getClass().getName();
  }
}
