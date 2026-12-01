// Shadow map distortion: more detail near the player, so a small shadow map still looks sharp up close.
vec3 distortShadow(vec3 pos) {
    float factor = length(pos.xy) * 0.88 + 0.12;
    return vec3(pos.xy / factor, pos.z * 0.25);
}
