package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.RpgData;
import com.towerofentropy.rpg.RpgNetwork;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy", value=Dist.CLIENT)
public final class ClientRpg {
    private static CompoundTag state;
    private static int nextXp, capacity, shotCost;
    record MobInfo(int level, int rarity) {}
    private static final MobInfo UNKNOWN = new MobInfo(0, 0);
    private static final Map<Integer,MobInfo> MOBS = new HashMap<>();
    static MobInfo mobInfo(int id) { return MOBS.getOrDefault(id, UNKNOWN); }

    public static void accept(CompoundTag data, int required, int limit, int cost) {
        state = data;
        nextXp = required;
        capacity = limit;
        shotCost = cost;
        var mc = Minecraft.getInstance();
        if (role() != null && mc.screen instanceof ClassSelectionScreen) mc.setScreen(null);
    }

    public static void mob(int id, int level, int rarity) { MOBS.put(id, new MobInfo(level, rarity)); }
    public static RpgData.Role role() { return state == null ? null : RpgData.role(state); }
    static CompoundTag rawState() { return state == null ? new CompoundTag() : state; }
    public static boolean canShoot() { return amount("resource") >= shotCost; }
    static int value(String key) { return state == null ? 0 : state.getInt(key); }
    static float amount(String key) { return state == null ? 0 : state.getFloat(key); }
    static double effect(com.towerofentropy.rpg.BuildAttribute attribute) {
        return state==null ? 0 : state.getDouble(attribute.key()+"Effect");
    }
    static int nextXp() { return nextXp; }
    static int capacity() { return capacity; }
    static CompoundTag titles() { return state==null?new CompoundTag():state.getCompound("titles"); }
    static Component title(RpgData.Role role) { return Component.translatable("toe.rpg." + role.name().toLowerCase(java.util.Locale.ROOT)); }

    @SubscribeEvent public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        state = null;
        MOBS.clear();
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (mc.player.tickCount % 100 == 0) MOBS.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        if (state != null && role() == null && mc.screen == null && mc.player.isAlive()
                && !mc.player.isSpectator()) mc.setScreen(new ClassSelectionScreen());
    }

}
