// What light/area.glsl and light/point.glsl share. ShadowMapPatch adds those to Veil's own light shaders.
//
// Veil gives every light a number called "occluded":
//   0           no shadows
//   1           Veil's block shadows
//   3 or more   shadow map number + 3, only ever set by ShadowLight

// Has a layer for every light with a map
uniform sampler2DArray YetamlShadowMaps;

// These two are different for every kind of light, so they're in light/area.glsl and light/point.glsl.
// How much of the lamp's light gets to a point, from 0 to 1. normal is the direction its surface faces, or 0 for thin air
float shadowMapLight(vec3 pos, vec3 normal);
// How much a block of thin air glows at a point
float shadowMapGlow(vec3 pos);

// Looks up how much of the light gets to p. The map is a camera at 0 that looks along +Z.
//   view       how far it can see to the right and up, for every block ahead
//   behind     how far behind the lamp it is
//   reach      how far the light gets
//   parts      how many views the lamp's map is split into, across and up
//   part       which of those to use
float readShadowMap(vec3 p, vec3 normal, vec2 view, float behind, float reach, ivec2 parts, ivec2 part) {
    // ShadowMaps.MARGIN and ShadowMaps.NEAR
    view *= 1.03;
    float near = behind + 0.03;
    float far = behind + reach;

    // This light's layer, and which pixels of it belong to this view
    int map = int(occluded - 2.5);
    ivec2 viewSize = textureSize(YetamlShadowMaps, 0).xy / parts;
    ivec2 corner = part * viewSize;

    // Surfaces that face away from the lamp are always dark. The map isn't sharp enough to be sure of that near their edges
    float facing = smoothstep(-0.06, -0.02, -dot(normal, normalize(p)));

    // Move off the surface by a few map pixels, so it doesn't shadow itself. Positions get less exact far from spawn, and the
    // map does far from the lamp
    float slack = length(VeilCamera.CameraPosition) * 0.0000002;
    vec2 pixelSize = p.z * view * 2.0 / vec2(viewSize);
    p += normal * (max(pixelSize.x, pixelSize.y) * 2.5 + slack);
    p.z -= 0.02 + slack + p.z * p.z / near * 0.0000001;
    if (!(p.z > near)) return 1.0;

    // A camera looks the other way, so left and right are swapped
    vec2 uv = vec2(-p.x, p.y) / (p.z * view) * 0.5 + 0.5;
    ivec2 pixel = ivec2(floor(uv * vec2(viewSize)));

    // Average a few pixels to soften the edge
    float light = 0.0;
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            ivec2 at = corner + clamp(pixel + ivec2(x, y), ivec2(0), viewSize - 1);
            float depth = texelFetch(YetamlShadowMaps, ivec3(at, map), 0).r;
            float blocker = near * far / (far * (1.0 - depth) + near * depth); // Shorter ways are less exact
            light += step(p.z, blocker);
        }
    }
    return light / 9.0 * facing;
}

#ifdef INSCATTERING

// Adds up the glow along a part of the view ray. It's like Veil's own beam, but that takes steps that are too big to notice
// a shadow
//   lamp           the brightest place near the ray
//   enter, leave   where the part starts and ends
vec3 shadowMapBeam(vec3 pos, vec3 dir, vec3 lamp, float reach, float enter, float leave) {
    // Skip what's too far from the lamp
    float middle = dot(lamp - pos, dir);
    float gap = distance(pos + dir * middle, lamp);
    float inReach = sqrt(max(reach * reach - gap * gap, 0.0));
    enter = max(enter, middle - inReach);
    leave = min(leave, middle + inReach);
    if (enter >= leave) return vec3(0.0);

    // Take 16 steps that get shorter near the lamp, where it's brightest. The random start hides the gaps between them
    float bend = gap + 0.3;
    float angle = atan((enter - middle) / bend);
    float turn = (atan((leave - middle) / bend) - angle) / 16.0;
    float start = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float glow = 0.0;
    for (int i = 0; i < 16; i++) {
        float along = bend * tan(angle + (float(i) + start) * turn);
        vec3 p = pos + dir * (middle + along);
        float here = shadowMapGlow(p) * (bend + along * along / bend) * turn;
        if (here > 0.0) {
            glow += here * shadowMapLight(p, vec3(0.0));
        }
    }
    return tanh(0.004 * glow * inscattering * lightColor);
}

#else

// Replaces Veil's block shadows for lights with a shadow map
float voxelshadowVisibility(vec3 fragPos, vec3 lightPos) {
    if (occluded < 2.5) return veil_voxelshadowVisibility(fragPos, lightPos);

    vec3 normal = mat3(VeilCamera.IViewMat) * texture(NormalSampler, gl_FragCoord.xy / ScreenSize).xyz;
    // The game knows less exactly where a surface is when it's far from the player
    vec3 toPlayer = VeilCamera.CameraPosition - fragPos;
    return shadowMapLight(fragPos + normal * dot(toPlayer, toPlayer) * 0.000003, normal);
}

#endif
