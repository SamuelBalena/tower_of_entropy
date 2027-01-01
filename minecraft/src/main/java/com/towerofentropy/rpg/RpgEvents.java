package com.towerofentropy.rpg;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class RpgEvents {
    private static final UUID ARMOR = UUID.fromString("2b80fb0e-1901-4dc0-8959-489923e45803");
    private static final UUID VIGOR = UUID.fromString("854be1c2-6555-4c0b-aaf9-fcb55a1d3818");
    private static final UUID AGILITY = UUID.fromString("f3d12043-ce3d-4bae-8ba4-e6fdb14fc7dd");
    private static final java.util.Set<net.minecraft.world.damagesource.DamageSource> CRITICAL =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private record Region(net.minecraft.resources.ResourceLocation dimension, RpgMobs.LevelRange levels) {}
    private static final java.util.Map<UUID, Region> REGIONS = new java.util.HashMap<>();
    private static final java.util.Map<UUID, Double> EVASION_ENTROPY = new java.util.HashMap<>();

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        REGIONS.remove(id);
        EVASION_ENTROPY.remove(id);
    }

    @SubscribeEvent public static void serverStop(net.minecraftforge.event.server.ServerStoppedEvent event) {
        REGIONS.clear();
        EVASION_ENTROPY.clear();
    }

    @SubscribeEvent public static void vanillaCritical(net.minecraftforge.event.entity.player.CriticalHitEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && RpgData.role(RpgData.data(player)) != null) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    private static void updateRegion(ServerPlayer player) {
        var current = new Region(player.level().dimension().location(), RpgMobs.expectedLevels(player));
        if (!current.equals(REGIONS.put(player.getUUID(), current))) RpgNetwork.region(player, current.levels());
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RpgMobs.anchor(player.getServer().overworld());
            if (RpgData.role(RpgData.data(player))!=null && !RpgData.data(player).getBoolean("adminLevel")) Titles.level(player,false);
            RpgNetwork.sync(player);
            updateRegion(player);
        }
    }

    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) RpgNetwork.sync(player);
    }

    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            RpgNetwork.sync(player);
            updateRegion(player);
        }
    }

    @SubscribeEvent public static void clone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = event.getOriginal().getPersistentData().getCompound(RpgData.KEY).copy();
        player.getPersistentData().put(RpgData.KEY, data);
        if (!event.isWasDeath() || RpgData.role(data) == null) return;
        RpgData.migrateProgress(data);
        int penalty = (int)Math.ceil(RpgData.required(RpgData.level(data)) * RpgConfig.DEATH_XP.get());
        data.putInt("xp", Math.max(0, data.getInt("xp") - penalty));
        RpgData.resetResources(data);
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player.tickCount % 20 != 0) return;
        updateRegion(player);
        var data = RpgData.data(player);
        var role = RpgData.role(data);
        if (role == null) return;
        RpgData.deliver(player, data);
        int previousCapacity = RpgData.capacity(data);
        float previousShield = RpgData.maxShield(data);
        refreshBuild(player, data);
        refreshArmor(player, role, data.getInt("str"));
        float resource = data.getFloat("resource");
        float shield = data.getFloat("shield");
        if (role != RpgData.Role.WARRIOR && !RpgBow.isChargingOrAiming(player.getUUID())) {
            int cycle = RpgBow.duration(player,role == RpgData.Role.MAGE);
            double regen = RpgConfig.RESOURCE_REGEN.get() * (1 + BuildAttribute.RECOVERY.effect(data)
                    + GearRolls.total(player,GearRolls.Stat.RECOVERY));
            double cap = RpgBow.cost(role == RpgData.Role.MAGE) * 10.0 / cycle;
            data.putFloat("resource", Math.min(RpgData.capacity(data), resource + (float)Math.min(regen, cap)));
        }
        if (role == RpgData.Role.MAGE && player.level().getGameTime() >= data.getLong("shieldDelay")) {
            float maxShield = RpgData.maxShield(data);
            data.putFloat("shield", Math.min(maxShield, shield + maxShield * RpgConfig.SHIELD_REGEN.get().floatValue()));
        }
        if (resource != data.getFloat("resource") || shield != data.getFloat("shield")
                || previousCapacity != RpgData.capacity(data) || previousShield != RpgData.maxShield(data)) RpgNetwork.sync(player);
        if (player.getFoodData().getFoodLevel()>=6) player.heal((float)Math.min(.8,GearRolls.total(player,GearRolls.Stat.HEALTH_REGEN)));
    }

    public static void refreshBuild(ServerPlayer player, net.minecraft.nbt.CompoundTag data) {
        PassiveTreeData.migrateIfNeeded(data);
        var tree = PassiveTreeData.stats(data);
        data.putInt("gearStr", Math.min(GearRules.MAX_GEAR_ATTR_BONUS, (int) Math.round(GearRolls.total(player, GearRolls.Stat.STRENGTH))) + tree.str());
        data.putInt("gearDex", Math.min(GearRules.MAX_GEAR_ATTR_BONUS, (int) Math.round(GearRolls.total(player, GearRolls.Stat.DEXTERITY))) + tree.dex());
        data.putInt("gearInt", Math.min(GearRules.MAX_GEAR_ATTR_BONUS, (int) Math.round(GearRolls.total(player, GearRolls.Stat.INTELLIGENCE))) + tree.intel());
        data.putInt("gearCapacity",(int)Math.min(120,GearRolls.total(player,GearRolls.Stat.CAPACITY) + tree.capacityFlat()));
        data.putFloat("gearShield",(float)Math.min(12000, GearRolls.shield(player) * (1.0 + tree.shieldPct())));
        data.putFloat("resource",Math.min(data.getFloat("resource"),RpgData.capacity(data)));

        // Authoritative ARPG HP pool (bypasses Minecraft 1.20.1's 1024 MAX_HEALTH cap)
        double baseHp = ArpgScale.playerBaseHp(RpgData.level(data));
        double vigorHp = BuildAttribute.VIGOR.effect(data);
        double gearHp = GearRolls.total(player, GearRolls.Stat.HEALTH);
        double titlePct = (Titles.bonus(player, Titles.Title.APPRENTICE) > 0 ? 0.02 : 0.0)
                + (Titles.bonus(player, Titles.Title.VETERAN) > 0 ? 0.04 : 0.0)
                + (Titles.bonus(player, Titles.Title.ASCENDANT) > 0 ? 0.08 : 0.0)
                + (Titles.bonus(player, Titles.Title.REALM_MASTER) > 0 ? 0.05 : 0.0);
        double newRpgMax = Math.max(250.0, (baseHp + vigorHp + gearHp) * (1.0 + titlePct + tree.hpPct()));
        double oldRpgMax = data.getDouble("rpgMaxHp");
        double curRpgHp = data.getDouble("rpgHp");
        if (oldRpgMax <= 0.0) {
            curRpgHp = ArpgScale.migrateHpPreservingFraction(player.getHealth(), player.getMaxHealth(), newRpgMax);
        } else if (Math.abs(oldRpgMax - newRpgMax) > 1e-4) {
            curRpgHp = ArpgScale.migrateHpPreservingFraction(curRpgHp, oldRpgMax, newRpgMax);
        }
        data.putDouble("rpgMaxHp", newRpgMax);
        data.putDouble("rpgHp", Math.min(newRpgMax, curRpgHp));

        applyBuild(player, Attributes.MOVEMENT_SPEED, AGILITY, Math.min(.25, BuildAttribute.AGILITY.effect(data)
                +tree.moveSpeed()+GearRolls.total(player,GearRolls.Stat.MOVE)+Titles.bonus(player,Titles.Title.EXPLORER)
                +Titles.bonus(player,Titles.Title.CARTOGRAPHER)+Titles.bonus(player,Titles.Title.WANDERER)
                +Titles.bonus(player,Titles.Title.UNTOUCHABLE)),
                AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void applyBuild(ServerPlayer player, net.minecraft.world.entity.ai.attributes.Attribute type,
            UUID id, double amount, AttributeModifier.Operation operation) {
        var attribute = player.getAttribute(type);
        if (attribute == null) return;
        var current = attribute.getModifier(id);
        if (current != null && current.getAmount() == amount) return;
        if (current != null) attribute.removeModifier(id);
        if (amount > 0) attribute.addPermanentModifier(new AttributeModifier(id, "Tower build", amount, operation));
    }

    static void refreshArmor(ServerPlayer player, RpgData.Role role, int strength) {
        var armor = player.getAttribute(Attributes.ARMOR);
        if (armor == null) return;
        var current = armor.getModifier(ARMOR);
        double amount = role == RpgData.Role.WARRIOR
                ? Math.max(0,strength * RpgConfig.WARRIOR_ARMOR.get()+GearRolls.armor(player)) : 0;
        if (role != RpgData.Role.WARRIOR) {
            for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                for (var modifier : player.getItemBySlot(slot).getAttributeModifiers(slot).get(Attributes.ARMOR)) {
                    if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) amount -= modifier.getAmount();
                }
            }
        }
        if (current != null && current.getAmount() == amount) return;
        armor.removeModifier(ARMOR);
        if (amount != 0) armor.addTransientModifier(new AttributeModifier(ARMOR, "Tower class armor", amount,
                AttributeModifier.Operation.ADDITION));
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void hurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0) return;
        var source = event.getSource();
        if (source.getEntity() instanceof ServerPlayer attacker) {
            var data = RpgData.data(attacker);
            if (RpgData.role(data) != null) {
                boolean eligible = false;
                if (source.getDirectEntity() == attacker && source.is(DamageTypes.PLAYER_ATTACK)) {
                    var profile = com.towerofentropy.combat.ClassArsenal.profile(attacker.getMainHandItem());
                    String attribute = profile == com.towerofentropy.combat.ClassArsenal.Profile.DAGGER
                            || profile == com.towerofentropy.combat.ClassArsenal.Profile.ARCANE_DAGGER ? "dex" : "str";
                    String gearKey = attribute.equals("dex") ? "gearDex" : "gearStr";
                    event.setAmount(event.getAmount() * (1 + ClassEquipment.effectiveStat(data, attribute, gearKey) * RpgConfig.OFFENSE.get().floatValue()));
                    eligible = true;
                } else if (source.getDirectEntity() instanceof AbstractArrow arrow) {
                    var shot = arrow.getPersistentData();
                    if (shot.contains("TowerBowDamage")) event.setAmount(event.getAmount() * shot.getFloat("TowerBowDamage"));
                    eligible = shot.contains("TowerBowDamage");
                } else if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Snowball ball) {
                    eligible = ball.getPersistentData().contains("TowerFirePower");
                }
                if (eligible) {
                    var direct = source.getDirectEntity();
                    boolean magic=direct instanceof net.minecraft.world.entity.projectile.Snowball;
                    double gearBase = direct == attacker ? GearRolls.base(attacker.getMainHandItem())
                            : direct.getPersistentData().contains("TowerGearBase") ? direct.getPersistentData().getDouble("TowerGearBase") : 1;
                    double flat=GearRolls.total(attacker,magic?GearRolls.Stat.MAGIC:GearRolls.Stat.PHYSICAL);
                    double elemPen = GearRolls.total(attacker, GearRolls.Stat.ELEMENTAL_PEN);
                    for (var element:java.util.List.of(GearRolls.Stat.FIRE,GearRolls.Stat.ICE,GearRolls.Stat.LIGHTNING,GearRolls.Stat.NECROTIC)) {
                        if (element==GearRolls.Stat.FIRE && event.getEntity().fireImmune()) continue;
                        var resistance=GearRolls.Stat.valueOf(element.name()+"_RESIST");
                        double defense=event.getEntity() instanceof ServerPlayer defender?GearRolls.total(defender,resistance):0;
                        double effectiveResist = GearRules.applyElementalPenetration(defense, elemPen);
                        flat+=GearRolls.total(attacker,element)*(1-effectiveResist);
                    }
                    var attackerTree = PassiveTreeData.stats(data);
                    double multiplier = (1 + BuildAttribute.POWER.effect(data) + attackerTree.damageInc()
                            + Titles.damageBonus(attacker,event.getEntity(),source)) * attackerTree.damageMore();
                    if (!magic) {
                        double physPen = GearRolls.total(attacker, GearRolls.Stat.PHYSICAL_PEN);
                        if (physPen > 0) {
                            double targetArmor = event.getEntity().getArmorValue();
                            double rawMit = Math.min(0.80, targetArmor * 0.04);
                            double effMit = GearRules.applyPhysicalPenetration(rawMit, physPen);
                            if (rawMit > effMit) {
                                multiplier *= (1.0 - effMit) / Math.max(0.20, 1.0 - rawMit);
                            }
                        }
                    }
                    if (attacker.getRandom().nextDouble() < Math.min(.35, .05 + BuildAttribute.PRECISION.effect(data)
                            +GearRolls.total(attacker,GearRolls.Stat.CRIT))) {
                        multiplier *= Math.min(2.5, 1.5 + BuildAttribute.FEROCITY.effect(data)
                                +GearRolls.total(attacker,GearRolls.Stat.CRIT_DAMAGE)
                                +Titles.bonus(attacker,Titles.Title.VOID_HUNTER)+Titles.bonus(attacker,Titles.Title.DEVASTATOR));
                        CRITICAL.add(source);
                    }
                    event.setAmount((float)((event.getAmount()*gearBase+flat)*multiplier));
                }
            }
        } else if (source.getEntity() instanceof LivingEntity mob && source.getDirectEntity() != mob
                && source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile) {
            int level = RpgMobs.level(mob);
            double rangedScale=1+Math.max(0,level-1)*RpgConfig.MOB_DAMAGE.get();
            if (mob instanceof net.minecraft.world.entity.Mob hostile) rangedScale*=1+RpgMobs.equipmentDamage(hostile);
            event.setAmount((float)(event.getAmount()*rangedScale));
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || source.is(DamageTypeTags.BYPASSES_ARMOR)) return;
        var data = RpgData.data(player);
        boolean isPeriodic = source instanceof GearAilments.Periodic;
        if (isPeriodic) {
            GearAilments.Periodic periodic = (GearAilments.Periodic) source;
            double resist = GearRolls.total(player, periodic.kind == 0 ? GearRolls.Stat.VENOM_RESIST
                    : periodic.kind == 2 ? GearRolls.Stat.FIRE_RESIST : GearRolls.Stat.BLEED_RESIST);
            if (periodic.kind == 0) resist += Titles.bonus(player, Titles.Title.ARACHNOPHOBIA);
            event.setAmount((float)(event.getAmount() * (1.0 - CombatDefenseRules.clampResist(resist))));
        } else {
            // Elemental resistance (hard cap 75%) for environmental/elemental damage types
            double elemResist = 0.0;
            if (source.is(DamageTypeTags.IS_FIRE)) elemResist = GearRolls.total(player, GearRolls.Stat.FIRE_RESIST);
            else if (source.is(DamageTypeTags.IS_FREEZING)) elemResist = GearRolls.total(player, GearRolls.Stat.ICE_RESIST);
            else if (source.is(DamageTypeTags.IS_LIGHTNING)) elemResist = GearRolls.total(player, GearRolls.Stat.LIGHTNING_RESIST);
            else if (source.is(DamageTypeTags.WITCH_RESISTANT_TO)) elemResist = GearRolls.total(player, GearRolls.Stat.NECROTIC_RESIST);
            if (elemResist > 0.0) {
                event.setAmount((float)(event.getAmount() * (1.0 - CombatDefenseRules.clampResist(elemResist))));
            }
        }
        event.setAmount(event.getAmount() * (float)(1 - Math.min(.30, BuildAttribute.VITALITY.effect(data)
                +GearRolls.total(player,GearRolls.Stat.DAMAGE_REDUCTION)+Titles.bonus(player,Titles.Title.UNBREAKABLE)
                +(Titles.inDungeon(player)?Titles.bonus(player,Titles.Title.DEEP_VETERAN):0))));
        if (!(source.getEntity() instanceof LivingEntity)) return;

        boolean isSpellOrElemental = source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FREEZING)
                || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypeTags.WITCH_RESISTANT_TO)
                || source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Snowball;
        boolean isProjectile = source.is(DamageTypeTags.IS_PROJECTILE)
                || source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile;

        // 1. Evasion (normal hits/attacks only; ignores DoTs and spells/AoE; deterministic entropy counter; cap 75%)
        if (!isPeriodic && !isSpellOrElemental) {
            double evChance = CombatDefenseRules.clampEvasionChance(
                    RpgData.evasion(data) + GearRolls.evasionBonus(player));
            if (evChance > 0.0) {
                UUID pid = player.getUUID();
                var step = CombatDefenseRules.stepEvasionEntropy(EVASION_ENTROPY.getOrDefault(pid, 0.0), evChance);
                EVASION_ENTROPY.put(pid, step.nextEntropy());
                if (step.evaded()) {
                    event.setCanceled(true);
                    return;
                }
            }
        }

        // 2. Deflection (Spell Suppression: magic, elemental, ranged projectiles; 0..100% chance, fixed 40% mitigation)
        if (!isPeriodic && (isSpellOrElemental || isProjectile)) {
            double deflectChance = CombatDefenseRules.clampDeflectChance(
                    GearRolls.total(player, GearRolls.Stat.DEFLECT_CHANCE));
            if (deflectChance > 0.0 && player.getRandom().nextDouble() < deflectChance) {
                event.setAmount((float) CombatDefenseRules.applyDeflect(event.getAmount(), true));
            }
        }

        // 3. Block (ignores DoTs; cap 50%, 65% mitigation)
        if (!isPeriodic) {
            double blockChance = GearRules.clampBlockChance(GearRolls.total(player, GearRolls.Stat.BLOCK_CHANCE));
            if (blockChance > 0.0 && player.getRandom().nextDouble() < blockChance) {
                event.setAmount((float) GearRules.applyBlockMitigation(event.getAmount(), true));
            }
        }

        // 4. Armor physical mitigation: A / (A + 5 * D), hard cap 80%
        if (!isPeriodic && !isSpellOrElemental) {
            double armorVal = Math.max(0.0, player.getAttributeValue(Attributes.ARMOR));
            double mit = CombatDefenseRules.armorMitigation(armorVal, event.getAmount());
            if (mit > 0.0) {
                event.setAmount((float) Math.max(0.0, event.getAmount() * (1.0 - mit)));
            }
        }

        // 5. Arcane Shield absorption (fed by flat + % increased from armor & accessories)
        float shield = data.getFloat("shield");
        if (shield > 0.0f && event.getAmount() > 0.0f) {
            float spent = Math.min(shield, event.getAmount());
            data.putFloat("shield", shield - spent);
            data.putLong("shieldDelay", player.level().getGameTime() + RpgConfig.SHIELD_DELAY.get());
            event.setAmount(event.getAmount() - spent);
            RpgNetwork.sync(player);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player) {
            var victim = event.getEntity();
            float applied = Math.min(event.getAmount(), victim.getHealth());
            if (applied>0 && !(event.getSource() instanceof GearAilments.Periodic)) {
                double maxHp = Math.max(250.0, RpgData.data(player).getDouble("rpgMaxHp"));
                double heal = ArpgScale.capLifestealHeal(applied * Math.min(.08, GearRolls.total(player, GearRolls.Stat.LIFESTEAL)), maxHp);
                if (heal > 0.0) {
                    var pdata = RpgData.data(player);
                    double nextHp = Math.min(maxHp, pdata.getDouble("rpgHp") + heal);
                    pdata.putDouble("rpgHp", nextHp);
                    player.setHealth(ArpgScale.vanillaMirrorHealth(nextHp, maxHp));
                }
                GearAilments.apply(player, victim, applied);
            }
            boolean critical=CRITICAL.remove(event.getSource());
            if (critical && applied>0) Titles.add(player,"crits",1);
            RpgNetwork.damageNumber(player, victim, applied,critical);
        }
        if (!event.getEntity().level().isClientSide() && event.getAmount() > 0
                && event.getEntity() instanceof ServerPlayer
                && event.getSource().getEntity() instanceof net.minecraft.world.entity.Mob attacker) {
            MobRarity.hit(attacker, event.getEntity());
        }
        if (event.getAmount() <= 0 || !event.getSource().is(DamageTypes.PLAYER_ATTACK)
                || !(event.getSource().getDirectEntity() instanceof ServerPlayer player)
                || event.getEntity() == player) return;
        var data = RpgData.data(player);
        if (RpgData.role(data) == RpgData.Role.WARRIOR && com.towerofentropy.combat.SwordSweep.claimRage(event.getSource())) {
            float rage = (float)(RpgConfig.RAGE_HIT.get() * (1 + BuildAttribute.RECOVERY.effect(data)
                    +GearRolls.total(player,GearRolls.Stat.RECOVERY)));
            data.putFloat("resource", Math.min(RpgData.capacity(data), data.getFloat("resource") + rage));
            RpgNetwork.sync(player);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer dead) Gathering.cancel(dead);
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        var victim = event.getEntity();
        Titles.kill(player,victim,event.getSource());
        boolean guardian = victim.getPersistentData().getBoolean("TowerDungeonGuardian");
        int level = guardian ? Math.max(1, victim.getPersistentData().getInt("TowerMobDisplayLevel")) : RpgMobs.level(victim);
        if (level > 0) {
            int xp = RpgConfig.REWARD_BASE.get() + RpgConfig.REWARD_PER_LEVEL.get() * level;
            int gap = RpgData.level(RpgData.data(player)) - level;
            int band = gap >= 20 ? 3 : gap >= 13 ? 2 : gap >= 8 ? 1 : gap >= 4 ? 0 : -1;
            int rank = guardian ? 4 : Math.min(3, Math.max(0, MobRarity.id(victim)));
            double multiplier = rank == 0 ? 1 : RpgConfig.RANK_XP.get(rank - 1).get();
            if (band >= 0) multiplier *= RpgConfig.LEVEL_GAP_XP.get(band).get();
            if (RpgMobs.passive(victim)) multiplier *= RpgConfig.PASSIVE_XP.get();
            double bonus=GearRolls.total(player,GearRolls.Stat.XP)+(Titles.inDungeon(player)?Titles.bonus(player,Titles.Title.TRAILBLAZER):0);
            RpgData.grantXp(player, (int)(xp * multiplier * (1+Math.min(.25,bonus))*RpgConfig.MOB_XP_MULTIPLIER.get()));
        }
    }

    @SubscribeEvent public static void mobExperience(net.minecraftforge.event.entity.living.LivingExperienceDropEvent event) {
        if (event.getAttackingPlayer() instanceof ServerPlayer
                && event.getEntity() instanceof net.minecraft.world.entity.Mob && event.getDroppedExperience()>0) {
            event.setDroppedExperience((int)Math.min(Integer.MAX_VALUE,
                    Math.round(event.getDroppedExperience()*RpgConfig.MOB_XP_MULTIPLIER.get())));
        }
    }
}
