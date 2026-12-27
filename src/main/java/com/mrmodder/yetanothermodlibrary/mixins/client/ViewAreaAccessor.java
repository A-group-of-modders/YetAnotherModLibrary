package com.mrmodder.yetanothermodlibrary.mixins.client;

import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ViewArea.class)
public interface ViewAreaAccessor {
    @Nullable
    @Invoker("getRenderSectionAt")
    SectionRenderDispatcher.RenderSection yetaml$getRenderSectionAt(BlockPos pos);
}
