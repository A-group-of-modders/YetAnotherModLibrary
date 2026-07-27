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
            String MOD_ID,
            String packLocation,
            PackType packType,
            String packNameDisplay,
            PackSource packSource,
            boolean alwaysActive,
            Pack.Position packPosition) {
        if (condition) {
            event.addPackFinders(ResourceLocation.fromNamespaceAndPath(MOD_ID, packLocation), packType, Component.nullToEmpty(packNameDisplay), packSource, alwaysActive, packPosition);
        }
    }

    public static void addPackFinderIfModLoaded(
            AddPackFindersEvent event,
            String conditionalModId,
            String MOD_ID,
            String packLocation,
            PackType packType,
            String packNameDisplay,
            PackSource packSource,
            boolean alwaysActive,
            Pack.Position packPosition) {
        if (ModList.get().isLoaded(conditionalModId)) {
            event.addPackFinders(ResourceLocation.fromNamespaceAndPath(MOD_ID, packLocation), packType, Component.nullToEmpty(packNameDisplay), packSource, alwaysActive, packPosition);
        }
    }

    public static void addDevPackFinder(
            AddPackFindersEvent event,
            String MOD_ID,
            String packLocation,
            PackType packType,
            String packNameDisplay,
            PackSource packSource,
            boolean alwaysActive,
            Pack.Position packPosition) {
        if (!FMLEnvironment.production) {
            event.addPackFinders(ResourceLocation.fromNamespaceAndPath(MOD_ID, packLocation), packType, Component.nullToEmpty(packNameDisplay), packSource, alwaysActive, packPosition);
            LOGGER.debug("Loaded dev datapack: {}", packNameDisplay);
        }
    }
}