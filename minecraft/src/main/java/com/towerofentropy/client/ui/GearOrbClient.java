package com.towerofentropy.client.ui;

import com.towerofentropy.TowerOfEntropy;
import com.towerofentropy.rpg.GearOrbs;
import com.towerofentropy.rpg.GearOrbsNetwork;
import com.towerofentropy.rpg.GearOrbsRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side interaction and visual feedback for crafting orbs:
 * Right-click selects/arms an orb slot (without moving it to carried cursor);
 * Left-click applies the armed orb to an equipment slot via server-authoritative packet.
 */
@Mod.EventBusSubscriber(modid = TowerOfEntropy.MOD_ID, value = Dist.CLIENT)
public final class GearOrbClient {
    private static int armedContainerId = -1;
    private static int armedDisplaySlotIndex = -1;
    private static int armedServerSlotIndex = -1;

    private static Component toastText = Component.empty();
    private static boolean toastSuccess;
    private static int toastTicks;

    private GearOrbClient() {}

    public static void clearArmed() {
        armedContainerId = -1;
        armedDisplaySlotIndex = -1;
        armedServerSlotIndex = -1;
    }

    public static void onFeedback(boolean success, String messageKey, String arg, boolean keepArmed) {
        if (messageKey != null && !messageKey.isEmpty()) {
            toastText = (arg != null && !arg.isEmpty())
                    ? Component.translatable(messageKey, arg)
                    : Component.translatable(messageKey);
            toastSuccess = success;
            toastTicks = 50; // ~2.5s
        }
        if (!keepArmed) {
            clearArmed();
        }
    }

    private static void showLocalWarning(String key) {
        toastText = Component.translatable(key);
        toastSuccess = false;
        toastTicks = 50;
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.1f, 0.45f));
    }

    private static void playSelectSound() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.get(), 1.35f, 0.4f));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && toastTicks > 0) {
            toastTicks--;
        }
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        clearArmed();
    }

    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (armedDisplaySlotIndex < 0) return;
        if (!(event.getScreen() instanceof AbstractContainerScreen<?>)) return;
        if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE) {
            clearArmed();
            playSelectSound();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        var mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        int button = event.getButton();
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT && button != GLFW.GLFW_MOUSE_BUTTON_RIGHT) return;

        // Do not interfere when player is carrying an item on the vanilla cursor
        if (!screen.getMenu().getCarried().isEmpty()) {
            clearArmed();
            return;
        }

        Slot hovered = screen.getSlotUnderMouse();
        boolean isCreative = screen instanceof CreativeModeInventoryScreen;
        boolean creativeInventoryOpen = !isCreative || ((CreativeModeInventoryScreen) screen).isInventoryOpen();

        // Validate current armed state against current screen
        if (armedDisplaySlotIndex >= 0) {
            Slot armedSlot = resolveArmedDisplaySlot(screen);
            if (armedSlot == null || armedSlot.getItem().isEmpty()
                    || !(armedSlot.getItem().getItem() instanceof GearOrbs.OrbItem)) {
                clearArmed();
            }
        }

        // Case 1: No orb currently armed
        if (armedDisplaySlotIndex < 0) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && !Screen.hasShiftDown()
                    && hovered != null && hovered.getItem().getItem() instanceof GearOrbs.OrbItem) {
                if (isCreative && !creativeInventoryOpen) {
                    showLocalWarning(GearOrbsRules.FAIL_CREATIVE_TAB);
                    event.setCanceled(true);
                    return;
                }
                int serverSlot = mapToServerSlotIndex(screen, player, hovered);
                if (serverSlot < 0) {
                    showLocalWarning(GearOrbsRules.FAIL_SLOT);
                    event.setCanceled(true);
                    return;
                }
                armedContainerId = serverContainerId(screen, player);
                armedDisplaySlotIndex = hovered.index;
                armedServerSlotIndex = serverSlot;
                playSelectSound();
                event.setCanceled(true);
            }
            return;
        }

        // Case 2: An orb IS currently armed
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            if (hovered != null && hovered.getItem().getItem() instanceof GearOrbs.OrbItem) {
                if (hovered.index == armedDisplaySlotIndex) {
                    clearArmed();
                    playSelectSound();
                } else {
                    int serverSlot = mapToServerSlotIndex(screen, player, hovered);
                    if (serverSlot >= 0) {
                        armedContainerId = serverContainerId(screen, player);
                        armedDisplaySlotIndex = hovered.index;
                        armedServerSlotIndex = serverSlot;
                        playSelectSound();
                    } else {
                        clearArmed();
                    }
                }
            } else {
                // Right-click on empty slot or non-orb item cancels selection without splitting stack
                clearArmed();
                playSelectSound();
            }
            event.setCanceled(true);
            return;
        }

        // Left-click while armed
        if (hovered == null || hovered.getItem().isEmpty()) {
            clearArmed();
            playSelectSound();
            event.setCanceled(true);
            return;
        }
        if (hovered.index == armedDisplaySlotIndex) {
            // Clicking the armed orb itself with left-click cancels selection safely
            clearArmed();
            playSelectSound();
            event.setCanceled(true);
            return;
        }
        if (isCreative && !creativeInventoryOpen) {
            clearArmed();
            showLocalWarning(GearOrbsRules.FAIL_CREATIVE_TAB);
            event.setCanceled(true);
            return;
        }
        int targetServerSlot = mapToServerSlotIndex(screen, player, hovered);
        if (targetServerSlot < 0 || hovered instanceof ResultSlot) {
            showLocalWarning(GearOrbsRules.FAIL_SLOT);
            event.setCanceled(true);
            return;
        }
        GearOrbsNetwork.sendApply(armedContainerId, armedServerSlotIndex, targetServerSlot);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onScreenRenderPost(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        GuiGraphics gui = event.getGuiGraphics();
        Font font = ArcaneFont.get();
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();
        int width = screen.getXSize();

        Slot armedSlot = resolveArmedDisplaySlot(screen);
        GearOrbs.OrbItem armedOrb = null;
        ItemStack armedStack = ItemStack.EMPTY;
        if (armedSlot != null && armedSlot.getItem().getItem() instanceof GearOrbs.OrbItem orb) {
            armedOrb = orb;
            armedStack = armedSlot.getItem();
        } else if (armedDisplaySlotIndex >= 0) {
            clearArmed();
        }

        gui.pose().pushPose();
        gui.pose().translate(0, 0, 350);

        if (armedOrb != null) {
            // 1. Highlight armed orb slot with glowing border + top-left checkmark
            int sx = left + armedSlot.x;
            int sy = top + armedSlot.y;
            int borderColor = orbHighlightColor(armedOrb);
            drawSlotOutline(gui, sx - 1, sy - 1, 18, 18, borderColor);
            gui.fill(sx, sy, sx + 16, sy + 16, (borderColor & 0x00FFFFFF) | 0x26000000);
            // Small dark badge + bright checkmark in top-left corner (keeps stack count in bottom-right clear)
            gui.fill(sx, sy, sx + 7, sy + 7, 0xCC171310);
            gui.drawString(font, "✓", sx + 1, sy, 0xFF66FF88, false);

            // 2. Hover preview outline on target slot (green = eligible, red = ineligible)
            Slot hovered = screen.getSlotUnderMouse();
            if (hovered != null && hovered.index != armedSlot.index && !hovered.getItem().isEmpty()) {
                boolean valid = !(hovered instanceof ResultSlot)
                        && GearOrbs.checkEligibility(armedOrb, hovered.getItem()).allowed();
                int hx = left + hovered.x;
                int hy = top + hovered.y;
                int hc = valid ? 0xFF4CD964 : 0xFFE5534B;
                drawSlotOutline(gui, hx - 1, hy - 1, 18, 18, hc);
                gui.fill(hx, hy, hx + 16, hy + 16, (hc & 0x00FFFFFF) | 0x24000000);
            }

            // 3. Compact armed status bar above the container
            Component barText = Component.translatable("toe.orb.armed_bar",
                    armedStack.getHoverName().getString(), armedStack.getCount());
            int barW = Math.min(screen.width - 16, font.width(barText) + 14);
            int barX = Math.max(8, left + (width - barW) / 2);
            int barY = Math.max(4, top - 16);
            gui.fill(barX, barY, barX + barW, barY + 13, 0xEB171310);
            drawSlotOutline(gui, barX, barY, barW, 13, 0xFFC2A578);
            gui.drawCenteredString(font, barText, barX + barW / 2, barY + 3, 0xFFEAD9B7);
        }

        // 4. High-Z toast feedback banner visible inside inventory
        if (toastTicks > 0 && !toastText.getString().isEmpty()) {
            int tw = Math.min(screen.width - 16, font.width(toastText) + 18);
            int tx = Math.max(8, left + (width - tw) / 2);
            int ty = Math.max(armedOrb != null ? 20 : 6, top - (armedOrb != null ? 32 : 18));
            int border = toastSuccess ? 0xFF5BD475 : 0xFFE05A4F;
            int textColor = toastSuccess ? 0xFFD9FFE2 : 0xFFFFD6D2;
            gui.fill(tx, ty, tx + tw, ty + 14, 0xF0171310);
            drawSlotOutline(gui, tx, ty, tw, 14, border);
            gui.drawCenteredString(font, toastText, tx + tw / 2, ty + 3, textColor);
        }

        gui.pose().popPose();
    }

    private static Slot resolveArmedDisplaySlot(AbstractContainerScreen<?> screen) {
        if (armedDisplaySlotIndex < 0) return null;
        var slots = screen.getMenu().slots;
        if (armedDisplaySlotIndex >= slots.size()) return null;
        return slots.get(armedDisplaySlotIndex);
    }

    private static int serverContainerId(AbstractContainerScreen<?> screen, Player player) {
        if (screen instanceof CreativeModeInventoryScreen) {
            return player.inventoryMenu.containerId;
        }
        return screen.getMenu().containerId;
    }

    /**
     * Maps a displayed slot to the authoritative server menu slot index.
     * Handles {@link CreativeModeInventoryScreen.SlotWrapper} by matching container + containerSlot
     * against {@code player.inventoryMenu.slots}.
     */
    private static int mapToServerSlotIndex(AbstractContainerScreen<?> screen, Player player, Slot displaySlot) {
        if (screen instanceof CreativeModeInventoryScreen creative) {
            if (!creative.isInventoryOpen()) return -1;
            for (Slot real : player.inventoryMenu.slots) {
                if (real instanceof ResultSlot) continue;
                if (real.container == displaySlot.container
                        && real.getContainerSlot() == displaySlot.getContainerSlot()) {
                    return real.index;
                }
            }
            return -1;
        }
        return displaySlot.index;
    }

    private static int orbHighlightColor(GearOrbs.OrbItem orb) {
        return switch (orb.orbLevel) {
            case I -> 0xFFD6A86E;
            case II -> 0xFF7FD4FF;
            case III -> 0xFFFFD866;
        };
    }

    private static void drawSlotOutline(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y, x + 1, y + h, color);
        gui.fill(x + w - 1, y, x + w, y + h, color);
    }
}
