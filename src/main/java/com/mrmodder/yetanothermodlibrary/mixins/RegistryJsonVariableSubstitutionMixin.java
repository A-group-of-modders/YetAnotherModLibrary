// Package is a placeholder — move this into yetaml's actual mixin package.
package com.mrmodder.yetanothermodlibrary.mixins;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.resources.RegistryDataLoader;
import com.mrmodder.yetanothermodlibrary.api.json.JsonVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.io.Reader;

@Mixin(RegistryDataLoader.class)
public abstract class RegistryJsonVariableSubstitutionMixin {

    @Redirect(method = "loadElementFromResource",
            at = @At(value = "INVOKE",
                    target = "Lcom/google/gson/JsonParser;parseReader(Ljava/io/Reader;)Lcom/google/gson/JsonElement;"))
    private static JsonElement yetaml$substituteVariables(Reader reader) {
        return JsonVariables.substitute(JsonParser.parseReader(reader));
    }
}