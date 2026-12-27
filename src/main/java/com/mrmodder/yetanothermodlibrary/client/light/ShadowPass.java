package com.mrmodder.yetanothermodlibrary.client.light;

import net.minecraft.core.SectionPos;
import org.jetbrains.annotations.Nullable;

/**
 * Says whether a shadow map is being drawn right now, and what for. The mixins ask this in every game, and ShadowMaps can
 * only load when Veil is there, so this is a class of its own.
 */
public final class ShadowPass {
    private static boolean active;
    @Nullable private static Object owner;
    private static float reach;
    private static float blockRange;
    @Nullable private static SectionPos entrance;

    private ShadowPass() {}

    static void start(Object lightOwner, float lightReach, float lightBlockRange, @Nullable SectionPos lightEntrance) {
        active = true;
        owner = lightOwner;
        reach = lightReach;
        blockRange = lightBlockRange;
        entrance = lightEntrance;
    }

    static void stop() {
        active = false;
        owner = null;
        entrance = null;
    }

    public static boolean isActive() { return active; }

    /** Whether this is what the light belongs to. */
    public static boolean isOwner(Object object) { return active && object == owner; }

    /** How many blocks from its middle the light can shine on something. */
    public static float reach() { return reach; }

    /** How far away a block can be before it's too small in the map to matter. */
    public static float blockRange() { return blockRange; }

    /** Where the light gets into the loaded world. Null if it's in there already. */
    @Nullable
    public static SectionPos entrance() { return entrance; }
}
