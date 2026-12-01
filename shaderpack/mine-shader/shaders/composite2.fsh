#version 120
// Motion blur (composite2): each pixel is blurred along how far it moved on screen since the last frame (camera movement).
#include "/lib/settings.glsl"
uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform mat4 gbufferPreviousModelView;
uniform mat4 gbufferPreviousProjection;
uniform vec3 cameraPosition;
uniform vec3 previousCameraPosition;
varying vec2 uv;
/* DRAWBUFFERS:0 */
void main() {
    vec3 c = texture2D(colortex0, uv).rgb;
#ifdef MOTION_BLUR
    float depth = texture2D(depthtex0, uv).r;
    if (depth > 0.56) { // not the hand
        vec4 view = gbufferProjectionInverse * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
        view /= view.w;
        vec4 world = gbufferModelViewInverse * view;
        world.xyz += cameraPosition - previousCameraPosition;
        vec4 prev = gbufferPreviousProjection * (gbufferPreviousModelView * world);
        vec2 prevUv = prev.xy / prev.w * 0.5 + 0.5;
        vec2 velocity = (uv - prevUv) * MOTION_BLUR_STRENGTH;
        float len = length(velocity);
        if (len > 0.0008) {
            velocity *= min(len, 0.04) / len;
            vec3 sum = c;
            for (int i = 1; i < MOTION_BLUR_SAMPLES; i++) {
                sum += texture2D(colortex0, clamp(uv - velocity * (float(i) / float(MOTION_BLUR_SAMPLES) - 0.5), 0.001, 0.999)).rgb;
            }
            c = sum / float(MOTION_BLUR_SAMPLES);
        }
    }
#endif
    gl_FragData[0] = vec4(c, 1.0);
}
