// Shared vertex shader for everything lit by the world: terrain, water, entities, hand, block entities...
// Defines before including: TERRAIN (waving plants, lava, lily pads), WATER (waves).
#include "/lib/settings.glsl"
#include "/lib/common.glsl"
#include "/lib/distort.glsl"

attribute vec4 mc_Entity;
attribute vec4 mc_midTexCoord;

uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
uniform vec3 shadowLightPosition;
uniform vec3 cameraPosition;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 color;
varying float NdotL;
varying vec3 shadowPos;
varying float fogDepth;
varying float blockId;
varying vec3 viewPosition;
varying vec3 viewNormal;
varying vec3 worldPosition;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    color = gl_Color;
    blockId = mc_Entity.x;

    vec4 viewPos = gl_ModelViewMatrix * gl_Vertex;
    vec4 playerPos = gbufferModelViewInverse * viewPos;
    vec3 worldPos = playerPos.xyz + cameraPosition;
    float t = frameTimeCounter;

#ifdef TERRAIN
    float top = float(gl_MultiTexCoord0.t < mc_midTexCoord.t);
    float wind = WIND_STRENGTH * (1.0 + rainStrength * 0.8);
#ifdef WAVING_PLANTS
    if (mc_Entity.x == 10001.0 || mc_Entity.x == 10003.0) {
        float amount = (mc_Entity.x == 10003.0 ? 1.0 : top) * wind;
        float gust = sin(t * 0.6 + worldPos.x * 0.05 + worldPos.z * 0.04) * 0.5 + 0.5;
        playerPos.x += (sin(t * 1.7 + worldPos.x * 0.6 + worldPos.z * 0.3) * 0.07 + gust * 0.04) * amount;
        playerPos.z += (cos(t * 1.3 + worldPos.z * 0.6 + worldPos.x * 0.2) * 0.05 + gust * 0.02) * amount;
    }
#endif
#ifdef WAVING_LEAVES
    if (mc_Entity.x == 10002.0) {
        playerPos.x += sin(t * 1.1 + worldPos.x * 0.8 + worldPos.y * 0.5) * 0.025 * wind;
        playerPos.y += sin(t * 1.4 + worldPos.z * 0.7) * 0.015 * wind;
        playerPos.z += cos(t * 1.2 + worldPos.z * 0.8 + worldPos.y * 0.4) * 0.025 * wind;
    }
#endif
#ifdef WAVING_EXTRAS
    if (mc_Entity.x == 10005.0 && gl_Normal.y > 0.5) { // lava: slow heavy waves on top
        playerPos.y += (sin(t * 0.8 + worldPos.x * 0.9 + worldPos.z * 0.4) * 0.03
                      + sin(t * 1.1 - worldPos.z * 0.7) * 0.02) - 0.05;
    }
    if (mc_Entity.x == 10006.0) { // lily pads bob on the water
        playerPos.y += sin(t * 1.5 + worldPos.x * 0.5 + worldPos.z * 0.7) * 0.025 * WAVE_HEIGHT;
    }
#endif
#endif

#if defined(WATER) && WATER_STYLE >= 1
    if (mc_Entity.x == 10008.0) {
        float s = t * WAVE_SPEED;
        float wave = sin(s * 1.6 + worldPos.x * 0.7 + worldPos.z * 0.45) * 0.035
                   + sin(s * 2.3 - worldPos.z * 0.9 + worldPos.x * 0.3) * 0.02
                   + sin(s * 3.1 + worldPos.x * 1.7 - worldPos.z * 1.3) * 0.008;
        playerPos.y += (wave - 0.04) * WAVE_HEIGHT;
    }
#endif

    viewPos = gbufferModelView * playerPos;
    gl_Position = gl_ProjectionMatrix * viewPos;
    viewPosition = viewPos.xyz;
    worldPosition = playerPos.xyz + cameraPosition;
    fogDepth = length(playerPos.xyz);

    vec3 normal = normalize(gl_NormalMatrix * gl_Normal);
    viewNormal = normal;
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
