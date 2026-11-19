// Package is a placeholder — move this into yetaml's actual base package.
package com.mrmodder.yetanothermodlibrary.api.json;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Resolves {@code "$namespace:path"} variables in tag files ({@code replace}, and the {@code id}
 * and {@code required} fields of {@code values}/{@code remove} entries).
 * <p>
 * Every tag file of every registry passes through here, so it copies on write: a tag with no
 * variables is returned as-is, and a substituted tag shares its unchanged parts with the input.
 */
public final class TagVariableSubstitution {
    private TagVariableSubstitution() {}

    private static final Predicate<JsonElement> IS_STRING =
            el -> el.isJsonPrimitive() && el.getAsJsonPrimitive().isString();
    private static final Predicate<JsonElement> IS_BOOLEAN =
            el -> el.isJsonPrimitive() && el.getAsJsonPrimitive().isBoolean();

    public static JsonElement substitute(JsonElement root) {
        if (!root.isJsonObject()) return root;
        return mapObject(root.getAsJsonObject(), (key, value) -> switch (key) {
            case "replace" -> resolveIfVariable(value, IS_BOOLEAN, "boolean");
            case "values", "remove" -> substituteEntries(value);
            default -> value;
        });
    }

    private static JsonElement substituteEntries(JsonElement entries) {
        if (!entries.isJsonArray()) return entries;
        return mapArray(entries.getAsJsonArray(), entry -> entry.isJsonObject()
                ? mapObject(entry.getAsJsonObject(), (key, value) -> switch (key) {
                    case "id" -> resolveIfVariable(value, IS_STRING, "string");
                    case "required" -> resolveIfVariable(value, IS_BOOLEAN, "boolean");
                    default -> value;
                })
                : resolveIfVariable(entry, IS_STRING, "string")); // bare "namespace:path" form
    }

    /** Applies {@code fn} to each member; copies the object only once a member changes. */
    private static JsonObject mapObject(JsonObject in, BiFunction<String, JsonElement, JsonElement> fn) {
        JsonObject out = null;
        for (Map.Entry<String, JsonElement> entry : in.entrySet()) {
            JsonElement value = entry.getValue();
            JsonElement replaced = fn.apply(entry.getKey(), value);
            if (out == null && replaced != value) {
                out = new JsonObject();
                for (Map.Entry<String, JsonElement> earlier : in.entrySet()) {
                    if (earlier == entry) break;
                    out.add(earlier.getKey(), earlier.getValue());
                }
            }
            if (out != null) out.add(entry.getKey(), replaced);
        }
        return out == null ? in : out;
    }

    /** Applies {@code fn} to each element; copies the array only once an element changes. */
    private static JsonArray mapArray(JsonArray in, Function<JsonElement, JsonElement> fn) {
        JsonArray out = null;
        for (int i = 0, size = in.size(); i < size; i++) {
            JsonElement value = in.get(i);
            JsonElement replaced = fn.apply(value);
            if (out == null && replaced != value) {
                out = new JsonArray(size);
                for (int j = 0; j < i; j++) out.add(in.get(j));
            }
            if (out != null) out.add(replaced);
        }
        return out == null ? in : out;
    }

    private static JsonElement resolveIfVariable(JsonElement el, Predicate<JsonElement> constraint, String expected) {
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
            ResourceLocation id = JsonVariables.variableId(el.getAsString());
            if (id != null) return JsonVariables.resolve(id, constraint, expected);
        }
        return el;
    }
}
