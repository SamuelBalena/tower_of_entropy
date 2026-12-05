package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.RpgData;
import com.towerofentropy.rpg.RpgNetwork;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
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
        if (role() != null && mc.screen instanceof ChooseClass) mc.setScreen(null);
    }

    public static void mob(int id, int level, int rarity) { MOBS.put(id, new MobInfo(level, rarity)); }
    public static RpgData.Role role() { return state == null ? null : RpgData.role(state); }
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
                && !mc.player.isSpectator()) mc.setScreen(new ChooseClass());
    }

    private static final class ChooseClass extends Screen {
        private int selection = -1;
        private Button confirm;
        ChooseClass() { super(Component.translatable("toe.rpg.choose")); }

        @Override protected void init() {
            font = ArcaneFont.get();
            var roles = RpgData.Role.values();
            int start = width / 2 - 144;
            for (int i = 0; i < roles.length; i++) {
                int index = i;
                addRenderableWidget(new ClassButton(start + i * 98, height / 2 - 37, 92, ClientRpg.title(roles[i]), b -> {
                    selection = index;
                    confirm.active = true;
                }));
            }
            confirm = addRenderableWidget(new ClassButton(width / 2 - 53, height / 2 + 47, 106,
                    Component.translatable("toe.rpg.confirm"), b -> {
                b.active = false;
                RpgNetwork.choose(selection);
            }));
            confirm.active = selection >= 0;
        }

        @Override public boolean shouldCloseOnEsc() { return false; }
        @Override public boolean isPauseScreen() { return false; }
        @Override public void render(GuiGraphics gui, int x, int y, float partial) {
            gui.fill(0, 0, width, height, ArcaneTheme.alpha(ArcaneTheme.DEEP, .73f));
            var art = new ArcaneGraphics(gui,1);
            int cx = width / 2, cy = height / 2;
            art.panel(cx - 155, cy - 77, 310, 156);
            center(gui, title, cy - 62, ArcaneTheme.GOLD);
            if (selection >= 0) {
                String key = "toe.rpg." + RpgData.Role.values()[selection].name().toLowerCase(java.util.Locale.ROOT);
                center(gui, ClientRpg.title(RpgData.Role.values()[selection]), cy - 5, ArcaneTheme.GOLD);
                var stats = state == null ? new int[0] : state.getIntArray("preview"+selection);
                if (stats.length == 3) center(gui, Component.translatable("toe.rpg.preview",stats[0],stats[1],stats[2]), cy + 10, 0xE9DFCB);
                center(gui, Component.translatable(key + ".kit"), cy + 25, 0xE9DFCB);
            }
            super.render(gui, x, y, partial);
        }

        private void center(GuiGraphics gui, Component label, int y, int color) {

            gui.drawString(font, label, (width - font.width(label)) / 2, y, color, false);
        }

        private final class ClassButton extends Button {
            ClassButton(int x, int y, int w, Component text, OnPress press) {
                super(x, y, w, 20, text, press, DEFAULT_NARRATION);
            }
            @Override protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partial) {
                var art = new ArcaneGraphics(gui,active ? 1 : .55f);
                art.panel(getX(), getY(), getWidth(), getHeight());
                if (isHoveredOrFocused() && active) {
                    gui.fill(getX()+3,getY()+3,getX()+getWidth()-3,getY()+getHeight()-3,
                            ArcaneTheme.alpha(ArcaneTheme.SELECTION, .24f));
                }
                var label = getMessage();
                gui.drawString(font,label,getX()+(getWidth()-font.width(label))/2,getY()+6,
                        active ? ArcaneTheme.IVORY : ArcaneTheme.MUTED,false);
            }
        }
    }
}
