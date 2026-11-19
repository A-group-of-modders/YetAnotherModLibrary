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

    /**
     * Returns {@code el} with every {@code "$namespace:path"} string replaced by its variable's value.
     * <p>
     * This runs over every JSON file of every reload listener and registry, and almost none of
     * them use variables, so it copies on write: an element with no variables below it is
     * returned as-is (no allocation), and a substituted tree shares its unchanged subtrees
     * with {@code el}. The input itself is never modified.
     */
    public static JsonElement substitute(JsonElement el) {
        if (el.isJsonObject()) {
            JsonObject in = el.getAsJsonObject();
            JsonObject out = null;
            for (Map.Entry<String, JsonElement> entry : in.entrySet()) {
                JsonElement value = entry.getValue();
                JsonElement replaced = substitute(value);
                if (out == null && replaced != value) {
                    out = new JsonObject();
                    for (Map.Entry<String, JsonElement> earlier : in.entrySet()) {
                        if (earlier == entry) break;
                        out.add(earlier.getKey(), earlier.getValue());
                    }
                }
                if (out != null) out.add(entry.getKey(), replaced);
            }
            return out == null ? el : out;
        }
        if (el.isJsonArray()) {
            JsonArray in = el.getAsJsonArray();
            JsonArray out = null;
            for (int i = 0, size = in.size(); i < size; i++) {
                JsonElement value = in.get(i);
                JsonElement replaced = substitute(value);
                if (out == null && replaced != value) {
                    out = new JsonArray(size);
                    for (int j = 0; j < i; j++) out.add(in.get(j));
                }
                if (out != null) out.add(replaced);
            }
            return out == null ? el : out;
        }
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
            ResourceLocation id = variableId(el.getAsString());
            if (id != null) return resolve(id);
        }
        return el;
    }

    /**
     * Returns the variable a string refers to, or {@code null} when it is not a reference.
     * A reference is {@code $} followed by a valid, namespaced id ({@code "$levmod:my_value"}).
     * Anything else — {@code "$"}, {@code "$5.00"}, {@code "$ text"} — is ordinary text: this
     * runs over every mod's data, so it must never fail on strings it does not own. A valid but
     * undefined id still throws in {@link #resolve(ResourceLocation)}, so typos stay loud.
     */
    @org.jetbrains.annotations.Nullable
    static ResourceLocation variableId(String text) {
        // Cheap reject first: nearly every string in a datapack is not a variable.
        if (text.length() < 4 || text.charAt(0) != '$' || text.indexOf(':') < 2) return null;
        Matcher m = VAR.matcher(text);
        return m.matches() ? ResourceLocation.tryParse(m.group(1)) : null;
    }
}