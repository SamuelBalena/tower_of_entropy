package com.towerofentropy.client;


import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.towerofentropy.world.VineFoundation;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class EnvironmentalColors {
    @SubscribeEvent
    public static void tint(RegisterColorHandlersEvent.Block event) {
        event.register((state,level,pos,index)->{
            if(level==null || pos==null) return 0x7CBD6B;
            return turf(BiomeColors.getAverageGrassColor(level,pos),pos.getX(),pos.getZ());
        },Blocks.GRASS_BLOCK,Blocks.GRASS,Blocks.TALL_GRASS,Blocks.FERN,Blocks.LARGE_FERN);
        event.register((state,level,pos,index)->level==null || pos==null ? 0x48B518 : vine(level,pos),Blocks.VINE);
        VineFoundation.forEach((block,color)->event.register((state,level,pos,index)->color,block));
    }

    @SubscribeEvent
    public static void itemTint(RegisterColorHandlersEvent.Item event) {
        VineFoundation.forEach((block,color)->event.register((stack,index)->color,block.asItem()));
    }

    private static int vine(BlockAndTintGetter level,BlockPos pos) {
        var cursor=pos.mutable();
        var neighbor=pos.mutable();
        for(int i=0;i<16;i++,cursor.move(Direction.UP)) {
            var vine=level.getBlockState(cursor);
            if(!vine.is(Blocks.VINE)) break;
            for(Direction side:Direction.Plane.HORIZONTAL) {
                if(!vine.getValue(VineBlock.getPropertyForFace(side))) continue;
                int color=leaf(level,neighbor.setWithOffset(cursor,side));
                if(color>=0) return color;
            }
            int above=leaf(level,neighbor.setWithOffset(cursor,Direction.UP));
            if(above>=0) return above;
        }
        return BiomeColors.getAverageFoliageColor(level,pos);
    }

    private static int leaf(BlockAndTintGetter level,BlockPos pos) {
        var state=level.getBlockState(pos);
        if(!(state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock)) return -1;
        return VineFoundation.leafColor(state.getBlock());
    }

    public static int turf(int rgb,int x,int z) {
        double variation=Math.sin(x*.071+Math.sin(z*.031))*Math.cos(z*.057+x*.013);
        double scale=1+variation*.08;
        int r=Mth.clamp((int)Math.round((rgb>>16&255)*scale),0,255);
        int g=Mth.clamp((int)Math.round((rgb>>8&255)*scale),0,255);
        int b=Mth.clamp((int)Math.round((rgb&255)*scale),0,255);
        return r<<16 | g<<8 | b;
    }

    private EnvironmentalColors() {}
}
