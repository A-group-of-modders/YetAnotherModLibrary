package com.mrmodder.yetanothermodlibrary.mixins.sodium;

import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sodium remembers what it drew of a region until something else in there comes into view, but it only counts on one view.
 * Without this the player would see just the blocks that the light sees, and the light just the ones that the player sees.
 * It also counts on where the search for chunks starts, so nothing can be kept when ViewportMixin changes that.
 */
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion", remap = false)
public abstract class RenderRegionMixin {
    @Unique private boolean yetaml$rememberedForShadowMap;

    @Shadow public abstract void clearAllCachedBatches();

    @Inject(method = "getCachedBatch", at = @At("HEAD"))
    private void yetaml$forgetOtherView(CallbackInfoReturnable<?> cir) {
        if (yetaml$rememberedForShadowMap != ShadowPass.isActive() || ShadowPass.entrance() != null) {
            yetaml$rememberedForShadowMap = ShadowPass.isActive();
            clearAllCachedBatches();
        }
    }
}
