package io.github.howtis.nestedmultipart;

import org.springframework.util.ReflectionUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Recursively traverses a DTO tree via reflection and injects {@link MultipartFile}
 * fields from the given {@link MultipartRequest} using dot-path matching.
 *
 * <p>Fields of type {@code MultipartFile} receive the file from
 * {@code request.getFile(dotPath)}. Nested complex objects are lazy-initialized
 * (via default constructor) and traversed recursively. Primitive, wrapper, and
 * {@code String} fields are skipped, they are expected to have been bound already
 * during Pass 1 by {@code ServletRequestDataBinder}.</p>
 */
public class MultipartFileFieldInjector {

    private static final Set<Class<?>> SKIP_TYPES = Set.of(
            String.class
    );

    /**
     * Entry point: inject {@code MultipartFile} values into {@code target} using
     * the given request and path tracker.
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
            ReflectionUtils.makeAccessible(field);
            Class<?> fieldType = field.getType();

            if (MultipartFile.class.isAssignableFrom(fieldType)) {
                String dotPath = resolveDotPath(tracker, field.getName());
                MultipartFile file = request.getFile(dotPath);
                if (file != null) {
                    ReflectionUtils.setField(field, target, file);
                }
            } else if (shouldTraverse(fieldType)) {
                Object fieldValue = ReflectionUtils.getField(field, target);
                if (fieldValue == null) {
                    fieldValue = createInstance(fieldType);
                    ReflectionUtils.setField(field, target, fieldValue);
                }
                tracker.push(field.getName());
                injectInternal(fieldValue, request, tracker, visited);
                tracker.pop();
            }
            // else: primitive, wrapper, String, etc. - skip (bound by Pass 1)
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

    private boolean isSimpleWrapper(Class<?> type) {
        return type == Boolean.class || type == Character.class
                || type == Byte.class || type == Short.class
                || type == Integer.class || type == Long.class
                || type == Float.class || type == Double.class
                || type == Void.class;
    }

    private static String resolveDotPath(PathTracker tracker, String fieldName) {
        if (tracker.isEmpty()) {
            return fieldName;
        }
        return tracker.toDotPath() + "." + fieldName;
    }

    private Object createInstance(Class<?> type) {
        try {
            Constructor<?> constructor = type.getDeclaredConstructor();
            ReflectionUtils.makeAccessible(constructor);
            return constructor.newInstance();
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(
                    "Cannot instantiate '" + type.getName()
                            + "': no default constructor. Ensure nested DTOs have a no-arg constructor.",
                    e);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Failed to instantiate '" + type.getName() + "'", e);
        }
    }
}
