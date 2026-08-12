package com.mrmodder.yetanothermodlibrary.api.json;

import com.mrmodder.yetanothermodlibrary.api.json.JsonVariables;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

record JsonVariablePair(String jsonVariableName, Supplier<Object> javaVariable) {}

public class JsonConfigDefiner {
    private String modID;
    private final List<JsonVariablePair> variablesToResolve = new ArrayList<>();

    public JsonConfigDefiner forMod(String setModID) {
        modID = setModID;
        return this;
    }

    public JsonConfigDefiner newVariable(String name, Supplier<Object> variable) {
        variablesToResolve.add(new JsonVariablePair(name, variable));
        return this;
    }

    public void build() {
        for (JsonVariablePair pair : variablesToResolve) {
            JsonVariables.define(modID, pair.jsonVariableName(), pair.javaVariable());
        }
    }
}