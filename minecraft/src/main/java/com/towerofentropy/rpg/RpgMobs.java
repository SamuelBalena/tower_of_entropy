package com.towerofentropy.rpg;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class RpgMobs {
    private static final String KEY = "TowerMobLevel";
    private static final String DISPLAY_KEY = "TowerMobDisplayLevel";
    private static final UUID MODIFIER = UUID.fromString("9dc3db43-ffe3-49f3-92e4-48b87d561a9d");
    private static final UUID EQUIPMENT_BALANCE = UUID.fromString("8fc2878a-9557-43dc-9c7f-b9cb0d5dd476");
    private static final UUID GLOBAL_HOSTILE_BUFF = UUID.fromString("4e8a9c12-6b3f-4d21-9a74-5c1f8e2b3d09");

    public static final String MOB_HP_KEY = "TowerMobHp";
    public static final String MOB_MAX_HP_KEY = "TowerMobMaxHp";
    public static final String MOB_DMG_KEY = "TowerMobDmg";

    public static double mobMaxHp(Entity entity) {
        return entity.getPersistentData().getDouble(MOB_MAX_HP_KEY);
    }

    public static double mobHp(Entity entity) {
        return entity.getPersistentData().getDouble(MOB_HP_KEY);
    }

    public static void setMobHp(net.minecraft.world.entity.LivingEntity entity, double hp) {
        double max = mobMaxHp(entity);
        if (max <= 0.0) return;
        double clamped = Math.max(0.0, Math.min(max, hp));
        entity.getPersistentData().putDouble(MOB_HP_KEY, clamped);
        entity.setHealth(ArpgScale.vanillaMirrorHealth(clamped, max));
    }

    static int level(Entity entity) { return entity.getPersistentData().getInt(KEY); }
    private static int displayLevel(Entity entity) {
        return Math.max(level(entity),entity.getPersistentData().getInt(DISPLAY_KEY));
    }
    static boolean passive(Entity entity) {
        return (entity instanceof Animal || entity instanceof WaterAnimal) && !(entity instanceof Enemy);
    }

    record LevelRange(int minimum,int maximum) {}

    static LevelRange expectedLevels(ServerPlayer player) {
        var world = player.serverLevel();
        int limit = RpgConfig.MOB_LIMIT.get();
        if (com.towerofentropy.dimensions.TemporaryDimensions.referenceLevel(world) > 0) {
            int dungeonLimit=Math.min(150,limit);
            return new LevelRange(com.towerofentropy.dimensions.TemporaryDimensions.mobLevel(world,-3,dungeonLimit),
                    com.towerofentropy.dimensions.TemporaryDimensions.mobLevel(world,3,dungeonLimit));
        }
        if (world.dimension() != Level.OVERWORLD || !world.hasChunkAt(player.blockPosition())) return new LevelRange(0,0);
        int width = RpgConfig.LEVELS_PER_BAND.get();
        int first = territoryBase(world, player.blockPosition(), player.getX(), player.getZ());
        return new LevelRange(Math.min(limit,first),Math.min(limit,first+width-1));
    }

    private static int territoryBase(ServerLevel world, net.minecraft.core.BlockPos pos, double x, double z) {
        var anchor = anchor(world);
        int band = (int)(Math.hypot(x - anchor.x, z - anchor.z) / RpgConfig.BAND.get());
        int base = 1 + RpgConfig.LEVELS_PER_BAND.get() * band;
        if (!world.canSeeSky(pos) && world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ())
                - pos.getY() >= RpgConfig.CAVE_DEPTH.get()) base += RpgConfig.CAVE_BONUS.get();
        return base;
    }

    @SubscribeEvent public static void skeletonBirth(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn event) {
        if (event.getEntity().getType() != net.minecraft.world.entity.EntityType.SKELETON
                || !(event.getSpawnType() == net.minecraft.world.entity.MobSpawnType.NATURAL
                || event.getSpawnType() == net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION)) return;
        var world = event.getLevel().getLevel();
        if (world.dimension() == Level.OVERWORLD
                || com.towerofentropy.dimensions.InfiniverseBackend.instanceId(world.dimension()) != null) {
            event.getEntity().getPersistentData().putBoolean("TowerNaturalSkeleton", true);
        }
    }

    static Anchor anchor(ServerLevel world) {
        return world.getDataStorage().computeIfAbsent(Anchor::load, () ->
                new Anchor(world.getSharedSpawnPos().getX(), world.getSharedSpawnPos().getZ()), "tower_rpg_anchor");
    }

    @SubscribeEvent public static void joined(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel world) || !(event.getEntity() instanceof Mob mob)
                || mob instanceof net.minecraft.world.entity.boss.wither.WitherBoss
                || mob instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
                || mob instanceof net.minecraft.world.entity.monster.ElderGuardian) return;
        if (displayLevel(mob)>0 || event.loadedFromDisk()) refreshEquipmentBalance(mob);
        if (displayLevel(mob)>0) return;
        if (!world.dimension().equals(Level.OVERWORLD)
                && com.towerofentropy.dimensions.TemporaryDimensions.referenceLevel(world) == 0
                && (!(mob instanceof Enemy) || MobRarity.assigned(mob))) return;
        // Joining entities during chunk loading cannot synchronously inspect their chunk.
        world.getServer().tell(new net.minecraft.server.TickTask(world.getServer().getTickCount(), () -> initialize(world, mob)));
    }

    private static void initialize(ServerLevel world, Mob mob) {
        var pos = mob.blockPosition();
        if (mob.isRemoved() || displayLevel(mob) > 0 || !world.hasChunkAt(pos)) return;
        int reference = com.towerofentropy.dimensions.TemporaryDimensions.referenceLevel(world);
        int level;
        if (reference > 0) {
            level = com.towerofentropy.dimensions.TemporaryDimensions.mobLevel(
                    world, mob.getRandom().nextInt(7) - 3, Math.min(150, RpgConfig.MOB_LIMIT.get()));
        } else if (world.dimension().equals(Level.OVERWORLD)) {
            level = territoryBase(world, pos, mob.getX(), mob.getZ()) + mob.getRandom().nextInt(RpgConfig.LEVELS_PER_BAND.get());
        } else {
            MobRarity.assign(world, mob);
            refreshEquipmentBalance(mob);
            if (MobRarity.id(mob) > 0) RpgNetwork.track(mob, 0);
            return;
        }
        level = Math.min(level, RpgConfig.MOB_LIMIT.get());
        if (mob.getPersistentData().getBoolean("TowerDungeonGuardian")) {
            mob.getPersistentData().putInt(DISPLAY_KEY, level);
            refreshEquipmentBalance(mob);
            RpgNetwork.track(mob, level);
            return;
        }
        // Scale ALL living Mobs (hostile, neutral like wolf/golem/bee, passive like cow/sheep/villager, and modded Mobs);
        // Player and ArmorStand do not extend Mob so they are strictly excluded.
        mob.getPersistentData().putInt(KEY, level);
        if (mob instanceof Enemy) MobRarity.assign(world, mob);
        if (mob.getPersistentData().getBoolean("TowerNaturalSkeleton")) {
            if (!mob.getMainHandItem().is(net.minecraft.world.item.Items.BOW)) {
                // A custom spawn inventory takes priority.
                mob.getPersistentData().remove("TowerNaturalSkeleton");
            } else if (mob.getRandom().nextBoolean()) {
                var sword = MobRarity.id(mob) >= 2 ? net.minecraft.world.item.Items.IRON_SWORD
                        : net.minecraft.world.item.Items.STONE_SWORD;
                mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(sword));
            }
        }
        refreshEquipmentBalance(mob);
        RpgNetwork.track(mob, level);
    }

    private static boolean standardHostile(Mob mob) {
        return mob instanceof Enemy && !mob.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES)
                && !(mob instanceof net.minecraft.world.entity.monster.ElderGuardian)
                && !mob.getPersistentData().getBoolean("TowerDungeonGuardian");
    }

    private static double gearProgress(Mob mob) {
        return Math.min(1, Math.max(0, level(mob)-1)/59d);
    }

    static double equipmentDamage(Mob mob) {
        return standardHostile(mob) ? RpgConfig.HOSTILE_DAMAGE_BONUS.get()*(1+gearProgress(mob)*2/3d) : 0;
    }

    private static void refreshEquipmentBalance(Mob mob) {
        int lvl = Math.max(1, level(mob));
        // Remove legacy stacking attribute modifiers so old saves migrate cleanly without double-scaling
        for (Attribute attr : new Attribute[]{ Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS }) {
            var inst = mob.getAttribute(attr);
            if (inst != null) {
                inst.removeModifier(MODIFIER);
                inst.removeModifier(EQUIPMENT_BALANCE);
                inst.removeModifier(GLOBAL_HOSTILE_BUFF);
            }
        }
        int rarity = mob.getPersistentData().getBoolean("TowerDungeonGuardian") ? 4 : MobRarity.id(mob);
        double vanillaBaseHp = mob.getAttribute(Attributes.MAX_HEALTH) != null
                ? mob.getAttribute(Attributes.MAX_HEALTH).getBaseValue() : 20.0;
        double newMax = ArpgScale.mobHp(lvl, rarity, vanillaBaseHp);
        double newDmg = ArpgScale.mobDmg(lvl, rarity);
        var tag = mob.getPersistentData();
        double curHp = tag.getDouble(MOB_HP_KEY);
        double oldMax = tag.getDouble(MOB_MAX_HP_KEY);
        if (oldMax <= 0.0) {
            curHp = ArpgScale.migrateHpPreservingFraction(mob.getHealth(), mob.getMaxHealth(), newMax);
        } else if (Math.abs(oldMax - newMax) > 1e-4) {
            curHp = ArpgScale.migrateHpPreservingFraction(curHp, oldMax, newMax);
        }
        tag.putDouble(MOB_MAX_HP_KEY, newMax);
        tag.putDouble(MOB_HP_KEY, Math.min(newMax, curHp));
        tag.putDouble(MOB_DMG_KEY, newDmg);
        mob.setHealth(ArpgScale.vanillaMirrorHealth(tag.getDouble(MOB_HP_KEY), newMax));
    }

    private static void updateGlobalBuff(Mob mob, Attribute attribute, double amount, AttributeModifier.Operation operation) {
        var value = mob.getAttribute(attribute);
        if (value == null) return;
        var previous = value.getModifier(GLOBAL_HOSTILE_BUFF);
        if (previous != null && Math.abs(previous.getAmount() - amount) < 1e-6 && previous.getOperation() == operation) return;
        value.removeModifier(GLOBAL_HOSTILE_BUFF);
        if (amount > 0) value.addPermanentModifier(new AttributeModifier(GLOBAL_HOSTILE_BUFF, "Tower global hostile buff", amount, operation));
    }

    private static void updateBalance(Mob mob, Attribute attribute, double amount, AttributeModifier.Operation operation) {
        var value=mob.getAttribute(attribute);
        if (value==null) return;
        var previous=value.getModifier(EQUIPMENT_BALANCE);
        if (previous!=null && previous.getAmount()==amount) return;
        value.removeModifier(EQUIPMENT_BALANCE);
        if (amount>0) value.addPermanentModifier(new AttributeModifier(EQUIPMENT_BALANCE,"Tower equipment balance",amount,operation));
    }

    private static void apply(Mob mob, Attribute attribute, double amount, AttributeModifier.Operation operation) {
        var instance = mob.getAttribute(attribute);
        if (instance != null && instance.getModifier(MODIFIER) == null) {
            instance.addPermanentModifier(new AttributeModifier(MODIFIER, "Tower mob level", amount, operation));
        }
    }

    @SubscribeEvent public static void tracking(PlayerEvent.StartTracking event) {
        int level = displayLevel(event.getTarget());
        if ((level > 0 || MobRarity.id(event.getTarget()) > 0) && event.getEntity() instanceof ServerPlayer player) {
            RpgNetwork.mob(player, event.getTarget(), level);
        }
    }

    static final class Anchor extends SavedData {
        final int x, z;
        Anchor(int x, int z) { this.x = x; this.z = z; setDirty(); }
        static Anchor load(CompoundTag tag) { return new Anchor(tag.getInt("x"), tag.getInt("z")); }
        @Override public CompoundTag save(CompoundTag tag) {
            tag.putInt("x", x);
            tag.putInt("z", z);
            return tag;
        }
    }
}
