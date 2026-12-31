// Cinematic post-processing helpers (#version 330 compatibility)
// Never declares viewWidth/viewHeight (uses textureSize).

vec3 sanitizeHdr(vec3 c) {
    vec3 safe = vec3(
        (isnan(c.r) || isinf(c.r)) ? 0.0 : c.r,
        (isnan(c.g) || isinf(c.g)) ? 0.0 : c.g,
        (isnan(c.b) || isinf(c.b)) ? 0.0 : c.b
    );
    return clamp(safe, vec3(0.0), vec3(8.0));
}

float sampleSkyMaskSmooth(vec2 p, vec2 lo, vec2 hi) {
    float d = texture2D(depthtex0, clamp(p, lo, hi)).r;
    return smoothstep(0.9985, 0.99995, d);
}

float computeSkyMask9Tap(vec2 uv, float rawDepth, vec2 px) {
    vec2 lo = px * 0.5;
    vec2 hi = 1.0 - lo;
    float sC  = smoothstep(0.9985, 0.99995, rawDepth);
    float sL  = sampleSkyMaskSmooth(uv + vec2(-px.x,  0.0), lo, hi);
    float sR  = sampleSkyMaskSmooth(uv + vec2( px.x,  0.0), lo, hi);
    float sD  = sampleSkyMaskSmooth(uv + vec2( 0.0, -px.y), lo, hi);
    float sU  = sampleSkyMaskSmooth(uv + vec2( 0.0,  px.y), lo, hi);
    float sDL = sampleSkyMaskSmooth(uv + vec2(-px.x, -px.y), lo, hi);
    float sDR = sampleSkyMaskSmooth(uv + vec2( px.x, -px.y), lo, hi);
    float sUL = sampleSkyMaskSmooth(uv + vec2(-px.x,  px.y), lo, hi);
    float sUR = sampleSkyMaskSmooth(uv + vec2( px.x,  px.y), lo, hi);
    return (sC * 4.0 + (sL + sR + sD + sU) * 2.0 + (sDL + sDR + sUL + sUR)) / 16.0;
}

#ifdef TOE_PASS_COMPOSITE
#if TOE_GOD_RAYS > 0
float sampleRayOcclusion(vec2 p, vec2 perp, vec2 lo, vec2 hi) {
    // 2-tap perpendicular pre-filter softens thin leaves/branches/peaks before TAA accumulation
    float dA = texture2D(depthtex0, clamp(p + perp, lo, hi)).r;
    float dB = texture2D(depthtex0, clamp(p - perp, lo, hi)).r;
    float oA = smoothstep(0.9993, 0.99996, dA);
    float oB = smoothstep(0.9993, 0.99996, dB);
    return 0.5 * (oA + oB);
}

vec3 cinematicGodRays(vec2 uv, float skyMask, vec3 sunDir, vec3 moonDir, float dayW, float twilightW, float nightW) {
    if (isEyeInWater != 0) return vec3(0.0);
    float rain = clamp(rainStrength, 0.0, 1.0);
    float weatherMask = 1.0 - rain * 0.88;
    if (weatherMask < 0.01) return vec3(0.0);

    bool useSun = (sunDir.y > -0.05);
    vec3 lightView = useSun ? sunPosition : moonPosition;
    float lightElev = useSun ? sunDir.y : moonDir.y;
    float elevFade = useSun ? smoothstep(-0.04, 0.14, lightElev) : smoothstep(0.04, 0.24, lightElev);
    if (elevFade < 0.005) return vec3(0.0);

    float lvLen = length(lightView);
    if (lvLen < 0.0001) return vec3(0.0);
    vec3 lightViewDir = lightView / lvLen;
    float facing = smoothstep(0.14, 0.74, -lightViewDir.z);
    if (facing < 0.005) return vec3(0.0);

    vec4 clipPos = gbufferProjection * vec4(lightView, 1.0);
    if (clipPos.w <= 0.0001) return vec3(0.0);
    vec2 lightUV = clipPos.xy / clipPos.w * 0.5 + 0.5;
    float offscreenFade = 1.0 - smoothstep(0.62, 1.55, length(lightUV - vec2(0.5)));
    if (offscreenFade < 0.005) return vec3(0.0);

    vec2 res = max(vec2(textureSize(depthtex0, 0)), vec2(1.0));
    vec2 px = 1.0 / res;
    vec2 lo = px * 0.5;
    vec2 hi = 1.0 - lo;
    float aspect = res.x / res.y;
    vec2 delta = lightUV - uv;
    float rawLen = length(delta);
    float travel = min(rawLen, 0.68);
    const int TAPS = 32;
    vec2 rayDir = rawLen > 0.0001 ? (delta / rawLen) : vec2(1.0, 0.0);
    vec2 stepUV = (rawLen > 0.0001 ? rayDir * travel : vec2(0.0)) / float(TAPS);
    vec2 perp = vec2(-rayDir.y, rayDir.x) * px * 2.4;

    float accum = 0.0;
    float decay = 1.0;
    float weightSum = 0.0;
    for (int i = 0; i < TAPS; ++i) {
        vec2 sampleUV = uv + stepUV * (float(i) + 0.5);
        if (sampleUV.x < 0.002 || sampleUV.x > 0.998 || sampleUV.y < 0.002 || sampleUV.y > 0.998) break;
        float unoccluded = sampleRayOcclusion(sampleUV, perp, lo, hi);
        vec2 diff = (sampleUV - lightUV) * vec2(aspect, 1.0);
        float distLight = length(diff);
        float radial = exp(-distLight * 2.40) + 0.24 * exp(-distLight * 0.85);
        accum += unoccluded * radial * decay;
        weightSum += decay;
        decay *= 0.948;
    }

    float shaft = accum / max(weightSum, 0.001);
    vec2 pixelDiff = (uv - lightUV) * vec2(aspect, 1.0);
    float broadCone = exp(-length(pixelDiff) * 1.15);
    shaft *= (0.48 + 0.52 * broadCone);

    vec3 rayColor;
    float phaseGain;
    if (useSun) {
        vec3 middayCol = vec3(0.98, 0.91, 0.76);
        vec3 twilightCol = vec3(1.00, 0.64, 0.30);
        rayColor = mix(middayCol, twilightCol, clamp(twilightW * 1.25, 0.0, 1.0));
        phaseGain = mix(0.74, 1.22, clamp(twilightW * 1.2, 0.0, 1.0));
    } else {
        float moonBright = 0.45 + 0.55 * cos(float(moonPhase) * 0.78539816);
        rayColor = vec3(0.46, 0.62, 0.90);
        phaseGain = 0.24 * moonBright * nightW;
    }

    float skyAtten = mix(0.90, 0.78, skyMask);
    vec3 rays = rayColor * (shaft * TOE_GOD_RAY_STRENGTH * phaseGain * elevFade * facing * offscreenFade * weatherMask * skyAtten);
    return rays / (1.0 + rays * 0.45);
}
#endif

#if TOE_TAA > 0
vec3 rgbToYCoCg(vec3 c) {
    float y  =  0.25 * c.r + 0.50 * c.g + 0.25 * c.b;
    float co =  0.50 * c.r              - 0.50 * c.b;
    float cg = -0.25 * c.r + 0.50 * c.g - 0.25 * c.b;
    return vec3(y, co, cg);
}

vec3 yCoCgToRgb(vec3 c) {
    float t = c.x - c.z;
    return max(vec3(t + c.y, c.x + c.z, t - c.y), vec3(0.0));
}
#endif
#endif

#ifdef TOE_PASS_FINAL
#if TOE_FILMIC_GRADE > 0
// C1-continuous Khronos PBR-Neutral soft-shoulder filmic roll-off (identity <= 0.74, silky HDR shoulder above)
vec3 filmicToneMap(vec3 x) {
    vec3 clamped = max(x, vec3(0.00001));
    vec3 lin = pow(clamped, vec3(2.2));
    float peak = max(lin.r, max(lin.g, lin.b));
    const float startCompression = 0.52;
    if (peak > startCompression) {
        float d = 1.0 - startCompression;
        float newPeak = 1.0 - (d * d) / (peak + d - startCompression);
        lin *= newPeak / peak;
        float desat = 1.0 - 1.0 / (0.20 * (peak - newPeak) + 1.0);
        lin = mix(lin, vec3(newPeak), desat * 0.42);
    }
    return pow(clamp(lin, 0.00001, 1.0), vec3(1.0 / 2.2));
}

vec3 gradeFilmicWorldBase(vec3 worldColor) {
    vec3 c = max(worldColor, vec3(0.0));
    float luma = dot(c, vec3(0.2126, 0.7152, 0.0722));
    c = mix(vec3(luma), c, 1.07);
    c = (c - 0.44) * 1.06 + 0.44;
    float shadowMask = (1.0 - smoothstep(0.06, 0.46, luma));
    float highMask = smoothstep(0.55, 0.94, luma);
    c += vec3(-0.003, 0.002, 0.011) * shadowMask;
    c += vec3(0.008, 0.004, -0.005) * highMask;
    c += vec3(0.012, 0.017, 0.028) * (1.0 - clamp(luma, 0.0, 1.0)) * MAGIC;
    return max(c, vec3(0.0));
}
#endif

#if TOE_TAA > 0
// Lightweight Contrast Adaptive Sharpening (CAS) to restore crisp pixel-art texture clarity after TAA
vec3 applyCasSharpen(vec2 uv, vec3 center, vec2 px, float amount) {
    if (amount <= 0.001) return center;
    vec2 lo = px * 0.5;
    vec2 hi = 1.0 - lo;
    vec3 n = sanitizeHdr(texture2D(colortex0, clamp(uv + vec2( 0.0,  px.y), lo, hi)).rgb);
    vec3 s = sanitizeHdr(texture2D(colortex0, clamp(uv + vec2( 0.0, -px.y), lo, hi)).rgb);
    vec3 e = sanitizeHdr(texture2D(colortex0, clamp(uv + vec2( px.x,  0.0), lo, hi)).rgb);
    vec3 w = sanitizeHdr(texture2D(colortex0, clamp(uv + vec2(-px.x,  0.0), lo, hi)).rgb);
    vec3 mn = min(center, min(min(n, s), min(e, w)));
    vec3 mx = max(center, max(max(n, s), max(e, w)));
    vec3 avg = (n + s + e + w) * 0.25;
    vec3 detail = center - avg;
    // Attenuate sharpening on high-contrast silhouette edges to prevent ringing
    float contrast = length(mx - mn);
    float edgeDamp = 1.0 - smoothstep(0.25, 0.85, contrast);
    return clamp(center + detail * (amount * 1.6 * edgeDamp), mn, mx);
}
#endif

#if TOE_CINEMATIC_DOF > 0
float postBayer2x2(vec2 p) {
    vec2 cell = mod(floor(p), 2.0);
    return mod(cell.x * 2.0 + cell.y * 3.0, 4.0) * 0.25;
}

float postLinearDepth(vec2 p, float rawDepth) {
    vec4 viewP = gbufferProjectionInverse * vec4(p * 2.0 - 1.0, min(rawDepth, 0.999998) * 2.0 - 1.0, 1.0);
    return -viewP.z / max(viewP.w, 0.0001);
}

vec3 applyCinematicDof(vec2 uv, vec3 baseColor, float rawDepth) {
    if (rawDepth >= 0.9999 || isEyeInWater != 0) return baseColor;
    float centerDist = postLinearDepth(uv, rawDepth);
    if (centerDist < 2.2) return baseColor;
    float focusRaw = texture2D(depthtex0, vec2(0.5, 0.5)).r;
    float focusDist = focusRaw >= 0.9999 ? 48.0 : clamp(postLinearDepth(vec2(0.5, 0.5), focusRaw), 3.0, 80.0);
    float blurAmount = smoothstep(focusDist * 0.35 + 6.0, focusDist * 1.45 + 28.0, abs(centerDist - focusDist));
    float radiusPx = blurAmount * 2.5;
    if (radiusPx < 0.25) return baseColor;

    vec2 pixel = 1.0 / max(vec2(textureSize(colortex0, 0)), vec2(1.0));
    vec2 lo = pixel * 0.5;
    vec2 hi = 1.0 - lo;
    float rot = postBayer2x2(gl_FragCoord.xy) * 6.2831853;
    vec3 sum = baseColor;
    float wSum = 1.0;
    for (int i = 0; i < 8; ++i) {
        float a = rot + float(i) * 2.39996323;
        float r = sqrt((float(i) + 0.5) / 8.0) * radiusPx;
        vec2 sp = clamp(uv + vec2(cos(a), sin(a)) * pixel * r, lo, hi);
        float sd = texture2D(depthtex0, sp).r;
        if (sd >= 0.9999) continue;
        float sDist = postLinearDepth(sp, sd);
        if (sDist < centerDist - 1.4 && sDist < focusDist * 0.85) continue;
        sum += sanitizeHdr(texture2D(colortex0, sp).rgb);
        wSum += 1.0;
    }
    return sum / wSum;
}
#endif
#endif