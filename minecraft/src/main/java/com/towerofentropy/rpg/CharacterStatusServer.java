package com.towerofentropy.rpg;

import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Server-side builder for {@link CharacterStatusCalculator.StatusSnapshot}. */
public final class CharacterStatusServer {
    private CharacterStatusServer() {}

    public static CharacterStatusCalculator.StatusSnapshot build(ServerPlayer player) {
        var data = RpgData.data(player);
        var role = RpgData.role(data);
        if (role != null) RpgEvents.refreshBuild(player, data);
        String roleKey = role == null ? "" : role.name().toLowerCase(Locale.ROOT);
        int level = RpgData.level(data);
        int xp = data.getInt("xp");
        int nextXp = level >= RpgData.levelCap() ? 0 : RpgData.required(level);
        int points = PassiveTreeRules.availablePoints(level, PassiveTreeData.allocated(data).size());
        int str = ClassEquipment.effectiveStat(data, "str", "gearStr");
        int dex = ClassEquipment.effectiveStat(data, "dex", "gearDex");
        int intel = ClassEquipment.effectiveStat(data, "int", "gearInt");

        double baseMelee = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double gearBase = GearRolls.base(player.getMainHandItem());
        double offensePerAttr = RpgConfig.OFFENSE.get();
        double powerBonus = BuildAttribute.POWER.effect(data);
        double precisionBonus = BuildAttribute.PRECISION.effect(data);
        double gearCrit = GearRolls.total(player, GearRolls.Stat.CRIT);
        double gearCritDmg = GearRolls.total(player, GearRolls.Stat.CRIT_DAMAGE);
        double flatPhys = GearRolls.total(player, GearRolls.Stat.PHYSICAL);
        double flatMagic = GearRolls.total(player, GearRolls.Stat.MAGIC);
        double fire = GearRolls.total(player, GearRolls.Stat.FIRE);
        double ice = GearRolls.total(player, GearRolls.Stat.ICE);
        double lightning = GearRolls.total(player, GearRolls.Stat.LIGHTNING);
        double necrotic = GearRolls.total(player, GearRolls.Stat.NECROTIC);
        double bleed = GearRolls.total(player, GearRolls.Stat.BLEED);
        double venom = GearRolls.total(player, GearRolls.Stat.VENOM);
        double atkSpd = GearRolls.total(player, GearRolls.Stat.ATTACK_SPEED);
        double physPen = GearRolls.total(player, GearRolls.Stat.PHYSICAL_PEN);
        double elemPen = GearRolls.total(player, GearRolls.Stat.ELEMENTAL_PEN);

        double rpgMax = data.getDouble("rpgMaxHp");
        double health = rpgMax > 0.0 ? data.getDouble("rpgHp") : player.getHealth();
        double maxHealth = rpgMax > 0.0 ? rpgMax : player.getMaxHealth();
        double resource = data.getFloat("resource");
        double maxResource = RpgData.capacity(data);
        double resourceRegen = role == RpgData.Role.WARRIOR ? 0.0
                : RpgConfig.RESOURCE_REGEN.get() * (1.0 + BuildAttribute.RECOVERY.effect(data)
                + GearRolls.total(player, GearRolls.Stat.RECOVERY));
        double armor = player.getAttributeValue(Attributes.ARMOR);
        double shield = data.getFloat("shield");
        double maxShield = RpgData.maxShield(data);
        double evasion = CombatDefenseRules.clampEvasionChance(RpgData.evasion(data) + GearRolls.evasionBonus(player));
        double fireRes = CombatDefenseRules.clampResist(GearRolls.total(player, GearRolls.Stat.FIRE_RESIST));
        double iceRes = CombatDefenseRules.clampResist(GearRolls.total(player, GearRolls.Stat.ICE_RESIST));
        double lightRes = CombatDefenseRules.clampResist(GearRolls.total(player, GearRolls.Stat.LIGHTNING_RESIST));
        double necroRes = CombatDefenseRules.clampResist(GearRolls.total(player, GearRolls.Stat.NECROTIC_RESIST));
        double moveBonus = BuildAttribute.AGILITY.effect(data) + GearRolls.total(player, GearRolls.Stat.MOVE);
        double harvestBonus = GearRolls.total(player, GearRolls.Stat.GATHER);
        double xpBonus = GearRolls.total(player, GearRolls.Stat.XP);
        double durSave = GearRolls.total(player, GearRolls.Stat.DURABILITY);
        double luck = GearRolls.total(player, GearRolls.Stat.LUCK);

        return CharacterStatusCalculator.compute(
                roleKey, level, xp, nextXp, points, str, dex, intel,
                baseMelee, 6.09, gearBase,
                offensePerAttr, powerBonus, precisionBonus, gearCrit, gearCritDmg,
                flatPhys, flatMagic, fire, ice, lightning, necrotic, bleed, venom,
                atkSpd, physPen, elemPen,
                health, maxHealth, resource, maxResource, resourceRegen,
                armor, shield, maxShield, evasion,
                fireRes, iceRes, lightRes, necroRes,
                moveBonus, harvestBonus, xpBonus, durSave, luck
        );
    }
}
