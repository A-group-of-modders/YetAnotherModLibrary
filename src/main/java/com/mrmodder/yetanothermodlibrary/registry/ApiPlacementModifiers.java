package com.mrmodder.yetanothermodlibrary.registry;

import com.mrmodder.yetanothermodlibrary.DensityPlacementsApi;
import com.mrmodder.yetanothermodlibrary.worldgen.placement.DensityThresholdPlacement;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ApiPlacementModifiers {

    public static final DeferredRegister<PlacementModifierType<?>> PLACEMENT_MODIFIERS =
            DeferredRegister.create(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, DensityPlacementsApi.MOD_ID);

    public static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<DensityThresholdPlacement>>
            DENSITY_THRESHOLD = PLACEMENT_MODIFIERS.register("density_threshold",
                    () -> () -> DensityThresholdPlacement.CODEC);
}
