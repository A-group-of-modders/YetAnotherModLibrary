package com.mrmodder.yetanothermodlibrary.api;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PackFinderHelper {
    public static final Logger LOGGER = LoggerFactory.getLogger(PackFinderHelper.class);
    private PackFinderHelper() {}

    public static void addConditionalPackFinder(
            AddPackFindersEvent event,
            boolean condition,
            ResourceLocation packLocation,
            PackType packType,
            Component packNameDisplay,
            PackSource packSource,
            boolean alwaysActive,
            Pack.Position packPosition) {
        if (condition) {
            event.addPackFinders(packLocation, packType, packNameDisplay, packSource, alwaysActive, packPosition);
        }
    }

    public static void addPackFinderIfModLoaded(
            AddPackFindersEvent event,
            String modId,
            ResourceLocation packLocation,
            PackType packType,
            Component packNameDisplay,
            PackSource packSource,
            boolean alwaysActive,
            Pack.Position packPosition) {
        if (ModList.get().isLoaded(modId)) {
            event.addPackFinders(packLocation, packType, packNameDisplay, packSource, alwaysActive, packPosition);
        }
    }

    public static void addDevPackFinder(
            AddPackFindersEvent event,
            ResourceLocation packLocation,
            PackType packType,
            Component packNameDisplay,
            PackSource packSource,
            boolean alwaysActive,
            Pack.Position packPosition) {
        if (!FMLEnvironment.production) {
            event.addPackFinders(packLocation, packType, packNameDisplay, packSource, alwaysActive, packPosition);
            LOGGER.debug("Loaded dev datapack: {}", packNameDisplay);
        }
    }
}