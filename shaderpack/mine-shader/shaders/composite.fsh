#version 120
// Water reflections (only runs with "Real reflections" on): each water pixel follows its reflection ray across the
// screen; where it hits something on screen, that's reflected, otherwise the sky. Plus the sun's reflection.
#include "/lib/settings.glsl"
#include "/lib/common.glsl"
uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform vec3 sunPosition;
uniform vec3 skyColor;
uniform vec3 fogColor;
uniform float viewWidth;
uniform float viewHeight;
uniform int isEyeInWater;
varying vec2 uv;
const vec4 colortex1ClearColor = vec4(0.0, 0.0, 0.0, 1.0);
// colortex1: view normal (xy), 0 = not reflective / 0.5 + sky light / 2 (z), reflectivity (w).
/* DRAWBUFFERS:0 */

vec3 toView(vec2 p, float depth) {
    vec4 v = gbufferProjectionInverse * vec4(vec3(p, depth) * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

vec3 toScreen(vec3 view) {
    vec4 c = gbufferProjection * vec4(view, 1.0);
    return c.xyz / c.w * 0.5 + 0.5;
}

void main() {
    vec3 c = texture2D(colortex0, uv).rgb;
    vec4 data = texture2D(colortex1, uv);
    float depth = texture2D(depthtex0, uv).r;
#ifdef WATER_REFLECTIONS
    if (data.b > 0.25 && depth > 0.56 && isEyeInWater == 0) {
        float skyLight = clamp((data.b - 0.5) * 2.0, 0.0, 1.0);
        vec3 view = toView(uv, depth);
        vec3 viewDir = normalize(view);
        vec3 normal = vec3(data.rg * 2.0 - 1.0, 0.0);
        normal.z = sqrt(max(1.0 - dot(normal.xy, normal.xy), 0.0));
        vec3 r = reflect(viewDir, normal);
        float fresnel = 0.02 + 0.98 * pow(1.0 - max(dot(-viewDir, normal), 0.0), 5.0);
        float reflectivity = data.a; // 1 = water, less = a puddle

        vec3 rWorld = mat3(gbufferModelViewInverse) * r;
        vec3 refl = skyGradient(rWorld, skyColor, fogColor) * mix(0.15, 1.0, skyLight) * mix(0.25, 1.0, dayFactor());
        float hitFade = 0.0;

        // March along the ray in view space, steps growing with distance; dithered to hide banding.
        float dither = hash12(gl_FragCoord.xy + fract(frameTimeCounter) * 61.0);
        vec3 stride = r * max(0.4, -view.z * 0.04);
        vec3 pos = view + stride * dither;
        for (int i = 0; i < SSR_STEPS; i++) {
            pos += stride;
            vec3 s = toScreen(pos);
            if (s.x < 0.0 || s.x > 1.0 || s.y < 0.0 || s.y > 1.0 || s.z > 1.0) break;
            float sceneDepth = texture2D(depthtex1, s.xy).r;
            if (sceneDepth < 0.56 || sceneDepth >= 1.0) { stride *= 1.3; continue; }
            float diff = toView(s.xy, sceneDepth).z - pos.z;
            if (diff > 0.0 && diff < length(stride) * 2.0 + 0.4) {
                // Refine between the last two steps.
                vec3 lo = pos - stride;
                vec3 hi = pos;
                for (int j = 0; j < 4; j++) {
                    vec3 mid = (lo + hi) * 0.5;
                    vec3 ms = toScreen(mid);
                    if (toView(ms.xy, texture2D(depthtex1, ms.xy).r).z - mid.z > 0.0) hi = mid; else lo = mid;
                }
                s = toScreen(hi);
                vec2 edge = smoothstep(0.0, 0.08, s.xy) * smoothstep(1.0, 0.92, s.xy);
                hitFade = edge.x * edge.y;
                refl = mix(refl, texture2D(colortex0, s.xy).rgb, hitFade);
                break;
            }
            stride *= 1.3;
        }

        // The sun's reflection (only when nothing on screen is in the way).
        float sun = pow(max(dot(r, normalize(sunPosition)), 0.0), 400.0) * 6.0 + pow(max(dot(r, normalize(sunPosition)), 0.0), 40.0) * 0.25;
        refl += vec3(1.0, 0.9, 0.75) * sun * dayFactor() * (1.0 - rainStrength) * skyLight * (1.0 - hitFade);

        c = mix(c, refl, clamp(fresnel * 0.85 + 0.25, 0.0, 1.0) * reflectivity)
          + vec3(1.0, 0.9, 0.75) * sun * 0.15 * skyLight * dayFactor() * (1.0 - hitFade) * reflectivity;
    }
#endif
    gl_FragData[0] = vec4(c, 1.0);
}
