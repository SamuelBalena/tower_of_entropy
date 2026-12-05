uniform float frameTimeCounter;
#include "/lib/dungeon_profile.glsl"
#include "/lib/celestial.glsl"
#include "/lib/cloudscape.glsl"
#ifdef TOE_MAIN_SKY
#include "/lib/fantasy_sky.glsl"
#include "/lib/region.glsl"
#if AURORA == 1
#include "/lib/aurora.glsl"
#endif
#endif

#if DIMENSION_FOG > 0
#include "/lib/dimension_atmosphere.glsl"
#endif

vec3 renderSkydome(vec3 ray, vec3 sun, vec3 moon) {
#if DIMENSION_FOG > 0
    if (toeNether > 0.5) return fogColor;
    if (toeEnd > 0.5) return endSky(ray);
#endif
    float rain = clamp(rainStrength, 0.0, 1.0);
    float day = smoothstep(-0.17, 0.24, sun.y);
    float twilight = (1.0 - smoothstep(0.07, 0.56, abs(sun.y))) * smoothstep(-0.32, -0.07, sun.y);
    float up = smoothstep(-0.03, 0.88, ray.y);
    if (toeDungeonAtmosphere > 0) {
        DungeonAtmosphere profile = dungeonAtmosphere();
        vec3 sky = mix(profile.horizon, profile.zenith, up) * mix(0.36, 1.0, day);
        return sky + profile.horizon * twilight * 0.17;
    }
    vec3 horizon = mix(vec3(0.19, 0.21, 0.34), vec3(0.65, 0.86, 0.94), day);
    vec3 dome = mix(vec3(0.083, 0.10, 0.24), vec3(0.25, 0.65, 0.88), day);
    vec3 zenith = mix(vec3(0.034, 0.059, 0.16), vec3(0.11, 0.36, 0.69), day);
    float warmSide = 0.5 + 0.5 * dot(normalize(vec3(ray.x, 0.001, ray.z)), normalize(vec3(sun.x, 0.001, sun.z)));
    float dawn = smoothstep(-0.4, 0.4, sun.x);
    vec3 warm = mix(vec3(0.98, 0.48, 0.31), vec3(0.87, 0.56, 0.58), dawn);
    horizon = mix(horizon, mix(vec3(0.46, 0.37, 0.56), warm, warmSide), twilight * 0.91);
    dome = mix(dome, mix(vec3(0.25, 0.25, 0.49), vec3(0.63, 0.38, 0.51), warmSide), twilight * 0.60);
    vec3 sky = mix(mix(horizon, dome, smoothstep(0.0, 0.42, up)), zenith, smoothstep(0.19, 1.0, up));
    sky = mix(sky, mix(vec3(0.12, 0.15, 0.23), vec3(0.43, 0.51, 0.62), day), rain * 0.82);
    float starField = 0.0;
#if defined(TOE_MAIN_SKY)
    if (toeOverworld > 0.5) sky = fantasySky(sky, ray, sun, day, twilight, rain, starField);
#endif
    float night = (1.0 - smoothstep(-0.29, -0.08, sun.y)) * (1.0 - rain);
#if defined(TOE_MAIN_SKY) && AURORA == 1
#if WINTER_WEATHER > 0
    sky += auroraLight(ray, sun, max(rain, toeCold * rain * (1.0 + thunderStrength * 0.36)));
#else
    sky += auroraLight(ray, sun, rain);
#endif
#endif
    float stellarDensity = 0.0;
    bool fineStars = true;
#if defined(TOE_MAIN_SKY) && COSMIC_SKY == 1
    if (toeOverworld > 0.5) {
        stellarDensity = 0.040 + 0.067 * starField;
        fineStars = sun.y < 0.18;
        float solarGlare = smoothstep(0.88, 0.995, dot(ray, sun));
        night = night * 1.21 + (0.10 * day + 0.13 * twilight) * (1.0 - rain) * (1.0 - solarGlare);
    }
#endif
    if (night > 0.001) sky += starLight(ray, night, stellarDensity, fineStars);
    sky = celestialLight(sky, ray, sun, moon, 1.0 - rain);
#ifdef REFLECTION_SKY_WITHOUT_CLOUDS
    return sky;
#else
    return shadeClouds(sky, ray, sun, moon, day, twilight, rain);
#endif
}
