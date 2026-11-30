attribute vec4 mc_Entity;
attribute vec3 at_midBlock;
uniform vec3 cameraPosition;
uniform float frameTimeCounter, rainStrength, thunderStrength;
#include "/lib/weather_wind.glsl"

vec3 vegetationOffset(vec3 player) {
    float id = floor(mc_Entity.x + 0.5);
    if (id < 11201.0 || id > 11217.0) return vec3(0.0);
    vec3 world = player + cameraPosition;
    float height = clamp(0.5 - at_midBlock.y / 64.0, 0.0, 1.0);
    float anchor = height * height;
    float amplitude = 0.078;
    if (id == 11202.0) { amplitude = 0.033; anchor = 1.0; } // Canopy
    if (id == 11203.0 || id == 11208.0) amplitude = 0.044; // Flowers and crops
    if (id == 11204.0 || id == 11211.0) { amplitude = 0.032; anchor = 1.0 - height; } // Hanging plants
    if (id == 11205.0) { // Submerged plants
        float phase = dot(world, vec3(0.42, -0.52, 0.34)) + frameTimeCounter * 1.52;
        return vec3(sin(phase), 0.0, cos(phase)) * 0.039 * (0.4 + 0.3 * float(VEGETATION_WIND));
    }
    if (id == 11206.0) { amplitude = 0.036; anchor = 1.0; } // Tall stalks keep shared seams
    if (id == 11207.0 || id == 11217.0) anchor = 1.0 + 0.12 * height; // Upper halves of double plants
    if (id == 11217.0) amplitude = 0.044; // Matches the base amplitude of double flowers
    if (id == 11209.0) amplitude = 0.066; // Ferns and reeds
    if (id == 11210.0 || id == 11213.0 || id == 11216.0) amplitude = 0.023; // Shrubs and caps
    if (id == 11215.0) { amplitude = 0.006; anchor = 1.0; } // Rigid connected plants
    bool groundCover = id == 11212.0 || id == 11214.0;
    if (groundCover) { amplitude = 0.008; anchor = 1.0; }
    float speed = 1.0 + rainStrength * 0.28 + thunderStrength * 0.36;
    float time = frameTimeCounter;
    float phase = dot(world.xz, vec2(0.59, 0.41)) + world.y * 0.31;
    float gust = weatherGust(world.xz, time);
    float sway = sin(phase - time * 1.63) * 0.60 + sin(phase * 1.67 - time * 2.46) * 0.24;
    vec3 field = vec3(sway + 0.47 * gust, -0.13 * sway * sway, 0.37 * sway + 0.19 * gust);
    if (groundCover) field.y = 0.0;
    return field * (amplitude * anchor * speed * (0.35 + 0.30 * float(VEGETATION_WIND)));
}
