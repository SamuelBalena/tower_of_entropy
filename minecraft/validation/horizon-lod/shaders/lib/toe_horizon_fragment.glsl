#include "/lib/options.glsl"
#include "/lib/atmosphere.glsl"

uniform mat4 gbufferModelViewInverse;

in vec4 lodColor;
in vec3 lodViewPos;
in vec3 lodNormal;
in vec2 lodLight;
#ifdef TOE_HORIZON_WATER
flat in int lodMaterial;
#endif

/* DRAWBUFFERS:0 */
void main() {
    vec3 normal = normalize(lodNormal);
    vec3 viewRay = normalize(lodViewPos);
    vec3 worldRay = mat3(gbufferModelViewInverse) * viewRay;
    vec3 up = vec3(gbufferModelViewInverse[0].y, gbufferModelViewInverse[1].y, gbufferModelViewInverse[2].y);
    vec3 sun = normalize(sunPosition);
    float elevation = dot(up, sun);
    float day = smoothstep(-0.14, 0.16, elevation);
    float sky = lodLight.y * lodLight.y;
    float facingSky = dot(normal, up) * 0.5 + 0.5;

    vec3 skylight = mix(vec3(0.23, 0.34, 0.58), vec3(0.62, 0.74, 0.91), day);
    skylight = mix(skylight, vec3(0.52, 0.61, 0.68), rainStrength * day);
    vec3 ambient = vec3(0.14, 0.15, 0.18) + skylight * sky * mix(0.46, 0.72, facingSky);
    float sunlit = max(dot(normal, sun), 0.0) * smoothstep(0.015, 0.26, elevation);
    sunlit *= smoothstep(0.42, 0.92, lodLight.y) * (1.0 - rainStrength * 0.88);
    vec3 emitted = vec3(1.18, 0.83, 0.49) * lodLight.x * lodLight.x * (1.0 - 0.36 * day * sky);
    vec3 energy = ambient + sunTint() * sunlit * 0.70 + emitted;
    vec3 color = lodColor.rgb * energy / (1.0 + 0.20 * max(energy - 1.0, vec3(0.0)));
#ifdef TOE_HORIZON_WATER
    if (lodMaterial == DH_BLOCK_WATER) {
        float cosine = clamp(abs(dot(viewRay, normal)), 0.0, 1.0);
        float fresnel = 0.0204 + 0.9796 * pow(1.0 - cosine, 5.0);
        vec3 reflection = mat3(gbufferModelViewInverse) * reflect(viewRay, normal);
        float waterDay = smoothstep(-0.16, 0.27, elevation);
        vec3 scattering = mix(vec3(0.018, 0.073, 0.105), vec3(0.036, 0.31, 0.37), waterDay);
        scattering *= 0.36 + 0.64 * lodLight.y;
        color = mix(color, scattering, 0.78);
        color = mix(color, skyGradient(reflection), fresnel * (0.26 + 0.74 * lodLight.y) * 0.86);
    }
#endif
    float distanceToEye = length(lodViewPos);
    float fog = 1.0 - exp(-distanceToEye * mix(0.00060, 0.00170, rainStrength));
    vec3 haze = mix(fogColor, horizonColor(), 0.25 * (1.0 - rainStrength));
    haze = mix(haze, skyGradient(worldRay), 0.15);
    gl_FragData[0] = vec4(mix(color, haze, fog), lodColor.a);
}
