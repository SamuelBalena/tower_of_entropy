package com.towerofentropy.rpg;

import com.towerofentropy.inventory.AccessoryRules;
import com.towerofentropy.inventory.AccessoryStorage;
import com.towerofentropy.inventory.QuickCraftMenu;
import java.util.function.Supplier;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Client <-> Server channel for the 7-tab Character UI (Status snapshot, 4 Accessories, QuickCraft). */
public final class CharacterUiNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("towerofentropy", "character_ui"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private CharacterUiNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(RequestStatus.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> {}).decoder(b -> new RequestStatus())
                .consumerMainThread(RequestStatus::handle).add();
        CHANNEL.messageBuilder(SyncStatus.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncStatus::encode).decoder(SyncStatus::decode)
                .consumerMainThread(SyncStatus::handle).add();
        CHANNEL.messageBuilder(SwapAccessory.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> b.writeVarInt(m.slotIndex)).decoder(b -> new SwapAccessory(b.readVarInt()))
                .consumerMainThread(SwapAccessory::handle).add();
        CHANNEL.messageBuilder(SyncAccessories.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncAccessories::encode).decoder(SyncAccessories::decode)
                .consumerMainThread(SyncAccessories::handle).add();
        CHANNEL.messageBuilder(OpenCraftTab.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> {}).decoder(b -> new OpenCraftTab())
                .consumerMainThread(OpenCraftTab::handle).add();
        CHANNEL.messageBuilder(QuickCraftAction.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(QuickCraftAction::encode).decoder(QuickCraftAction::decode)
                .consumerMainThread(QuickCraftAction::handle).add();
    }

    public static void requestStatus() { CHANNEL.sendToServer(new RequestStatus()); }
    public static void swapAccessory(int slotIndex) { CHANNEL.sendToServer(new SwapAccessory(slotIndex)); }
    public static void openCraftTab() { CHANNEL.sendToServer(new OpenCraftTab()); }
    public static void sendQuickCraft(ResourceLocation recipeId, boolean craftOne) {
        CHANNEL.sendToServer(new QuickCraftAction(recipeId, craftOne));
    }

    public static void syncStatus(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncStatus(CharacterStatusServer.build(player)));
    }

    public static void syncAccessories(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncAccessories(AccessoryStorage.load(player)));
    }

    public record RequestStatus() {
        static void handle(RequestStatus msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) {
                syncStatus(sp);
                syncAccessories(sp);
            }
            ctx.get().setPacketHandled(true);
        }
    }

    public record SwapAccessory(int slotIndex) {
        static void handle(SwapAccessory msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null && AccessoryStorage.swapWithCarried(sp, msg.slotIndex)) {
                RpgEvents.refreshBuild(sp, RpgData.data(sp));
                syncAccessories(sp);
                syncStatus(sp);
            }
            ctx.get().setPacketHandled(true);
        }
    }

    public record OpenCraftTab() {
        static void handle(OpenCraftTab msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) QuickCraftMenu.openFor(sp);
            ctx.get().setPacketHandled(true);
        }
    }

    public record QuickCraftAction(ResourceLocation recipeId, boolean craftOne) {
        static void encode(QuickCraftAction m, FriendlyByteBuf b) { b.writeResourceLocation(m.recipeId); b.writeBoolean(m.craftOne); }
        static QuickCraftAction decode(FriendlyByteBuf b) { return new QuickCraftAction(b.readResourceLocation(), b.readBoolean()); }
        static void handle(QuickCraftAction msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sp = ctx.get().getSender();
            if (sp != null) QuickCraftMenu.handleQuickCraft(sp, msg.recipeId, msg.craftOne);
            ctx.get().setPacketHandled(true);
        }
    }

    public record SyncAccessories(NonNullList<ItemStack> items) {
        static void encode(SyncAccessories m, FriendlyByteBuf b) {
            for (int i = 0; i < AccessoryRules.COUNT; i++) b.writeItem(i < m.items.size() ? m.items.get(i) : ItemStack.EMPTY);
        }
        static SyncAccessories decode(FriendlyByteBuf b) {
            NonNullList<ItemStack> list = NonNullList.withSize(AccessoryRules.COUNT, ItemStack.EMPTY);
            for (int i = 0; i < AccessoryRules.COUNT; i++) list.set(i, b.readItem());
            return new SyncAccessories(list);
        }
        static void handle(SyncAccessories msg, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.towerofentropy.client.ui.CharacterUiClient.setAccessories(msg.items));
            ctx.get().setPacketHandled(true);
        }
    }

    public record SyncStatus(CharacterStatusCalculator.StatusSnapshot snapshot) {
        static void encode(SyncStatus m, FriendlyByteBuf b) {
            var s = m.snapshot;
            b.writeUtf(s.roleKey(), 32);
            b.writeVarInt(s.level()); b.writeVarInt(s.xp()); b.writeVarInt(s.nextXp()); b.writeVarInt(s.freePoints());
            b.writeVarInt(s.str()); b.writeVarInt(s.dex()); b.writeVarInt(s.intel());
            b.writeDouble(s.meleePhysical()); b.writeDouble(s.rangedPhysical()); b.writeDouble(s.magicDamage());
            b.writeDouble(s.fireDamage()); b.writeDouble(s.iceDamage()); b.writeDouble(s.lightningDamage()); b.writeDouble(s.necroticDamage());
            b.writeDouble(s.bleedChance()); b.writeDouble(s.bleedDamage()); b.writeDouble(s.venomChance()); b.writeDouble(s.venomDamage());
            b.writeDouble(s.critChance()); b.writeDouble(s.critDamage()); b.writeDouble(s.meleeAttackSpeed()); b.writeDouble(s.bowAttackSpeed());
            b.writeDouble(s.physicalPen()); b.writeDouble(s.elementalPen());
            b.writeDouble(s.health()); b.writeDouble(s.maxHealth()); b.writeDouble(s.resource()); b.writeDouble(s.maxResource()); b.writeDouble(s.resourceRegen());
            b.writeDouble(s.armor()); b.writeDouble(s.shield()); b.writeDouble(s.maxShield()); b.writeDouble(s.evasion());
            b.writeDouble(s.fireResist()); b.writeDouble(s.iceResist()); b.writeDouble(s.lightningResist()); b.writeDouble(s.necroticResist());
            b.writeDouble(s.moveSpeedBonus()); b.writeDouble(s.harvestBonus()); b.writeDouble(s.xpBonus()); b.writeDouble(s.durabilitySave()); b.writeDouble(s.luck());
        }
        static SyncStatus decode(FriendlyByteBuf b) {
            return new SyncStatus(new CharacterStatusCalculator.StatusSnapshot(
                    b.readUtf(32), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                    b.readVarInt(), b.readVarInt(), b.readVarInt(),
                    b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble()));
        }
        static void handle(SyncStatus msg, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.towerofentropy.client.ui.CharacterUiClient.setStatus(msg.snapshot));
            ctx.get().setPacketHandled(true);
        }
    }
}
