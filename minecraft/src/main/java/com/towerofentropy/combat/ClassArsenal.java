package com.towerofentropy.combat;

import com.towerofentropy.rpg.RpgData.Role;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ClassArsenal {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "towerofentropy");
    public static final net.minecraftforge.registries.RegistryObject<Item> GRIMOIRE =
            ITEMS.register("fire_grimoire", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final net.minecraftforge.registries.RegistryObject<Item> QUIVER =
            ITEMS.register("quiver", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final net.minecraftforge.registries.RegistryObject<Item> MAGE_SCROLL =
            ITEMS.register("mage_scroll", () -> new Item(new Item.Properties().stacksTo(1)));

    public enum Profile {
        GREATAXE(Role.WARRIOR, 1.12f, 1.55f, .90),
        DAGGER(Role.ARCHER, .63f, .70f, .70),
        ARCANE_DAGGER(Role.MAGE, .57f, .65f, .60);

        public final Role role;
        final float reach, damage;
        final double arc;

        Profile(Role role, float reach, float damage, double arc) {
            this.role = role;
            this.reach = reach;
            this.damage = damage;
            this.arc = arc;
        }
    }

    private static final class Weapon extends SwordItem {
        final Profile profile;

        Weapon(Profile profile, int attack, float attackSpeed) {
            super(Tiers.IRON, attack, attackSpeed, new Item.Properties());
            this.profile = profile;
        }
    }

    static {
        ITEMS.register("greataxe", () -> new Weapon(Profile.GREATAXE, 6, -3.4f));
        ITEMS.register("ranger_dagger", () -> new Weapon(Profile.DAGGER, 1, -1.8f));
        ITEMS.register("arcane_dagger", () -> new Weapon(Profile.ARCANE_DAGGER, 1, -2.0f));
    }

    private ClassArsenal() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }

    public static Profile profile(ItemStack stack) {
        return stack.getItem() instanceof Weapon weapon ? weapon.profile : null;
    }
}
