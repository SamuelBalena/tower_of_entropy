package com.towerofentropy.exploration;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;

public final class WaypointNetwork {
    public enum Operation { SYNC, CREATE, HERE, EDIT, DELETE, TRAVEL }
    public record Request(Operation operation, UUID id,String name,int color,int x,int z) {}
    public record Snapshot(String dimension,List<Waypoint> points,boolean traveled) {}
    private record Notice(String key) {}
    public static final UUID NONE=new UUID(0,0);
    private static final String VERSION="3";

    private static final net.minecraftforge.network.simple.SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
            new ResourceLocation("towerofentropy","waypoints"),()->VERSION,VERSION::equals,VERSION::equals);
    private static Consumer<Snapshot> listener=snapshot -> {};
    private static Consumer<String> notices=key -> {};

    public static void register() {
        CHANNEL.messageBuilder(Request.class,0,NetworkDirection.PLAY_TO_SERVER)
                .encoder((r,b)->{b.writeEnum(r.operation);b.writeUUID(r.id);b.writeUtf(r.name,40);
                    b.writeVarInt(r.color);b.writeInt(r.x);b.writeInt(r.z);})
                .decoder(b->new Request(b.readEnum(Operation.class),b.readUUID(),b.readUtf(40),b.readVarInt(),b.readInt(),b.readInt()))
                .consumerMainThread((r,c)->{var player=c.get().getSender();if(player!=null) Waypoints.handle(player,r);})
                .add();
        CHANNEL.messageBuilder(Snapshot.class,1,NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WaypointNetwork::encode).decoder(WaypointNetwork::decode)
                .consumerMainThread((s,c)->listener.accept(s)).add();
        CHANNEL.messageBuilder(Notice.class,2,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((n,b)->b.writeUtf(n.key,32)).decoder(b->new Notice(b.readUtf(32)))
                .consumerMainThread((n,c)->notices.accept(n.key)).add();
    }
    private static void encode(Snapshot snapshot,FriendlyByteBuf buf) {
        buf.writeUtf(snapshot.dimension);
        buf.writeBoolean(snapshot.traveled);
        buf.writeVarInt(snapshot.points.size());
        for(var point:snapshot.points) {
            buf.writeUUID(point.id());buf.writeUtf(point.name(),40);buf.writeVarInt(point.color());
            buf.writeInt(point.x());buf.writeInt(point.y());buf.writeInt(point.z());buf.writeBoolean(point.available());
            buf.writeUtf(point.dimension());
        }
    }
    private static Snapshot decode(FriendlyByteBuf buf) {
        String dimension=buf.readUtf();
        boolean traveled=buf.readBoolean();
        int size=buf.readVarInt();
        if(size<0 || size>512) throw new IllegalArgumentException("Invalid waypoint count");
        List<Waypoint> points=new ArrayList<>(size);
        for(int i=0;i<size;i++) points.add(new Waypoint(buf.readUUID(),buf.readUtf(40),buf.readVarInt(),
                buf.readInt(),buf.readInt(),buf.readInt(),buf.readBoolean(),buf.readUtf()));
        return new Snapshot(dimension,List.copyOf(points),traveled);
    }
    public static void registerClient(Consumer<Snapshot> callback,Consumer<String> feedback) {
        listener=callback;
        notices=feedback;
    }
    public static void send(Request request) { CHANNEL.sendToServer(request); }
    static void sync(ServerPlayer player,boolean traveled) {
        if (CHANNEL.isRemotePresent(player.connection.connection)) CHANNEL.send(PacketDistributor.PLAYER.with(()->player),
                new Snapshot(player.level().dimension().location().toString(),Waypoints.points(player),traveled));
    }
    static void notice(ServerPlayer player,String key) {
        if(CHANNEL.isRemotePresent(player.connection.connection)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new Notice(key));
        }
    }
    private WaypointNetwork() {}
}
