package com.towerofentropy.exploration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="towerofentropy")
public final class Waypoints {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue LIMIT;
    private static final String KEY="TowerOfEntropyWaypoints";
    private static final int UNKNOWN_Y=Integer.MIN_VALUE;
    private static final int DISCOVERY_LIMIT=32768;
    private static final TicketType<Integer> TICKET=TicketType.create("toe_waypoint",Comparator.<Integer>naturalOrder(),120);
    private static final Map<ServerPlayer,Session> SESSIONS=new HashMap<>();
    private static final class Session {
        ServerLevel level;
        long chunk=Long.MIN_VALUE;
        int lastRequest;
        boolean sent,travel;
    }
    static {
        var builder=new ForgeConfigSpec.Builder();
        LIMIT=builder.defineInRange("waypointsPerPlayer",256,1,512);
        SPEC=builder.build();
    }

    private static CompoundTag tag(CompoundTag parent,String key) {
        if(!parent.contains(key,Tag.TAG_COMPOUND)) parent.put(key,new CompoundTag());
        return parent.getCompound(key);
    }
    private static CompoundTag data(ServerPlayer player) { return tag(player.getPersistentData(),KEY); }
    private static String dimension(ServerPlayer player) { return player.level().dimension().location().toString(); }
    private static CompoundTag discoveries(ServerPlayer player) { return tag(tag(data(player),"Known"),dimension(player)); }
    private static CompoundTag stored(ServerPlayer player) { return tag(data(player),"Points"); }
    private static String chunkKey(int x,int z) { return Long.toString(ChunkPos.asLong(x>>4,z>>4)); }
    private static boolean discovered(ServerPlayer player,int x,int z) {
        return discoveries(player).getBoolean(chunkKey(x,z));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !player.isAlive()) return;
        var session=SESSIONS.computeIfAbsent(player,p->new Session());
        ServerLevel level=player.serverLevel();
        var pos=player.chunkPosition();
        long chunk=pos.toLong();
        if (session.level!=level || session.chunk!=chunk) {
            if(level.getChunkSource().getChunkNow(pos.x,pos.z)==null) return;
            session.level=level;
            session.chunk=chunk;
            var known=discoveries(player);
            if(known.size()<DISCOVERY_LIMIT) known.putBoolean(Long.toString(chunk),true);
        }
        if(!session.sent) {
            session.sent=true;
            WaypointNetwork.sync(player,false);
        }
    }
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        var old=event.getOriginal().getPersistentData();
        if(old.contains(KEY,Tag.TAG_COMPOUND)) event.getEntity().getPersistentData().put(KEY,old.getCompound(KEY).copy());
        if(event.getOriginal() instanceof ServerPlayer player) SESSIONS.remove(player);
    }
    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if(event.getEntity() instanceof ServerPlayer player) SESSIONS.remove(player);
    }
    @SubscribeEvent
    public static void dimensionChanged(PlayerEvent.PlayerChangedDimensionEvent event) {
        if(event.getEntity() instanceof ServerPlayer player) WaypointNetwork.sync(player,false);
    }

    static List<Waypoint> points(ServerPlayer player) {
        var points=stored(player);
        List<Waypoint> list=new ArrayList<>();
        for(String id:points.getAllKeys()) {
            var point=points.getCompound(id);
            if (!point.hasUUID("Id")) continue;
            String origin = point.getString("Dimension");
            int x=point.getInt("X"),z=point.getInt("Z");
            list.add(new Waypoint(point.getUUID("Id"),point.getString("Name"),point.getInt("Color"),
                    x,point.getInt("Y"),z,dimension(player).equals(origin) && discovered(player,x,z),origin));
        }
        return list;
    }

    static void handle(ServerPlayer player,WaypointNetwork.Request request) {
        var session=SESSIONS.computeIfAbsent(player,p->new Session());
        int tick=player.server.getTickCount();
        if(tick-session.lastRequest<4 && session.lastRequest!=0) return;
        session.lastRequest=tick;
        if(request.operation()==WaypointNetwork.Operation.SYNC) {
            WaypointNetwork.sync(player,false);
            return;
        }
        if(!eligible(player) || session.travel) return;
        var points=stored(player);
        if(request.operation()==WaypointNetwork.Operation.CREATE || request.operation()==WaypointNetwork.Operation.HERE) {
            create(player,request,points);
            return;
        }
        String id=request.id().toString();
        if(!points.contains(id,Tag.TAG_COMPOUND)) {feedback(player,"invalid");return;}
        var point=points.getCompound(id);
        if(request.operation()==WaypointNetwork.Operation.TRAVEL && !dimension(player).equals(point.getString("Dimension"))) {
            feedback(player,"invalid");return;
        }
        switch(request.operation()) {
            case EDIT -> {
                String name=cleanName(request.name());
                if(name.isEmpty()) {feedback(player,"name");return;}
                point.putString("Name",name);
                point.putInt("Color",color(request.color()));
            }
            case DELETE -> points.remove(id);
            case TRAVEL -> {travel(player,session,point);return;}
            default -> {return;}
        }
        WaypointNetwork.sync(player,false);
    }

    private static void create(ServerPlayer player,WaypointNetwork.Request request,CompoundTag points) {
        if(points.size()>=(SPEC.isLoaded()?LIMIT.get():256)) {feedback(player,"limit");return;}
        String name=cleanName(request.name());
        if(name.isEmpty()) {feedback(player,"name");return;}
        boolean here=request.operation()==WaypointNetwork.Operation.HERE;
        int x=here?player.getBlockX():request.x(),z=here?player.getBlockZ():request.z();
        var level=player.serverLevel();
        if(Math.abs((long)x)>=30000000 || Math.abs((long)z)>=30000000
                || !level.getWorldBorder().isWithinBounds(x+.5,z+.5) || !discovered(player,x,z)) {
            feedback(player,"unknown");
            return;
        }
        var chunk=level.getChunkSource().getChunkNow(x>>4,z>>4);
        int y=here?player.getBlockY():chunk==null?UNKNOWN_Y:surface(chunk,x,z);
        UUID id=UUID.randomUUID();
        var value=tag(points,id.toString());
        value.putUUID("Id",id);
        value.putString("Dimension",dimension(player));
        value.putString("Name",name);
        value.putInt("Color",color(request.color()));
        value.putInt("X",x);value.putInt("Y",y);value.putInt("Z",z);
        WaypointNetwork.sync(player,false);
    }

    private static boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && player.connection!=null
                && !player.hasDisconnected() && !player.isChangingDimension() && !player.isSleeping()
                && player.containerMenu==player.inventoryMenu;
    }
    private static int color(int value) {
        return Waypoint.COLORS[Mth.clamp(value,0,Waypoint.COLORS.length-1)];
    }
    private static String cleanName(String value) {
        var clean=new StringBuilder();
        value.codePoints().filter(c->!Character.isISOControl(c) && c!=0xA7
                && Character.getType(c)!=Character.FORMAT).limit(32).forEach(clean::appendCodePoint);
        return clean.toString().strip();
    }

    private static void travel(ServerPlayer player,Session session,CompoundTag point) {
        int x=point.getInt("X"),y=point.getInt("Y"),z=point.getInt("Z");
        var level=player.serverLevel();
        if(!discovered(player,x,z) || !level.getWorldBorder().isWithinBounds(x+.5,z+.5)) {
            feedback(player,"invalid");return;
        }
        var source=level.getChunkSource();
        var pos=new ChunkPos(x>>4,z>>4);
        var loaded=source.getChunkNow(pos.x,pos.z);
        if(loaded!=null) {
            finish(player,level,loaded,x,y,z);
            return;
        }
        session.travel=true;
        source.chunkMap.read(pos).copy().orTimeout(5,TimeUnit.SECONDS).whenCompleteAsync((nbt,error)->{
            if(error!=null || nbt.isEmpty() || !full(nbt.get()) || !validSession(player,session,level)) {
                session.travel=false;
                if(eligible(player)) feedback(player,"unavailable");
                return;
            }
            int ticket=player.getId();
            source.addRegionTicket(TICKET,pos,0,ticket);
            source.getChunkFuture(pos.x,pos.z,ChunkStatus.FULL,true).copy()
                    .orTimeout(5,TimeUnit.SECONDS).whenCompleteAsync((result,failure)->{
                        try {
                            if (failure==null && validSession(player,session,level)
                                    && result.left().orElse(null) instanceof LevelChunk chunk) {
                                finish(player,level,chunk,x,y,z);
                            } else if(eligible(player)) feedback(player,"unavailable");
                        } finally {
                            source.removeRegionTicket(TICKET,pos,0,ticket);
                            session.travel=false;
                        }
                    },player.server);
        },player.server);
    }

    private static boolean validSession(ServerPlayer player,Session session,ServerLevel level) {
        return SESSIONS.get(player)==session && eligible(player) && player.serverLevel()==level;
    }
    private static boolean full(CompoundTag nbt) {
        String status=nbt.getString("Status");
        return status.equals("full") || status.equals("minecraft:full");
    }
    private static int surface(LevelChunk chunk,int x,int z) {
        return chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x&15,z&15)+1;
    }
    private static void finish(ServerPlayer player,ServerLevel level,LevelChunk chunk,int x,int y,int z) {
        BlockPos target=safePosition(level,player,chunk,x,y,z);
        if(target==null) {feedback(player,"unavailable");return;}
        player.stopRiding();
        player.stopFallFlying();
        player.stopUsingItem();
        com.towerofentropy.combat.RollController.cancel(player,"waypoint");
        com.towerofentropy.combat.CombatController.cancel(player);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        com.towerofentropy.rpg.Gathering.cancel(player);
        com.towerofentropy.rpg.Titles.teleport(player);
        player.teleportTo(level,target.getX()+.5,target.getY(),target.getZ()+.5,player.getYRot(),player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        WaypointNetwork.sync(player,true);
        feedback(player,"arrived");
    }

    private static BlockPos safePosition(ServerLevel level,ServerPlayer player,LevelChunk chunk,int x,int y,int z) {
        for(int radius=0;radius<=4;radius++) {
            for(int dz=-radius;dz<=radius;dz++) for(int dx=-radius;dx<=radius;dx++) {
                if(Math.max(Math.abs(dx),Math.abs(dz))!=radius) continue;
                int bx=x+dx,bz=z+dz;
                if(bx>>4!=chunk.getPos().x || bz>>4!=chunk.getPos().z) continue;
                if(y!=UNKNOWN_Y) {
                    BlockPos exact=new BlockPos(bx,y,bz);
                    if(safe(level,player,exact)) return exact;
                }
                int top=surface(chunk,bx,bz);
                for(int depth=0;depth<=8;depth++) {
                    BlockPos candidate=new BlockPos(bx,top-depth,bz);
                    if(safe(level,player,candidate)) return candidate;
                }
            }
        }
        return null;
    }

    private static boolean safe(ServerLevel level,ServerPlayer player,BlockPos feet) {
        if(feet.getY()<=level.getMinBuildHeight() || feet.getY()+1>=level.getMaxBuildHeight()
                || (level.dimensionType().hasCeiling() && feet.getY()+1>=level.getMinBuildHeight()+level.dimensionType().logicalHeight())
                || !level.getWorldBorder().isWithinBounds(feet)) return false;
        var floor=feet.below();
        var support=level.getBlockState(floor);
        if(!support.isFaceSturdy(level,floor,net.minecraft.core.Direction.UP) || support.is(BlockTags.LEAVES)
                || support.is(BlockTags.LOGS) || dangerous(support)
                || dangerous(level.getBlockState(feet)) || dangerous(level.getBlockState(feet.above()))) return false;
        var bounds=player.getDimensions(Pose.STANDING).makeBoundingBox(feet.getX()+.5,feet.getY(),feet.getZ()+.5);
        return level.getWorldBorder().isWithinBounds(bounds) && level.noCollision(player,bounds);
    }

    private static boolean dangerous(BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(Blocks.CACTUS) || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.SWEET_BERRY_BUSH)
                || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.POINTED_DRIPSTONE);
    }
    private static void feedback(ServerPlayer player,String key) {
        if(!player.hasDisconnected()) WaypointNetwork.notice(player,key);
    }
    private Waypoints() {}
}
