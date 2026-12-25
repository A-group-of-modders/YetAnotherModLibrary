package com.mrmodder.yetanothermodlibrary.api.light;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.function.UnaryOperator;

/**
 * A block entity with a light that can be changed at any time. The changes get saved with the block and sent to everyone who
 * can see it.
 */
public abstract class LightBlockEntity extends BlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String LIGHT_KEY = "light";

    // Only there if someone changed the light
    @Nullable private LightSettings customLight;

    protected LightBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }

    /** What the light looks like when nobody has changed it. */
    protected abstract LightSettings defaultLight();

    /** Runs every frame, on the client. Show {@link #lightSettings()} here while the light is on. */
    protected abstract void showLight(LightOutput lights);

    /** What the light looks like right now. */
    public LightSettings lightSettings() { return this.customLight != null ? this.customLight : defaultLight(); }

    /** Changes some of the settings, like {@code editLight(light -> light.withColor(0x80C0FF))}. Only for the server. */
    public void editLight(UnaryOperator<LightSettings> change) { storeLight(change.apply(lightSettings())); }

    /** Replaces all the settings. Only for the server. */
    public void setLight(LightSettings settings) { storeLight(settings); }

    /** Goes back to {@link #defaultLight()}. Only for the server. */
    public void resetLight() { storeLight(null); }

    private void storeLight(@Nullable LightSettings settings) {
        if (this.level != null && this.level.isClientSide) {
            throw new IllegalStateException("Lights can only be changed on the server. For a change that only this player sees, use LightManager.editClientLight");
        }
        this.customLight = settings;
        setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        LightManager.track(this, this::showLight);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.customLight != null) {
            LightSettings.CODEC.encodeStart(NbtOps.INSTANCE, this.customLight)
                    .resultOrPartial(error -> LOGGER.error("Couldn't save the light at {}: {}", this.worldPosition, error))
                    .ifPresent(light -> tag.put(LIGHT_KEY, light));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.customLight = !tag.contains(LIGHT_KEY) ? null : LightSettings.CODEC.parse(NbtOps.INSTANCE, tag.get(LIGHT_KEY))
                .resultOrPartial(error -> LOGGER.error("Couldn't load the light at {}: {}", this.worldPosition, error))
                .orElse(null);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        // The client ignores empty tags, so without this it would never notice a reset
        tag.putBoolean("custom", this.customLight != null);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
