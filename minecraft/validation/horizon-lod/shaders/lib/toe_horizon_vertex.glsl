out vec4 lodColor;
out vec3 lodViewPos;
out vec3 lodNormal;
out vec2 lodLight;
#ifdef TOE_HORIZON_WATER
flat out int lodMaterial;
#endif

void main() {
    vec4 position = gl_ModelViewMatrix * gl_Vertex;
    lodColor = gl_Color;
    lodViewPos = position.xyz;
    lodNormal = normalize(gl_NormalMatrix * gl_Normal);
    // Oculus supplies lightmap texel centers on the DH path.
    lodLight = clamp((gl_MultiTexCoord2.xy * 16.0 - 0.5) / 15.0, 0.0, 1.0);
#ifdef TOE_HORIZON_WATER
    lodMaterial = dhMaterialId;
#endif
    gl_Position = gl_ProjectionMatrix * position;
}
