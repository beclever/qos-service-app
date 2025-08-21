package com.vincent.sessionwithqos.util;



import ch.qos.logback.classic.Level;
import com.vincent.ees.common.util.lang.Op;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.google.common.base.Throwables;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;

/**
 * A utility class to simple the simple log operation to make code cleaner.
 */
public class LogHelper {
  public static final SuppressLogger suppressLogger = new SuppressLogger();
  public static final List<Class<?>> COMMON_UNTRACEABLE_CLASSES =
      List.of(NullPointerException.class, ArrayIndexOutOfBoundsException.class,
          NumberFormatException.class, ClassCastException.class); // NOSONAR

  private LogHelper() {
    //NOSONAR
  }

  /** Output the debug log, but will only output the message have been changed in 30 seconds. */
  public static void deduplicateDebug(Logger logger, String key, String message, Object... args) {
    suppressLogger.debug(logger, key, message, args);
  }

  /**
   * Log the error info to debug level with the error details.
   * the message should be string not end with . or ,
   * <eg>
   *   given the message "Some error happened"
   *   then we log 2 messages.
   *   log.debug("Some error happened, detail: {}.", error.getMessage());
   *   log.error("Some error happened.", error);
   * </eg>
   */
  public static void debug(Logger logger, Throwable error, String message) {
    logError(logger, Level.DEBUG, error, message);
  }

  public static void error(Logger logger, Throwable error, String message) {
    logError(logger, Level.ERROR, error, message);
  }

  /**
   * Help to print error in warning level.
   */
  public static void warn(Logger logger, Throwable error, String message) {
    logError(logger, Level.WARN, error, message);
  }

  protected static void logError(Logger logger, Level level, Throwable error, String message) {
    String cleanedMessage = message.endsWith(".")
        ? StringUtils.substringBeforeLast(message, ".").trim() : message;
    String errorMsg = getMessage(error);
    String template = "{}, error: {}.";
    if (level == Level.DEBUG) {
      logger.debug(template, cleanedMessage, errorMsg);
    }
    
    if (level == Level.ERROR) {
      logger.error(template, cleanedMessage, errorMsg);
    }

    if (level == Level.WARN) {
      logger.warn(template, cleanedMessage, errorMsg);
    }

    if (logger.isDebugEnabled() || needsForcePrintStackTrace(error)) {
      logger.error("Error detail:", error);
    }
  }

  /**
   * Some exception such as NullPointerException will be untraceable without error stack.
   */
  protected static boolean needsForcePrintStackTrace(Throwable error) {
    return Op.any(COMMON_UNTRACEABLE_CLASSES, clz -> clz.isAssignableFrom(error.getClass()));
  }

  protected static String getMessage(Throwable error) {
    if (Op.notEmpty(error.getMessage())) {
      return error.getMessage();
    }
    String msg = Optional.ofNullable(Throwables.getRootCause(error)).orElse(error).getMessage();
    if (Op.empty(msg)) {
      msg = StringUtils.trim(ExceptionUtils.getMessage(error));
    }
    return msg;
  }

  static class SuppressLogger {
    private final Cache<String, AtomicReference<String>> logCache =  Caffeine.newBuilder()
        .expireAfterWrite(30, TimeUnit.SECONDS)
        .maximumSize(1000)
        .build();

    /**
     * Output log with suppress mode which only output the log when it changed.
     *
     */
    void suppressLog(Logger logger, Level event, String key, String message, Object... args) {
      String logMsg = Op.str(message, args);
      AtomicReference<String> m = logCache.get(key, k -> new AtomicReference<>());
      // we don't need to guarantee no any real thread conflict overwrite issue here,
      // just control the flood.
      if (Op.notEq(logMsg, m.get())) {
        m.set(logMsg);
        if (Op.eq(event, Level.DEBUG)) {
          logger.debug(logMsg);
        }
        if (Op.eq(event, Level.WARN)) {
          logger.warn(logMsg);
        }
      }
    }

    public void debug(Logger logger, String key, String message, Object... args) {
      suppressLog(logger, Level.DEBUG, key, message, args);
    }

    public void warn(Logger logger, String key, String message, Object... args) {
      suppressLog(logger, Level.WARN, key, message, args);
    }
  }
}
