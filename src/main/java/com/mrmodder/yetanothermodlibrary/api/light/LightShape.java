package com.mrmodder.yetanothermodlibrary.api.light;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

/** The kind of light something gives, with the values only that kind has. Lengths are in blocks, angles in degrees. */
public sealed interface LightShape {

    /** Saves as {@code {"type": "spot", "distance": 40.0, ...}}. */
    Codec<LightShape> CODEC = Kind.CODEC.dispatch("type", LightShape::kind, Kind::mapCodec);

    Kind kind();

    /**
     * A cone.
     *
     * @param coneDegrees     from the middle of the cone to its edge
     * @param softEdgeDegrees how much of that is used to fade out
     */
    record Spot(float distance, float coneDegrees, float softEdgeDegrees) implements LightShape {
        static final MapCodec<Spot> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("distance").forGetter(Spot::distance),
                Codec.FLOAT.fieldOf("cone_degrees").forGetter(Spot::coneDegrees),
                Codec.FLOAT.fieldOf("soft_edge_degrees").forGetter(Spot::softEdgeDegrees)
        ).apply(i, Spot::new));

        @Override
        public Kind kind() { return Kind.SPOT; }
    }

    /**
     * A glowing panel, like a floodlight or a window. Brightest straight ahead, and gone at spreadDegrees to the side.
     *
     * @param width runs level on walls, and east to west on floors and ceilings
     */
    record Area(float distance, float spreadDegrees, float width, float height) implements LightShape {
        static final MapCodec<Area> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("distance").forGetter(Area::distance),
                Codec.FLOAT.fieldOf("spread_degrees").forGetter(Area::spreadDegrees),
                Codec.FLOAT.fieldOf("width").forGetter(Area::width),
                Codec.FLOAT.fieldOf("height").forGetter(Area::height)
        ).apply(i, Area::new));

        @Override
        public Kind kind() { return Kind.AREA; }
    }

    /** Shines in every direction, like a lantern. It doesn't matter which way it points. */
    record Point(float radius) implements LightShape {
        static final MapCodec<Point> MAP_CODEC = Codec.FLOAT.fieldOf("radius").xmap(Point::new, Point::radius);

        @Override
        public Kind kind() { return Kind.POINT; }
    }

    /** Sunlight. Has no position, range or beam, so <b>one</b> of these lights everything on the screen. */
    record Directional() implements LightShape {
        static final MapCodec<Directional> MAP_CODEC = MapCodec.unit(Directional::new);

        @Override
        public Kind kind() { return Kind.DIRECTIONAL; }
    }

    enum Kind implements StringRepresentable {
        SPOT("spot", Spot.MAP_CODEC),
        AREA("area", Area.MAP_CODEC),
        POINT("point", Point.MAP_CODEC),
        DIRECTIONAL("directional", Directional.MAP_CODEC);

        static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        private final String name;
        private final MapCodec<? extends LightShape> mapCodec;

        Kind(String name, MapCodec<? extends LightShape> mapCodec) {
            this.name = name;
            this.mapCodec = mapCodec;
        }

        MapCodec<? extends LightShape> mapCodec() { return this.mapCodec; }

        @Override
        public String getSerializedName() { return this.name; }
    }
}
