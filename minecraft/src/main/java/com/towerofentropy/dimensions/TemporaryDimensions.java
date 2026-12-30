package com.towerofentropy.dimensions;

import com.mojang.logging.LogUtils;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "towerofentropy")
public final class TemporaryDimensions {
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();
    private static final String RETURN = "TowerTemporaryReturn";
    private static final String ELIGIBLE_KILL = "TowerDungeonNaturalSpawn";
    private static final UUID BOSS_HEALTH_MOD_UUID = UUID.fromString("8a4d9b12-6f3c-4e1a-9b2d-3c5e7f1a2b4c");
    private static final int MAX_INSTANCES = 4;
    private static final Map<UUID, Instance> INSTANCES = new HashMap<>();
    private static final Set<UUID> PORTAL_TRAVEL = new HashSet<>();

    private enum State { CREATING, ACTIVE, BOSS_DEFEATED, UNLOADING, DELETING, FAILED }

    private static final class Instance {
        InstanceStorage.Entry entry;
        DimensionTheme theme;
        ServerLevel level;
        State state = State.CREATING;
        long emptySince = -1;
        boolean completedExit;
        CompletableFuture<Void> deletion;
        final TowerRunRules.RunState run;
        final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.towerofentropy.volcanic_guardian"),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

        Instance(InstanceStorage.Entry entry) {
            this.entry = entry;
            this.run = entry.toRunState();
            bar.setName(Component.translatable("entity.towerofentropy.guardian." + entry.theme()));
        }

        BlockPos entrance() { return BlockPos.of(entry.entrance()); }
        BlockPos arena() { return BlockPos.of(entry.arena()); }
        ResourceKey<Level> key() { return InfiniverseBackend.key(entry.id()); }
    }

    private TemporaryDimensions() {}

    /** Direct tower portal entry: skips manual difficulty selection and uses unified HARD difficulty. */
    static boolean activateFromPortal(ServerPlayer player, BlockPos portal, String themeName) {
        if (player.level().dimension() != Level.OVERWORLD) return false;
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                new ResourceLocation("towerofentropy", "dungeon_tower_" + themeName));
        boolean tower = player.serverLevel().structureManager().getStructureWithPieceAt(portal, key).isValid();
        int reference = com.towerofentropy.rpg.RpgData.level(com.towerofentropy.rpg.RpgData.data(player));
        boolean entered = activate(player, themeName, DungeonDifficulty.HARD, reference);
        if (entered && tower) com.towerofentropy.rpg.Titles.distinct(player, "towers", themeName);
        return entered;
    }

    static boolean activate(ServerPlayer player, String themeName) {
        return activate(player, themeName, DungeonDifficulty.HARD);
    }

    static boolean activate(ServerPlayer player, String themeName, DungeonDifficulty difficulty) {
        return activate(player, themeName, DungeonDifficulty.HARD,
                com.towerofentropy.rpg.RpgData.level(com.towerofentropy.rpg.RpgData.data(player)));
    }

    static boolean activate(ServerPlayer player, String themeName, DungeonDifficulty difficulty, int referenceLevel) {
        if (player.level().dimension() != Level.OVERWORLD || player.getPersistentData().contains(RETURN)
                || INSTANCES.values().stream().filter(instance -> instance.state == State.ACTIVE
                        || instance.state == State.BOSS_DEFEATED || instance.state == State.CREATING
                        || instance.state == State.FAILED && instance.level != null).count() >= MAX_INSTANCES
                || player.level().getDifficulty() == Difficulty.PEACEFUL) {
            LOGGER.debug("[Dungeon] Entry refused player={} theme={} dimension={} instances={} returnPending={}",
                    player.getScoreboardName(), themeName, player.level().dimension().location(), INSTANCES.size(),
                    player.getPersistentData().contains(RETURN));
            message(player, "unavailable");
            return false;
        }
        MinecraftServer server = player.serverLevel().getServer();
        UUID id = UUID.randomUUID();
        var entry = new InstanceStorage.Entry(id, themeName, System.currentTimeMillis(), 0, 0, null, false,
                referenceLevel, difficulty);
        var instance = new Instance(entry);
        try {
            instance.theme = DimensionTheme.read(server, themeName);
            var stem = instance.theme.stem(server);
            INSTANCES.put(id, instance);
            var storage = InstanceStorage.get(server);
            storage.put(entry);
            LOGGER.info("[Dungeon] Creating instance {} theme={} difficulty={} referenceLevel={}",
                    id, themeName, difficulty.id(), entry.referenceLevel());
            instance.level = InfiniverseBackend.create(server, instance.key(), stem);
            setBorder(instance);
            var arena = VolcanicArena.prepare(instance.level, instance.theme);
            var entrance = VolcanicArena.prepareEntrance(instance.level, instance.theme);
            var boss = VolcanicArena.createGuardian(instance.level, arena, instance.theme);
            instance.entry = new InstanceStorage.Entry(id, themeName, entry.created(), entrance.asLong(),
                    arena.asLong(), boss.getUUID(), false, entry.referenceLevel(), entry.difficulty());
            if (!instance.level.addFreshEntity(boss)) throw new IllegalStateException("Unable to spawn volcanic guardian");
            storage.put(instance.entry);
            instance.state = State.ACTIVE;
            LOGGER.info("[Dungeon] Instance {} ready seed={} arena={} boss={}", id, instance.level.getSeed(), arena, boss.getUUID());
            return enter(player, instance);
        } catch (IOException | RuntimeException failure) {
            LOGGER.error("[Dungeon] Creation failed for {}", id, failure);
            if (INSTANCES.containsKey(id)) {
                instance.level = server.getLevel(instance.key());
                if (instance.level == null && !InfiniverseBackend.detached(server, instance.key())) instance.state = State.FAILED;
                else beginUnload(server, instance);
            }
            message(player, "unavailable");
            return false;
        }
    }

    private static boolean enter(ServerPlayer player, Instance instance) {
        if (player.level().dimension() != Level.OVERWORLD || player.getPersistentData().contains(RETURN) || instance.completedExit
                || instance.state != State.ACTIVE && instance.state != State.BOSS_DEFEATED) return false;
        var position = new CompoundTag();
        position.putUUID("id", instance.entry.id());
        position.putDouble("x", player.getX());
        position.putDouble("y", player.getY());
        position.putDouble("z", player.getZ());
        position.putFloat("yaw", player.getYRot());
        position.putFloat("pitch", player.getXRot());
        player.getPersistentData().put(RETURN, position);
        BlockPos entrance = instance.entrance();
        transfer(player, instance.level, entrance.getX() + .5, entrance.getY(), entrance.getZ() + .5, 0, 0);
        if (player.level() != instance.level) {
            player.getPersistentData().remove(RETURN);
            return false;
        }
        syncRunToPlayer(player, instance);
        LOGGER.info("[Dungeon] Player {} entered {}", player.getScoreboardName(), instance.entry.id());
        return true;
    }

    static boolean leave(ServerPlayer player, boolean administrative) {
        return leave(player, administrative, false);
    }

    private static boolean leave(ServerPlayer player, boolean administrative, boolean keep) {
        var instance = lookup(player.level());
        if (!administrative && (instance == null || instance.state != State.BOSS_DEFEATED)) {
            message(player, "locked");
            return false;
        }
        if (instance == null && !player.getPersistentData().contains(RETURN)) return false;
        boolean returned = returnToOverworld(player);
        if(returned && !administrative && instance!=null) {
            com.towerofentropy.rpg.Titles.complete(player,instance.entry.theme(),instance.entry.difficulty()==DungeonDifficulty.HARD);
        }
        if (returned && instance != null && !keep && instance.level.players().isEmpty()) {
            instance.completedExit = true;
            LOGGER.info("[Dungeon] Explicit last exit scheduled cleanup for {}", instance.entry.id());
        }
        return returned;
    }

    private static boolean returnToOverworld(ServerPlayer player) {
        var data = player.getPersistentData().getCompound(RETURN);
        var overworld = player.serverLevel().getServer().overworld();
        double x = data.getDouble("x"), y = data.getDouble("y"), z = data.getDouble("z");
        if (!data.hasUUID("id") || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || !safe(overworld, BlockPos.containing(x, y, z))) {
            BlockPos spawn = overworld.getSharedSpawnPos();
            boolean found = false;
            for (var candidate : BlockPos.spiralAround(spawn, 8, net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.SOUTH)) {
                var surface = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, candidate);
                if (!safe(overworld, surface)) continue;
                x = surface.getX() + .5;
                y = surface.getY();
                z = surface.getZ() + .5;
                found = true;
                break;
            }
            if (!found) return false;
        }
        transfer(player, overworld, x, y, z, data.getFloat("yaw"), data.getFloat("pitch"));
        if (player.level() != overworld) return false;
        player.getPersistentData().remove(RETURN);
        TowerRunNetwork.clear(player);
        LOGGER.info("[Dungeon] Player {} returned to the Overworld", player.getScoreboardName());
        return true;
    }

    private static void transfer(ServerPlayer player, ServerLevel destination, double x, double y, double z,
            float yaw, float pitch) {
        PORTAL_TRAVEL.add(player.getUUID());
        try {
            player.teleportTo(destination, x, y, z, yaw, pitch);
            if (player.serverLevel() == destination)
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket(destination.getWorldBorder()));
        } finally {
            PORTAL_TRAVEL.remove(player.getUUID());
        }
    }

    private static boolean safe(ServerLevel level, BlockPos position) {
        var support = level.getBlockState(position.below());
        return level.getWorldBorder().isWithinBounds(position) && level.isInWorldBounds(position)
                && level.isEmptyBlock(position) && level.isEmptyBlock(position.above())
                && support.isFaceSturdy(level, position.below(), net.minecraft.core.Direction.UP)
                && !support.is(Blocks.MAGMA_BLOCK) && !support.is(Blocks.CACTUS);
    }

    private static void setBorder(Instance instance) {
        InfiniverseBackend.separateBorder(instance.level);
        var border = instance.level.getWorldBorder();
        border.setCenter(instance.theme.centerX() + .5, instance.theme.centerZ() + .5);
        border.setSize(instance.theme.width());
        border.setDamagePerBlock(0);
        border.setWarningBlocks(0);
        border.setWarningTime(0);
    }

    private static Instance lookup(Level level) {
        return INSTANCES.get(InfiniverseBackend.instanceId(level.dimension()));
    }

    public static int referenceLevel(ServerLevel level) {
        var instance = lookup(level);
        return instance == null ? 0 : instance.entry.referenceLevel();
    }

    public static int mobLevel(ServerLevel level, int variation, int limit) {
        var instance = lookup(level);
        return instance == null ? 0 : instance.entry.difficulty().level(instance.entry.referenceLevel(), variation, limit);
    }

    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        var server = event.getServer();
        for (var entry : InstanceStorage.get(server).entries().values()) {
            var instance = new Instance(entry);
            INSTANCES.put(entry.id(), instance);
            instance.level = server.getLevel(instance.key());
            if (instance.level == null) {
                if (InfiniverseBackend.detached(server, instance.key())) beginDelete(server, instance);
                else instance.state = State.FAILED;
                continue;
            }
            try {
                instance.theme = DimensionTheme.read(server, entry.theme());
                setBorder(instance);
                if (entry.boss() == null) beginUnload(server, instance);
                else instance.state = entry.defeated() ? State.BOSS_DEFEATED : State.ACTIVE;
            } catch (IOException | RuntimeException failure) {
                instance.state = State.FAILED;
                LOGGER.error("[Dungeon] Cannot recover instance {}", entry.id(), failure);
            }
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        INSTANCES.clear();
        PORTAL_TRAVEL.clear();
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.getPersistentData().contains(RETURN)) {
            TowerRunNetwork.clear(player);
            return;
        }
        var data = player.getPersistentData().getCompound(RETURN);
        var instance = data.hasUUID("id") ? INSTANCES.get(data.getUUID("id")) : null;
        if (instance == null || instance.level != player.level()
                || instance.state != State.ACTIVE && instance.state != State.BOSS_DEFEATED) {
            returnToOverworld(player);
        } else {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket(instance.level.getWorldBorder()));
            syncRunToPlayer(player, instance);
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        var data = event.getOriginal().getPersistentData();
        if (data.contains(RETURN)) event.getEntity().getPersistentData().put(RETURN, data.getCompound(RETURN).copy());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.getPersistentData().contains(RETURN)) return;
        var progress = player.getPersistentData().getCompound(RETURN);
        var instance = progress.hasUUID("id") ? INSTANCES.get(progress.getUUID("id")) : null;
        boolean returned = returnToOverworld(player);
        if (!returned && player.level().dimension() == Level.OVERWORLD) {
            player.getPersistentData().remove(RETURN);
            returned = true;
        }
        if (returned && instance != null && instance.level.players().isEmpty()) {
            instance.completedExit = true;
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        var instance = lookup(event.getLevel());
        if (instance == null || instance.theme == null || !(event.getEntity() instanceof Mob mob)) return;
        if (!instance.theme.creatures().contains(mob.getType()) && !mob.getUUID().equals(instance.entry.boss())) {
            event.setCanceled(true);
        } else if (mob instanceof net.minecraft.world.entity.monster.hoglin.Hoglin hoglin
                && instance.entry.theme().equals("crimson")) {
            hoglin.setImmuneToZombification(true);
            LOGGER.debug("[Dungeon] Hoglin immunity set uuid={} dimension={} health={} tick={}",
                    hoglin.getUUID(), event.getLevel().dimension().location(), hoglin.getHealth(), event.getLevel().getGameTime());
        }
    }

    @SubscribeEvent
    public static void markNaturalSpawn(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn event) {
        var type = event.getSpawnType();
        if ((type == net.minecraft.world.entity.MobSpawnType.NATURAL
                || type == net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION)
                && lookup(event.getLevel().getLevel()) != null) {
            event.getEntity().getPersistentData().putBoolean(ELIGIBLE_KILL, true);
        }
    }

    @SubscribeEvent
    public static void preventOtherPortals(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !PORTAL_TRAVEL.contains(player.getUUID())
                && (lookup(player.level()) != null || InfiniverseBackend.instanceId(event.getDimension()) != null)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void bossDamage(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        var instance = lookup(event.getEntity().level());
        if (instance != null && instance.theme != null && event.getSource().getEntity() != null
                && event.getSource().getEntity().getUUID().equals(instance.entry.boss())) {
            double mult = TowerRunRules.specForTier(instance.run.tier()).damageMultiplier();
            event.setAmount((float) (instance.theme.bossDamage() * mult));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void bossDefeated(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        var instance = lookup(event.getEntity().level());
        if (instance != null && instance.state == State.ACTIVE
                && event.getEntity() instanceof Mob mob
                && (mob.getPersistentData().getBoolean(ELIGIBLE_KILL) || mob instanceof net.minecraft.world.entity.monster.Enemy)
                && event.getSource().getEntity() instanceof ServerPlayer player && player.level() == instance.level
                && !mob.getUUID().equals(instance.entry.boss())) {
            mob.getPersistentData().remove(ELIGIBLE_KILL);
            int milestone = instance.run.onKill();
            persistRun(instance);
            applyBossScalingIfLoaded(instance);
            syncRunToAll(instance);
            if (milestone == TowerRunRules.MILESTONE_1 || milestone == TowerRunRules.MILESTONE_2) {
                player.sendSystemMessage(Component.literal(
                        "§6[Torre] §fVocê atingiu §e" + milestone + " abates§f (" + TowerRunRules.specForTier(instance.run.tier()).bonusLabel()
                        + ")! Deseja ser teleportado para o boss? Pressione §a[Y] Sim§f ou §c[N] Não§f."));
            } else if (milestone == TowerRunRules.MILESTONE_3) {
                player.sendSystemMessage(Component.literal(
                        "§c[Torre] §fMeta máxima §e75/75§f atingida (" + TowerRunRules.specForTier(instance.run.tier()).bonusLabel()
                        + ")! Último aviso — pressione §a[Y] Sim§f para teleportar ao boss."));
            }
        }
        if (instance == null || instance.state != State.ACTIVE
                || !event.getEntity().getUUID().equals(instance.entry.boss())) return;
        instance.run.onBossDefeated();
        instance.state = State.BOSS_DEFEATED;
        instance.bar.removeAllPlayers();
        if (instance.run.claimRewardOnce()) {
            double killerLuck = event.getSource().getEntity() instanceof ServerPlayer killer
                    ? com.towerofentropy.rpg.GearRolls.total(killer, com.towerofentropy.rpg.GearRolls.Stat.LUCK) : 0.0;
            BlockPos chestPos = TowerLootChest.spawn(instance.level, instance.arena().south(3), instance.run.tier(), killerLuck);
            var spec = TowerRunRules.specForTier(instance.run.tier());
            for (var p : instance.level.players()) {
                p.sendSystemMessage(Component.literal(
                        "§6[Torre] §aBoss derrotado! §fBaú de recompensa gerado em §e" + chestPos.toShortString()
                        + " §f(" + spec.bonusLabel() + ")."));
            }
        }
        persistRun(instance);
        syncRunToAll(instance);
        instance.level.setBlockAndUpdate(instance.arena().south(5), DimensionPortals.EXIT.get().defaultBlockState());
        LOGGER.info("[Dungeon] Guardian defeated at tier={} and exit opened for {}", instance.run.tier(), instance.entry.id());
    }

    static void handlePromptResponse(ServerPlayer player, boolean accept) {
        var instance = lookup(player.level());
        if (instance == null || instance.state != State.ACTIVE) return;
        var action = instance.run.respondPrompt(accept);
        if (action == TowerRunRules.RunState.PromptAction.NONE) return;
        persistRun(instance);
        syncRunToAll(instance);
        if (action == TowerRunRules.RunState.PromptAction.TELEPORT) {
            teleportNearBoss(player, instance);
        } else if (action == TowerRunRules.RunState.PromptAction.DECLINED) {
            player.displayClientMessage(Component.literal(
                    "§e[Torre] §fNova meta da quest: §6" + instance.run.kills() + " / " + instance.run.currentTarget() + " abates§f."), true);
        }
    }

    private static boolean teleportNearBoss(ServerPlayer player, Instance instance) {
        var level = instance.level;
        BlockPos arena = instance.arena();
        // Ensure arena chunks are loaded before finding a safe spot and teleporting
        for (int cx = (arena.getX() - 16) >> 4; cx <= (arena.getX() + 16) >> 4; cx++) {
            for (int cz = (arena.getZ() - 16) >> 4; cz <= (arena.getZ() + 16) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        var bossEntity = level.getEntity(instance.entry.boss());
        BlockPos bossPos = bossEntity != null ? bossEntity.blockPosition() : arena;
        applyBossScalingIfLoaded(instance);

        var spot = TowerRunRules.findSafeTeleport(
                bossPos.getX(), bossPos.getY(), bossPos.getZ(),
                (x, z) -> level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z),
                (x, y, z) -> safe(level, new BlockPos(x, y, z)) && level.isEmptyBlock(new BlockPos(x, y + 2, z))
        );
        if (spot == null) {
            // Fallback to north bridge of VolcanicArena
            BlockPos fallback = arena.north(10);
            spot = TowerRunRules.facingPoint(fallback.getX() + 0.5, fallback.getY(), fallback.getZ() + 0.5,
                    bossPos.getX() + 0.5, bossPos.getY() + 1.0, bossPos.getZ() + 0.5);
        }
        player.teleportTo(level, spot.x(), spot.y(), spot.z(), spot.yaw(), spot.pitch());
        // Short post-teleport invulnerability (3s / 60 ticks) to prevent hit-kill on arrival
        player.invulnerableTime = Math.max(player.invulnerableTime, TowerRunRules.POST_TELEPORT_INVULN_TICKS);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,
                TowerRunRules.POST_TELEPORT_INVULN_TICKS, 4, false, false, true));
        player.displayClientMessage(Component.literal(
                "§6[Torre] §fTeleportado para a arena do Boss (" + TowerRunRules.specForTier(instance.run.tier()).bonusLabel() + ")."), true);
        return true;
    }

    private static void applyBossScalingIfLoaded(Instance instance) {
        if (instance.level == null || !instance.run.needsBossScalingUpdate()) return;
        var entity = instance.level.getEntity(instance.entry.boss());
        if (!(entity instanceof Mob boss) || !boss.isAlive()) return;
        var spec = TowerRunRules.specForTier(instance.run.tier());
        var maxHealth = boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            double oldMax = maxHealth.getValue();
            double currentHealth = boss.getHealth();
            maxHealth.removeModifier(BOSS_HEALTH_MOD_UUID);
            if (Math.abs(spec.healthMultiplier() - 1.0) > 1e-4) {
                maxHealth.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        BOSS_HEALTH_MOD_UUID, "Tower boss tier health", spec.healthMultiplier() - 1.0,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
                // Preserve current health without healing an already-damaged boss
                double newMax = maxHealth.getValue();
                if (currentHealth >= oldMax - 0.5) boss.setHealth((float) newMax);
                else boss.setHealth((float) Math.min(currentHealth, newMax));
            }
        }
        instance.run.markBossScalingApplied(instance.run.tier());
        persistRun(instance);
    }

    private static void persistRun(Instance instance) {
        instance.entry = instance.entry.withRun(instance.run);
        if (instance.level != null) {
            InstanceStorage.get(instance.level.getServer()).put(instance.entry);
        }
    }

    private static void syncRunToPlayer(ServerPlayer player, Instance instance) {
        BlockPos arena = instance.arena();
        TowerRunNetwork.sync(player, true, instance.run.kills(), instance.run.currentTarget(),
                instance.run.tier(), instance.run.pendingPrompt(), instance.run.bossDefeated(),
                arena.getX(), arena.getY(), arena.getZ());
    }

    private static void syncRunToAll(Instance instance) {
        if (instance.level == null) return;
        for (var p : instance.level.players()) {
            syncRunToPlayer(p, instance);
        }
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = event.getServer();
        long now = server.overworld().getGameTime();
        for (var instance : new ArrayList<>(INSTANCES.values())) {
            switch (instance.state) {
                case ACTIVE, BOSS_DEFEATED -> tickActive(server, instance, now);
                case UNLOADING -> finishUnload(server, instance);
                case DELETING -> finishDelete(server, instance);
                default -> { }
            }
        }
    }

    public static boolean suppressSunBurn(Mob mob) {
        return InfiniverseBackend.instanceId(mob.level().dimension())!=null;
    }

    private static void tickActive(MinecraftServer server, Instance instance, long now) {
        if (instance.level.players().isEmpty()) {
            if (instance.emptySince < 0) instance.emptySince = now;
            if (instance.completedExit || now - instance.emptySince >= instance.theme.abandonTicks())
                beginUnload(server, instance);
            return;
        }
        instance.emptySince = -1;
        for (var player : instance.level.players()) recoverOutsideBorder(player);
        if (now % 10 == 0 && instance.state == State.ACTIVE) {
            for (var player : instance.level.players()) {
                DungeonSurfaceSpawns.trySpawn(instance.level, player, instance.theme, instance.arena());
            }
        }
        if (now % 20 != 0 || instance.state != State.ACTIVE) return;
        applyBossScalingIfLoaded(instance);
        var boss = instance.level.getEntity(instance.entry.boss());
        var viewers = instance.level.players().stream().filter(player ->
                boss instanceof Mob mob && mob.isAlive() && player.distanceToSqr(mob) < 80 * 80).toList();
        for (var player : java.util.List.copyOf(instance.bar.getPlayers())) {
            if (!viewers.contains(player)) instance.bar.removePlayer(player);
        }
        if (boss instanceof Mob mob) instance.bar.setProgress(mob.getHealth() / mob.getMaxHealth());
        viewers.forEach(instance.bar::addPlayer);
    }

    private static void recoverOutsideBorder(ServerPlayer player) {
        var border = player.serverLevel().getWorldBorder();
        double x = player.getX(), z = player.getZ();
        if (x >= border.getMinX() && x <= border.getMaxX() && z >= border.getMinZ() && z <= border.getMaxZ()) return;
        double margin = player.getBbWidth() * .5 + .02;
        double insideX = net.minecraft.util.Mth.clamp(x, border.getMinX() + margin, border.getMaxX() - margin);
        double insideZ = net.minecraft.util.Mth.clamp(z, border.getMinZ() + margin, border.getMaxZ() - margin);
        double y = player.getY();
        var level = player.serverLevel();
        if (!level.noCollision(player, player.getBoundingBox().move(insideX - x, 0, insideZ - z))) {
            y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    net.minecraft.util.Mth.floor(insideX), net.minecraft.util.Mth.floor(insideZ));
        }
        player.connection.teleport(insideX, y, insideZ, player.getYRot(), player.getXRot());
    }

    private static void beginUnload(MinecraftServer server, Instance instance) {
        if (instance.level == null) {
            beginDelete(server, instance);
        } else if (instance.level.players().isEmpty()) {
            instance.bar.removeAllPlayers();
            instance.state = State.UNLOADING;
            InfiniverseBackend.requestUnload(instance.level);
            LOGGER.info("[Dungeon] Unloading {}", instance.entry.id());
        }
    }

    private static void finishUnload(MinecraftServer server, Instance instance) {
        if (!InfiniverseBackend.detached(server, instance.key())) return;
        try {
            InfiniverseBackend.close(instance.level);
            instance.level = null;
            InfiniverseBackend.persistRegistry(server);
            LOGGER.info("[Dungeon] Storage closed for {}", instance.entry.id());
            beginDelete(server, instance);
        } catch (IOException | RuntimeException failure) {
            instance.state = State.FAILED;
            LOGGER.error("[Dungeon] Unable to close {}. Retaining its files.", instance.entry.id(), failure);
        }
    }

    private static void beginDelete(MinecraftServer server, Instance instance) {
        if (instance.level != null || !InfiniverseBackend.detached(server, instance.key())) return;
        instance.state = State.DELETING;
        var root = InstanceStorage.worldRoot(server);
        instance.deletion = CompletableFuture.runAsync(() -> {
            try {
                InstanceStorage.deleteClosedInstance(root, instance.entry.id());
            } catch (IOException failure) {
                throw new java.io.UncheckedIOException(failure);
            }
        });
    }

    private static void finishDelete(MinecraftServer server, Instance instance) {
        if (!instance.deletion.isDone()) return;
        try {
            instance.deletion.join();
            InstanceStorage.get(server).remove(instance.entry.id());
            INSTANCES.remove(instance.entry.id());
            LOGGER.info("[Dungeon] Destroyed {}", instance.entry.id());
        } catch (java.util.concurrent.CompletionException failure) {
            instance.state = State.FAILED;
            LOGGER.error("[Dungeon] Could not delete {}", instance.entry.id(), failure.getCause());
        }
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("toe.temporary." + key), true);
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("toe")
                .then(Commands.literal("challenge").executes(command -> {
                    var player = command.getSource().getPlayerOrException();
                    var instance = lookup(player.level());
                    if (instance == null || instance.state != State.ACTIVE) return 0;
                    return teleportNearBoss(player, instance) ? 1 : 0;
                })));
        event.getDispatcher().register(Commands.literal("toe").then(Commands.literal("dungeon")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("list").executes(command -> {
                    var source = command.getSource();
                    var themes = DimensionTheme.available(source.getServer());
                    source.sendSuccess(() -> Component.literal(String.join(", ", themes)), false);
                    return themes.size();
                }))
                .then(Commands.literal("enter").then(Commands.argument("theme", StringArgumentType.word())
                        .suggests((context, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                DimensionTheme.available(context.getSource().getServer()), builder))
                        .executes(command -> {
                            String theme = StringArgumentType.getString(command, "theme");
                            return DimensionTheme.available(command.getSource().getServer()).contains(theme)
                                    && activate(command.getSource().getPlayerOrException(), theme, DungeonDifficulty.HARD) ? 1 : 0;
                        })
                        .then(Commands.argument("difficulty", StringArgumentType.word())
                                .suggests((context, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.List.of("hard"), builder))
                                .executes(command -> activate(command.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(command, "theme"), DungeonDifficulty.HARD) ? 1 : 0))))
                .then(Commands.literal("giveportal").then(Commands.argument("theme", StringArgumentType.word())
                        .suggests((context, builder) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                DimensionTheme.BUILT_INS, builder))
                        .executes(command -> {
                            var item = DimensionPortals.entry(StringArgumentType.getString(command, "theme"));
                            if (item == null) return 0;
                            var player = command.getSource().getPlayerOrException();
                            return player.getInventory().add(new net.minecraft.world.item.ItemStack(item)) ? 1 : 0;
                        })))
                .then(Commands.literal("info").executes(command -> {
                    var instance = lookup(command.getSource().getLevel());
                    if (instance == null) return 0;
                    int kills = command.getSource().getEntity() instanceof ServerPlayer player
                            ? player.getPersistentData().getCompound(RETURN).getInt("kills") : 0;
                    command.getSource().sendSuccess(() -> Component.literal(instanceDescription(
                            command.getSource().getServer(), instance) + " kills=" + kills + "/100"), false);
                    return 1;
                }))
                .then(Commands.literal("active").executes(command -> {
                    var source = command.getSource();
                    for (var instance : INSTANCES.values())
                        source.sendSuccess(() -> Component.literal(instance.entry.id() + " " + instance.entry.theme()
                                + " " + instance.state), false);
                    return INSTANCES.size();
                }))
                .then(Commands.literal("seed").executes(command -> {
                    var source = command.getSource();
                    if (lookup(source.getLevel()) == null) return 0;
                    source.sendSuccess(() -> Component.literal(Long.toString(source.getLevel().getSeed())), false);
                    return 1;
                }))
                .then(Commands.literal("boss").executes(command -> {
                    var source = command.getSource();
                    var instance = lookup(source.getLevel());
                    if (instance == null) return 0;
                    source.sendSuccess(() -> Component.literal(instance.arena().toShortString()), false);
                    return 1;
                }))
                .then(Commands.literal("locate").then(Commands.literal("cave").executes(command ->
                        cave(command.getSource().getPlayerOrException(), false))))
                .then(Commands.literal("tp")
                        .then(Commands.literal("cave").executes(command -> cave(command.getSource().getPlayerOrException(), true)))
                        .then(Commands.literal("boss").executes(command -> {
                            var player = command.getSource().getPlayerOrException();
                            var instance = lookup(player.level());
                            if (instance == null) return 0;
                            var position = instance.arena().north(10);
                            if (!safe(player.serverLevel(), position)) return 0;
                            player.teleportTo(position.getX() + .5, position.getY(), position.getZ() + .5);
                            return 1;
                        })))
                .then(Commands.literal("exit").executes(command ->
                        leave(command.getSource().getPlayerOrException(), true) ? 1 : 0))));
        event.getDispatcher().register(Commands.literal("dungeon").requires(source -> source.hasPermission(2))
                .then(Commands.literal("create").then(Commands.argument("theme", StringArgumentType.word())
                        .executes(command -> activate(command.getSource().getPlayerOrException(),
                                StringArgumentType.getString(command, "theme")) ? 1 : 0)))
                .then(Commands.literal("exit").executes(command -> leave(command.getSource().getPlayerOrException(), true) ? 1 : 0)
                        .then(Commands.literal("keep").executes(command ->
                                leave(command.getSource().getPlayerOrException(), true, true) ? 1 : 0)))
                .then(Commands.literal("list").executes(command -> {
                    for (var instance : INSTANCES.values()) {
                        command.getSource().sendSuccess(() -> Component.literal(instance.entry.id() + " "
                                + instance.entry.theme() + " " + instance.state), false);
                    }
                    return INSTANCES.size();
                }))
                .then(Commands.literal("info").then(Commands.argument("instance", StringArgumentType.word())
                        .executes(command -> {
                            String id = StringArgumentType.getString(command, "instance");
                            for (var instance : INSTANCES.values()) {
                                if (!instance.entry.id().toString().equals(id)) continue;
                                command.getSource().sendSuccess(() -> Component.literal(instanceDescription(
                                        command.getSource().getServer(), instance)), false);
                                return 1;
                            }
                            return 0;
                        })))
                .then(Commands.literal("enter").then(Commands.argument("instance", StringArgumentType.word())
                        .executes(command -> {
                            String id = StringArgumentType.getString(command, "instance");
                            for (var instance : INSTANCES.values()) {
                                if (instance.entry.id().toString().equals(id))
                                    return enter(command.getSource().getPlayerOrException(), instance) ? 1 : 0;
                            }
                            return 0;
                        })))
                .then(Commands.literal("destroy").then(Commands.argument("instance", StringArgumentType.word())
                        .executes(command -> {
                            String id = StringArgumentType.getString(command, "instance");
                            for (var instance : INSTANCES.values()) {
                                if (!instance.entry.id().toString().equals(id) || (instance.state != State.ACTIVE
                                        && instance.state != State.BOSS_DEFEATED) || !instance.level.players().isEmpty()) continue;
                                beginUnload(command.getSource().getServer(), instance);
                                return 1;
                            }
                            return 0;
                        }))));
    }

    private static int cave(ServerPlayer player, boolean teleport) {
        var level = player.serverLevel();
        if (lookup(level) == null) return 0;
        for (var column : BlockPos.spiralAround(player.blockPosition(), 24, net.minecraft.core.Direction.EAST,
                net.minecraft.core.Direction.SOUTH)) {
            if (!level.hasChunkAt(column) || !level.getWorldBorder().isWithinBounds(column)) continue;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 10;
            for (int y = Math.min(40, top); y > level.getMinBuildHeight() + 5; y--) {
                var candidate = column.atY(y);
                if (!safe(level, candidate) || level.canSeeSky(candidate)) continue;
                if (teleport) player.teleportTo(candidate.getX() + .5, y, candidate.getZ() + .5);
                player.sendSystemMessage(Component.literal(candidate.toShortString()));
                return 1;
            }
        }
        return 0;
    }

    private static String instanceDescription(MinecraftServer server, Instance instance) {
        var level = instance.level;
        String activity = level == null ? "detached" : "players=" + level.players().size()
                + " chunks=" + level.getChunkSource().getLoadedChunksCount();
        var folder = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(instance.key(),
                InstanceStorage.worldRoot(server));
        return instance.entry.id() + " " + instance.state + " theme=" + instance.entry.theme()
                + " difficulty=" + instance.entry.difficulty().id() + " referenceLevel=" + instance.entry.referenceLevel()
                + " mobLevels=" + mobLevelRange(instance.entry) + " reward=" + (instance.entry.defeated() ? "unlocked" : "locked")
                + " seed=" + InfiniverseBackend.seed(0, instance.key())
                + " arena=" + instance.arena().toShortString() + " boss=" + instance.entry.boss()
                + " defeated=" + instance.entry.defeated() + " created=" + java.time.Instant.ofEpochMilli(instance.entry.created())
                + " " + activity + " folder=" + folder;
    }

    private static String mobLevelRange(InstanceStorage.Entry entry) {
        int limit = Math.min(150, com.towerofentropy.rpg.RpgConfig.MOB_LIMIT.get());
        return entry.difficulty().level(entry.referenceLevel(), -3, limit) + ".."
                + entry.difficulty().level(entry.referenceLevel(), 3, limit);
    }
}
