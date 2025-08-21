
package com.vincent.sessionwithqos.common.util;

import static com.vincent.sessionwithqos.common.constants.Constants.REQUEST_ID;
import static com.vincent.sessionwithqos.common.constants.Constants.TRACE_ID;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import reactor.core.publisher.Signal;
import reactor.util.context.ContextView;

@Slf4j
public class MDCHelper {
  public static final List<String> TRACE_INFO_KEYS = List.of(REQUEST_ID, TRACE_ID);
  public static final ThreadLocal<ContextView> threadLocal = new ThreadLocal<>();

  private MDCHelper() {}

  public static void copyContextToMDCFromSignal(Signal<?> signal) {
    copyContextToMDC(signal.getContextView());
  }

  public static void copyContextToMDC(ContextView context) {
    if (context != threadLocal.get()) {
      threadLocal.set(context);
      TRACE_INFO_KEYS.forEach(
          key -> {
            String value = context == null ? null : context.getOrDefault(key, null);
            MDC.put(key, value);
          });
    }
  }
}
