package com.towerofentropy.client.ui;

import java.io.*;
import java.nio.file.*;
import java.util.LinkedHashMap;
import java.util.Map;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.registries.ForgeRegistries;

final class Cartography {
    static final Cartography INSTANCE = new Cartography();
    static final int UNKNOWN = 0xFF28202A;
    private static final int DISK_SLOTS = 8192, MEMORY_TILES = 512;
    private static final int CELLS = 16*16;
    private static final ExecutorService IO = new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(64), task -> {
                Thread thread = new Thread(task,"Tower of Entropy map cache");
                thread.setDaemon(true);
                return thread;
            });
    private record Tile(int[] pixels, long updated) {}
    private final Map<Long,Tile> tiles = new LinkedHashMap<>(MEMORY_TILES,.75f,true);
    private final Map<Long,CompletableFuture<int[]>> pending = new LinkedHashMap<>();
    private final BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
    private final LongOpenHashSet attempts = new LongOpenHashSet();
    private final int[] heights = new int[CELLS];
    private ClientLevel level;
    private String identity;
    private Path root;
    private long tick;
    private long revision;
    private int remaining;

    void prepare(Minecraft mc) {
        if (level != mc.level) {
            tiles.clear();
            pending.clear();
            level = mc.level;
            identity = null;
            root = mc.gameDirectory.toPath().resolve("toe-cartography");
            tick = Long.MIN_VALUE;
            revision++;
            if (level != null) {
                var server = mc.getSingleplayerServer();
                Object world = server != null ? server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize()
                        : mc.getCurrentServer() != null ? mc.getCurrentServer().ip : null;
                if (world != null) identity = world + "|" + level.dimension().location();
            }
        }
        if (level == null) return;
        long now = level.getGameTime();
        if (tick != now) {
            attempts.clear();
            remaining = 2;
            tick = now;
        }
    }

    long revision() { return revision; }

    int pixel(int x, int z) {
        if (level == null) return UNKNOWN;
        int cx=x>>4, cz=z>>4;
        long key=ChunkPos.asLong(cx,cz);
        Tile tile=tiles.get(key);
        if (remaining>0 && (tile==null || tick-tile.updated()>240) && attempts.add(key)) {
            var chunk=level.getChunkSource().getChunk(cx,cz,ChunkStatus.FULL,false);
            if (chunk != null) {
                remaining--;
                int[] colors=sample(chunk,cx,cz);
                if (tile==null || !java.util.Arrays.equals(tile.pixels(),colors)) {
                    save(key,colors);
                    revision++;
                }
                pending.remove(key);
                tile=new Tile(colors,tick);
                remember(key,tile);
            } else if (tile==null && identity!=null) {
                var future=pending.get(key);
                if (future!=null && future.isDone()) {
                    pending.remove(key);
                    tile=new Tile(future.getNow(null),tick);
                    remember(key,tile);
                    if (tile.pixels()!=null) revision++;
                } else if (future==null && pending.size()<48) {
                    String name = identity;
                    Path file = file(key,name);
                    try { pending.put(key,CompletableFuture.supplyAsync(() -> load(file,name,key),IO)); }
                    catch (RejectedExecutionException ignored) {}
                }
            }
        }
        return tile == null || tile.pixels()==null ? UNKNOWN : tile.pixels()[(x&15)+(z&15)*16];
    }

    private int[] sample(LevelChunk chunk,int cx,int cz) {
        int[] pixels=new int[CELLS];
        for (int z=0;z<16;z++) for (int x=0;x<16;x++) {
            heights[x+z*16]=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,x,z);
        }
        for (int z=0;z<16;z++) for (int x=0;x<16;x++) {
            int y=heights[x+z*16];
            position.set((cx<<4)+x,y,(cz<<4)+z);
            var block=chunk.getBlockState(position);
            if (block.isAir()) {
                pixels[x+z*16]=UNKNOWN;
                continue;
            }
            var map=block.getMapColor(level,position);
            boolean water=block.getFluidState().is(FluidTags.WATER);
            int rgb=water ? 0x34679E : palette(map,ForgeRegistries.BLOCKS.getKey(block.getBlock()).getPath());
            if (!water && map == MapColor.GRASS) {
                int biomeColor=level.getBiome(position).value().getGrassColor(position.getX(),position.getZ());
                rgb=com.towerofentropy.client.EnvironmentalColors.turf(biomeColor,position.getX(),position.getZ());
            }
            int gx=heights[Math.min(15,x+1)+z*16]-heights[Math.max(0,x-1)+z*16];
            int gz=heights[x+Math.min(15,z+1)*16]-heights[x+Math.max(0,z-1)*16];
            float relief=water ? 1 : 1+Mth.clamp((gx+gz)*.052f,-.32f,.25f);
            int r=Mth.clamp((int)((rgb>>16&255)*relief),0,255);
            int g=Mth.clamp((int)((rgb>>8&255)*relief),0,255);
            int b=Mth.clamp((int)((rgb&255)*relief),0,255);
            pixels[x+z*16]=0xFF000000|b<<16|g<<8|r;
        }
        return pixels;
    }

    private static int palette(MapColor map,String block) {
        return switch(block) {
            case "dirt_path" -> 0xA1875A;
            case "cobblestone", "cobbled_deepslate" -> 0x66666B;
            case "stone_bricks", "cracked_stone_bricks" -> 0x88868A;
            case "amethyst_leaves" -> 0x704894;
            case "lilac_leaves" -> 0x9A79BE;
            case "maple_red_leaves", "ember_leaves" -> 0xA6503D;
            case "maple_gold_leaves" -> 0xAB783A;
            case "pearl_leaves" -> 0xB6C2CD;
            case "ink_leaves" -> 0x494052;
            case "rose_leaves" -> 0xAA6281;
            case "azure_leaves" -> 0x567FAD;
            case "teal_leaves" -> 0x438281;
            case "magenta_leaves" -> 0x98438A;
            case "emerald_leaves" -> 0x356C52;
            default -> map == MapColor.PLANT ? 0x426535 : map == MapColor.GRASS ? 0x637946
                    : map.col == 0 ? 0x64665B : map.col;
        };
    }

    private void remember(long key,Tile tile) {
        tiles.put(key,tile);
        if (tiles.size()>MEMORY_TILES) tiles.remove(tiles.keySet().iterator().next());
    }

    private Path file(long key,String name) {
        return root.resolve(Integer.toString(Math.floorMod(it.unimi.dsi.fastutil.HashCommon.mix(key ^ (long)name.hashCode()<<32),DISK_SLOTS))+".tile");
    }

    private void save(long key,int[] pixels) {
        if (identity==null) return;
        String name=identity;
        Path file=file(key,name);
        try {
            IO.execute(() -> store(file,name,key,pixels));
        } catch (RejectedExecutionException ignored) {}
    }

    private static void store(Path file,String name,long key,int[] pixels) {
        Path temp=file.resolveSibling(file.getFileName()+".tmp");
        try {
            Files.createDirectories(file.getParent());
            try (var stream=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                stream.writeUTF(name);
                stream.writeLong(key);
                for (int color:pixels) stream.writeInt(color);
            }
            try {
                Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {}
    }

    private static int[] load(Path file,String name,long key) {
        try (var stream=new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (!name.equals(stream.readUTF()) || key!=stream.readLong()) return null;
            int[] pixels=new int[CELLS];
            for (int i=0;i<CELLS;i++) pixels[i]=stream.readInt();
            return pixels;
        } catch (IOException ignored) { return null; }
    }
}
