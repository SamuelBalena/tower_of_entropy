package com.towerofentropy.dimensions;

public enum DungeonDifficulty {
    EASY(-4), MEDIUM(0), HARD(4);

    private final int offset;

    DungeonDifficulty(int offset) {
        this.offset = offset;
    }

    public int level(int reference, int variation, int limit) {
        return Math.max(1, Math.min(limit, reference + offset + variation));
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    static DungeonDifficulty load(String id) {
        for (var difficulty : values()) {
            if (difficulty.id().equals(id)) return difficulty;
        }
        return MEDIUM;
    }
}
