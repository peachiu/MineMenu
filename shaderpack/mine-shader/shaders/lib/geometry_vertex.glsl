// Shared vertex shader for everything lit by the world: terrain, water, entities, hand, block entities...
// Defines before including: TERRAIN (waving plants), WATER (waves).
#include "/lib/settings.glsl"
#include "/lib/distort.glsl"

attribute vec4 mc_Entity;
attribute vec4 mc_midTexCoord;

uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
uniform vec3 shadowLightPosition;
uniform vec3 cameraPosition;
uniform float frameTimeCounter;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 color;
varying float NdotL;
varying vec3 shadowPos;
varying float fogDepth;
varying float blockId;
varying vec3 viewPosition;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    color = gl_Color;
    blockId = mc_Entity.x;

    vec4 viewPos = gl_ModelViewMatrix * gl_Vertex;
    vec4 playerPos = gbufferModelViewInverse * viewPos;
    vec3 worldPos = playerPos.xyz + cameraPosition;

#if defined(TERRAIN) && (defined(WAVING_PLANTS) || defined(WAVING_LEAVES))
    float t = frameTimeCounter;
    float top = float(gl_MultiTexCoord0.t < mc_midTexCoord.t);
#ifdef WAVING_PLANTS
    if (mc_Entity.x == 10001.0 || mc_Entity.x == 10003.0) {
        float amount = mc_Entity.x == 10003.0 ? 1.0 : top;
        playerPos.x += sin(t * 1.7 + worldPos.x * 0.6 + worldPos.z * 0.3) * 0.07 * amount;
        playerPos.z += cos(t * 1.3 + worldPos.z * 0.6 + worldPos.x * 0.2) * 0.05 * amount;
    }
#endif
#ifdef WAVING_LEAVES
    if (mc_Entity.x == 10002.0) {
        playerPos.x += sin(t * 1.1 + worldPos.x * 0.8 + worldPos.y * 0.5) * 0.025;
        playerPos.y += sin(t * 1.4 + worldPos.z * 0.7) * 0.015;
        playerPos.z += cos(t * 1.2 + worldPos.z * 0.8 + worldPos.y * 0.4) * 0.025;
    }
#endif
#endif

#if defined(WATER) && WATER_STYLE >= 1
    if (mc_Entity.x == 10008.0) {
        float wave = sin(frameTimeCounter * 1.6 + worldPos.x * 0.7 + worldPos.z * 0.45) * 0.035
                   + sin(frameTimeCounter * 2.3 - worldPos.z * 0.9 + worldPos.x * 0.3) * 0.02;
        playerPos.y += wave - 0.04;
    }
#endif

    viewPos = gbufferModelView * playerPos;
    gl_Position = gl_ProjectionMatrix * viewPos;
    viewPosition = viewPos.xyz;
    fogDepth = length(playerPos.xyz);

    vec3 normal = normalize(gl_NormalMatrix * gl_Normal);
    NdotL = dot(normal, normalize(shadowLightPosition));

#ifdef SHADOWS
    // Pushed a little along the normal (bigger far away) so surfaces don't shadow themselves.
    vec3 worldNormal = mat3(gbufferModelViewInverse) * normal;
    vec4 shadowPlayer = playerPos + vec4(worldNormal * (0.04 + fogDepth * 0.0015), 0.0);
    vec4 shadowClip = shadowProjection * (shadowModelView * shadowPlayer);
    shadowPos = distortShadow(shadowClip.xyz) * 0.5 + 0.5;
#else
    shadowPos = vec3(0.0);
#endif
}
