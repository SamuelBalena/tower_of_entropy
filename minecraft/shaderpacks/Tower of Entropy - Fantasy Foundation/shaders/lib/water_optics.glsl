uniform sampler2D colortex4, colortex5, depthtex1;
uniform mat4 gbufferModelViewInverse;
#include "/lib/screen_projection.glsl"
uniform vec3 cameraPosition, moonPosition;
uniform float viewWidth, viewHeight, frameTimeCounter;
uniform int isEyeInWater, moonPhase;

vec2 waveSlope(vec2 p, vec2 direction, float frequency, float speed, float amplitude) {
    float phase = dot(p, direction) * frequency - frameTimeCounter * speed;
    return direction * (cos(phase) * amplitude);
}

#if TOE_CINEMATIC_WATER > 0
float waterHash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float waterNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = waterHash(i);
    float b = waterHash(i + vec2(1.0, 0.0));
    float c = waterHash(i + vec2(0.0, 1.0));
    float d = waterHash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

// Smooth 4-layer organic FBM wave height (continuous, non-noisy ripples)
float waterWaveHeight(vec2 p, float t, float detailWeight) {
    vec2 p1 = p * 0.42 + vec2(t * 0.34, t * 0.14);
    vec2 p2 = vec2(p.x * 0.78 - p.y * 0.62, p.x * 0.62 + p.y * 0.78) * 0.78 + vec2(-t * 0.28, t * 0.42);
    float h = waterNoise(p1) * 0.48 + waterNoise(p2) * 0.30;
    if (detailWeight > 0.01) {
        vec2 p3 = vec2(p.x * 0.35 + p.y * 0.94, -p.x * 0.94 + p.y * 0.35) * 1.65 + vec2(t * 0.56, -t * 0.44);
        vec2 p4 = vec2(p.x * -0.82 + p.y * 0.57, -p.x * 0.57 - p.y * 0.82) * 3.10 + vec2(-t * 0.72, -t * 0.52);
        h += (waterNoise(p3) * 0.15 + waterNoise(p4) * 0.07) * detailWeight;
    }
    return h;
}
#endif

vec3 waterNormal(vec3 normal, vec3 world, float distanceToEye) {
    vec2 p = world.xz;
#if TOE_CINEMATIC_WATER > 0
    float nearFade = 1.0 - smoothstep(14.0, 76.0, distanceToEye) * 0.74;
    float microFade = 1.0 - smoothstep(8.0, 34.0, distanceToEye);
    float t = frameTimeCounter * 0.92;
    float eps = 0.085;
    float hC = waterWaveHeight(p, t, microFade);
    float hX = waterWaveHeight(p + vec2(eps, 0.0), t, microFade);
    float hZ = waterWaveHeight(p + vec2(0.0, eps), t, microFade);
    vec2 slope = vec2(hX - hC, hZ - hC) / eps * 0.155;
    // Gentle long-wavelength directional swells for continuous sun glitter trails
    slope += waveSlope(p, vec2(0.92, 0.39), 0.62, 0.82, 0.042)
           + waveSlope(p, vec2(-0.46, 0.89), 1.18, 1.04, 0.030);
#if WATER_DETAIL > 0
    slope += waveSlope(p, vec2(0.27, -0.96), 2.45, 1.38, 0.018 * (0.45 + 0.55 * microFade));
#endif
    if (rainStrength > 0.01 && distanceToEye < 26.0) {
        float rainFade = rainStrength * (1.0 - smoothstep(6.0, 26.0, distanceToEye));
        slope += rainFade * (waveSlope(p, vec2(-0.60, 0.80), 11.4, 3.2, 0.014)
                           + waveSlope(p, vec2(0.84, 0.54), 14.2, 3.8, 0.010));
    }
    return normalize(normal - vec3(slope.x, 0.0, slope.y) * abs(normal.y) * nearFade);
#else
    vec2 slope = waveSlope(p, vec2(0.94, 0.342), 0.71, 0.86, 0.060)
               + waveSlope(p, vec2(-0.44, 0.898), 1.43, 1.13, 0.049);
#if WATER_DETAIL > 0
    slope += waveSlope(p, vec2(0.225, -0.974), 2.85, 1.43, 0.029)
           + waveSlope(p, vec2(-0.806, -0.592), 4.67, 1.74, 0.020);
#endif
#if WATER_DETAIL > 1
    slope += waveSlope(p, vec2(0.658, 0.753), 7.3, 2.04, 0.012);
#endif
#if WET_SURFACES == 3
    if (rainStrength > 0.01 && distanceToEye < 24.0)
        slope += rainStrength * (1.0 - smoothstep(6.0, 24.0, distanceToEye))
               * waveSlope(p, vec2(-0.60, 0.80), 12.6, 3.1, 0.012);
#endif
    float distant = 1.0 - smoothstep(18.0, 88.0, distanceToEye) * 0.68;
    return normalize(normal - vec3(slope.x, 0.0, slope.y) * abs(normal.y) * distant);
#endif
}

vec3 waterSky(vec3 ray) {
    float u = atan(ray.z, ray.x) * 0.15915494 + 0.5;
    float v = asin(clamp(ray.y, 0.0, 1.0)) * 0.63661977;
    // Sample both sides of the azimuth seam with the same interpolation as the interior.
    float x = u * 256.0 - 0.5;
    float a = (mod(floor(x), 256.0) + 0.5) / 256.0;
    float b = (mod(floor(x) + 1.0, 256.0) + 0.5) / 256.0;
    return mix(texture2D(colortex5, vec2(a, v)).rgb, texture2D(colortex5, vec2(b, v)).rgb, fract(x));
}

#if WATER_SSR == 1 && WATER_DETAIL > 0
vec4 waterSceneReflection(vec3 origin, vec3 direction) {
#if TOE_CINEMATIC_WATER > 0
#if WATER_DETAIL == 1
    const int steps = 14;
#else
    const int steps = 24;
#endif
    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float previous = 0.18;
    float lastGap = -1.0;
    for (int i = 0; i < steps; ++i) {
        float fi = float(i) + 0.75 + 0.22 * dither;
        float stride = 0.18 + fi * (0.24 + fi * 0.085);
        vec3 point = origin + direction * stride;
        vec2 uv;
        if (!screenProjection(point, uv)) break;
        float raw = texture2D(depthtex1, uv).r;
        float gap = raw < 0.999999 ? screenViewPosition(uv, raw).z - point.z : -1.0;
        if (lastGap < 0.0 && gap >= 0.0) {
            float lo = previous;
            float hi = stride;
            for (int j = 0; j < 4; ++j) {
                float mid = (lo + hi) * 0.5;
                point = origin + direction * mid;
                screenProjection(point, uv);
                raw = texture2D(depthtex1, uv).r;
                if (raw < 0.999999 && screenViewPosition(uv, raw).z >= point.z) hi = mid;
                else lo = mid;
            }
            point = origin + direction * hi;
            if (!screenProjection(point, uv)) break;
            raw = texture2D(depthtex1, uv).r;
            if (raw >= 0.999999) break;
            vec3 hit = screenViewPosition(uv, raw);
            vec3 worldOffset = mat3(gbufferModelViewInverse) * (hit - origin);
            float error = hit.z - point.z;
            float maxErr = 0.28 + hi * 0.028;
            if (error < 0.0 || error > maxErr || worldOffset.y < 0.07) break;
            vec2 border = min(uv, 1.0 - uv);
            float edge = smoothstep(0.015, 0.14, min(border.x, border.y));
            float topFade = smoothstep(0.01, 0.16, 1.0 - uv.y);
            float confidence = edge * topFade * (1.0 - smoothstep(14.0, 52.0, hi));
            confidence *= 1.0 - smoothstep(0.10, maxErr, error);
            return vec4(texture2D(colortex4, uv).rgb, confidence * 0.78);
        }
        previous = stride;
        lastGap = gap;
    }
    return vec4(0.0);
#else
#if WATER_DETAIL == 1
    const int steps = 12;
#else
    const int steps = 20;
#endif
    float previous = 0.20;
    float lastGap = -1.0;
    for (int i = 0; i < steps; ++i) {
        float stride = 0.20 + float(i + 1) * (0.24 + float(i + 1) * 0.075);
        vec3 point = origin + direction * stride;
        vec2 uv;
        if (!screenProjection(point, uv)) break;
        float raw = texture2D(depthtex1, uv).r;
        float gap = raw < 0.999999 ? screenViewPosition(uv, raw).z - point.z : -1.0;
        if (lastGap < 0.0 && gap >= 0.0) {
            float lo = previous;
            float hi = stride;
            for (int j = 0; j < 4; ++j) {
                float mid = (lo + hi) * 0.5;
                point = origin + direction * mid;
                screenProjection(point, uv);
                raw = texture2D(depthtex1, uv).r;
                if (raw < 0.999999 && screenViewPosition(uv, raw).z >= point.z) hi = mid;
                else lo = mid;
            }
            point = origin + direction * hi;
            if (!screenProjection(point, uv)) break;
            raw = texture2D(depthtex1, uv).r;
            if (raw >= 0.999999) break;
            vec3 hit = screenViewPosition(uv, raw);
            vec3 worldOffset = mat3(gbufferModelViewInverse) * (hit - origin);
            float error = hit.z - point.z;
            if (error < 0.0 || error > 0.26 + hi * 0.025 || worldOffset.y < 0.09) break;
            vec2 border = min(uv, 1.0 - uv);
            float edge = smoothstep(0.02, 0.12, min(border.x, border.y));
            float confidence = edge * (1.0 - smoothstep(8.0, 26.0, hi));
            confidence *= 1.0 - smoothstep(0.12, 0.26 + hi * 0.025, error);
            return vec4(texture2D(colortex4, uv).rgb, confidence * 0.62);
        }
        previous = stride;
        lastGap = gap;
    }
    return vec4(0.0);
#endif
}
#endif

vec3 waterColor(vec3 position, vec3 normalView, vec2 lightUV) {
    mat3 toWorld = mat3(gbufferModelViewInverse);
    mat3 toView = mat3(vec3(toWorld[0].x, toWorld[1].x, toWorld[2].x),
                       vec3(toWorld[0].y, toWorld[1].y, toWorld[2].y),
                       vec3(toWorld[0].z, toWorld[1].z, toWorld[2].z));
    vec2 uv = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
    float distanceToEye = length(position);
    vec3 worldGeoNormal = normalize(toWorld * normalView);
    vec3 worldPos = toWorld * position + cameraPosition;
    vec3 normal = waterNormal(worldGeoNormal, worldPos, distanceToEye);
    vec3 incident = normalize(toWorld * position);
    vec3 reflected = reflect(incident, normal);
    float cosine = clamp(abs(dot(incident, normal)), 0.0, 1.0);
    float fresnel = 0.0204 + 0.9796 * pow(1.0 - cosine, 5.0);

    float raw = texture2D(depthtex1, uv).r;
    vec3 back = screenViewPosition(uv, min(raw, 0.999998));
    float thickness = raw < 0.999999 && back.z < position.z ? min(length(back - position), 36.0) : 36.0;
    vec2 bottomUV = uv;
#if WATER_DETAIL > 0
    if (thickness < 35.0 && raw > gl_FragCoord.z) {
        vec2 delta = (toView * (normal - worldGeoNormal)).xy;
#if TOE_CINEMATIC_WATER > 0
        float refrScale = 0.034 * smoothstep(0.04, 0.85, thickness) * (1.0 - smoothstep(18.0, 56.0, distanceToEye) * 0.60);
        vec2 candidate = uv + clamp(delta * refrScale, vec2(-0.022), vec2(0.022));
#else
        vec2 candidate = uv + delta * (0.028 * smoothstep(0.02, 0.55, thickness));
#endif
        if (all(greaterThan(candidate, vec2(0.004))) && all(lessThan(candidate, vec2(0.996)))) {
            float shifted = texture2D(depthtex1, candidate).r;
            vec3 shiftedView = screenViewPosition(candidate, min(shifted, 0.999998));
            if (shifted < 0.999999 && shiftedView.z < position.z - 0.040
                    && abs(shiftedView.z - back.z) < max(0.24, thickness * 0.48)) bottomUV = candidate;
        }
    }
#endif
    vec3 background = texture2D(colortex4, bottomUV).rgb;
    vec3 sun = normalize(toWorld * sunPosition);
    vec3 moon = normalize(toWorld * moonPosition);
    float light = clamp((lightUV.y * 16.0 - 0.5) / 15.0, 0.0, 1.0);
    float lamp = pow(clamp((lightUV.x * 16.0 - 0.5) / 15.0, 0.0, 1.0), 2.0);
    float day = smoothstep(-0.16, 0.27, sun.y);
    float twilight = (1.0 - smoothstep(0.01, 0.34, abs(sun.y))) * (1.0 - rainStrength);

#if TOE_CINEMATIC_WATER > 0
    // Subtle sunlit underwater caustics in clear shallow water
    if (thickness < 7.5 && sun.y > 0.03 && rainStrength < 0.85 && distanceToEye < 38.0) {
        vec3 backWorld = toWorld * back + cameraPosition;
        vec2 cUV = backWorld.xz * 1.15 - sun.xz * (thickness * 0.35);
        float c1 = waterNoise(cUV + vec2(frameTimeCounter * 0.45, -frameTimeCounter * 0.32));
        float c2 = waterNoise(cUV * 1.55 + vec2(-frameTimeCounter * 0.38, frameTimeCounter * 0.51));
        float caustic = pow(clamp(1.0 - abs(c1 - c2) * 2.4, 0.0, 1.0), 3.0);
        float cFade = smoothstep(0.06, 0.45, thickness) * (1.0 - smoothstep(1.8, 7.5, thickness))
                    * (1.0 - smoothstep(18.0, 38.0, distanceToEye))
                    * smoothstep(0.03, 0.22, sun.y) * (1.0 - rainStrength * 0.85) * light * light;
        background += background * vec3(1.05, 1.02, 0.88) * (caustic * cFade * 0.42);
    }
    // Deep, natural dark-fantasy water absorption: crystal-clear shore -> emerald-teal -> deep slate-indigo
    vec3 shallowScatter = mix(vec3(0.014, 0.044, 0.068), vec3(0.036, 0.165, 0.205), day);
    vec3 deepScatter = mix(vec3(0.008, 0.022, 0.040), vec3(0.016, 0.072, 0.115), day);
    float depthBlend = 1.0 - exp(-thickness * 0.22);
    vec3 scattering = mix(shallowScatter, deepScatter, depthBlend);
    scattering = mix(scattering, scattering * vec3(1.05, 0.92, 0.84), twilight * 0.35);
    scattering *= 0.34 + light * 0.66;
    scattering += lamp * vec3(0.11, 0.085, 0.038);
    vec3 transmittance = exp(-min(thickness, 28.0) * vec3(0.42, 0.155, 0.098));
    vec3 color = background * transmittance + scattering * (1.0 - transmittance);
    // Shoreline clarity softening right at water contact edge
    float shoreMask = 1.0 - smoothstep(0.0, 0.38, thickness);
    color = mix(color, background * mix(vec3(0.92, 0.97, 0.99), vec3(1.0), shoreMask), shoreMask * 0.55);

    // Sky reflection harmonized with dark-fantasy palette + smooth SSR blend
    vec3 reflRay = vec3(reflected.x, max(reflected.y, 0.02), reflected.z);
    vec3 skyReflection = waterSky(normalize(reflRay));
    float skyLuma = dot(skyReflection, vec3(0.2126, 0.7152, 0.0722));
    skyReflection = mix(vec3(skyLuma), skyReflection, 0.84) * mix(0.68, 0.78, day);
    skyReflection *= 0.28 + light * 0.72;
#if WATER_SSR == 1 && WATER_DETAIL > 0
    if (reflected.y > 0.010 && fresnel > 0.045 && isEyeInWater == 0) {
        vec4 sceneReflection = waterSceneReflection(position, toView * reflected);
        skyReflection = mix(skyReflection, sceneReflection.rgb, sceneReflection.a);
    }
#endif
    float reflStrength = clamp(fresnel * mix(0.90, 0.72, shoreMask), 0.0, 0.92);
    vec3 result = mix(color, skyReflection, reflStrength);

    // Continuous shimmering sun glitter trail (smooth dual-lobe specular without 1px fireflies)
    vec3 viewToEye = -incident;
    vec3 sunHalf = normalize(sun + viewToEye);
    float sunNH = max(dot(normal, sunHalf), 0.0);
    float sunCore = pow(sunNH, 150.0) * 0.82;
    float sunTrail = pow(sunNH, 36.0) * 0.22 + pow(max(dot(reflected, sun), 0.0), 16.0) * 0.045;
    float sunElev = smoothstep(-0.02, 0.16, sun.y);
    vec3 solarColor = mix(vec3(1.00, 0.93, 0.76), vec3(1.00, 0.62, 0.26), twilight);

    vec3 moonHalf = normalize(moon + viewToEye);
    float moonNH = max(dot(normal, moonHalf), 0.0);
    float moonLight = (0.45 + 0.55 * cos(float(moonPhase) * 0.78539816))
                    * smoothstep(-0.02, 0.14, moon.y) * (1.0 - day);
    float lunar = (pow(moonNH, 140.0) * 0.36 + pow(moonNH, 30.0) * 0.07) * moonLight;

    float weatherMask = 1.0 - rainStrength * 0.86;
    vec3 specGlint = (solarColor * (sunCore + sunTrail) * sunElev + vec3(0.46, 0.64, 0.92) * lunar)
                   * light * light * weatherMask * (0.48 + 0.52 * fresnel);
    result += min(specGlint, vec3(1.25));
    return result * 0.92;
#else
    vec3 scattering = mix(vec3(0.018, 0.073, 0.105), vec3(0.036, 0.31, 0.37), day);
    scattering *= 0.36 + light * 0.64;
    scattering += lamp * vec3(0.12, 0.095, 0.041);
    vec3 transmittance = exp(-min(thickness, 30.0) * vec3(0.32, 0.126, 0.070));
    vec3 color = background * transmittance + scattering * (1.0 - transmittance);
    vec3 skyReflection = waterSky(reflected) * (0.26 + light * 0.74);
#if WATER_SSR == 1 && WATER_DETAIL > 0
    if (reflected.y > 0.017 && fresnel > 0.071 && isEyeInWater == 0) {
        vec4 sceneReflection = waterSceneReflection(position, toView * reflected);
        skyReflection = mix(skyReflection, sceneReflection.rgb, sceneReflection.a);
    }
#endif
    vec3 result = mix(color, skyReflection, fresnel * 0.86);
    float sunDot = max(dot(reflected, sun), 0.0);
    float moonDot = max(dot(reflected, moon), 0.0);
    float sparkle = pow(sunDot, 105.0) * 0.46 + pow(sunDot, 26.0) * 0.095;
    float moonLight = (0.5 + 0.5 * cos(float(moonPhase) * 0.78539816))
                    * smoothstep(-0.02, 0.12, moon.y);
    float lunar = (pow(moonDot, 82.0) * 0.35 + pow(moonDot, 28.0) * 0.085) * moonLight;
    vec3 solarColor = mix(vec3(1.0, 0.67, 0.34), vec3(1.0, 0.96, 0.80), day);
    result += (solarColor * sparkle * smoothstep(-0.02, 0.16, sun.y)
             + vec3(0.42, 0.63, 0.96) * lunar * (1.0 - day))
             * light * light * (1.0 - rainStrength * 0.84) * (0.52 + fresnel * 0.48);
    return result * 0.85;
#endif
}