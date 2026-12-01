#version 120
// Last pass: depth of field, underwater wobble, chromatic aberration, sharpening, bloom (from the screen's own
// mipmaps, nearly free), lens flare, colour grading and a soft vignette.
#include "/lib/settings.glsl"
#include "/lib/common.glsl"
uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform mat4 gbufferProjection;
uniform vec3 sunPosition;
uniform float viewWidth;
uniform float viewHeight;
uniform float near;
uniform float far;
uniform float centerDepthSmooth;
uniform int isEyeInWater;
const bool colortex0MipmapEnabled = true;
const float centerDepthHalflife = 1.2;
const vec4 colortex1ClearColor = vec4(0.0, 0.0, 0.0, 1.0);
varying vec2 uv;

float linearDepth(float d) {
    return 2.0 * near * far / (far + near - (2.0 * d - 1.0) * (far - near));
}

vec3 sampleColor(vec2 p, float lod) {
#ifdef CHROMATIC_ABERRATION
    vec2 shift = (p - 0.5) * dot(p - 0.5, p - 0.5) * 0.010;
    return vec3(texture2D(colortex0, p + shift, lod).r, texture2D(colortex0, p, lod).g, texture2D(colortex0, p - shift, lod).b);
#else
    return texture2D(colortex0, p, lod).rgb;
#endif
}

void main() {
    vec2 p = uv;
#ifdef UNDERWATER_WAVES
    if (isEyeInWater == 1) {
        p += vec2(sin(uv.y * 22.0 + frameTimeCounter * 2.1), cos(uv.x * 18.0 + frameTimeCounter * 1.7)) * 0.0022;
    }
#endif

    float lod = 0.0;
#ifdef DEPTH_OF_FIELD
    float depth = texture2D(depthtex0, p).r;
    if (depth > 0.56) {
        float focus = linearDepth(centerDepthSmooth);
        float d = linearDepth(depth);
        lod = clamp(abs(d - focus) / max(focus, 2.0) * 1.3 * DOF_STRENGTH, 0.0, 3.0);
    }
#endif
    vec3 c;
    if (lod > 0.3) {
        // Blur: four samples from a smaller mip around the pixel.
        vec2 o = exp2(lod) * 0.5 / vec2(viewWidth, viewHeight);
        c = (sampleColor(p + vec2(o.x, o.y), lod) + sampleColor(p + vec2(-o.x, o.y), lod)
           + sampleColor(p + vec2(o.x, -o.y), lod) + sampleColor(p + vec2(-o.x, -o.y), lod)) * 0.25;
    } else {
        c = sampleColor(p, 0.0);
#ifdef SHARPEN
        vec2 px = 1.0 / vec2(viewWidth, viewHeight);
        vec3 around = texture2D(colortex0, p + vec2(px.x, 0.0)).rgb + texture2D(colortex0, p - vec2(px.x, 0.0)).rgb
                    + texture2D(colortex0, p + vec2(0.0, px.y)).rgb + texture2D(colortex0, p - vec2(0.0, px.y)).rgb;
        c = max(c + (c * 4.0 - around) * 0.12, 0.0);
#endif
    }

#ifdef BLOOM
    vec3 glow = texture2D(colortex0, p, 3.0).rgb * 0.45 + texture2D(colortex0, p, 4.5).rgb * 0.35
              + texture2D(colortex0, p, 6.0).rgb * 0.20;
    // Only really bright things glow (sun, lava, torches, glowstone), not the whole sky.
    float glowLuma = dot(glow, vec3(0.299, 0.587, 0.114));
    glow *= smoothstep(0.78, 0.98, glowLuma);
    c += glow * BLOOM_STRENGTH * 0.45;
#endif

#ifdef LENS_FLARE
    vec4 sunClip = gbufferProjection * vec4(sunPosition, 1.0);
    if (sunClip.w > 0.0 && isEyeInWater == 0) {
        vec2 sunUv = sunClip.xy / sunClip.w * 0.5 + 0.5;
        if (sunUv.x > -0.1 && sunUv.x < 1.1 && sunUv.y > -0.1 && sunUv.y < 1.1) {
            // Visible = open sky at (and just around) the sun.
            float vis = 0.0;
            for (int i = 0; i < 4; i++) {
                vec2 o = vec2(i == 0 ? 0.008 : i == 1 ? -0.008 : 0.0, i == 2 ? 0.008 : i == 3 ? -0.008 : 0.0);
                vis += step(1.0, texture2D(depthtex0, clamp(sunUv + o, 0.001, 0.999)).r);
            }
            vis *= 0.25 * dayFactor() * (1.0 - rainStrength);
            float aspect = viewWidth / viewHeight;
            vec2 axis = vec2(0.5) - sunUv;
            vec3 flare = vec3(0.0);
            float sizes[5] = float[5](0.035, 0.06, 0.025, 0.09, 0.045);
            float places[5] = float[5](0.4, 0.75, 1.1, 1.45, 1.85);
            vec3 tints[5] = vec3[5](vec3(1.0, 0.6, 0.3), vec3(0.4, 0.8, 1.0), vec3(1.0, 0.9, 0.5), vec3(0.6, 0.4, 1.0), vec3(0.5, 1.0, 0.6));
            for (int i = 0; i < 5; i++) {
                vec2 center = sunUv + axis * places[i];
                float d = length((uv - center) * vec2(aspect, 1.0));
                flare += tints[i] * smoothstep(sizes[i], sizes[i] * 0.4, d) * 0.08;
            }
            float halo = length((uv - sunUv) * vec2(aspect, 1.0));
            flare += vec3(1.0, 0.85, 0.6) * smoothstep(0.03, 0.0, abs(halo - 0.32)) * 0.05;
            c += flare * vis;
        }
    }
#endif

    c *= EXPOSURE;
    c = (c - 0.5) * CONTRAST + 0.5;
    float luma = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(vec3(luma), c, SATURATION);
    c *= vec3(1.0 + WARMTH, 1.0 + WARMTH * 0.2, 1.0 - WARMTH);
#ifdef VIGNETTE
    vec2 d = uv - 0.5;
    c *= 1.0 - dot(d, d) * 0.45;
#endif
    gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
