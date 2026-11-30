#if COSMIC_SKY == 1
uniform sampler2D toeCosmicAtlas;

vec3 distantBody(vec3 sky, vec3 ray, vec3 axis, float radius, vec3 color,
                 vec3 sunlight, float phase, float clear) {
    float alignment = dot(ray, axis);
    float edge = 1.0 - alignment;
    float limit = radius * radius * 0.5;
    if (edge > limit * 1.65) return sky;
    vec3 right = normalize(cross(vec3(0.0, 1.0, 0.0), axis));
    vec2 p = vec2(dot(ray, right), dot(ray, cross(axis, right))) / radius;
    float r = length(p);
    float disc = 1.0 - smoothstep(0.955, 1.015, r);
    float limb = exp(-22.0 * abs(r - 0.985)) * (1.0 - smoothstep(1.0, 1.14, r));
    vec3 normal = vec3(p, sqrt(max(1.0 - dot(p,p), 0.0)));
    vec3 key = normalize(vec3(dot(sunlight, right), 0.28, 0.63));
    float lighting = smoothstep(-0.25, 0.65, dot(normal, key));
    float latitude = p.y + 0.29 * p.x;
    float belts = sin(24.0 * latitude + 1.8 * sin(p.x * 4.0 + phase));
    float wisps = sin(67.0 * latitude + 2.1 * sin(p.x * 7.0 + p.y * 2.0));
    vec3 pigment = color * (0.45 + lighting * 0.44 + belts * 0.065 + wisps * 0.028);
    pigment += vec3(0.09, 0.14, 0.20) * lighting * pow(r, 3.0);
    return mix(sky, pigment, clear * disc) + clear * limb * color * 0.15;
}
#endif

vec3 fantasySky(vec3 sky, vec3 ray, vec3 sun, float day, float twilight, float rain) {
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
        vec4 field = texture2D(toeCosmicAtlas, 0.5 + hemisphere * 0.5);
        float definition = mix(0.44, 1.0, night) + 0.19 * twilight;
        float glare = mix(1.0, 0.48, smoothstep(0.93, 0.998, dot(ray, sun)) * day);
        vec3 pigment = mix(vec3(0.17, 0.37, 0.62), vec3(0.66, 0.26, 0.59), field.b);
        vec3 nebula = COSMIC_NEBULA * pigment * field.r * (0.76 + 0.28 * twilight);
        vec3 galaxy = COSMIC_BAND * mix(vec3(0.34, 0.42, 0.71), vec3(0.54, 0.31, 0.65), field.b) * field.g;
        vec3 clusters = COSMIC_BAND * vec3(0.83, 0.68, 1.0) * field.a;
        sky += visibleSky * glare * definition * (nebula + galaxy + clusters);
        float bodyStrength = visibleSky * mix(0.45, 0.87, night) * glare;
        sky = distantBody(sky, ray, vec3(-0.646, 0.516, -0.562), 0.089,
                          vec3(0.48, 0.68, 0.85), sun, 0.2, bodyStrength);
        sky = distantBody(sky, ray, vec3(-0.856, 0.478, -0.197), 0.035,
                          vec3(0.73, 0.58, 0.85), sun, 2.2, bodyStrength * 0.86);
    }
#endif
    return sky;
}
