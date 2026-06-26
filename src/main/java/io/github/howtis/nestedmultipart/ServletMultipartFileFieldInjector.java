package io.github.howtis.nestedmultipart;

import org.springframework.util.ReflectionUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Recursively traverses a DTO tree via reflection and injects {@link MultipartFile}
 * fields from the given {@link MultipartRequest} using dot-path matching.
 *
 * <p>Fields of type {@code MultipartFile} receive the file from
 * {@code request.getFile(dotPath)}. Nested complex objects are lazy-initialized
 * (via default constructor) and traversed recursively. Primitive, wrapper, and
 * {@code String} fields are skipped, they are expected to have been bound already
 * by {@code ServletRequestDataBinder}.</p>
 */
public class ServletMultipartFileFieldInjector {

    private static final Set<Class<?>> SKIP_TYPES = Set.of(
            String.class
    );

    /**
     * Entry point: inject {@code MultipartFile} values into {@code target} using
     * the given request and path tracker.
     *
     * @param target the root DTO object to inject files into
     * @param request the multipart request containing file parts
     * @param tracker the path tracker initialized with the parameter name prefix
     */
    public void inject(Object target, MultipartRequest request, PathTracker tracker) {
        injectInternal(target, request, tracker,
                Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private void injectInternal(Object target, MultipartRequest request,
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

            if (MultipartFile.class.isAssignableFrom(fieldType)) {
                String dotPath = resolveDotPath(tracker, field.getName());
                MultipartFile file = request.getFile(dotPath);
                if (file != null) {
                    ReflectionUtils.setField(field, target, file);
                }
            } else if (fieldType == Optional.class
                    && isOptionalMultipartFile(field)) {
                String dotPath = resolveDotPath(tracker, field.getName());
                MultipartFile file = request.getFile(dotPath);
                ReflectionUtils.setField(field, target, Optional.ofNullable(file));
            } else if (List.class.isAssignableFrom(fieldType)
                    && getElementType(field) == MultipartFile.class) {
                String dotPath = resolveDotPath(tracker, field.getName());
                List<MultipartFile> files = request.getFiles(dotPath);
                if (files != null && !files.isEmpty()) {
                    ReflectionUtils.setField(field, target, files);
                }
            } else if (fieldType.isArray()
                    && fieldType.getComponentType() == MultipartFile.class) {
                String dotPath = resolveDotPath(tracker, field.getName());
                List<MultipartFile> files = request.getFiles(dotPath);
                if (files != null && !files.isEmpty()) {
                    MultipartFile[] array = files.toArray(new MultipartFile[0]);
                    ReflectionUtils.setField(field, target, array);
                }
            } else if (Set.class.isAssignableFrom(fieldType)
                    && !List.class.isAssignableFrom(fieldType)) {
                Class<?> elementType = getElementType(field);
                if (shouldTraverse(elementType)) {
                    handleSet(target, field, request, tracker, visited);
                }
            } else if (List.class.isAssignableFrom(fieldType)) {
                Class<?> elementType = getElementType(field);
                if (shouldTraverse(elementType)) {
                    handleList(target, field, request, tracker, visited);
                }
            } else if (fieldType.isArray()) {
                Class<?> componentType = fieldType.getComponentType();
                if (shouldTraverse(componentType)) {
                    handleArray(target, field, request, tracker, visited);
                }
            } else if (Map.class.isAssignableFrom(fieldType)
                    && isMapOfMultipartFile(field)) {
                handleMapOfMultipartFile(target, field, request, tracker);
            } else if (shouldTraverse(fieldType)) {
                Object fieldValue = ReflectionUtils.getField(field, target);
                if (fieldValue == null) {
                    fieldValue = createInstance(fieldType, field.getName());
                    ReflectionUtils.setField(field, target, fieldValue);
                }
                tracker.push(field.getName());
                injectInternal(fieldValue, request, tracker, visited);
                tracker.pop();
            }
            // else: primitive, wrapper, String, etc. -- skip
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
        if (type.getPackageName().startsWith("java.")) {
            return false;
        }
        if (type.isArray()) {
            return false;
        }
        if (Iterable.class.isAssignableFrom(type) || java.util.Map.class.isAssignableFrom(type)) {
            return false;
        }
        return true;
    }

    private boolean isMapOfMultipartFile(Field field) {
        Type genericType = field.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length == 2 && args[0] == String.class
                    && args[1] instanceof Class<?> c) {
                return MultipartFile.class.isAssignableFrom(c);
            }
        }
        return false;
    }

    private void handleMapOfMultipartFile(Object target, Field field,
                                           MultipartRequest request, PathTracker tracker) {
        ReflectionUtils.makeAccessible(field);
        @SuppressWarnings("unchecked")
        Map<String, MultipartFile> map =
                (Map<String, MultipartFile>) ReflectionUtils.getField(field, target);
        if (map == null) {
            map = new LinkedHashMap<>();
            ReflectionUtils.setField(field, target, map);
        }

        String prefix = resolveDotPath(tracker, field.getName());
        Set<String> keys = discoverKeys(prefix, request);

        for (String key : keys) {
            String partName = prefix + "[" + key + "]";
            MultipartFile file = request.getFile(partName);
            if (file != null) {
                map.put(key, file);
            }
        }
    }

    private Set<String> discoverKeys(String prefix, MultipartRequest request) {
        Set<String> keys = new LinkedHashSet<>();
        String pattern = prefix + "[";
        Iterator<String> fileNames = request.getFileNames();
        while (fileNames.hasNext()) {
            String name = fileNames.next();
            if (name.startsWith(pattern)) {
                int start = pattern.length();
                int end = name.indexOf(']', start);
                if (end > start) {
                    String key = name.substring(start, end);
                    if (!key.matches("\\d+")) {
                        keys.add(key);
                    }
                }
            }
        }
        return keys;
    }

    private boolean isSimpleWrapper(Class<?> type) {
        return type == Boolean.class || type == Character.class
                || type == Byte.class || type == Short.class
                || type == Integer.class || type == Long.class
                || type == Float.class || type == Double.class
                || type == Void.class;
    }

    private boolean isOptionalMultipartFile(Field field) {
        Type genericType = field.getGenericType();
        if (genericType instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args.length > 0 && args[0] instanceof Class<?> c) {
                return MultipartFile.class.isAssignableFrom(c);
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

    private void handleList(Object target, Field field, MultipartRequest request,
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
        Set<Integer> indices = discoverIndices(prefix, request);

        // Account for existing pre-initialized elements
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
                injectInternal(element, request, tracker, visited);
                tracker.pop();
            }
        }
    }

    private void handleArray(Object target, Field field, MultipartRequest request,
                              PathTracker tracker, Set<Object> visited) {
        ReflectionUtils.makeAccessible(field);
        Object[] array = (Object[]) ReflectionUtils.getField(field, target);
        Class<?> componentType = field.getType().getComponentType();
        String prefix = resolveDotPath(tracker, field.getName());
        Set<Integer> indices = discoverIndices(prefix, request);

        // Account for existing pre-initialized elements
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
                injectInternal(element, request, tracker, visited);
                tracker.pop();
            }
        }

        ReflectionUtils.setField(field, target, newArray);
    }

    private void handleSet(Object target, Field field, MultipartRequest request,
                            PathTracker tracker, Set<Object> visited) {
        ReflectionUtils.makeAccessible(field);
        @SuppressWarnings("unchecked")
        Set<Object> set = (Set<Object>) ReflectionUtils.getField(field, target);

        Class<?> elementType = getElementType(field);
        String prefix = resolveDotPath(tracker, field.getName());
        Set<Integer> indices = discoverIndices(prefix, request);

        if (indices.isEmpty()) {
            return;
        }

        // Convert to list for index-based access, preserving existing elements
        List<Object> elementList;
        if (set != null && !set.isEmpty()) {
            elementList = new ArrayList<>(set);
        } else {
            elementList = new ArrayList<>();
        }

        int maxIndex = Math.max(elementList.size() - 1,
                Collections.max(indices));
        expandList(elementList, maxIndex + 1);

        for (int i = 0; i <= maxIndex; i++) {
            Object element = elementList.get(i);
            if (element == null && indices.contains(i)) {
                element = createInstance(elementType, field.getName());
                elementList.set(i, element);
            }
            if (element != null) {
                tracker.push(field.getName(), i);
                injectInternal(element, request, tracker, visited);
                tracker.pop();
            }
        }

        // Rebuild LinkedHashSet preserving insertion order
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

    private Set<Integer> discoverIndices(String prefix, MultipartRequest request) {
        Set<Integer> indices = new HashSet<>();
        String pattern = prefix + "[";
        Iterator<String> fileNames = request.getFileNames();
        while (fileNames.hasNext()) {
            String name = fileNames.next();
            if (name.startsWith(pattern)) {
                int start = pattern.length();
                int end = name.indexOf(']', start);
                if (end > start) {
                    try {
                        indices.add(Integer.parseInt(name.substring(start, end)));
                    } catch (NumberFormatException ignored) {
                        // skip malformed keys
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
