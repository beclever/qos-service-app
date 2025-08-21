
package com.vincent.sessionwithqos.common.util;

import static com.vincent.sessionwithqos.common.constants.Constants.REQUEST_ID;
import static com.vincent.sessionwithqos.common.constants.Constants.TRACE_ID;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.Assert;
import org.junit.Test;
import org.reactivestreams.Subscription;
import org.slf4j.MDC;
import reactor.core.publisher.Signal;
import reactor.core.publisher.SignalType;
import reactor.util.context.ContextView;

/**
 * @author ejhxlng
 */
public class MDCHelperTest {

  @Test
  public void testThreadMDCCopy() {
    ContextView contextView =
        new ContextView() {
          HashMap<Object, Object> maps = new HashMap<Object, Object>();

          {
            maps.put(TRACE_ID, "123456789");
            maps.put(REQUEST_ID, "request-id");
            maps.put("ANY", "ANY");
          }

          @Override
          public <T> T get(Object key) {
            return (T) maps.get(key);
          }

          @Override
          public boolean hasKey(Object key) {
            return maps.containsKey(key);
          }

          @Override
          public int size() {
            return maps.size();
          }

          @Override
          public Stream<Map.Entry<Object, Object>> stream() {
            return maps.entrySet().stream();
          }
        };

    Signal<ContextView> contextViewSignal =
        new Signal<>() {
          @Override
          public Throwable getThrowable() {
            return null;
          }

          @Override
          public Subscription getSubscription() {
            return null;
          }

          @Override
          public ContextView get() {
            return contextView;
          }

          @Override
          public SignalType getType() {
            return SignalType.ON_NEXT;
          }

          @Override
          public ContextView getContextView() {
            return contextView;
          }
        };

    MDCHelper.copyContextToMDCFromSignal(contextViewSignal);
    Assert.assertEquals("123456789", MDC.get(TRACE_ID));
    Assert.assertEquals("request-id", MDC.get(REQUEST_ID));
    Assert.assertNull(MDC.get("ANY"));

    MDCHelper.copyContextToMDCFromSignal(contextViewSignal);
    Assert.assertEquals("123456789", MDC.get(TRACE_ID));
    Assert.assertEquals("request-id", MDC.get(REQUEST_ID));
    Assert.assertNull(MDC.get("ANY"));

    ContextView contextView2 =
        new ContextView() {
          HashMap<Object, Object> maps = new HashMap<Object, Object>();

          @Override
          public <T> T get(Object key) {
            return (T) maps.get(key);
          }

          @Override
          public boolean hasKey(Object key) {
            return maps.containsKey(key);
          }

          @Override
          public int size() {
            return maps.size();
          }

          @Override
          public Stream<Map.Entry<Object, Object>> stream() {
            return maps.entrySet().stream();
          }
        };

    Signal<ContextView> contextViewSignal2 =
        new Signal<>() {
          @Override
          public Throwable getThrowable() {
            return null;
          }

          @Override
          public Subscription getSubscription() {
            return null;
          }

          @Override
          public ContextView get() {
            return contextView2;
          }

          @Override
          public SignalType getType() {
            return SignalType.ON_NEXT;
          }

          @Override
          public ContextView getContextView() {
            return contextView2;
          }
        };
    MDCHelper.copyContextToMDCFromSignal(contextViewSignal2);
    Assert.assertNotEquals(MDC.get(TRACE_ID), "123456789");


    MDCHelper.copyContextToMDC(null);
    Assert.assertNull(MDC.get(TRACE_ID));
  }
}
