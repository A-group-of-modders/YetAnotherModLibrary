package com.mrmodder.yetanothermodlibrary.mixins.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chests and the like usually disappear 64 blocks from the camera. For a light that's too early. */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {

    // Not required, because another mod could replace this part of the game
    @WrapOperation(method = "render", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/phys/Vec3;)Z"))
    private boolean yetaml$seeFartherInShadowMaps(BlockEntityRenderer<?> renderer, BlockEntity blockEntity, Vec3 camera, Operation<Boolean> original) {
        return original.call(renderer, blockEntity, camera)
                || ShadowPass.isActive() && blockEntity.getBlockPos().closerToCenterThan(camera, ShadowPass.blockRange());
    }
}
