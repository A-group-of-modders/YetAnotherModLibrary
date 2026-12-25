package com.mrmodder.yetanothermodlibrary.api.light;

import org.jetbrains.annotations.Nullable;

/** {@link LightManager} hands this to everything it tracks, every frame, to find out which lights it has right now. */
public interface LightOutput {

    /** How far the game is between two ticks, from 0 to 1. Anything that moves needs it to look smooth. */
    float partialTick();

    /**
     * Shows a light for this frame. Call it once for every light, in the same order every time. A light that you don't
     * show is off.
     *
     * @param power from 0 (off) to 1 (full brightness)
     * @param pose  where the light is. Without one it stays hidden
     */
    void show(LightSettings settings, float power, @Nullable LightPose pose);
}
