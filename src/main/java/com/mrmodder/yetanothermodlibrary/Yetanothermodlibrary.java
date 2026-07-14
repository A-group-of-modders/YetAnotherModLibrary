package com.mrmodder.yetanothermodlibrary;

import com.mrmodder.yetanothermodlibrary.api.PackFinderHelper;
import com.mrmodder.yetanothermodlibrary.command.ConditionallyPlaceFeatureCommand;
import com.mrmodder.yetanothermodlibrary.registry.ApiPlacementModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(Yetanothermodlibrary.MOD_ID)
@EventBusSubscriber(modid = Yetanothermodlibrary.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public class Yetanothermodlibrary {
    public static final String MOD_ID = "yetaml";
    private static final Logger LOGGER = LoggerFactory.getLogger(Yetanothermodlibrary.class);
    public Yetanothermodlibrary(IEventBus modEventBus) {
        ApiPlacementModifiers.PLACEMENT_MODIFIERS.register(modEventBus);
        if (!FMLEnvironment.production)
            NeoForge.EVENT_BUS.addListener(ConditionallyPlaceFeatureCommand::onRegisterCommands);
        }

        @SubscribeEvent
        public static void onAddPackFinders(AddPackFindersEvent event)
        {
            PackFinderHelper.addDevPackFinder(event, ResourceLocation.fromNamespaceAndPath(MOD_ID, "dev"), PackType.SERVER_DATA, Component.nullToEmpty("Y.A.M.L dev datapack"), PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }
