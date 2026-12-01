// Turns the vanilla light (lightmap) into mine-shader's: soft sun/moon shadows, warm sunlight, cool shade,
// warm flickering torch light.
#include "/lib/common.glsl"
uniform sampler2D lightmap;
#ifdef SHADOWS
uniform sampler2D shadowtex0;
#endif

#ifdef SHADOWS
float shadowTap(vec3 pos, vec2 offset) {
    return step(pos.z - 0.0006, texture2D(shadowtex0, pos.xy + offset).r);
}

float sampleShadow(vec3 pos) {
    if (pos.x <= 0.0 || pos.x >= 1.0 || pos.y <= 0.0 || pos.y >= 1.0 || pos.z >= 1.0) return 1.0;
    float texel = 1.0 / float(shadowMapResolution);
#if SHADOW_FILTER == 0
    return shadowTap(pos, vec2(0.0));
#elif SHADOW_FILTER == 1
    float s = shadowTap(pos, vec2(-0.6, -0.6) * texel) + shadowTap(pos, vec2(0.6, -0.6) * texel)
            + shadowTap(pos, vec2(-0.6, 0.6) * texel) + shadowTap(pos, vec2(0.6, 0.6) * texel);
    return s * 0.25;
#else
    vec2 disk[12] = vec2[12](vec2(-0.326, -0.406), vec2(-0.840, -0.074), vec2(-0.696, 0.457), vec2(-0.203, 0.621),
            vec2(0.962, -0.195), vec2(0.473, -0.480), vec2(0.519, 0.767), vec2(0.185, -0.893), vec2(0.507, 0.064),
            vec2(0.896, 0.412), vec2(-0.322, -0.933), vec2(-0.792, -0.598));
    float s = 0.0;
    for (int i = 0; i < 12; i++) s += shadowTap(pos, disk[i] * texel * 1.6);
    return s / 12.0;
#endif
}
#endif

// lm: lightmap coordinates; NdotL: surface facing the sun/moon (-1..1); shadowPos: position in the shadow map.
vec3 shade(vec2 lm, float NdotL, vec3 shadowPos) {
#ifdef TORCH_FLICKER
    float t = frameTimeCounter;
    float flicker = sin(t * 7.3) * 0.5 + sin(t * 13.1 + 1.7) * 0.3 + sin(t * 23.7 + 0.4) * 0.2;
    lm.x = clamp(lm.x * (1.0 - 0.045 * (flicker * 0.5 + 0.5)), 0.0, 1.0);
#endif
    vec3 light = texture2D(lightmap, lm).rgb;
    float sky = clamp((lm.y - 0.03125) * 1.06667, 0.0, 1.0); // how much sky light reaches here
    float day = dayFactor();
    float strength = SHADOW_STRENGTH * mix(0.35, 1.0, day) * (1.0 - rainStrength * 0.7) * sky * sky;
    float lit = clamp(NdotL * 2.0, 0.0, 1.0);
#ifdef SHADOWS
    if (lit > 0.0) lit *= sampleShadow(shadowPos);
#endif
    light *= mix(1.0 - strength * 0.55, 1.0, lit);
    // Sunlit surfaces a little warmer, shade a little cooler (only in daylight, outdoors).
    vec3 warm = vec3(1.0 + SUN_WARMTH * 0.25, 1.0 + SUN_WARMTH * 0.08, 1.0 - SUN_WARMTH * 0.15);
    vec3 cool = vec3(0.95, 0.98, 1.06);
    light *= mix(vec3(1.0), mix(cool, warm, lit), day * sky * (1.0 - rainStrength));
    // Torch light warmer (where block light is stronger than daylight).
    float torch = clamp(lm.x * 1.1 - sky * day, 0.0, 1.0);
    light *= mix(vec3(1.0), vec3(1.14, 0.97, 0.78), torch * BLOCKLIGHT_WARMTH);
    return light;
}
