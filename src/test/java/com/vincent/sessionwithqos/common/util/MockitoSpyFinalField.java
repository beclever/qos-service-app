
package com.vincent.sessionwithqos.common.util;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

public class MockitoSpyFinalField {

    private MockitoSpyFinalField() {
    }

    public static <T, F> void mock(Class<T> target, Class<F> staticFinalField, F value) {
        Field[] fields = target.getDeclaredFields();
        for (Field field : fields) {
            Class<?> fieldClazz = field.getType();
            if (fieldClazz.equals(staticFinalField)) {
                try {
                    field.setAccessible(true);
                    Field modifiersField = Field.class.getDeclaredField("modifiers");
                    modifiersField.setAccessible(true);
                    modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
                    field.set(null, value);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }
    }

    public static void setFinalStatic(Field field, Object obj, Object val)
            throws NoSuchFieldException, SecurityException, IllegalArgumentException, IllegalAccessException {
        field.setAccessible(true);
        Field modifiersField = Field.class.getDeclaredField("modifiers");
        modifiersField.setAccessible(true);
        modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        field.set(obj, val);
    }
}
