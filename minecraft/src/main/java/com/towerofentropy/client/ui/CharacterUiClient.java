package com.towerofentropy.client.ui;

import com.towerofentropy.TowerOfEntropy;
import com.towerofentropy.inventory.AccessoryRules;
import com.towerofentropy.inventory.QuickCraftMenu;
import com.towerofentropy.rpg.CharacterStatusCalculator;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-side state holder for the 7-tab Character UI (Status snapshot + 4 synced accessories). */
@Mod.EventBusSubscriber(modid = TowerOfEntropy.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CharacterUiClient {
    private static volatile CharacterStatusCalculator.StatusSnapshot status =
            CharacterStatusCalculator.StatusSnapshot.empty();
    private static volatile NonNullList<ItemStack> accessories =
            NonNullList.withSize(AccessoryRules.COUNT, ItemStack.EMPTY);

    private CharacterUiClient() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(QuickCraftMenu.TYPE.get(), QuickCraftScreen::new));
    }

    public static void setStatus(CharacterStatusCalculator.StatusSnapshot incoming) {
        status = incoming == null ? CharacterStatusCalculator.StatusSnapshot.empty() : incoming;
    }

    public static CharacterStatusCalculator.StatusSnapshot status() {
        return status;
    }

    public static void setAccessories(NonNullList<ItemStack> incoming) {
        NonNullList<ItemStack> copy = NonNullList.withSize(AccessoryRules.COUNT, ItemStack.EMPTY);
        if (incoming != null) {
            for (int i = 0; i < Math.min(AccessoryRules.COUNT, incoming.size()); i++) {
                copy.set(i, incoming.get(i).copy());
            }
        }
        accessories = copy;
    }

    public static ItemStack accessory(int index) {
        if (index < 0 || index >= accessories.size()) return ItemStack.EMPTY;
        return accessories.get(index);
    }
}
