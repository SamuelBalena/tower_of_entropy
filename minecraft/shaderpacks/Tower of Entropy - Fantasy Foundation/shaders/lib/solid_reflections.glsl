uniform sampler2D colortex6;

vec3 solidReflection(vec2 uv, vec3 position) {
#if TOE_DIAG_REFLECTIONS == 0
    return vec3(0.0);
#else
    vec4 surface = texture2D(colortex6, uv);
    float distanceToEye = -position.z;
    if (surface.b < 0.005 || abs(surface.a - distanceToEye) > max(0.008, distanceToEye * 0.0014) || distanceToEye > 38.0)
        return vec3(0.0);

    vec2 xy = surface.rg * 2.0 - 1.0;
    vec3 n = vec3(xy, 1.0 - abs(xy.x) - abs(xy.y));
    n.xy += vec2(n.x < 0.0 ? 1.0 : -1.0, n.y < 0.0 ? 1.0 : -1.0) * max(-n.z, 0.0);
    float nLen = length(n);
    if (nLen < 0.0001) return vec3(0.0);
    n /= nLen;
    vec3 ray = reflect(normalize(position), n);
    vec3 origin = position + n * 0.06;
    // Denser deterministic ray steps prevent hit/miss flashing when moving the camera
    const int taps = 6 * SOLID_REFLECTIONS;
    float previous = 0.035;
    for (int i = 1; i <= taps; ++i) {
        float fi = float(i);
        float travel = 0.10 + fi * (0.14 + fi * 0.034);
        vec3 point = origin + ray * travel;
        vec2 hit;
        if (!screenProjection(point, hit)) break;
        float depth = texture2D(depthtex0, hit).r;
        if (depth < 0.999999 && screenViewPosition(hit, depth).z > point.z) {
            float hi = travel;
            float lo = previous;
            for (int j = 0; j < 4; ++j) {
                float mid = (hi + lo) * 0.5;
                vec3 candidate = origin + ray * mid;
                if (!screenProjection(candidate, hit)) return vec3(0.0);
                if (screenViewPosition(hit, texture2D(depthtex0, hit).r).z > candidate.z) hi = mid;
                else lo = mid;
            }
            point = origin + ray * hi;
            if (!screenProjection(point, hit)) break;
            float hitDepth = texture2D(depthtex0, hit).r;
            if (hitDepth >= 0.9999) break;
            vec3 back = screenViewPosition(hit, hitDepth);
            float error = back.z - point.z;
            vec2 border = min(hit, 1.0 - hit);
            // Wide, soft confidence ramps prevent sudden hit/miss pops at edges or grazing angles
            float confidence = smoothstep(0.03, 0.18, min(border.x, border.y))
                             * (1.0 - smoothstep(0.03, 0.28, error))
                             * smoothstep(0.14, 0.55, dot(back - position, n))
                             * (1.0 - smoothstep(14.0, 36.0, distanceToEye));
            if (confidence <= 0.001) return vec3(0.0);
            // Small pre-filtered fetch + soft radiance cap prevents bright pixel flashes & bloom pulsing
            vec2 dUV = vec2(0.0011, 0.0019);
            vec3 s0 = texture2D(colortex0, hit).rgb;
            vec3 s1 = texture2D(colortex0, clamp(hit + vec2( dUV.x,  0.0), vec2(0.002), vec2(0.998))).rgb;
            vec3 s2 = texture2D(colortex0, clamp(hit + vec2(-dUV.x,  0.0), vec2(0.002), vec2(0.998))).rgb;
            vec3 s3 = texture2D(colortex0, clamp(hit + vec2( 0.0,  dUV.y), vec2(0.002), vec2(0.998))).rgb;
            vec3 s4 = texture2D(colortex0, clamp(hit + vec2( 0.0, -dUV.y), vec2(0.002), vec2(0.998))).rgb;
            vec3 refl = (s0 * 2.0 + s1 + s2 + s3 + s4) / 6.0;
            float rLuma = dot(refl, vec3(0.2126, 0.7152, 0.0722));
            refl *= 1.0 / (1.0 + max(rLuma - 0.50, 0.0) * 1.65);
            refl = min(refl, vec3(0.78));
            return refl * (surface.b * confidence);
        }
        previous = travel;
    }
    return vec3(0.0);
#endif
}