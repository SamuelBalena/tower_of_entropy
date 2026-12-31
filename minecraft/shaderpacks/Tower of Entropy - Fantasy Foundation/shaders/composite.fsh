#version 330 compatibility
#include "/lib/options.glsl"
#include "/lib/dungeon_profile.glsl"

// Upgrade scene & TAA buffers to RGBA16F (prevents 8-bit [0..1] HDR clipping and keeps colortex7 persistent)
const int RGBA16F = 34842;
const int colortex0Format = RGBA16F;
const int colortex3Format = RGBA16F;
const int colortex4Format = RGBA16F;
const int colortex7Format = RGBA16F;
const int colortex8Format = RGBA16F;
const bool colortex7Clear = false;
const bool colortex8Clear = true;

uniform sampler2D colortex0, colortex7, depthtex0;
uniform mat4 gbufferProjection, gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform mat4 gbufferPreviousProjection, gbufferPreviousModelView;
uniform vec3 cameraPosition, previousCameraPosition;
uniform vec3 sunPosition, moonPosition;
uniform float toeOverworld, rainStrength;
uniform int isEyeInWater, moonPhase;
varying vec2 uv;

#define TOE_PASS_COMPOSITE
#include "/lib/cinematic_post.glsl"

/* DRAWBUFFERS:8 */
void main() {
    vec2 res = max(vec2(textureSize(depthtex0, 0)), vec2(1.0));
    vec2 px = 1.0 / res;
    vec2 lo = px * 0.5;
    vec2 hi = 1.0 - lo;

    float rawDepth = texture2D(depthtex0, uv).r;
    vec3 current = sanitizeHdr(texture2D(colortex0, uv).rgb);
    float skyMask = computeSkyMask9Tap(uv, rawDepth, px);

    // Compute volumetric God Rays BEFORE TAA so light shafts are temporally stabilized without flickering
    vec3 rays = vec3(0.0);
#if TOE_GOD_RAYS > 0
    if (toeOverworld >= 0.5 && toeDungeonAtmosphere <= 0) {
        vec3 sunDir = normalize(mat3(gbufferModelViewInverse) * sunPosition);
        vec3 moonDir = normalize(mat3(gbufferModelViewInverse) * moonPosition);
        float sunY = sunDir.y;
        float dayW = smoothstep(0.06, 0.30, sunY);
        float nightW = 1.0 - smoothstep(-0.22, -0.02, sunY);
        float twilightW = max(0.0, 1.0 - dayW - nightW);
        float wSum = max(0.0001, dayW + twilightW + nightW);
        dayW /= wSum; twilightW /= wSum; nightW /= wSum;
        rays = sanitizeHdr(cinematicGodRays(uv, skyMask, sunDir, moonDir, dayW, twilightW, nightW));
    }
#endif

    vec3 curCombined = current + rays;

#if TOE_TAA > 0
    // Reprojection without vertex jitter (keeps all 12 sky files 100% untouched and aligned)
    vec3 camDelta = cameraPosition - previousCameraPosition;
    bool validHistory = (length(camDelta) < 4.0) && (rawDepth >= 0.56);
    vec2 prevUV = uv;
    if (validHistory) {
        if (rawDepth < 0.9999) {
            vec4 viewCur = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, rawDepth * 2.0 - 1.0, 1.0);
            vec3 viewPos = viewCur.xyz / max(viewCur.w, 0.0001);
            vec3 playerPos = (gbufferModelViewInverse * vec4(viewPos, 1.0)).xyz;
            vec3 prevPlayerPos = playerPos + camDelta;
            vec4 prevClip = gbufferPreviousProjection * (gbufferPreviousModelView * vec4(prevPlayerPos, 1.0));
            if (prevClip.w > 0.0001) {
                prevUV = prevClip.xy / prevClip.w * 0.5 + 0.5;
            } else {
                validHistory = false;
            }
        } else {
            vec4 viewCur = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, 1.0, 1.0);
            vec3 viewDir = viewCur.xyz / max(viewCur.w, 0.0001);
            vec3 worldDir = normalize(mat3(gbufferModelViewInverse) * viewDir);
            vec4 prevClip = gbufferPreviousProjection * vec4(mat3(gbufferPreviousModelView) * (worldDir * 100.0), 1.0);
            if (prevClip.w > 0.0001) {
                prevUV = prevClip.xy / prevClip.w * 0.5 + 0.5;
            } else {
                validHistory = false;
            }
        }
        if (prevUV.x < 0.002 || prevUV.x > 0.998 || prevUV.y < 0.002 || prevUV.y > 0.998) {
            validHistory = false;
        }
    }

    vec3 stabilized = curCombined;
    if (validHistory) {
        vec4 histRaw = texture2D(colortex7, prevUV);
        bool histOk = (histRaw.a > 0.5)
                   && !any(isnan(histRaw.rgb)) && !any(isinf(histRaw.rgb));
        if (histOk) {
            vec3 histRgb = clamp(histRaw.rgb, vec3(0.0), vec3(8.0));

            // 3x3 YCoCg variance neighborhood clipping (eliminates ghosting behind Steve, mobs & moving camera)
            vec3 m1 = vec3(0.0);
            vec3 m2 = vec3(0.0);
            vec3 nMin = vec3(1e6);
            vec3 nMax = vec3(-1e6);
            for (int y = -1; y <= 1; ++y) {
                for (int x = -1; x <= 1; ++x) {
                    vec2 sp = clamp(uv + vec2(float(x), float(y)) * px, lo, hi);
                    vec3 sRgb = sanitizeHdr(texture2D(colortex0, sp).rgb) + rays;
                    vec3 sY = rgbToYCoCg(sRgb);
                    m1 += sY;
                    m2 += sY * sY;
                    nMin = min(nMin, sY);
                    nMax = max(nMax, sY);
                }
            }
            vec3 mean = m1 / 9.0;
            vec3 variance = max(m2 / 9.0 - mean * mean, vec3(0.0));
            vec3 sigma = sqrt(variance);
            float gamma = mix(1.15, 0.85, skyMask);
            vec3 boxMin = max(nMin, mean - sigma * gamma);
            vec3 boxMax = min(nMax, mean + sigma * gamma);
            vec3 clampedHist = yCoCgToRgb(clamp(rgbToYCoCg(histRgb), boxMin, boxMax));

            float pixelSpeed = length((prevUV - uv) * res);
            float motionDamp = smoothstep(0.35, 9.0, pixelSpeed);
            float blend = mix(TOE_TAA_BLEND, 0.34, motionDamp);
            blend = mix(blend, min(blend, 0.55), skyMask);
            stabilized = mix(curCombined, clampedHist, blend);
        }
    }
    gl_FragData[0] = vec4(sanitizeHdr(stabilized), 1.0);
#else
    gl_FragData[0] = vec4(sanitizeHdr(curCombined), 1.0);
#endif
}