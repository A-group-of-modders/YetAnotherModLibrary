package com.mrmodder.yetanothermodlibrary.mixins.flywheel;

import com.mrmodder.yetanothermodlibrary.client.light.FlywheelPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flywheel draws everything in here, and the cracks of blocks that are being broken. */
@Mixin(targets = "dev.engine_room.flywheel.backend.engine.EngineImpl", remap = false)
public abstract class EngineImplMixin {

    @Inject(method = {"render", "renderCrumbling"}, at = @At("HEAD"))
    private void yetaml$useVeilTextures(CallbackInfo ci) {
        FlywheelPatch.TEXTURES.setupRenderState();
    }

    @Inject(method = {"render", "renderCrumbling"}, at = @At("RETURN"))
    private void yetaml$stopUsingVeilTextures(CallbackInfo ci) {
        FlywheelPatch.TEXTURES.clearRenderState();
    }
}
