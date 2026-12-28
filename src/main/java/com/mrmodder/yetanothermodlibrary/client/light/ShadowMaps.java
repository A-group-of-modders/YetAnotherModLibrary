package com.mrmodder.yetanothermodlibrary.client.light;

import com.mojang.blaze3d.systems.RenderSystem;
import foundry.veil.Veil;
import foundry.veil.api.client.render.CullFrustum;
import foundry.veil.api.client.render.VeilLevelPerspectiveRenderer;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.framebuffer.AdvancedFbo;
import foundry.veil.api.client.render.framebuffer.FramebufferAttachmentDefinition;
import foundry.veil.api.client.render.framebuffer.FramebufferStack;
import foundry.veil.api.client.render.shader.program.ShaderProgram;
import foundry.veil.forge.event.ForgeVeilDynamicBuffersChangedEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.Arrays;
import java.util.List;

import static org.lwjgl.opengl.GL11C.GL_DEPTH_COMPONENT;
import static org.lwjgl.opengl.GL11C.GL_FLOAT;
import static org.lwjgl.opengl.GL11C.GL_NEAREST;
import static org.lwjgl.opengl.GL11C.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11C.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11C.glBindTexture;
import static org.lwjgl.opengl.GL11C.glGenTextures;
import static org.lwjgl.opengl.GL11C.glTexParameteri;
import static org.lwjgl.opengl.GL12C.glCopyTexSubImage3D;
import static org.lwjgl.opengl.GL12C.glTexImage3D;
import static org.lwjgl.opengl.GL30C.GL_TEXTURE_2D_ARRAY;

// Draws the world the way a light sees it, so the light can stop at the first thing in its way
final class ShadowMaps {
    // Width and height of a map in pixels. Higher is sharper but slower
    private static final int SIZE = 1024;
    // A point light splits its map into 3 by 2 views
    private static final int SIDE_WIDTH = SIZE / 3;
    private static final int SIDE_HEIGHT = SIZE / 2;
    // Mobs and chests are left out when a block that far away would be fewer pixels wide than this
    private static final float FEWEST_PIXELS = 4.0F;
    // The texture for the maps gets room for this many more at a time, because every change needs a new one
    private static final int STEP = 4;
    // How many frames it can be too big before it gets smaller. Lamps can blink
    private static final int PATIENCE = 600;

    // These two are in light/shadow_maps.glsl as well, like the name. Keep them the same
    private static final float NEAR = 0.03F;
    private static final float MARGIN = 1.03F; // Maps are a bit wider than the light
    private static final String SAMPLER = "YetamlShadowMaps";

    private static final List<ResourceLocation> SHADERS = List.of(
            ResourceLocation.fromNamespaceAndPath("veil", "light/spot"),
            ResourceLocation.fromNamespaceAndPath("veil", "light/area"),
            ResourceLocation.fromNamespaceAndPath("veil", "light/point"),
            ResourceLocation.fromNamespaceAndPath("veil", "light/inscattering/spot"), // The beams
            ResourceLocation.fromNamespaceAndPath("veil", "light/inscattering/area"),
            ResourceLocation.fromNamespaceAndPath("veil", "light/inscattering/point"));

    // Every light with a map has a layer of this texture. 0 means that there's no texture
    private static int maps;
    private static int layers;
    private static int tooBigFor;
    // The world gets drawn onto one of these, then its depth gets copied into the maps
    @Nullable private static AdvancedFbo canvas;
    @Nullable private static AdvancedFbo sideCanvas;

    // The view that's being drawn, and where in the maps it goes
    @Nullable private static AdvancedFbo drawing;
    private static int drawingX;
    private static int drawingY;
    private static int drawingLayer;

    private ShadowMaps() {}

    // owner is whatever shows the light
    record Lamp(ShadowLight light, Object owner) {}

    // Has to run every frame, before the world is drawn. Lamps at the start of the list are the first to get a map. The rest
    // use block shadows
    static void update(List<Lamp> lamps, DeltaTracker deltaTracker) {
        ProfilerFiller profiler = Minecraft.getInstance().getProfiler();
        profiler.push("yetaml_shadow_maps");
        ShadowBudget.start();
        // One more than allowed, for the view that ShadowBudget only measures. Veil can't draw its lights with Iris installed,
        // so maps would be wasted there
        makeRoom(Veil.IRIS ? 0 : Math.min(lamps.size(), ShadowBudget.allowed() + 1));
        int map = 0;
        int drawn = 0;
        for (Lamp lamp : lamps) {
            ShadowLight light = lamp.light();
            List<Quaternionfc> views = light.views();
            List<Quaternionfc> onScreen = map == layers ? List.of() : views.stream().filter(view -> isOnScreen(light, view)).toList();
            if (onScreen.isEmpty()) {
                light.setShadowMap(ShadowLight.NO_MAP);
                continue;
            }
            // All of its views count, even the ones that aren't on the screen. Otherwise a light could lose its map just
            // because the player looks around
            if (!ShadowBudget.take(views.size())) {
                light.setShadowMap(ShadowLight.NO_MAP);
                if (drawn == 0 && ShadowBudget.wantsSample()) {
                    draw(lamp, onScreen.getFirst(), map, 0, deltaTracker);
                    drawn++;
                }
                continue;
            }
            for (Quaternionfc view : onScreen) {
                draw(lamp, view, map, views.indexOf(view), deltaTracker);
                drawn++;
            }
            light.setShadowMap(map++);
        }
        ShadowBudget.end(drawn);
        giveToShaders();
        profiler.pop();
    }

    // Whether the player can see anything this view covers. If not, nobody would notice that its map is missing
    private static boolean isOnScreen(ShadowLight light, Quaternionfc view) {
        CullFrustum screen = VeilRenderSystem.getCullingFrustum();
        if (screen == null) {
            return false;
        }
        Vector3f lens = light.getPosition().sub(screen.getPosition(), new Vector3d()).get(new Vector3f());
        Matrix4f covered = projection(light).mul(start(light)).rotate(camera(view)).translate(lens.negate());
        Matrix4fc seen = screen.getModelViewProjectionMatrix();
        return !isBeside(covered, seen) && !isBeside(seen, covered);
    }

    // Whether all of the second view is past the same edge of the first one
    private static boolean isBeside(Matrix4fc first, Matrix4fc second) {
        Vector3f[] corners = new Vector3f[8];
        Arrays.setAll(corners, corner -> second.frustumCorner(corner, new Vector3f()));
        for (int edge = 0; edge < 6; edge++) {
            Vector4f plane = first.frustumPlane(edge, new Vector4f());
            // The game only knows what was on the screen in the last frame, so this leaves room for turning by 11 degrees
            if (Arrays.stream(corners).allMatch(pos -> plane.dot(pos.x, pos.y, pos.z, 1) < -0.2F * pos.length())) {
                return true;
            }
        }
        return false;
    }

    private static void draw(Lamp lamp, Quaternionfc view, int map, int index, DeltaTracker deltaTracker) {
        if (canvas == null) {
            canvas = create(SIZE, SIZE);
            sideCanvas = create(SIDE_WIDTH, SIDE_HEIGHT);
        }
        ShadowLight light = lamp.light();
        drawing = light.views().size() == 1 ? canvas : sideCanvas;
        drawingX = index % 3 * SIDE_WIDTH;
        drawingY = index / 3 * SIDE_HEIGHT;
        drawingLayer = map;
        Vector2f size = light.viewSize();
        // A panel also shines from its corners
        float reach = light.reach() + light.behind() * size.length();
        // Where a block is FEWEST_PIXELS wide
        float blockRange = drawing.getWidth() / (Math.max(size.x, size.y) * MARGIN * 2.0F * FEWEST_PIXELS);
        double viewScale = Entity.getViewScale();
        ShadowPass.start(lamp.owner(), reach, blockRange,
                ShadowSections.entrance(light.getPosition(), view.transformInverse(new Vector3f(0, 0, 1)), light.reach()));
        try {
            VeilLevelPerspectiveRenderer.render(drawing, start(light), projection(light), light.getPosition(), camera(view),
                    light.reach() / 16.0F, deltaTracker, false);
        } finally {
            ShadowPass.stop();
            Entity.setViewScale(viewScale);
        }
    }

    private static Matrix4f projection(ShadowLight light) {
        Vector2f size = light.viewSize();
        float height = 2.0F * (float) Math.atan(size.y * MARGIN);
        return new Matrix4f().perspective(height, size.x / size.y, light.behind() + NEAR, light.behind() + light.reach());
    }

    // Moves the whole world away instead of moving the camera back. That way the game still looks for chunks from the light
    // itself, and not from inside the wall behind it
    private static Matrix4f start(ShadowLight light) { return new Matrix4f().translation(0, 0, -light.behind()); }

    // A light's orientation turns the world so the light points at +Z, but a camera has to look at -Z
    private static Quaternionf camera(Quaternionfc view) { return new Quaternionf(0, 1, 0, 0).mul(view); }

    static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (!ShadowPass.isActive()) {
            return;
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
            // Mobs come next. The game shows each one up to 64 blocks away, times its size and this number
            Entity.setViewScale(Math.max(Entity.getViewScale(), ShadowPass.blockRange() / 64.0F));
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            copyToMaps();
        }
    }

    // Copies the light's view while it's being drawn. Blocks, ships and mobs are in it by now, but water and glass come
    // after this, and they would block the light completely. LevelRendererMixin leaves them out, since nobody would see them
    private static void copyToMaps() {
        // Some things are only drawn when the next one needs their place, and banners and shields always come later
        MultiBufferSource.BufferSource waiting = Minecraft.getInstance().renderBuffers().bufferSource();
        waiting.endLastBatch();
        waiting.endBatch(Sheets.bannerSheet());
        waiting.endBatch(Sheets.shieldSheet());

        // Veil can only copy to a whole framebuffer, not to a part of one
        FramebufferStack.push(null);
        drawing.bindRead();
        glBindTexture(GL_TEXTURE_2D_ARRAY, maps);
        glCopyTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, drawingX, drawingY, drawingLayer, 0, 0, drawing.getWidth(), drawing.getHeight());
        FramebufferStack.pop(null);
    }

    // Names always turn to the camera, so they'd cast a readable shadow
    static void onRenderNameTag(RenderNameTagEvent event) {
        if (ShadowPass.isActive()) {
            event.setCanRender(TriState.FALSE);
        }
    }

    // When the first light goes on, Veil switches to shaders that can draw lights, and those don't have any textures yet. That
    // happens after update, but the hand is still drawn in the same frame
    static void onLightsSwitched(ForgeVeilDynamicBuffersChangedEvent event) { giveToShaders(); }

    private static void giveToShaders() {
        for (ResourceLocation id : SHADERS) {
            ShaderProgram shader = VeilRenderSystem.renderer().getShaderManager().getShader(id);
            if (shader == null) {
                continue;
            }
            if (maps != 0) {
                shader.setTexture(SAMPLER, GL_TEXTURE_2D_ARRAY, maps);
            } else {
                // Never leave it empty. Veil mixes up the shader's other textures when one is missing, and that would
                // break the lights of every mod. This one never gets read
                shader.setTexture(SAMPLER, InventoryMenu.BLOCK_ATLAS);
            }
        }
    }

    // Nobody needs all of this in the menu
    static void free() {
        if (maps != 0) {
            resize(0);
        }
        if (canvas != null) {
            canvas.free();
            sideCanvas.free();
            canvas = sideCanvas = drawing = null;
        }
    }

    // Makes sure that the texture is big enough for this many maps. They take 4 MB each, so it also gets smaller again
    private static void makeRoom(int lights) {
        int needed = Math.min(Mth.roundToward(lights, STEP), VeilRenderSystem.maxArrayTextureLayers());
        tooBigFor = needed < layers / 2 ? tooBigFor + 1 : 0;
        if (needed > layers || tooBigFor > PATIENCE) {
            resize(needed);
        }
    }

    private static void resize(int newLayers) {
        if (maps != 0) {
            RenderSystem.deleteTexture(maps);
            maps = 0;
        }
        layers = newLayers;
        tooBigFor = 0;
        if (layers > 0) {
            maps = glGenTextures();
            glBindTexture(GL_TEXTURE_2D_ARRAY, maps);
            glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, GL_DEPTH_COMPONENT, SIZE, SIZE, layers, 0, GL_DEPTH_COMPONENT, GL_FLOAT, 0L);
        }
    }

    private static AdvancedFbo create(int width, int height) {
        // Only the depth gets used, but Veil doesn't allow a framebuffer without a color texture
        return AdvancedFbo.withSize(width, height)
                .setFormat(FramebufferAttachmentDefinition.Format.R8)
                .addColorTextureBuffer()
                .setDepthTextureBuffer()
                .setDebugLabel("Shadow map")
                .build(true);
    }
}
