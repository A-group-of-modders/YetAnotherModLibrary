package com.mrmodder.yetanothermodlibrary.mixins.sodium;

import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Sodium sorts water and glass for where the camera is. Without this it would sort them for the light and for the player in
 * turns, and they'd flicker.
 */
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public abstract class SodiumWorldRendererMixin {
    @Shadow private Vector3d lastCameraPos;

    @ModifyVariable(method = "setupTerrain", at = @At("STORE"), ordinal = 0)
    private Vector3d yetaml$sortForPlayer(Vector3d cameraPos) {
        return ShadowPass.isActive() && lastCameraPos != null ? lastCameraPos : cameraPos;
    }
}
