package com.towerofentropy.rpg;

import com.towerofentropy.client.ui.ClientRpg;
import com.towerofentropy.animation.ActionNetwork;
import com.towerofentropy.combat.ClassArsenal;
import com.towerofentropy.combat.RollController;
import com.towerofentropy.combat.WeaponReadiness;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.ArrowNockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.EntityHitResult;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class RpgBow {
    // Centralized player-only projectile speed multipliers (does NOT affect mobs; arrow baseDamage is compensated 1/mult)
    public static final double PLAYER_ARROW_SPEED_MULTIPLIER = 1.3;
    public static final double PLAYER_FIREBALL_SPEED_MULTIPLIER = 1.3;

    private record Shot(ItemStack weapon, net.minecraft.server.level.ServerLevel level, long start, boolean fire,
                        int windup,int duration) {}
    private record Aim(ItemStack bow, net.minecraft.server.level.ServerLevel level,long start) {}
    private static final UUID RANGED_SLOW_ID = UUID.fromString("3b91a2c4-7e10-4f52-8c6a-1d2e3f4a5b6c");
    private static final AttributeModifier RANGED_SLOW = new AttributeModifier(
            RANGED_SLOW_ID, "toe_ranged_slow", -0.40, AttributeModifier.Operation.MULTIPLY_TOTAL);
    private static final java.util.Map<UUID, Shot> SHOTS = new HashMap<>();
    private static final java.util.Map<UUID, Aim> AIMS = new HashMap<>();
    private static final java.util.Set<net.minecraft.world.entity.projectile.Projectile> FLIGHTS = new java.util.HashSet<>();

    public static boolean isChargingOrAiming(UUID id) {
        return AIMS.containsKey(id);
    }

    private static void setRangedSlow(ServerPlayer player, boolean active) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (active) {
            player.setSprinting(false);
            if (speed != null && speed.getModifier(RANGED_SLOW_ID) == null) {
                speed.addTransientModifier(RANGED_SLOW);
            }
        } else if (speed != null) {
            speed.removeModifier(RANGED_SLOW_ID);
        }
    }

    public static boolean rangedWeapon(ItemStack stack, RpgData.Role role) {
        return role == RpgData.Role.ARCHER && stack.getItem() instanceof BowItem
                || role == RpgData.Role.MAGE && stack.is(ClassArsenal.GRIMOIRE.get());
    }

    public static int cost(boolean fire) {
        return fire ? RpgConfig.CAST_COST.get() : RpgConfig.QUICK_SHOT_COST.get();
    }

    public static String request(ServerPlayer player) {
        var data = RpgData.data(player);
        var role = RpgData.role(data);
        var weapon = player.getMainHandItem();
        boolean fire = role == RpgData.Role.MAGE;
        if (!rangedWeapon(weapon, role) || !player.isAlive() || player.isSpectator() || player.isUsingItem()
                || player.containerMenu != player.inventoryMenu || RollController.busy(player.getUUID())
                || Gathering.active(player)) return "unsupported state";
        if (SHOTS.containsKey(player.getUUID())) return "busy";
        var aim = AIMS.get(player.getUUID());
        if (aim != null) {
            if (fire || player.serverLevel() != aim.level() || !validAim(player, aim.bow())) {
                cancel(player);
                return "unsupported state";
            }
            float charge = net.minecraft.util.Mth.clamp((player.level().getGameTime() - aim.start())
                    / (float) RpgConfig.BOW_CHARGE_TICKS.get(), 0, 1);
            cancel(player);
            if (release(player, new Shot(aim.bow(), aim.level(), aim.start(), false, 0, 0), 1 + charge)) {
                com.towerofentropy.combat.WeaponReadiness.markCombatActivity(player);
                setRangedSlow(player, true);
                pose(player, "bow_release", 4);
                SHOTS.put(player.getUUID(), new Shot(aim.bow(), aim.level(), player.level().getGameTime(), false, -1, 4));
                return "accepted";
            }
            return "insufficient resource";
        }
        if (data.getFloat("resource") < cost(fire)) return "insufficient resource";
        com.towerofentropy.combat.WeaponReadiness.markCombatActivity(player);
        int duration=duration(player,fire);
        int windup=Math.max(3,(int)Math.round(duration*(fire?.50:5d/9)));
        SHOTS.put(player.getUUID(), new Shot(weapon, player.serverLevel(), player.serverLevel().getGameTime(), fire,windup,duration));
        setRangedSlow(player, true);
        pose(player, fire ? "punch_cross" : "bow_load", fire ? duration : windup);
        return "accepted";
    }

    static int duration(ServerPlayer player,boolean fire) {
        return (int)Math.ceil((fire?12:9)/(1+Math.min(.30,GearRolls.total(player,GearRolls.Stat.ATTACK_SPEED))));
    }

    private static void pose(ServerPlayer player, String clip, int duration) {
        ActionNetwork.combatState(player, true, clip, duration, 0, false);
    }

    public static void aim(ServerPlayer player, int action) {
        var id=player.getUUID();
        var aim=AIMS.get(id);
        var bow=player.getMainHandItem();
        if (action==0) {
            if (aim!=null || SHOTS.containsKey(id) || !validAim(player,bow)
                    || RpgData.data(player).getFloat("resource")<cost(false)) return;
            AIMS.put(id,new Aim(bow,player.serverLevel(),player.level().getGameTime()));
            setRangedSlow(player, true);
            pose(player,"bow_load",RpgConfig.BOW_CHARGE_TICKS.get());
            return;
        }
        if (aim==null) return;
        // Releasing right-click cancels the charge without firing; left-click fires while holding right-click.
        cancel(player);
    }

    private static boolean validAim(ServerPlayer player,ItemStack bow) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem() && !player.isFallFlying()
                && player.containerMenu==player.inventoryMenu && !RollController.busy(player.getUUID())
                && player.getMainHandItem()==bow && bow.getItem() instanceof BowItem
                && RpgData.role(RpgData.data(player))==RpgData.Role.ARCHER
                && WeaponReadiness.posture(player)==WeaponReadiness.WeaponState.DRAWN;
    }

    public static void cancel(ServerPlayer player) {
        setRangedSlow(player, false);
        var shot=SHOTS.remove(player.getUUID());
        var aim=AIMS.remove(player.getUUID());
        if (shot!=null || aim!=null) pose(player, "", 0);
    }

    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            setRangedSlow(player, false);
            SHOTS.remove(player.getUUID());
            AIMS.remove(player.getUUID());
        }
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        var aim=AIMS.get(player.getUUID());
        if (aim!=null) {
            if (aim.level()!=player.serverLevel() || !validAim(player,aim.bow())) cancel(player);
            else {
                player.setSprinting(false);
                if (player.level().getGameTime()-aim.start()==RpgConfig.BOW_CHARGE_TICKS.get())
                    pose(player,"bow_hold",Integer.MAX_VALUE);
            }
            return;
        }
        var shot = SHOTS.get(player.getUUID());
        if (shot == null) return;
        if (!player.isAlive() || player.serverLevel() != shot.level() || player.getMainHandItem() != shot.weapon()
                || player.containerMenu != player.inventoryMenu || RollController.busy(player.getUUID())) {
            cancel(player);
            return;
        }
        player.setSprinting(false);
        long age = shot.level().getGameTime() - shot.start();
        if (age == shot.windup()) {
            release(player, shot,1);
            if (!shot.fire()) pose(player, "bow_release", shot.duration()-shot.windup());
        }
        if (age >= shot.duration()) cancel(player);
    }

    private static boolean release(ServerPlayer player, Shot shot,float multiplier) {
        var data = RpgData.data(player);
        float cost = cost(shot.fire())*multiplier;
        if (data.getFloat("resource") < cost) return false;
        net.minecraft.world.entity.projectile.Projectile projectile;
        if (shot.fire()) {
            var ball = new Snowball(shot.level(), player);
            var right = net.minecraft.world.phys.Vec3.directionFromRotation(0,player.getYRot()+90);
            var origin = player.getEyePosition().add(right.scale(.32)).add(0,-.38,0);
            var launch = shot.level().clip(new net.minecraft.world.level.ClipContext(player.getEyePosition(),origin,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,player));
            if (launch.getType()!=net.minecraft.world.phys.HitResult.Type.MISS) origin=player.getEyePosition();
            ball.setPos(origin.x,origin.y,origin.z);
            ball.setNoGravity(true);
            ball.getPersistentData().putDouble("TowerOriginX",origin.x);
            ball.getPersistentData().putDouble("TowerOriginY",origin.y);
            ball.getPersistentData().putDouble("TowerOriginZ",origin.z);
            ball.setItem(new ItemStack(Items.FIRE_CHARGE));
            ball.getPersistentData().putFloat("TowerFirePower", 6 * (1 + data.getInt("int") * RpgConfig.OFFENSE.get().floatValue()));
            projectile = ball;
        } else {
            var arrow = new Arrow(shot.level(), player);
            int power = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                    net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS, shot.weapon());
            arrow.setBaseDamage((1.45 + (power > 0 ? (power * .5 + .5) / 4.2 : 0)) / PLAYER_ARROW_SPEED_MULTIPLIER);
            int punch = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                    net.minecraft.world.item.enchantment.Enchantments.PUNCH_ARROWS, shot.weapon());
            arrow.setKnockback(punch);
            if (net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                    net.minecraft.world.item.enchantment.Enchantments.FLAMING_ARROWS, shot.weapon()) > 0) {
                arrow.setSecondsOnFire(100);
            }
            int pierce = CombatStatusRules.clampPierceLevel(GearRolls.total(player, GearRolls.Stat.PIERCE));
            if (pierce > 0) arrow.setPierceLevel((byte) pierce);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.getPersistentData().putFloat("TowerBowDamage", multiplier * (1 + data.getInt("dex") * RpgConfig.OFFENSE.get().floatValue()));
            projectile = arrow;
        }
        projectile.getPersistentData().putDouble("TowerGearBase",GearRolls.base(shot.weapon()));
        double speedMult = shot.fire() ? PLAYER_FIREBALL_SPEED_MULTIPLIER : PLAYER_ARROW_SPEED_MULTIPLIER;
        float speed = (float) ((shot.fire() ? 2.9 : 4.2) * speedMult * (1 + Math.min(.35, GearRolls.value(shot.weapon(), GearRolls.Stat.PROJECTILE))));
        com.towerofentropy.combat.BowAim.shootQuick(projectile, player, speed);
        if (!shot.level().addFreshEntity(projectile)) return false;
        FLIGHTS.add(projectile);
        if (!shot.fire() && projectile instanceof Arrow mainArrow) {
            double extraChance = CombatStatusRules.clampExtraProjectileChance(GearRolls.total(player, GearRolls.Stat.EXTRA_PROJECTILE));
            if (extraChance > 0.0 && player.getRandom().nextDouble() < extraChance) {
                var extra = new Arrow(shot.level(), player);
                extra.setBaseDamage(mainArrow.getBaseDamage());
                extra.setPierceLevel(mainArrow.getPierceLevel());
                extra.pickup = AbstractArrow.Pickup.CREATIVE_ONLY; // anti-duplication: never farmable
                extra.getPersistentData().putFloat("TowerBowDamage", mainArrow.getPersistentData().getFloat("TowerBowDamage"));
                extra.getPersistentData().putDouble("TowerGearBase", GearRolls.base(shot.weapon()));
                extra.shootFromRotation(player, player.getXRot(), player.getYRot() + 3.5f, 0.0f, speed, 0.5f);
                if (shot.level().addFreshEntity(extra)) FLIGHTS.add(extra);
            }
        }
        data.putFloat("resource", data.getFloat("resource") - cost);
        if (!shot.fire()) ItemDurability.damageItem(shot.weapon(), 1, player);
        RpgNetwork.sync(player);
        return true;
    }

    @SubscribeEvent public static void fireImpact(ProjectileImpactEvent event) {
        if (!event.getProjectile().level().isClientSide) FLIGHTS.remove(event.getProjectile());
        if (!(event.getProjectile() instanceof Snowball ball) || ball.level().isClientSide
                || !ball.getPersistentData().contains("TowerFirePower") || !(ball.getOwner() instanceof ServerPlayer owner)) return;
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() != owner) {
            hit.getEntity().hurt(ball.damageSources().thrown(ball, owner), ball.getPersistentData().getFloat("TowerFirePower"));
        }
        if (ball.level() instanceof net.minecraft.server.level.ServerLevel level) {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, ball.getX(), ball.getY(), ball.getZ(),
                    8, .18, .18, .18, .03);
        }
        event.setCanceled(true);
        ball.discard();
    }

    @SubscribeEvent public static void flight(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var iterator = FLIGHTS.iterator();
        while (iterator.hasNext()) {
            var projectile = iterator.next();
            var level = projectile.level();
            boolean fire=projectile instanceof Snowball;
            var velocity=projectile.getDeltaMovement();
            if (fire && projectile.tickCount>0) {
                var tags=projectile.getPersistentData();
                double traveled=Math.sqrt(projectile.distanceToSqr(tags.getDouble("TowerOriginX"),
                        tags.getDouble("TowerOriginY"),tags.getDouble("TowerOriginZ")));
                double remaining=99-traveled;
                if (remaining<=.001) {
                    projectile.discard();
                    iterator.remove();
                    continue;
                }
                if (velocity.length()>remaining) projectile.setDeltaMovement(velocity.normalize().scale(remaining));
            }
            var next = net.minecraft.core.BlockPos.containing(projectile.position().add(projectile.getDeltaMovement()));
            if (projectile.isRemoved() || projectile.tickCount >= 140 || !level.hasChunkAt(next)
                    || !level.getWorldBorder().isWithinBounds(next)) {
                projectile.discard();
                iterator.remove();
                continue;
            }
            if (projectile.tickCount > 0 && projectile instanceof Arrow && !projectile.isInWater()) {
                projectile.setDeltaMovement(projectile.getDeltaMovement().add(0, .045, 0));
            }
        }
    }

    @SubscribeEvent public static void stopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        SHOTS.clear();
        AIMS.clear();
        FLIGHTS.clear();
    }
    private static boolean archer(Player player) {
        return player instanceof ServerPlayer server
                ? RpgData.role(RpgData.data(server)) == RpgData.Role.ARCHER
                : player.level().isClientSide && ClientRpg.role() == RpgData.Role.ARCHER;
    }

    private static boolean canShoot(Player player) {
        return player instanceof ServerPlayer server
                ? RpgData.data(server).getFloat("resource") >= RpgConfig.SHOT_COST.get() : ClientRpg.canShoot();
    }

    public static ItemStack ammunition(Player player, ItemStack bow) {
        return archer(player) ? new ItemStack(Items.ARROW) : player.getProjectile(bow);
    }

    @SubscribeEvent public static void nock(ArrowNockEvent event) {
        if (archer(event.getEntity())) {
            event.setAction(InteractionResultHolder.fail(event.getBow()));
        }
    }

    @SubscribeEvent public static void loose(ArrowLooseEvent event) {
        if (archer(event.getEntity()) && !canShoot(event.getEntity())) event.setCanceled(true);
    }

    public static void mark(AbstractArrow arrow, ServerPlayer player) {
        var data = RpgData.data(player);
        var role = RpgData.role(data);
        if (role == null) return;
        var shot = arrow.getPersistentData();
        shot.putFloat("TowerBowDamage", 1 + data.getInt("dex") * RpgConfig.OFFENSE.get().floatValue());
        if (role == RpgData.Role.ARCHER) shot.putBoolean("TowerVirtualArrow", true);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void joined(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || event.getLevel().isClientSide || !(event.getEntity() instanceof AbstractArrow arrow)
                || !arrow.getPersistentData().getBoolean("TowerVirtualArrow")
                || !(arrow.getOwner() instanceof ServerPlayer player)) return;
        var data = RpgData.data(player);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        data.putFloat("resource", Math.max(0, data.getFloat("resource") - RpgConfig.SHOT_COST.get()));
        RpgNetwork.sync(player);
    }
}
