#version 120
#include "/lib/settings.glsl"
#include "/lib/distort.glsl"
attribute vec4 mc_Entity;
varying vec2 texcoord;
varying vec4 color;
void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    color = gl_Color;
    if (mc_Entity.x == 10008.0) {
        gl_Position = vec4(10.0); // water doesn't cast shadows
        return;
    }
    vec4 pos = ftransform();
    pos.xyz = distortShadow(pos.xyz);
    gl_Position = pos;
}
