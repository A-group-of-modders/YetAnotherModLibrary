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

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class CombinedNoiseThresholdPlacement extends PlacementModifier {

    public record Source(Holder<NormalNoise.NoiseParameters> noiseData, double xzScale, double yScale, Optional<Long> seed) {
        public static final Codec<Source> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        NormalNoise.NoiseParameters.CODEC.fieldOf("noise").forGetter(Source::noiseData),
                        Codec.DOUBLE.optionalFieldOf("xz_scale", 1.0).forGetter(Source::xzScale),
                        Codec.DOUBLE.optionalFieldOf("y_scale", 1.0).forGetter(Source::yScale),
                        Codec.LONG.optionalFieldOf("seed").forGetter(Source::seed)
                ).apply(instance, Source::new));
    }

    public static final MapCodec<CombinedNoiseThresholdPlacement> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Source.CODEC.listOf().fieldOf("sources").forGetter(p -> p.sources),
                    Codec.STRING.optionalFieldOf("operation", "multiply").forGetter(p -> p.operation),
                    Codec.DOUBLE.fieldOf("min_threshold").forGetter(p -> p.minThreshold),
                    Codec.DOUBLE.fieldOf("max_threshold").forGetter(p -> p.maxThreshold)
            ).apply(instance, CombinedNoiseThresholdPlacement::new));

    private final List<Source> sources;
    private final String operation;
    private final double minThreshold;
    private final double maxThreshold;

    private List<NormalNoise> builtNoises; // built once, on first use

    public CombinedNoiseThresholdPlacement(List<Source> sources, String operation, double minThreshold, double maxThreshold) {
        this.sources = sources;
        this.operation = operation;
        this.minThreshold = minThreshold;
        this.maxThreshold = maxThreshold;
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext ctx, RandomSource random, BlockPos pos) {
        if (builtNoises == null) {
            builtNoises = sources.stream()
                    .map(s -> NormalNoise.create(RandomSource.create(s.seed().orElseGet(YetamlWorldHelper::getCurrentWorldSeed)), s.noiseData().value()))
                    .toList();
        }

        boolean multiply = operation.equals("multiply");
        double value = multiply ? 1.0 : 0.0;
        for (int i = 0; i < sources.size(); i++) {
            Source s = sources.get(i);
            double sample = builtNoises.get(i).getValue(
                    pos.getX() * s.xzScale(), pos.getY() * s.yScale(), pos.getZ() * s.xzScale());
            value = multiply ? value * sample : value + sample;
        }

        return (value >= minThreshold && value <= maxThreshold) ? Stream.of(pos) : Stream.empty();
    }

    @Override
    public PlacementModifierType<?> type() {
        return ApiPlacementModifiers.COMBINED_NOISE_THRESHOLD.get();
    }
}