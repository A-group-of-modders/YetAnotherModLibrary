package com.mrmodder.yetanothermodlibrary.worldgen.placement;

import com.mrmodder.yetanothermodlibrary.registry.ApiPlacementModifiers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import org.jetbrains.annotations.NotNull;

import java.util.stream.Stream;

public class DensityThresholdPlacement extends PlacementModifier {

    public static final MapCodec<DensityThresholdPlacement> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("density_function")
                            .forGetter(p -> p.densityFunction),
                    Codec.DOUBLE.fieldOf("min_threshold").forGetter(p -> p.minThreshold),
                    Codec.DOUBLE.fieldOf("max_threshold").forGetter(p -> p.maxThreshold)
            ).apply(instance, DensityThresholdPlacement::new));

    private final DensityFunction densityFunction;
    private final double minThreshold;
    private final double maxThreshold;

    public DensityThresholdPlacement(DensityFunction densityFunction, double minThreshold, double maxThreshold) {
        this.densityFunction = densityFunction;
        this.minThreshold = minThreshold;
        this.maxThreshold = maxThreshold;
    }

    @Override
    public @NotNull Stream<BlockPos> getPositions(@NotNull PlacementContext ctx, @NotNull RandomSource random, BlockPos pos) {
        double value = densityFunction.compute(
                new DensityFunction.SinglePointContext(pos.getX(), pos.getY(), pos.getZ()));
        boolean pass = value >= minThreshold && value <= maxThreshold;
        System.out.println("[density_threshold] pos=" + pos + " value=" + value + " pass=" + pass);
        return pass ? Stream.of(pos) : Stream.empty();
    }

    @Override
    public @NotNull PlacementModifierType<?> type() {
        return ApiPlacementModifiers.DENSITY_THRESHOLD.get();
    }
}