package com.towerofentropy.exploration;

import java.util.UUID;

public record Waypoint(UUID id, String name, int color, int x, int y, int z, boolean available, String dimension) {
    public Waypoint(UUID id, String name, int color, int x, int y, int z, boolean available) {
        this(id, name, color, x, y, z, available, "");
    }
    public static final int[] COLORS={0xF05C5D,0xF28B48,0xEFD950,0x75CC73,0x58CFD4,0x628EF3,
            0xB27DEC,0xF184B8,0xF1EDE1,0xA2A5B0,0xDDB46A};
}
