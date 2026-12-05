package com.towerofentropy.world;

import com.mojang.logging.LogUtils;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

final class D008TowerCapture {
    private static BlockPos portal;
    private static Direction front;
    private static BoundingBox bounds;
    private static int ticks, streamWait;

    private D008TowerCapture() {}

    static void prepare(ServerPlayer player) {
        var level = player.serverLevel();
        var id = new ResourceLocation("towerofentropy", "dungeon_tower_glacial");
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, id));
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder),
                level.getSharedSpawnPos(), 100, false);
        if (found == null) throw new IllegalStateException("No glacial tower found");
        var start = level.getChunkAt(found.getFirst()).getStartForStructure(holder.value());
        if (start == null || start.getPieces().isEmpty()
                || !(start.getPieces().get(0) instanceof PoolElementStructurePiece piece)) {
            throw new IllegalStateException("No generated glacial tower piece at " + found.getFirst());
        }
        var origin = piece.getPosition();
        var block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("towerofentropy", "glacial_portal"));
        var template = level.getStructureManager().get(new ResourceLocation("towerofentropy", "dungeon_towers/glacial"))
                .orElseThrow();
        var settings = new StructurePlaceSettings().setRotation(piece.getRotation());
        portal = template.filterBlocks(origin, settings, block).get(0).pos().immutable();
        if (!level.getBlockState(portal).is(block)) throw new IllegalStateException("Natural portal missing at " + portal);
        bounds = start.getBoundingBox();
        for (int x = bounds.minX() >> 4; x <= bounds.maxX() >> 4; x++) {
            for (int z = bounds.minZ() >> 4; z <= bounds.maxZ() >> 4; z++) level.getChunk(x, z);
        }
        front = piece.getRotation().rotate(Direction.NORTH);
        player.setGameMode(GameType.SPECTATOR);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        level.setDayTime(2000);
        var overview = portal.relative(front, 48).relative(front.getClockWise(), 24).above(37);
        int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, overview.getX(), overview.getZ());
        if (overview.getY() < ground + 20) overview = overview.atY(ground + 20);
        view(player, overview, portal.above(18));
        LogUtils.getLogger().info("TOE_D008_NATURAL_TOWER PASS portal={} rotation={} boundingBox={}",
                portal, piece.getRotation(), start.getBoundingBox());
    }

    static void tick(Minecraft client, IntegratedServer server) {
        int tick = ++ticks;
        UUID playerId = client.player.getUUID();
        if (tick == 180) {
            if (!rendered(client) && ++streamWait < 600) {
                ticks--;
                return;
            }
            LogUtils.getLogger().info("TOE_D008_TOWER_RENDER chunksReady={} waitTicks={}", streamWait < 600, streamWait);
            shot(client, "d008-natural-glacial-tower.png");
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(playerId);
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                view(player, portal.relative(front, 5), portal);
            });
        }
        if (tick == 240) {
            shot(client, "d008-glacial-tower-entrance.png");
            client.options.hideGui = false;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(playerId);
                var level = player.serverLevel();
                level.getBlockState(portal).use(level, player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(portal), front, portal, false));
            });
        }
        if (tick == 270) {
            if (client.screen instanceof com.towerofentropy.client.ui.DungeonEntryScreen) {
                shot(client, "d008-glacial-tower-portal.png");
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(playerId);
                    if (player.containerMenu instanceof com.towerofentropy.dimensions.DungeonEntryMenu menu
                            && menu.clickMenuButton(player, 1)) {
                        LogUtils.getLogger().info("TOE_D008_TOWER_PORTAL PASS {}", player.serverLevel().dimension().location());
                    }
                });
            }
        }
        if (tick == 410) client.stop();
    }

    private static boolean rendered(Minecraft client) {
        for (int x = bounds.minX() >> 4; x <= bounds.maxX() >> 4; x++) {
            for (int z = bounds.minZ() >> 4; z <= bounds.maxZ() >> 4; z++) {
                for (int y = portal.getY() >> 4; y <= bounds.maxY() >> 4; y++) {
                    var pos = new BlockPos(x * 16, y * 16, z * 16);
                    if (!client.level.hasChunkAt(pos) || !client.levelRenderer.isChunkCompiled(pos)) return false;
                }
            }
        }
        return true;
    }

    private static void view(ServerPlayer player, BlockPos position, BlockPos focus) {
        player.teleportTo(position.getX() + .5, position.getY(), position.getZ() + .5);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(focus));
    }

    private static void shot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), message -> {});
    }
}
