package com.towerofentropy.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

record CaveDensity(DensityFunction climate) implements DensityFunction {
    private static final KeyDispatchDataCodec<CaveDensity> CODEC = KeyDispatchDataCodec.of(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("climate").xmap(CaveDensity::new, CaveDensity::climate));
    private static final DeferredRegister<Codec<? extends DensityFunction>> TYPES =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, "towerofentropy");

    static {
        TYPES.register("themed_caves", CODEC::codec);
        TYPES.register("themed_cave_floodedness", Floodedness.CODEC::codec);
    }
    static void register(IEventBus bus) { TYPES.register(bus); }

    @Override public double compute(FunctionContext context) {
        var sample = CaveRegions.sample(context.blockX(), context.blockY(), context.blockZ(), climate);
        return sample == null ? 2 : sample.density() * .48;
    }
    @Override public void fillArray(double[] values, ContextProvider context) { context.fillAllDirectly(values, this); }
    @Override public DensityFunction mapAll(Visitor visitor) { return visitor.apply(new CaveDensity(climate.mapAll(visitor))); }
    @Override public double minValue() { return -1; }
    @Override public double maxValue() { return 2; }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }

    record Floodedness(DensityFunction climate, DensityFunction original) implements DensityFunction {
        private static final KeyDispatchDataCodec<Floodedness> CODEC = KeyDispatchDataCodec.of(
                RecordCodecBuilder.mapCodec(builder -> builder.group(
                        DensityFunction.HOLDER_HELPER_CODEC.fieldOf("climate").forGetter(Floodedness::climate),
                        DensityFunction.HOLDER_HELPER_CODEC.fieldOf("original").forGetter(Floodedness::original)
                ).apply(builder, Floodedness::new)));

        @Override public double compute(FunctionContext context) {
            var cave = CaveRegions.sample(context.blockX(), context.blockY(), context.blockZ(), climate);
            if (cave == null) return original.compute(context);
            if (cave.biome() != CaveRegions.DROWNED_GROTTO) return -1;
            // The lowest basins retain a higher water table. Above them leave the vanilla aquifer in charge.
            return context.blockY() < -23 ? Math.max(.40, original.compute(context)) : original.compute(context);
        }
        @Override public void fillArray(double[] data, ContextProvider context) { context.fillAllDirectly(data, this); }
        @Override public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Floodedness(climate.mapAll(visitor), original.mapAll(visitor)));
        }
        @Override public double minValue() { return Math.min(-1, original.minValue()); }
        @Override public double maxValue() { return Math.max(-1, original.maxValue()); }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
    }
}
