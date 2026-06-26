package io.github.howtis.nestedmultipart;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to trigger the two-pass binding process for multipart form data on
 * nested DTOs. The annotated controller parameter will first have its text/primitive
 * fields bound via {@code ServletRequestDataBinder} (Pass 1), then have its
 * {@code MultipartFile} fields injected via recursive reflection traversal (Pass 2).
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
