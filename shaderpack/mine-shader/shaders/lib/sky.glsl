// The sky's own effects: soft animated clouds, northern lights, shooting stars. dir = world direction (y up).
#include "/lib/common.glsl"

// Cloud cover in a direction (0..1) and how lit it is from the sun side (0..1).
vec2 clouds(vec3 dir, vec3 sunDir) {
    if (dir.y < 0.0) return vec2(0.0);
    vec2 p = dir.xz / (dir.y + 0.08) * 1.1 + vec2(frameTimeCounter * 0.010, frameTimeCounter * 0.004) * CLOUD_SPEED;
    float cover = 1.0 - CLOUD_AMOUNT - rainStrength * 0.25;
    float n = fbm(p * 1.4);
    float density = smoothstep(cover, cover + 0.22, n) * smoothstep(0.0, 0.12, dir.y);
    // A second look a little towards the sun: thick there = this side is in shade (the "3D" look).
    float towards = fbm(p * 1.4 + normalize(sunDir.xz + 0.0001) * 0.09);
    float lit = 1.0 - smoothstep(cover, cover + 0.4, towards) * 0.55;
    return vec2(density, lit);
}

vec3 cloudColor(vec2 c, vec3 dir, vec3 sunDir, vec3 skyCol, vec3 fogCol) {
    float day = dayFactor();
    float sunSide = pow(max(dot(dir, sunDir), 0.0), 6.0);
    vec3 shadeCol = mix(vec3(0.55, 0.6, 0.7), fogCol, 0.35);
    vec3 litCol = mix(vec3(1.0, 0.98, 0.94), fogCol * 1.3, 0.25) + vec3(1.0, 0.85, 0.6) * sunSide * 0.5;
    vec3 col = mix(shadeCol, litCol, c.y) * mix(0.09, 1.0, day);
    return mix(col, col * 0.55 + skyCol * 0.2, rainStrength);
}

vec3 aurora(vec3 dir) {
    if (dir.y < 0.04) return vec3(0.0);
    vec3 sum = vec3(0.0);
    float t = frameTimeCounter * 0.04;
    for (int i = 0; i < 6; i++) {
        float layer = float(i) / 6.0;
        vec2 p = dir.xz / (dir.y + 0.2) * (0.9 + layer * 0.25);
        float warp = valueNoise(p * 0.7 + vec2(t, -t * 0.6)) * 2.5;
        float band = valueNoise(vec2(p.x * 0.6 + warp, p.y * 0.12 + t * 0.5));
        float ribbon = pow(1.0 - abs(band * 2.0 - 1.0), 10.0);
        vec3 col = mix(vec3(0.15, 1.0, 0.45), vec3(0.6, 0.25, 1.0), layer);
        sum += col * ribbon * (1.0 - layer * 0.6);
    }
    return sum / 6.0 * 1.6 * smoothstep(0.04, 0.35, dir.y) * AURORA_BRIGHTNESS;
}

float shootingStar(vec3 dir) {
    float slot = floor(frameTimeCounter / 5.0);
    float local = fract(frameTimeCounter / 5.0) * 5.0;
    if (hash11(slot) > 0.55 || local > 0.9) return 0.0;
    vec3 a = normalize(vec3(hash11(slot + 1.3) * 2.0 - 1.0, 0.45 + hash11(slot + 2.7) * 0.5, hash11(slot + 4.1) * 2.0 - 1.0));
    vec3 b = normalize(a + vec3(hash11(slot + 5.9) - 0.5, -0.45, hash11(slot + 7.3) - 0.5) * 0.7);
    float p = local / 0.9;
    vec3 head = normalize(mix(a, b, p));
    vec3 tail = normalize(mix(a, b, max(p - 0.22, 0.0)));
    vec3 seg = head - tail;
    float h = clamp(dot(dir - tail, seg) / max(dot(seg, seg), 1e-6), 0.0, 1.0);
    float dist = length(dir - tail - seg * h);
    return smoothstep(0.0025, 0.0, dist) * h * h * sin(p * 3.1416);
}
