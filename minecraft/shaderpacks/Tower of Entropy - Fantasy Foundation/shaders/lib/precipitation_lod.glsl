uniform ivec3 cameraPositionInt;
uniform vec3 cameraPositionFract;

bool vanillaSnowTexture(vec4 rainMarker) {
    // The two centers are opaque white in Minecraft 1.20.1; the rain probe is empty.
    if (rainMarker.a > 0.01) return false;
    vec4 upper = texture2DLod(gtexture, vec2(43.5, 0.5) / vec2(64.0, 256.0), 0.0);
    vec4 lower = texture2DLod(gtexture, vec2(56.5, 16.5) / vec2(64.0, 256.0), 0.0);
    return min(min(upper.r, upper.a), min(lower.r, lower.a)) > 0.99;
}

float precipitationColumnOpacity(vec2 corner) {
    vec2 fractionalCamera = cameraPositionFract.xz;
    vec2 localCorner = corner + fractionalCamera;
    vec2 column = floor(localCorner);
    // Vanilla's unit billboards only touch a block boundary along the camera's grid axes.
    // Recover that column for both edges, independent of the animated snow UV offset.
    if (abs(localCorner.x - clamp(localCorner.x, 0.0, 1.0)) < 0.0005
            && abs(localCorner.x - floor(localCorner.x + 0.5)) < 0.0005
            && abs(fract(localCorner.y) - 0.5) < 0.0005) column.x = 0.0;
    if (abs(localCorner.y - clamp(localCorner.y, 0.0, 1.0)) < 0.0005
            && abs(localCorner.y - floor(localCorner.y + 0.5)) < 0.0005
            && abs(fract(localCorner.x) - 0.5) < 0.0005) column.y = 0.0;

    float distanceToColumn = length(column + 0.5 - fractionalCamera);
#if PRECIPITATION_QUALITY == 1
    const vec4 ranges = vec4(5.5, 9.0, 9.0, 13.0);
    const vec2 reduction = vec2(0.40, 0.28);
#else
    const vec4 ranges = vec4(6.75, 10.25, 10.25, 14.0);
    const vec2 reduction = vec2(0.37, 0.24);
#endif
    if (distanceToColumn <= ranges.x) return 1.0;
    float coverage = 1.0 - dot(reduction, smoothstep(ranges.xz, ranges.yw, vec2(distanceToColumn)));
    ivec2 cameraCell = cameraPositionInt.xz;
    vec2 cell = mod(vec2(cameraCell - (cameraCell / 4096) * 4096) + column, 4096.0);
    vec3 seed = fract(cell.xyx * vec3(0.1031, 0.11369, 0.13787));
    seed += dot(seed, seed.yzx + 19.19);
    float rank = fract((seed.x + seed.y) * seed.z);
    // Fade each selected column before its triangles become degenerate.
    return smoothstep(rank - 0.18, rank, coverage);
}

