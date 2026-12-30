package com.towerofentropy.inventory;

import java.util.Arrays;

/** Pure, headless-testable Coin Pouch tier & content-preservation rules. */
public final class CoinPouchRules {
    public static final int MAX_TIER = 4;
    public static final int MAX_SLOTS = 54;

    private CoinPouchRules() {}

    public static int slotsForTier(int tier) {
        int clamped = Math.max(0, Math.min(MAX_TIER, tier));
        return (2 + clamped) * 9;
    }

    public static boolean canUpgrade(int currentTier, int nextTier, int usedSlots, int nextCapacity) {
        if (currentTier < 0 || currentTier >= MAX_TIER) return false;
        if (nextTier != currentTier + 1 || nextTier > MAX_TIER) return false;
        return nextCapacity >= usedSlots && nextCapacity <= MAX_SLOTS;
    }

    /**
     * Pure simulation of upgrading a pouch's backing array from {@code oldTier} to {@code oldTier + 1},
     * preserving every occupied slot 0..oldCapacity-1 untouched and expanding with empty slots.
     */
    public static <T> T[] upgradeContents(T[] oldItems, int oldTier, T emptyValue) {
        int oldCap = slotsForTier(oldTier);
        int nextCap = slotsForTier(oldTier + 1);
        int used = 0;
        for (int i = 0; i < Math.min(oldCap, oldItems.length); i++) {
            if (oldItems[i] != null && !oldItems[i].equals(emptyValue)) used++;
        }
        if (!canUpgrade(oldTier, oldTier + 1, used, nextCap)) {
            return null;
        }
        T[] out = Arrays.copyOf(oldItems, nextCap);
        for (int i = Math.min(oldCap, oldItems.length); i < nextCap; i++) {
            out[i] = emptyValue;
        }
        return out;
    }
}
