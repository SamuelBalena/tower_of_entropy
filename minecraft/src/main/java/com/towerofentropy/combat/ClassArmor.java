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
        ARCHER("toe_archer", 16, new int[]{2, 5, 4, 2}, 12, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, () -> Ingredient.of(Items.LEATHER)),
        MAGE("toe_mage", 12, new int[]{1, 3, 2, 1}, 18, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0f, 0.0f, () -> Ingredient.of(Items.LAPIS_LAZULI));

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
            // 3D voxel geometry is rendered by R3Armor3D; return vanilla empty-safe fallback if vanilla layer queries.
            return "minecraft:textures/models/armor/iron_layer_" + (slot == EquipmentSlot.LEGS ? "2" : "1") + ".png";
        }
    }

    private static RegistryObject<Item> reg(String id, Material mat, ArmorItem.Type type) {
        return ITEMS.register(id, () -> new VoxelArmorItem(mat, type, id));
    }

    // Warrior
    public static final RegistryObject<Item> WARRIOR_HELMET = reg("warrior_helmet", Material.WARRIOR, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> WARRIOR_CHESTPLATE = reg("warrior_chestplate", Material.WARRIOR, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> WARRIOR_LEGGINGS = reg("warrior_leggings", Material.WARRIOR, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> WARRIOR_BOOTS = reg("warrior_boots", Material.WARRIOR, ArmorItem.Type.BOOTS);

    // Archer
    public static final RegistryObject<Item> ARCHER_HOOD = reg("archer_hood", Material.ARCHER, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> ARCHER_CHESTPLATE = reg("archer_chestplate", Material.ARCHER, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> ARCHER_LEGGINGS = reg("archer_leggings", Material.ARCHER, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> ARCHER_BOOTS = reg("archer_boots", Material.ARCHER, ArmorItem.Type.BOOTS);

    // Mage
    public static final RegistryObject<Item> MAGE_HAT = reg("mage_hat", Material.MAGE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> MAGE_CHESTPLATE = reg("mage_chestplate", Material.MAGE, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> MAGE_LEGGINGS = reg("mage_leggings", Material.MAGE, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> MAGE_BOOTS = reg("mage_boots", Material.MAGE, ArmorItem.Type.BOOTS);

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
