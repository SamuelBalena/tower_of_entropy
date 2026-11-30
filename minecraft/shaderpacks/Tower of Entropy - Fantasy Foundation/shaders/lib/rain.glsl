#include "/lib/weather_wind.glsl"

float rainHash(vec2 p) {
    vec3 q = fract(p.xyx * vec3(0.1031, 0.11369, 0.13787));
    q += dot(q, q.yzx + 19.19);
    return fract((q.x + q.y) * q.z);
}

float rainCoverage(vec3 world, float u, float distanceToEye) {
    float x = u * 5.0;
    // Form the footprint before any fragment-dependent rejection.
    float footprintX = fwidth(x);
    float footprintY = fwidth(world.y) * 0.83;
    if (distanceToEye <= 0.55 || distanceToEye >= 38.0) return 0.0;

    vec2 column = floor(world.xz);
    float lane = floor(x);
    float variation = rainHash(column + vec2(lane * 17.0, 23.0));
    float speed = floor(mix(10.0, 18.0, variation) + 0.5);
    float fall = world.y * 1.65 + frameTimeCounter * speed + variation * 37.0;
    float y = fract(fall) - 0.5;
    float aaY = clamp(footprintY, 0.03, 0.15);
    // Outside the longest possible streak, neither the drop hash nor wind can affect coverage.
    if (abs(y) >= 0.20 * RAIN_SIZE + aaY) return 0.0;
    float index = mod(floor(fall), 3600.0 * speed);
    float drop = rainHash(vec2(index + rainHash(column) * 127.0, lane + variation * 31.0));
    float strength = smoothstep(0.0, 1.0, rainStrength);
    float occupied = smoothstep(0.30, 0.48, drop + strength * 0.12);
    float halfLength = mix(0.10, 0.20, drop) * RAIN_SIZE;
    float streak = 1.0 - smoothstep(halfLength - aaY, halfLength + aaY, abs(y));
    if (streak * occupied == 0.0) return 0.0;

    float tilt = RAIN_WIND * (0.16 + 0.10 * weatherGust(column, frameTimeCounter));
    float side = abs(fract(x) - mix(0.27, 0.73, drop) - y * tilt);
    float width = mix(0.026, 0.051, variation) * RAIN_SIZE;
    float aaX = clamp(footprintX * 0.5 + footprintY * tilt, 0.012, 0.20);
    float filament = (1.0 - smoothstep(max(0.0, width - aaX), width + aaX, side))
                   * min(1.0, width / aaX);
    float edges = smoothstep(0.0, 0.08, min(u, 1.0 - u));
    float distanceFade = smoothstep(0.55, 2.2, distanceToEye)
                       * (1.0 - smoothstep(16.0, 38.0, distanceToEye));
    return filament * streak * edges * distanceFade * occupied * strength;
}
