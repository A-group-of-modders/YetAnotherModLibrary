package com.mrmodder.yetanothermodlibrary.compat.create;

import com.mrmodder.yetanothermodlibrary.blocks.SpotlightBlock;
import com.mrmodder.yetanothermodlibrary.api.light.LightManager;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;

//When a lamp becomes part of a contraption, Create takes its block entity away, and the light goes with it.
//This gives the lamp a new light for as long as it's on the contraption
public class SpotlightMovement implements MovementBehaviour {

    //Covers every SpotlightBlock, including lamps that get added later. Only call this when Create is installed
    public static void register() {
        SpotlightMovement movement = new SpotlightMovement();
        MovementBehaviour.REGISTRY.registerProvider(block -> block instanceof SpotlightBlock ? movement : null);
    }

    //Runs on both sides. Create doesn't tell the client when a contraption starts moving, so this waits for its first tick
    @Override
    public void tick(MovementContext context) {
        if (context.world.isClientSide && context.temporaryData == null) {
            ContraptionLight light = new ContraptionLight(context);
            context.temporaryData = light;
            LightManager.track(light, context.world, light::showLight);
        }
    }
}
