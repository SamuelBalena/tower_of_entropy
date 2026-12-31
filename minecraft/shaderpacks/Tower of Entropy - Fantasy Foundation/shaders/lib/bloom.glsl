#if SELECTIVE_BLOOM > 0
uniform sampler2D colortex3;

vec3 selectiveBloom(vec2 uv) {
    vec2 pixel = 1.0 / max(vec2(textureSize(colortex3, 0)), vec2(1.0));
#if TOE_SOFT_BLOOM > 0
    // Two-ring soft emissive halo for torches, lanterns, lava and glowing fungi
    vec2 r1 = pixel * (1.8 + 0.6 * float(SELECTIVE_BLOOM));
    vec2 r2 = pixel * (5.0 + 1.2 * float(SELECTIVE_BLOOM));
    vec2 lo = pixel * 0.5;
    vec2 hi = 1.0 - lo;
    vec3 inner = texture2D(colortex3, uv).rgb * 2.0;
    inner += texture2D(colortex3, clamp(uv + vec2( r1.x,  0.0), lo, hi)).rgb;
    inner += texture2D(colortex3, clamp(uv + vec2(-r1.x,  0.0), lo, hi)).rgb;
    inner += texture2D(colortex3, clamp(uv + vec2( 0.0,  r1.y), lo, hi)).rgb;
    inner += texture2D(colortex3, clamp(uv + vec2( 0.0, -r1.y), lo, hi)).rgb;
    inner += texture2D(colortex3, clamp(uv + vec2( r1.x,  r1.y) * 0.72, lo, hi)).rgb * 0.75;
    inner += texture2D(colortex3, clamp(uv + vec2(-r1.x,  r1.y) * 0.72, lo, hi)).rgb * 0.75;
    inner += texture2D(colortex3, clamp(uv + vec2( r1.x, -r1.y) * 0.72, lo, hi)).rgb * 0.75;
    inner += texture2D(colortex3, clamp(uv + vec2(-r1.x, -r1.y) * 0.72, lo, hi)).rgb * 0.75;
    inner /= 9.0;

    vec3 outer = vec3(0.0);
    outer += texture2D(colortex3, clamp(uv + vec2( r2.x,  0.0), lo, hi)).rgb;
    outer += texture2D(colortex3, clamp(uv + vec2(-r2.x,  0.0), lo, hi)).rgb;
    outer += texture2D(colortex3, clamp(uv + vec2( 0.0,  r2.y), lo, hi)).rgb;
    outer += texture2D(colortex3, clamp(uv + vec2( 0.0, -r2.y), lo, hi)).rgb;
    outer += texture2D(colortex3, clamp(uv + vec2( r2.x,  r2.y) * 0.707, lo, hi)).rgb;
    outer += texture2D(colortex3, clamp(uv + vec2(-r2.x,  r2.y) * 0.707, lo, hi)).rgb;
    outer += texture2D(colortex3, clamp(uv + vec2( r2.x, -r2.y) * 0.707, lo, hi)).rgb;
    outer += texture2D(colortex3, clamp(uv + vec2(-r2.x, -r2.y) * 0.707, lo, hi)).rgb;
    outer *= 0.125;

    float scale = 0.20 + 0.06 * float(SELECTIVE_BLOOM);
    return (inner * 0.62 + outer * 0.38) * scale;
#else
    vec2 stepSize = pixel * (1.25 + float(SELECTIVE_BLOOM));
    vec3 glow = vec3(0.0);
    for (int y = -1; y <= 1; ++y) {
        for (int x = -1; x <= 1; ++x) {
            vec2 p = clamp(uv + vec2(x, y) * stepSize, pixel * 0.5, 1.0 - pixel * 0.5);
            float weight = (x == 0 ? 2.0 : 1.0) * (y == 0 ? 2.0 : 1.0);
            glow += texture2D(colortex3, p).rgb * weight;
        }
    }
    return glow * ((0.12 + 0.045 * float(SELECTIVE_BLOOM)) / 16.0);
#endif
}
#endif

#if TOE_SOFT_BLOOM > 0
// Karis-weighted soft bloom sample: returns vec4(weightedRGB, weight) to suppress 1px reflection firefly pulsing
vec4 softBloomSampleKaris(vec2 p, vec2 lo, vec2 hi, float baseWeight) {
    vec2 cp = clamp(p, lo, hi);
    vec3 c = texture2D(colortex0, cp).rgb;
    float d = texture2D(depthtex0, cp).r;
    float rawLuma = dot(c, vec3(0.2126, 0.7152, 0.0722));
    float luma = min(rawLuma, 1.45);
    vec3 safeC = c * (luma / max(rawLuma, 0.0001));
    float isSky = smoothstep(0.9985, 0.99995, d);
    float threshold = mix(0.84, 0.90, isSky);
    float knee = 0.18;
    float soft = clamp(luma - threshold + knee, 0.0, 2.0 * knee);
    soft = (soft * soft) / (4.0 * knee + 0.0001);
    float contrib = max(luma - threshold, soft) / max(luma, 0.0001);
    vec3 b = safeC * contrib;
    float bLuma = dot(b, vec3(0.2126, 0.7152, 0.0722));
    float kw = baseWeight / (1.0 + bLuma * 1.5);
    return vec4(b * kw, kw);
}

vec3 cinematicSoftBloom(vec2 uv) {
    vec2 pixel = 1.0 / max(vec2(textureSize(colortex0, 0)), vec2(1.0));
    vec2 lo = pixel * 0.5;
    vec2 hi = 1.0 - lo;

    // Dense overlapping 3-ring Karis-averaged Gaussian bloom (2.5px, 6.5px, 12.5px)
    vec2 r1 = pixel * 2.5;
    vec4 tAcc = softBloomSampleKaris(uv, lo, hi, 1.6);
    tAcc += softBloomSampleKaris(uv + vec2( r1.x,  0.0), lo, hi, 1.0);
    tAcc += softBloomSampleKaris(uv + vec2(-r1.x,  0.0), lo, hi, 1.0);
    tAcc += softBloomSampleKaris(uv + vec2( 0.0,  r1.y), lo, hi, 1.0);
    tAcc += softBloomSampleKaris(uv + vec2( 0.0, -r1.y), lo, hi, 1.0);
    tAcc += softBloomSampleKaris(uv + vec2( r1.x,  r1.y) * 0.707, lo, hi, 1.0);
    tAcc += softBloomSampleKaris(uv + vec2(-r1.x,  r1.y) * 0.707, lo, hi, 1.0);
    tAcc += softBloomSampleKaris(uv + vec2( r1.x, -r1.y) * 0.707, lo, hi, 1.0);
    tAcc += softBloomSampleKaris(uv + vec2(-r1.x, -r1.y) * 0.707, lo, hi, 1.0);
    vec3 tight = tAcc.rgb / max(tAcc.a, 0.001);

    vec2 r2 = pixel * 6.5;
    vec4 mAcc = vec4(0.0);
    mAcc += softBloomSampleKaris(uv + vec2( 0.924,  0.383) * r2, lo, hi, 1.0);
    mAcc += softBloomSampleKaris(uv + vec2(-0.924, -0.383) * r2, lo, hi, 1.0);
    mAcc += softBloomSampleKaris(uv + vec2(-0.383,  0.924) * r2, lo, hi, 1.0);
    mAcc += softBloomSampleKaris(uv + vec2( 0.383, -0.924) * r2, lo, hi, 1.0);
    mAcc += softBloomSampleKaris(uv + vec2( 0.383,  0.924) * r2, lo, hi, 1.0);
    mAcc += softBloomSampleKaris(uv + vec2(-0.383, -0.924) * r2, lo, hi, 1.0);
    mAcc += softBloomSampleKaris(uv + vec2(-0.924,  0.383) * r2, lo, hi, 1.0);
    mAcc += softBloomSampleKaris(uv + vec2( 0.924, -0.383) * r2, lo, hi, 1.0);
    vec3 mid = mAcc.rgb / max(mAcc.a, 0.001);

    vec2 r3 = pixel * 12.5;
    vec4 wAcc = vec4(0.0);
    wAcc += softBloomSampleKaris(uv + vec2( r3.x,  0.0), lo, hi, 1.0);
    wAcc += softBloomSampleKaris(uv + vec2(-r3.x,  0.0), lo, hi, 1.0);
    wAcc += softBloomSampleKaris(uv + vec2( 0.0,  r3.y), lo, hi, 1.0);
    wAcc += softBloomSampleKaris(uv + vec2( 0.0, -r3.y), lo, hi, 1.0);
    wAcc += softBloomSampleKaris(uv + vec2( r3.x,  r3.y) * 0.707, lo, hi, 1.0);
    wAcc += softBloomSampleKaris(uv + vec2(-r3.x,  r3.y) * 0.707, lo, hi, 1.0);
    wAcc += softBloomSampleKaris(uv + vec2( r3.x, -r3.y) * 0.707, lo, hi, 1.0);
    wAcc += softBloomSampleKaris(uv + vec2(-r3.x, -r3.y) * 0.707, lo, hi, 1.0);
    vec3 wide = wAcc.rgb / max(wAcc.a, 0.001);

    vec3 bloom = tight * 0.44 + mid * 0.36 + wide * 0.20;
    bloom = min(bloom / (1.0 + bloom * 0.90), vec3(0.58));
    return bloom * (TOE_BLOOM_STRENGTH * 1.25);
}
#endif