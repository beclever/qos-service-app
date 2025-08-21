package com.vincent.sessionwithqos.util;

.ees.common.util.lang.Op;
import java.util.function.Consumer;
import org.apache.commons.lang3.StringUtils;

/**
 * A util to help simple the UT or some error handling if no JUnit 5 can be applied.
 */
public class ExceptionCapture {

  public static final String NO_EXPECTED_EXCEPTION_HAPPENED = "No expected Exception happened.";

  /**
   * a inner interface to avoid use callback interface which need return something.
   */
  @FunctionalInterface
  public interface ExceptionalCallback {
    void call() throws Exception;   //NOSONAR
  }

  protected ExceptionalCallback executor;

  private ExceptionCapture(ExceptionalCallback callable) {
    this.executor = callable;
  }

  /**
   * a long name mettod as the "on", so that it can has more readable by using static import.
   * <pre>
   *   onException(()-> validationService.validateCompositeOperation(operation))
   *                 .expect(expected);
   * </pre>
   *
   */
  public static ExceptionCapture onException(ExceptionalCallback callable) {
    return new ExceptionCapture(callable);
  }

  /**
   * a short name method as onException, suggest use onException by static import.
   */
  public static ExceptionCapture on(ExceptionalCallback callable) {
    return new ExceptionCapture(callable);
  }

  /**
   * Pass the exception to the consumer to process so that it can support more flexible handling.
   * <pre>
   *
   *      ExceptionCapture.on(()-> updateDevice(device))
   *                 .expect(NotFoundException.class, e -> {
   *                     logger.debug("cannot find device by id: {}", deviceId);
   *                     //raise alarm.
   *                 };
   *
   * </pre>
   * Notes: why not use try-catch to do this ?
   * it can avoid writing the verbose code in some UT cases.
   * eg
   * <pre>
   *     try{
   *         updateDevice(device);
   *         fail();
   *     } catch(NotFoundException e) {
   *         assertEquals(4044, e.getErrorCode());
   *     }
   *
   * </pre>
   * compare
   * <pre>
   *     ExceptionCapture.on(()-> updateDevice(device))
   *          .expect(NotFoundException.class,  e-> assertEquals(4044, e.getErrorCode()));
   * </pre>
   *  but I'm wondering if we really need this, it seems like we should use expectXxx to simple
   *  the code more.
   */
  public <T> void expect(Class<T> expectedException, Consumer<T> messageChecker) {
    try {
      executor.call();
      throw new IllegalStateException(NO_EXPECTED_EXCEPTION_HAPPENED);
    } catch (Exception e) {
      if (e.getClass() != expectedException) {
        String message = Op.str("No expected exception[{}] found.",
            expectedException.getSimpleName());
        throw new AssertionError(message);
      }
      if (messageChecker != null) { // NOSONAR
        messageChecker.accept((T) e); // NOSONAR
      }
    }
  }

  public <T> void expect(Class<T> expectedException) {
    expect(expectedException, (Consumer<T>) null);
  }

  /**
   * confirm the specified exception happened and the message include the string.
   *
   * @param expectedException expected exception.
   * @param messageKeyword some string should be included in message.
   */
  public <T> void expect(Class<T> expectedException, String messageKeyword) {
    expect(expectedException, e -> assertMessage((Exception) e, messageKeyword));
  }


  /**
   * Capture any exception and compare the message info.
   */
  public void expect(String ... messageKeywords) {
    try {
      executor.call();
      throw new IllegalStateException(NO_EXPECTED_EXCEPTION_HAPPENED);
    } catch (Exception e) {
      Op.each(messageKeywords, k -> assertMessage(e, k));
    }
  }

  private void assertMessage(Exception e, String messageKeyword) {
    String errorMsg = e.getMessage();
    if (Op.notEmpty(messageKeyword) && !StringUtils.contains(errorMsg, messageKeyword)) {
      String message = Op.str("No expected keyword[{}] found in Exception message: [{}].",
          messageKeyword, errorMsg);
      throw new AssertionError(message);
    }
  }

  /** The exception is kind of expected class. */
  public static <T> boolean hasCause(Exception source, Class<T> causeClass) {
    return source != null
        && source.getCause() != null  && source.getCause().getClass() == causeClass;
  }
}
