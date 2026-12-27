package com.mrmodder.yetanothermodlibrary.api.light;

import com.mrmodder.yetanothermodlibrary.api.client.HeldItemPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.util.function.Consumer;

//The light of one player's flashlights. Runs at the start of every frame
final class FlashlightBeam implements Consumer<LightOutput> {

    private static final double WALL_GAP = 0.1;

    private final AbstractClientPlayer player;
    //From the last frame
    @Nullable private HeldItemPose lastHeld;
    @Nullable private LightPose lastEyes;

    FlashlightBeam(AbstractClientPlayer player) {
        this.player = player;
    }

    @Override
    public void accept(LightOutput lights) {
        LightPose eyes = LightPose.atEyes(this.player, lights.partialTick());
        LightPose oldEyes = this.lastEyes;
        HeldItemPose held = HeldItemPose.get(this.player);
        //There's a new pose every time the item is drawn. Without one it's out of date: the player is off screen, or F1 hides the hand
        boolean drawn = held != null && held != this.lastHeld && oldEyes != null;
        this.lastHeld = held;
        this.lastEyes = eyes;
        if (this.player.isSpectator()) {
            return;
        }

        HumanoidArm mainArm = this.player.getMainArm();
        ItemStack mainHand = this.player.getMainHandItem();
        //For a moment after switching items, the hand still shows the old one
        LightPose pose = drawn && held.item() instanceof FlashlightItem flashlight && mainHand.is(flashlight)
                ? atLens(flashlight, held, oldEyes, eyes)
                : besideEyes(eyes, mainArm);
        show(lights, mainHand, eyes, pose);
        //HeldItemPose only knows the main hand
        show(lights, this.player.getOffhandItem(), eyes, besideEyes(eyes, mainArm.getOpposite()));
    }

    private void show(LightOutput lights, ItemStack stack, LightPose eyes, LightPose pose) {
        if (stack.getItem() instanceof FlashlightItem flashlight && FlashlightItem.isOn(stack)) {
            lights.show(flashlight.lightSettings(), 1.0F, outOfWalls(eyes.position(), pose));
        }
    }

    private static LightPose atLens(FlashlightItem flashlight, HeldItemPose held, LightPose oldEyes, LightPose eyes) {
        Vector3d lens = held.point(flashlight.lens().x, flashlight.lens().y, flashlight.lens().z);
        //Lights point at +Z
        Direction facing = flashlight.facing();
        Quaternionf aim = held.rotation().rotateTo(0, 0, 1, facing.getStepX(), facing.getStepY(), facing.getStepZ());

        //The item was drawn in the last frame, so move it along with the player. In first person it also turns with the view
        lens.sub(oldEyes.position());
        if (held.firstPerson()) {
            Quaternionf turn = new Quaternionf(eyes.rotation()).mul(new Quaternionf(oldEyes.rotation()).conjugate());
            turn.transform(lens);
            aim.premul(turn);
        }
        return new LightPose(lens.add(eyes.position()), aim);
    }

    //About where the hand is, pointing where the player looks
    private static LightPose besideEyes(LightPose eyes, HumanoidArm arm) {
        return eyes.offset(arm == HumanoidArm.RIGHT ? 0.35 : -0.35, -0.3, 0.4);
    }

    //A flashlight held right in front of a wall sticks into it, and the light would be stuck in there
    private LightPose outOfWalls(Vector3dc eyes, LightPose pose) {
        Vec3 from = new Vec3(eyes.x(), eyes.y(), eyes.z());
        Vec3 to = new Vec3(pose.position().x(), pose.position().y(), pose.position().z());
        HitResult wall = this.player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.player));
        if (wall.getType() == HitResult.Type.MISS) {
            return pose;
        }
        double distance = Math.max(0, wall.getLocation().distanceTo(from) - WALL_GAP);
        Vec3 before = from.add(to.subtract(from).normalize().scale(distance));
        return new LightPose(new Vector3d(before.x, before.y, before.z), pose.rotation());
    }
}
