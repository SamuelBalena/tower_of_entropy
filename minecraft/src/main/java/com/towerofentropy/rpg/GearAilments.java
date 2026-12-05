package com.towerofentropy.rpg;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
final class GearAilments {
    private record Effect(UUID owner,float damage,long expires,long next) {}
    private static final Map<LivingEntity,Effect[]> ACTIVE=new IdentityHashMap<>();
    private GearAilments(){}

    static void apply(ServerPlayer owner,LivingEntity victim) {
        update(owner,victim,0,GearRolls.total(owner,GearRolls.Stat.VENOM));
        update(owner,victim,1,GearRolls.total(owner,GearRolls.Stat.BLEED));
    }
    private static void update(ServerPlayer owner,LivingEntity victim,int type,double damage) {
        if(damage<=0 || victim==owner || ACTIVE.size()>=512 && !ACTIVE.containsKey(victim)) return;
        var effects=ACTIVE.computeIfAbsent(victim,key->new Effect[2]);
        long now=victim.level().getGameTime();
        var old=effects[type];
        if (old!=null && old.damage()>damage && old.expires()>now) return;
        effects[type]=new Effect(owner.getUUID(),(float)Math.min(2,damage),now+100,old==null?now+20:old.next());
    }
    static final class Periodic extends DamageSource {
        final int kind;
        Periodic(ServerPlayer owner,int kind) {
            super(owner.damageSources().thrown(owner,owner).typeHolder(),owner);
            this.kind=kind;
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        var it=ACTIVE.entrySet().iterator();
        while(it.hasNext()) {
            var entry=it.next();
            var victim=entry.getKey();
            if(!victim.isAlive() || victim.isRemoved() || !(victim.level() instanceof net.minecraft.server.level.ServerLevel level)) {
                it.remove();continue;
            }
            long now=level.getGameTime();
            for(int i=0;i<2;i++) {
                var effect=entry.getValue()[i];
                if(effect==null) continue;
                if(now>effect.expires()) {entry.getValue()[i]=null;continue;}
                if(now<effect.next())continue;
                var owner=level.getServer().getPlayerList().getPlayer(effect.owner());
                if(owner!=null && owner.level()==level) victim.hurt(new Periodic(owner,i),effect.damage());
                entry.getValue()[i]=new Effect(effect.owner(),effect.damage(),effect.expires(),now+20);
            }
            if(entry.getValue()[0]==null && entry.getValue()[1]==null) it.remove();
        }
    }
    @SubscribeEvent public static void stop(net.minecraftforge.event.server.ServerStoppedEvent event){ACTIVE.clear();}
}
