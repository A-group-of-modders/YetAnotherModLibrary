package com.mrmodder.yetanothermodlibrary.worldgen.placement;

import com.mrmodder.yetanothermodlibrary.registry.ApiPlacementModifiers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

import java.util.stream.Stream;

/**
 * Keeps a candidate position only if a named density function, sampled at that
 * position, falls within [minThreshold, maxThreshold]. Lets datapacks bias or
 * band feature placement off any density function in the registry instead of
 * pure per-attempt rarity.
 */
public record DensityThresholdPlacement(
        Holder<DensityFunction> densityFunction,
        double minThreshold,
        double maxThreshold
) implements PlacementModifier {

    public static final MapCodec<DensityThresholdPlacement> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("density_function")
                            .forGetter(DensityThresholdPlacement::densityFunction),
                    Codec.DOUBLE.fieldOf("min_threshold").forGetter(DensityThresholdPlacement::minThreshold),
                    Codec.DOUBLE.fieldOf("max_threshold").forGetter(DensityThresholdPlacement::maxThreshold)
            ).apply(instance, DensityThresholdPlacement::new));

    @Override
    public Stream<BlockPos> getPositions(PlacementContext ctx, RandomSource random, BlockPos pos) {
        double value = densityFunction.value()
                .compute(new DensityFunction.SinglePointContext(pos.getX(), pos.getY(), pos.getZ()));
        return (value >= minThreshold && value <= maxThreshold) ? Stream.of(pos) : Stream.empty();
    }

    @Override
    public PlacementModifierType<?> type() {
        return ApiPlacementModifiers.DENSITY_THRESHOLD.get();
    }
}
