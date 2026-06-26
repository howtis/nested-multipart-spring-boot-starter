package io.github.howtis.nestedmultipart;

import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NestedMultipartArgumentResolverTest {

    @Test
    void shouldIncludeFieldPathInConvertStringValueError() throws Exception {
        Method method = NestedMultipartArgumentResolver.class
                .getDeclaredMethod("convertStringValue", String.class, Class.class, String.class);
        method.setAccessible(true);

        InvocationTargetException ex = assertThrows(InvocationTargetException.class, () ->
                method.invoke(null, "abc", Integer.class, "user.age"));

        Throwable cause = ex.getCause();
        assertThat(cause).isInstanceOf(IllegalArgumentException.class);
        assertThat(cause.getMessage())
                .contains("Cannot convert value 'abc'")
                .contains("Integer")
                .contains("for field 'user.age'");
    }

    @Test
    void shouldIncludeFieldPathInConvertStringValueErrorForLong() throws Exception {
        Method method = NestedMultipartArgumentResolver.class
                .getDeclaredMethod("convertStringValue", String.class, Class.class, String.class);
        method.setAccessible(true);

        InvocationTargetException ex = assertThrows(InvocationTargetException.class, () ->
                method.invoke(null, "not-a-number", Long.class, "order.amount"));

        Throwable cause = ex.getCause();
        assertThat(cause).isInstanceOf(IllegalArgumentException.class);
        assertThat(cause.getMessage())
                .contains("Cannot convert value 'not-a-number'")
                .contains("Long")
                .contains("for field 'order.amount'");
    }

    @Test
    void shouldNotThrowForValidIntegerConversion() throws Exception {
        Method method = NestedMultipartArgumentResolver.class
                .getDeclaredMethod("convertStringValue", String.class, Class.class, String.class);
        method.setAccessible(true);

        Object result = method.invoke(null, "42", Integer.class, "user.age");

        assertThat(result).isEqualTo(42);
    }

    @Test
    void shouldNotThrowForStringConversion() throws Exception {
        Method method = NestedMultipartArgumentResolver.class
                .getDeclaredMethod("convertStringValue", String.class, Class.class, String.class);
        method.setAccessible(true);

        Object result = method.invoke(null, "hello", String.class, "field");

        assertThat(result).isEqualTo("hello");
    }
}
