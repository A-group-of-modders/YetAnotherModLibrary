package com.mrmodder.yetanothermodlibrary.api.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mrmodder.yetanothermodlibrary.Yetanothermodlibrary;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Where the item in a player's main hand was, the last time it was drawn. Works in first and third person, and includes the
 * swing, the use animation and the display settings of the item's model.
 * <p>
 * Check what the player is holding before you use it. An empty hand or a hidden player isn't drawn, so the old pose stays.
 *
 * @param item     what was drawn. For a moment after switching items, that's still the old one
 * @param camera   where the camera was. The matrices start from here, because floats aren't precise enough far from 0, 0
 * @param model    the item's real transform
 * @param onScreen the same, but moved to where the item seems to be. The first person hand has its own field of view, so
 *                 anything in the world that should line up with it needs this one. In third person they're the same
 */
@EventBusSubscriber(modid = Yetanothermodlibrary.MOD_ID, value = Dist.CLIENT)
public record HeldItemPose(Item item, Vec3 camera, Matrix4fc model, Matrix4fc onScreen, boolean firstPerson) {
    private static final Map<UUID, HeldItemPose> MAIN_HANDS = new HashMap<>();
    private static final Matrix4f SCREEN_TO_LEVEL = new Matrix4f();

    /** @return null if this player's main hand item hasn't been drawn yet */
    @Nullable
    public static HeldItemPose get(Player player) {
        RenderSystem.assertOnRenderThread();
        return MAIN_HANDS.get(player.getUUID());
    }

    /**
     * Where a point of the item is in the world, in the units of its model: 0 to 16, so (8, 8, 8) is the middle. In first
     * person it's where the point seems to be.
     */
    public Vector3d point(double x, double y, double z) {
        Vector3f point = this.onScreen.transformPosition(new Vector3f((float) x, (float) y, (float) z).div(16).sub(0.5F, 0.5F, 0.5F));
        return new Vector3d(this.camera.x + point.x, this.camera.y + point.y, this.camera.z + point.z);
    }

    /** Turns the directions of the item's model into directions in the world. */
    public Quaternionf rotation() {
        // Not from onScreen, because the other field of view stretches that one
        return this.model.getUnnormalizedRotation(new Quaternionf());
    }

    /** For ItemInHandRendererMixin. */
    @ApiStatus.Internal
    public static void set(Player player, Item item, Matrix4f model, boolean firstPerson) {
        Matrix4f onScreen = model;
        if (firstPerson) {
            onScreen = new Matrix4f(SCREEN_TO_LEVEL)
                    .mul(RenderSystem.getProjectionMatrix())
                    .mul(RenderSystem.getModelViewMatrix())
                    .mul(model);
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        MAIN_HANDS.put(player.getUUID(), new HeldItemPose(item, camera, model, onScreen, firstPerson));
    }

    // The hand is drawn right after this, and by then the level's projection is gone
    @SubscribeEvent
    private static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            SCREEN_TO_LEVEL.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix()).invert();
        }
    }
}
