#version 120
// Sun rays (only runs with "Sun rays" on): from each pixel towards the sun (or moon), count how much open sky is
// on the way; light shafts shine through trees and gaps.
#include "/lib/settings.glsl"
#include "/lib/common.glsl"
uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform mat4 gbufferProjection;
uniform vec3 shadowLightPosition;
uniform vec3 sunPosition;
uniform float viewWidth;
uniform float viewHeight;
uniform ivec2 eyeBrightnessSmooth;
uniform int isEyeInWater;
varying vec2 uv;
/* DRAWBUFFERS:0 */
void main() {
    vec3 c = texture2D(colortex0, uv).rgb;
#ifdef GOD_RAYS
    vec4 clip = gbufferProjection * vec4(shadowLightPosition, 1.0);
    float facing = -normalize(shadowLightPosition).z; // 1 = looking straight at it
    float outside = float(eyeBrightnessSmooth.y) / 240.0;
    if (clip.w > 0.0 && facing > 0.0 && outside > 0.05) {
        vec2 lightUv = clip.xy / clip.w * 0.5 + 0.5;
        vec2 delta = (lightUv - uv) / float(GOD_RAYS_SAMPLES) * 0.9;
        float dither = hash12(gl_FragCoord.xy + fract(frameTimeCounter) * 37.0);
        vec2 p = uv + delta * dither;
        float sum = 0.0;
        float weight = 1.0;
        for (int i = 0; i < GOD_RAYS_SAMPLES; i++) {
            vec2 q = clamp(p, 0.001, 0.999);
            sum += step(1.0, texture2D(depthtex0, q).r) * weight;
            weight *= 0.97;
            p += delta;
        }
        sum /= float(GOD_RAYS_SAMPLES);
        float aspect = viewWidth / viewHeight;
        float dist = length((uv - lightUv) * vec2(aspect, 1.0));
        float falloff = exp(-dist * 2.2);
        bool isSun = dot(normalize(shadowLightPosition), normalize(sunPosition)) > 0.0;
        vec3 col = isSun ? vec3(1.0, 0.82, 0.55) : vec3(0.35, 0.45, 0.7) * 0.35;
        float amount = sum * falloff * facing * facing * GOD_RAYS_STRENGTH * (1.0 - rainStrength * 0.8) * outside;
        if (isEyeInWater == 1) amount *= 0.4;
        c += col * amount * 0.9;
    }
#endif
    gl_FragData[0] = vec4(c, 1.0);
}
