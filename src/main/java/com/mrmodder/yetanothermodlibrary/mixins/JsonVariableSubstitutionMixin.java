// Package is a placeholder — move this into yetaml's actual mixin package, and update
// yetaml.mixins.json's "package" field to match.
package com.mrmodder.yetanothermodlibrary.mixins;

import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import com.mrmodder.yetanothermodlibrary.api.json.JsonVariables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;

@Mixin(SimpleJsonResourceReloadListener.class)
public abstract class JsonVariableSubstitutionMixin {

    @Inject(method = "prepare", at = @At("RETURN"), cancellable = true)
    private void yetaml$substituteVariables(CallbackInfoReturnable<Map<ResourceLocation, JsonElement>> cir) {
        Map<ResourceLocation, JsonElement> substituted = new HashMap<>();
        cir.getReturnValue().forEach((id, json) -> substituted.put(id, JsonVariables.substitute(json)));
        cir.setReturnValue(substituted);
    }
}
