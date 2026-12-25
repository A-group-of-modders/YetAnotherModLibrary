package com.mrmodder.yetanothermodlibrary.mixins.client;

import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Particles come too late to be in a shadow map, so there's no need to draw them for one. */
@Mixin(value = ParticleEngine.class, priority = 1500)
public abstract class ParticleEngineMixin {

    @Inject(method = "render(Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;Ljava/util/function/Predicate;)V",
            at = @At("HEAD"), cancellable = true)
    private void yetaml$skipInShadowMaps(CallbackInfo ci) {
        if (ShadowPass.isActive()) {
            ci.cancel();
        }
    }
}
