uniform int worldDay;

float auroraHash(float n) {
    return fract(sin(n * 19.191 + 2.71) * 4375.11);
}

vec3 auroraCurtain(vec3 ray, float phase, float offset, float detail) {
    // Three-dimensional direction remains continuous through the azimuth seam.
    float a = dot(ray.xz, vec2(0.58, 0.81));
    float s = dot(ray.xz, vec2(-0.81, 0.58));
    float drift = sin(s * 3.2 - phase * 0.19 + offset);
    float fold = sin(s * 6.0 + phase * 0.42 + offset + drift * 0.28)
               + 0.34 * sin(s * 13.0 - phase * 0.28 + offset * 2.0);
    float base = 0.35 + 0.066 * fold + offset * 0.059 + a * 0.062;
    float height = (ray.y - base) / (0.25 + 0.052 * fold);
    float vertical = smoothstep(-0.11, 0.09, height) * (1.0 - smoothstep(0.14, 1.0, height));
    float silk = 0.56 + 0.30 * sin(s * 27.0 + fold * 3.0 + phase * 0.50 + height * 2.0);
    silk += detail * 0.14 * sin(s * 59.0 + fold * 7.0 - phase + height * 3.6);
    float arc = smoothstep(-0.65, 0.08, a) * (0.60 + 0.40 * cos(s * 3.7 + offset));
    float hemDistance = (height - 0.05) * 8.0;
    float hem = exp(-hemDistance * hemDistance);

    float accent = 0.5 + 0.5 * sin(s * 8.2 + phase * 0.23 + fold * 0.7 + offset);
    vec3 green = mix(vec3(0.09, 0.76, 0.43), vec3(0.13, 0.72, 0.68),
                     smoothstep(0.12, 0.87, accent));
    vec3 blue = mix(vec3(0.15, 0.64, 0.76), vec3(0.25, 0.42, 0.78),
                    smoothstep(0.30, 0.76, height));
    vec3 violet = mix(vec3(0.40, 0.29, 0.70), vec3(0.72, 0.38, 0.63),
                      smoothstep(0.80, 1.0, accent));
    vec3 spectrum = mix(green, blue, smoothstep(0.16, 0.69, height + offset * 0.12));
    spectrum = mix(spectrum, violet, smoothstep(0.35, 0.80, height) * smoothstep(0.48, 0.94, accent));
    spectrum = mix(spectrum, vec3(0.74, 0.43, 0.62),
                   hem * smoothstep(0.90, 1.0, accent) * 0.25);
    float luminance = dot(spectrum, vec3(0.2126, 0.7152, 0.0722));
    spectrum = mix(vec3(luminance), spectrum, AURORA_COLOR);
    return spectrum * (vertical * silk * (0.71 + 0.29 * hem) * arc * (0.94 + 0.06 * drift));
}

vec3 auroraLight(vec3 ray, vec3 sun, float rain) {
    float night = smoothstep(0.16, 0.37, -sun.y);
    float weather = 1.0 - smoothstep(0.12, 0.75, max(rain, thunderStrength));
    float active = night * weather * toeCold * toeOverworld;
    if (active < 0.002 || ray.y < 0.045 || ray.y > 0.85) return vec3(0.0);

    float chance = auroraHash(mod(float(worldDay), 8192.0));
    float occurrence = AURORA_FREQUENCY >= 0.999 ? 1.0 : 1.0 - smoothstep(AURORA_FREQUENCY * 0.88, AURORA_FREQUENCY, chance);
    if (occurrence < 0.002) return vec3(0.0);

    float phase = frameTimeCounter * 0.17 * AURORA_SPEED + chance * 6.2831853;
    vec3 emission = auroraCurtain(ray, phase, 0.0, 0.0) * 0.89;
#if AURORA_QUALITY >= 2
    emission += auroraCurtain(ray, phase * 0.83 + 1.7, 1.05, 0.7) * 0.36;
#endif
#if AURORA_QUALITY >= 3
    emission += auroraCurtain(ray, phase * 0.76 + 3.8, -0.55, 1.0) * 0.20;
#endif
    float horizon = smoothstep(0.05, 0.23, ray.y);
    return emission * (active * occurrence * horizon * AURORA_INTENSITY);
}
