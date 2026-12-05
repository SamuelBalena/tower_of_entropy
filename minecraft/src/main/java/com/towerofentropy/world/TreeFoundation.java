package com.towerofentropy.world;

import com.mojang.serialization.Codec;
import com.towerofentropy.TowerOfEntropy;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class TreeFoundation {
    private static final String ID = TowerOfEntropy.MOD_ID;
    private static final ResourceLocation SETTINGS = ResourceLocation.fromNamespaceAndPath(ID, "tree_foundation");
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final Map<String, RegistryObject<LeavesBlock>> FOLIAGE = new HashMap<>();
    private static final DeferredRegister<PlacementModifierType<?>> PLACEMENT =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, ID);
    private static final DeferredRegister<TreeDecoratorType<?>> DECORATORS =
            DeferredRegister.create(Registries.TREE_DECORATOR_TYPE, ID);
    private static final List<String> FAMILIES = List.of("natural_oak", "maple", "amethyst",
            "willow", "scots_pine", "ancient");
    private static final PresetFilter FILTER = new PresetFilter();
    private static final Codec<PresetFilter> FILTER_CODEC = Codec.unit(FILTER);
    private static final net.minecraftforge.registries.RegistryObject<PlacementModifierType<?>> PRESET_FILTER =
            PLACEMENT.register("tree_foundation_preset", () -> (PlacementModifierType<PresetFilter>) () -> FILTER_CODEC);
    private static final net.minecraftforge.registries.RegistryObject<TreeDecoratorType<SurfaceRoots>> ROOTS =
            DECORATORS.register("surface_roots", () -> new TreeDecoratorType<>(Codec.unit(new SurfaceRoots())));

    private static final RegistryObject<TreeDecoratorType<CanopyTip>> CANOPY =
            DECORATORS.register("canopy_tip", () -> new TreeDecoratorType<>(
                    net.minecraft.world.level.block.state.BlockState.CODEC.fieldOf("leaf")
                            .xmap(CanopyTip::new, tip -> tip.leaf).codec()));

    static TreeDecorator crown(net.minecraft.world.level.block.state.BlockState leaf) {
        return new CanopyTip(leaf);
    }

    static TreeDecorator recolorCrown(TreeDecorator decorator, net.minecraft.world.level.block.state.BlockState leaf) {
        return decorator instanceof CanopyTip ? crown(leaf) : decorator;
    }

    static {
        for (String color : List.of("maple_red", "maple_gold", "amethyst", "lilac", "pearl", "ink",
                "rose", "ember", "azure", "teal", "magenta", "emerald")) {
            String name = color + "_leaves";
            var block = BLOCKS.register(name, () -> new LeavesBlock(BlockBehaviour.Properties.copy(Blocks.OAK_LEAVES)));
            FOLIAGE.put(color, block);
            ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        }
    }

    private TreeFoundation() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        PLACEMENT.register(bus);
        DECORATORS.register(bus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(TreeFoundation::commands);
    }

    static boolean hasFoliage(String color) {
        return FOLIAGE.containsKey(color);
    }

    static Block foliage(String color) {
        return FOLIAGE.get(color).get();
    }

    static boolean isTreeWorld(Level level, net.minecraft.world.level.chunk.ChunkGenerator generator) {
        return level.dimension() == Level.OVERWORLD
                && generator instanceof NoiseBasedChunkGenerator noise
                && noise.generatorSettings().unwrapKey().filter(key -> key.location().equals(SETTINGS)
                        || key.location().equals(FloraGeology.SETTINGS)).isPresent();
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe_tree_gallery")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var source = context.getSource();
                    var level = source.getLevel();
                    if (level.dimension() != Level.OVERWORLD) return 0;
                    BlockPos origin = BlockPos.containing(source.getPosition()).offset(8, 0, 8);
                    var features = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
                    var generator = level.getChunkSource().getGenerator();
                    int placed = 0;
                    for (int row = 0; row < FAMILIES.size(); row++) {
                        for (int column = 0; column < 2; column++) {
                            int x = origin.getX() + column * 24;
                            int z = origin.getZ() + row * 24;
                            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                    new BlockPos(x, 0, z));
                            var id = ResourceLocation.fromNamespaceAndPath(ID, FAMILIES.get(row) + "_" + column);
                            var feature = features.get(id);
                            if (feature != null && feature.place(level, generator, RandomSource.create(42L + 31L * row + column), pos)) {
                                placed++;
                            }
                        }
                    }
                    int result = placed;
                    source.sendSuccess(() -> Component.translatable("commands.towerofentropy.tree_gallery",
                            result, origin.getX(), origin.getZ()), false);
                    return placed;
                }));
    }

    private static final class PresetFilter extends PlacementFilter {
        @Override
        protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
            return isTreeWorld(context.getLevel().getLevel(), context.generator());
        }

        @Override
        public PlacementModifierType<?> type() {
            return PRESET_FILTER.get();
        }
    }

    private static final class CanopyTip extends TreeDecorator {
        private final net.minecraft.world.level.block.state.BlockState leaf;

        private CanopyTip(net.minecraft.world.level.block.state.BlockState leaf) {
            this.leaf = leaf;
        }

        @Override
        protected TreeDecoratorType<?> type() {
            return CANOPY.get();
        }

        @Override
        public void place(Context context) {
            if (context.logs().isEmpty() || context.leaves().isEmpty()) return;
            int top = context.logs().get(context.logs().size() - 1).getY();
            for (BlockPos log : context.logs()) {
                if (log.getY() < top - 2 && !exposedInCanopy(context, log)) continue;
                BlockPos crown = log.above();
                if (context.isAir(crown)) context.setBlock(crown, leaf);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos shoulder = log.relative(side);
                    if (context.isAir(shoulder)) context.setBlock(shoulder, leaf);
                    if (log.getY() == top) {
                        BlockPos upperShoulder = crown.relative(side);
                        if (context.isAir(upperShoulder)) context.setBlock(upperShoulder, leaf);
                    }
                }
            }
        }

        private static boolean exposedInCanopy(Context context, BlockPos log) {
            if (!context.isAir(log.above())) return false;
            int leafySides = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos neighbor = log.relative(side);
                if (context.level().isStateAtPosition(neighbor, state -> state.is(net.minecraft.tags.BlockTags.LEAVES))
                        || context.level().isStateAtPosition(neighbor.below(), state -> state.is(net.minecraft.tags.BlockTags.LEAVES))) {
                    if (++leafySides >= 2) return true;
                }
            }
            return false;
        }
    }

    private static final class SurfaceRoots extends TreeDecorator {
        @Override
        protected TreeDecoratorType<?> type() {
            return ROOTS.get();
        }

        @Override
        public void place(Context context) {
            if (context.logs().isEmpty()) return;
            BlockPos base = context.logs().get(0);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                int reach = 1 + context.random().nextInt(3);
                for (int offset = 1; offset <= reach; offset++) {
                    BlockPos root = base.relative(direction, offset);
                    if (context.isAir(root) && context.level().isStateAtPosition(root.below(),
                            state -> state.is(net.minecraft.tags.BlockTags.DIRT))) {
                        context.setBlock(root, Blocks.MANGROVE_ROOTS.defaultBlockState());
                    } else if (!context.logs().contains(root)) {
                        break;
                    }
                }
            }
        }
    }
}
