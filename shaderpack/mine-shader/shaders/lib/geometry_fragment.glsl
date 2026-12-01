// Shared fragment shader for lit geometry. Defines: TERRAIN, WATER, ENTITIES (hurt/flash colour).
// Writes colortex0 (colour) and colortex1 (water normal + mask, used by the reflections pass).
#include "/lib/settings.glsl"
#include "/lib/lighting.glsl"

uniform sampler2D texture;
uniform vec3 fogColor;
uniform vec3 skyColor;
uniform float far;
uniform float wetness;
uniform int isEyeInWater;
uniform vec4 entityColor;
uniform vec3 sunPosition;
uniform mat4 gbufferModelViewInverse;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 color;
varying float NdotL;
varying vec3 shadowPos;
varying float fogDepth;
varying float blockId;
varying vec3 viewPosition;
varying vec3 viewNormal;
varying vec3 worldPosition;

// The block id arrives interpolated (10008.0 can come out as 10007.9995): compare with a margin.
bool isBlock(float id) {
    return abs(blockId - id) < 0.5;
}

float caustic(vec2 p) {
    float t = frameTimeCounter * 0.8;
    float a = sin(p.x * 1.7 + t + sin(p.y * 1.3 - t * 0.7) * 1.5);
    float b = sin(p.y * 1.9 - t * 1.1 + sin(p.x * 1.1 + t * 0.5) * 1.5);
    return pow(clamp(1.0 - abs(a + b) * 0.5, 0.0, 1.0), 4.0);
}

void main() {
    vec4 albedo = texture2D(texture, texcoord) * color;
#ifdef ENTITIES
    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);
#endif
    if (albedo.a < 0.1) discard;

    vec3 normal = normalize(viewNormal);
    vec3 viewDir = normalize(viewPosition);
    float skyLight = clamp(lmcoord.y * 1.07 - 0.03, 0.0, 1.0);
    vec3 rgb = albedo.rgb * shade(lmcoord, NdotL, shadowPos);
    float alpha = albedo.a;
    float day = dayFactor();
    vec4 waterData = vec4(0.0, 0.0, 0.0, 1.0);

#if defined(TERRAIN) && defined(GLOWING_ORES)
    // Glowing blocks: ore specks (the coloured pixels), lava, torches, lamps (their bright pixels).
    float luma = dot(albedo.rgb, vec3(0.299, 0.587, 0.114));
    if (isBlock(10020.0)) {
        float sat = max(albedo.r, max(albedo.g, albedo.b)) - min(albedo.r, min(albedo.g, albedo.b));
        rgb += albedo.rgb * smoothstep(0.15, 0.35, sat) * 0.55 * GLOW_STRENGTH;
    } else if (isBlock(10021.0)) {
        rgb = max(rgb, albedo.rgb * smoothstep(0.45, 0.9, luma) * 1.25 * GLOW_STRENGTH);
    } else if (isBlock(10005.0)) {
        rgb = max(rgb, albedo.rgb * 1.2 * GLOW_STRENGTH);
    }
#endif

#if defined(TERRAIN) && defined(RAIN_PUDDLES)
    // Rain: wet ground is darker; flat ground gets puddles that reflect the sky and the sun.
    vec3 worldNormal = mat3(gbufferModelViewInverse) * normal;
    if (wetness > 0.01 && worldNormal.y > 0.9) {
        float wet = wetness * skyLight * skyLight;
        float puddle = smoothstep(0.48, 0.62, valueNoise(worldPosition.xz * 0.35) * 0.7 + valueNoise(worldPosition.xz * 1.3) * 0.3) * wet;
        rgb *= 1.0 - wet * 0.25 - puddle * 0.35;
#ifdef WATER_REFLECTIONS
        // The reflections pass mirrors the world in the puddle.
        if (puddle > 0.05) waterData = vec4(normal.xy * 0.5 + 0.5, 0.5 + 0.5 * skyLight, puddle * 0.75);
#else
        vec3 r = reflect(viewDir, normal);
        vec3 rWorld = mat3(gbufferModelViewInverse) * r;
        float fresnel = 0.04 + 0.96 * pow(1.0 - abs(dot(-viewDir, normal)), 5.0);
        vec3 refl = skyGradient(rWorld, skyColor, fogColor) * texture2D(lightmap, lmcoord).rgb;
        rgb = mix(rgb, refl, clamp(0.3 + fresnel, 0.0, 1.0) * puddle * 0.8);
#endif
    }
#endif

#if defined(CAUSTICS) && !defined(WATER)
    // Under water: moving light patterns on everything lit by the sky.
    if (isEyeInWater == 1) {
        rgb *= 1.0 + caustic((worldPosition.xz + worldPosition.y * 0.3) * 3.2) * 0.7 * skyLight * mix(0.3, 1.0, day);
    }
#endif

#ifdef WATER
    if (isBlock(10008.0)) {
        // Water: a bit clearer and bluer, with the sky reflected at grazing angles and a sun glint.
        float facing = abs(dot(viewDir, normal));
        float fresnel = pow(1.0 - facing, 3.0);
#if WATER_STYLE == 0
        alpha = 0.75;
#else
#ifdef WATER_REFLECTIONS
        // The reflections pass (composite) adds the world, the sky and the sun on top.
        alpha = mix(0.6, 0.9, fresnel);
        rgb *= 0.75;
#else
        rgb = mix(rgb, skyColor * texture2D(lightmap, lmcoord).rgb * 1.2, fresnel * 0.7 * skyLight);
        alpha = mix(0.55, 0.92, fresnel);
#if WATER_STYLE == 2
        vec3 halfway = normalize(normalize(sunPosition) - viewDir);
        float glint = pow(max(dot(halfway, normal), 0.0), 180.0);
        rgb += vec3(1.0, 0.95, 0.85) * glint * 1.5 * day * skyLight * (1.0 - rainStrength);
#endif
#endif
#endif
        // For the reflections pass: view normal (xy), water + sky light (z).
        waterData = vec4(normal.xy * 0.5 + 0.5, 0.5 + 0.5 * skyLight, 1.0);
    }
#endif

    // Fog: like vanilla, a touch smoother; thicker in rain and under water.
    float fogEnd = isEyeInWater == 1 ? 24.0 : far;
    float density = FOG_DENSITY * (1.0 + rainStrength * 0.6);
    float fog = clamp((fogDepth - fogEnd * (1.0 - 0.35 * density)) / (fogEnd * 0.35 * density), 0.0, 1.0);
    rgb = mix(rgb, fogColor, fog * fog);

    gl_FragData[0] = vec4(rgb, alpha);
    gl_FragData[1] = waterData;
}
