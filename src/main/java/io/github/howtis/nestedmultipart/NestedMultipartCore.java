package io.github.howtis.nestedmultipart;

import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Shared core logic for {@code @NestedMultipart} argument resolution.
 * Contains record construction, type conversion, and generic file extraction
 * utilities that are independent of any specific web stack (Servlet or Reactive).
 *
 * <p>This class is stateless and all methods are static.</p>
 */
public final class NestedMultipartCore {

    private NestedMultipartCore() {
    }

    /**
     * Recursively constructs a record (or nested record) from the flat value map.
     *
     * @param type the record class to construct
     * @param pathPrefix the dot-path prefix for this record's fields, e.g. "attachment"
     * @param valueMap the flat map of all request values
     * @param paramName the top-level parameter name for error messages
     * @param fileType the file type class for this web stack (e.g. {@code MultipartFile} or {@code FilePart})
     */
    public static Object constructRecord(Class<?> type, String pathPrefix,
                                          Map<String, Object> valueMap, String paramName,
                                          Class<?> fileType) {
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
                args[i] = constructRecord(compType, fieldPath, valueMap, paramName, fileType);
            } else if (compType == Optional.class
                    && isOptionalFile(component, fileType)) {
                Object file = getFile(valueMap, fieldPath);
                args[i] = Optional.ofNullable(file);
            } else if (List.class.isAssignableFrom(compType)
                    && isRecordList(component)) {
                Class<?> elementType = getElementType(component);
                args[i] = constructRecordList(elementType, fieldPath, valueMap, paramName, fileType);
            } else if (List.class.isAssignableFrom(compType)
                    && isFileList(component, fileType)) {
                args[i] = getFileList(valueMap, fieldPath);
            } else if (compType.isArray()
                    && compType.getComponentType().isRecord()) {
                Class<?> elementType = compType.getComponentType();
                List<?> list = constructRecordList(elementType, fieldPath, valueMap, paramName, fileType);
                args[i] = list.toArray(
                        (Object[]) java.lang.reflect.Array.newInstance(elementType, list.size()));
            } else if (compType.isArray()
                    && fileType.isAssignableFrom(compType.getComponentType())) {
                List<?> files = getFileList(valueMap, fieldPath);
                args[i] = files != null ? files.toArray(
                        (Object[]) java.lang.reflect.Array.newInstance(fileType, files.size())) : null;
            } else if (Set.class.isAssignableFrom(compType)
                    && !List.class.isAssignableFrom(compType)
                    && isRecordSet(component)) {
                Class<?> elementType = getElementType(component);
                List<?> list = constructRecordList(elementType, fieldPath, valueMap, paramName, fileType);
                args[i] = new LinkedHashSet<>(list);
            } else if (Map.class.isAssignableFrom(compType)
                    && isMapOfFile(component, fileType)) {
                args[i] = getFileMap(valueMap, fieldPath);
            } else if (fileType.isAssignableFrom(compType)) {
                args[i] = getFile(valueMap, fieldPath);
            } else if (compType == String.class) {
                args[i] = valueMap.get(fieldPath);
            } else if (compType == List.class
                    && !isRecordList(component)) {
                args[i] = getFileList(valueMap, fieldPath);
            } else {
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

    /**
     * Constructs a list of record elements from the flat value map by discovering
     * indexed entries.
     */
    public static List<?> constructRecordList(Class<?> elementType, String fieldPath,
                                               Map<String, Object> valueMap, String paramName,
                                               Class<?> fileType) {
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
            result.set(i, constructRecord(elementType, elemPath, valueMap, paramName, fileType));
        }
        return result;
    }

    /**
     * Converts a string value to the target type for primitive/wrapper types.
     */
    public static Object convertStringValue(String s, Class<?> targetType, String fieldPath) {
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

    /**
     * Extracts a single file object from the value map.
     */
    public static Object getFile(Map<String, Object> valueMap, String fieldPath) {
        Object value = valueMap.get(fieldPath);
        if (value instanceof List<?> list && !list.isEmpty()) {
            return list.get(0);
        }
        return value;
    }

    /**
     * Extracts a list of file objects from the value map.
     */
    public static List<?> getFileList(Map<String, Object> valueMap, String fieldPath) {
        Object value = valueMap.get(fieldPath);
        if (value instanceof List<?> list) {
            return list;
        }
        if (value != null) {
            return List.of(value);
        }
        return List.of();
    }

    /**
     * Extracts a map of file objects from the value map by discovering
     * non-numeric bracket keys.
     */
    public static Map<String, ?> getFileMap(Map<String, Object> valueMap, String fieldPath) {
        String prefix = fieldPath + "[";
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : valueMap.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith(prefix)) {
                int end = key.indexOf(']', prefix.length());
                if (end > prefix.length()) {
                    String mapKey = key.substring(prefix.length(), end);
                    if (!mapKey.matches("\\d+")) {
                        result.put(mapKey, entry.getValue());
                    }
                }
            }
        }
        return result;
    }

    // --- Record component type-detection helpers ---

    public static boolean isOptionalFile(RecordComponent component, Class<?> fileType) {
        Type genericType = component.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            return args.length > 0 && args[0] == fileType;
        }
        return false;
    }

    public static boolean isRecordList(RecordComponent component) {
        Class<?> elementType = getRawElementType(component);
        return elementType != null && elementType.isRecord();
    }

    public static boolean isRecordSet(RecordComponent component) {
        Class<?> elementType = getRawElementType(component);
        return elementType != null && elementType.isRecord();
    }

    public static boolean isFileList(RecordComponent component, Class<?> fileType) {
        Class<?> elementType = getRawElementType(component);
        return elementType != null && fileType.isAssignableFrom(elementType);
    }

    public static boolean isMapOfFile(RecordComponent component, Class<?> fileType) {
        Type genericType = component.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            return args.length == 2 && args[0] == String.class
                    && args[1] == fileType;
        }
        return false;
    }

    public static Class<?> getRawElementType(RecordComponent component) {
        Type genericType = component.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length > 0 && args[0] instanceof Class<?> c) {
                return c;
            }
        }
        return null;
    }

    public static Class<?> getElementType(RecordComponent component) {
        Class<?> elementType = getRawElementType(component);
        if (elementType == null) {
            throw new IllegalArgumentException(
                    "Cannot determine element type for component '"
                            + component.getName() + "'");
        }
        return elementType;
    }
}
