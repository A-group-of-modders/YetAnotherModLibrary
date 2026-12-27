package com.mrmodder.yetanothermodlibrary.blockentities;

import com.mrmodder.yetanothermodlibrary.blocks.SpotlightBlock;
import com.mrmodder.yetanothermodlibrary.registry.ModBlockEntities;
import com.mrmodder.yetanothermodlibrary.api.light.LightBlockEntity;
import com.mrmodder.yetanothermodlibrary.api.light.LightOutput;
import com.mrmodder.yetanothermodlibrary.api.light.LightPose;
import com.mrmodder.yetanothermodlibrary.api.light.LightSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

//LightBlockEntity does the saving, syncing and tracking. This only says what the light looks like and where it is
public class SpotlightBlockEntity extends LightBlockEntity {

    public SpotlightBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPOTLIGHT.get(), pos, state);
    }

    @Override
    protected LightSettings defaultLight() {
        return getBlockState().getBlock() instanceof SpotlightBlock block ? block.lightSettings() : LightSettings.PLACEHOLDER;
    }

    //Runs every frame, on the client
    @Override
    protected void showLight(LightOutput lights) {
        BlockState state = getBlockState();
        int power = state.getValue(SpotlightBlock.POWER);
        if (power > 0) {
            LightPose pose = LightPose.inBlock(this.worldPosition, state.getValue(SpotlightBlock.FACING)).onShip(this.level);
            lights.show(lightSettings(), power / 15.0F, pose);
        }
    }
}
