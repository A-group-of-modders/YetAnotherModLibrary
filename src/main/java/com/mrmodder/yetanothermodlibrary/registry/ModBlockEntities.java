package com.mrmodder.yetanothermodlibrary.registry;

import com.mrmodder.yetanothermodlibrary.Yetanothermodlibrary;
import com.mrmodder.yetanothermodlibrary.blockentities.SpotlightBlockEntity;
import com.mrmodder.yetanothermodlibrary.blocks.SpotlightBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Yetanothermodlibrary.MOD_ID);

    //Put holders here for new block entities

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpotlightBlockEntity>> SPOTLIGHT =
            BLOCK_ENTITIES.register("spotlight",
                    () -> BlockEntityType.Builder.of(SpotlightBlockEntity::new, allLamps()).build(null));

    //The lamps belong to other mods. They're all registered by now, because every mod's blocks go before any block entities
    private static Block[] allLamps() {
        return BuiltInRegistries.BLOCK.stream().filter(block -> block instanceof SpotlightBlock).toArray(Block[]::new);
    }

    private ModBlockEntities() {}
}
