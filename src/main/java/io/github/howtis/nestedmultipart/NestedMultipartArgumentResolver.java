package io.github.howtis.nestedmultipart;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletRequest;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.core.MethodParameter;
import org.springframework.util.StringUtils;
import org.springframework.validation.DataBinder;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

import java.util.Enumeration;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * {@link HandlerMethodArgumentResolver} that performs multi-pass binding for
 * {@code multipart/form-data} requests on parameters annotated with
 * {@link NestedMultipart}.
 *
 * <p><strong>Pass 1</strong>: Uses {@link DataBinder} to bind
 * text/primitive fields from the request onto the DTO.</p>
 *
 * <p><strong>Pass 1.5</strong>: Processes JSON parts
 * ({@code Content-Type: application/json}) via Jackson deserialization,
 * merging their fields into the DTO. A conflict is raised when a field
 * appears in both a text parameter and a JSON part.</p>
 *
 * <p><strong>Pass 2</strong>: Uses {@link MultipartFileFieldInjector} to
 * recursively traverse the DTO tree and inject {@code MultipartFile} fields
 * via dot-path matching against the {@link MultipartRequest}.</p>
 */
public class NestedMultipartArgumentResolver implements HandlerMethodArgumentResolver {

    private final MultipartFileFieldInjector injector = new MultipartFileFieldInjector();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(NestedMultipart.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter,
                                   ModelAndViewContainer mav,
                                   NativeWebRequest webRequest,
                                   WebDataBinderFactory binderFactory) throws Exception {
        Object target = createTargetInstance(parameter);

        ServletRequest servletRequest = webRequest.getNativeRequest(ServletRequest.class);
        if (servletRequest == null) {
            throw new IllegalStateException(
                    "No ServletRequest available for @NestedMultipart parameter '"
                            + parameter.getParameterName() + "'");
        }

        // Pass 1: bind text/primitive fields. Strip the parameter name prefix
        // from request parameter keys so the DataBinder maps them directly to
        // properties (e.g., "form.title" -> "title").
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

        if (binder.getBindingResult().hasErrors()) {
            throw new IllegalStateException(
                    "Binding failed for @NestedMultipart parameter '" + paramName + "': "
                            + binder.getBindingResult());
        }

        // Pass 1.5: process JSON parts if this is a multipart request
        if (servletRequest instanceof MultipartRequest multipartRequest) {
            processJsonParts(target, multipartRequest, paramName, textBoundFields);
        }

        // Pass 2: inject MultipartFile fields if this is a multipart request
        if (servletRequest instanceof MultipartRequest multipartRequest) {
            PathTracker tracker = new PathTracker();
            tracker.push(paramName);
            injector.inject(target, multipartRequest, tracker);
        }

        return target;
    }

    private Object createTargetInstance(MethodParameter parameter) {
        try {
            return parameter.getParameterType().getDeclaredConstructor().newInstance();
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(
                    "Cannot instantiate '" + parameter.getParameterType().getName()
                            + "': no default constructor. "
                            + "@NestedMultipart DTOs must have a no-arg constructor.",
                    e);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to instantiate '" + parameter.getParameterType().getName() + "'",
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
