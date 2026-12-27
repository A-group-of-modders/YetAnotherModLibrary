package com.mrmodder.yetanothermodlibrary.mixins.veil;

import com.mrmodder.yetanothermodlibrary.client.light.ShadowPass;
import com.mrmodder.yetanothermodlibrary.client.light.ShadowSections;
import foundry.veil.impl.client.render.perspective.LevelPerspectiveCamera;
import foundry.veil.impl.client.render.perspective.VeilSectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Uses {@link ShadowSections} for shadow maps. Everything else that Veil draws from another place still uses Veil's search. */
@Mixin(value = VeilSectionOcclusionGraph.class, remap = false)
public abstract class VeilSectionOcclusionGraphMixin {

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void yetaml$findForShadowMap(ViewArea area, boolean smartCull, LevelPerspectiveCamera camera, Frustum view, List<SectionRenderDispatcher.RenderSection> sections, CallbackInfo ci) {
        if (ShadowPass.isActive()) {
            ShadowSections.find(area, camera.getPosition(), view, sections);
            ci.cancel();
        }
    }
}
