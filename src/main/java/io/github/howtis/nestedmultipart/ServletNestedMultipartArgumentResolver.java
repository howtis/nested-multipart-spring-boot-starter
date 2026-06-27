package io.github.howtis.nestedmultipart;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletRequest;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.core.MethodParameter;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindException;
import org.springframework.validation.DataBinder;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.validation.ConstraintViolation;
import org.springframework.web.bind.MethodArgumentNotValidException;

/**
 * {@link HandlerMethodArgumentResolver} that binds {@code multipart/form-data}
 * requests onto parameters annotated with {@link NestedMultipart}.
 *
 * <p>Text and primitive fields are bound via {@link DataBinder}.
 * JSON parts ({@code Content-Type: application/json}) are deserialized
 * via Jackson and merged into the DTO, with a conflict raised when a field
 * appears in both a text parameter and a JSON part.
 * {@link MultipartFile} fields are injected via
 * {@link ServletMultipartFileFieldInjector} using dot-path matching against the
 * {@link MultipartRequest}.</p>
 */
public class ServletNestedMultipartArgumentResolver implements HandlerMethodArgumentResolver {

    private final ServletMultipartFileFieldInjector injector = new ServletMultipartFileFieldInjector();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final jakarta.validation.Validator validator;

    public ServletNestedMultipartArgumentResolver() {
        this.validator = null;
    }

    public ServletNestedMultipartArgumentResolver(jakarta.validation.Validator validator) {
        this.validator = validator;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(NestedMultipart.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter,
                                   ModelAndViewContainer mav,
                                   NativeWebRequest webRequest,
                                   WebDataBinderFactory binderFactory) throws Exception {
        Class<?> paramType = parameter.getParameterType();
        if (paramType.isRecord() || NestedMultipartCore.isKotlinDataClass(paramType)) {
            return resolveConstructiveArgument(parameter, webRequest);
        }
        return resolveRegularArgument(parameter, webRequest);
    }

    /**
     * Constructive binding for records and Kotlin data classes: collects all
     * request values and builds the object tree bottom-up, since these types
     * cannot be mutated after construction.
     */
    private Object resolveConstructiveArgument(MethodParameter parameter,
                                                NativeWebRequest webRequest) throws Exception {
        Class<?> targetType = parameter.getParameterType();
        ServletRequest servletRequest = webRequest.getNativeRequest(ServletRequest.class);
        if (servletRequest == null) {
            throw new IllegalStateException(
                    "No ServletRequest available for @NestedMultipart parameter '"
                            + parameter.getParameterName() + "'");
        }
        String paramName = resolveParameterName(parameter);

        // Collect all request data into a flat value map keyed by dot-path
        // relative to the parameter prefix, e.g. "title", "attachment.file", etc.
        Map<String, Object> valueMap = collectRequestValues(servletRequest, paramName);

        Object result = NestedMultipartCore.construct(targetType, "", valueMap, paramName, MultipartFile.class);

        if (NestedMultipartValidator.hasValidAnnotation(parameter) && validator != null) {
            Set<ConstraintViolation<Object>> violations = validator.validate(result);
            if (!violations.isEmpty()) {
                BindException bindException = NestedMultipartValidator.toBindException(
                        violations, result, paramName);
                throw new MethodArgumentNotValidException(parameter, bindException.getBindingResult());
            }
        }

        return result;
    }

    /**
     * Existing mutable binding for regular classes using DataBinder + injector.
     */
    private Object resolveRegularArgument(MethodParameter parameter,
                                           NativeWebRequest webRequest) throws Exception {
        Object target = createTargetInstance(parameter);

        ServletRequest servletRequest = webRequest.getNativeRequest(ServletRequest.class);
        if (servletRequest == null) {
            throw new IllegalStateException(
                    "No ServletRequest available for @NestedMultipart parameter '"
                            + parameter.getParameterName() + "'");
        }

        String paramName = resolveParameterName(parameter);
        String prefix = paramName + ".";
        MutablePropertyValues mpvs = new MutablePropertyValues();
        Set<String> textBoundFields = new HashSet<>();
        Enumeration<String> paramNames = servletRequest.getParameterNames();
        while (paramNames.hasMoreElements()) {
            String name = paramNames.nextElement();
            if (name.startsWith(prefix)) {
                String stripped = name.substring(prefix.length());
                mpvs.add(stripped, servletRequest.getParameterValues(name));
                textBoundFields.add(stripped);
            }
        }
        DataBinder binder = new DataBinder(target, paramName);
        binder.bind(mpvs);

        if (servletRequest instanceof MultipartRequest multipartRequest) {
            processJsonParts(target, multipartRequest, paramName, textBoundFields);
        }

        if (servletRequest instanceof MultipartRequest multipartRequest) {
            PathTracker tracker = new PathTracker();
            tracker.push(paramName);
            injector.inject(target, multipartRequest, tracker);
        }

        if (NestedMultipartValidator.hasValidAnnotation(parameter) && validator != null) {
            Set<ConstraintViolation<Object>> violations = validator.validate(target);
            for (ConstraintViolation<Object> violation : violations) {
                String field = violation.getPropertyPath().toString();
                binder.getBindingResult().addError(new FieldError(
                        paramName, field, violation.getInvalidValue(),
                        false, null, null, violation.getMessage()));
            }
        }

        if (binder.getBindingResult().hasErrors()) {
            throw new MethodArgumentNotValidException(parameter, binder.getBindingResult());
        }

        return target;
    }

    private Object createTargetInstance(MethodParameter parameter) {
        Class<?> type = parameter.getParameterType();
        try {
            return type.getDeclaredConstructor().newInstance();
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(
                    "Cannot instantiate '" + type.getName()
                            + "': no default constructor. "
                            + "@NestedMultipart DTOs must have a no-arg constructor.",
                    e);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to instantiate '" + type.getName() + "'",
                    e);
        }
    }

    /**
     * Collects all request values (text parameters, multipart files, JSON parts)
     * into a flat map keyed by dot-path relative to the parameter name.
     */
    private Map<String, Object> collectRequestValues(ServletRequest servletRequest,
                                                       String paramName) throws Exception {
        Map<String, Object> values = new HashMap<>();
        String prefix = paramName + ".";

        // Text parameters
        Enumeration<String> paramNames = servletRequest.getParameterNames();
        while (paramNames.hasMoreElements()) {
            String name = paramNames.nextElement();
            if (name.startsWith(prefix)) {
                String key = name.substring(prefix.length());
                String[] paramValues = servletRequest.getParameterValues(name);
                if (paramValues != null && paramValues.length == 1) {
                    values.put(key, paramValues[0]);
                } else if (paramValues != null) {
                    values.put(key, paramValues);
                }
            }
        }

        // Multipart files
        if (servletRequest instanceof MultipartRequest multipartRequest) {
            Iterator<String> fileNames = multipartRequest.getFileNames();
            while (fileNames.hasNext()) {
                String name = fileNames.next();
                if (name.equals(paramName)) {
                    // JSON part - handled below
                    MultipartFile part = multipartRequest.getFile(name);
                    if (part != null && isJsonContentType(part.getContentType())) {
                        Map<String, Object> jsonFields = parseJsonPart(part);
                        for (Map.Entry<String, Object> entry : jsonFields.entrySet()) {
                            if (values.containsKey(entry.getKey())) {
                                throw new IllegalStateException(
                                        "Conflict detected for @NestedMultipart parameter '"
                                                + paramName + "': field '" + entry.getKey()
                                                + "' is present in both JSON part and form-data text parameter");
                            }
                            values.put(entry.getKey(), entry.getValue());
                        }
                    }
                } else if (name.startsWith(prefix)) {
                    String key = name.substring(prefix.length());
                    List<MultipartFile> files = multipartRequest.getFiles(name);
                    if (files != null && files.size() == 1) {
                        values.put(key, files.get(0));
                    } else if (files != null && !files.isEmpty()) {
                        values.put(key, files);
                    }
                }
            }
        }

        return values;
    }

    private Map<String, Object> parseJsonPart(MultipartFile part) throws Exception {
        byte[] bytes = part.getBytes();
        String json = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
    }

    private String resolveParameterName(MethodParameter parameter) {
        NestedMultipart annotation = parameter.getParameterAnnotation(NestedMultipart.class);
        if (annotation != null && StringUtils.hasText(annotation.value())) {
            return annotation.value();
        }
        String parameterName = parameter.getParameterName();
        if (parameterName == null) {
            throw new IllegalArgumentException(
                    "Cannot determine parameter name for @NestedMultipart parameter. "
                            + "Either set a value in the annotation or compile with -parameters.");
        }
        return parameterName;
    }

    private void processJsonParts(Object target, MultipartRequest request,
                                   String paramName, Set<String> textBoundFields) throws Exception {
        Iterator<String> fileNames = request.getFileNames();
        while (fileNames.hasNext()) {
            String partName = fileNames.next();
            if (!partName.equals(paramName)) {
                continue;
            }
            MultipartFile part = request.getFile(partName);
            if (part != null && isJsonContentType(part.getContentType())) {
                processJsonPart(target, part, textBoundFields, paramName);
            }
        }
    }

    private void processJsonPart(Object target, MultipartFile part,
                                  Set<String> textBoundFields, String paramName) throws Exception {
        byte[] bytes = part.getBytes();
        String json = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        Map<String, Object> jsonFields = objectMapper.readValue(json,
                new TypeReference<Map<String, Object>>() {});

        for (Map.Entry<String, Object> entry : jsonFields.entrySet()) {
            String fieldName = entry.getKey();
            if (textBoundFields.contains(fieldName)) {
                throw new IllegalStateException(
                        "Conflict detected for @NestedMultipart parameter '" + paramName
                                + "': field '" + fieldName
                                + "' is present in both JSON part and form-data text parameter");
            }
        }

        objectMapper.readerForUpdating(target).readValue(json);
    }

    private static boolean isJsonContentType(String contentType) {
        return contentType != null && contentType.startsWith("application/json");
    }
}
