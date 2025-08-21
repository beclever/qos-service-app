
package com.vincent.sessionwithqos.common.util;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import org.slf4j.LoggerFactory;
import org.slf4j.bridge.SLF4JBridgeHandler;

/**
 * @author ezjixku
 * @date 8/31/2022
 */
public class LogbackHelper {
  private LogbackHelper() {}

  public static void setRootAsInfo() {
    Logger root = (Logger) LoggerFactory.getLogger("ROOT");
    root.setLevel(Level.INFO);
  }

  public static void startLoggerContext() {
    LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
    context.start();
    SLF4JBridgeHandler.removeHandlersForRootLogger();
    SLF4JBridgeHandler.install();
  }
}
