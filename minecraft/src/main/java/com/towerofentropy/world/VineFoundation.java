package com.towerofentropy.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class VineFoundation {
    private static final String MOD_ID="towerofentropy";
    private static final Map<String,Integer> COLORS=Map.ofEntries(
            Map.entry("maple_red",0xAD514B),Map.entry("maple_gold",0xBA8F46),
            Map.entry("amethyst",0x946ABA),Map.entry("lilac",0xB88FCB),
            Map.entry("pearl",0xCED9EA),Map.entry("ink",0x565064),
            Map.entry("rose",0xBA6D91),Map.entry("ember",0xB56845),
            Map.entry("azure",0x6A93CE),Map.entry("teal",0x5F9A9F),
            Map.entry("magenta",0xA4539A),Map.entry("emerald",0x52896D));
    private static final Map<String,RegistryObject<VineBlock>> VINES=new LinkedHashMap<>();
    private static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,MOD_ID);
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,MOD_ID);
    private static final DeferredRegister<TreeDecoratorType<?>> DECORATORS=
            DeferredRegister.create(net.minecraft.core.registries.Registries.TREE_DECORATOR_TYPE,MOD_ID);
    private static final RegistryObject<TreeDecoratorType<CanopyVines>> CANOPY=DECORATORS.register(
            "canopy_vines",()->new TreeDecoratorType<>(CanopyVines.CODEC));
    static {
        for(String color:COLORS.keySet()) {
            String id=color+"_vine";
            var block=BLOCKS.register(id,()->new VineBlock(BlockBehaviour.Properties.copy(Blocks.VINE)));
            VINES.put(color,block);
            ITEMS.register(id,()->new BlockItem(block.get(),new Item.Properties()));
        }
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        DECORATORS.register(bus);
    }

    public static void forEach(BiConsumer<Block,Integer> consumer) {
        VINES.forEach((key,block)->consumer.accept(block.get(),COLORS.get(key)));
    }

    public static int leafColor(Block leaf) {
        String family=family(ForgeRegistries.BLOCKS.getKey(leaf));
        return COLORS.getOrDefault(family,-1);
    }

    private static String family(ResourceLocation id) {
        if(id==null || !id.getNamespace().equals(MOD_ID) || !id.getPath().endsWith("_leaves")) return "";
        return id.getPath().substring(0,id.getPath().length()-7);
    }

    private static final class CanopyVines extends TreeDecorator {
        private static final Codec<CanopyVines> CODEC=RecordCodecBuilder.create(instance->instance.group(
                Codec.floatRange(0,1).fieldOf("probability").forGetter(vine->vine.probability)).apply(instance,CanopyVines::new));
        private final float probability;

        private CanopyVines(float probability) { this.probability=probability; }
        @Override protected TreeDecoratorType<?> type() { return CANOPY.get(); }
        @Override public void place(Context context) {
            var sampled=new Block[1];
            java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> capture=state->{
                sampled[0]=state.getBlock();
                return true;
            };
            int floor=context.logs().stream().mapToInt(BlockPos::getY).min().orElse(Integer.MIN_VALUE);
            for(BlockPos leaf:context.leaves()) {
                if(!context.level().isStateAtPosition(leaf,capture)) continue;
                var variant=VINES.get(family(ForgeRegistries.BLOCKS.getKey(sampled[0])));
                var vine=variant==null?Blocks.VINE:variant.get();
                for(Direction direction:Direction.Plane.HORIZONTAL) {
                    if(context.random().nextFloat()>=probability) continue;
                    BlockPos tip=leaf.relative(direction);
                    var state=vine.defaultBlockState().setValue(VineBlock.getPropertyForFace(direction.getOpposite()),true);
                    for(int i=0;i<3 && tip.getY()>floor+2 && context.isAir(tip);i++,tip=tip.below()) context.setBlock(tip,state);
                }
            }
        }
    }
    private VineFoundation() {}
}
