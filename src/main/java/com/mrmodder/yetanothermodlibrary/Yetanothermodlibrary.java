package com.mrmodder.yetanothermodlibrary;

import com.mrmodder.yetanothermodlibrary.api.PackFinderHelper;
import com.mrmodder.yetanothermodlibrary.api.json.JsonConfigDefiner;
import com.mrmodder.yetanothermodlibrary.command.ConditionallyPlaceFeatureCommand;
import com.mrmodder.yetanothermodlibrary.compat.create.SpotlightMovement;
import com.mrmodder.yetanothermodlibrary.config.JsonConfigStorage;
import com.mrmodder.yetanothermodlibrary.registry.ApiPlacementModifiers;
import com.mrmodder.yetanothermodlibrary.registry.ModBlockEntities;
import com.mrmodder.yetanothermodlibrary.registry.ModDataComponents;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforgespi.language.MavenVersionAdapter;
import org.apache.maven.artifact.versioning.VersionRange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(Yetanothermodlibrary.MOD_ID)
@EventBusSubscriber()
public class Yetanothermodlibrary {
    public static final String MOD_ID = "yetaml";
    public static final Logger LOGGER = LoggerFactory.getLogger(Yetanothermodlibrary.class);
    // SpotlightMovement uses parts of Create that can change in an update
    private static final VersionRange CREATE_VERSIONS = MavenVersionAdapter.createFromVersionSpec("[6.0.7,6.1.0)");

    public Yetanothermodlibrary(IEventBus modEventBus) {
        new JsonConfigDefiner()
                .forMod(MOD_ID)
                    .newVariable("test_gradient_lower", () -> JsonConfigStorage.testGradientLower)
                    .newVariable("test_gradient_upper", () -> JsonConfigStorage.testGradientUpper)
                            .build();
        ApiPlacementModifiers.PLACEMENT_MODIFIERS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        if (!FMLEnvironment.production)
            NeoForge.EVENT_BUS.addListener(ConditionallyPlaceFeatureCommand::onRegisterCommands);
        }

        @SubscribeEvent
        public static void onCommonSetup(FMLCommonSetupEvent event)
        {
            // Create is optional, and SpotlightMovement can't load without it
            ModList.get().getModContainerById("create").map(create -> create.getModInfo().getVersion()).ifPresent(version -> {
                if (CREATE_VERSIONS.containsVersion(version)) {
                    SpotlightMovement.register();
                } else {
                    LOGGER.warn("Lamps won't shine on contraptions, because that needs Create {} and this is {}", CREATE_VERSIONS, version);
                }
            });
        }

        @SubscribeEvent
        public static void onAddPackFinders(AddPackFindersEvent event)
        {
            PackFinderHelper.addDevPackFinder(event, MOD_ID, "dev", PackType.SERVER_DATA, "Y.A.M.L dev datapack", PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }
