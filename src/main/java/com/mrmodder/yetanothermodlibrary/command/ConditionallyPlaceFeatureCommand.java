package com.mrmodder.yetanothermodlibrary.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public class ConditionallyPlaceFeatureCommand {

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("conditionallyplace")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("id", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            CommandSourceStack source = ctx.getSource();
                            ServerLevel level = source.getLevel();
                            ResourceLocation id = ResourceLocation.parse(StringArgumentType.getString(ctx, "id"));
                            ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, id);

                            Holder<PlacedFeature> holder = level.registryAccess()
                                    .registryOrThrow(Registries.PLACED_FEATURE)
                                    .getHolder(key)
                                    .orElseThrow(() -> new IllegalArgumentException("Unknown placed feature: " + id));

                            BlockPos pos = BlockPos.containing(source.getPosition());
                            boolean placed = holder.value().place(level,
                                    level.getChunkSource().getGenerator(), level.getRandom(), pos);

                            source.sendSuccess(() -> Component.literal((placed ? "placed" : "rejected") + " at " + pos), false);
                            return placed ? 1 : 0;
                        })));
    }
}