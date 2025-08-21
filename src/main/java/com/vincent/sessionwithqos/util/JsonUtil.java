
package com.vincent.sessionwithqos.util;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.type.TypeFactory;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.util.Iterator;
import java.util.Map;

public final class JsonUtil {

  private static final ObjectMapper objectMapper;
  private static final TypeFactory typeFactory;

  static {
    objectMapper =
        JsonMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS, true)
            .configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false)
            .addModule(new JavaTimeModule())
            .disable(MapperFeature.DEFAULT_VIEW_INCLUSION)
            .build()
            .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    typeFactory = objectMapper.getTypeFactory();
  }

  private JsonUtil() {}

  public static String toJson(Object obj) throws JsonProcessingException {
    return objectMapper.writeValueAsString(obj);
  }

  public static JsonNode read(String str) throws JsonProcessingException {
    return null == str ? JsonNodeFactory.instance.nullNode() : objectMapper.readTree(str);
  }

  public static <T> T fromJson(String str, Class<T> value) throws JsonProcessingException {
    return null == str ? null : objectMapper.readValue(str, value);
  }

  public static <T> T fromType(String str, TypeReference<T> value) throws JsonProcessingException {
    return objectMapper.readValue(str, value);
  }

  public static <T> T[] fromJsonArray(String str, Class<T> value) throws JsonProcessingException {
    return objectMapper.readValue(str, typeFactory.constructArrayType(value));
  }

  public static <T> T toJavaObj(Object obj, Class<T> value) {
    return objectMapper.convertValue(obj, value);
  }

  public static JsonNode toJsonNode(Object obj) {
    return objectMapper.convertValue(obj, JsonNode.class);
  }

  public static <K, V> Map<K, V> toMap(String jsonString, Class<K> keyType, Class<V> valueType)
      throws JsonProcessingException {
    JavaType type = objectMapper.getTypeFactory().constructMapType(Map.class, keyType, valueType);
    return objectMapper.readValue(jsonString, type);
  }

  public static JsonNode mergePatch(JsonNode target, JsonNode patch) {
    if (patch == null) {
      return null;
    }
    // replace for array
    if (!patch.isObject()) {
      return patch;
    }
    if (target == null || !target.isObject()) {
      return patch;
    }
    Iterator<String> patchFields = patch.fieldNames();
    while (patchFields.hasNext()) {
      String patchField = patchFields.next();
      JsonNode patchValue = patch.get(patchField);
      if (patchValue.isNull()) {
        JsonNode targetValue = target.get(patchField);
        if (targetValue != null && !targetValue.isMissingNode()) {
          ((ObjectNode) target).remove(patchField);
        }
      } else {
        ((ObjectNode) target).replace(patchField, mergePatch(target.get(patchField), patchValue));
      }
    }
    return target;
  }
}
