package com.mrmodder.yetanothermodlibrary.mixins.sodium;

import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium starts looking for chunks at the light's own one, and finds nothing if that isn't loaded. */
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.viewport.Viewport", remap = false)
public abstract class ViewportMixin {

    @Inject(method = "getChunkCoord", at = @At("HEAD"), cancellable = true)
    private void yetaml$startInLoadedChunk(CallbackInfoReturnable<SectionPos> cir) {
        if (ShadowPass.entrance() != null) {
            cir.setReturnValue(ShadowPass.entrance());
        }
    }
}
