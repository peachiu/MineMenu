#version 120
// Vanilla's block clouds: kept with Cloud style = Vanilla, hidden when mine-shader draws its own (or none).
/* DRAWBUFFERS:01 */
#include "/lib/settings.glsl"
uniform sampler2D texture;
varying vec2 texcoord;
varying vec4 color;
void main() {
#if CLOUD_STYLE != 0
    discard;
#endif
    vec4 c = texture2D(texture, texcoord) * color;
    if (c.a < 0.01) discard;
    gl_FragData[0] = c;
    gl_FragData[1] = vec4(0.0, 0.0, 0.0, 1.0);
}
