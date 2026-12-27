package com.mrmodder.yetanothermodlibrary.mixins.sodium;

import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sodium looks for chunks up to the render distance, or up to the fog. This lets it look as far as the light shines. */
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class RenderSectionManagerMixin {

    @Inject(method = "getSearchDistance", at = @At("HEAD"), cancellable = true)
    private void yetaml$seeAsFarAsTheLight(CallbackInfoReturnable<Float> cir) {
        if (ShadowPass.isActive()) {
            cir.setReturnValue(ShadowPass.reach());
        }
    }

    // What's hidden from where ViewportMixin starts the search isn't always hidden from the light
    @Inject(method = "shouldUseOcclusionCulling", at = @At("HEAD"), cancellable = true)
    private void yetaml$keepHiddenChunks(CallbackInfoReturnable<Boolean> cir) {
        if (ShadowPass.entrance() != null) {
            cir.setReturnValue(false);
        }
    }
}
