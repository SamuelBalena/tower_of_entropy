package com.towerofentropy.rpg;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.ArrayList;
import java.util.List;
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
        CHANNEL.messageBuilder(BatchAllocatePacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BatchAllocatePacket::encode)
                .decoder(BatchAllocatePacket::decode)
                .consumerMainThread(BatchAllocatePacket::handle)
                .add();
    }

    public static void allocateBatch(List<String> nodeIds) {
        if (nodeIds != null && !nodeIds.isEmpty()) {
            CHANNEL.sendToServer(new BatchAllocatePacket(List.copyOf(nodeIds)));
        }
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

    public record BatchAllocatePacket(List<String> nodeIds) {
        void encode(FriendlyByteBuf buf) {
            int count = Math.min(150, nodeIds == null ? 0 : nodeIds.size());
            buf.writeVarInt(count);
            for (int i = 0; i < count; i++) {
                buf.writeUtf(nodeIds.get(i), 64);
            }
        }

        static BatchAllocatePacket decode(FriendlyByteBuf buf) {
            int count = Math.min(150, Math.max(0, buf.readVarInt()));
            List<String> ids = new ArrayList<>(count);
            for (int i = 0; i < count; i++) ids.add(buf.readUtf(64));
            return new BatchAllocatePacket(ids);
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            var player = ctx.get().getSender();
            if (player != null) {
                PassiveTreeData.handleBatchAllocate(player, nodeIds);
            }
            ctx.get().setPacketHandled(true);
        }
    }
}
