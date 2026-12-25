package com.mrmodder.yetanothermodlibrary.api.light;

import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3d;

// Everything that uses Sable Companion. It isn't always there, so only LightPose should call this, after checking
final class Ships {
    private Ships() {}

    @Nullable
    static LightPose toWorld(LightPose pose, Level level) {
        ClientSubLevelAccess ship = SableCompanion.INSTANCE.getContainingClient(pose.position());
        if (ship == null) {
            return SableCompanion.INSTANCE.isInPlotGrid(level, pose.position()) ? null : pose;
        }
        Pose3dc shipPose = ship.renderPose();
        return new LightPose(shipPose.transformPosition(pose.position(), new Vector3d()),
                new Quaternionf(shipPose.orientation()).mul(pose.rotation()));
    }

    static LightPose atEyes(Entity entity, float partialTick) {
        Quaternionf rotation = LightPose.viewRotation(entity, partialTick);
        // Someone who sits on a ship gets tilted along with it, but someone who stands on it doesn't
        if (SableCompanion.INSTANCE.getVehicleSubLevel(entity) instanceof ClientSubLevelAccess ship) {
            rotation.premul(new Quaternionf(ship.renderPose().orientation()));
        }
        LightPose pose = new LightPose(
                LightPose.toVector(SableCompanion.INSTANCE.getEyePositionInterpolated(entity, partialTick)), rotation);
        // Some entities are stored in the ship the same way as its blocks, like armor stands
        LightPose inWorld = toWorld(pose, entity.level());
        return inWorld != null ? inWorld : pose;
    }
}
