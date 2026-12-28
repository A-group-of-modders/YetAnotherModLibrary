package com.mrmodder.yetanothermodlibrary.mixins.flywheel;

import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Leaves see-through parts out of shadow maps, because light goes through them. This is for Flywheel's faster way to draw. */
@Mixin(targets = "dev.engine_room.flywheel.backend.engine.indirect.IndirectCullingGroup", remap = false)
public abstract class IndirectCullingGroupMixin {

    @Inject(method = "hasOitDraws", at = @At("HEAD"), cancellable = true)
    private void yetaml$leaveOutSeeThrough(CallbackInfoReturnable<Boolean> cir) {
        if (ShadowPass.isActive()) {
            cir.setReturnValue(false);
        }
    }
}
