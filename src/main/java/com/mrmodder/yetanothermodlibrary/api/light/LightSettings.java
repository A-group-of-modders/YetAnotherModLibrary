package com.mrmodder.yetanothermodlibrary.api.light;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What a light looks like. Doesn't need the client, so blocks and items can have one, and it can be saved and sent.
 * Start from {@link #PLACEHOLDER} and change what you need:
 * <pre>{@code
 * LightSettings.PLACEHOLDER
 *         .withShape(new LightShape.Spot(60.0F, 20.0F, 6.0F))
 *         .withColor(0xFFF2D0)
 *         .withBeam(0.5F)
 *         .withMaxBrightness(5.0F)
 *         .withLensOffset(0.45)
 * }</pre>
 *
 * @param color         0xRRGGBB
 * @param beam          how clearly you can see the light in the air. 0 turns that off
 * @param shadows       what blocks the light. Nothing, unless you ask for it
 * @param maxBrightness how bright the light is at full power
 * @param lensOffset    how many blocks in front of its {@link LightPose} the light starts
 */
public record LightSettings(LightShape shape, int color, float beam, ShadowMode shadows, float maxBrightness, double lensOffset) {

    /** Hard to miss on purpose: whatever you forget to set stands out in game. */
    public static final LightSettings PLACEHOLDER =
            new LightSettings(new LightShape.Spot(100.0F, 57.3F, 35.0F), 0xFF0000, 1.0F, ShadowMode.OFF, 200.0F, 2.0);

    public static final Codec<LightSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
            LightShape.CODEC.optionalFieldOf("shape", PLACEHOLDER.shape()).forGetter(LightSettings::shape),
            Codec.INT.optionalFieldOf("color", PLACEHOLDER.color()).forGetter(LightSettings::color),
            Codec.FLOAT.optionalFieldOf("beam", PLACEHOLDER.beam()).forGetter(LightSettings::beam),
            ShadowMode.CODEC.optionalFieldOf("shadows", PLACEHOLDER.shadows()).forGetter(LightSettings::shadows),
            Codec.FLOAT.optionalFieldOf("max_brightness", PLACEHOLDER.maxBrightness()).forGetter(LightSettings::maxBrightness),
            Codec.DOUBLE.optionalFieldOf("lens_offset", PLACEHOLDER.lensOffset()).forGetter(LightSettings::lensOffset)
    ).apply(i, LightSettings::new));

    public LightSettings withShape(LightShape shape) {
        return new LightSettings(shape, this.color, this.beam, this.shadows, this.maxBrightness, this.lensOffset);
    }

    public LightSettings withColor(int color) {
        return new LightSettings(this.shape, color, this.beam, this.shadows, this.maxBrightness, this.lensOffset);
    }

    public LightSettings withBeam(float beam) {
        return new LightSettings(this.shape, this.color, beam, this.shadows, this.maxBrightness, this.lensOffset);
    }

    public LightSettings withShadows(ShadowMode shadows) {
        return new LightSettings(this.shape, this.color, this.beam, shadows, this.maxBrightness, this.lensOffset);
    }

    public LightSettings withMaxBrightness(float maxBrightness) {
        return new LightSettings(this.shape, this.color, this.beam, this.shadows, maxBrightness, this.lensOffset);
    }

    public LightSettings withLensOffset(double lensOffset) {
        return new LightSettings(this.shape, this.color, this.beam, this.shadows, this.maxBrightness, lensOffset);
    }
}
