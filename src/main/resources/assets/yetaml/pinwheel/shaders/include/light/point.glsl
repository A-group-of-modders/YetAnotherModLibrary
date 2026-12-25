// Shadow maps for Veil's light/point shader

#include yetaml:light/shadow_maps

float shadowMapLight(vec3 pos, vec3 normal) {
    // The map has a view for every side of a cube. Find the one that this point is in and turn it to +Z, in the same way
    // as ShadowLight.Point
    vec3 p = pos - lightPos;
    vec3 a = abs(p);
    ivec2 side = ivec2(2, 0);
    if (a.x > a.y && a.x > a.z) {
        p = p.yzx;
        normal = normal.yzx;
        side.x = 0;
    } else if (a.y > a.z) {
        p = p.zxy;
        normal = normal.zxy;
        side.x = 1;
    }
    if (p.z < 0.0) {
        p.xz = -p.xz;
        normal.xz = -normal.xz;
        side.y = 1;
    }
    return readShadowMap(p, normal, vec2(1.0), 0.0, radius, ivec2(3, 2), side);
}

#ifdef INSCATTERING

float shadowMapGlow(vec3 pos) {
    float density = sdSphere(pos - lightPos, 1.0);
    return attenuate_no_cusp(distance(pos, lightPos), radius) / (density * density);
}

// Replaces Veil's glow for lights with a shadow map
vec3 ray(vec3 dir, vec3 pos, vec3 fragPos) {
    if (occluded < 2.5) return veil_ray(dir, pos, fragPos);
    return shadowMapBeam(pos, dir, lightPos, radius, 0.0, distance(pos, fragPos));
}

#endif
