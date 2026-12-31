uniform sampler2D shadowtex0;
uniform mat4 shadowProjection;
varying vec3 shadowViewPos, shadowViewNormal;

#if ADVANCED_SHADOWS >= 2 && SHADOW_FILTER > 0
float penumbraScale(vec3 coord, vec2 texel, vec2 gradient, float bias) {
    float blockers = 0.0;
    float separation = 0.0;
    for (int i = 0; i < 4; ++i) {
        vec2 delta = vec2(mod(float(i), 2.0) * 2.0 - 1.0, floor(float(i) * 0.5) * 2.0 - 1.0)
                   * texel * 1.5;
        float gap = coord.z + dot(delta, gradient) - bias - texture2D(shadowtex0, coord.xy + delta).r;
        float blocker = step(0.00005, gap);
        separation += max(gap, 0.0);
        blockers += blocker;
    }
    float distance = separation / max(blockers, 1.0) * (2.0 / abs(shadowProjection[2][2]));
    return mix(1.0, 1.28 + 0.40 * float(ADVANCED_SHADOWS), smoothstep(0.12, 4.4, distance));
}
#endif

float compareShadow(vec2 uv, float depth) {
    return step(depth, texture2D(shadowtex0, uv).r);
}

// Continuous 2x2 bilinear PCF eliminates discrete texel-snap flickering as the sun ticks or camera moves
float compareShadowBilinear(vec2 uv, float depth, vec2 texel, vec2 depthGradient) {
    vec2 tc = uv / texel - 0.5;
    vec2 f = fract(tc);
    vec2 base = (floor(tc) + 0.5) * texel;
    vec2 stepX = vec2(texel.x, 0.0);
    vec2 stepY = vec2(0.0, texel.y);
    float d00 = depth + dot(base - uv, depthGradient);
    float d10 = d00 + depthGradient.x * texel.x;
    float d01 = d00 + depthGradient.y * texel.y;
    float d11 = d10 + depthGradient.y * texel.y;
    float s00 = step(d00, texture2D(shadowtex0, base).r);
    float s10 = step(d10, texture2D(shadowtex0, base + stepX).r);
    float s01 = step(d01, texture2D(shadowtex0, base + stepY).r);
    float s11 = step(d11, texture2D(shadowtex0, base + stepX + stepY).r);
    return mix(mix(s00, s10, f.x), mix(s01, s11, f.x), f.y);
}

#if TOE_FOLIAGE_SSS > 0 && SHADOW_FILTER > 0
float shadowTapBilinear(vec2 base, vec2 offset, vec2 stride, float depth, vec2 depthStep, vec2 texel, vec2 depthGradient) {
    return compareShadowBilinear(base + offset * stride, depth + dot(offset, depthStep), texel, depthGradient);
}
#endif

float sunVisibility(vec3 viewPos, float incidence) {
    vec3 normal = normalize(shadowViewNormal + vec3(0.0, 0.0, 0.00001));
    float slope = sqrt(max(1.0 - incidence * incidence, 0.0));
    float normalBias = mix(0.016, 0.055, slope);
#if ADVANCED_SHADOWS > 0 && SHADOW_FILTER > 0
    normalBias *= mix(0.96, 1.12, slope);
#endif
    vec3 receiver = shadowViewPos + normal * normalBias;
    vec4 projected = shadowProjection * vec4(receiver, 1.0);
    vec3 coord = projected.xyz / max(projected.w, 0.0001) * 0.5 + 0.5;
    vec2 texel = vec2(1.0 / float(SHADOW_RESOLUTION));
    vec2 border = min(coord.xy, 1.0 - coord.xy);
    float edge = min(border.x, border.y);
    float range = 1.0 - smoothstep(shadowDistance * 0.78, shadowDistance, length(viewPos));
    float guard = 2.5 * texel.x;
#if ADVANCED_SHADOWS >= 2 && SHADOW_FILTER > 0
    guard = 4.5 * texel.x;
#endif
    if (edge < guard || coord.z <= 0.0 || coord.z >= 1.0 || range <= 0.0) return 1.0;

    // Continuous plane-slope projection without floor() quantization jumps
    float normalZ = max(abs(normal.z), 0.14) * (normal.z < 0.0 ? -1.0 : 1.0);
    vec2 depthGradient = -normal.xy / normalZ * shadowProjection[2][2]
                         / vec2(shadowProjection[0][0], shadowProjection[1][1]);
    float bias = 0.028 * abs(shadowProjection[2][2]) * 0.5;
    float depth = coord.z - bias;
    vec2 stride = texel;
#if ADVANCED_SHADOWS >= 2 && SHADOW_FILTER > 0
    stride *= penumbraScale(coord, texel, depthGradient, bias);
#endif
    vec2 depthStep = depthGradient * stride;

#if TOE_FOLIAGE_SSS > 0 && SHADOW_FILTER > 0
    // Static Gaussian-weighted bilinear PCF disk (zero texel-snap jumping & zero rotation boiling)
    vec2 pStride = stride * 1.15;
    vec2 pDepthStep = depthGradient * pStride;
    float visibility = compareShadowBilinear(coord.xy, depth, texel, depthGradient) * 1.6;
#if SHADOW_FILTER == 1
    visibility += shadowTapBilinear(coord.xy, vec2( 0.866,  0.500), pStride, depth, pDepthStep, texel, depthGradient);
    visibility += shadowTapBilinear(coord.xy, vec2(-0.866,  0.500), pStride, depth, pDepthStep, texel, depthGradient);
    visibility += shadowTapBilinear(coord.xy, vec2( 0.866, -0.500), pStride, depth, pDepthStep, texel, depthGradient);
    visibility += shadowTapBilinear(coord.xy, vec2(-0.866, -0.500), pStride, depth, pDepthStep, texel, depthGradient);
    visibility *= 1.0 / 5.6;
#else
    // Smooth 9-tap bilinear disk (= 36 bilinearly weighted shadow texels, rock-solid under motion & sun ticks)
    visibility += shadowTapBilinear(coord.xy, vec2( 0.500,  0.289), pStride, depth, pDepthStep, texel, depthGradient) * 1.2;
    visibility += shadowTapBilinear(coord.xy, vec2(-0.500, -0.289), pStride, depth, pDepthStep, texel, depthGradient) * 1.2;
    visibility += shadowTapBilinear(coord.xy, vec2(-0.289,  0.500), pStride, depth, pDepthStep, texel, depthGradient) * 1.2;
    visibility += shadowTapBilinear(coord.xy, vec2( 0.289, -0.500), pStride, depth, pDepthStep, texel, depthGradient) * 1.2;
    visibility += shadowTapBilinear(coord.xy, vec2( 0.966,  0.259), pStride, depth, pDepthStep, texel, depthGradient) * 0.8;
    visibility += shadowTapBilinear(coord.xy, vec2(-0.966, -0.259), pStride, depth, pDepthStep, texel, depthGradient) * 0.8;
    visibility += shadowTapBilinear(coord.xy, vec2(-0.259,  0.966), pStride, depth, pDepthStep, texel, depthGradient) * 0.8;
    visibility += shadowTapBilinear(coord.xy, vec2( 0.259, -0.966), pStride, depth, pDepthStep, texel, depthGradient) * 0.8;
    visibility *= 1.0 / 9.6;
#endif
#else
    float visibility = compareShadowBilinear(coord.xy, depth, texel, depthGradient);
#if SHADOW_FILTER == 1
    visibility += compareShadowBilinear(coord.xy - vec2(stride.x, 0.0), depth - depthStep.x, texel, depthGradient);
    visibility += compareShadowBilinear(coord.xy + vec2(stride.x, 0.0), depth + depthStep.x, texel, depthGradient);
    visibility += compareShadowBilinear(coord.xy - vec2(0.0, stride.y), depth - depthStep.y, texel, depthGradient);
    visibility += compareShadowBilinear(coord.xy + vec2(0.0, stride.y), depth + depthStep.y, texel, depthGradient);
    visibility *= 0.2;
#elif SHADOW_FILTER == 2
    for (int y = -1; y <= 1; ++y)
        for (int x = -1; x <= 1; ++x)
            if (x != 0 || y != 0) visibility += compareShadowBilinear(coord.xy + vec2(x, y) * stride,
                                                                     depth + dot(vec2(x, y), depthStep), texel, depthGradient);
    visibility *= 1.0 / 9.0;
#endif
#endif
    return mix(1.0, visibility, range * smoothstep(guard, 0.07, edge));
}

#if TOE_FOLIAGE_SSS > 0
// Normal-independent, bilinear flicker-free shadow visibility for swaying foliage translucency
float foliageShadowVisibility(vec3 viewPos) {
    vec4 projected = shadowProjection * vec4(shadowViewPos + vec3(0.0, 0.0, 0.14), 1.0);
    vec3 coord = projected.xyz / max(projected.w, 0.0001) * 0.5 + 0.5;
    vec2 texel = vec2(1.0 / float(SHADOW_RESOLUTION));
    vec2 border = min(coord.xy, 1.0 - coord.xy);
    float edge = min(border.x, border.y);
    float range = 1.0 - smoothstep(shadowDistance * 0.72, shadowDistance, length(viewPos));
    float guard = 3.0 * texel.x;
    if (edge < guard || coord.z <= 0.0 || coord.z >= 1.0 || range <= 0.0) return 1.0;
    float depth = coord.z - 0.055 * abs(shadowProjection[2][2]) * 0.5;
    vec2 zeroGrad = vec2(0.0);
    vec2 s = texel * 1.6;
    float vis = compareShadowBilinear(coord.xy, depth, texel, zeroGrad)
              + compareShadowBilinear(coord.xy + vec2( s.x,  0.0), depth, texel, zeroGrad)
              + compareShadowBilinear(coord.xy + vec2(-s.x,  0.0), depth, texel, zeroGrad)
              + compareShadowBilinear(coord.xy + vec2( 0.0,  s.y), depth, texel, zeroGrad)
              + compareShadowBilinear(coord.xy + vec2( 0.0, -s.y), depth, texel, zeroGrad);
    vis *= 0.2;
    return mix(1.0, vis, range * smoothstep(guard, 0.08, edge));
}
#endif