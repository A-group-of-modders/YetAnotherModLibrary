package com.mrmodder.yetanothermodlibrary.client.light;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mrmodder.yetanothermodlibrary.api.light.LightManager;
import com.mrmodder.yetanothermodlibrary.api.light.LightOutput;
import com.mrmodder.yetanothermodlibrary.api.light.LightPose;
import com.mrmodder.yetanothermodlibrary.api.light.LightSettings;
import com.mrmodder.yetanothermodlibrary.api.light.LightShape;
import com.mrmodder.yetanothermodlibrary.api.light.ShadowMode;
import com.mrmodder.yetanothermodlibrary.config.ClientConfig;
import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.light.data.AreaLightData;
import foundry.veil.api.client.render.light.data.DirectionalLightData;
import foundry.veil.api.client.render.light.data.LightData;
import foundry.veil.api.client.render.light.data.PointLightData;
import foundry.veil.api.client.render.light.data.SpotLightData;
import foundry.veil.api.client.render.light.renderer.LightRenderHandle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Owns all the Veil lights. Everyone else goes through {@link LightManager}, because this only loads on a client that has
 * Veil.
 */
public final class ClientLights {
    // Goes by the object itself, because Minecraft calls two entities equal when they have the same ID
    private static final Map<Object, TrackedOwner> OWNERS = new IdentityHashMap<>();
    private static final Vector3d LENS = new Vector3d();
    // The world of the last frame
    @Nullable private static ClientLevel lastLevel;

    private ClientLights() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ShadowMapPatch::register);
        modEventBus.addListener(ShadowMaps::onLightsSwitched);
        NeoForge.EVENT_BUS.addListener(ClientLights::onFrameStart);
        // Last, so that everything other mods draw at the same time can cast a shadow too
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ShadowMaps::onRenderLevelStage);
        NeoForge.EVENT_BUS.addListener(ShadowMaps::onRenderNameTag);
        NeoForge.EVENT_BUS.addListener(ShadowBudget::onDebugText);
    }

    /** @param holder never blocks the light. That's the owner itself, unless it's something an entity holds */
    public static void track(Object owner, Object holder, Level level, BooleanSupplier isGone, Consumer<LightOutput> source) {
        RenderSystem.assertOnRenderThread();
        untrack(owner);
        OWNERS.put(owner, new TrackedOwner(holder, level, isGone, source));
    }

    public static void untrack(Object owner) {
        TrackedOwner tracked = find(owner);
        if (tracked != null) {
            OWNERS.remove(owner);
            tracked.remove();
        }
    }

    public static void edit(Object owner, UnaryOperator<LightSettings> change) {
        TrackedOwner tracked = find(owner);
        if (tracked != null) {
            tracked.clientEdit = change;
        }
    }

    // In singleplayer the server can end up here too, but on its own thread. It never has any lights
    @Nullable
    private static TrackedOwner find(Object owner) {
        return RenderSystem.isOnRenderThread() ? OWNERS.get(owner) : null;
    }

    // Before anything gets drawn, so that the lights and their shadow maps see the ships in the same place
    private static void onFrameStart(RenderFrameEvent.Pre event) {
        ClientLevel level = Minecraft.getInstance().level;
        // While you leave a world, the game still has it but only draws the screen. A shadow map would draw it anyway, and that
        // crashes Create
        if (level != null && Minecraft.getInstance().getCameraEntity() == null) {
            return;
        }
        DeltaTracker deltaTracker = event.getPartialTick();
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        // Goes through a copy, so that a source can track and untrack things
        for (Map.Entry<Object, TrackedOwner> entry : List.copyOf(OWNERS.entrySet())) {
            TrackedOwner tracked = entry.getValue();
            if (tracked.level != level || tracked.isGone.getAsBoolean()) {
                untrack(entry.getKey());
            } else if (!tracked.removed) {
                tracked.update(partialTick);
            }
        }
        if (level != null) {
            // Not in the first frame of a world. Sable only notices it after this, so drawing it now would crash Sable
            updateShadowMaps(deltaTracker, level == lastLevel && ClientConfig.SHADOW_MAPS.get());
        } else {
            ShadowMaps.free();
        }
        lastLevel = level;
    }

    // Nearest first, because not all of the lights may get a shadow map
    private static void updateShadowMaps(DeltaTracker deltaTracker, boolean allowed) {
        List<ShadowMaps.Lamp> lamps = new ArrayList<>();
        OWNERS.values().forEach(tracked -> {
            for (TrackedLight light : tracked.lights) {
                if (light.handle != null && light.data instanceof ShadowLight data) {
                    if (allowed && light.settings.shadows() == ShadowMode.FULL) {
                        lamps.add(new ShadowMaps.Lamp(data, tracked.holder));
                    } else {
                        data.setShadowMap(ShadowLight.NO_MAP);
                    }
                }
            }
        });
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        lamps.sort(Comparator.comparingDouble(lamp -> lamp.light().getPosition().distanceSquared(camera.x, camera.y, camera.z)));
        ShadowMaps.update(lamps, deltaTracker);
    }

    // Everything that one owner shows
    private static final class TrackedOwner implements LightOutput {
        final Object holder;
        final Level level;
        final BooleanSupplier isGone;
        final Consumer<LightOutput> source;
        final List<TrackedLight> lights = new ArrayList<>();
        UnaryOperator<LightSettings> clientEdit = UnaryOperator.identity();
        float partialTick;
        int shown;
        boolean removed;

        TrackedOwner(Object holder, Level level, BooleanSupplier isGone, Consumer<LightOutput> source) {
            this.holder = holder;
            this.level = level;
            this.isGone = isGone;
            this.source = source;
        }

        void update(float partialTick) {
            this.partialTick = partialTick;
            this.shown = 0;
            this.source.accept(this);
            // Whatever it didn't show this time
            this.lights.subList(this.shown, this.lights.size()).forEach(TrackedLight::hide);
        }

        @Override
        public float partialTick() { return this.partialTick; }

        @Override
        public void show(LightSettings settings, float power, @Nullable LightPose pose) {
            if (this.removed) {
                return;
            }
            if (this.shown == this.lights.size()) {
                this.lights.add(new TrackedLight());
            }
            this.lights.get(this.shown++).update(this.clientEdit.apply(settings), power, pose);
        }

        void remove() {
            this.removed = true;
            this.lights.forEach(TrackedLight::hide);
        }
    }

    // One Veil light, and what it was last set to
    private static final class TrackedLight {
        @Nullable LightData data;
        @Nullable LightRenderHandle<?> handle;
        @Nullable LightSettings settings;
        @Nullable LightPose pose;
        float power;

        void update(LightSettings settings, float power, @Nullable LightPose pose) {
            if (power <= 0 || pose == null) {
                hide();
                return;
            }

            // Veil uploads a light again every time it's touched, so only change what's different
            if (!settings.equals(this.settings)) {
                LightData data = build(this.data, settings);
                if (data != this.data) {
                    hide();
                    this.data = data;
                }
                this.settings = settings;
                this.pose = null;
                this.power = -1;
            }
            if (!pose.equals(this.pose)) {
                pose.rotation().transform(LENS.set(0, 0, settings.lensOffset())).add(pose.position());
                place(this.data, LENS, pose.rotation());
                // A copy, in case the source keeps changing the same pose
                this.pose = new LightPose(new Vector3d(pose.position()), new Quaternionf(pose.rotation()));
            }
            if (this.power != power) {
                this.data.setBrightness(settings.maxBrightness() * power);
                this.power = power;
            }
            // Not valid means that Veil has thrown away all of its lights
            if (this.handle == null || !this.handle.isValid()) {
                this.handle = VeilRenderSystem.renderer().getLightRenderer().addLight(this.data);
            }
        }

        void hide() {
            if (this.handle != null) {
                this.handle.free();
                this.handle = null;
                // Veil 4.6 forgets to move the other lights up, so this one would stay and the last one would disappear.
                // Sending all of them again fixes that
                VeilRenderSystem.renderer().getLightRenderer().getLights(this.data.getType()).forEach(LightRenderHandle::markDirty);
            }
        }
    }

    // Makes a light look like these settings. If the old one is another kind of light, it makes a new one
    private static LightData build(@Nullable LightData old, LightSettings settings) {
        boolean shadows = settings.shadows() != ShadowMode.OFF;
        LightData light = switch (settings.shape()) {
            case LightShape.Spot spot -> (old instanceof ShadowLight.Spot same ? same : new ShadowLight.Spot())
                    .setDistance(spot.distance())
                    .setSize((float) Math.toRadians(spot.coneDegrees()))        // The outer edge of the cone
                    .setAngle((float) Math.toRadians(spot.softEdgeDegrees()))   // The soft band inside it
                    .setInscatteringStrength(settings.beam())
                    .setOcclusionEnabled(shadows);
            case LightShape.Area area -> (old instanceof ShadowLight.Area same ? same : new ShadowLight.Area())
                    .setDistance(area.distance())
                    .setSize(area.width() / 2.0, area.height() / 2.0)           // Measured from the middle
                    .setAngle((float) Math.toRadians(area.spreadDegrees()))     // This time it's the outer edge
                    .setInscatteringStrength(settings.beam())
                    .setOcclusionEnabled(shadows);
            case LightShape.Point point -> (old instanceof ShadowLight.Point same ? same : new ShadowLight.Point())
                    .setRadius(point.radius())
                    .setInscatteringStrength(settings.beam())
                    .setOcclusionEnabled(shadows);
            case LightShape.Directional sun -> (old instanceof DirectionalLightData same ? same : new DirectionalLightData())
                    .setOcclusionEnabled(shadows);
        };
        return light.setColor(settings.color());
    }

    // aim turns +Z into the way the light points. Veil wants the opposite for its orientations
    private static void place(LightData light, Vector3dc lens, Quaternionfc aim) {
        switch (light) {
            case SpotLightData spot -> {
                spot.getPositionMutable().set(lens);
                spot.getOrientationMutable().set(aim).conjugate();
            }
            case AreaLightData area -> {
                area.getPositionMutable().set(lens);
                area.getOrientationMutable().set(aim).conjugate();
            }
            case PointLightData point -> point.setPosition(lens);
            case DirectionalLightData sun -> sun.setDirection(aim.transformPositiveZ(new Vector3f()));
            default -> throw new IllegalStateException("Don't know how to place a " + light.getClass().getSimpleName());
        }
    }
}
