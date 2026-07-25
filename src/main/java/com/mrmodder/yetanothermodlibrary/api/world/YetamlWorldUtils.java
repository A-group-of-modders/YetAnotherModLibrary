package com.mrmodder.yetanothermodlibrary.api.world;

import net.minecraft.world.level.biome.Climate;

public class YetamlWorldUtils
{

    public static Climate.Parameter scaledSpan(float center, float min, float max, float scale) {
        float halfWidth = ((max - min) / 2f) * scale;
        return Climate.Parameter.span(center - halfWidth, center + halfWidth);
    }

}
