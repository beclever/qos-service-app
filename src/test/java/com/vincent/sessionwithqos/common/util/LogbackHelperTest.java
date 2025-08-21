
package com.vincent.sessionwithqos.common.util;

import ch.qos.logback.classic.Logger;
import org.junit.Assert;
import org.junit.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.bridge.SLF4JBridgeHandler;

public class LogbackHelperTest{

  @Test
  public void setRootAsInfo() {
    LogbackHelper.setRootAsInfo();
    Logger root = (Logger) LoggerFactory.getLogger("ROOT");
    Assert.assertEquals("INFO", root.getLevel().levelStr);
  }

  @Test
  public void startLoggerContext() {
    LogbackHelper.startLoggerContext();
    Assert.assertTrue(SLF4JBridgeHandler.isInstalled());
  }
}
