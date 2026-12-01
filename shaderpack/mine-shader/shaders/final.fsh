#version 120
// Bloom (from the screen's own mipmaps, nearly free), colour grading and a soft vignette.
#include "/lib/settings.glsl"
uniform sampler2D colortex0;
const bool colortex0MipmapEnabled = true;
varying vec2 uv;
void main() {
    vec3 c = texture2D(colortex0, uv).rgb;
#ifdef BLOOM
    vec3 glow = texture2D(colortex0, uv, 3.0).rgb * 0.45 + texture2D(colortex0, uv, 4.5).rgb * 0.35
              + texture2D(colortex0, uv, 6.0).rgb * 0.20;
    // Only really bright things glow (sun, lava, torches, glowstone), not the whole sky.
    float glowLuma = dot(glow, vec3(0.299, 0.587, 0.114));
    glow *= smoothstep(0.78, 0.98, glowLuma);
    c += glow * BLOOM_STRENGTH * 0.45;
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
