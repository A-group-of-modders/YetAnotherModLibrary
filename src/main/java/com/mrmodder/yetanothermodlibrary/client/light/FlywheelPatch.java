package com.mrmodder.yetanothermodlibrary.client.light;

import com.mrmodder.yetanothermodlibrary.Yetanothermodlibrary;
import foundry.veil.Veil;
import foundry.veil.impl.client.render.dynamicbuffer.DynamicBufferManager;
import foundry.veil.impl.client.render.dynamicbuffer.DynamicBufferShard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderStateShard;

/**
 * Lets Veil's lights shine on what Flywheel draws, like the moving parts of Create.
 * <p>
 * Veil adds its lights at the end. By then it only knows the color of each pixel and which way it faces, and it keeps those in
 * two extra textures. It changes Minecraft's and Sodium's shaders to fill them in, but not Flywheel's. So the lights saw the
 * color and direction of whatever was behind a moving part.
 */
public final class FlywheelPatch {
    /** Those two textures. Veil only uses them while Minecraft draws something. */
    public static final RenderStateShard TEXTURES = new DynamicBufferShard(DynamicBufferManager.MAIN_WRAPPER,
            () -> Minecraft.getInstance().getMainRenderTarget());
    /** The same for see-through parts with fabulous graphics, because the game keeps those apart then */
    public static final RenderStateShard FABULOUS_TEXTURES = new DynamicBufferShard("item_entity",
            () -> Minecraft.getInstance().levelRenderer.getItemEntityTarget());

    private static final String OUTPUTS = """
            layout(location = 1) out vec4 VeilDynamicAlbedo;
            layout(location = 2) out vec4 VeilDynamicNormal;
            """;

    // flywheel:internal/common.frag draws everything
    private static final String OUTPUT = "out vec4 _flw_outputColor;";
    private static final String RESULT = "_flw_outputColor = color;";
    private static final String ADDED = """

            #ifdef _FLW_CRUMBLING
                // Gets multiplied with what's there and doubled, so 0.5 changes nothing
                VeilDynamicAlbedo = vec4(flw_fragColor.rgb, 1.0);
                VeilDynamicNormal = vec4(0.5);
            #else
                // With its darker sides, because Veil has those on blocks too
                VeilDynamicAlbedo = vec4(flw_fragColor.rgb * diffuseFactor, flw_fragColor.a);
                VeilDynamicNormal = vec4(mat3(flw_view) * flw_vertexNormal, 1.0);
                if (flw_material.transparency == FLW_MAT_TRANSPARENCY_ADDITIVE
                        || flw_material.transparency == FLW_MAT_TRANSPARENCY_LIGHTNING
                        || flw_material.transparency == FLW_MAT_TRANSPARENCY_GLINT) {
                    // These get added to what's there, so 0 changes nothing
                    VeilDynamicAlbedo = VeilDynamicNormal = vec4(0.0);
                }
            #endif
            """;

    // See-through parts get mixed somewhere else first, with the light already on them. Veil needs their color without it,
    // so this keeps how bright it is next to the depth. Red and green are always close, and there's only space for two.
    private static final String DEPTH_OUTPUT = "out vec2 _flw_depthRange_out;";
    private static final String DEPTH_RESULT = "_flw_depthRange_out = vec2(-linearDepth + 1e-5, linearDepth + 1e-2);";
    private static final String DEPTH_WITH_LIGHT = "_flw_depthRange_out = vec4(-linearDepth + 1e-5, linearDepth + 1e-2, lightColor.gb);";

    // flywheel:internal/oit_composite.frag adds the mix to the picture
    private static final String MIX_OUTPUT = "out vec4 frag;";
    private static final String MIX_RESULT = "frag = vec4(texel.rgb / texel.a, 1. - total_transmittance);";
    private static final String MIX_START = "void main() {";
    private static final String MIX_FUNCTIONS = """
            vec3 veilPlace(ivec2 pixel) {
                vec2 aside = ((vec2(pixel) + 0.5) / flw_viewportSize * 2.0 - 1.0) / vec2(_flw_cullData.P00, _flw_cullData.P11);
                return vec3(aside, -1.0) * -texelFetch(_flw_depthRange, pixel, 0).r;
            }

            // At an edge, the pixel on one side belongs to something else. That one is farther away.
            vec3 veilStep(ivec2 side) {
                vec3 here = veilPlace(ivec2(gl_FragCoord.xy));
                vec3 next = veilPlace(ivec2(gl_FragCoord.xy) + side) - here;
                vec3 last = here - veilPlace(ivec2(gl_FragCoord.xy) - side);
                return abs(next.z) < abs(last.z) ? next : last;
            }

            """;
    private static final String MIX_ADDED = """

                vec3 light = texelFetch(_flw_depthRange, ivec2(gl_FragCoord.xy), 0).bba;
                VeilDynamicAlbedo = vec4(frag.rgb / max(light, 0.01), frag.a);
                // Nothing says which way it faces, but that shows in how the distance changes
                VeilDynamicNormal = vec4(normalize(cross(veilStep(ivec2(1, 0)), veilStep(ivec2(0, 1)))), 1.0);
            """;

    private FlywheelPatch() {}

    /** Gets every file that Flywheel puts into its shaders, and changes the two that have something to do with this. */
    public static String apply(String source) {
        if (Veil.IRIS) {
            return source; // Veil can't draw its lights then
        }
        if (source.contains(OUTPUT)) {
            return replace(source, OUTPUT, "layout(location = 0) " + OUTPUT + "\n" + OUTPUTS, RESULT, RESULT + ADDED,
                    DEPTH_OUTPUT, DEPTH_OUTPUT.replace("vec2", "vec4"), DEPTH_RESULT, DEPTH_WITH_LIGHT);
        }
        if (source.contains(MIX_OUTPUT)) {
            return replace(source, MIX_OUTPUT, "layout(location = 0) " + MIX_OUTPUT + "\n" + OUTPUTS, MIX_RESULT, MIX_RESULT + MIX_ADDED,
                    MIX_START, MIX_FUNCTIONS + MIX_START);
        }
        return source;
    }

    private static String replace(String source, String... changes) {
        String result = source;
        for (int i = 0; i < changes.length; i += 2) {
            if (!result.contains(changes[i])) {
                Yetanothermodlibrary.LOGGER.warn("Veil's lights won't look right on Create's moving parts, because Flywheel's shaders have changed");
                return source;
            }
            result = result.replace(changes[i], changes[i + 1]);
        }
        return result;
    }
}
