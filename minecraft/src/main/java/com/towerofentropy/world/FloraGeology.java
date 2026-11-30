package com.towerofentropy.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.towerofentropy.TowerOfEntropy;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class FloraGeology {
    static final ResourceLocation SETTINGS = id("flora_geology");
    private static final String ID = TowerOfEntropy.MOD_ID;
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ID);
    private static final DeferredRegister<PlacementModifierType<?>> PLACEMENT =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, ID);
    private static final RegistryObject<PlacementModifierType<?>> PRESET_FILTER =
            PLACEMENT.register("flora_geology_preset", () -> (PlacementModifierType<PresetFilter>)
                    () -> PresetFilter.CODEC);
    private static final Map<String, RegistryObject<? extends Block>> SAMPLES = new LinkedHashMap<>();

    static {
        FEATURES.register("surface_decoration", SurfaceDecoration::new);
        var lanternCap = BLOCKS.register("sapphire_lantern_cap", () -> new SurfacePlant(false, false, false, 4));
        ITEMS.register("sapphire_lantern_cap", () -> new BlockItem(lanternCap.get(), new Item.Properties()));
        for (String name : List.of("moonbell", "gloam_bonnet", "rime_bloom", "jade_spire", "suncrest", "jade_curtain")) {
            var block = BLOCKS.register(name, () -> new SurfacePlant(name.equals("jade_curtain"), false, false,
                    name.equals("gloam_bonnet") ? 3 : 0, name.equals("rime_bloom"), name.equals("suncrest")));
            ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        }
        for (String name : List.of("silver_bell", "crystal_bloom", "elder_fern", "amethyst_lantern",
                "lake_sedge", "amber_orchid", "lumen_cap")) {
            int glow = name.equals("amethyst_lantern") || name.equals("lumen_cap") ? 3 : 0;
            var block = BLOCKS.register(name, () -> new SurfacePlant(false, false, false, glow,
                    name.equals("crystal_bloom") || name.equals("silver_bell"), name.equals("amber_orchid")));
            ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        }
        var canopy = BLOCKS.register("lumen_canopy", () -> new net.minecraft.world.level.block.HugeMushroomBlock(
                BlockBehaviour.Properties.copy(Blocks.BROWN_MUSHROOM_BLOCK).lightLevel(state -> 2)));
        ITEMS.register("lumen_canopy", () -> new BlockItem(canopy.get(), new Item.Properties()));
        for (String name : List.of("silverstone", "crystal_needle", "elderstone", "amethyst_cluster",
                "lakeglass", "amberstone", "sporestone")) {
            var block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE)
                    .noCollission().noOcclusion().strength(1.1F)) {
                @Override
                public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
                        net.minecraft.world.level.BlockGetter level, BlockPos pos,
                        net.minecraft.world.phys.shapes.CollisionContext context) {
                    return Block.box(2, 0, 2, 14, 16, 14);
                }
            });
            ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        }

        for (String name : List.of("moon_outcrop", "gloam_outcrop", "rime_outcrop", "mire_outcrop", "cinder_outcrop")) {
            var block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE)
                    .noCollission().noOcclusion().strength(0.9F)) {
                @Override
                public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
                        net.minecraft.world.level.BlockGetter level, BlockPos pos,
                        net.minecraft.world.phys.shapes.CollisionContext context) {
                    return Block.box(1, 0, 1, 15, 12, 15);
                }
            });
            ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        }
        for (String name : List.of("rose_lantern", "scarlet_bell", "amber_star", "sunlace", "ivory_comet",
                "lilac_orchid", "azure_spire", "rose_thicket", "ink_thicket", "copper_fern", "violet_fern",
                "azure_cap", "cyan_cap", "violet_cap", "rose_cap", "ivory_cap", "ink_cap",
                "silk_cascade", "tidal_reed", "pearl_sedge", "rose_litter", "violet_moss", "amber_tuft", "mirror_blossom")) {
            var block = BLOCKS.register(name, () -> new SurfacePlant(name.equals("silk_cascade"), name.equals("mirror_blossom"),
                    name.endsWith("_litter") || name.endsWith("_moss")));
            SAMPLES.put(name, block);
            ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        }
        for (String name : List.of("slate_pebbles", "veilstone", "mossy_veilstone", "azure_crystal",
                "cyan_crystal", "violet_crystal", "rose_crystal", "pearl_crystal", "exposed_roots")) {
            var block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE)
                    .noCollission().noOcclusion().strength(0.45F)
                    .lightLevel(state -> name.endsWith("_crystal") ? 3 : 0)) {
                @Override
                public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
                        net.minecraft.world.level.BlockGetter level, BlockPos pos,
                        net.minecraft.world.phys.shapes.CollisionContext context) {
                    return Block.box(2, 0, 2, 14, name.endsWith("_crystal") ? 12 : 6, 14);
                }
            });
            SAMPLES.put(name, block);
            ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        }
    }

    private FloraGeology() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FEATURES.register(bus);
        PLACEMENT.register(bus);
        MinecraftForge.EVENT_BUS.addListener(FloraGeology::commands);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TowerOfEntropy.MOD_ID, path);
    }

    private static final class PresetFilter extends PlacementFilter {
        private static final Codec<PresetFilter> CODEC = Codec.unit(new PresetFilter());

        @Override
        protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
            return context.getLevel().getLevel().dimension() == Level.OVERWORLD
                    && context.generator() instanceof NoiseBasedChunkGenerator noise
                    && noise.generatorSettings().unwrapKey().filter(key -> key.location().equals(SETTINGS)).isPresent();
        }

        @Override
        public PlacementModifierType<?> type() {
            return PRESET_FILTER.get();
        }
    }

    private static final class SurfacePlant extends BushBlock {
        private final boolean hanging;

        private final boolean floating;
        private final boolean mat;
        private final boolean coldRoots;
        private final boolean dryRoots;

        private SurfacePlant(boolean hanging, boolean floating, boolean mat) {
            this(hanging, floating, mat, 0);
        }

        private SurfacePlant(boolean hanging, boolean floating, boolean mat, int light) {
            this(hanging, floating, mat, light, false, false);
        }

        private SurfacePlant(boolean hanging, boolean floating, boolean mat, int light, boolean coldRoots, boolean dryRoots) {
            super(BlockBehaviour.Properties.copy(Blocks.FERN).pushReaction(PushReaction.DESTROY).lightLevel(state -> light));
            this.hanging = hanging;
            this.floating = floating;
            this.mat = mat || floating;
            this.coldRoots = coldRoots;
            this.dryRoots = dryRoots;
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            if (floating) return level.getFluidState(pos.below()).is(FluidTags.WATER);
            if (!hanging) {
                if (super.canSurvive(state, level, pos)) return true;
                if (!coldRoots && !dryRoots) return false;
                BlockState ground = level.getBlockState(pos.below());
                return coldRoots && (ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.PACKED_ICE)
                        || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.GRAVEL))
                        || dryRoots && (ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA)
                        || ground.is(Blocks.SANDSTONE) || ground.is(Blocks.RED_SANDSTONE));
            }
            BlockState above = level.getBlockState(pos.above());
            return above.is(this) || above.is(BlockTags.LEAVES) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
        }

        @Override
        public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
                net.minecraft.world.level.BlockGetter level, BlockPos pos,
                net.minecraft.world.phys.shapes.CollisionContext context) {
            if (hanging) return Block.box(4, 0, 4, 12, 16, 12);
            return mat ? Block.box(1, 0, 1, 15, 1, 15) : Block.box(3, 0, 3, 13, 10, 13);
        }
    }

    private enum Habitat implements StringRepresentable {
        GROUND, BANK, WATER, HANGING, STONE, DEADWOOD, MINERAL, FROST, SIGNATURE, OUTCROP;

        private static final Codec<Habitat> CODEC = StringRepresentable.fromEnum(Habitat::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private record Decoration(BlockStateProvider palette, Habitat habitat, int tries, int spread)
            implements FeatureConfiguration {
        private static final Codec<Decoration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockStateProvider.CODEC.fieldOf("palette").forGetter(Decoration::palette),
                Habitat.CODEC.fieldOf("habitat").forGetter(Decoration::habitat),
                Codec.intRange(1, 24).fieldOf("tries").forGetter(Decoration::tries),
                Codec.intRange(0, 7).fieldOf("spread").forGetter(Decoration::spread)
        ).apply(instance, Decoration::new));
    }

    private static final class SurfaceDecoration extends Feature<Decoration> {
        private SurfaceDecoration() {
            super(Decoration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<Decoration> context) {
            var config = context.config();
            var level = context.level();
            var random = context.random();
            var origin = context.origin();
            boolean placed = false;
            for (int attempt = 0; attempt < config.tries(); attempt++) {
                int spread = config.spread();
                int x = origin.getX() + random.nextInt(2 * spread + 1) - spread;
                int z = origin.getZ() + random.nextInt(2 * spread + 1) - spread;
                var pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
                if (!level.ensureCanWrite(pos) || level.isOutsideBuildHeight(pos)) continue;
                boolean signature = config.habitat() == Habitat.SIGNATURE || config.habitat() == Habitat.OUTCROP;
                boolean snowSurface = config.habitat() == Habitat.FROST || signature;
                if (snowSurface && level.getBlockState(pos.below()).is(Blocks.SNOW)) {
                    pos = pos.below();
                }
                var surface = level.getBlockState(pos);
                boolean dusting = snowSurface && surface.is(Blocks.SNOW)
                        && surface.getValue(BlockStateProperties.LAYERS) == 1;
                boolean groundCover = signature && (surface.is(Blocks.GRASS) || surface.is(Blocks.FERN)
                        || surface.is(Blocks.DEAD_BUSH));
                if (!surface.isAir() && !dusting && !groundCover) continue;
                if (signature && level instanceof net.minecraft.server.level.WorldGenRegion region
                        && !region.getBiome(origin).equals(region.getBiome(pos))) continue;
                if (config.habitat() != Habitat.WATER && !level.getFluidState(pos.below()).isEmpty()) continue;
                BlockState state = config.palette().getState(random, pos);
                placed |= switch (config.habitat()) {
                    case GROUND, SIGNATURE -> state.canSurvive(level, pos) && level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    case BANK -> hasWaterBeside(level, pos.below())
                            && state.canSurvive(level, pos) && level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    case WATER -> state.canSurvive(level, pos) && isNearBank(level, pos.below())
                            && level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    case HANGING -> hang(level, pos, state, random);
                    case STONE -> solidGround(level, pos) && level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    case MINERAL, FROST, OUTCROP -> mineralGround(level, pos, snowSurface)
                            && level.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    case DEADWOOD -> fallenLog(level, pos, state, Direction.Plane.HORIZONTAL.getRandomDirection(random),
                            2 + random.nextInt(2));
                };
            }
            return placed;
        }
    }

    private static boolean hasWaterBeside(WorldGenLevel level, BlockPos ground) {
        for (var direction : Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(ground.relative(direction)).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    private static boolean isNearBank(WorldGenLevel level, BlockPos water) {
        for (var direction : Direction.Plane.HORIZONTAL) {
            if (solidGround(level, water.relative(direction).above())) return true;
        }
        return false;
    }

    private static boolean solidGround(LevelReader level, BlockPos pos) {
        var ground = level.getBlockState(pos.below());
        return ground.isFaceSturdy(level, pos.below(), Direction.UP)
                && (ground.is(BlockTags.DIRT) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.GRAVEL)
                || ground.is(Blocks.SAND) || ground.is(Blocks.CALCITE)
                || ground.is(Blocks.MOSS_BLOCK));
    }

    private static boolean mineralGround(LevelReader level, BlockPos pos, boolean frozen) {
        var below = pos.below();
        var ground = level.getBlockState(below);
        return solidGround(level, pos) || ground.isFaceSturdy(level, below, Direction.UP)
                && (ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA) || ground.is(Blocks.SANDSTONE)
                || ground.is(Blocks.RED_SANDSTONE) || frozen && (ground.is(Blocks.SNOW_BLOCK)
                || ground.is(Blocks.ICE) || ground.is(Blocks.PACKED_ICE) || ground.is(Blocks.BLUE_ICE)));
    }

    private static boolean hang(WorldGenLevel level, BlockPos floor, BlockState state, RandomSource random) {
        for (int height = 2; height <= 9 && floor.getY() + height + 1 < level.getMaxBuildHeight(); height++) {
            BlockPos tip = floor.above(height);
            if (!level.isEmptyBlock(tip) || !state.canSurvive(level, tip)) continue;
            if (!level.ensureCanWrite(tip) || !level.setBlock(tip, state, Block.UPDATE_CLIENTS)) return false;
            if (random.nextBoolean() && level.isEmptyBlock(tip.below())) {
                level.setBlock(tip.below(), state, Block.UPDATE_CLIENTS);
            }
            return true;
        }
        return false;
    }

    private static boolean fallenLog(WorldGenLevel level, BlockPos pos, BlockState log, Direction direction, int length) {
        if (!log.hasProperty(BlockStateProperties.AXIS)) return false;
        for (int offset = 0; offset < length; offset++) {
            var part = pos.relative(direction, offset);
            if (!level.ensureCanWrite(part) || !level.isEmptyBlock(part) || !solidGround(level, part)) return false;
        }
        BlockState sideways = log.setValue(BlockStateProperties.AXIS, direction.getAxis());
        for (int offset = 0; offset < length; offset++) {
            level.setBlock(pos.relative(direction, offset), sideways, Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe_flora_gallery")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var source = context.getSource();
                    var level = source.getLevel();
                    BlockPos origin = BlockPos.containing(source.getPosition()).offset(4, 5, 4);
                    int rows = (SAMPLES.size() + 4) / 4;
                    if (level.dimension() != Level.OVERWORLD || level.isOutsideBuildHeight(origin.above(4))
                            || level.isOutsideBuildHeight(origin.below(2))) {
                        source.sendFailure(Component.translatable("commands.towerofentropy.flora_gallery.space"));
                        return 0;
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-2, -2, -2),
                            origin.offset(18, 4, (rows - 1) * 5 + 2))) {
                        if (!level.isEmptyBlock(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
                            source.sendFailure(Component.translatable("commands.towerofentropy.flora_gallery.space"));
                            return 0;
                        }
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-2, -1, -2),
                            origin.offset(18, -1, (rows - 1) * 5 + 2))) {
                        level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    int index = 0;
                    for (var entry : SAMPLES.entrySet()) {
                        BlockPos sample = origin.offset(index % 4 * 5, 0, index / 4 * 5);
                        String name = entry.getKey();
                        Block floor = name.endsWith("_crystal") || name.contains("stone") || name.endsWith("pebbles")
                                ? Blocks.ANDESITE : Blocks.PODZOL;
                        for (BlockPos pos : BlockPos.betweenClosed(sample.offset(-1, 0, -1), sample.offset(1, 0, 1))) {
                            level.setBlock(pos, floor.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                        BlockPos target = sample.above();
                        var state = entry.getValue().get().defaultBlockState();
                        if (name.equals("silk_cascade")) {
                            level.setBlock(target.above(2), Blocks.DARK_OAK_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
                            level.setBlock(target.above(), state, Block.UPDATE_CLIENTS);
                        }
                        if (name.equals("tidal_reed") || name.equals("pearl_sedge")) {
                            level.setBlock(sample.east(2), floor.defaultBlockState(), Block.UPDATE_CLIENTS);
                            level.setBlock(sample.east(), Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                        }
                        if (name.equals("mirror_blossom")) {
                            level.setBlock(sample, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                        }
                        level.setBlock(target, state, Block.UPDATE_ALL);
                        index++;
                    }
                    BlockPos log = origin.offset(index % 4 * 5, 0, index / 4 * 5);
                    for (int i = -1; i <= 1; i++) {
                        level.setBlock(log.east(i), Blocks.PODZOL.defaultBlockState(), Block.UPDATE_CLIENTS);
                        level.setBlock(log.east(i).above(), Blocks.DARK_OAK_LOG.defaultBlockState()
                                .setValue(BlockStateProperties.AXIS, Direction.Axis.X), Block.UPDATE_CLIENTS);
                    }
                    source.sendSuccess(() -> Component.translatable("commands.towerofentropy.flora_gallery",
                            origin.getX(), origin.getY(), origin.getZ()), false);
                    return SAMPLES.size() + 1;
                }));
    }
}
