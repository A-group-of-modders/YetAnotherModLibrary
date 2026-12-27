package com.mrmodder.yetanothermodlibrary.api.light;

import com.mrmodder.yetanothermodlibrary.registry.ModDataComponents;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A flashlight for any mod to register. That's all it takes, because {@link FlashlightClient} covers all of them:
 * <pre>{@code
 * ITEMS.registerItem("flashlight", props -> new FlashlightItem(SETTINGS, new Vec3(5, 2.5, 8.5), Direction.WEST, props));
 * }</pre>
 * The light starts at the lens, so the settings should have a {@link LightSettings#lensOffset} of 0. For another model while
 * it's on, use {@code "predicate": {"yetaml:on": 1}} in the overrides of the item's model.
 */
//Only turns on and off. FlashlightClient shows the light, because this class also loads on a server
public class FlashlightItem extends Item {

    private final LightSettings lightSettings;
    private final Vec3 lens;
    private final Direction facing;

    /**
     * @param lens   the middle of the lens in the item's model, in the units of the model file: 0 to 16
     * @param facing which way the light comes out of the model
     */
    public FlashlightItem(LightSettings lightSettings, Vec3 lens, Direction facing, Properties properties) {
        super(properties);
        this.lightSettings = lightSettings;
        this.lens = lens;
        this.facing = facing;
    }

    public LightSettings lightSettings() {
        return this.lightSettings;
    }

    public Vec3 lens() {
        return this.lens;
    }

    public Direction facing() {
        return this.facing;
    }

    //There's only one FlashlightItem for every flashlight in the game, so this has to be on the stack
    public static boolean isOn(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ON, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        stack.set(ModDataComponents.ON, !isOn(stack));
        //Not a success, because that would swing the arm and the light with it
        return InteractionResultHolder.consume(stack);
    }
}
