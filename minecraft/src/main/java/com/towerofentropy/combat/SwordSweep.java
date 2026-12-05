package com.towerofentropy.combat;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A server-side blade sweep, independent of client pose matrices. */
public final class SwordSweep {
    private static final boolean TRACE = Boolean.getBoolean("toe.combat.sweepTrace");
    private static final boolean DRAW = Boolean.getBoolean("toe.combat.sweepDebug");
    private static final DustParticleOptions PATH = new DustParticleOptions(new Vector3f(1,.72f,.12f),.65f);
    private static final DustParticleOptions BLADE = new DustParticleOptions(new Vector3f(1,.12f,.12f),.6f);
    private static final DustParticleOptions CONTACT = new DustParticleOptions(new Vector3f(.2f,1,.3f),.8f);
    private static final DustParticleOptions HURTBOX = new DustParticleOptions(new Vector3f(.25f,.55f,1),.55f);
    private record Profile(double startAngle,double endAngle,double startY,double endY,double reach) {}
    private static final Profile[] PROFILES = {
        new Profile(-60,61,1.16,1.03,3.12), new Profile(64,-58,1.05,1.20,3.20),
        new Profile(-48,41,1.68,.58,3.23), new Profile(67,-65,1.10,1.23,3.22),
        new Profile(-25,26,1.83,.61,3.28)
    };

    private final Set<UUID> contacted = new HashSet<>();
    private final CombatMove move;
    private final float yaw;
    private final Vec3 initial;
    private final long tick;
    private final float damage;
    private final net.minecraft.world.item.ItemStack offhandDagger;
    private final double cap, margin, length, widthScale;
    private boolean rage, worn, finished;
    private Vec3 previous;

    SwordSweep(ServerPlayer player,CombatMove move,float yaw,long tick,CombatConfig.Settings settings) {
        this.move=move;
        this.yaw=yaw;
        this.tick=tick;
        damage=settings.damage();
        var offhand = player.getOffhandItem();
        offhandDagger = (move == CombatMove.LIGHT_ATTACK_B || move == CombatMove.LIGHT_ATTACK_D)
                && ClassArsenal.profile(player.getMainHandItem()) == ClassArsenal.Profile.DAGGER
                && ClassArsenal.profile(offhand) == ClassArsenal.Profile.DAGGER
                ? offhand : null;
        cap=CombatConfig.BLADE_REACH.get();
        margin=CombatConfig.BLADE_MARGIN.get();
        length=Math.min(cap-margin,PROFILES[move.ordinal()].reach()*settings.reach()/3);
        widthScale=settings.arc()/90;
        initial=previous=player.position();
        trace(player,"start window="+move.activeStart()+".."+move.activeEnd()+" yaw="+yaw);
        mark(player,initial.add(0,.05,0),PATH);
    }

    record Sample(int target,int hits) {}

    Sample sample(ServerPlayer player,int age) {
        Vec3 position=player.position(), from=previous;
        previous=position;
        if (age<move.activeStart() || age>move.activeEnd()) return new Sample(-1,0);
        if (offhandDagger != null && (offhandDagger.isEmpty() || player.getOffhandItem() != offhandDagger)) return new Sample(-1,0);
        var profile=PROFILES[move.ordinal()];
        int window=move.activeEnd()-move.activeStart()+1;
        var roots=new Vec3[9];
        var tips=new Vec3[9];
        for (int i=0;i<roots.length;i++) {
            double step=i/(double)(roots.length-1);
            double t=(age-move.activeStart()+step)/window;
            double angle=net.minecraft.util.Mth.lerp(t,profile.startAngle(),profile.endAngle())*widthScale;
            double radians=Math.toRadians(yaw+Math.max(-87,Math.min(87,angle)));
            roots[i]=from.lerp(position,step).add(0,net.minecraft.util.Mth.lerp(t,profile.startY(),profile.endY()),0);
            tips[i]=roots[i].add(-Math.sin(radians)*length,0,Math.cos(radians)*length);
            mark(player,tips[i],PATH);
            if (DRAW) mark(player,roots[i].lerp(tips[i],.7),BLADE);
        }
        int hits=0,target=-1;
        for (var mob:player.serverLevel().getEntitiesOfClass(Mob.class,player.getBoundingBox().inflate(cap,1.20,cap))) {
            if (finished) break;
            if (!SwordTargeting.eligible(mob) || mob.isAlliedTo(player) || player.isAlliedTo(mob)
                    || mob instanceof TamableAnimal pet && pet.isOwnedBy(player)) continue;
            if (contacted.contains(mob.getUUID())) { if(TRACE)trace(player,"already_contacted target="+mob.getId()); continue; }
            AABB box= SwordTargeting.hitArea(mob);
            Vec3 nearest=clamp(position,box);
            if (position.subtract(nearest).horizontalDistanceSqr()>cap*cap) { if(TRACE)trace(player,"out_of_range target="+mob.getId()); continue; }
            if (DRAW) {
                mark(player,new Vec3(box.minX,box.minY,box.minZ),HURTBOX);
                mark(player,new Vec3(box.maxX,box.maxY,box.maxZ),HURTBOX);
            }
            boolean intersected=false, visible=false;
            var expanded=box.inflate(margin);
            for (int i=0;i<roots.length;i++) {
                double vertical = net.minecraft.util.Mth.clamp(nearestHeight(roots[i].y, box) - roots[i].y, -1.05, 1.05);
                Vec3 root = roots[i].add(0, vertical, 0), tip = tips[i].add(0, vertical, 0);
                var point=expanded.clip(root,tip);
                if (!expanded.contains(root) && point.isEmpty()) continue;
                intersected=true;
                Vec3 contact=clamp(point.orElse(root),box);
                if (SwordTargeting.clearPath(player,player.getEyePosition(),contact,cap+player.getEyeHeight())) {
                    visible=true;
                    break;
                }
            }
            if (!visible) { if(TRACE)trace(player,(intersected?"blocked":"outside_sweep")+" target="+mob.getId()); continue; }
            contacted.add(mob.getUUID());
            target=mob.getId();
            if (!VanillaAttackGuard.allowsCustomImpact(player,mob)) { trace(player,"protection target="+target); continue; }
            if (finished) break;
            var last=mob.getLastDamageSource();
            boolean bypass=last instanceof StrikeDamage strike && strike.landed && strike.getEntity()==player
                    && strike.sweep!=this && strike.sweep.move!=CombatMove.HEAVY_ATTACK && move!=CombatMove.HEAVY_ATTACK
                    && strike.sweep.move.next()==move && tick-strike.sweep.tick<=40;
            float before=mob.getHealth(), absorption=mob.getAbsorptionAmount();
            var source=new StrikeDamage(player,this,bypass);
            int immunity=mob.invulnerableTime;
            boolean accepted=SwordTargeting.hurt(mob,source,damage);
            boolean changed=mob.getHealth()<before || mob.getAbsorptionAmount()<absorption;
            source.landed=changed;
            if (TRACE) trace(player,"target="+target+" damageBase="+damage+" armor="+mob.getArmorValue()+" before="+before+
                    " after="+mob.getHealth()+" accepted="+accepted+" invulnerability="+immunity+" cooldownBypass="+bypass+" position="+position+
                    " distance="+initial.distanceTo(position));
            if (!changed) continue;
            CombatImpact.stun(mob);
            hits++;
            mark(player,mob.getBoundingBox().getCenter(),CONTACT);
            if (!worn) {
                worn=true;
                if (offhandDagger == null) player.getMainHandItem().hurtEnemy(mob,player);
                else offhandDagger.hurtAndBreak(1, player,
                        user -> user.broadcastBreakEvent(net.minecraft.world.InteractionHand.OFF_HAND));
                player.serverLevel().playSound(null,mob.blockPosition(),net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_STRONG,
                        net.minecraft.sounds.SoundSource.PLAYERS,1,1);
            }
        }
        return new Sample(target,hits);
    }

    private static double nearestHeight(double y, AABB box) {
        return net.minecraft.util.Mth.clamp(y, box.minY + .04, box.maxY - .04);
    }

    private static Vec3 clamp(Vec3 point,AABB box) {
        return new Vec3(Math.max(box.minX,Math.min(box.maxX,point.x)),
                Math.max(box.minY,Math.min(box.maxY,point.y)),
                Math.max(box.minZ,Math.min(box.maxZ,point.z)));
    }

    public static boolean claimRage(DamageSource source) {
        if (!(source instanceof StrikeDamage strike)) return true;
        if (strike.sweep.rage) return false;
        strike.sweep.rage=true;
        return true;
    }

    void finish(ServerPlayer player,String result) {
        finished=true;
        trace(player,result+" end="+player.position()+" displacement="+initial.distanceTo(player.position()));
        mark(player,player.position().add(0,.05,0),PATH);
    }

    private void trace(ServerPlayer player,String event) {
        if (TRACE) com.mojang.logging.LogUtils.getLogger().info("TOE_SWEEP player={} id={} move={} origin={} {}",
                player.getId(),tick,move,initial,event);
    }

    private static void mark(ServerPlayer player,Vec3 point,DustParticleOptions color) {
        if (DRAW) player.serverLevel().sendParticles(player,color,true,point.x,point.y,point.z,1,0,0,0,0);
    }

    private static final class StrikeDamage extends DamageSource {
        private final SwordSweep sweep;
        private final boolean bypass;
        private boolean landed;
        StrikeDamage(ServerPlayer player,SwordSweep sweep,boolean bypass) {
            super(player.damageSources().playerAttack(player).typeHolder(),player);
            this.sweep=sweep;
            this.bypass=bypass;
        }
        @Override public boolean is(TagKey<DamageType> tag) {
            return bypass && tag.equals(DamageTypeTags.BYPASSES_COOLDOWN) || super.is(tag);
        }
    }
}
