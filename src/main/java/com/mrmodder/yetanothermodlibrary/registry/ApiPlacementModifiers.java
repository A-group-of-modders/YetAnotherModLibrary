package com.mrmodder.yetanothermodlibrary.registry;

import com.mrmodder.yetanothermodlibrary.Yetanothermodlibrary;
import com.mrmodder.yetanothermodlibrary.worldgen.placement.CombinedNoiseThresholdPlacement;
import com.mrmodder.yetanothermodlibrary.worldgen.placement.DensityThresholdPlacement;
import com.mrmodder.yetanothermodlibrary.worldgen.placement.NoiseThresholdPlacement;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ApiPlacementModifiers {

    public static final DeferredRegister<PlacementModifierType<?>> PLACEMENT_MODIFIERS =
            DeferredRegister.create(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, Yetanothermodlibrary.MOD_ID);

    public static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<DensityThresholdPlacement>>
            DENSITY_THRESHOLD = PLACEMENT_MODIFIERS.register("density_threshold",
                    () -> () -> DensityThresholdPlacement.CODEC);

    public static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<NoiseThresholdPlacement>>
            NOISE_THRESHOLD = PLACEMENT_MODIFIERS.register("noise_threshold",
            () -> () -> NoiseThresholdPlacement.CODEC);

    public static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<CombinedNoiseThresholdPlacement>>
            COMBINED_NOISE_THRESHOLD = PLACEMENT_MODIFIERS.register("combined_noise_threshold",
            () -> () -> CombinedNoiseThresholdPlacement.CODEC);
}
