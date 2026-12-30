package com.towerofentropy.dimensions;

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

/** Server <-> Client synchronization for Tower dungeon kill quest, milestone prompts, and boss beacon/map marker. */
public final class TowerRunNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("towerofentropy", "tower_run"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private TowerRunNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(SyncState.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncState::encode)
                .decoder(SyncState::decode)
                .consumerMainThread(SyncState::handle)
                .add();
        CHANNEL.messageBuilder(RespondPrompt.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RespondPrompt::encode)
                .decoder(RespondPrompt::decode)
                .consumerMainThread(RespondPrompt::handle)
                .add();
    }

    public static void sync(ServerPlayer player, boolean active, int kills, int target, int tier,
                            int pendingPrompt, boolean bossDefeated, int bossX, int bossY, int bossZ) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncState(active, kills, target, tier, pendingPrompt, bossDefeated, bossX, bossY, bossZ));
    }

    public static void clear(ServerPlayer player) {
        sync(player, false, 0, TowerRunRules.MILESTONE_1, 0, 0, false, 0, 0, 0);
    }

    public static void sendPromptResponse(boolean accept) {
        CHANNEL.sendToServer(new RespondPrompt(accept));
    }

    public record SyncState(
            boolean active,
            int kills,
            int target,
            int tier,
            int pendingPrompt,
            boolean bossDefeated,
            int bossX,
            int bossY,
            int bossZ
    ) {
        static void encode(SyncState msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.active);
            buf.writeVarInt(msg.kills);
            buf.writeVarInt(msg.target);
            buf.writeVarInt(msg.tier);
            buf.writeVarInt(msg.pendingPrompt);
            buf.writeBoolean(msg.bossDefeated);
            buf.writeInt(msg.bossX);
            buf.writeInt(msg.bossY);
            buf.writeInt(msg.bossZ);
        }

        static SyncState decode(FriendlyByteBuf buf) {
            return new SyncState(
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt()
            );
        }

        static void handle(SyncState msg, Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    com.towerofentropy.client.TowerRunClient.applySync(msg));
            ctx.get().setPacketHandled(true);
        }
    }

    public record RespondPrompt(boolean accept) {
        static void encode(RespondPrompt msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.accept);
        }

        static RespondPrompt decode(FriendlyByteBuf buf) {
            return new RespondPrompt(buf.readBoolean());
        }

        static void handle(RespondPrompt msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                TemporaryDimensions.handlePromptResponse(player, msg.accept);
            }
            ctx.get().setPacketHandled(true);
        }
    }
}
