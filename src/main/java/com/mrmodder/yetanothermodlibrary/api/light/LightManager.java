package com.mrmodder.yetanothermodlibrary.api.light;

import com.mrmodder.yetanothermodlibrary.client.light.ClientLights;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Shows lights with Veil. Tell it what has lights, and it asks for them again every frame:
 * <pre>{@code
 * LightManager.track(blockEntity, lights ->
 *         lights.show(SETTINGS, 1.0F, LightPose.inBlock(pos, facing).onShip(level)));
 * }</pre>
 * It's fine to call all of this from code that runs on both sides. The server ignores it, and so does a client without
 * Veil. {@link LightBlockEntity} does the tracking for you, and can save changes to its light.
 */
public final class LightManager {
    /** The oldest version of Veil that works. */
    public static final String VEIL_VERSION = "4.6.0";

    private static final boolean AVAILABLE = FMLEnvironment.dist.isClient() && isLoaded("veil", VEIL_VERSION);

    private LightManager() {}

    /** Whether lights can be shown at all. Always false on a server. */
    public static boolean isAvailable() { return AVAILABLE; }

    /** Shows the lights of a block entity for as long as it exists. */
    public static void track(BlockEntity owner, Consumer<LightOutput> lights) {
        track(owner, owner, owner.getLevel(), owner::isRemoved, lights);
    }

    /** Shows the lights of an entity for as long as it exists. An entity never blocks its own light. */
    public static void track(Entity owner, Consumer<LightOutput> lights) {
        track(owner, owner, lights);
    }

    /**
     * Shows the lights of something an entity holds or wears, for as long as the entity exists. The entity never blocks them.
     *
     * @param owner can be any object. Use a new one for each thing, so that they don't replace each other's lights
     */
    public static void track(Object owner, Entity holder, Consumer<LightOutput> lights) {
        track(owner, holder, holder.level(), holder::isRemoved, lights);
    }

    /**
     * Shows the lights of anything else, until you {@link #untrack} it or the player leaves the level.
     *
     * @param owner can be any object. It's only used to find the lights again
     */
    public static void track(Object owner, Level level, Consumer<LightOutput> lights) {
        track(owner, owner, level, () -> false, lights);
    }

    private static void track(Object owner, Object holder, Level level, BooleanSupplier isGone, Consumer<LightOutput> lights) {
        if (AVAILABLE && level.isClientSide) {
            ClientLights.track(owner, holder, level, isGone, lights);
        }
    }

    /** Turns off everything an owner shows. */
    public static void untrack(Object owner) {
        if (AVAILABLE) {
            ClientLights.untrack(owner);
        }
    }

    /**
     * Changes how the lights of an owner look for this player only, for example to make them flicker. Doesn't get saved or
     * sent, and it's gone when the owner is. Runs every frame on top of the real settings, until you
     * {@link #resetClientLight reset} it. A new change replaces the last one.
     */
    public static void editClientLight(Object owner, UnaryOperator<LightSettings> change) {
        if (AVAILABLE) {
            ClientLights.edit(owner, change);
        }
    }

    /** Like {@link #editClientLight}, but replaces all the settings. */
    public static void pushClientLight(Object owner, LightSettings settings) { editClientLight(owner, old -> settings); }

    public static void resetClientLight(Object owner) { editClientLight(owner, UnaryOperator.identity()); }

    // A version range in the mods.toml would keep the whole library from loading when an older version is installed
    static boolean isLoaded(String mod, String oldestVersion) {
        return ModList.get().getModContainerById(mod)
                .filter(found -> found.getModInfo().getVersion().compareTo(new DefaultArtifactVersion(oldestVersion)) >= 0)
                .isPresent();
    }
}
