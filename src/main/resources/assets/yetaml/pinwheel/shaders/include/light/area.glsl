// Shadow maps for Veil's light/area shader. That does both spot and area lights, SPOTLIGHT tells them apart

#include yetaml:light/shadow_maps

float shadowMapLight(vec3 pos, vec3 normal) {
    // Go to the lamp's own space, where +Z is straight ahead. Veil's shader flips the position like this too
    mat4 toLamp = lightMat;
    toLamp[3].xyz *= -1.0;
    vec3 p = (toLamp * vec4(pos, 1.0)).xyz;

    // The same as viewSize() and behind() in ShadowLight
#ifdef SPOTLIGHT
    vec2 view = vec2(tan(max(size, radians(1.0))));
    float behind = 0.0;
#else
    vec2 panel = max(size, 0.01);
    float behind = min(panel.x, panel.y) / tan(clamp(maxAngle, radians(1.0), radians(80.0)));
    vec2 view = min(panel / behind, tan(radians(80.0)));
#endif
    p.z += behind;
    return readShadowMap(p, mat3(toLamp) * normal, view, behind, maxDistance, ivec2(1), ivec2(0));
}

#ifdef INSCATTERING

float shadowMapGlow(vec3 pos) {
#ifdef SPOTLIGHT
    SpotLightResult lamp = spotLightPositionAndAngle(pos, lightMat);
    float fade = smoothstep(size, size - maxAngle, lamp.angle);
#else
    AreaLightResult lamp = closestPointOnPlaneAndAngle(pos, lightMat, invLightMat, size);
    float fade = smoothstep(maxAngle, 0.0, lamp.angle);
#endif
    float density = sdSphere(pos - lamp.position, 1.0);
    return attenuate_no_cusp(distance(pos, lamp.position), maxDistance) * fade / (density * density);
}

// Replaces Veil's beam for lights with a shadow map
vec3 ray(vec3 dir, vec3 pos, vec3 fragPos) {
    if (occluded < 2.5) return veil_ray(dir, pos, fragPos);

    vec3 lamp = -invLightMat[3].xyz;
    vec3 aim = transpose(mat3(lightMat)) * vec3(0.0, 0.0, 1.0);

    // All the light is inside a cone. An area light's cone starts behind the panel, and it's wide enough for the corners
#ifdef SPOTLIGHT
    vec3 tip = lamp;
    float cone = cos(size) * cos(size);
    float reach = maxDistance;
#else
    float width = tan(clamp(maxAngle, radians(1.0), radians(80.0)));
    vec3 tip = lamp - aim * max(size.x, size.y) / width;
    float cone = 1.0 / (1.0 + 2.0 * width * width);
    float reach = maxDistance + 2.0 * length(size);
    lamp = closestPointOnPlaneAndAngle(pos + dir * max(dot(lamp - pos, dir), 0.0), lightMat, invLightMat, size).position;
#endif

    // Find the part of the view ray that's inside the cone
    vec3 rel = pos - tip;
    float a = dot(dir, aim) * dot(dir, aim) - cone;
    float b = 2.0 * (dot(dir, aim) * dot(rel, aim) - dot(dir, rel) * cone);
    float c = dot(rel, aim) * dot(rel, aim) - dot(rel, rel) * cone;
    float disc = b * b - 4.0 * a * c;
    float enter = 0.0;
    float leave = distance(pos, fragPos);
    if (disc > 0.0) {
        float r0 = (-b - sqrt(disc)) / (2.0 * a);
        float r1 = (-b + sqrt(disc)) / (2.0 * a);
        if (a < 0.0) {
            enter = max(enter, min(r0, r1));
            leave = min(leave, max(r0, r1));
        } else if (dot(dir, aim) > 0.0) {
            enter = max(enter, max(r0, r1));
        } else {
            leave = min(leave, min(r0, r1));
        }
    } else if (a < 0.0) {
        return vec3(0.0);
    }
    return shadowMapBeam(pos, dir, lamp, reach, enter, leave);
}

#endif
