package com.towerofentropy.rpg;

import com.towerofentropy.combat.ActiveTools;
import com.towerofentropy.combat.EffectiveEquipment;
import com.towerofentropy.combat.RollController;
import com.towerofentropy.inventory.QuickSlots;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class Gathering {
    private record Cycle(int id,ServerLevel level,BlockPos pos,BlockState state,int slot,
                         ItemStack tool,Vec3 origin,long end,int duration) {}
    private record Progress(ServerLevel level,BlockState state,float work,long tick) {}
    private static final Map<UUID,Cycle> ACTIVE=new HashMap<>();
    private static final Map<UUID,LinkedHashMap<BlockPos,Progress>> WORK=new HashMap<>();
    private static int sequence;
    public static final boolean TRACE=Boolean.getBoolean("toe.gathering.trace");
    static void trace(ServerLevel level,int id,String stage,Object detail) {
        if(TRACE) com.mojang.logging.LogUtils.getLogger().info("Gather server id={} tick={} ms={} stage={} detail={}",
                id,level.getGameTime(),System.nanoTime()/1_000_000,stage,detail);
    }
    private Gathering() {}

    public static boolean active(ServerPlayer p) { return ACTIVE.containsKey(p.getUUID()); }
    public static int duration(int slot) {
        return slot==QuickSlots.PICKAXE ? RpgConfig.PICK_TICKS.get() : RpgConfig.TOOL_TICKS.get();
    }
    public static void request(ServerPlayer p,BlockPos pos,Direction face) {
        if(active(p)) return;
        var level=p.serverLevel();
        int id=++sequence;
        if(id==0) id=++sequence;
        trace(level,id,"request",pos);
        var hit=eligible(p)?accessibleHit(p,pos):null;
        if(hit==null || !ActiveTools.resolve(p,pos)) {
            RpgNetwork.gathering(p,0,0,0);
            return;
        }
        var state=level.getBlockState(pos);
        int slot=ActiveTools.slot(state), length=duration(slot);
        var tool=ActiveTools.current(p);
        if(tool.isEmpty() || state.getDestroySpeed(level,pos)<0) {
            ActiveTools.clear(p);
            RpgNetwork.gathering(p,0,0,0);
            return;
        }
        double skill=slot==QuickSlots.PICKAXE?Titles.bonus(p,Titles.Title.NOVICE_MINER)+Titles.bonus(p,Titles.Title.MASTER_MINER):
                slot==QuickSlots.AXE?Titles.bonus(p,Titles.Title.WOODCUTTER):0;
        length=Math.max(4,(int)Math.round(length*RpgConfig.GATHERING_DURATION_SCALE.get()
                /(1+Math.min(.35,GearRolls.value(tool,GearRolls.Stat.GATHER)+skill))));
        trace(level,id,"target_and_tool",slot);
        long end=level.getGameTime()+length;
        p.setSprinting(false);
        RpgNetwork.gathering(p,id,slot,length);
        trace(level,id,"animation_start_duration_ticks",length);
        ACTIVE.put(p.getUUID(),new Cycle(id,level,pos.immutable(),state,slot,tool,p.position(),end,length));
    }

    private static boolean eligible(ServerPlayer p) {
        return p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&p.onGround()&&!p.isPassenger()
                &&!p.isUsingItem()&&!p.isFallFlying()&&!p.isInWaterOrBubble()&&!p.onClimbable()
                &&p.containerMenu==p.inventoryMenu&&!EffectiveEquipment.blocksMining(p)
                &&!RollController.busy(p.getUUID())&&!com.towerofentropy.movement.WallSlide.engaged(p);
    }
    private static boolean permitted(ServerPlayer p,BlockPos pos) {
        var level=p.serverLevel();
        return !level.isOutsideBuildHeight(pos)&&level.hasChunkAt(pos)&&level.getWorldBorder().isWithinBounds(pos)
                &&level.mayInteract(p,pos)&&!p.blockActionRestricted(level,pos,p.gameMode.getGameModeForPlayer());
    }
    private static BlockHitResult accessibleHit(ServerPlayer p,BlockPos pos) {
        var level=p.serverLevel();
        if(!permitted(p,pos)||!p.canReach(pos,0)) return null;
        var ray=level.clip(new ClipContext(p.getEyePosition(),Vec3.atCenterOf(pos),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
        return ray.getType()==HitResult.Type.BLOCK&&ray.getBlockPos().equals(pos)?ray:null;
    }
    public static void cancel(ServerPlayer p) {
        if(ACTIVE.remove(p.getUUID())!=null) {
            ActiveTools.clear(p);
            RpgNetwork.gathering(p,0,0,0);
        }
    }
    @SubscribeEvent
    public static void vanilla(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.isCreative()) return;
        if (active(p)) {
            event.setCanceled(true);
        } else if (ActiveTools.resolve(p,event.getPos())) {
            event.setCanceled(true);
            ActiveTools.clear(p);
        }
    }
    @SubscribeEvent public static void hurt(LivingHurtEvent e) {
        if(e.getEntity() instanceof ServerPlayer p && e.getAmount()>0) cancel(p);
    }
    @SubscribeEvent public static void change(PlayerEvent.PlayerChangedDimensionEvent e) {
        if(e.getEntity() instanceof ServerPlayer p){ cancel(p); WORK.remove(p.getUUID()); }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        ACTIVE.remove(e.getEntity().getUUID());WORK.remove(e.getEntity().getUUID());
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)) return;
        var cycle=ACTIVE.get(p.getUUID());
        if(cycle==null) return;
        if(!eligible(p)||p.level()!=cycle.level||p.position().distanceToSqr(cycle.origin)>.16
                ||p.getInventory().getItem(cycle.slot)!=cycle.tool||cycle.tool.isEmpty()
                ||!cycle.level.hasChunkAt(cycle.pos)||!cycle.level.getBlockState(cycle.pos).is(cycle.state.getBlock())) {
            cancel(p);
            return;
        }
        if(p.level().getGameTime()<cycle.end) return;
        try {
            trace(cycle.level,cycle.id,"logical_end",p.level().getGameTime()-cycle.end);
            if(accessibleHit(p,cycle.pos)!=null) ActiveTools.withTool(p,()->{
                commit(p,cycle);
                return null;
            });
        }
        finally {
            ACTIVE.remove(p.getUUID());
            ActiveTools.clear(p);
            RpgNetwork.gathering(p,0,0,0);
            trace(cycle.level,cycle.id,"released",cycle.pos);
        }
    }
    private static void commit(ServerPlayer p,Cycle cycle) {
        var work=WORK.computeIfAbsent(p.getUUID(),ignored->new LinkedHashMap<>());
        var state = cycle.level.getBlockState(cycle.pos);
        if (advance(p, cycle, cycle.pos, state, work, cycle.level.getGameTime())) {
            var plan=cycle.slot==QuickSlots.AXE && cycle.tool.isCorrectToolForDrops(state)
                    ? ConnectedGathering.resolve(cycle.level,cycle.pos,state,cycle.slot) : null;
            var placed=RpgData.data(p).getCompound("titles").getCompound("placed");
            boolean fell=plan!=null && plan.mode()==ConnectedGathering.Mode.TREE
                    && plan.blocks().keySet().stream().allMatch(pos->permitted(p,pos) && !placed.contains(Titles.placedKey(p,pos)));
            if (!destroy(p, cycle, cycle.pos, state, work, true) || !fell) return;
            for(var entry:plan.blocks().entrySet()) {
                var position=entry.getKey();
                if(position.equals(cycle.pos)) continue;
                if(cycle.tool.isEmpty() || !permitted(p,position)
                        || !cycle.level.getBlockState(position).is(entry.getValue())) break;
                if(!destroy(p,cycle,position,cycle.level.getBlockState(position),work,false)) break;
            }
        }
    }

    private static boolean advance(ServerPlayer p,Cycle cycle,BlockPos pos,BlockState state,
                                   LinkedHashMap<BlockPos,Progress> work,long now) {
        float contribution=state.getDestroyProgress(p,cycle.level,pos)*duration(cycle.slot)*RpgConfig.GATHERING_WORK.get().floatValue();
        if(!(contribution>0)) return false;
        var saved=work.remove(pos);
        if(saved!=null&&saved.level==cycle.level&&saved.state.is(state.getBlock())&&now-saved.tick<=600)
            contribution+=saved.work;
        trace(cycle.level,cycle.id,"progress",contribution);
        if(contribution>=1) return true;
        work.put(pos,new Progress(cycle.level,state,contribution,now));
        if(pos.equals(cycle.pos)) crack(p,pos,Math.min(9,(int)(contribution*10)));
        if(work.size()>128) work.remove(work.keySet().iterator().next());
        return false;
    }

    private static boolean destroy(ServerPlayer p,Cycle cycle,BlockPos pos,BlockState state,
                                   LinkedHashMap<BlockPos,Progress> work,boolean effects) {
        work.remove(pos);
        if(pos.equals(cycle.pos)) crack(p,pos,-1);
        if(!p.gameMode.destroyBlock(pos)) return false;
        if(cycle.tool.isCorrectToolForDrops(state)) Titles.gathered(p,pos,state,cycle.tool);
        trace(cycle.level,cycle.id,"broken_and_drops",pos);
        if(effects) cycle.level.levelEvent(2001,pos,net.minecraft.world.level.block.Block.getId(state));
        // The next held request must see the new block before the completion acknowledgement.
        p.connection.send(new ClientboundBlockUpdatePacket(cycle.level,pos));
        trace(cycle.level,cycle.id,"block_sync_sent",pos);
        return true;
    }

    private static void crack(ServerPlayer p,BlockPos pos,int stage) {
        p.connection.send(new ClientboundBlockDestructionPacket(~p.getId(),pos,stage));
    }
}
