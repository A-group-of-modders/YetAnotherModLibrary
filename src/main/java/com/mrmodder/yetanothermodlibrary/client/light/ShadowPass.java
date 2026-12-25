package com.mrmodder.yetanothermodlibrary.client.light;

import org.jetbrains.annotations.Nullable;

/**
 * Says whether a shadow map is being drawn right now. The mixins ask this in every game, and ShadowMaps can only load when
 * Veil is there, so this is a class of its own.
 */
public final class ShadowPass {
    private static boolean active;
    @Nullable private static Object owner;

    private ShadowPass() {}

    static void start(Object lightOwner) {
        active = true;
        owner = lightOwner;
    }

    static void stop() {
        active = false;
        owner = null;
    }

    public static boolean isActive() { return active; }

    /** Whether this is what the light belongs to. */
    public static boolean isOwner(Object object) { return active && object == owner; }
}
