// Package is a placeholder — move this into yetaml's actual base package
// (and update the mixins' imports + yetaml.mixins.json "package" field to match).
package com.mrmodder.yetanothermodlibrary.api.json;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class JsonVariables {
    private JsonVariables() {}

    private static final Pattern VAR = Pattern.compile("^\\$(\\S+)$");

    private static final Map<ResourceLocation, Supplier<Object>> REGISTRY = new ConcurrentHashMap<>();

    public static void define(String modId, String identifier, Supplier<Object> valueSupplier) {
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath(modId, identifier);
        if (REGISTRY.putIfAbsent(key, valueSupplier) != null) {
            throw new IllegalStateException("Identifier already defined: " + key);
        }
    }

    public static JsonElement resolve(ResourceLocation identifier) {
        Supplier<Object> supplier = REGISTRY.get(identifier);
        if (supplier == null) {
            throw new IllegalArgumentException("Undefined JSON variable: " + identifier);
        }
        return toJson(supplier.get());
    }

    public static JsonElement resolve(ResourceLocation identifier, Predicate<JsonElement> constraint, String expected) {
        JsonElement value = resolve(identifier);
        if (!constraint.test(value)) {
            throw new IllegalStateException(
                    "Variable '" + identifier + "' resolved to " + value + ", expected " + expected);
        }
        return value;
    }

    private static JsonElement toJson(Object value) {
        if (value == null) return JsonNull.INSTANCE;
        if (value instanceof JsonElement je) return je; // pass through as-is — arrays/objects included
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
            if (m.matches()) return resolve(ResourceLocation.parse(m.group(1)));
        }
        return el;
    }
}