package com.mrmodder.yetanothermodlibrary.api.light;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * Where a light is in the world, and which way it points.
 *
 * @param rotation turns +Z into the way the light points. A direction wouldn't be enough, because it can't hold a tilt
 */
public record LightPose(Vector3dc position, Quaternionfc rotation) {
    // Sable comes with its Companion, and other mods can bring it along without Sable
    private static final boolean SABLE = LightManager.isLoaded("sablecompanion", "1.5.0");

    /** In the middle of a block, pointing the way it faces. */
    public static LightPose inBlock(BlockPos pos, Direction facing) {
        return new LightPose(new Vector3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5),
                new Quaternionf().rotationTo(0, 0, 1, facing.getStepX(), facing.getStepY(), facing.getStepZ()));
    }

    /** At an entity's eyes, pointing where it looks. Also works for entities on a Sable ship. */
    public static LightPose atEyes(Entity entity, float partialTick) {
        if (SABLE) {
            return Ships.atEyes(entity, partialTick);
        }
        return new LightPose(toVector(entity.getEyePosition(partialTick)), viewRotation(entity, partialTick));
    }

    /** Moves the light by this many blocks, seen from the light itself. */
    public LightPose offset(double right, double up, double forward) {
        return new LightPose(this.rotation.transform(new Vector3d(-right, up, forward)).add(this.position), this.rotation);
    }

    /**
     * Blocks on a Sable ship are stored far away from where you see them. This moves a light from there to where the ship
     * is right now. A light that isn't on a ship stays where it is.
     *
     * @return null if the ship isn't there yet. {@link LightOutput#show} hides the light then
     */
    @Nullable
    public LightPose onShip(Level level) {
        return SABLE ? Ships.toWorld(this, level) : this;
    }

    static Vector3d toVector(Vec3 pos) { return new Vector3d(pos.x, pos.y, pos.z); }

    static Quaternionf viewRotation(Entity entity, float partialTick) {
        return new Quaternionf().rotationYXZ((float) Math.toRadians(-entity.getViewYRot(partialTick)),
                (float) Math.toRadians(entity.getViewXRot(partialTick)), 0);
    }
}
