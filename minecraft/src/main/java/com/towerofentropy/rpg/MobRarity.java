package com.towerofentropy.rpg;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

enum MobRarity {
    NORMAL(1, 1), UNCOMMON(1.25, 1.10), ELITE(2, 1.35), MINIBOSS(4, 1.60);

    private static final String KEY = "TowerMobRarity";
    private static final String AFFIX = "TowerMobAffix";
    private static final String LAST_PROC = "TowerMobLastAffix";
    private static final UUID MODIFIER = UUID.fromString("b9f934a1-5467-4518-9695-9e05790abd56");
    private final double health;
    private final double damage;

    MobRarity(double health, double damage) {
        this.health = health;
        this.damage = damage;
    }

    static int id(net.minecraft.world.entity.Entity mob) {
        return mob.getPersistentData().getInt(KEY);
    }

    static boolean assigned(Mob mob) {
        return mob.getPersistentData().contains(KEY);
    }

    String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    static MobRarity named(String id) {
        for (var rarity : values()) if (rarity.id().equals(id)) return rarity;
        return null;
    }

    static double experienceMultiplier(net.minecraft.world.entity.Entity mob) {
        return switch (id(mob)) {
            case 1 -> 1.15;
            case 2 -> 1.5;
            case 3 -> 2.0;
            default -> 1.0;
        };
    }

    static void assign(ServerLevel world, Mob mob) {
        var data = mob.getPersistentData();
        if (!(mob instanceof Enemy) || data.contains(KEY)) return;

        var weights = RpgConfig.RARITY_WEIGHTS.get();
        int total = weights.stream().mapToInt(Integer::intValue).sum();
        int roll = total == 0 ? 0 : mob.getRandom().nextInt(total);
        MobRarity rarity = NORMAL;
        for (var candidate : values()) {
            roll -= weights.get(candidate.ordinal());
            if (roll < 0) {
                rarity = candidate;
                break;
            }
        }

        if (rarity.ordinal() >= ELITE.ordinal()) {
            var nearby = world.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(48), other ->
                    other != mob && other.isAlive() && other.getPersistentData().getInt(KEY) >= ELITE.ordinal());
            if (nearby.size() >= 3 || rarity == MINIBOSS && nearby.stream()
                    .anyMatch(other -> other.getPersistentData().getInt(KEY) == MINIBOSS.ordinal())) {
                rarity = UNCOMMON;
            }
        }

        rarity.apply(mob);
    }

    void apply(Mob mob) {
        apply(mob, false);
    }

    void apply(Mob mob, boolean explosive) {
        var data = mob.getPersistentData();
        data.putInt(KEY, ordinal());
        if (this != NORMAL) {
            multiply(mob, Attributes.MAX_HEALTH, health);
            multiply(mob, Attributes.ATTACK_DAMAGE, damage);
        }
        if (ordinal() >= ELITE.ordinal()) {
            int choice = explosive ? 4 : 1 + mob.getRandom().nextInt(mob instanceof Zombie ? 4 : 3);
            if (choice == 4 && mob instanceof Zombie zombie) {
                ExplosiveMobAffix.equip(zombie);
            } else {
                data.putInt(AFFIX, choice);
            }
        }
        if (mob instanceof Zombie || mob instanceof AbstractSkeleton) equip(mob, this);
        mob.setHealth(mob.getMaxHealth());
    }

    static void hit(Mob attacker, net.minecraft.world.entity.LivingEntity target) {
        var data = attacker.getPersistentData();
        int affix = data.getInt(AFFIX);
        if (affix == 0 || target.isDeadOrDying()) return;
        long now = attacker.level().getGameTime();
        if (data.contains(LAST_PROC) && now - data.getLong(LAST_PROC) < RpgConfig.RARITY_COOLDOWN.get()) return;
        if (attacker.getRandom().nextDouble() >= RpgConfig.RARITY_PROC.get()) return;
        data.putLong(LAST_PROC, now);
        int duration = RpgConfig.RARITY_DURATION.get();
        switch (affix) {
            case 1 -> target.setSecondsOnFire(Math.max(1, duration / 20));
            case 2 -> target.addEffect(new MobEffectInstance(MobEffects.POISON, duration), attacker);
            case 3 -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration), attacker);
        }
    }

    private static void equip(Mob mob, MobRarity rarity) {
        var random = mob.getRandom();
        if (random.nextInt(20) < 2 + rarity.ordinal()) {
            var weapon = random.nextBoolean() ? Items.STONE_SWORD
                    : rarity == MINIBOSS ? Items.IRON_AXE : Items.WOODEN_AXE;
            if (mob.getMainHandItem().isEmpty() && !(mob instanceof AbstractSkeleton)) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
                mob.setDropChance(EquipmentSlot.MAINHAND, .02f);
            }
        }
        if (rarity == UNCOMMON && random.nextBoolean()) {
            equipArmor(mob, EquipmentSlot.HEAD, Items.LEATHER_HELMET);
        } else if (rarity.ordinal() >= ELITE.ordinal()) {
            boolean miniboss = rarity == MINIBOSS;
            equipArmor(mob, EquipmentSlot.HEAD, miniboss ? Items.IRON_HELMET : Items.CHAINMAIL_HELMET);
            equipArmor(mob, EquipmentSlot.CHEST, miniboss ? Items.IRON_CHESTPLATE : Items.CHAINMAIL_CHESTPLATE);
            equipArmor(mob, EquipmentSlot.LEGS, miniboss ? Items.IRON_LEGGINGS : Items.CHAINMAIL_LEGGINGS);
            equipArmor(mob, EquipmentSlot.FEET, miniboss ? Items.IRON_BOOTS : Items.CHAINMAIL_BOOTS);
        }
    }

    private static void equipArmor(Mob mob, EquipmentSlot slot, net.minecraft.world.item.Item item) {
        if (!mob.getItemBySlot(slot).isEmpty()) return;
        mob.setItemSlot(slot, new ItemStack(item));
        mob.setDropChance(slot, .02f);
    }

    private static void multiply(Mob mob, Attribute attribute, double multiplier) {
        var value = mob.getAttribute(attribute);
        if (value != null && value.getModifier(MODIFIER) == null) {
            value.addPermanentModifier(new AttributeModifier(MODIFIER, "Tower mob rarity",
                    multiplier - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }
}
