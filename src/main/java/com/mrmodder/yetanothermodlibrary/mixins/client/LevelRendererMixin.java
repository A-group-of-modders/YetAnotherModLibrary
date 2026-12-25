package com.mrmodder.yetanothermodlibrary.mixins.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Leaves out what a shadow map has no use for. That saves time, and it keeps the game from rebuilding the clouds and sorting
 * the water for the light and then for the player again in every frame.
 */
// Mods like Sodium replace some of these methods, and only a mixin with a higher priority than theirs can still change them
@Mixin(value = LevelRenderer.class, priority = 1500)
public abstract class LevelRendererMixin {

    @Inject(method = {"renderSky", "renderClouds", "renderSnowAndRain", "renderWorldBorder"}, at = @At("HEAD"), cancellable = true)
    private void yetaml$skipInShadowMaps(CallbackInfo ci) {
        if (ShadowPass.isActive()) {
            ci.cancel();
        }
    }

    // Water, glass and string don't stop the light
    @Inject(method = "renderSectionLayer", at = @At("HEAD"), cancellable = true)
    private void yetaml$skipSeeThroughInShadowMaps(RenderType layer, double x, double y, double z, Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
        if (ShadowPass.isActive() && (layer == RenderType.translucent() || layer == RenderType.tripwire())) {
            ci.cancel();
        }
    }

    // The outlines of glowing entities take several passes over the whole picture, even if nothing glows
    @Inject(method = "shouldShowEntityOutlines", at = @At("HEAD"), cancellable = true)
    private void yetaml$skipOutlinesInShadowMaps(CallbackInfoReturnable<Boolean> cir) {
        if (ShadowPass.isActive()) {
            cir.setReturnValue(false);
        }
    }

    // A light on someone's head would only light up the inside of it
    @Inject(method = "renderEntity", at = @At("HEAD"), cancellable = true)
    private void yetaml$skipOwnerInShadowMaps(Entity entity, double camX, double camY, double camZ, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, CallbackInfo ci) {
        if (ShadowPass.isOwner(entity)) {
            ci.cancel();
        }
    }
}
