#if COSMIC_SKY == 1
uniform sampler2D toeCosmicAtlas;
uniform sampler2D toeCosmicDensity;

vec3 distantBody(vec3 sky, vec3 ray, vec3 axis, float radius, vec3 color, float strength) {
    float edge = 1.0 - dot(ray, axis);
    float scale = 0.5 * radius * radius;
    if (edge >= scale * 1.52) return sky;
    vec3 tangent = normalize(cross(vec3(0.0, 1.0, 0.0), axis));
    float drift = dot(ray, tangent) / radius;
    float radiusSquared = edge / scale;
    float veil = 1.0 - smoothstep(0.46, 1.21, radiusSquared);
    float lightSide = smoothstep(-0.86, 0.86, drift + 0.56 * (ray.y-axis.y) / radius);
    float litArc = smoothstep(0.34, 0.86, radiusSquared)
                 * (1.0 - smoothstep(0.83, 1.42, radiusSquared)) * lightSide;
    vec3 silhouette = mix(sky * 0.37 + color * 0.085, sky * 0.65 + color * 0.61, lightSide);
    return mix(sky, silhouette, strength * veil)
         + color * (strength * litArc * 0.12);
}
#endif

vec3 fantasySky(vec3 sky, vec3 ray, vec3 sun, float day, float twilight, float rain, out float starField) {
    starField = 0.0;
    float up = smoothstep(0.0, 0.95, ray.y);
    float clear = 1.0 - rain;
    vec3 daylightColor = mix(vec3(0.015, 0.055, 0.066), vec3(-0.055, -0.10, 0.035), up);
    float sunward = dot(ray, sun) * 0.5 + 0.5;
    vec3 peach = vec3(0.21, 0.065, -0.013);
    vec3 lilac = mix(vec3(0.09, -0.026, 0.12), vec3(-0.034, -0.055, 0.091), up);
    vec3 dusk = mix(lilac, peach, sunward * (1.0 - up));
    sky += clear * FANTASY_CHROMA * (daylightColor * day + dusk * twilight);
#if COSMIC_SKY == 1
    float night = 1.0 - smoothstep(-0.35, 0.04, sun.y);
    float visibleSky = clear * clear * smoothstep(0.035, 0.38, ray.y);
    if (visibleSky > 0.002) {
        vec2 hemisphere = ray.xz / (abs(ray.x) + abs(ray.z) + ray.y);
        vec2 uv = 0.5 + hemisphere * 0.5;
        vec4 field = texture2D(toeCosmicAtlas, uv);
        vec4 density = texture2D(toeCosmicDensity, uv);
        starField = clamp(0.54 * field.g + 0.66 * max(density.r, density.g) + density.a, 0.0, 1.0);
        float definition = mix(0.44, 1.0, night) + 0.19 * twilight;
        float glare = mix(1.0, 0.48, smoothstep(0.93, 0.998, dot(ray, sun)) * day);
        vec3 pigment = mix(vec3(0.17, 0.37, 0.62), vec3(0.66, 0.26, 0.59), field.b);
        vec3 nebula = COSMIC_NEBULA * pigment * field.r * (0.76 + 0.28 * twilight);
        vec3 galaxy = COSMIC_BAND * mix(vec3(0.34, 0.42, 0.71), vec3(0.54, 0.31, 0.65), field.b) * field.g;
        vec3 clusters = COSMIC_BAND * vec3(0.83, 0.68, 1.0) * field.a;
        float pulse = sin(mod(frameTimeCounter, 3600.0) * 0.05026548);
        vec3 lateralArms = vec3(0.27, 0.42, 0.66) * density.r * (0.95 + 0.05 * pulse)
                         + vec3(0.49, 0.27, 0.65) * density.g * (0.96 - 0.04 * pulse);
        vec3 distantDust = mix(vec3(0.17, 0.34, 0.58), vec3(0.57, 0.27, 0.52), field.b) * density.b;
        vec3 focalLight = vec3(0.75, 0.68, 0.93) * density.a;
        vec3 secondary = COSMIC_BAND * (lateralArms * 0.99 + focalLight * 0.60)
                       + COSMIC_NEBULA * distantDust * 0.82;
        float secondaryVisibility = mix(0.36, 0.97, night) + 0.29 * twilight;
        sky += visibleSky * glare * (definition * (nebula + galaxy + clusters) + secondaryVisibility * secondary);
        float bodyStrength = visibleSky * (mix(0.32, 0.71, night) + 0.15 * twilight) * glare;
        sky = distantBody(sky, ray, vec3(-0.646, 0.516, -0.562), 0.093,
                          vec3(0.43, 0.57, 0.75), bodyStrength);
        sky = distantBody(sky, ray, vec3(-0.856, 0.478, -0.197), 0.038,
                          vec3(0.59, 0.47, 0.74), bodyStrength * 0.76);
    }
#endif
    return sky;
}
