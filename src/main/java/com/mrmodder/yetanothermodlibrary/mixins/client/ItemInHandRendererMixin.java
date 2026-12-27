package com.mrmodder.yetanothermodlibrary.mixins.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mrmodder.yetanothermodlibrary.api.client.HeldItemPose;
import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers where the item in a main hand is drawn, for {@link HeldItemPose}. First and third person both end up here. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow @Final private ItemRenderer itemRenderer;

    @Inject(method = "renderItem", at = @At("HEAD"))
    private void yetaml$rememberMainHand(LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean leftHand,
                                         PoseStack poseStack, MultiBufferSource bufferSource, int light, CallbackInfo ci) {
        if (stack.isEmpty() || !(entity instanceof AbstractClientPlayer player)) {
            return;
        }
        // A shadow map sees the level from the light, and the inventory draws the player on the screen
        if (ShadowPass.isActive() || RenderSystem.getVertexSorting() == VertexSorting.ORTHOGRAPHIC_Z) {
            return;
        }
        boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
        if (context != (leftHanded ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
                && context != (leftHanded ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) {
            return;
        }

        // The model's display settings only get added later, in ItemRenderer.render
        poseStack.pushPose();
        this.itemRenderer.getModel(stack, player.level(), player, player.getId() + context.ordinal())
                .applyTransform(context, poseStack, leftHand);
        HeldItemPose.set(player, stack.getItem(), new Matrix4f(poseStack.last().pose()), context.firstPerson());
        poseStack.popPose();
    }
}
