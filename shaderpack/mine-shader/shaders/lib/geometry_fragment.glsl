// Shared fragment shader for lit geometry. Defines: WATER, ENTITIES (hurt/flash colour), NO_LIGHTMAP_SHADE.
#include "/lib/settings.glsl"
#include "/lib/lighting.glsl"

uniform sampler2D texture;
uniform vec3 fogColor;
uniform vec3 skyColor;
uniform float far;
uniform int isEyeInWater;
uniform vec4 entityColor;
uniform vec3 sunPosition;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 color;
varying float NdotL;
varying vec3 shadowPos;
varying float fogDepth;
varying float blockId;
varying vec3 viewPosition;

void main() {
    vec4 albedo = texture2D(texture, texcoord) * color;
#ifdef ENTITIES
    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);
#endif
    if (albedo.a < 0.1) discard;

    vec3 rgb = albedo.rgb * shade(lmcoord, NdotL, shadowPos);
    float alpha = albedo.a;

#ifdef WATER
    if (blockId == 10008.0) {
        // Water: a bit clearer and bluer, with the sky reflected at grazing angles and a sun glint.
        vec3 viewDir = normalize(viewPosition);
        float facing = abs(dot(viewDir, normalize(gl_NormalMatrix * vec3(0.0, 1.0, 0.0))));
        float fresnel = pow(1.0 - facing, 3.0);
#if WATER_STYLE == 0
        alpha = 0.75;
#else
        float skyLight = clamp(lmcoord.y * 1.07 - 0.03, 0.0, 1.0);
        rgb = mix(rgb, skyColor * texture2D(lightmap, lmcoord).rgb * 1.2, fresnel * 0.7 * skyLight);
        alpha = mix(0.55, 0.92, fresnel);
#if WATER_STYLE == 2
        vec3 halfway = normalize(normalize(sunPosition) - viewDir);
        float glint = pow(max(dot(halfway, normalize(gl_NormalMatrix * vec3(0.0, 1.0, 0.0))), 0.0), 180.0);
        rgb += vec3(1.0, 0.95, 0.85) * glint * 1.5 * dayFactor() * skyLight * (1.0 - rainStrength);
#endif
#endif
    }
#endif

    // Fog: like vanilla, a touch smoother; thicker in rain and under water.
    float fogEnd = isEyeInWater == 1 ? 24.0 : far;
    float density = FOG_DENSITY * (1.0 + rainStrength * 0.6);
    float fog = clamp((fogDepth - fogEnd * (1.0 - 0.35 * density)) / (fogEnd * 0.35 * density), 0.0, 1.0);
    rgb = mix(rgb, fogColor, fog * fog);

    gl_FragData[0] = vec4(rgb, alpha);
}
