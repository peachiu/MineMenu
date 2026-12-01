#version 120
/* DRAWBUFFERS:01 */
// Particles, sun, moon, clouds...: the texture as it is, lit by the vanilla lightmap.
uniform sampler2D texture;
uniform sampler2D lightmap;
uniform int renderStage;
varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 color;
void main() {
    vec4 c = texture2D(texture, texcoord) * color;
    if (c.a < 0.01) discard;
    gl_FragData[0] = vec4(c.rgb * texture2D(lightmap, lmcoord).rgb, c.a);
    gl_FragData[1] = vec4(0.0, 0.0, 0.0, 1.0);
}
