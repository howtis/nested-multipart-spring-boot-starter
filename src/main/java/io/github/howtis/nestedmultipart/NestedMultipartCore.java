package io.github.howtis.nestedmultipart;

import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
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
     * Internal abstraction over {@link RecordComponent} and constructor parameters,
     * allowing a single binding loop for both Java records and Kotlin data classes.
     */
    record ComponentInfo(
            String name,
            Class<?> type,
            Type genericType,
            boolean isRecordLike
    ) {
    }

    // --- Kotlin data class detection ---

    /**
     * Detects Kotlin data classes using {@code @kotlin.Metadata} annotation plus a
     * canonical-constructor heuristic: at least one declared constructor must have
     * a parameter count matching the number of non-synthetic, non-static fields.
     */
    public static boolean isKotlinDataClass(Class<?> type) {
        try {
            @SuppressWarnings("unchecked")
            Class<? extends java.lang.annotation.Annotation> metadataClass =
                    (Class<? extends java.lang.annotation.Annotation>) Class.forName("kotlin.Metadata");
            if (!type.isAnnotationPresent(metadataClass)) {
                return false;
            }
        } catch (ClassNotFoundException e) {
            return false;
        }
        int fieldCount = countNonSyntheticInstanceFields(type);
        if (fieldCount == 0) {
            return false;
        }
        for (Constructor<?> ctor : type.getDeclaredConstructors()) {
            if (ctor.getParameterCount() == fieldCount) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if the type is a Java record or a Kotlin data class.
     */
    public static boolean isRecordLike(Class<?> type) {
        return type.isRecord() || isKotlinDataClass(type);
    }

    // --- Unified constructive binding entry point ---

    /**
     * Constructs a record or Kotlin data class instance from the flat value map.
     * This is the unified entry point that handles both Java records and
     * Kotlin data classes.
     *
     * @param type the class to construct (record or Kotlin data class)
     * @param pathPrefix the dot-path prefix for this object's fields
     * @param valueMap the flat map of all request values
     * @param paramName the top-level parameter name for error messages
     * @param fileType the file type class for this web stack
     */
    public static Object construct(Class<?> type, String pathPrefix,
                                   Map<String, Object> valueMap, String paramName,
                                   Class<?> fileType) {
        List<ComponentInfo> infos;
        if (type.isRecord()) {
            infos = recordComponentsToInfo(type.getRecordComponents());
        } else if (isKotlinDataClass(type)) {
            infos = constructorParamsToInfo(findCanonicalConstructor(type));
        } else {
            throw new IllegalArgumentException(
                    "Type '" + type.getName() + "' is not a record or Kotlin data class");
        }
        return constructFromInfos(infos, type, pathPrefix, valueMap, paramName, fileType);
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
        List<ComponentInfo> infos = recordComponentsToInfo(type.getRecordComponents());
        return constructFromInfos(infos, type, pathPrefix, valueMap, paramName, fileType);
    }

    // --- Internal: core binding loop ---

    private static Object constructFromInfos(List<ComponentInfo> infos, Class<?> type,
                                             String pathPrefix, Map<String, Object> valueMap,
                                             String paramName, Class<?> fileType) {
        Object[] args = new Object[infos.size()];
        Class<?>[] paramTypes = new Class<?>[infos.size()];

        for (int i = 0; i < infos.size(); i++) {
            ComponentInfo info = infos.get(i);
            Class<?> compType = info.type();
            paramTypes[i] = compType;
            String fieldPath = pathPrefix.isEmpty()
                    ? info.name()
                    : pathPrefix + "." + info.name();

            if (info.isRecordLike()) {
                args[i] = construct(compType, fieldPath, valueMap, paramName, fileType);
            } else if (compType == Optional.class
                    && isOptionalFile(info, fileType)) {
                Object file = getFile(valueMap, fieldPath);
                args[i] = Optional.ofNullable(file);
            } else if (List.class.isAssignableFrom(compType)
                    && isRecordLikeList(info)) {
                Class<?> elementType = getElementType(info);
                args[i] = constructRecordList(elementType, fieldPath, valueMap, paramName, fileType);
            } else if (List.class.isAssignableFrom(compType)
                    && isFileList(info, fileType)) {
                args[i] = getFileList(valueMap, fieldPath);
            } else if (compType.isArray()
                    && isRecordLike(compType.getComponentType())) {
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
                    && isRecordLikeSet(info)) {
                Class<?> elementType = getElementType(info);
                List<?> list = constructRecordList(elementType, fieldPath, valueMap, paramName, fileType);
                args[i] = new LinkedHashSet<>(list);
            } else if (Map.class.isAssignableFrom(compType)) {
                if (isMapOfFile(info, fileType)) {
                    args[i] = getFileMap(valueMap, fieldPath);
                } else {
                    // Fallback: try to extract file map even if generic type
                    // detection failed (e.g. for Kotlin data classes)
                    Map<String, ?> map = getFileMap(valueMap, fieldPath);
                    args[i] = map.isEmpty() ? null : map;
                }
            } else if (fileType.isAssignableFrom(compType)) {
                args[i] = getFile(valueMap, fieldPath);
            } else if (compType == String.class) {
                args[i] = valueMap.get(fieldPath);
            } else if (compType == List.class
                    && !isRecordLikeList(info)) {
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
            String message = "Failed to construct '" + type.getName()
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
            result.set(i, construct(elementType, elemPath, valueMap, paramName, fileType));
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

    // --- Conversion: RecordComponent / Constructor to ComponentInfo ---

    private static List<ComponentInfo> recordComponentsToInfo(RecordComponent... components) {
        List<ComponentInfo> infos = new ArrayList<>(components.length);
        for (RecordComponent component : components) {
            infos.add(new ComponentInfo(
                    component.getName(),
                    component.getType(),
                    component.getGenericType(),
                    component.getType().isRecord()
            ));
        }
        return infos;
    }

    private static List<ComponentInfo> constructorParamsToInfo(Constructor<?> ctor) {
        java.lang.reflect.Parameter[] params = ctor.getParameters();
        List<ComponentInfo> infos = new ArrayList<>(params.length);
        for (java.lang.reflect.Parameter param : params) {
            Class<?> paramType = param.getType();
            infos.add(new ComponentInfo(
                    param.getName(),
                    paramType,
                    param.getParameterizedType(),
                    isRecordLike(paramType)
            ));
        }
        return infos;
    }

    // --- Internal helpers ---

    private static int countNonSyntheticInstanceFields(Class<?> type) {
        int count = 0;
        for (Field f : type.getDeclaredFields()) {
            if (!f.isSynthetic() && !Modifier.isStatic(f.getModifiers())) {
                count++;
            }
        }
        return count;
    }

    private static Constructor<?> findCanonicalConstructor(Class<?> type) {
        int fieldCount = countNonSyntheticInstanceFields(type);
        for (Constructor<?> ctor : type.getDeclaredConstructors()) {
            if (ctor.getParameterCount() == fieldCount) {
                return ctor;
            }
        }
        throw new IllegalArgumentException(
                "Cannot find canonical constructor for type '" + type.getName() + "'");
    }

    // --- ComponentInfo type-detection helpers ---

    private static boolean isOptionalFile(ComponentInfo info, Class<?> fileType) {
        Type genericType = info.genericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            return args.length > 0 && args[0] == fileType;
        }
        return false;
    }

    private static boolean isRecordLikeList(ComponentInfo info) {
        Class<?> elementType = getRawElementType(info);
        return elementType != null && isRecordLike(elementType);
    }

    private static boolean isRecordLikeSet(ComponentInfo info) {
        Class<?> elementType = getRawElementType(info);
        return elementType != null && isRecordLike(elementType);
    }

    private static boolean isFileList(ComponentInfo info, Class<?> fileType) {
        Class<?> elementType = getRawElementType(info);
        return elementType != null && fileType.isAssignableFrom(elementType);
    }

    private static boolean isMapOfFile(ComponentInfo info, Class<?> fileType) {
        Type genericType = info.genericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length == 2 && args[0] == String.class
                    && args[1] instanceof Class<?> c) {
                return fileType.isAssignableFrom(c);
            }
        }
        return false;
    }

    private static Class<?> getRawElementType(ComponentInfo info) {
        Type genericType = info.genericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length > 0 && args[0] instanceof Class<?> c) {
                return c;
            }
        }
        return null;
    }

    private static Class<?> getElementType(ComponentInfo info) {
        Class<?> elementType = getRawElementType(info);
        if (elementType == null) {
            throw new IllegalArgumentException(
                    "Cannot determine element type for component '"
                            + info.name() + "'");
        }
        return elementType;
    }

    // --- Record component type-detection helpers (backward compatibility) ---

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
