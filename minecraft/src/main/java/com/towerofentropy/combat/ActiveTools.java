package com.towerofentropy.combat;

import com.towerofentropy.inventory.QuickSlots;
import com.towerofentropy.movement.WallSlide;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class ActiveTools {
    private record Action(BlockPos pos,int slot,ItemStack stack) {}
    private static final Map<Player,Action> ACTIVE = java.util.Collections.synchronizedMap(new IdentityHashMap<>());
    private static final ThreadLocal<Player> TOOL_USE = new ThreadLocal<>();
    private static java.util.function.Predicate<Player> clientBusy=player -> false;

    public static void setClientGuard(java.util.function.Predicate<Player> guard) { clientBusy=guard; }
    public static void clear(Player player) { if(player!=null) ACTIVE.remove(player); }

    public static <T> T withTool(Player player, java.util.function.Supplier<T> operation) {
        var previous=TOOL_USE.get();
        TOOL_USE.set(player);
        try {
            return operation.get();
        } finally {
            if(previous==null) TOOL_USE.remove();
            else TOOL_USE.set(previous);
        }
    }

    static ItemStack inHand(Player player) {
        return TOOL_USE.get()==player ? current(player) : ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void click(LeftClickBlock event) {
        Player player=event.getEntity();
        if(event.getAction()==LeftClickBlock.Action.ABORT || !eligible(player)) {
            clear(player);
            return;
        }
        if(event.getAction()!=LeftClickBlock.Action.START && event.getAction()!=LeftClickBlock.Action.CLIENT_HOLD) return;
        if(event.getUseItem()==net.minecraftforge.eventbus.api.Event.Result.DENY) { clear(player);return; }
        resolve(player,event.getPos());
    }

    public static boolean resolve(Player player,BlockPos pos) {
        if(!eligible(player) || !player.level().hasChunkAt(pos) || !player.canReach(pos,1.0)) { clear(player);return false; }
        var state=player.level().getBlockState(pos);
        int slot=slot(state);
        if(slot<0) { clear(player);return false; }
        var tool=player.getInventory().getItem(slot);
        if(tool.isEmpty() || !matches(slot,tool) ||
                (state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state))) {
            clear(player);
            return false;
        }
        var current=ACTIVE.get(player);
        if(current==null || current.stack()!=tool || !current.pos().equals(pos))
            ACTIVE.put(player,new Action(pos.immutable(),slot,tool));
        return true;
    }

    public static int slot(BlockState state) {
        if(state.is(BlockTags.MINEABLE_WITH_PICKAXE)) return QuickSlots.PICKAXE;
        if(state.is(BlockTags.MINEABLE_WITH_AXE)) return QuickSlots.AXE;
        if(state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return QuickSlots.SHOVEL;
        if(state.is(BlockTags.MINEABLE_WITH_HOE)) return QuickSlots.HOE;
        return -1;
    }
    private static boolean matches(int index,ItemStack stack) {
        return switch(index) {
            case QuickSlots.PICKAXE -> stack.getItem() instanceof PickaxeItem;
            case QuickSlots.AXE -> stack.getItem() instanceof AxeItem;
            case QuickSlots.SHOVEL -> stack.getItem() instanceof ShovelItem;
            case QuickSlots.HOE -> stack.getItem() instanceof HoeItem;
            default -> false;
        };
    }
    public static ItemStack current(Player player) {
        var action=ACTIVE.get(player);
        if(action==null || !eligible(player) || action.stack().isEmpty()
                || player.getInventory().getItem(action.slot())!=action.stack()) return ItemStack.EMPTY;
        return action.stack();
    }
    public static ItemStack forBlock(Player player,BlockState state) {
        var action=ACTIVE.get(player);
        return action!=null && slot(state)==action.slot()?current(player):ItemStack.EMPTY;
    }

    static int handSlot(Player player) {
        var action=ACTIVE.get(player);
        return action==null || inHand(player).isEmpty() ? player.getInventory().selected : action.slot();
    }

    @SubscribeEvent
    public static void till(RightClickBlock event) {
        var player=event.getEntity();
        if(!(player instanceof ServerPlayer server) || event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND
                || event.getUseItem()==net.minecraftforge.eventbus.api.Event.Result.DENY || !eligible(player)
                || com.towerofentropy.rpg.Gathering.active(server)
                || player.isShiftKeyDown() || !player.getInventory().getSelected().isEmpty()
                || !player.level().hasChunkAt(event.getPos()) || !player.canReach(event.getPos(),1.0)
                || !player.level().mayInteract(player,event.getPos())) return;
        var hoe=player.getInventory().getItem(QuickSlots.HOE);
        if(hoe.isEmpty() || !matches(QuickSlots.HOE,hoe)) return;
        ACTIVE.put(player,new Action(event.getPos().immutable(),QuickSlots.HOE,hoe));
        try {
            var result=withTool(player,()->hoe.useOn(new net.minecraft.world.item.context.UseOnContext(
                    player,event.getHand(),event.getHitVec())));
            if(result.consumesAction()) {
                event.setCancellationResult(result);
                event.setCanceled(true);
            }
        } finally {
            clear(player);
        }
    }

    private static boolean eligible(Player player) {
        if(!player.isAlive() || player.isSpectator() || player.isFallFlying() || player.isPassenger()
                || player.containerMenu!=player.inventoryMenu || player.isUsingItem()
                || EffectiveEquipment.blocksMining(player)) return false;
        if(player instanceof ServerPlayer server) {
            return !WallSlide.engaged(server) && !RollController.busy(server.getUUID());
        }
        return !clientBusy.test(player);
    }
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END) return;
        var player=event.player;
        var action=ACTIVE.get(player);
        if(action!=null && (current(player).isEmpty() || !player.level().hasChunkAt(action.pos())
                || player.level().getBlockState(action.pos()).isAir() || !player.canReach(action.pos(),1.0))) clear(player);
    }
    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if(event.getEntity() instanceof Player player) clear(player);
    }
    private ActiveTools() {}
}
