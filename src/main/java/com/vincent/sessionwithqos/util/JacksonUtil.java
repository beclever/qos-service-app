package com.vincent.sessionwithqos.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

/**
 * @author emeezhg
 */
@Slf4j
public class JacksonUtil {
  private static final ObjectMapper OBJECT_MAPPER =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
  private static final String EMPTY = "";

  private JacksonUtil() {
    //NOSONAR
  }

  public static <T> String toString(T obj) {
    try {
      return OBJECT_MAPPER.writeValueAsString(obj);
    } catch (JsonProcessingException e) {
      log.warn("write object as json string error");
      if (log.isDebugEnabled()) {
        log.debug("write object:{} to json string error", obj, e);
      }
      return EMPTY;
    }
  }

  public static <T> T fromJson(String json, Class<T> classOfT) {
    try {
      return OBJECT_MAPPER.readValue(json, classOfT);
    } catch (JsonProcessingException e) {
      log.warn("read object from json string error");
      if (log.isDebugEnabled()) {
        log.debug("read json string:{} to object:{} error", json, classOfT, e);
      }
      return null;
    }
  }
}
