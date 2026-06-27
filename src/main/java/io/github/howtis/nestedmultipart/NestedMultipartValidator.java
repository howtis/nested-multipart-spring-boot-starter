package io.github.howtis.nestedmultipart;

import jakarta.validation.ConstraintViolation;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;

import java.util.Set;

/**
 * Shared validation utility for {@code @NestedMultipart} argument resolvers.
 *
 * <p>Encapsulates detection of {@code @Valid} / {@code @Validated} annotations
 * and conversion of {@link ConstraintViolation} sets into Spring's
 * {@link BindException} with proper dot-path field names.</p>
 */
public final class NestedMultipartValidator {

    private NestedMultipartValidator() {
    }

    /**
     * Checks whether the given method parameter has either
     * {@code @Valid} (Jakarta) or {@code @Validated} (Spring) annotation.
     *
     * @param parameter the method parameter to check
     * @return {@code true} if validation should be triggered
     */
    public static boolean hasValidAnnotation(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(jakarta.validation.Valid.class)
                || parameter.hasParameterAnnotation(Validated.class);
    }

    /**
     * Converts a set of {@link ConstraintViolation} objects into a
     * {@link BindException} with field errors keyed by dot-path names
     * (e.g., {@code form.title}).
     *
     * @param violations the validation violations
     * @param target     the validated object
     * @param objectName the top-level parameter name (prefix for field paths)
     * @return a {@link BindException} containing all field errors
     */
    public static BindException toBindException(
            Set<ConstraintViolation<Object>> violations,
            Object target, String objectName) {
        BindException bindException = new BindException(target, objectName);
        for (ConstraintViolation<Object> violation : violations) {
            String field = objectName + "." + violation.getPropertyPath().toString();
            String message = violation.getMessage();
            bindException.addError(new FieldError(
                    objectName, field, violation.getInvalidValue(),
                    false, null, null, message));
        }
        return bindException;
    }
}
