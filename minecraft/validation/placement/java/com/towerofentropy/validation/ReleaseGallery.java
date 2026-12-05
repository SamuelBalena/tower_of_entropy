package com.towerofentropy.validation;

import com.mojang.logging.LogUtils;
import com.towerofentropy.client.PlayerRendererR3;
import com.towerofentropy.client.ui.MobHealthBars;
import com.towerofentropy.rpg.RpgData;
import com.towerofentropy.rpg.RpgNetwork;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public final class ReleaseGallery {
    private static final String[] MATERIALS = {"leather", "iron", "golden", "diamond", "netherite"};
    private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] CREATURES = {"zombie", "skeleton", "creeper", "spider", "enderman", "slime",
            "magma_cube", "hoglin", "zoglin", "witch", "drowned", "wolf", "bee", "cow", "pig", "chicken",
            "sheep", "cod", "squid", "bat", "villager", "iron_golem", "pillager"};
    private static final Map<LivingEntity, Object> LABELS = labels();
    private static long previousDraws;
    private static int stage, age, armorPasses, visibleMobs;
    private static volatile List<UUID> fixtures = List.of();
    private static volatile UUID hiddenFixture;
    private static final List<Long> frameTimes = new ArrayList<>();
    private static long lastFrame;

    public static void frame(Minecraft mc) {
        if (mc.level == null || age < 8) {
            lastFrame = 0;
            return;
        }
        long now = System.nanoTime();
        if (lastFrame != 0) frameTimes.add(now - lastFrame);
        lastFrame = now;
    }

    private ReleaseGallery() {}

    @SuppressWarnings("unchecked")
    private static Map<LivingEntity, Object> labels() {
        try {
            var field = MobHealthBars.class.getDeclaredField("LABELS");
            field.setAccessible(true);
            return (Map<LivingEntity, Object>) field.get(null);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
        }
    }

    public static void tick(Minecraft mc, MinecraftServer server) {
        int total = RpgData.Role.values().length * MATERIALS.length;
        int ageInStage = ++age;
        if (ageInStage == 1) {
            mc.options.hideGui = false;
            mc.options.pauseOnLostFocus = false;
            mc.options.setCameraType(stage < total ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
            previousDraws = PlayerRendererR3.armorDraws;
            prepare(mc.player.getUUID(), server, total);
        }
        if (ageInStage < 25) return;
        if (stage < total) {
            var role = RpgData.Role.values()[stage / MATERIALS.length];
            String material = MATERIALS[stage % MATERIALS.length];
            boolean equipped = true;
            for (int i = 0; i < SLOTS.length; i++) {
                var stack = mc.player.getItemBySlot(SLOTS[i]);
                equipped &= BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(material + "_" + PIECES[i])
                        && com.towerofentropy.rpg.ClassEquipment.required(stack) == role;
            }
            boolean rendered = equipped && mc.screen == null && PlayerRendererR3.armorDraws > previousDraws;
            if (!rendered && ageInStage < 140) return;
            if (rendered) armorPasses++;
            LogUtils.getLogger().info("TOE_D007_ARMOR role={} material={} rendered={}", role, material, rendered);
            Screenshot.grab(mc.gameDirectory, "d007-" + role.name().toLowerCase(java.util.Locale.ROOT) + "-" + material + ".png",
                    mc.getMainRenderTarget(), message -> {});
        } else if (stage < total + 4) {
            var visible = new ArrayList<String>();
            var ids = fixtures;
            for (var entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof LivingEntity living) || !ids.contains(entity.getUUID())) continue;
                try {
                    Object label = LABELS.get(living);
                    if (label == null) continue;
                    var field = label.getClass().getDeclaredField("visible");
                    field.setAccessible(true);
                    if (field.getBoolean(label)) visible.add(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath());
                } catch (ReflectiveOperationException failure) {
                    throw new IllegalStateException(failure);
                }
            }
            visibleMobs += visible.size();
            LogUtils.getLogger().info("TOE_D007_BARS expected={} observed={} types={}", ids.size(), visible.size(), visible);
            Screenshot.grab(mc.gameDirectory, "d007-creatures-" + (stage - total) + ".png", mc.getMainRenderTarget(), message -> {});
        } else if (stage == total + 4) {
            boolean occluded = false;
            for (var entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof LivingEntity living) || !entity.getUUID().equals(hiddenFixture)) continue;
                Object label = LABELS.get(living);
                if (label == null) continue;
                try {
                    var field = label.getClass().getDeclaredField("visible");
                    field.setAccessible(true);
                    occluded = !field.getBoolean(label);
                } catch (ReflectiveOperationException failure) {
                    throw new IllegalStateException(failure);
                }
            }
            LogUtils.getLogger().info("TOE_D007_OCCLUSION {}", occluded ? "PASS" : "FAIL");
            Screenshot.grab(mc.gameDirectory, "d007-occlusion.png", mc.getMainRenderTarget(), message -> {});
        } else if (stage < total + 7) {
            boolean themed = mc.screen != null
                    && mc.screen.getClass().getEnclosingClass() == com.towerofentropy.client.ui.ThemedContainers.class;
            if (!themed && ageInStage < 140) return;
            String layout = stage == total + 5 ? "chest" : "crafting";
            LogUtils.getLogger().info("TOE_D007_CONTAINER layout={} themed={} slots={}", layout, themed,
                    mc.player.containerMenu.slots.size());
            Screenshot.grab(mc.gameDirectory, "d007-" + layout + ".png", mc.getMainRenderTarget(), message -> {});
        } else if (stage == total + 7) {
            boolean dungeon = mc.screen instanceof com.towerofentropy.client.ui.DungeonEntryScreen;
            if (!dungeon && ageInStage < 140) return;
            LogUtils.getLogger().info("TOE_D007_DIFFICULTY themed={}", dungeon);
            Screenshot.grab(mc.gameDirectory, "d007-difficulty.png", mc.getMainRenderTarget(), message -> {});
        } else {
            boolean themed = mc.screen != null
                    && mc.screen.getClass().getEnclosingClass() == com.towerofentropy.client.ui.ThemedContainers.class;
            var furnace = mc.player.containerMenu instanceof net.minecraft.world.inventory.AbstractFurnaceMenu menu ? menu : null;
            boolean cooking = furnace != null && furnace.isLit() && furnace.getBurnProgress() > 0;
            if ((!themed || !cooking) && ageInStage < 140) return;
            String type = switch (stage - total) {
                case 8 -> "furnace";
                case 9 -> "blast-furnace";
                default -> "smoker";
            };
            LogUtils.getLogger().info("TOE_D007_FURNACE type={} themed={} cooking={}", type, themed, cooking);
            Screenshot.grab(mc.gameDirectory, "d007-" + type + ".png", mc.getMainRenderTarget(), message -> {});
        }
        age = 0;
        if (++stage >= total + 11) {
            LogUtils.getLogger().info("TOE_D007_RESULT armor={}/{} observedBars={}/{} framebuffer={}x{}",
                    armorPasses, total, visibleMobs, CREATURES.length, mc.getMainRenderTarget().width,
                    mc.getMainRenderTarget().height);
            frameTimes.sort(Long::compareTo);
            int count = frameTimes.size();
            if (count > 0) {
                double average = frameTimes.stream().mapToLong(Long::longValue).average().orElseThrow() / 1e6;
                LogUtils.getLogger().info("TOE_D007_FRAMES samples={} meanMs={} p95Ms={} p99Ms={}", count, average,
                        frameTimes.get((int)Math.ceil(count * .95) - 1) / 1e6,
                        frameTimes.get((int)Math.ceil(count * .99) - 1) / 1e6);
            }
            mc.stop();
        }
    }

    private static void prepare(UUID playerId, MinecraftServer server, int total) {
        int scene = stage;
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(playerId);
            var level = server.overworld();
            if (scene >= total + 8) {
                int furnaceIndex = scene - total - 8;
                var block = switch (furnaceIndex) {
                    case 0 -> Blocks.FURNACE;
                    case 1 -> Blocks.BLAST_FURNACE;
                    default -> Blocks.SMOKER;
                };
                var pos = new BlockPos(-2, 180, 1);
                level.setBlockAndUpdate(pos, block.defaultBlockState());
                if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity furnace) {
                    furnace.setItem(0, new ItemStack(furnaceIndex == 2 ? net.minecraft.world.item.Items.BEEF : net.minecraft.world.item.Items.RAW_IRON, 3));
                    furnace.setItem(1, new ItemStack(net.minecraft.world.item.Items.COAL, 2));
                    player.openMenu(furnace);
                }
                return;
            }
            if (scene == total + 7) {
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4),
                        "toe dungeon enter glacial");
                return;
            }
            if (scene >= total + 5) {
                boolean chest = scene == total + 5;
                player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, owner) ->
                        chest ? net.minecraft.world.inventory.ChestMenu.threeRows(id, inventory)
                                : new net.minecraft.world.inventory.CraftingMenu(id, inventory),
                        net.minecraft.network.chat.Component.translatable(chest ? "container.chest" : "container.crafting")));
                return;
            }
            if (scene == 0) {
                if (RpgData.role(RpgData.data(player)) == null) RpgData.select(player, 0);
                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                server.setDifficulty(Difficulty.NORMAL, true);
                level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, server);
                for (int x = -12; x <= 12; x++) for (int z = -10; z <= 13; z++) {
                    level.setBlockAndUpdate(new BlockPos(x, 179, z), Blocks.SMOOTH_STONE.defaultBlockState());
                }
                int living = 0, eligible = 0, totalTypes = 0;
                for (var type : BuiltInRegistries.ENTITY_TYPE) {
                    totalTypes++;
                    if (!(type.create(level) instanceof LivingEntity entity)) continue;
                    living++;
                    if (com.towerofentropy.rpg.MobVariants.healthBarType(entity)) eligible++;
                }
                LogUtils.getLogger().info("TOE_D007_REGISTRY entries={} living={} eligible={}", totalTypes, living, eligible);
            }
            player.teleportTo(level, .5, 180, .5, 0, 0);
            if (scene < total) {
                var role = RpgData.Role.values()[scene / MATERIALS.length];
                RpgData.data(player).putInt("class", role.ordinal() + 1);
                RpgNetwork.sync(player);
                String material = MATERIALS[scene % MATERIALS.length];
                for (int i = 0; i < SLOTS.length; i++) {
                    var stack = new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation("minecraft", material + "_" + PIECES[i])));
                    stack.getOrCreateTag().putString("TowerEquipmentClass", role.name().toLowerCase(java.util.Locale.ROOT));
                    player.setItemSlot(SLOTS[i], stack);
                }
                return;
            }
            if (scene == total) player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (var id : fixtures) {
                var entity = level.getEntity(id);
                if (entity != null) entity.discard();
            }
            var ids = new ArrayList<UUID>();
            int start = (scene - total) * 6;
            for (int i = start; i < Math.min(start + 6, CREATURES.length); i++) {
                var registryId = new ResourceLocation("minecraft", CREATURES[i]);
                var entity = BuiltInRegistries.ENTITY_TYPE.get(registryId).create(level);
                if (!(entity instanceof Mob mob)) continue;
                mob.setNoAi(true);
                mob.setNoGravity(true);
                mob.setPersistenceRequired();
                mob.setInvulnerable(true);
                mob.moveTo((i - start - 2.5) * 2.7 + .5, 180, 10 + (i % 2) * 2, 180, 0);
                if (level.addFreshEntity(mob)) ids.add(mob.getUUID());
            }
            fixtures = List.copyOf(ids);
            if (scene == total + 4) {
                for (int x = -2; x <= 2; x++) for (int y = 180; y <= 183; y++) {
                    level.setBlockAndUpdate(new BlockPos(x, y, 5), Blocks.OAK_PLANKS.defaultBlockState());
                }
                var cow = net.minecraft.world.entity.EntityType.COW.create(level);
                if (cow != null) {
                    cow.setNoAi(true);
                    cow.moveTo(.5, 180, 9.5, 180, 0);
                    if (level.addFreshEntity(cow)) {
                        hiddenFixture = cow.getUUID();
                        int inspected = server.getCommands().performPrefixedCommand(
                                player.createCommandSourceStack().withPermission(4), "toe mob inspect");
                        LogUtils.getLogger().info("TOE_D007_INSPECT result={}", inspected);
                    }
                }
            }
        });
    }
}
