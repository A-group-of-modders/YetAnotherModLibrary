package com.mrmodder.yetanothermodlibrary.api.light;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** What a light gets blocked by. */
public enum ShadowMode implements StringRepresentable {
    /** Nothing, the light goes through everything. */
    OFF("off"),
    /** Full solid blocks up to 32 blocks from the camera, but no ships or mobs. These are Veil's own shadows, and cheap. */
    BLOCKS("blocks"),
    /**
     * Everything the light can see, ships and mobs included. Draws the world again for every light that uses it: once for a
     * spot or area light, and up to six times for a point light. If the game gets too slow for that, the lights that are
     * farthest away use {@link #BLOCKS} instead. Directional lights always do.
     */
    FULL("full");

    public static final Codec<ShadowMode> CODEC = StringRepresentable.fromEnum(ShadowMode::values);

    private final String name;

    ShadowMode(String name) { this.name = name; }

    @Override
    public String getSerializedName() { return this.name; }
}
