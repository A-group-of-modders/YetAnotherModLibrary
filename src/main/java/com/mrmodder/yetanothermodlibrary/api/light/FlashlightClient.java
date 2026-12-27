package com.mrmodder.yetanothermodlibrary.api.light;

import com.mrmodder.yetanothermodlibrary.Yetanothermodlibrary;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

//Everything a FlashlightItem needs on the client. The flashlights belong to other mods, so nothing in here names one
@EventBusSubscriber(modid = Yetanothermodlibrary.MOD_ID, value = Dist.CLIENT)
public final class FlashlightClient {

    private FlashlightClient() {}

    //For "yetaml:on" in item models. Generic properties work for every item, so this covers all the flashlights at once
    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.registerGeneric(
                ResourceLocation.fromNamespaceAndPath(Yetanothermodlibrary.MOD_ID, "on"),
                (stack, level, entity, seed) -> FlashlightItem.isOn(stack) ? 1 : 0));
    }

    //Players are new after a respawn or a portal, and LightManager forgets the old ones by itself
    @SubscribeEvent
    static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof AbstractClientPlayer player) {
            FlashlightBeam beam = new FlashlightBeam(player);
            //An owner only has one set of lights. If that was the player, a mod that tracks players too would replace this one
            LightManager.track(beam, player, beam);
        }
    }
}
