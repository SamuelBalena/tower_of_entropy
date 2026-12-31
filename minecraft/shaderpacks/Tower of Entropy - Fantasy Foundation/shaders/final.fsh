#version 330 compatibility
#include "/lib/options.glsl"
#include "/lib/dungeon_profile.glsl"
uniform sampler2D colortex0, depthtex0;
uniform mat4 gbufferProjectionInverse;
uniform int isEyeInWater;
uniform float toeOverworld;
uniform float rainStrength;
uniform vec3 sunPosition;
uniform mat4 gbufferModelViewInverse;
varying vec2 uv;
#if ANTIALIASING == 1
#include "/lib/fxaa.glsl"
#elif ANTIALIASING == 2
#include "/lib/smaa/integration.glsl"
uniform sampler2D colortex2;
#endif

#if SELECTIVE_BLOOM > 0 || TOE_SOFT_BLOOM > 0
#include "/lib/bloom.glsl"
#endif

#define TOE_PASS_FINAL
#include "/lib/cinematic_post.glsl"

void main() {
    vec2 res = max(vec2(textureSize(depthtex0, 0)), vec2(1.0));
    vec2 px = 1.0 / res;

    // Resolve spatially detected edges from the TAA-stabilized HDR colortex0
    vec3 source = sanitizeHdr(texture2D(colortex0, uv).rgb);
#if ANTIALIASING == 1
    source = sanitizeHdr(resolveFxaa(uv, source));
#elif ANTIALIASING == 2
    vec4 offset;
    SMAANeighborhoodBlendingVS(uv, offset);
    source = sanitizeHdr(SMAANeighborhoodBlendingPS(uv, offset, colortex0, colortex2).rgb);
#endif
    float rawDepth = texture2D(depthtex0, uv).r;
#if TOE_CINEMATIC_DOF > 0
    source = applyCinematicDof(uv, source, rawDepth);
#endif
    float skyMask = computeSkyMask9Tap(uv, rawDepth, px);
#if TOE_TAA > 0
    // Subtle CAS sharpening on world textures keeps voxel/pixel-art sharp without ringing on sky
    source = applyCasSharpen(uv, source, px, TOE_TAA_SHARPEN * (1.0 - skyMask));
#endif
#if SELECTIVE_BLOOM > 0
    source += sanitizeHdr(selectiveBloom(uv));
#endif
    bool isOverworldSurface = (toeOverworld >= 0.5 && toeDungeonAtmosphere <= 0);
    vec3 color;
    if (isOverworldSurface) {
        vec3 sunDir = normalize(mat3(gbufferModelViewInverse) * sunPosition);
        float sunY = sunDir.y;
        float dayW = smoothstep(0.06, 0.30, sunY);
        float nightW = 1.0 - smoothstep(-0.22, -0.02, sunY);
        float twilightW = max(0.0, 1.0 - dayW - nightW);
        float wSum = max(0.0001, dayW + twilightW + nightW);
        dayW /= wSum; twilightW /= wSum; nightW /= wSum;

        // Base world grading (pre-bloom so world & sky blend cleanly before unified filmic shoulder)
        vec3 worldColor = source * 1.00;
        if (isEyeInWater == 1) {
            float depth = min(rawDepth, 0.999998);
            vec4 point = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
            float travel = min(length(point.xyz / max(point.w, 0.0001)), 52.0);
            vec3 transmission = exp(-travel * vec3(0.073, 0.036, 0.021));
            worldColor = worldColor * transmission + vec3(0.028, 0.18, 0.22) * (1.0 - transmission);
        }
#if TOE_FILMIC_GRADE > 0
        worldColor = gradeFilmicWorldBase(worldColor);
#else
        float wy = dot(worldColor, vec3(0.2126, 0.7152, 0.0722));
        worldColor = mix(vec3(wy), worldColor, 1.12);
        worldColor = (worldColor - 0.45) * 1.09 + 0.45;
        worldColor += vec3(0.016, 0.021, 0.034) * (1.0 - clamp(wy, 0.0, 1.0)) * MAGIC;
#endif

        // Preserve exact v8 natural phase-based sky grading (no dark pasted filter, lighter than mountain fog)
        vec3 skyColor = source;
        if (skyMask > 0.001) {
            float rain = clamp(rainStrength, 0.0, 1.0);
            float skyBright = (dayW * 0.72 + twilightW * 0.76 + nightW * 0.80) * mix(1.0, 0.88, rain);
            float skySat = (dayW * 0.84 + twilightW * 0.86 + nightW * 0.88) * mix(1.0, 0.82, rain);
            float skyGamma = dayW * 1.05 + twilightW * 1.04 + nightW * 1.03;
            float rawLuma = dot(skyColor, vec3(0.2126, 0.7152, 0.0722));
            float starKeep = nightW * smoothstep(0.50, 0.92, rawLuma);
            skyBright = mix(skyBright, 0.92, starKeep);
            skyGamma = mix(skyGamma, 1.00, starKeep);
            skyColor = pow(max(skyColor, vec3(0.00001)), vec3(skyGamma));
            float skyY = dot(skyColor, vec3(0.2126, 0.7152, 0.0722));
            skyColor = mix(vec3(skyY), skyColor, skySat);
            skyColor = (skyColor - 0.45) * 1.05 + 0.45;
            skyColor *= skyBright;
        }

        // Blend base world & sky FIRST via smooth 9-tap skyMask, then add Karis soft bloom + unified filmic shoulder
        // (God rays were already computed & temporally stabilized by TAA in composite.fsh)
        color = mix(worldColor, skyColor, skyMask);
#if TOE_SOFT_BLOOM > 0
        color += sanitizeHdr(cinematicSoftBloom(uv)) * mix(1.0, 0.88, skyMask);
#endif
#if TOE_FILMIC_GRADE > 0
        color = filmicToneMap(color);
        vec2 vig = (uv - 0.5) * 2.0;
        float vigFactor = 1.0 - clamp(dot(vig, vig) * 0.042, 0.0, 0.085);
        color *= mix(vigFactor, 1.0, skyMask * 0.55);
#endif
    } else {
        color = source * EXPOSURE;
        if (isEyeInWater == 1) {
            float depth = min(rawDepth, 0.999998);
            vec4 point = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
            float travel = min(length(point.xyz / max(point.w, 0.0001)), 52.0);
            vec3 transmission = exp(-travel * vec3(0.073, 0.036, 0.021));
            color = color * transmission + vec3(0.028, 0.18, 0.22) * (1.0 - transmission) * EXPOSURE;
        }
        float y = dot(color, vec3(0.2126, 0.7152, 0.0722));
        color = mix(vec3(y), color, SATURATION);
        color = (color - 0.45) * CONTRAST + 0.45;
        color += vec3(0.016, 0.021, 0.034) * (1.0 - clamp(y, 0.0, 1.0)) * MAGIC;
    }
    if (toeDungeonAtmosphere > 0) {
        DungeonAtmosphere profile = dungeonAtmosphere();
        color = mix(vec3(dot(color, vec3(0.2126, 0.7152, 0.0722))), color, profile.saturation);
        color = ((color - 0.45) * profile.contrast + 0.45) * profile.exposure;
    }
#if TOE_DIAG_PROOF_BADGE > 0
    if (gl_FragCoord.x < 10.0 && gl_FragCoord.y > res.y - 10.0) {
        color = vec3(1.0, 0.0, 1.0);
    }
#endif
    gl_FragData[0] = vec4(clamp(color, 0.0, 1.0), 1.0);
}