// Package is a placeholder — move this into yetaml's actual mixin package.
package com.mrmodder.yetanothermodlibrary.mixins;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.tags.TagLoader;
import com.mrmodder.yetanothermodlibrary.api.json.TagVariableSubstitution;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.io.Reader;

@Mixin(TagLoader.class)
public abstract class TagJsonVariableSubstitutionMixin {

    @Redirect(method = "load",
            at = @At(value = "INVOKE",
                    target = "Lcom/google/gson/JsonParser;parseReader(Ljava/io/Reader;)Lcom/google/gson/JsonElement;"))
    private static JsonElement yetaml$substituteVariables(Reader reader) {
        return TagVariableSubstitution.substitute(JsonParser.parseReader(reader));
    }
}