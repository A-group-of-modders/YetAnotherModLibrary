package com.mrmodder.yetanothermodlibrary.client.light;

import com.mrmodder.yetanothermodlibrary.Yetanothermodlibrary;
import foundry.veil.api.client.render.shader.processor.ShaderPreProcessor;
import foundry.veil.forge.event.ForgeVeilAddShaderProcessorsEvent;
import io.github.ocelot.glslprocessor.api.GlslInjectionPoint;
import io.github.ocelot.glslprocessor.api.node.GlslTree;
import io.github.ocelot.glslprocessor.api.node.function.GlslFunctionNode;
import net.minecraft.resources.ResourceLocation;

// Adds our light/area.glsl and light/point.glsl to Veil's shaders with the same names as they load.
// Lights without a shadow map still run Veil's own code
final class ShadowMapPatch implements ShaderPreProcessor {
    // Veil's spot and area lights share a file, and so do ours
    private static final ResourceLocation AREA = ResourceLocation.fromNamespaceAndPath("veil", "light/area");
    private static final ResourceLocation POINT = ResourceLocation.fromNamespaceAndPath("veil", "light/point");

    static void register(ForgeVeilAddShaderProcessorsEvent event) {
        event.addPreprocessor(new ShadowMapPatch(), false);
    }

    @Override
    public void modify(Context ctx, GlslTree tree) {
        if (!(ctx instanceof VeilContext) || !ctx.isFragment() || !(AREA.equals(ctx.name()) || POINT.equals(ctx.name()))) {
            return;
        }

        // The beams are compiled from the same files with INSCATTERING set. Each version has one function that needs
        // replacing
        String name = ctx.macros().containsKey("INSCATTERING") ? "ray" : "voxelshadowVisibility";
        try {
            GlslFunctionNode original = tree.functions()
                    .filter(function -> function.getName().equals(name) && function.getBody() != null)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("It doesn't have a " + name + " function anymore"));
            GlslTree ours = ctx.shaderImporter().loadImport(ctx,
                    ResourceLocation.fromNamespaceAndPath(Yetanothermodlibrary.MOD_ID, ctx.name().getPath()), true);

            // Every mod's lights use this shader, so don't touch it until everything above has worked
            original.setName("veil_" + name);
            tree.getBody().addAll(GlslInjectionPoint.BEFORE_MAIN, ours.getBody());
        } catch (Exception e) {
            Yetanothermodlibrary.LOGGER.error("Couldn't add shadow maps to {}, its lights will use block shadows instead", ctx.name(), e);
        }
    }
}
