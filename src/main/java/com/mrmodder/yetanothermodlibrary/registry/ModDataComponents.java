package com.mrmodder.yetanothermodlibrary.registry;

import com.mojang.serialization.Codec;
import com.mrmodder.yetanothermodlibrary.Yetanothermodlibrary;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Yetanothermodlibrary.MOD_ID);

    //Whether a flashlight is on. Saved with the item, and sent to everyone who can see it
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ON =
            DATA_COMPONENTS.registerComponentType("on", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));
}
