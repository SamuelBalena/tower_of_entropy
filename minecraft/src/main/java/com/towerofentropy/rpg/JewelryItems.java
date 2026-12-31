package com.towerofentropy.rpg;

import com.towerofentropy.TowerOfEntropy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registers the 5 tiered Rings and 5 tiered Amulets (copper, iron, gold, emerald, diamond).
 * Each piece supports optional TowerGear.Core (pure, redstone, emerald, lapis, amethyst, quartz)
 * and TowerGear.ItemLevel, integrating directly into AccessoryStorage (2 rings + 1 amulet) and GearRolls.
 */
public final class JewelryItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TowerOfEntropy.MOD_ID);

    public static final RegistryObject<Item> COPPER_RING = ring("copper_ring", JewelryRules.Tier.COPPER);
    public static final RegistryObject<Item> IRON_RING = ring("iron_ring", JewelryRules.Tier.IRON);
    public static final RegistryObject<Item> GOLD_RING = ring("gold_ring", JewelryRules.Tier.GOLD);
    public static final RegistryObject<Item> EMERALD_RING = ring("emerald_ring", JewelryRules.Tier.EMERALD);
    public static final RegistryObject<Item> DIAMOND_RING = ring("diamond_ring", JewelryRules.Tier.DIAMOND);

    public static final RegistryObject<Item> COPPER_AMULET = amulet("copper_amulet", JewelryRules.Tier.COPPER);
    public static final RegistryObject<Item> IRON_AMULET = amulet("iron_amulet", JewelryRules.Tier.IRON);
    public static final RegistryObject<Item> GOLD_AMULET = amulet("gold_amulet", JewelryRules.Tier.GOLD);
    public static final RegistryObject<Item> EMERALD_AMULET = amulet("emerald_amulet", JewelryRules.Tier.EMERALD);
    public static final RegistryObject<Item> DIAMOND_AMULET = amulet("diamond_amulet", JewelryRules.Tier.DIAMOND);

    public static final RegistryObject<Item> LEATHER_BELT = ITEMS.register("leather_belt", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> IRON_BELT = ITEMS.register("iron_belt", () -> new Item(new Item.Properties().stacksTo(1)));

    private JewelryItems() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    private static RegistryObject<Item> ring(String id, JewelryRules.Tier tier) {
        return ITEMS.register(id, () -> new JewelryItem(JewelryRules.Kind.RING, tier));
    }

    private static RegistryObject<Item> amulet(String id, JewelryRules.Tier tier) {
        return ITEMS.register(id, () -> new JewelryItem(JewelryRules.Kind.AMULET, tier));
    }

    public static JewelryRules.Core readCore(ItemStack stack) {
        return JewelryRules.Core.fromKey(GearRolls.read(stack).getString("Core"));
    }

    public static int readItemLevel(ItemStack stack, JewelryRules.Tier tier) {
        int iLvl = GearRolls.read(stack).getInt("ItemLevel");
        return iLvl > 0 ? iLvl : tier.minILvl;
    }

    public static final class JewelryItem extends Item {
        public final JewelryRules.Kind kind;
        public final JewelryRules.Tier tier;

        public JewelryItem(JewelryRules.Kind kind, JewelryRules.Tier tier) {
            super(new Item.Properties().stacksTo(1));
            this.kind = kind;
            this.tier = tier;
        }
    }
}
