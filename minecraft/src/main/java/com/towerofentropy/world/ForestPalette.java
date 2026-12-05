package com.towerofentropy.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.RandomSupport;

public final class ForestPalette {
    private static final TagKey<Biome> SHADOW = tag("forest_palette_shadow");
    private static final TagKey<Biome> COOL = tag("forest_palette_cool");
    private static final String[] SHADOW_COLORS = {"ink", "amethyst", "magenta", "lilac"};
    private static final String[] COOL_COLORS = {"azure", "teal", "pearl", "lilac"};
    private static final String[] LIGHT_COLORS = {"pearl", "rose", "maple_gold", "ember", "maple_red"};

    private ForestPalette() {}

    private static TagKey<Biome> tag(String path) {
        return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("towerofentropy", path));
    }

    static String primary(net.minecraft.core.Holder<Biome> biome) {
        return biome.is(SHADOW) ? SHADOW_COLORS[0] : biome.is(COOL) ? COOL_COLORS[0] : LIGHT_COLORS[0];
    }

    // Invoked only for block writes in a WorldGenRegion. Already-colored leaves pass through.
    public static BlockState lockLeaves(WorldGenRegion region, BlockPos pos, BlockState state, ChunkAccess chunk) {
        if (!(state.getBlock() instanceof LeavesBlock)
                || !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("minecraft")) return state;
        var level = region.getLevel();
        var generator = level.getChunkSource().getGenerator();
        boolean reforged = ReforgedBiomes.active(level, generator);
        if (!reforged && !TreeFoundation.isTreeWorld(level, generator)) return state;

        var biome = chunk.getNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(pos.getY()),
                QuartPos.fromBlock(pos.getZ()));
        String[] colors = biome.is(SHADOW) ? SHADOW_COLORS : biome.is(COOL) ? COOL_COLORS : LIGHT_COLORS;
        int x = pos.getX(), z = pos.getZ();
        long cellX = Math.floorDiv(x + (int) (7 * Math.sin(z * 0.038)), 38);
        long cellZ = Math.floorDiv(z + (int) (7 * Math.sin(x * 0.033)), 38);
        long patch = RandomSupport.mixStafford13(region.getSeed() ^ (cellX * 341873128712L) ^ (cellZ * 132897987541L));
        String color = colors[(int) Long.remainderUnsigned(patch, colors.length)];
        if (reforged) {
            String selected = ReforgedBiomes.leafColor(region, biome, pos);
            if (selected != null) color = selected;
            else if (ReforgedBiomes.macro(generator)) color = primary(biome);
        }
        return TreeFoundation.foliage(color).defaultBlockState()
                .setValue(LeavesBlock.DISTANCE, state.getValue(LeavesBlock.DISTANCE))
                .setValue(LeavesBlock.PERSISTENT, state.getValue(LeavesBlock.PERSISTENT))
                .setValue(LeavesBlock.WATERLOGGED, state.getValue(LeavesBlock.WATERLOGGED));
    }
}
