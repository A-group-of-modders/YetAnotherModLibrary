package com.mrmodder.yetanothermodlibrary.compat.create;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mrmodder.yetanothermodlibrary.blockentities.SpotlightBlockEntity;
import com.mrmodder.yetanothermodlibrary.blocks.SpotlightBlock;
import com.mrmodder.yetanothermodlibrary.api.light.LightManager;
import com.mrmodder.yetanothermodlibrary.api.light.LightOutput;
import com.mrmodder.yetanothermodlibrary.api.light.LightPose;
import com.mrmodder.yetanothermodlibrary.api.light.LightSettings;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;

//The light of a lamp on a contraption. Only for the client
final class ContraptionLight {
    private final MovementContext context;
    private final LightSettings settings;

    ContraptionLight(MovementContext context) {
        this.context = context;
        //Create kept the block entity's data, so let a new one read it. That way a dyed lamp keeps its color
        SpotlightBlockEntity lamp = new SpotlightBlockEntity(context.localPos, context.state);
        if (context.blockEntityData != null) {
            lamp.loadWithComponents(context.blockEntityData, context.world.registryAccess());
        }
        this.settings = lamp.lightSettings();
    }

    //Runs every frame
    void showLight(LightOutput lights) {
        AbstractContraptionEntity contraption = this.context.contraption.entity;
        //Nothing tells the lamp when its contraption gets disassembled, or replaced by a new one
        if (contraption.isRemoved() || contraption.getContraption() != this.context.contraption) {
            LightManager.untrack(this);
            return;
        }
        //disabled is for Create's Contraption Controls
        if (!this.context.disabled && contraption.isReadyForRender()) {
            //Redstone doesn't reach blocks on a contraption, so this stays what it was when the contraption got assembled
            float power = this.context.state.getValue(SpotlightBlock.POWER) / 15.0F;
            lights.show(this.settings, power, pose(contraption, lights.partialTick()));
        }
    }

    //Takes the same steps as Create does to draw the contraption, so the light can't end up anywhere else
    @Nullable
    private LightPose pose(AbstractContraptionEntity contraption, float partialTick) {
        PoseStack stack = new PoseStack();
        contraption.applyLocalTransforms(stack, partialTick);
        Matrix4f movement = stack.last().pose();
        Vec3 origin = contraption.isPrevPosInvalid() ? contraption.position() : contraption.getPosition(partialTick);

        LightPose lamp = LightPose.inBlock(this.context.localPos, this.context.state.getValue(SpotlightBlock.FACING));
        return new LightPose(
                lamp.position().mulPosition(movement, new Vector3d()).add(origin.x, origin.y, origin.z),
                movement.getNormalizedRotation(new Quaternionf()).mul(lamp.rotation())
        ).onShip(contraption.level());
    }
}
