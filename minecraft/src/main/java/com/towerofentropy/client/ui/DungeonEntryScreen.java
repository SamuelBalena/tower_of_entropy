package com.towerofentropy.client.ui;

import com.towerofentropy.TowerOfEntropy;
import com.towerofentropy.dimensions.DungeonDifficulty;
import com.towerofentropy.dimensions.DungeonEntryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = TowerOfEntropy.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DungeonEntryScreen extends AbstractContainerScreen<DungeonEntryMenu> {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(DungeonEntryMenu.TYPE.get(), DungeonEntryScreen::new));
    }

    private DungeonEntryScreen(DungeonEntryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 242;
        imageHeight = 150;
    }

    @Override
    protected void init() {
        super.init();
        for (var difficulty : DungeonDifficulty.values()) {
            var name = Component.translatable("gui.towerofentropy.dungeon." + difficulty.id());
            var details = Component.translatable("gui.towerofentropy.dungeon.details",
                    menu.level(difficulty, -3), menu.level(difficulty, 3),
                    Component.translatable("gui.towerofentropy.dungeon.reward." + difficulty.id()));
            int id = difficulty.ordinal();
            addRenderableWidget(new Button(leftPos + 16, topPos + 33 + id * 35, imageWidth - 32, 30,
                    name, button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id),
                    narration -> Component.translatable("narration.button", name.copy().append(". ").append(details))) {
                @Override
                protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partial) {
                    int x = getX(), y = getY();
                    ArcaneGraphics.surface(gui, x, y, getWidth(), getHeight(), ArcaneTheme.PANEL,
                            isHoveredOrFocused() ? ArcaneTheme.SELECTION : ArcaneTheme.INNER_EDGE, 1);
                    var arcane = ArcaneFont.get();
                    gui.drawString(arcane, name, x + 9, y + 5, ArcaneTheme.IVORY, false);
                    gui.drawString(arcane, details, x + 9, y + 17, ArcaneTheme.MUTED, false);
                }
            });
        }
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partial, int mouseX, int mouseY) {
        ArcaneGraphics.surface(gui, leftPos, topPos, imageWidth, imageHeight,
                ArcaneTheme.BACKGROUND, ArcaneTheme.OUTER_EDGE, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        gui.drawString(ArcaneFont.get(), title, 16, 13, ArcaneTheme.IVORY, false);
    }
}
