package com.towerofentropy.rpg;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class PlacedTimber extends SavedData {
    private final Set<Long> blocks=new HashSet<>();

    private static PlacedTimber load(CompoundTag tag) {
        var data=new PlacedTimber();
        for(long position:tag.getLongArray("blocks")) data.blocks.add(position);
        return data;
    }

    private static PlacedTimber of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PlacedTimber::load,PlacedTimber::new,"toe_placed_timber");
    }

    static boolean contains(ServerLevel level,BlockPos position) {
        return of(level).blocks.contains(position.asLong());
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("blocks",blocks.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void place(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player)
                || !ConnectedGathering.isTimber(event.getPlacedBlock())) return;
        var data=of(level);
        if(data.blocks.add(event.getPos().asLong())) data.setDirty();
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void breakBlock(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !ConnectedGathering.isTimber(event.getState())) return;
        var data=of(level);
        if(data.blocks.remove(event.getPos().asLong())) data.setDirty();
    }
}
