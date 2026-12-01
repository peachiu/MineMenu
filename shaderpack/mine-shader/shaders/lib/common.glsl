// Shared helpers: time of day, noise. Safe to include more than once.
#ifndef MINE_COMMON
#define MINE_COMMON

uniform float sunAngle;
uniform float rainStrength;
uniform float frameTimeCounter;

// 1 at day, 0 at night (smooth at sunrise and sunset).
float dayFactor() {
    return clamp(sin(sunAngle * 6.2831853) * 3.0, 0.0, 1.0);
}

float nightFactor() {
    return clamp(-sin(sunAngle * 6.2831853) * 3.0, 0.0, 1.0);
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float hash11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

float valueNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash12(i);
    float b = hash12(i + vec2(1.0, 0.0));
    float c = hash12(i + vec2(0.0, 1.0));
    float d = hash12(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float sum = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 5; i++) {
        sum += valueNoise(p) * amp;
        p = p * 2.03 + vec2(1.7, 9.2);
        amp *= 0.5;
    }
    return sum;
}

// Sky colour in a direction (world space, y up): used for reflections.
vec3 skyGradient(vec3 dir, vec3 skyColor, vec3 fogColor) {
    return mix(fogColor, skyColor, smoothstep(-0.05, 0.4, dir.y));
}

#endif
