package com.mrmodder.yetanothermodlibrary.api.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber
public class YetamlWorldHelper {
private static long currentWorldSeed;
    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event)
    {
        LevelAccessor accessor = event.getLevel();
        if (!accessor.isClientSide() && accessor instanceof ServerLevel serverLevel)
        {
            if (serverLevel.dimension() == Level.OVERWORLD)
            {
                currentWorldSeed = serverLevel.getSeed();
            }
        }
    }

    public static long getCurrentWorldSeed() {
        return currentWorldSeed;
    }
}
