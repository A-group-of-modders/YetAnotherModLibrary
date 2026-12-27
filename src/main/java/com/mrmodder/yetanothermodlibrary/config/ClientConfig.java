package com.mrmodder.yetanothermodlibrary.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** What players can change for themselves, in the mod list or in config/yetaml-client.toml. */
public final class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue SHADOW_MAPS = BUILDER
            .comment("Lights with full shadows get blocked by everything they can see, mobs and ships included.",
                    "If this is off, only full blocks near you cast shadows. That's a lot faster.")
            .translation("yetaml.configuration.shadow_maps")
            .define("shadow_maps", true);

    public static final ModConfigSpec.IntValue SHADOW_MAPS_FPS = BUILDER
            .comment("Lights get full shadows as long as the game stays faster than this many frames per second.",
                    "If it's slower, the farthest ones lose them.")
            .translation("yetaml.configuration.shadow_maps_fps")
            .defineInRange("shadow_maps_fps", 60, 10, 260);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientConfig() {}
}
