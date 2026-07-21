package com.mrmodder.yetanothermodlibrary.worldgen.placement;

import com.mrmodder.yetanothermodlibrary.api.world.YetamlWorldHelper;
import com.mrmodder.yetanothermodlibrary.registry.ApiPlacementModifiers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.Optional;
import java.util.stream.Stream;

public class NoiseThresholdPlacement extends PlacementModifier {

    public static final MapCodec<NoiseThresholdPlacement> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    NormalNoise.NoiseParameters.CODEC.fieldOf("noise").forGetter(p -> p.noiseData),
                    Codec.DOUBLE.optionalFieldOf("xz_scale", 1.0).forGetter(p -> p.xzScale),
                    Codec.DOUBLE.optionalFieldOf("y_scale", 1.0).forGetter(p -> p.yScale),
                    Codec.LONG.optionalFieldOf("seed").forGetter(p -> p.seed),
                    Codec.DOUBLE.fieldOf("min_threshold").forGetter(p -> p.minThreshold),
                    Codec.DOUBLE.fieldOf("max_threshold").forGetter(p -> p.maxThreshold)
            ).apply(instance, NoiseThresholdPlacement::new));

    private final Holder<NormalNoise.NoiseParameters> noiseData;
    private final double xzScale;
    private final double yScale;
    private final Optional<Long> seed;
    private final double minThreshold;
    private final double maxThreshold;

    private NormalNoise noise; // built once, on first use

    public NoiseThresholdPlacement(Holder<NormalNoise.NoiseParameters> noiseData, double xzScale, double yScale,
                                   Optional<Long> seed, double minThreshold, double maxThreshold) {
        this.noiseData = noiseData;
        this.xzScale = xzScale;
        this.yScale = yScale;
        this.seed = seed;
        this.minThreshold = minThreshold;
        this.maxThreshold = maxThreshold;
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext ctx, RandomSource random, BlockPos pos) {
        if (noise == null) {
            noise = NormalNoise.create(RandomSource.create(seed.orElseGet(YetamlWorldHelper::getCurrentWorldSeed)), noiseData.value());
        }
        double value = noise.getValue(pos.getX() * xzScale, pos.getY() * yScale, pos.getZ() * xzScale);
        return (value >= minThreshold && value <= maxThreshold) ? Stream.of(pos) : Stream.empty();
    }

    @Override
    public PlacementModifierType<?> type() {
        return ApiPlacementModifiers.NOISE_THRESHOLD.get();
    }
}