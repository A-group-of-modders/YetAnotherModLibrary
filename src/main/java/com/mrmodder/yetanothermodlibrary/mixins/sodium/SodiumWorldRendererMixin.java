package com.mrmodder.yetanothermodlibrary.mixins.sodium;

import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sodium sorts water and glass for where the camera is. Without this it would sort them for the light and for the player in
 * turns, and they'd flicker.
 */
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class SodiumWorldRendererMixin {
    @Shadow private Vector3d lastCameraPos;
    @Shadow private double lastCameraPitch;

    @ModifyVariable(method = "setupTerrain", at = @At("STORE"), ordinal = 0)
    private Vector3d yetaml$sortForPlayer(Vector3d cameraPos) {
        return ShadowPass.isActive() && lastCameraPos != null ? lastCameraPos : cameraPos;
    }

    // Sodium now thinks that the camera is still in the same place. Without this, a light that points the same way as the
    // one before it would get the chunks that the other one sees
    @Inject(method = "setupTerrain", at = @At("HEAD"))
    private void yetaml$lookForChunksAgain(CallbackInfo ci) {
        if (ShadowPass.isActive()) {
            lastCameraPitch = Double.NaN;
        }
    }
}
