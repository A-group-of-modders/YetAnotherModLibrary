package com.mrmodder.yetanothermodlibrary.client.light;

import foundry.veil.api.client.render.light.data.AreaLightData;
import foundry.veil.api.client.render.light.data.PointLightData;
import foundry.veil.api.client.render.light.data.SpotLightData;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector2f;
import org.joml.Vector3dc;

import java.nio.ByteBuffer;
import java.util.List;

// Veil's lights, but they can have a shadow map. To Veil and other mods they're still normal lights.
// light/area.glsl and light/point.glsl have to look at the maps in the same way as this
interface ShadowLight {
    int NO_MAP = -1;
    // A map can't look much wider than 80 degrees to each side. The 1 is only there because 0 wouldn't work
    float NARROWEST = (float) Math.toRadians(1.0);
    float WIDEST = (float) Math.toRadians(80.0);

    // The ways to look to see everything this light shines on. Each one turns the world so that way becomes +Z, and needs
    // the world drawn once more. Empty if a map can't see all of it
    List<Quaternionfc> views();

    // How far a view sees to the right and up for every block ahead
    Vector2f viewSize();

    // How far behind the light its views start
    float behind();

    // How far the light gets
    float reach();

    Vector3dc getPosition();

    void setShadowMap(int map);

    // Every light ends with two numbers: whether it has shadows, and how strong its beam is. Our shaders turn 3 and up into
    // a shadow map number. Veil's own code only sees "shadows are on"
    private static void storeMap(ByteBuffer buffer, int map) {
        if (map != NO_MAP) {
            buffer.putFloat(buffer.position() - 2 * Float.BYTES, 3.0F + map);
        }
    }

    @SuppressWarnings("deprecation") // Veil has setters for all of its own values, but not for the map
    final class Spot extends SpotLightData implements ShadowLight {
        private int map = NO_MAP;

        @Override
        public List<Quaternionfc> views() { return this.size > WIDEST ? List.of() : List.of(this.orientation); }

        @Override
        public Vector2f viewSize() { return new Vector2f((float) Math.tan(Math.max(this.size, NARROWEST))); }

        @Override
        public float behind() { return 0; }

        @Override
        public float reach() { return this.distance; }

        @Override
        public void setShadowMap(int map) {
            if (this.map != map) {
                this.map = map;
                this.markDirty();
            }
        }

        @Override
        public void store(ByteBuffer buffer) {
            super.store(buffer);
            storeMap(buffer, this.map);
        }
    }

    @SuppressWarnings("deprecation")
    final class Area extends AreaLightData implements ShadowLight {
        private int map = NO_MAP;

        // Hardly anything gets lit between WIDEST and 90 degrees, so it's fine when the map ends a bit early
        @Override
        public List<Quaternionfc> views() { return this.angle > (float) Math.PI / 2 ? List.of() : List.of(this.orientation); }

        // All of the panel shines, but a map can only look from one spot. So it looks from behind the panel, from where the
        // panel exactly fills the view
        @Override
        public Vector2f viewSize() { return panel().div(behind()).min(new Vector2f((float) Math.tan(WIDEST))); }

        @Override
        public float behind() {
            Vector2f panel = panel();
            return Math.min(panel.x, panel.y) / (float) Math.tan(Math.clamp(this.angle, NARROWEST, WIDEST));
        }

        private Vector2f panel() { return new Vector2f(this.size).max(new Vector2f(0.01F)); }

        @Override
        public float reach() { return this.distance; }

        @Override
        public void setShadowMap(int map) {
            if (this.map != map) {
                this.map = map;
                this.markDirty();
            }
        }

        @Override
        public void store(ByteBuffer buffer) {
            super.store(buffer);
            storeMap(buffer, this.map);
        }
    }

    @SuppressWarnings("deprecation")
    final class Point extends PointLightData implements ShadowLight {
        // The sides of a cube: +X, +Y, +Z, -X, -Y, -Z. The first two swap the axes around, so that X or Y becomes Z
        private static final Quaternionfc X = new Quaternionf(-0.5F, -0.5F, -0.5F, 0.5F);
        private static final Quaternionfc Y = new Quaternionf(0.5F, 0.5F, 0.5F, 0.5F);
        private static final Quaternionfc Z = new Quaternionf();
        private static final List<Quaternionfc> SIDES = List.of(X, Y, Z, turnAround(X), turnAround(Y), turnAround(Z));

        private int map = NO_MAP;

        private static Quaternionfc turnAround(Quaternionfc side) { return new Quaternionf(0, 1, 0, 0).mul(side); }

        @Override
        public List<Quaternionfc> views() { return SIDES; }

        @Override
        public Vector2f viewSize() { return new Vector2f(1); }

        @Override
        public float behind() { return 0; }

        @Override
        public float reach() { return this.radius; }

        @Override
        public void setShadowMap(int map) {
            if (this.map != map) {
                this.map = map;
                this.markDirty();
            }
        }

        @Override
        public void store(ByteBuffer buffer) {
            super.store(buffer);
            storeMap(buffer, this.map);
        }
    }
}
