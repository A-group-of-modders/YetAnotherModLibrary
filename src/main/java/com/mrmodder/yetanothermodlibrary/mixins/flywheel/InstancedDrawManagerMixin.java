package com.mrmodder.yetanothermodlibrary.mixins.flywheel;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same as {@link IndirectCullingGroupMixin}, for Flywheel's way to draw on older graphics cards. */
@Mixin(targets = "dev.engine_room.flywheel.backend.engine.instancing.InstancedDrawManager", remap = false)
public abstract class InstancedDrawManagerMixin {

    // The first one asks if there's anything to draw at all
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z", ordinal = 1))
    private boolean yetaml$leaveOutSeeThrough(boolean nothingSeeThrough) {
        return nothingSeeThrough || ShadowPass.isActive();
    }
}
