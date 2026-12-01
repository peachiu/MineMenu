#version 120
// Sky: vanilla colours with a soft glow towards the horizon and around the sun.
#include "/lib/settings.glsl"
uniform vec3 fogColor;
uniform vec3 sunPosition;
uniform mat4 gbufferModelView;
uniform int renderStage;
uniform float rainStrength;
varying vec4 color;
varying vec3 viewPos;
void main() {
    vec3 c = color.rgb;
    if (renderStage == MC_RENDER_STAGE_SKY) {
        vec3 dir = normalize(viewPos);
        vec3 up = normalize(gbufferModelView[1].xyz);
        float height = dot(dir, up);
        c = mix(fogColor, c, smoothstep(-0.05, 0.35, height));
        float sun = max(dot(dir, normalize(sunPosition)), 0.0);
        c += vec3(1.0, 0.8, 0.55) * pow(sun, 12.0) * 0.25 * SUN_WARMTH * 2.0 * (1.0 - rainStrength);
    }
    gl_FragData[0] = vec4(c, color.a);
}
