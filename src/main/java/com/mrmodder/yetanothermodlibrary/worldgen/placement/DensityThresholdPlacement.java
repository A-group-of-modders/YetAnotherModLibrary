package com.mrmodder.yetanothermodlibrary.worldgen.placement;

import com.mrmodder.yetanothermodlibrary.registry.ApiPlacementModifiers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.stream.Stream;

/**
 * Keeps a placement position only when a density function evaluated there lies in
 * {@code [min_threshold, max_threshold]}.
 *
 * <p>A density function decoded from JSON has unbound noise nodes: vanilla's
 * {@code DensityFunction.NoiseHolder#getValue} returns {@code 0.0} until the noise is
 * instantiated for a seed, and vanilla only does that for the noise router inside
 * {@link RandomState}. This modifier therefore wires every noise node against the
 * {@link RandomState} of the dimension being generated, so {@code noise},
 * {@code shifted_noise}, {@code shift_*} and {@code weird_scaled_sampler} nodes return the
 * same seeded values the terrain generator would see, including vanilla's legacy
 * {@code temperature}/{@code vegetation}/{@code offset} wiring in dimensions whose noise settings
 * use {@code legacy_random_source}. ({@code old_blended_noise} and {@code end_islands} keep their
 * unseeded defaults.)</p>
 */
public class DensityThresholdPlacement extends PlacementModifier {

    public static final MapCodec<DensityThresholdPlacement> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("density_function")
                            .forGetter(p -> p.densityFunction),
                    Codec.DOUBLE.fieldOf("min_threshold").forGetter(p -> p.minThreshold),
                    Codec.DOUBLE.fieldOf("max_threshold").forGetter(p -> p.maxThreshold)
            ).apply(instance, DensityThresholdPlacement::new));

    /** Seeds inline (unregistered) noise parameters, which vanilla's router does not support. */
    private static final ResourceLocation INLINE_NOISE_RANDOM =
            ResourceLocation.fromNamespaceAndPath("yetaml", "inline_density_noise");

    private final DensityFunction densityFunction;
    private final double minThreshold;
    private final double maxThreshold;

    /** Distinct dimensions remembered at once; older wirings are dropped beyond this. */
    private static final int MAX_CACHED_STATES = 8;

    /**
     * The density function wired per {@link RandomState} (one per dimension). Features are placed
     * on several worldgen threads at once, possibly for different dimensions, so reads scan an
     * immutable array without locking; only a miss locks, wires once and publishes a new array.
     */
    private volatile Wired[] wired = new Wired[0];

    private record Wired(RandomState randomState, DensityFunction function) {}

    public DensityThresholdPlacement(DensityFunction densityFunction, double minThreshold, double maxThreshold) {
        this.densityFunction = densityFunction;
        this.minThreshold = minThreshold;
        this.maxThreshold = maxThreshold;
    }

    @Override
    public @NotNull Stream<BlockPos> getPositions(@NotNull PlacementContext ctx, @NotNull RandomSource random, BlockPos pos) {
        RandomState randomState = ctx.getLevel().getLevel().getChunkSource().randomState();
        double value = this.wiredFor(ctx, randomState)
                .compute(new DensityFunction.SinglePointContext(pos.getX(), pos.getY(), pos.getZ()));
        return value >= this.minThreshold && value <= this.maxThreshold ? Stream.of(pos) : Stream.empty();
    }

    private DensityFunction wiredFor(PlacementContext ctx, RandomState randomState) {
        for (Wired entry : this.wired) {
            if (entry.randomState() == randomState) return entry.function();
        }
        synchronized (this) {
            Wired[] entries = this.wired;
            for (Wired entry : entries) {
                if (entry.randomState() == randomState) return entry.function();
            }
            boolean legacy = ctx.generator() instanceof NoiseBasedChunkGenerator noiseGenerator
                    && noiseGenerator.generatorSettings().value().useLegacyRandomSource();
            Wired created = new Wired(randomState,
                    wire(this.densityFunction, randomState, legacy, ctx.getLevel().getSeed()));
            int keep = Math.min(entries.length, MAX_CACHED_STATES - 1);
            Wired[] next = Arrays.copyOfRange(entries, entries.length - keep, entries.length + 1);
            next[keep] = created;
            this.wired = next;
            return created.function();
        }
    }

    /** {@link #wire(DensityFunction, RandomState, boolean, long)} for non-legacy noise settings. */
    public static DensityFunction wire(DensityFunction function, RandomState randomState) {
        return wire(function, randomState, false, 0L);
    }

    /**
     * Returns a copy of {@code function} whose noise nodes sample seeded noise from {@code randomState},
     * the way {@link RandomState}'s own wiring does. {@code legacyRandomSource} and {@code levelSeed}
     * reproduce vanilla's special cases for noise settings with {@code legacy_random_source}.
     */
    public static DensityFunction wire(DensityFunction function, RandomState randomState,
                                       boolean legacyRandomSource, long levelSeed) {
        return function.mapAll(new DensityFunction.Visitor() {
            @Override
            public DensityFunction apply(DensityFunction densityFunction) {
                return densityFunction;
            }

            @Override
            public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder noiseHolder) {
                Holder<NormalNoise.NoiseParameters> data = noiseHolder.noiseData();
                if (legacyRandomSource) {
                    // Mirrors RandomState's NoiseWiringHelper (MC 1.21.1).
                    if (data.is(Noises.TEMPERATURE)) {
                        return new DensityFunction.NoiseHolder(data, NormalNoise.createLegacyNetherBiome(
                                new LegacyRandomSource(levelSeed), new NormalNoise.NoiseParameters(-7, 1.0, 1.0)));
                    }
                    if (data.is(Noises.VEGETATION)) {
                        return new DensityFunction.NoiseHolder(data, NormalNoise.createLegacyNetherBiome(
                                new LegacyRandomSource(levelSeed + 1L), new NormalNoise.NoiseParameters(-7, 1.0, 1.0)));
                    }
                    if (data.is(Noises.SHIFT)) {
                        // Zero amplitude: always 0, whatever the random source.
                        return new DensityFunction.NoiseHolder(data, NormalNoise.create(
                                new LegacyRandomSource(levelSeed), new NormalNoise.NoiseParameters(0, 0.0)));
                    }
                }
                NormalNoise noise = data.unwrapKey()
                        .map(randomState::getOrCreateNoise)
                        .orElseGet(() -> NormalNoise.create(
                                randomState.getOrCreateRandomFactory(INLINE_NOISE_RANDOM)
                                        .fromHashOf(String.valueOf(data.value().hashCode())),
                                data.value()));
                return new DensityFunction.NoiseHolder(data, noise);
            }
        });
    }

    @Override
    public @NotNull PlacementModifierType<?> type() {
        return ApiPlacementModifiers.DENSITY_THRESHOLD.get();
    }
}
