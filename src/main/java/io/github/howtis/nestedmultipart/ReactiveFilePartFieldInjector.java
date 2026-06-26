package io.github.howtis.nestedmultipart;

import org.springframework.http.codec.multipart.FilePart;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Recursively traverses a DTO tree via reflection and injects {@link FilePart}
 * and text fields from a flat value map produced from reactive multipart data.
 *
 * <p>Fields of type {@code FilePart}, {@code List<FilePart>}, {@code FilePart[]},
 * {@code Map<String, FilePart>}, and {@code Optional<FilePart>} are injected from
 * the value map. Nested complex objects are lazy-initialized via default constructor
 * and traversed recursively. Primitive, wrapper, and {@code String} fields are also
 * injected from the value map.</p>
 */
public class ReactiveFilePartFieldInjector {

    private static final Set<Class<?>> SKIP_TYPES = Set.of(
            String.class
    );

    /**
     * Entry point: inject values from the flat value map into {@code target}.
     *
     * @param target the root DTO object to inject values into
     * @param valueMap the flat map of values keyed by dot-path
     * @param tracker the path tracker initialized with the parameter name prefix
     */
    public void inject(Object target, Map<String, Object> valueMap, PathTracker tracker) {
        injectInternal(target, valueMap, tracker,
                Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private void injectInternal(Object target, Map<String, Object> valueMap,
                                 PathTracker tracker, Set<Object> visited) {
        if (target == null) {
            return;
        }
        if (!visited.add(target)) {
            throw new IllegalStateException(
                    "Circular reference detected at path '" + tracker.toDotPath() + "'");
        }

        Field[] fields = target.getClass().getDeclaredFields();
        for (Field field : fields) {
            if (field.isSynthetic()) {
                continue;
            }
            ReflectionUtils.makeAccessible(field);
            Class<?> fieldType = field.getType();

            if (FilePart.class.isAssignableFrom(fieldType)) {
                String dotPath = resolveDotPath(tracker, field.getName());
                Object value = valueMap.get(dotPath);
                if (value instanceof FilePart filePart) {
                    ReflectionUtils.setField(field, target, filePart);
                }
            } else if (fieldType == Optional.class
                    && isOptionalFilePart(field)) {
                String dotPath = resolveDotPath(tracker, field.getName());
                Object value = valueMap.get(dotPath);
                FilePart filePart = (value instanceof FilePart) ? (FilePart) value : null;
                ReflectionUtils.setField(field, target, Optional.ofNullable(filePart));
            } else if (List.class.isAssignableFrom(fieldType)
                    && getElementType(field) == FilePart.class) {
                String dotPath = resolveDotPath(tracker, field.getName());
                List<FilePart> files = extractFilePartList(valueMap, dotPath);
                if (!files.isEmpty()) {
                    ReflectionUtils.setField(field, target, files);
                }
            } else if (fieldType.isArray()
                    && fieldType.getComponentType() == FilePart.class) {
                String dotPath = resolveDotPath(tracker, field.getName());
                List<FilePart> files = extractFilePartList(valueMap, dotPath);
                if (!files.isEmpty()) {
                    ReflectionUtils.setField(field, target, files.toArray(new FilePart[0]));
                }
            } else if (Set.class.isAssignableFrom(fieldType)
                    && !List.class.isAssignableFrom(fieldType)) {
                Class<?> elementType = getElementType(field);
                if (shouldTraverse(elementType)) {
                    handleSet(target, field, valueMap, tracker, visited);
                }
            } else if (List.class.isAssignableFrom(fieldType)) {
                Class<?> elementType = getElementType(field);
                if (shouldTraverse(elementType)) {
                    handleList(target, field, valueMap, tracker, visited);
                }
            } else if (fieldType.isArray()) {
                Class<?> componentType = fieldType.getComponentType();
                if (shouldTraverse(componentType)) {
                    handleArray(target, field, valueMap, tracker, visited);
                }
            } else if (Map.class.isAssignableFrom(fieldType)
                    && isMapOfFilePart(field)) {
                handleMapOfFilePart(target, field, valueMap, tracker);
            } else if (shouldTraverse(fieldType)) {
                Object fieldValue = ReflectionUtils.getField(field, target);
                if (fieldValue == null) {
                    fieldValue = createInstance(fieldType, field.getName());
                    ReflectionUtils.setField(field, target, fieldValue);
                }
                tracker.push(field.getName());
                injectInternal(fieldValue, valueMap, tracker, visited);
                tracker.pop();
            } else if (!FilePart.class.isAssignableFrom(fieldType)
                    && !fieldType.isEnum()) {
                // Inject text/primitives from value map
                String dotPath = resolveDotPath(tracker, field.getName());
                Object value = valueMap.get(dotPath);
                if (value != null) {
                    if (fieldType.isInstance(value)) {
                        ReflectionUtils.setField(field, target, value);
                    } else if (value instanceof String s) {
                        Object converted = NestedMultipartCore.convertStringValue(s, fieldType, dotPath);
                        ReflectionUtils.setField(field, target, converted);
                    }
                }
            }
        }
    }

    private boolean shouldTraverse(Class<?> type) {
        if (type.isPrimitive()) {
            return false;
        }
        if (SKIP_TYPES.contains(type)) {
            return false;
        }
        if (isSimpleWrapper(type)) {
            return false;
        }
        if (type.isEnum()) {
            return false;
        }
        if (type.isInterface()) {
            return false;
        }
        if (type.getPackageName().startsWith("java.")) {
            return false;
        }
        if (type.getPackageName().startsWith("org.springframework.")) {
            return false;
        }
        if (type.isArray()) {
            return false;
        }
        if (Iterable.class.isAssignableFrom(type) || Map.class.isAssignableFrom(type)) {
            return false;
        }
        return true;
    }

    private boolean isMapOfFilePart(Field field) {
        Type genericType = field.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length == 2 && args[0] == String.class
                    && args[1] instanceof Class<?> c) {
                return FilePart.class.isAssignableFrom(c);
            }
        }
        return false;
    }

    private void handleMapOfFilePart(Object target, Field field,
                                      Map<String, Object> valueMap, PathTracker tracker) {
        ReflectionUtils.makeAccessible(field);
        @SuppressWarnings("unchecked")
        Map<String, FilePart> map =
                (Map<String, FilePart>) ReflectionUtils.getField(field, target);
        if (map == null) {
            map = new LinkedHashMap<>();
            ReflectionUtils.setField(field, target, map);
        }

        String prefix = resolveDotPath(tracker, field.getName());
        String pattern = prefix + "[";
        for (Map.Entry<String, Object> entry : valueMap.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith(pattern) && entry.getValue() instanceof FilePart filePart) {
                int end = key.indexOf(']', pattern.length());
                if (end > pattern.length()) {
                    String mapKey = key.substring(pattern.length(), end);
                    if (!mapKey.matches("\\d+")) {
                        map.put(mapKey, filePart);
                    }
                }
            }
        }
    }

    private boolean isSimpleWrapper(Class<?> type) {
        return type == Boolean.class || type == Character.class
                || type == Byte.class || type == Short.class
                || type == Integer.class || type == Long.class
                || type == Float.class || type == Double.class
                || type == Void.class;
    }

    private boolean isOptionalFilePart(Field field) {
        Type genericType = field.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length > 0 && args[0] instanceof Class<?> c) {
                return FilePart.class.isAssignableFrom(c);
            }
        }
        return false;
    }

    private static String resolveDotPath(PathTracker tracker, String fieldName) {
        if (tracker.isEmpty()) {
            return fieldName;
        }
        return tracker.toDotPath() + "." + fieldName;
    }

    @SuppressWarnings("unchecked")
    private List<FilePart> extractFilePartList(Map<String, Object> valueMap, String dotPath) {
        Object value = valueMap.get(dotPath);
        if (value instanceof List<?> list) {
            List<FilePart> result = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof FilePart filePart) {
                    result.add(filePart);
                }
            }
            return result;
        }
        if (value instanceof FilePart filePart) {
            return List.of(filePart);
        }
        return List.of();
    }

    private void handleList(Object target, Field field, Map<String, Object> valueMap,
                             PathTracker tracker, Set<Object> visited) {
        ReflectionUtils.makeAccessible(field);
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) ReflectionUtils.getField(field, target);
        if (list == null) {
            list = new ArrayList<>();
            ReflectionUtils.setField(field, target, list);
        }

        Class<?> elementType = getElementType(field);
        String prefix = resolveDotPath(tracker, field.getName());
        Set<Integer> indices = discoverIndices(prefix, valueMap);

        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) != null) {
                indices.add(i);
            }
        }

        if (indices.isEmpty()) {
            return;
        }

        int maxIndex = Collections.max(indices);
        expandList(list, maxIndex + 1);

        for (int i = 0; i <= maxIndex; i++) {
            Object element = list.get(i);
            if (element == null && indices.contains(i)) {
                element = createInstance(elementType, field.getName());
                list.set(i, element);
            }
            if (element != null) {
                tracker.push(field.getName(), i);
                injectInternal(element, valueMap, tracker, visited);
                tracker.pop();
            }
        }
    }

    private void handleArray(Object target, Field field, Map<String, Object> valueMap,
                              PathTracker tracker, Set<Object> visited) {
        ReflectionUtils.makeAccessible(field);
        Object[] array = (Object[]) ReflectionUtils.getField(field, target);
        Class<?> componentType = field.getType().getComponentType();
        String prefix = resolveDotPath(tracker, field.getName());
        Set<Integer> indices = discoverIndices(prefix, valueMap);

        int existingLength = (array != null) ? array.length : 0;
        for (int i = 0; i < existingLength; i++) {
            if (array[i] != null) {
                indices.add(i);
            }
        }

        if (indices.isEmpty()) {
            return;
        }

        int maxIndex = Collections.max(indices);
        Object[] newArray = (Object[]) java.lang.reflect.Array.newInstance(componentType, maxIndex + 1);
        if (array != null) {
            System.arraycopy(array, 0, newArray, 0, Math.min(array.length, newArray.length));
        }

        for (int i = 0; i <= maxIndex; i++) {
            Object element = newArray[i];
            if (element == null && indices.contains(i)) {
                element = createInstance(componentType, field.getName());
                newArray[i] = element;
            }
            if (element != null) {
                tracker.push(field.getName(), i);
                injectInternal(element, valueMap, tracker, visited);
                tracker.pop();
            }
        }

        ReflectionUtils.setField(field, target, newArray);
    }

    private void handleSet(Object target, Field field, Map<String, Object> valueMap,
                            PathTracker tracker, Set<Object> visited) {
        ReflectionUtils.makeAccessible(field);
        @SuppressWarnings("unchecked")
        Set<Object> set = (Set<Object>) ReflectionUtils.getField(field, target);

        Class<?> elementType = getElementType(field);
        String prefix = resolveDotPath(tracker, field.getName());
        Set<Integer> indices = discoverIndices(prefix, valueMap);

        if (indices.isEmpty()) {
            return;
        }

        List<Object> elementList;
        if (set != null && !set.isEmpty()) {
            elementList = new ArrayList<>(set);
        } else {
            elementList = new ArrayList<>();
        }

        int maxIndex = Math.max(elementList.size() - 1, Collections.max(indices));
        expandList(elementList, maxIndex + 1);

        for (int i = 0; i <= maxIndex; i++) {
            Object element = elementList.get(i);
            if (element == null && indices.contains(i)) {
                element = createInstance(elementType, field.getName());
                elementList.set(i, element);
            }
            if (element != null) {
                tracker.push(field.getName(), i);
                injectInternal(element, valueMap, tracker, visited);
                tracker.pop();
            }
        }

        LinkedHashSet<Object> newSet = new LinkedHashSet<>();
        for (Object element : elementList) {
            if (element != null) {
                newSet.add(element);
            }
        }
        ReflectionUtils.setField(field, target, newSet);
    }

    private Class<?> getElementType(Field field) {
        Class<?> type = field.getType();
        if (type.isArray()) {
            return type.getComponentType();
        }
        Type genericType = field.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length > 0 && args[0] instanceof Class<?> c) {
                return c;
            }
        }
        throw new IllegalArgumentException(
                "Cannot determine element type for field '" + field.getName()
                        + "' of type " + type.getName());
    }

    private Set<Integer> discoverIndices(String prefix, Map<String, Object> valueMap) {
        Set<Integer> indices = new HashSet<>();
        String pattern = prefix + "[";
        for (String key : valueMap.keySet()) {
            if (key.startsWith(pattern)) {
                int start = pattern.length();
                int end = key.indexOf(']', start);
                if (end > start) {
                    try {
                        indices.add(Integer.parseInt(key.substring(start, end)));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return indices;
    }

    private void expandList(List<?> list, int targetSize) {
        while (list.size() < targetSize) {
            list.add(null);
        }
    }

    private Object createInstance(Class<?> type, String fieldName) {
        try {
            Constructor<?> constructor = type.getDeclaredConstructor();
            ReflectionUtils.makeAccessible(constructor);
            return constructor.newInstance();
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(
                    "Cannot instantiate '" + type.getName()
                            + "' for field '" + fieldName
                            + "': no default constructor. Ensure nested DTOs have a no-arg constructor.",
                    e);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to instantiate '" + type.getName()
                            + "' for field '" + fieldName + "'", e);
        }
    }
}
