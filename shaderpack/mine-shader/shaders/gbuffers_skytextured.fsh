#version 120
/* DRAWBUFFERS:01 */
// Sun and moon: no lightmap, a little brighter.
uniform sampler2D texture;
varying vec2 texcoord;
varying vec4 color;
void main() {
    vec4 c = texture2D(texture, texcoord) * color;
    gl_FragData[0] = vec4(c.rgb * 1.15, c.a);
    gl_FragData[1] = vec4(0.0, 0.0, 0.0, 1.0);
}
