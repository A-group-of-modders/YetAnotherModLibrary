package com.mrmodder.yetanothermodlibrary.mixins.flywheel;

import com.mrmodder.yetanothermodlibrary.client.light.FlywheelPatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Flywheel puts its shaders together from many files here. */
@Mixin(targets = "dev.engine_room.flywheel.backend.compile.core.Compilation", remap = false)
public abstract class CompilationMixin {

    @ModifyVariable(method = "appendComponent", at = @At("STORE"), ordinal = 0)
    private String yetaml$addVeilOutputs(String source) {
        return FlywheelPatch.apply(source);
    }
}
