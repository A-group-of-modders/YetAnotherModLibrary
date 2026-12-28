package com.mrmodder.yetanothermodlibrary.mixins.flywheel;

import com.mrmodder.yetanothermodlibrary.client.light.FlywheelPatch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderStateShard;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flywheel mixes everything that's see-through in textures of its own first. */
@Mixin(targets = "dev.engine_room.flywheel.backend.engine.indirect.OitFramebuffer", remap = false)
public abstract class OitFramebufferMixin {

    // Space for the light next to the depth
    @ModifyConstant(method = "maybeResizeFBO", constant = @Constant(intValue = GL30.GL_RG32F))
    private int yetaml$addSpace(int format) {
        return GL30.GL_RGBA32F;
    }

    // It has just gone back to the game's own textures
    @Inject(method = "composite", at = @At(value = "INVOKE", target = "Ldev/engine_room/flywheel/backend/engine/indirect/OitFramebuffer;drawFullscreenQuad()V"))
    private void yetaml$useVeilTextures(CallbackInfo ci) {
        yetaml$textures().setupRenderState();
    }

    @Inject(method = "composite", at = @At(value = "INVOKE", target = "Ldev/engine_room/flywheel/backend/engine/indirect/OitFramebuffer;drawFullscreenQuad()V", shift = At.Shift.AFTER))
    private void yetaml$stopUsingVeilTextures(CallbackInfo ci) {
        yetaml$textures().clearRenderState();
    }

    @Unique
    private static RenderStateShard yetaml$textures() {
        return Minecraft.useShaderTransparency() ? FlywheelPatch.FABULOUS_TEXTURES : FlywheelPatch.TEXTURES;
    }
}
