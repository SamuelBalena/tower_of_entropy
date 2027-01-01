package com.towerofentropy.combat;

import com.towerofentropy.TowerOfEntropy;
import java.util.EnumMap;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/** Provisional base 3D armor items for Warrior, Archer, and Mage in-game visual testing. */
public final class ClassArmor {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, TowerOfEntropy.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TowerOfEntropy.MOD_ID);

    public enum Material implements ArmorMaterial {
        WARRIOR("toe_warrior", 22, new int[]{3, 7, 5, 3}, 10, SoundEvents.ARMOR_EQUIP_IRON, 1.0f, 0.05f, () -> Ingredient.of(Items.IRON_INGOT)),
        WARRIOR_GOLD("toe_warrior_gold", 24, new int[]{3, 7, 5, 3}, 20, SoundEvents.ARMOR_EQUIP_GOLD, 1.2f, 0.05f, () -> Ingredient.of(Items.GOLD_INGOT)),
        WARRIOR_DIAMOND("toe_warrior_diamond", 33, new int[]{4, 8, 6, 4}, 12, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0f, 0.08f, () -> Ingredient.of(Items.DIAMOND)),
        WARRIOR_NETHERITE("toe_warrior_netherite", 40, new int[]{4, 9, 7, 4}, 15, SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0f, 0.12f, () -> Ingredient.of(Items.NETHERITE_INGOT)),
        ARCHER("toe_archer", 16, new int[]{2, 5, 4, 2}, 12, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, () -> Ingredient.of(Items.LEATHER)),
        ARCHER_GOLD("toe_archer_gold", 18, new int[]{2, 5, 4, 2}, 22, SoundEvents.ARMOR_EQUIP_GOLD, 0.5f, 0.0f, () -> Ingredient.of(Items.GOLD_INGOT)),
        ARCHER_DIAMOND("toe_archer_diamond", 28, new int[]{3, 6, 5, 3}, 14, SoundEvents.ARMOR_EQUIP_DIAMOND, 1.2f, 0.04f, () -> Ingredient.of(Items.DIAMOND)),
        ARCHER_NETHERITE("toe_archer_netherite", 36, new int[]{3, 7, 6, 3}, 16, SoundEvents.ARMOR_EQUIP_NETHERITE, 2.0f, 0.08f, () -> Ingredient.of(Items.NETHERITE_INGOT)),
        MAGE("toe_mage", 12, new int[]{1, 3, 2, 1}, 18, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, () -> Ingredient.of(Items.LAPIS_LAZULI)),
        MAGE_GOLD("toe_mage_gold", 16, new int[]{2, 4, 3, 2}, 25, SoundEvents.ARMOR_EQUIP_GOLD, 0.5f, 0.0f, () -> Ingredient.of(Items.GOLD_INGOT)),
        MAGE_DIAMOND("toe_mage_diamond", 24, new int[]{2, 5, 4, 2}, 20, SoundEvents.ARMOR_EQUIP_DIAMOND, 1.0f, 0.04f, () -> Ingredient.of(Items.DIAMOND)),
        MAGE_NETHERITE("toe_mage_netherite", 32, new int[]{3, 6, 5, 3}, 24, SoundEvents.ARMOR_EQUIP_NETHERITE, 1.8f, 0.08f, () -> Ingredient.of(Items.NETHERITE_INGOT));

        private static final int[] BASE_DURABILITY = {13, 15, 16, 11};
        private final String name;
        private final int durabilityMultiplier;
        private final EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        private final int enchantability;
        private final SoundEvent equipSound;
        private final float toughness;
        private final float knockbackResistance;
        private final Supplier<Ingredient> repair;

        Material(String name, int mult, int[] defs, int ench, SoundEvent sound, float tough, float kb, Supplier<Ingredient> repair) {
            this.name = name;
            this.durabilityMultiplier = mult;
            this.defense.put(ArmorItem.Type.HELMET, defs[0]);
            this.defense.put(ArmorItem.Type.CHESTPLATE, defs[1]);
            this.defense.put(ArmorItem.Type.LEGGINGS, defs[2]);
            this.defense.put(ArmorItem.Type.BOOTS, defs[3]);
            this.enchantability = ench;
            this.equipSound = sound;
            this.toughness = tough;
            this.knockbackResistance = kb;
            this.repair = repair;
        }

        @Override public int getDurabilityForType(ArmorItem.Type type) { return BASE_DURABILITY[type.getSlot().getIndex()] * durabilityMultiplier; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return defense.getOrDefault(type, 0); }
        @Override public int getEnchantmentValue() { return enchantability; }
        @Override public SoundEvent getEquipSound() { return equipSound; }
        @Override public Ingredient getRepairIngredient() { return repair.get(); }
        @Override public String getName() { return TowerOfEntropy.MOD_ID + ":" + name; }
        @Override public float getToughness() { return toughness; }
        @Override public float getKnockbackResistance() { return knockbackResistance; }
    }

    public static final class VoxelArmorItem extends ArmorItem {
        public final String modelId;

        public VoxelArmorItem(ArmorMaterial material, Type type, String modelId) {
            super(material, type, new Item.Properties().stacksTo(1));
            this.modelId = modelId;
        }

        @Override
        public @Nullable String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
            // 3D voxel geometry is rendered by R3Armor3D; never fall back to vanilla iron armor texture.
            return "towerofentropy:textures/models/armor/empty_layer.png";
        }
    }

    private static RegistryObject<Item> reg(String id, Material mat, ArmorItem.Type type) {
        return reg(id, mat, type, id);
    }

    private static RegistryObject<Item> reg(String id, Material mat, ArmorItem.Type type, String baseModelId) {
        return ITEMS.register(id, () -> new VoxelArmorItem(mat, type, baseModelId));
    }

    // Warrior (Iron = preserved legacy IDs; Gold / Diamond / Netherite reuse warrior_* 3D geometry)
    public static final RegistryObject<Item> WARRIOR_HELMET = reg("warrior_helmet", Material.WARRIOR, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> WARRIOR_CHESTPLATE = reg("warrior_chestplate", Material.WARRIOR, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> WARRIOR_LEGGINGS = reg("warrior_leggings", Material.WARRIOR, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> WARRIOR_BOOTS = reg("warrior_boots", Material.WARRIOR, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> WARRIOR_GOLD_HELMET = reg("warrior_gold_helmet", Material.WARRIOR_GOLD, ArmorItem.Type.HELMET, "warrior_helmet");
    public static final RegistryObject<Item> WARRIOR_GOLD_CHESTPLATE = reg("warrior_gold_chestplate", Material.WARRIOR_GOLD, ArmorItem.Type.CHESTPLATE, "warrior_chestplate");
    public static final RegistryObject<Item> WARRIOR_GOLD_LEGGINGS = reg("warrior_gold_leggings", Material.WARRIOR_GOLD, ArmorItem.Type.LEGGINGS, "warrior_leggings");
    public static final RegistryObject<Item> WARRIOR_GOLD_BOOTS = reg("warrior_gold_boots", Material.WARRIOR_GOLD, ArmorItem.Type.BOOTS, "warrior_boots");

    public static final RegistryObject<Item> WARRIOR_DIAMOND_HELMET = reg("warrior_diamond_helmet", Material.WARRIOR_DIAMOND, ArmorItem.Type.HELMET, "warrior_helmet");
    public static final RegistryObject<Item> WARRIOR_DIAMOND_CHESTPLATE = reg("warrior_diamond_chestplate", Material.WARRIOR_DIAMOND, ArmorItem.Type.CHESTPLATE, "warrior_chestplate");
    public static final RegistryObject<Item> WARRIOR_DIAMOND_LEGGINGS = reg("warrior_diamond_leggings", Material.WARRIOR_DIAMOND, ArmorItem.Type.LEGGINGS, "warrior_leggings");
    public static final RegistryObject<Item> WARRIOR_DIAMOND_BOOTS = reg("warrior_diamond_boots", Material.WARRIOR_DIAMOND, ArmorItem.Type.BOOTS, "warrior_boots");

    public static final RegistryObject<Item> WARRIOR_NETHERITE_HELMET = reg("warrior_netherite_helmet", Material.WARRIOR_NETHERITE, ArmorItem.Type.HELMET, "warrior_helmet");
    public static final RegistryObject<Item> WARRIOR_NETHERITE_CHESTPLATE = reg("warrior_netherite_chestplate", Material.WARRIOR_NETHERITE, ArmorItem.Type.CHESTPLATE, "warrior_chestplate");
    public static final RegistryObject<Item> WARRIOR_NETHERITE_LEGGINGS = reg("warrior_netherite_leggings", Material.WARRIOR_NETHERITE, ArmorItem.Type.LEGGINGS, "warrior_leggings");
    public static final RegistryObject<Item> WARRIOR_NETHERITE_BOOTS = reg("warrior_netherite_boots", Material.WARRIOR_NETHERITE, ArmorItem.Type.BOOTS, "warrior_boots");

    // Archer (Iron = preserved legacy IDs; Gold / Diamond / Netherite reuse archer_* 3D geometry)
    public static final RegistryObject<Item> ARCHER_HOOD = reg("archer_hood", Material.ARCHER, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> ARCHER_CHESTPLATE = reg("archer_chestplate", Material.ARCHER, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> ARCHER_LEGGINGS = reg("archer_leggings", Material.ARCHER, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> ARCHER_BOOTS = reg("archer_boots", Material.ARCHER, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> ARCHER_GOLD_HOOD = reg("archer_gold_hood", Material.ARCHER_GOLD, ArmorItem.Type.HELMET, "archer_hood");
    public static final RegistryObject<Item> ARCHER_GOLD_CHESTPLATE = reg("archer_gold_chestplate", Material.ARCHER_GOLD, ArmorItem.Type.CHESTPLATE, "archer_chestplate");
    public static final RegistryObject<Item> ARCHER_GOLD_LEGGINGS = reg("archer_gold_leggings", Material.ARCHER_GOLD, ArmorItem.Type.LEGGINGS, "archer_leggings");
    public static final RegistryObject<Item> ARCHER_GOLD_BOOTS = reg("archer_gold_boots", Material.ARCHER_GOLD, ArmorItem.Type.BOOTS, "archer_boots");

    public static final RegistryObject<Item> ARCHER_DIAMOND_HOOD = reg("archer_diamond_hood", Material.ARCHER_DIAMOND, ArmorItem.Type.HELMET, "archer_hood");
    public static final RegistryObject<Item> ARCHER_DIAMOND_CHESTPLATE = reg("archer_diamond_chestplate", Material.ARCHER_DIAMOND, ArmorItem.Type.CHESTPLATE, "archer_chestplate");
    public static final RegistryObject<Item> ARCHER_DIAMOND_LEGGINGS = reg("archer_diamond_leggings", Material.ARCHER_DIAMOND, ArmorItem.Type.LEGGINGS, "archer_leggings");
    public static final RegistryObject<Item> ARCHER_DIAMOND_BOOTS = reg("archer_diamond_boots", Material.ARCHER_DIAMOND, ArmorItem.Type.BOOTS, "archer_boots");

    public static final RegistryObject<Item> ARCHER_NETHERITE_HOOD = reg("archer_netherite_hood", Material.ARCHER_NETHERITE, ArmorItem.Type.HELMET, "archer_hood");
    public static final RegistryObject<Item> ARCHER_NETHERITE_CHESTPLATE = reg("archer_netherite_chestplate", Material.ARCHER_NETHERITE, ArmorItem.Type.CHESTPLATE, "archer_chestplate");
    public static final RegistryObject<Item> ARCHER_NETHERITE_LEGGINGS = reg("archer_netherite_leggings", Material.ARCHER_NETHERITE, ArmorItem.Type.LEGGINGS, "archer_leggings");
    public static final RegistryObject<Item> ARCHER_NETHERITE_BOOTS = reg("archer_netherite_boots", Material.ARCHER_NETHERITE, ArmorItem.Type.BOOTS, "archer_boots");

    // Mage (Iron = preserved legacy IDs; Gold / Diamond / Netherite reuse mage_* 3D geometry)
    public static final RegistryObject<Item> MAGE_HAT = reg("mage_hat", Material.MAGE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> MAGE_CHESTPLATE = reg("mage_chestplate", Material.MAGE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> MAGE_LEGGINGS = reg("mage_leggings", Material.MAGE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> MAGE_BOOTS = reg("mage_boots", Material.MAGE, ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> MAGE_GOLD_HAT = reg("mage_gold_hat", Material.MAGE_GOLD, ArmorItem.Type.HELMET, "mage_hat");
    public static final RegistryObject<Item> MAGE_GOLD_CHESTPLATE = reg("mage_gold_chestplate", Material.MAGE_GOLD, ArmorItem.Type.CHESTPLATE, "mage_chestplate");
    public static final RegistryObject<Item> MAGE_GOLD_LEGGINGS = reg("mage_gold_leggings", Material.MAGE_GOLD, ArmorItem.Type.LEGGINGS, "mage_leggings");
    public static final RegistryObject<Item> MAGE_GOLD_BOOTS = reg("mage_gold_boots", Material.MAGE_GOLD, ArmorItem.Type.BOOTS, "mage_boots");

    public static final RegistryObject<Item> MAGE_DIAMOND_HAT = reg("mage_diamond_hat", Material.MAGE_DIAMOND, ArmorItem.Type.HELMET, "mage_hat");
    public static final RegistryObject<Item> MAGE_DIAMOND_CHESTPLATE = reg("mage_diamond_chestplate", Material.MAGE_DIAMOND, ArmorItem.Type.CHESTPLATE, "mage_chestplate");
    public static final RegistryObject<Item> MAGE_DIAMOND_LEGGINGS = reg("mage_diamond_leggings", Material.MAGE_DIAMOND, ArmorItem.Type.LEGGINGS, "mage_leggings");
    public static final RegistryObject<Item> MAGE_DIAMOND_BOOTS = reg("mage_diamond_boots", Material.MAGE_DIAMOND, ArmorItem.Type.BOOTS, "mage_boots");

    public static final RegistryObject<Item> MAGE_NETHERITE_HAT = reg("mage_netherite_hat", Material.MAGE_NETHERITE, ArmorItem.Type.HELMET, "mage_hat");
    public static final RegistryObject<Item> MAGE_NETHERITE_CHESTPLATE = reg("mage_netherite_chestplate", Material.MAGE_NETHERITE, ArmorItem.Type.CHESTPLATE, "mage_chestplate");
    public static final RegistryObject<Item> MAGE_NETHERITE_LEGGINGS = reg("mage_netherite_leggings", Material.MAGE_NETHERITE, ArmorItem.Type.LEGGINGS, "mage_leggings");
    public static final RegistryObject<Item> MAGE_NETHERITE_BOOTS = reg("mage_netherite_boots", Material.MAGE_NETHERITE, ArmorItem.Type.BOOTS, "mage_boots");

    public static final RegistryObject<CreativeModeTab> ARMOR_TAB = TABS.register("armor_sets", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.towerofentropy.armor_sets"))
            .icon(() -> new ItemStack(WARRIOR_HELMET.get()))
            .displayItems((params, out) -> {
                out.accept(WARRIOR_HELMET.get());
                out.accept(WARRIOR_CHESTPLATE.get());
                out.accept(WARRIOR_LEGGINGS.get());
                out.accept(WARRIOR_BOOTS.get());
                out.accept(ARCHER_HOOD.get());
                out.accept(ARCHER_CHESTPLATE.get());
                out.accept(ARCHER_LEGGINGS.get());
                out.accept(ARCHER_BOOTS.get());
                out.accept(MAGE_HAT.get());
                out.accept(MAGE_CHESTPLATE.get());
                out.accept(MAGE_LEGGINGS.get());
                out.accept(MAGE_BOOTS.get());
            })
            .build());

    private ClassArmor() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TABS.register(bus);
    }

    public static boolean isCustomArmor(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof VoxelArmorItem;
    }

    public static @Nullable String modelId(ItemStack stack) {
        return stack.getItem() instanceof VoxelArmorItem armor ? armor.modelId : null;
    }
}
