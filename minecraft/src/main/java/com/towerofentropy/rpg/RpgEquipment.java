package com.towerofentropy.rpg;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class RpgEquipment {
    private RpgEquipment() {}

    public static int wingDamage(int damage, ItemStack stack) {
        if (!stack.is(Items.ELYTRA)) return damage;
        var tag = stack.getTag();
        if (tag != null && tag.getInt("Damage") != 0) tag.putInt("Damage", 0);
        return 0;
    }

    public static float effectiveArmor(LivingEntity entity) {
        if (entity instanceof ServerPlayer player && RpgData.role(RpgData.data(player)) != null) {
            RpgEvents.refreshArmor(player, RpgData.role(RpgData.data(player)), RpgData.data(player).getInt("str"));
            return (float)entity.getAttributeValue(Attributes.ARMOR);
        }
        if (RpgMobs.level(entity) > 0) return (float)entity.getAttributeValue(Attributes.ARMOR);
        return entity.getArmorValue();
    }
}
