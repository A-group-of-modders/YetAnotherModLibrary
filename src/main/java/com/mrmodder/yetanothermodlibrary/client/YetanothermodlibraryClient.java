package com.mrmodder.yetanothermodlibrary.client;

import com.mrmodder.yetanothermodlibrary.Yetanothermodlibrary;
import com.mrmodder.yetanothermodlibrary.api.light.LightManager;
import com.mrmodder.yetanothermodlibrary.client.light.ClientLights;
import com.mrmodder.yetanothermodlibrary.config.ClientConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Yetanothermodlibrary.MOD_ID, dist = Dist.CLIENT)
public class YetanothermodlibraryClient {
    public YetanothermodlibraryClient(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        if (LightManager.isAvailable()) {
            ClientLights.register(modEventBus);
        } else {
            Yetanothermodlibrary.LOGGER.info("There won't be any lights, because they need Veil {} or newer", LightManager.VEIL_VERSION);
        }
    }
}
