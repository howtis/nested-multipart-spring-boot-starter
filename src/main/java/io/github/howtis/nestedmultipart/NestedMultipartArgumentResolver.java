package io.github.howtis.nestedmultipart;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletRequest;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.core.MethodParameter;
import org.springframework.util.ReflectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.validation.DataBinder;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * {@link HandlerMethodArgumentResolver} that binds {@code multipart/form-data}
 * requests onto parameters annotated with {@link NestedMultipart}.
 *
 * <p>Text and primitive fields are bound via {@link DataBinder}.
 * JSON parts ({@code Content-Type: application/json}) are deserialized
 * via Jackson and merged into the DTO, with a conflict raised when a field
 * appears in both a text parameter and a JSON part.
 * {@link MultipartFile} fields are injected via
 * {@link MultipartFileFieldInjector} using dot-path matching against the
 * {@link MultipartRequest}.</p>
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
        Class<?> paramType = parameter.getParameterType();
        if (paramType.isRecord()) {
            return resolveRecordArgument(parameter, webRequest);
        }
        return resolveRegularArgument(parameter, webRequest);
    }

    /**
     * Constructive binding for records: collects all request values and builds
     * the record tree bottom-up, since records cannot be mutated after construction.
     */
    private Object resolveRecordArgument(MethodParameter parameter,
                                          NativeWebRequest webRequest) throws Exception {
        Class<?> recordType = parameter.getParameterType();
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

        return constructRecord(recordType, "", valueMap, paramName);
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

        if (binder.getBindingResult().hasErrors()) {
            BindingResult bindingResult = binder.getBindingResult();
            List<String> errorDetails = new ArrayList<>();
            for (FieldError fe : bindingResult.getFieldErrors()) {
                String message = fe.getDefaultMessage() != null
                        ? fe.getDefaultMessage() : "unknown error";
                errorDetails.add(paramName + "." + fe.getField() + ": " + message);
            }
            for (ObjectError ge : bindingResult.getGlobalErrors()) {
                String message = ge.getDefaultMessage() != null
                        ? ge.getDefaultMessage() : "unknown error";
                errorDetails.add(paramName + ": " + message);
            }
            throw new IllegalStateException(
                    "Binding failed for @NestedMultipart parameter '" + paramName
                            + "': " + errorDetails);
        }

        if (servletRequest instanceof MultipartRequest multipartRequest) {
            processJsonParts(target, multipartRequest, paramName, textBoundFields);
        }

        if (servletRequest instanceof MultipartRequest multipartRequest) {
            PathTracker tracker = new PathTracker();
            tracker.push(paramName);
            injector.inject(target, multipartRequest, tracker);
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

    // --- Record construction support ---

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

    /**
     * Recursively constructs a record (or nested record) from the flat value map.
     *
     * @param type the record class to construct
     * @param pathPrefix the dot-path prefix for this record's fields, e.g. "attachment"
     * @param valueMap the flat map of all request values
     * @param paramName the top-level parameter name for error messages
     */
    static Object constructRecord(Class<?> type, String pathPrefix,
                                   Map<String, Object> valueMap, String paramName) {
        RecordComponent[] components = type.getRecordComponents();
        Object[] args = new Object[components.length];
        Class<?>[] paramTypes = new Class<?>[components.length];

        for (int i = 0; i < components.length; i++) {
            RecordComponent component = components[i];
            Class<?> compType = component.getType();
            paramTypes[i] = compType;
            String fieldPath = pathPrefix.isEmpty()
                    ? component.getName()
                    : pathPrefix + "." + component.getName();

            if (compType.isRecord()) {
                args[i] = constructRecord(compType, fieldPath, valueMap, paramName);
            } else if (compType == Optional.class
                    && isOptionalMultipartFile(component)) {
                MultipartFile file = getMultipartFile(valueMap, fieldPath);
                args[i] = Optional.ofNullable(file);
            } else if (List.class.isAssignableFrom(compType)
                    && isRecordList(component)) {
                Class<?> elementType = getElementType(component);
                args[i] = constructRecordList(elementType, fieldPath, valueMap, paramName);
            } else if (List.class.isAssignableFrom(compType)
                    && getRawElementType(component) == MultipartFile.class) {
                args[i] = getMultipartFileList(valueMap, fieldPath);
            } else if (compType.isArray()
                    && compType.getComponentType().isRecord()) {
                Class<?> elementType = compType.getComponentType();
                List<?> list = constructRecordList(elementType, fieldPath, valueMap, paramName);
                args[i] = list.toArray(
                        (Object[]) java.lang.reflect.Array.newInstance(elementType, list.size()));
            } else if (compType.isArray()
                    && compType.getComponentType() == MultipartFile.class) {
                List<MultipartFile> files = getMultipartFileList(valueMap, fieldPath);
                args[i] = files != null ? files.toArray(new MultipartFile[0]) : null;
            } else if (Set.class.isAssignableFrom(compType)
                    && !List.class.isAssignableFrom(compType)
                    && isRecordSet(component)) {
                Class<?> elementType = getElementType(component);
                List<?> list = constructRecordList(elementType, fieldPath, valueMap, paramName);
                args[i] = new LinkedHashSet<>(list);
            } else if (Map.class.isAssignableFrom(compType)
                    && isMapOfMultipartFile(component)) {
                args[i] = getMultipartFileMap(valueMap, fieldPath);
            } else if (MultipartFile.class.isAssignableFrom(compType)) {
                args[i] = getMultipartFile(valueMap, fieldPath);
            } else if (compType == String.class) {
                args[i] = valueMap.get(fieldPath);
            } else if (compType == List.class
                    && !isRecordList(component)) {
                args[i] = getMultipartFileList(valueMap, fieldPath);
            } else {
                // unknown type - try as string
                Object raw = valueMap.get(fieldPath);
                if (raw instanceof String s) {
                    args[i] = convertStringValue(s, compType, fieldPath);
                } else {
                    args[i] = raw;
                }
            }
        }

        try {
            Constructor<?> ctor = type.getDeclaredConstructor(paramTypes);
            ReflectionUtils.makeAccessible(ctor);
            return ctor.newInstance(args);
        } catch (Exception e) {
            String message = "Failed to construct record '" + type.getName()
                    + "' for parameter '" + paramName + "'";
            if (!pathPrefix.isEmpty()) {
                message += " at path '" + pathPrefix + "'";
            }
            if (e.getCause() != null) {
                message += ": " + e.getCause().getMessage();
            }
            throw new IllegalArgumentException(message, e);
        }
    }

    private static Object convertStringValue(String s, Class<?> targetType, String fieldPath) {
        try {
            if (targetType == String.class) return s;
            if (targetType == Integer.class || targetType == int.class) return Integer.parseInt(s);
            if (targetType == Long.class || targetType == long.class) return Long.parseLong(s);
            if (targetType == Double.class || targetType == double.class) return Double.parseDouble(s);
            if (targetType == Float.class || targetType == float.class) return Float.parseFloat(s);
            if (targetType == Boolean.class || targetType == boolean.class) return Boolean.parseBoolean(s);
            if (targetType == Short.class || targetType == short.class) return Short.parseShort(s);
            if (targetType == Byte.class || targetType == byte.class) return Byte.parseByte(s);
            return s;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Cannot convert value '" + s + "' to " + targetType.getSimpleName()
                            + " for field '" + fieldPath + "'");
        }
    }

    private static List<?> constructRecordList(Class<?> elementType, String fieldPath,
                                                Map<String, Object> valueMap, String paramName) {
        String prefix = fieldPath + "[";
        Set<Integer> indices = new HashSet<>();
        for (String key : valueMap.keySet()) {
            if (key.startsWith(prefix)) {
                int end = key.indexOf(']', prefix.length());
                if (end > prefix.length()) {
                    try {
                        indices.add(Integer.parseInt(key.substring(prefix.length(), end)));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        if (indices.isEmpty()) {
            return List.of();
        }
        int maxIndex = indices.stream().max(Integer::compareTo).orElse(0);
        List<Object> result = new ArrayList<>(maxIndex + 1);
        for (int i = 0; i <= maxIndex; i++) {
            result.add(null);
        }
        for (int i : indices) {
            String elemPath = fieldPath + "[" + i + "]";
            result.set(i, constructRecord(elementType, elemPath, valueMap, paramName));
        }
        return result;
    }

    private static MultipartFile getMultipartFile(Map<String, Object> valueMap, String fieldPath) {
        Object value = valueMap.get(fieldPath);
        if (value instanceof MultipartFile f) {
            return f;
        }
        if (value instanceof List<?> list && !list.isEmpty()
                && list.get(0) instanceof MultipartFile f) {
            return f;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static List<MultipartFile> getMultipartFileList(Map<String, Object> valueMap,
                                                               String fieldPath) {
        Object value = valueMap.get(fieldPath);
        if (value instanceof List<?> list) {
            return (List<MultipartFile>) list;
        }
        if (value instanceof MultipartFile f) {
            return List.of(f);
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, MultipartFile> getMultipartFileMap(
            Map<String, Object> valueMap, String fieldPath) {
        String prefix = fieldPath + "[";
        Map<String, MultipartFile> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : valueMap.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith(prefix) && entry.getValue() instanceof MultipartFile f) {
                int end = key.indexOf(']', prefix.length());
                if (end > prefix.length()) {
                    String mapKey = key.substring(prefix.length(), end);
                    if (!mapKey.matches("\\d+")) {
                        result.put(mapKey, f);
                    }
                }
            }
        }
        return result;
    }

    private static boolean isOptionalMultipartFile(RecordComponent component) {
        Type genericType = component.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            return args.length > 0 && args[0] == MultipartFile.class;
        }
        return false;
    }

    private static boolean isRecordList(RecordComponent component) {
        Class<?> elementType = getRawElementType(component);
        return elementType != null && elementType.isRecord();
    }

    private static boolean isRecordSet(RecordComponent component) {
        Class<?> elementType = getRawElementType(component);
        return elementType != null && elementType.isRecord();
    }

    private static boolean isMapOfMultipartFile(RecordComponent component) {
        Type genericType = component.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            return args.length == 2 && args[0] == String.class
                    && args[1] == MultipartFile.class;
        }
        return false;
    }

    private static Class<?> getRawElementType(RecordComponent component) {
        Type genericType = component.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length > 0 && args[0] instanceof Class<?> c) {
                return c;
            }
        }
        return null;
    }

    private static Class<?> getElementType(RecordComponent component) {
        Class<?> elementType = getRawElementType(component);
        if (elementType == null) {
            throw new IllegalArgumentException(
                    "Cannot determine element type for component '"
                            + component.getName() + "'");
        }
        return elementType;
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
