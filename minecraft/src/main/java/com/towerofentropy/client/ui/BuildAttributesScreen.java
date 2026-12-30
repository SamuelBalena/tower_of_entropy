package com.towerofentropy.client.ui;

import com.towerofentropy.rpg.BuildAttribute;
import com.towerofentropy.rpg.RpgNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class BuildAttributesScreen extends Screen {
    private final Screen parent;
    private final Button[] buttons = new Button[BuildAttribute.values().length];
    private int left, top, panelWidth, rowHeight;

    BuildAttributesScreen(Screen parent) {
        super(Component.translatable("toe.rpg.attributes"));
        this.parent = parent;
    }

    @Override protected void init() {
        panelWidth = CharacterTabs.panelWidth(width);
        rowHeight = Math.max(13, Math.min(21, (height - 76) / buttons.length));
        left = (width - panelWidth) / 2;
        top = Math.max(CharacterTabs.BAR_HEIGHT + 8, (height - 44 - rowHeight * buttons.length) / 2 + 8);
        for (var attribute : BuildAttribute.values()) {
            int index = attribute.ordinal();
            var button = new Button(left + panelWidth - 29, top + 29 + index * rowHeight, 18, rowHeight - 2,
                    Component.literal("+"), ignored -> RpgNetwork.allocate(index),
                    ignored -> Component.translatable("toe.rpg.build." + attribute.key())) {
                @Override protected void renderWidget(GuiGraphics gui, int x, int y, float partial) {
                    ArcaneGraphics.button(gui, getX(), getY(), getWidth(), getHeight(),
                            isHoveredOrFocused() && active, false, 1);
                    ArcaneSkin.centerText(gui, ArcaneFont.get(), getMessage(), getX() + getWidth() / 2,
                            getY() + (getHeight() - 8) / 2, active ? ArcaneTheme.IVORY : ArcaneTheme.MUTED);
                }
            };
            button.setTooltip(Tooltip.create(description(attribute)));
            buttons[index] = addRenderableWidget(button);
        }
    }

    @Override public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui);
        CharacterTabs.renderBar(gui, this, CharacterTabs.Tab.ATTRIBUTES, left, top, panelWidth, mouseX, mouseY);
        ArcaneGraphics.panel(gui, left, top, panelWidth, 37 + rowHeight * buttons.length, 1);
        var arcane = ArcaneFont.get();
        ArcaneSkin.centerText(gui, arcane, title, width / 2, top + 7, ArcaneTheme.IVORY);
        int points = ClientRpg.value("points");
        ArcaneSkin.centerText(gui, arcane, Component.translatable("toe.rpg.points", points), width / 2, top + 19, ArcaneTheme.MUTED);
        for (var attribute : BuildAttribute.values()) {
            int value = ClientRpg.value(attribute.key());
            int cap = ClientRpg.value(attribute.key() + "Cap");
            int row = buttons[attribute.ordinal()].getY() + (rowHeight - 9) / 2;
            buttons[attribute.ordinal()].active = points > 0 && value < cap;
            gui.drawString(arcane, Component.translatable("toe.rpg.build." + attribute.key()), left + 12, row, ArcaneTheme.IVORY, false);
            String score = value + " / " + cap;
            int scoreX=left + panelWidth - 36 - arcane.width(score);
            gui.drawString(arcane, score, scoreX, row, ArcaneTheme.MUTED, false);
            int textX=left+77;
            if(scoreX>textX+12) gui.drawString(arcane,arcane.plainSubstrByWidth(description(attribute).getString(),
                    scoreX-textX-8),textX,row,ArcaneTheme.IVORY,false);
        }
        super.render(gui, mouseX, mouseY, partialTick);
    }

    private static Component description(BuildAttribute attribute) {
        var role=ClientRpg.role();
        String key="toe.rpg.build."+attribute.key()+".d011";
        if ((attribute==BuildAttribute.CAPACITY || attribute==BuildAttribute.RECOVERY) && role!=null)
            key+="."+role.name().toLowerCase(java.util.Locale.ROOT);
        double value=ClientRpg.effect(attribute);
        if (attribute!=BuildAttribute.VIGOR && attribute!=BuildAttribute.CAPACITY) value*=100;
        return Component.translatable(key,AttributeDisplay.modifier(value));
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (CharacterTabs.handleClick(this, CharacterTabs.Tab.ATTRIBUTES, left, top, panelWidth, mx, my, button)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
