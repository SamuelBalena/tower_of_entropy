package com.towerofentropy.world;

import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Fills sparse surface cells near explorers using the biome's natural animal pool. */
@Mod.EventBusSubscriber(modid="towerofentropy")
public final class OverworldWildlife {
    private static final int CELL_SIZE=64, CELL_TARGET=4, LOCAL_LIMIT=36, INTERVAL=20;
    private static final int MIN_DISTANCE=32, MAX_DISTANCE=96, ATTEMPTS=12;
    private static final boolean QA=Boolean.getBoolean("toe.wildlife.qa");
    private record Cell(int x,int z) {
        static Cell at(int x,int z) {
            return new Cell(Math.floorDiv(x,CELL_SIZE),Math.floorDiv(z,CELL_SIZE));
        }
    }

    private OverworldWildlife() {}

    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || !(event.level instanceof ServerLevel level)
                || level.dimension()!=ServerLevel.OVERWORLD || level.getGameTime()%INTERVAL!=0
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (var player:level.players()) {
            if (player.isAlive() && !player.isSpectator()) replenish(level,player);
        }
    }

    private static void replenish(ServerLevel level,ServerPlayer player) {
        var position=player.blockPosition();
        int surface=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,position.getX(),position.getZ());
        if (position.getY()<surface-20) return;
        int searchRadius=MAX_DISTANCE+CELL_SIZE;
        var animals=level.getEntitiesOfClass(Animal.class,player.getBoundingBox().inflate(searchRadius,64,searchRadius),
                animal->animal.isAlive() && !(animal instanceof Enemy));
        var counts=new HashMap<Cell,Integer>();
        int nearby=0;
        for (var animal:animals) {
            var pos=animal.blockPosition();
            counts.merge(Cell.at(pos.getX(),pos.getZ()),1,Integer::sum);
            if (Math.abs(pos.getX()-position.getX())<=MAX_DISTANCE
                    && Math.abs(pos.getZ()-position.getZ())<=MAX_DISTANCE) nearby++;
        }
        if (nearby>=LOCAL_LIMIT) return;
        var random=level.getRandom();
        for (int attempt=0;attempt<ATTEMPTS;attempt++) {
            int dx=random.nextInt(2*MAX_DISTANCE+1)-MAX_DISTANCE;
            int dz=random.nextInt(2*MAX_DISTANCE+1)-MAX_DISTANCE;
            int distance=dx*dx+dz*dz;
            if (distance<MIN_DISTANCE*MIN_DISTANCE || distance>MAX_DISTANCE*MAX_DISTANCE) continue;
            int x=position.getX()+dx, z=position.getZ()+dz;
            if (counts.getOrDefault(Cell.at(x,z),0)>=CELL_TARGET) continue;
            var column=new BlockPos(x,position.getY(),z);
            if (!level.isPositionEntityTicking(column) || !level.getWorldBorder().isWithinBounds(column)) continue;
            if (spawnAnimal(level,x,z)) return;
        }
    }

    private static boolean spawnAnimal(ServerLevel level,int x,int z) {
        int surface=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
        var pos=new BlockPos(x,surface,z);
        if (level.isOutsideBuildHeight(pos) || !level.getFluidState(pos.below()).isEmpty()) return false;
        var random=level.getRandom();
        var entry=level.getBiome(pos).value().getMobSettings().getMobs(MobCategory.CREATURE).getRandom(random);
        if (entry.isEmpty()) return false;
        var type=entry.get().type;
        double spawnX=x+.5, spawnZ=z+.5;
        if (level.getNearestPlayer(spawnX,surface,spawnZ,MIN_DISTANCE,false)!=null
                || !NaturalSpawner.isSpawnPositionOk(SpawnPlacements.getPlacementType(type),level,pos,type)
                || !SpawnPlacements.checkSpawnRules(type,level,MobSpawnType.NATURAL,pos,random)
                || !(type.create(level) instanceof Animal animal) || animal instanceof Enemy) return false;
        animal.moveTo(spawnX,surface,spawnZ,random.nextFloat()*360,0);
        if (!ForgeEventFactory.checkSpawnPosition(animal,level,MobSpawnType.NATURAL)) return false;
        ForgeEventFactory.onFinalizeSpawn(animal,level,level.getCurrentDifficultyAt(pos),MobSpawnType.NATURAL,null,null);
        boolean spawned=level.addFreshEntity(animal);
        if (spawned && QA) com.mojang.logging.LogUtils.getLogger().info(
                "TOE_WILDLIFE_QA spawned type={} position={} cell={}",type,pos,Cell.at(x,z));
        return spawned;
    }
}
