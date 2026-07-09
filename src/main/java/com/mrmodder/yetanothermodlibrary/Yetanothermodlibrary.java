package com.mrmodder.yetanothermodlibrary;

import com.mrmodder.yetanothermodlibrary.registry.ApiPlacementModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Yetanothermodlibrary.MOD_ID)
public class Yetanothermodlibrary {
    public static final String MOD_ID = "yetaml";

    public Yetanothermodlibrary(IEventBus modEventBus) {
        ApiPlacementModifiers.PLACEMENT_MODIFIERS.register(modEventBus);
    }
}