package com.towerofentropy.rpg;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.function.Supplier;

public final class PassiveTreeNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("towerofentropy", "passive_tree"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private PassiveTreeNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(ActionPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ActionPacket::encode)
                .decoder(ActionPacket::decode)
                .consumerMainThread(ActionPacket::handle)
                .add();
    }

    public static void allocate(String nodeId) {
        CHANNEL.sendToServer(new ActionPacket(nodeId, false, false));
    }

    public static void refund(String nodeId) {
        CHANNEL.sendToServer(new ActionPacket(nodeId, true, false));
    }

    public static void refundAll() {
        CHANNEL.sendToServer(new ActionPacket("", false, true));
    }

    public record ActionPacket(String nodeId, boolean refund, boolean refundAll) {
        void encode(FriendlyByteBuf buf) {
            buf.writeUtf(nodeId == null ? "" : nodeId, 64);
            buf.writeBoolean(refund);
            buf.writeBoolean(refundAll);
        }

        static ActionPacket decode(FriendlyByteBuf buf) {
            return new ActionPacket(buf.readUtf(64), buf.readBoolean(), buf.readBoolean());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            var player = ctx.get().getSender();
            if (player != null) {
                PassiveTreeData.handleAction(player, nodeId, refund, refundAll);
            }
            ctx.get().setPacketHandled(true);
        }
    }
}
