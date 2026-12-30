package com.towerofentropy.rpg;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Client <-> Server channel for right-click-select / left-click-apply crafting orbs. */
public final class GearOrbsNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("towerofentropy", "gear_orbs"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private GearOrbsNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(ApplyOrbRequest.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ApplyOrbRequest::encode)
                .decoder(ApplyOrbRequest::decode)
                .consumerMainThread(ApplyOrbRequest::handle)
                .add();
        CHANNEL.messageBuilder(OrbFeedback.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OrbFeedback::encode)
                .decoder(OrbFeedback::decode)
                .consumerMainThread(OrbFeedback::handle)
                .add();
    }

    public static void sendApply(int containerId, int orbSlotIndex, int targetSlotIndex) {
        CHANNEL.sendToServer(new ApplyOrbRequest(containerId, orbSlotIndex, targetSlotIndex));
    }

    public static void sendFeedback(ServerPlayer player, boolean success, String messageKey, String arg, boolean keepArmed) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new OrbFeedback(success, messageKey == null ? "" : messageKey, arg == null ? "" : arg, keepArmed));
    }

    public record ApplyOrbRequest(int containerId, int orbSlotIndex, int targetSlotIndex) {
        static void encode(ApplyOrbRequest msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.containerId);
            buf.writeVarInt(msg.orbSlotIndex);
            buf.writeVarInt(msg.targetSlotIndex);
        }

        static ApplyOrbRequest decode(FriendlyByteBuf buf) {
            return new ApplyOrbRequest(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        static void handle(ApplyOrbRequest msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                GearOrbs.handleApplyRequest(player, msg.containerId, msg.orbSlotIndex, msg.targetSlotIndex);
            }
            ctx.get().setPacketHandled(true);
        }
    }

    public record OrbFeedback(boolean success, String messageKey, String arg, boolean keepArmed) {
        static void encode(OrbFeedback msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.success);
            buf.writeUtf(msg.messageKey, 128);
            buf.writeUtf(msg.arg, 128);
            buf.writeBoolean(msg.keepArmed);
        }

        static OrbFeedback decode(FriendlyByteBuf buf) {
            return new OrbFeedback(buf.readBoolean(), buf.readUtf(128), buf.readUtf(128), buf.readBoolean());
        }

        static void handle(OrbFeedback msg, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.towerofentropy.client.ui.GearOrbClient.onFeedback(msg.success, msg.messageKey, msg.arg, msg.keepArmed));
            ctx.get().setPacketHandled(true);
        }
    }
}
