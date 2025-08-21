package com.vincent.sessionwithqos.util;


import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.vincent.sessionwithqos.util.ExceptionCapture.ExceptionalCallback;
import org.junit.Assert;
import org.junit.Test;

public class ExceptionCaptureTest {

  @Test
  public void hasCause() {
    RuntimeException source = new RuntimeException(new IllegalArgumentException(""));
    Assert.assertTrue(ExceptionCapture.hasCause(source, IllegalArgumentException.class));
    Assert.assertFalse(ExceptionCapture.hasCause(new RuntimeException(), IllegalArgumentException.class));
  }

  @Test
  public void onException() {
    ExceptionCapture.onException(getIllegalException("not my fault")).expect(IllegalStateException.class) ;
  }

  @Test
  public void capture_with_specifiedException() {

    ExceptionCapture.on(getIllegalException("not my fault")).expect(IllegalStateException.class) ;

    try {
      ExceptionCapture.on(getIllegalException("my fault"))
          .expect(IllegalArgumentException.class) ;  //NOSONAR
      fail();
    } catch (AssertionError e) {
      //not captured, throw raw exception
      Assert.assertEquals("No expected exception[IllegalArgumentException] found.", e.getMessage());
    }
  }


  private static ExceptionalCallback getIllegalException(String message) {
    return () -> {
      throw new IllegalStateException(message);
    };
  }

  @Test
  public void capture_with_specifiedException_and_msg_substring() {
    ExceptionCapture.on(getIllegalException("not my fault"))
        .expect(IllegalStateException.class, "my fault") ;

    try {
      ExceptionCapture.on(getIllegalException("not my fault"))
          .expect(IllegalStateException.class, "your fault") ;
    } catch (AssertionError e) {
      //exception is matched but message is not matched
      Assert.assertEquals("No expected keyword[your fault] found in Exception message: [not my fault].", e.getMessage());
    }
  }

  @Test
  public void capture_with_message_consumer() {
    ExceptionCapture.on(()-> {
      throw new IllegalArgumentException("my fault");
    }).expect(IllegalArgumentException.class, e-> assertTrue(e.getMessage().contains("fault"))) ;
    try {
      ExceptionCapture.on(() -> {
        throw new IllegalArgumentException("my fault");
      }).expect(IllegalArgumentException.class, e-> assertTrue(e.getMessage().contains("You fault"))) ;
    } catch (AssertionError e) {
      //not captured, throw raw exception
    }
  }

  @Test
  public void capture_with_throwNoneRuntimeException() {
    ExceptionCapture.on(() -> {
      throw new Exception("hello");
    }).expect(Exception.class, "hello") ;
  }

  @Test
  public void capture_with_assert_message_only() {
    ExceptionalCallback helloWorld = () -> {
      throw new Exception("hello, world");
    };
    ExceptionCapture.on(helloWorld).expect("hello") ;

    ExceptionCapture.on(helloWorld).expect("hello", "world") ;

    try {
      ExceptionCapture.on(() -> {
        throw new Exception("hello");
      }).expect("nobody") ; //NOSONAR
      fail();
    } catch (AssertionError e) {
      Assert.assertEquals("No expected keyword[nobody] found in Exception message: [hello].", e.getMessage());
    }

    try {
      ExceptionCapture.on(() -> {}).expect("nobody") ;
      fail();
    } catch (AssertionError e) {
      Assert.assertTrue(e.getMessage(), e.getMessage().contains("[No expected Exception happened.]"));
    }
  }

}