package com.towerofentropy.inventory;

/**
 * Pure, headless-testable rules for the 4 character accessory slots:
 * 0 = Amulet (Colar), 1 = Ring 1 (Anel 1), 2 = Ring 2 (Anel 2), 3 = Belt (Cinto).
 */
public final class AccessoryRules {
    public static final int AMULET = 0;
    public static final int RING_1 = 1;
    public static final int RING_2 = 2;
    public static final int BELT = 3;
    public static final int COUNT = 4;

    public static final String TAG_AMULET = "towerofentropy:accessory_amulet";
    public static final String TAG_RING = "towerofentropy:accessory_ring";
    public static final String TAG_BELT = "towerofentropy:accessory_belt";

    private AccessoryRules() {}

    public static String requiredTag(int slotIndex) {
        return switch (slotIndex) {
            case AMULET -> TAG_AMULET;
            case RING_1, RING_2 -> TAG_RING;
            case BELT -> TAG_BELT;
            default -> "";
        };
    }

    public static String langKey(int slotIndex) {
        return switch (slotIndex) {
            case AMULET -> "inventory.towerofentropy.accessory_amulet";
            case RING_1 -> "inventory.towerofentropy.accessory_ring_1";
            case RING_2 -> "inventory.towerofentropy.accessory_ring_2";
            case BELT -> "inventory.towerofentropy.accessory_belt";
            default -> "";
        };
    }

    public static boolean acceptsTag(int slotIndex, String itemTag) {
        if (slotIndex < 0 || slotIndex >= COUNT || itemTag == null) return false;
        return requiredTag(slotIndex).equals(itemTag);
    }
}
