package com.towerofentropy.rpg;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;

public final class RpgNetwork {
    private static final String VERSION="8";
    private static final net.minecraftforge.network.simple.SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
            new ResourceLocation("towerofentropy","core_rpg"),()->VERSION,VERSION::equals,VERSION::equals);
    private record Choice(int value) {}
    private record Attribute(int value) {}
    private record PlayerState(CompoundTag data,int nextXp,int capacity,int shotCost) {}
    private record Gather(BlockPos pos,Direction face) {}
    private record GatherState(int action,int slot,int duration) {}
    private record MobLevel(int entity,int level,int rarity) {}
    private record CancelGather() {}
    private record BackpackLantern() {}
    private record MobVariant(java.util.UUID id, MobVariants.Palette palette) {}
    private record DamageNumber(double x, double y, double z, float amount, boolean critical) {}
    private record LevelUp(int level, int points) {}
    private record RegionLevel(ResourceLocation dimension, int minimum, int maximum) {}
    private record TitleChange(int index) {}
    private record TitleUnlocked(int index) {}
    private RpgNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(TitleChange.class,12,NetworkDirection.PLAY_TO_SERVER)
                .encoder((value,buffer)->buffer.writeVarInt(value.index())).decoder(buffer->new TitleChange(buffer.readVarInt()))
                .consumerMainThread((value,context)->{var player=context.get().getSender();if(player!=null)Titles.toggle(player,value.index());}).add();
        CHANNEL.messageBuilder(TitleUnlocked.class,13,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((value,buffer)->buffer.writeVarInt(value.index())).decoder(buffer->new TitleUnlocked(buffer.readVarInt()))
                .consumerMainThread((value,context)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        ()->()->com.towerofentropy.client.ui.TitleNotice.accept(value.index()))).add();
        CHANNEL.messageBuilder(LevelUp.class, 10, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buffer) -> { buffer.writeVarInt(message.level()); buffer.writeVarInt(message.points()); })
                .decoder(buffer -> new LevelUp(buffer.readVarInt(), buffer.readVarInt()))
                .consumerMainThread((message, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.towerofentropy.client.ui.LevelUpNotice.accept(message.level(), message.points()))).add();
        CHANNEL.messageBuilder(RegionLevel.class, 11, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buffer) -> {
                    buffer.writeResourceLocation(message.dimension());
                    buffer.writeVarInt(message.minimum());
                    buffer.writeVarInt(message.maximum());
                })
                .decoder(buffer -> new RegionLevel(buffer.readResourceLocation(),buffer.readVarInt(),buffer.readVarInt()))
                .consumerMainThread((message, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.towerofentropy.client.ui.RegionTitles.regionLevel(message.dimension(),message.minimum(),message.maximum()))).add();
        CHANNEL.messageBuilder(DamageNumber.class,9,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buffer) -> {
                    buffer.writeDouble(message.x());
                    buffer.writeDouble(message.y());
                    buffer.writeDouble(message.z());
                    buffer.writeFloat(message.amount());
                    buffer.writeBoolean(message.critical());
                })
                .decoder(buffer -> new DamageNumber(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readFloat(), buffer.readBoolean()))
                .consumerMainThread((message, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.towerofentropy.client.ui.DamageNumbers.accept(
                                message.x(), message.y(), message.z(), message.amount(), message.critical()))).add();
        CHANNEL.messageBuilder(MobVariant.class,8,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buffer) -> { buffer.writeUUID(message.id()); buffer.writeEnum(message.palette()); })
                .decoder(buffer -> new MobVariant(buffer.readUUID(), buffer.readEnum(MobVariants.Palette.class)))
                .consumerMainThread((message, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.towerofentropy.client.RegionalMobTextures.accept(message.id(), message.palette()))).add();
        CHANNEL.messageBuilder(Choice.class,0,NetworkDirection.PLAY_TO_SERVER)
                .encoder((s,b)->b.writeVarInt(s.value)).decoder(b->new Choice(b.readVarInt()))
                .consumerMainThread((s,c)->{var p=c.get().getSender();if(p!=null)RpgData.select(p,s.value);}).add();
        CHANNEL.messageBuilder(Attribute.class,1,NetworkDirection.PLAY_TO_SERVER)
                .encoder((s,b)->b.writeVarInt(s.value)).decoder(b->new Attribute(b.readVarInt()))
                .consumerMainThread((s,c)->{var p=c.get().getSender();if(p!=null)RpgData.allocate(p,s.value);}).add();
        CHANNEL.messageBuilder(PlayerState.class,2,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((s,b)->{b.writeNbt(s.data);b.writeVarInt(s.nextXp);b.writeVarInt(s.capacity);b.writeVarInt(s.shotCost);})
                .decoder(b->new PlayerState(b.readNbt(),b.readVarInt(),b.readVarInt(),b.readVarInt()))
                .consumerMainThread((s,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        ()->()->com.towerofentropy.client.ui.ClientRpg.accept(s.data,s.nextXp,s.capacity,s.shotCost))).add();
        CHANNEL.messageBuilder(Gather.class,3,NetworkDirection.PLAY_TO_SERVER)
                .encoder((s,b)->{b.writeBlockPos(s.pos);b.writeEnum(s.face);})
                .decoder(b->new Gather(b.readBlockPos(),b.readEnum(Direction.class)))
                .consumerMainThread((s,c)->{var p=c.get().getSender();if(p!=null)Gathering.request(p,s.pos,s.face);}).add();
        CHANNEL.messageBuilder(GatherState.class,4,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((s,b)->{b.writeVarInt(s.action);b.writeVarInt(s.slot);b.writeVarInt(s.duration);})
                .decoder(b->new GatherState(b.readVarInt(),b.readVarInt(),b.readVarInt()))
                .consumerMainThread((s,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        ()->()->com.towerofentropy.client.ClientGathering.accept(s.action,s.slot,s.duration))).add();
        CHANNEL.messageBuilder(MobLevel.class,5,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((s,b)->{b.writeVarInt(s.entity);b.writeVarInt(s.level);b.writeByte(s.rarity);})
                .decoder(b->new MobLevel(b.readVarInt(),b.readVarInt(),b.readUnsignedByte()))
                .consumerMainThread((s,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        ()->()->com.towerofentropy.client.ui.ClientRpg.mob(s.entity,s.level,s.rarity))).add();
        CHANNEL.messageBuilder(CancelGather.class,6,NetworkDirection.PLAY_TO_SERVER)
                .encoder((s,b)->{}).decoder(b->new CancelGather())
                .consumerMainThread((s,c)->{var p=c.get().getSender();if(p!=null)Gathering.cancel(p);}).add();
        CHANNEL.messageBuilder(BackpackLantern.class,7,NetworkDirection.PLAY_TO_SERVER)
                .encoder((s,b)->{}).decoder(b->new BackpackLantern())
                .consumerMainThread((s,c)->{
                    var player=c.get().getSender();
                    if(player!=null) com.towerofentropy.inventory.BackpackSlot.toggleLantern(player);
                }).add();
    }
    public static void choose(int choice) { CHANNEL.sendToServer(new Choice(choice)); }
    public static void title(int index) { CHANNEL.sendToServer(new TitleChange(index)); }
    static void titleNotice(ServerPlayer player,int index) {
        CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new TitleUnlocked(index));
    }
    static void levelUp(ServerPlayer player, int level, int points) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new LevelUp(level, points));
    }
    static void region(ServerPlayer player, RpgMobs.LevelRange levels) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new RegionLevel(player.level().dimension().location(),levels.minimum(),levels.maximum()));
    }
    static void damageNumber(ServerPlayer player, net.minecraft.world.entity.LivingEntity victim, float amount, boolean critical) {
        if (amount <= 0 || !Float.isFinite(amount)) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new DamageNumber(victim.getX(), victim.getY() + victim.getBbHeight() + .62, victim.getZ(), amount, critical));
    }
    public static void allocate(int index) { CHANNEL.sendToServer(new Attribute(index)); }
    public static void gather(BlockPos pos,Direction face) { CHANNEL.sendToServer(new Gather(pos,face)); }
    public static void cancelGather() { CHANNEL.sendToServer(new CancelGather()); }
    public static void toggleBackpackLantern() { CHANNEL.sendToServer(new BackpackLantern()); }
    public static void gathering(ServerPlayer p,int id,int slot,int duration) {
        CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new GatherState(id,slot,duration));
    }
    static void mob(ServerPlayer p,net.minecraft.world.entity.Entity entity,int level) {
        CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new MobLevel(entity.getId(),level,MobRarity.id(entity)));
    }
    static void track(net.minecraft.world.entity.Entity entity,int level) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(()->entity),new MobLevel(entity.getId(),level,MobRarity.id(entity)));
    }
    static void trackVariant(net.minecraft.world.entity.Entity entity, MobVariants.Palette palette) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), new MobVariant(entity.getUUID(), palette));
    }
    static void variant(ServerPlayer player, java.util.UUID id, MobVariants.Palette palette) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MobVariant(id, palette));
    }
    public static void sync(ServerPlayer p) {
        var source=RpgData.data(p);
        RpgData.migrateProgress(source);
        RpgData.updateNatural(source);
        if (RpgData.role(source) != null) RpgEvents.refreshBuild(p, source);
        var state=source.copy();
        state.remove("pendingKit");
        if(state.contains("titles",10)) {
            var titles=state.getCompound("titles");
            for(var key:java.util.List.copyOf(titles.getAllKeys())) if(key.endsWith("Seen") || key.equals("placed")) titles.remove(key);
        }
        for (var attribute : BuildAttribute.values()) {
            state.putInt(attribute.key() + "Cap", attribute.cap());
            state.putDouble(attribute.key() + "Effect", RpgConfig.BUILD_EFFECTS.get(attribute).get());
        }
        state.putInt("evasionPercent", (int)Math.round(100 * RpgData.evasion(source)));
        state.putFloat("shieldMax", RpgData.maxShield(source));
        if (RpgData.role(source)==null) {
            for (var role : RpgData.Role.values()) {
                state.putIntArray("preview"+role.ordinal(), RpgData.startingAttributes(role));
            }
        }
        int level=RpgData.level(state);
        int required=level>=RpgData.levelCap()?0:RpgData.required(level);
        CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new PlayerState(state,required,RpgData.capacity(source),RpgBow.cost(false)));
    }
}
