package com.vincent.sessionwithqos.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.util.Map;
import org.junit.Test;

public class JsonUtilTest {

  @Test
  public void toMap() throws JsonProcessingException {
    Map<String, String> result = JsonUtil.toMap("{\"a\":\"123\"}", String.class, String.class);
    assertEquals("123", result.get("a"));

    result = JsonUtil.toMap("{}", String.class, String.class);
    assertTrue(result.isEmpty());
  }
}