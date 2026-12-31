#include "/lib/dungeon_profile.glsl"

struct FogProfile {
    vec3 tint;
    float distanceDensity;
    float heightDensity;
    float ceiling;
};

#ifdef WEATHER
varying vec4 weatherFog;
varying vec3 weatherFogProfile;
#endif

FogProfile fogProfile() {
    float forest = toeForest * (1.0 - toeDry);
    float marsh = toeMarsh * (1.0 - toeDry);
    float mountain = toeMountain;
    vec3 tint = vec3(0.84, 0.91, 0.97);
    tint = mix(tint, vec3(0.77, 0.89, 0.83), forest * 0.58 + marsh * 0.40);
    tint = mix(tint, vec3(0.68, 0.82, 1.00), toeCold * 0.73);
    tint = mix(tint, vec3(1.03, 0.88, 0.69), toeDry * 0.65);
    return FogProfile(tint, 0.0380 + forest * 0.0010 + mountain * 0.0012
        + toeCold * 0.0012 + marsh * 0.0020, (1.0 - toeDry * 0.91)
        * (0.0024 + forest * 0.0012 + marsh * 0.0028 + toeCold * 0.0012),
        94.0 + 10.0 * mountain + 4.0 * toeCold);
}

float fogDawn() {
    float time = float(worldTime);
    return max(smoothstep(21500.0, 24000.0, time), 1.0 - smoothstep(0.0, 4200.0, time));
}

float fogMorningVariation() {
    // The pre-dawn buildup and the following morning share the same daily phase.
    float morningDay = float(worldDay) + step(21500.0, float(worldTime));
    return fogDawn() * (0.63 + 0.37 * cos(morningDay * 1.71));
}

float fogAmount() {
#if FOG_MODE == 1
    return FOG_INTENSITY * 0.56;
#elif FOG_MODE == 2
    return FOG_INTENSITY * 0.9;
#elif FOG_MODE == 3
    return FOG_INTENSITY * 1.52;
#else
    return FOG_INTENSITY;
#endif
}

vec3 fogScattering(FogProfile profile, vec3 sun, vec3 moon) {
    float morning = fogDawn();
    float day = smoothstep(-0.27, 0.28, sun.y);
    float twilight = (1.0 - smoothstep(0.015, 0.32, abs(sun.y))) * (1.0 - rainStrength);
    float lunar = smoothstep(0.0, 0.65, moon.y) * (0.5 + 0.5 * cos(float(moonPhase) * 0.7853982));
    vec3 night = vec3(0.10, 0.13, 0.19) + vec3(0.018, 0.025, 0.036) * lunar * (1.0 - rainStrength);
#if TOE_AERIAL_HAZE > 0
    vec3 color = mix(night, vec3(0.25, 0.31, 0.41), day);
    vec3 warm = mix(vec3(0.46, 0.36, 0.31), vec3(0.50, 0.40, 0.35), morning);
    color = mix(color, warm, twilight * 0.32);
#else
    vec3 color = mix(night, vec3(0.22, 0.27, 0.36), day);
    vec3 warm = mix(vec3(0.40, 0.32, 0.30), vec3(0.44, 0.37, 0.36), morning);
    color = mix(color, warm, twilight * 0.22);
#endif
    vec3 overcast = mix(vec3(0.17, 0.21, 0.29), vec3(0.24, 0.29, 0.38), day);
    color = mix(color, overcast, rainStrength * 0.86);
    color = mix(color, color * profile.tint, 0.18);
#if WINTER_WEATHER > 0
    float storm = toeCold * rainStrength * (0.32 + 0.68 * thunderStrength);
    vec3 stormTint = mix(vec3(0.29, 0.35, 0.47), vec3(0.69, 0.76, 0.83), smoothstep(-0.2, 0.22, sun.y));
    color = mix(color, stormTint, storm * 0.40);
#endif
    return color;
}

float lowFogDensity(float height, float ceiling) {
    float x = clamp((ceiling - height) / 31.0, 0.0, 1.0);
    return x * x * (3.0 - 2.0 * x);
}

#if TOE_AERIAL_HAZE > 0
float hgPhase(float cosTheta, float g) {
    float g2 = g * g;
    float denom = max(1.0 + g2 - 2.0 * g * cosTheta, 0.002);
    return (1.0 - g2) / (12.5663706 * pow(denom, 1.5));
}
#endif

#ifdef TOE_WEATHER_VERTEX
void prepareWeatherFog() {
    // The fog profile and light scattering depend on frame uniforms, not flake position.
    FogProfile profile = fogProfile();
    vec3 sun = normalize(mat3(gbufferModelViewInverse) * sunPosition);
    vec3 moon = normalize(mat3(gbufferModelViewInverse) * moonPosition);
    weatherFog = vec4(fogScattering(profile, sun, moon), fogMorningVariation());
    weatherFogProfile = vec3(profile.distanceDensity, profile.heightDensity, profile.ceiling);
}
#else
#if SUN_RAYS > 0 && defined(WORLD_LIGHTING)
#include "/lib/sun_rays.glsl"
#endif

vec3 applyCinematicFog(vec3 color, vec3 legacyTint, float legacyFog, vec3 view, float skyLight) {
    if (toeDungeonAtmosphere > 0 && isEyeInWater == 0) {
        DungeonAtmosphere profile = dungeonAtmosphere();
        float exposed = smoothstep(0.18, 0.75, skyLight);
        float distance = max(length(view) - mix(13.0, 8.0, exposed), 0.0);
        float low = 1.0 - smoothstep(42.0, 112.0, cameraPosition.y + view.y * 0.25);
        float opticalDepth = distance * profile.density * mix(0.28, 1.0 + 0.45 * low, exposed);
        float amount = min(0.69, (1.0 - exp(-opticalDepth)) * fogAmount());
        vec3 tint = profile.fog * mix(0.29, 0.86, exposed) * mix(1.0, 0.78, rainStrength);
        return mix(mix(color, tint, amount), tint, legacyFog);
    }
#if DIMENSION_FOG > 0
    if (isEyeInWater == 0 && (toeNether + toeEnd) > 0.5) return dimensionFog(color, fogColor, legacyFog, view);
#endif
    if (toeOverworld < 0.5 || isEyeInWater != 0 || fogEnd < 28.0) {
        return mix(color, legacyTint, legacyFog);
    }

    float distanceToEye = length(view);
    float openAir = smoothstep(0.02, 0.20, skyLight);
    if (distanceToEye < 14.0 || openAir < 0.002) return color;

#ifdef WEATHER
    FogProfile profile = FogProfile(vec3(0.0), weatherFogProfile.x, weatherFogProfile.y, weatherFogProfile.z);
    vec3 displacement = weatherPosition;
#else
    FogProfile profile = fogProfile();
    vec3 displacement = mat3(gbufferModelViewInverse) * view;
#endif
    float nearHeight = cameraPosition.y;
    float farHeight = nearHeight + displacement.y;
    float ceiling = profile.ceiling;
#if FOG_QUALITY >= 2
    vec2 field = (cameraPosition.xz + displacement.xz * 0.52) * 0.023;
    ceiling += sin(field.x + sin(field.y * 0.72)) * 4.2;
#endif
    float midpoint = lowFogDensity(mix(nearHeight, farHeight, 0.50), ceiling);
#if FOG_QUALITY >= 3
    float nearSample = lowFogDensity(mix(nearHeight, farHeight, 0.16), ceiling);
    float farSample = lowFogDensity(mix(nearHeight, farHeight, 0.84), ceiling);
    float layer = (nearSample + midpoint + farSample) / 3.0;
#elif FOG_QUALITY >= 2
    float layer = (lowFogDensity(nearHeight, ceiling) + 4.0 * midpoint + lowFogDensity(farHeight, ceiling)) / 6.0;
#else
    float layer = midpoint;
#endif
#ifdef WEATHER
    float morning = weatherFog.w;
#else
    float morning = fogMorningVariation();
#endif
    float weather = 1.0 + 0.18 * rainStrength + 0.18 * thunderStrength;
    // Uniform 360-degree radial mist + layered valley haze
    float d = max(distanceToEye - 14.0, 0.0);
#if TOE_AERIAL_HAZE > 0
    float radialOptics = d * 0.025;
    float valleyPool = smoothstep(0.15, 0.90, layer) * (1.0 - smoothstep(0.08, 0.36, normalize(displacement).y));
    float heightBonus = min(d, 135.0) * profile.heightDensity * layer
                      * (0.40 + 0.42 * morning + 0.30 * rainStrength + 0.28 * valleyPool);
#else
    float radialOptics = d * 0.030;
    float heightBonus = min(d, 120.0) * profile.heightDensity * layer * (0.25 + 0.35 * morning + 0.30 * rainStrength);
#endif
    float depth = (radialOptics + heightBonus) * openAir * weather * fogAmount();
#if WINTER_WEATHER > 0
    float storm = toeCold * rainStrength * (0.32 + 0.68 * thunderStrength);
    float winter = openAir * storm * (0.08 + 0.05 * float(WINTER_WEATHER));
    depth += winter * smoothstep(14.0, 70.0, distanceToEye);
#endif
    float fogMax = mix(0.79, 0.85, clamp(rainStrength + toeMarsh * 0.35, 0.0, 1.0));
#if TOE_AERIAL_HAZE > 0
    // Allow extreme far render edges to melt cleanly into the horizon instead of hard-clamping dark silhouettes
    fogMax = mix(fogMax, 0.94, smoothstep(0.25, 0.95, legacyFog));
#endif
    float extinction = min(1.0 - exp(-depth), fogMax);
#ifdef WEATHER
    vec3 scattering = weatherFog.rgb;
#else
    vec3 sun = normalize(mat3(gbufferModelViewInverse) * sunPosition);
    vec3 moon = normalize(mat3(gbufferModelViewInverse) * moonPosition);
    vec3 scattering = fogScattering(profile, sun, moon);
#if TOE_AERIAL_HAZE > 0
    // Smooth Mie / Henyey-Greenstein directional aerial perspective + far-mountain sky horizon harmony
    vec3 viewDir = normalize(displacement);
    float sunCos = dot(viewDir, sun);
    float sunVisible = smoothstep(-0.08, 0.20, sun.y) * (1.0 - rainStrength * 0.86);
    float twilight = (1.0 - smoothstep(0.02, 0.36, abs(sun.y))) * (1.0 - rainStrength);
    float mieBroad = clamp(hgPhase(sunCos, 0.56) * 1.10, 0.0, 1.0);
    float mieCore = clamp(hgPhase(sunCos, 0.78) * 0.42, 0.0, 1.0);

    // Match distant horizon sky tone (leaving near/midrange dark-fantasy mist on the tower intact)
    vec3 skyHoriz = horizonColor();
    float shLuma = dot(skyHoriz, vec3(0.2126, 0.7152, 0.0722));
    skyHoriz = mix(vec3(shLuma), skyHoriz, 0.84) * mix(0.74, 0.70, smoothstep(0.06, 0.30, sun.y));
    float farBlend = clamp(max(smoothstep(54.0, 148.0, distanceToEye) * 0.78, legacyFog * 0.88), 0.0, 0.88);
    scattering = mix(scattering, skyHoriz, farBlend);

    vec3 sunHazeTint = mix(vec3(0.62, 0.59, 0.52), vec3(0.84, 0.56, 0.34), twilight);
    float distHaze = smoothstep(26.0, 124.0, distanceToEye);
    // Warm golden-amber in-scattering toward the sun without thinning fog on the opposite side
    scattering = mix(scattering, max(scattering, sunHazeTint), (mieBroad * 0.42 + mieCore * 0.34) * sunVisible * distHaze);
    // Gentle cool aerial perspective on the anti-solar side while keeping horizon luminance matched
    float antiSun = smoothstep(0.2, -0.8, sunCos) * sunVisible * distHaze;
    scattering = mix(scattering, scattering * vec3(0.95, 0.98, 1.05), antiSun * 0.28);
#endif
#endif
    float combined = min(max(extinction, legacyFog * fogMax), fogMax);
    return mix(color, scattering, combined);
}
#endif