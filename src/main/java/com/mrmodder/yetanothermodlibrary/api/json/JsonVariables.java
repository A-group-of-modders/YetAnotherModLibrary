package com.mrmodder.yetanothermodlibrary.api.json;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JsonVariables {
    private JsonVariables() {}

    private static final Pattern VAR = Pattern.compile("^\\$(\\w+)$");

    private record ResolvedVariable(Field field, Object instance) {}

    private static final Map<String, ResolvedVariable> REGISTRY = new ConcurrentHashMap<>();

    public static void define(String qualifiedPath, String identifier) {
        int sep = qualifiedPath.indexOf('#');
        if (sep < 0) {
            throw new IllegalArgumentException("Expected ClassName#fieldName, got: " + qualifiedPath);
        }
        String className = qualifiedPath.substring(0, sep);
        String fieldName = qualifiedPath.substring(sep + 1);

        try {
            Class<?> clazz = Class.forName(className);
            Field field = findField(clazz, fieldName);
            field.setAccessible(true);
            Object instance = Modifier.isStatic(field.getModifiers()) ? null : resolveSingleton(clazz);

            if (REGISTRY.putIfAbsent(identifier, new ResolvedVariable(field, instance)) != null) {
                throw new IllegalStateException("Identifier already defined: " + identifier);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Could not resolve: " + qualifiedPath, e);
        }
    }

    private static Field findField(Class<?> clazz, String name) throws NoSuchFieldException {
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name + " in " + clazz);
    }

    private static Object resolveSingleton(Class<?> clazz) throws ReflectiveOperationException {
        for (String name : new String[]{"getInstance", "instance", "get"}) {
            try {
                Method m = clazz.getDeclaredMethod(name);
                if (Modifier.isStatic(m.getModifiers())) {
                    m.setAccessible(true);
                    return m.invoke(null);
                }
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new IllegalStateException(clazz.getName()
                + " has no static getInstance()-style accessor — instance fields need one, "
                + "or this field can't be resolved by path.");
    }

    public static JsonElement resolve(String identifier) {
        ResolvedVariable rv = REGISTRY.get(identifier);
        if (rv == null) {
            throw new IllegalArgumentException("Undefined JSON variable: " + identifier);
        }
        try {
            return toJson(rv.field().get(rv.instance()));
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static JsonElement resolve(String identifier, Predicate<JsonElement> constraint, String expected) {
        JsonElement value = resolve(identifier);
        if (!constraint.test(value)) {
            throw new IllegalStateException(
                    "Variable '" + identifier + "' resolved to " + value + ", expected " + expected);
        }
        return value;
    }

    private static JsonElement toJson(Object value) {
        if (value == null) return JsonNull.INSTANCE;
        if (value instanceof Number n) return new JsonPrimitive(n);
        if (value instanceof Boolean b) return new JsonPrimitive(b);
        return new JsonPrimitive(value.toString());
    }

    public static JsonElement substitute(JsonElement el) {
        if (el.isJsonObject()) {
            JsonObject out = new JsonObject();
            el.getAsJsonObject().entrySet().forEach(e -> out.add(e.getKey(), substitute(e.getValue())));
            return out;
        }
        if (el.isJsonArray()) {
            JsonArray out = new JsonArray();
            el.getAsJsonArray().forEach(e -> out.add(substitute(e)));
            return out;
        }
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
            Matcher m = VAR.matcher(el.getAsString());
            if (m.matches()) return resolve(m.group(1));
        }
        return el;
    }
}