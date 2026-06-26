package io.github.howtis.nestedmultipart;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to enable binding of multipart form data onto nested DTOs.
 * Text and primitive fields are bound via {@code ServletRequestDataBinder},
 * and {@code MultipartFile} fields are injected via recursive reflection traversal.
 *
 * <pre>{@code
 * @PostMapping("/submit")
 * public ResponseEntity<?> submit(@NestedMultipart PostForm form) { ... }
 * }</pre>
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface NestedMultipart {

    /**
     * The parameter name. When left empty (the default), the parameter name is
     * inferred from the reflection metadata.
     *
     * @return the parameter name, or empty string to use reflection metadata
     */
    String value() default "";
}
