package com.example.densityplacements;

import com.example.densityplacements.registry.ApiPlacementModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(DensityPlacementsApi.MOD_ID)
public class DensityPlacementsApi {
    public static final String MOD_ID = "densityplacements";

    public DensityPlacementsApi(IEventBus modEventBus) {
        ApiPlacementModifiers.PLACEMENT_MODIFIERS.register(modEventBus);
    }
}