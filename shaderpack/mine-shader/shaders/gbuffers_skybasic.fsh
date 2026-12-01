#version 120
// Sky: vanilla colours with a soft glow towards the horizon and around the sun, plus mine-shader's clouds,
// northern lights, shooting stars and twinkling stars.
/* DRAWBUFFERS:01 */
#include "/lib/settings.glsl"
#include "/lib/sky.glsl"
uniform vec3 fogColor;
uniform vec3 skyColor;
uniform vec3 sunPosition;
uniform mat4 gbufferModelViewInverse;
uniform int renderStage;
varying vec4 color;
varying vec3 viewPos;
void main() {
    vec3 c = color.rgb;
    float a = color.a;
    vec3 dir = normalize(mat3(gbufferModelViewInverse) * viewPos);
    vec3 sunDir = normalize(mat3(gbufferModelViewInverse) * sunPosition);
    if (renderStage == MC_RENDER_STAGE_STARS) {
#ifdef STAR_TWINKLE
        float h = hash12(floor(dir.xz * 400.0 + dir.y * 97.0));
        c *= 0.55 + 0.6 * (0.5 + 0.5 * sin(frameTimeCounter * (2.0 + h * 5.0) + h * 40.0));
#endif
#if CLOUD_STYLE == 1
        c *= 1.0 - clouds(dir, sunDir).x; // stars behind clouds
#endif
    } else if (renderStage == MC_RENDER_STAGE_SKY) {
        c = mix(fogColor, c, smoothstep(-0.05, 0.35, dir.y));
        float sun = max(dot(dir, sunDir), 0.0);
        c += vec3(1.0, 0.8, 0.55) * pow(sun, 12.0) * 0.25 * SUN_WARMTH * 2.0 * (1.0 - rainStrength);
        float night = nightFactor() * (1.0 - rainStrength);
#ifdef AURORA
        if (night > 0.0) c += aurora(dir) * night;
#endif
#ifdef SHOOTING_STARS
        if (night > 0.0) c += vec3(1.0, 0.95, 0.85) * shootingStar(dir) * night * 1.5;
#endif
#if CLOUD_STYLE == 1
        vec2 cl = clouds(dir, sunDir);
        c = mix(c, cloudColor(cl, dir, sunDir, skyColor, fogColor), cl.x * 0.92);
#endif
    }
    gl_FragData[0] = vec4(c, a);
    gl_FragData[1] = vec4(0.0, 0.0, 0.0, 1.0);
}
