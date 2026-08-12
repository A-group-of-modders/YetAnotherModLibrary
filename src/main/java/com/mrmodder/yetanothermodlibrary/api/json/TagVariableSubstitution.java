// Package is a placeholder — move this into yetaml's actual base package.
package com.mrmodder.yetanothermodlibrary.api.json;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TagVariableSubstitution {
    private TagVariableSubstitution() {}

    private static final Pattern VAR = Pattern.compile("^\\$(\\S+)$");

    private static final Predicate<JsonElement> IS_STRING =
            el -> el.isJsonPrimitive() && el.getAsJsonPrimitive().isString();
    private static final Predicate<JsonElement> IS_BOOLEAN =
            el -> el.isJsonPrimitive() && el.getAsJsonPrimitive().isBoolean();

    public static JsonElement substitute(JsonElement root) {
        if (!root.isJsonObject()) return root;
        JsonObject out = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject().entrySet()) {
            switch (entry.getKey()) {
                case "replace" -> out.add("replace", resolveIfVariable(entry.getValue(), IS_BOOLEAN, "boolean"));
                case "values", "remove" -> out.add(entry.getKey(), substituteEntries(entry.getValue()));
                default -> out.add(entry.getKey(), entry.getValue());
            }
        }
        return out;
    }

    private static JsonElement substituteEntries(JsonElement entries) {
        if (!entries.isJsonArray()) return entries;
        JsonArray out = new JsonArray();
        for (JsonElement entry : entries.getAsJsonArray()) {
            if (entry.isJsonObject()) {
                JsonObject copy = new JsonObject();
                for (Map.Entry<String, JsonElement> field : entry.getAsJsonObject().entrySet()) {
                    copy.add(field.getKey(), switch (field.getKey()) {
                        case "id" -> resolveIfVariable(field.getValue(), IS_STRING, "string");
                        case "required" -> resolveIfVariable(field.getValue(), IS_BOOLEAN, "boolean");
                        default -> field.getValue();
                    });
                }
                out.add(copy);
            } else {
                out.add(resolveIfVariable(entry, IS_STRING, "string")); // bare "namespace:path" form
            }
        }
        return out;
    }

    private static JsonElement resolveIfVariable(JsonElement el, Predicate<JsonElement> constraint, String expected) {
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
            Matcher m = VAR.matcher(el.getAsString());
            if (m.matches()) return com.mrmodder.yetanothermodlibrary.api.json.JsonVariables.resolve(ResourceLocation.parse(m.group(1)), constraint, expected);
        }
        return el;
    }
}