package com.towerofentropy.world;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomSupport;

/** Spatial layout shared by biome sampling and density, in world block coordinates. */
enum CaveRegions {
    UNDERGROUND_FOREST("underground_forest", 5, 76, 24, 60, 0.12),
    FUNGAL_GROVE("fungal_grove", -13, 59, 17, 66, 0.10),
    FORGOTTEN_ABYSS("forgotten_abyss", -21, 48, 27, 76, 0.22),
    GLACIAL_CAVERNS("glacial_caverns", -1, 67, 21, 78, 0.15),
    VOLCANIC_CAVERNS("volcanic_caverns", -25, 60, 22, 72, 0.19),
    DROWNED_GROTTO("drowned_grotto", -12, 75, 15, 60, 0.09);

    static final int SPACING = 1160;
    private static final CaveRegions[] PROFILES = values();
    final String id;
    private final int depth, width, height, length;
    private final double pillar;

    CaveRegions(String id, int depth, int width, int height, int length, double pillar) {
        this.id = id;
        this.depth = depth;
        this.width = width;
        this.height = height;
        this.length = length;
        this.pillar = pillar;
    }

    record Sample(CaveRegions biome, double density, int liquidLevel, double basin) {}

    static boolean isBiome(String path) {
        for (var profile : PROFILES) if (profile.id.equals(path)) return true;
        return false;
    }

    static Sample sample(int x, int y, int z, DensityFunction climate) {
        if (y <= -56 || y >= 34) return null;
        int cellX = Math.floorDiv(x, SPACING), cellZ = Math.floorDiv(z, SPACING);
        long cell = RandomSupport.mixStafford13(cellX * 341873128712L ^ cellZ * 132897987541L ^ 5840418L);
        int cx = cellX * SPACING + SPACING / 2 + (int)(cell & 255) - 128;
        int cz = cellZ * SPACING + SPACING / 2 + (int)((cell >>> 8) & 255) - 128;
        int dx = x - cx, dz = z - cz;
        if (Math.abs(dx) > 310 || Math.abs(dz) > 310) return null;
        // NoiseChunk caches climate on quart boundaries. Use the same representative point on both paths.
        double thermal = climate.compute(new DensityFunction.SinglePointContext(cx & ~3, 0, cz & ~3));
        long seeded = RandomSupport.mixStafford13(cell ^ Math.round(thermal * 256));
        var profile = PROFILES[(int)Long.remainderUnsigned(seeded, PROFILES.length)];
        int centerY = profile.depth + (int)((seeded >>> 8) & 7) - 3;
        if (Math.abs(y - centerY) > profile.height + 18) return null;

        double angle = ((seeded >>> 16) & 1023) * (Math.PI / 512);
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double u = dx * cos + dz * sin;
        double v = dz * cos - dx * sin;
        double phase = (seeded & 255) / 32.0;
        double bend = 13 * Math.sin(u * .025 + phase) + 6 * Math.sin(u * .071);
        double roughness = Math.sin(x * .16 + Math.sin(z * .08)) * Math.sin(y * .32 + z * .14) * .09;
        double rise = 5 * Math.sin(u * .045 + phase) + 3 * Math.cos(v * .06);
        double offsetY = y - centerY - rise;
        double across = v - bend;
        double center = ellipsoid(u, offsetY, across, profile.length, profile.height, profile.width);
        double left = ellipsoid(u + profile.length, offsetY + 5, across - 20, profile.length * .76,
                profile.height * .74, profile.width * .69);
        double right = ellipsoid(u - profile.length, offsetY - 4, across + 21, profile.length * .79,
                profile.height * .80, profile.width * .72);
        double branches = Math.max(Math.max(-u - 126, u - 200) * .09,
                square(across / 11) + square((offsetY - Math.max(0, u - 65) * .064) / 8) - 1);
        double chambers = Math.min(center, Math.min(left, right));
        double formation = switch (profile) {
            case UNDERGROUND_FOREST -> chambers + Math.max(0, -offsetY - 11) * .017
                    * (1 + Math.sin(u * .12) * Math.cos(across * .09));
            case FUNGAL_GROVE -> Math.min(chambers, ellipsoid(u - 21, offsetY + 11, across - 37, 31, 9, 23));
            case FORGOTTEN_ABYSS -> Math.min(chambers, ellipsoid(u + 19, offsetY + 7, across, 27, 26, 25))
                    + Math.max(0, Math.sin(offsetY * .42) - .74) * Math.min(1, Math.abs(across) / 49);
            case GLACIAL_CAVERNS -> Math.min(chambers, ellipsoid(u + 101, offsetY - 1, across + 18, 40, 19, 11));
            case VOLCANIC_CAVERNS -> Math.min(chambers, ellipsoid(u, offsetY + 14, across * .9, 102, 12, 15));
            case DROWNED_GROTTO -> Math.min(chambers, ellipsoid(u - 15, offsetY + 10, across, 68, 11, 58));
        };
        double density = Math.min(formation, branches) + roughness;
        double columns = Math.sin(u * .094 + phase) * Math.sin(across * .103 - phase);
        density = Math.max(density, (columns - (1 - profile.pillar)) * 1.6);
        density = Math.max(density, Math.max(-55 - y, y - 32) * .23);
        double basin = switch (profile) {
            case DROWNED_GROTTO -> square((u - 12) / 46) + square((across + 5) / 36);
            case VOLCANIC_CAVERNS -> square(u / 80) + square(across / 11);
            default -> Double.POSITIVE_INFINITY;
        };
        int liquidLevel = centerY - (profile == DROWNED_GROTTO ? 7 : 13);
        return density > .38 ? null : new Sample(profile, density, liquidLevel, basin);
    }

    private static double ellipsoid(double x, double y, double z, double rx, double ry, double rz) {
        return square(x / rx) + square(y / ry) + square(z / rz) - 1;
    }
    private static double square(double value) { return value * value; }
}
