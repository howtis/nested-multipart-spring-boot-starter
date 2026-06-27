package io.github.howtis.nestedmultipart;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.http.codec.multipart.FormFieldPart;
import org.springframework.http.codec.multipart.Part;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.BindingContext;
import org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.validation.ConstraintViolation;
import org.springframework.validation.BindException;
import org.springframework.web.bind.support.WebExchangeBindException;

/**
 * Reactive {@link HandlerMethodArgumentResolver} that binds {@code multipart/form-data}
 * requests onto parameters annotated with {@link NestedMultipart} in a Spring WebFlux
 * environment.
 *
 * <p>Text fields are read from {@link FormFieldPart} and file fields from
 * {@link FilePart}. JSON parts ({@code Content-Type: application/json}) are deserialized
 * via Jackson and merged into the DTO. Shared record construction logic is delegated to
 * {@link NestedMultipartCore}.</p>
 */
public class ReactiveNestedMultipartArgumentResolver implements HandlerMethodArgumentResolver {

    private final ReactiveFilePartFieldInjector injector = new ReactiveFilePartFieldInjector();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final jakarta.validation.Validator validator;

    public ReactiveNestedMultipartArgumentResolver() {
        this.validator = null;
    }

    public ReactiveNestedMultipartArgumentResolver(jakarta.validation.Validator validator) {
        this.validator = validator;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(NestedMultipart.class);
    }

    @Override
    public Mono<Object> resolveArgument(MethodParameter parameter,
                                         BindingContext bindingContext,
                                         ServerWebExchange exchange) {
        Class<?> paramType = parameter.getParameterType();
        String paramName = resolveParameterName(parameter);

        return exchange.getMultipartData()
                .flatMap(parts -> collectParts(parts, paramName))
                .map(valueMap -> {
                    Object result;
                    if (paramType.isRecord() || NestedMultipartCore.isKotlinDataClass(paramType)) {
                        result = NestedMultipartCore.construct(
                                paramType, "", valueMap, paramName, FilePart.class);
                    } else {
                        result = resolveRegularBean(paramType, valueMap, paramName);
                    }

                    if (NestedMultipartValidator.hasValidAnnotation(parameter) && validator != null) {
                        @SuppressWarnings("unchecked")
                        Set<ConstraintViolation<Object>> violations = validator.validate(result);
                        if (!violations.isEmpty()) {
                            BindException bindException = NestedMultipartValidator.toBindException(
                                    violations, result, paramName);
                            throw new WebExchangeBindException(parameter, bindException);
                        }
                    }

                    return result;
                });
    }

    /**
     * Converts {@link MultiValueMap} of parts into a flat value map keyed by
     * dot-path relative to the parameter name.
     */
    private Mono<Map<String, Object>> collectParts(MultiValueMap<String, Part> parts,
                                                     String paramName) {
        Map<String, Object> valueMap = new HashMap<>();
        Set<String> textBoundFields = new HashSet<>();
        List<Mono<Void>> jsonMerges = new ArrayList<>();
        String prefix = paramName + ".";

        for (Map.Entry<String, List<Part>> entry : parts.entrySet()) {
            String name = entry.getKey();
            List<Part> partList = entry.getValue();

            boolean isDirectMatch = name.equals(paramName);
            boolean isPrefixedMatch = name.startsWith(prefix);
            if (!isDirectMatch && !isPrefixedMatch) {
                continue;
            }

            for (Part part : partList) {
                if (part instanceof FormFieldPart formField) {
                    String key = isDirectMatch ? name : name.substring(prefix.length());
                    String value = formField.value();
                    addTextValue(valueMap, key, value);
                    textBoundFields.add(key);
                } else if (part instanceof FilePart filePart) {
                    if (isJsonContentType(filePart)) {
                        if (isDirectMatch) {
                            jsonMerges.add(mergeJsonPart(filePart, valueMap,
                                    textBoundFields, paramName));
                        }
                    } else {
                        String key = isDirectMatch ? name : name.substring(prefix.length());
                        addFileToValueMap(valueMap, key, filePart);
                    }
                }
            }
        }

        if (jsonMerges.isEmpty()) {
            return Mono.just(valueMap);
        }

        return Mono.when(jsonMerges).thenReturn(valueMap);
    }

    private void addTextValue(Map<String, Object> valueMap, String key, String value) {
        Object existing = valueMap.get(key);
        if (existing instanceof List<?> list) {
            @SuppressWarnings("unchecked")
            List<String> stringList = (List<String>) list;
            stringList.add(value);
        } else if (existing != null) {
            List<String> list = new ArrayList<>();
            list.add(existing.toString());
            list.add(value);
            valueMap.put(key, list);
        } else {
            valueMap.put(key, value);
        }
    }

    @SuppressWarnings("unchecked")
    private void addFileToValueMap(Map<String, Object> valueMap, String key, FilePart filePart) {
        Object existing = valueMap.get(key);
        if (existing instanceof List) {
            ((List<Object>) existing).add(filePart);
        } else if (existing != null) {
            List<Object> list = new ArrayList<>();
            list.add(existing);
            list.add(filePart);
            valueMap.put(key, list);
        } else {
            valueMap.put(key, filePart);
        }
    }

    private Mono<Void> mergeJsonPart(FilePart filePart, Map<String, Object> valueMap,
                                       Set<String> textBoundFields, String paramName) {
        return DataBufferUtils.join(filePart.content())
                .map(buffer -> {
                    byte[] bytes = new byte[buffer.readableByteCount()];
                    buffer.read(bytes);
                    DataBufferUtils.release(buffer);
                    return new String(bytes, StandardCharsets.UTF_8);
                })
                .doOnNext(json -> {
                    try {
                        Map<String, Object> jsonFields = objectMapper.readValue(json,
                                new TypeReference<Map<String, Object>>() {});
                        for (Map.Entry<String, Object> fieldEntry : jsonFields.entrySet()) {
                            if (textBoundFields.contains(fieldEntry.getKey())) {
                                throw new IllegalStateException(
                                        "Conflict detected for @NestedMultipart parameter '"
                                                + paramName + "': field '" + fieldEntry.getKey()
                                                + "' is present in both JSON part and form-data text parameter");
                            }
                            valueMap.put(fieldEntry.getKey(), fieldEntry.getValue());
                        }
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to process JSON part for parameter '"
                                + paramName + "'", e);
                    }
                })
                .then();
    }

    private Object resolveRegularBean(Class<?> paramType,
                                       Map<String, Object> valueMap,
                                       String paramName) {
        Object target = createTargetInstance(paramType);

        PathTracker tracker = new PathTracker();
        injector.inject(target, valueMap, tracker);

        return target;
    }

    private Object createTargetInstance(Class<?> type) {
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

    private static boolean isJsonContentType(FilePart filePart) {
        org.springframework.http.MediaType mediaType = filePart.headers().getContentType();
        return mediaType != null && mediaType.includes(org.springframework.http.MediaType.APPLICATION_JSON);
    }
}
