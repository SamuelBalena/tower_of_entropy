package com.towerofentropy.rpg;

import com.mojang.logging.LogUtils;
import com.towerofentropy.combat.ClassArsenal;
import com.towerofentropy.combat.CombatController;
import com.towerofentropy.combat.RollController;
import com.towerofentropy.combat.WeaponReadiness;
import com.towerofentropy.inventory.QuickSlots;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = "towerofentropy")
public final class D009Qa {
    private static volatile boolean scheduled, failed;
    private static volatile int tick;
    private static int passed;
    private static BlockPos platform;
    private static Zombie target;
    private static float health;
    private static float before;
    private static long previousTime = Long.MIN_VALUE;
    private static final java.util.List<net.minecraft.world.entity.monster.Skeleton> SKELETONS = new java.util.ArrayList<>();
    private static UUID rangePlayer, oldArrow;
    private static double oldRange, newRange;
    private static final boolean D011=Boolean.getBoolean("toe.d011.qa");
    private static net.minecraft.world.entity.projectile.Projectile fireball;
    private static double fireRange, chargedScale;
    private static ItemStack chargedBow;
    private static float manaAtLaunch;
    private static float manaAfterLaunch;

    private D009Qa() {}

    public static void client(Minecraft client, IntegratedServer server) {
        client.options.hideGui = false;
        if (tick >= (D011?841:296) || failed) {
            client.stop();
            return;
        }
        if (scheduled) return;
        scheduled = true;
        UUID id = client.player.getUUID();
        server.execute(() -> {
            try {
                var player = server.getPlayerList().getPlayer(id);
                long time = server.overworld().getGameTime();
                if (player != null && time != previousTime) {
                    previousTime = time;
                    run(player, ++tick);
                    if (tick == 124) client.execute(() -> clearHud(client));
                    if (tick == 130) client.execute(() -> {
                        clearHud(client);
                        Screenshot.grab(client.gameDirectory, "d009-rpg.png", client.getMainRenderTarget(), ignored -> {});
                    });
                    if (tick == 174) client.execute(() -> {
                        clearHud(client);
                        client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
                    });
                    if (tick == 181) client.execute(() -> Screenshot.grab(client.gameDirectory, "d009-character.png",
                            client.getMainRenderTarget(), ignored -> {}));
                    if (tick == 184) client.execute(() -> openAttributes(client));
                    if (tick == 197) client.execute(() -> Screenshot.grab(client.gameDirectory, "d009-attributes.png",
                            client.getMainRenderTarget(), ignored -> {}));
                    if (tick == 203) client.execute(() -> client.setScreen(null));
                    if (D011 && tick==311) client.execute(()->client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
                    if (D011 && tick==316) client.execute(()->shot(client,"d011-shield.png"));
                    if (D011 && tick==354) client.execute(()->shot(client,"d011-archer.png"));
                    if (D011 && tick==433) client.execute(()->shot(client,"d011-mage.png"));
                    if (D011 && tick==422) client.execute(()->{
                        clearHud(client);
                        client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
                    });
                    if (D011 && tick==426) client.execute(()->shot(client,"d011-grimoire-icon.png"));
                    if (D011 && tick==428) client.execute(()->client.setScreen(null));
                    if (D011 && tick==365) client.execute(()->{
                        client.options.keyUse.setDown(true);
                        net.minecraft.client.KeyMapping.click(client.options.keyUse.getKey());
                    });
                    if (D011 && tick==372) client.execute(()->{
                        check("d011_input_begins_aim",com.towerofentropy.client.CombatInput.bowCharge()>0);
                    });
                    if (D011 && tick==379) client.execute(()->client.options.keyUse.setDown(false));
                }
            } catch (Exception failure) {
                failed = true;
                LogUtils.getLogger().error("TOE_D009_QA ERROR", failure);
            } finally {
                scheduled = false;
            }
        });
    }

    private static void run(ServerPlayer player, int step) throws Exception {
        var level = player.serverLevel();
        var data = RpgData.data(player);
        if(step>293 && D011) { d011(player,step); return; }
        switch (step) {
            case 1 -> {
                RpgData.select(player, 0);
                int[] base = RpgData.startingAttributes(RpgData.Role.WARRIOR);
                data.putBoolean("d009Attributes", false);
                data.putInt("level", 15);
                data.putInt("str", base[0] + 4);
                data.putInt("dex", base[1] + 2);
                data.putInt("points", 3);
                RpgData.updateNatural(data);
                RpgData.updateNatural(data);
                check("migration", data.getInt("str") == base[0] + 14 && data.getInt("dex") == base[1] + 4
                        && data.getInt("points") == 9);
                RpgData.allocate(player, BuildAttribute.VIGOR.ordinal());
                check("vigor", player.getMaxHealth() == 22 && data.getInt("points") == 8);
                level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.getServer());
                platform = level.getSharedSpawnPos().atY(230);
                for (var pos : BlockPos.betweenClosed(platform.offset(-4, 0, -3), platform.offset(4, 0, 14))) {
                    level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                }
                level.setBlockAndUpdate(platform.above(), Blocks.STONE.defaultBlockState());
                move(player, 2);
                equip(player, new ItemStack(Items.STONE_SWORD));
            }
            case 12 -> {
                target = target(player, 2.1);
                aim(player);
                health = target.getHealth();
                check("heavy_rejected", CombatController.requestAttack(player, true).equals("heavy attack disabled"));
                check("sword_started", CombatController.requestAttack(player, false).equals("accepted"));
            }
            case 23 -> {
                check("elevated_sword", target.getHealth() < health);
                check("combo_second_request", CombatController.requestAttack(player, false).equals("accepted"));
                check("combo_second_clip", CombatController.actionStatus(player).clip().equals("sword_b"));
            }
            case 24 -> {
                check("roll_during_sword", RollController.request(player, 1, 0).equals("accepted"));
                check("sword_cancelled", !CombatController.status(player.getUUID()).attacking());
                target.discard();
            }
            case 50 -> {
                level.removeBlock(platform.above(), false);
                move(player, 1);
                data.putInt("class", 2);
                data.putFloat("resource", 60);
                RpgNetwork.sync(player);
                equip(player, new ItemStack(Items.BOW));
            }
            case 60 -> {
                target = target(player, 5.0);
                aim(player);
                health = target.getHealth();
                before = data.getFloat("resource");
                check("archer_attack", RpgBow.request(player).equals("accepted"));
                check("archer_duplicate", RpgBow.request(player).equals("busy"));
            }
            case 63,64 -> {
                if(D011 && target!=null) {
                    aim(player);
                    com.towerofentropy.combat.BowAim.accept(player,target.getBoundingBox().getCenter());
                }
            }
            case 70 -> {
                check("archer_damage", target.getHealth() < health);
                check("archer_spent", data.getFloat("resource") < before);
                target.discard();
            }
            case 83 -> {
                data.putInt("class", 3);
                data.putFloat("resource", 60);
                player.getInventory().setItem(QuickSlots.WEAPON, new ItemStack(Items.BOOK));
                RpgData.deliver(player, data);
                var grimoire = player.getInventory().getItem(QuickSlots.WEAPON);
                check("grimoire_granted", grimoire.is(ClassArsenal.GRIMOIRE.get()) && data.getBoolean("fireGrimoireGranted"));
                RpgData.deliver(player, data);
                check("grimoire_idempotent", player.getInventory().getItem(QuickSlots.WEAPON) == grimoire);
                RpgNetwork.sync(player);
                equip(player, grimoire);
            }
            case 94 -> {
                target = target(player, 5.0);
                aim(player);
                health = target.getHealth();
                before = data.getFloat("resource");
                check("mage_attack", RpgBow.request(player).equals("accepted"));
                check("mage_duplicate", RpgBow.request(player).equals("busy"));
            }
            case 110 -> {
                check("mage_damage", target.getHealth() < health);
                check("mage_spent", D011 ? manaAfterLaunch>0 && manaAfterLaunch<manaAtLaunch
                        : data.getFloat("resource") < before);
                data.putFloat("resource", 0);
                check("mana_gate", RpgBow.request(player).equals("insufficient resource"));
                target.discard();
            }
            case 119 -> {
                int beforeLevel = RpgData.level(data);
                int beforePoints = data.getInt("points");
                RpgData.grantXp(player, RpgData.required(beforeLevel));
                check("level_up", RpgData.level(data) == beforeLevel + 1 && data.getInt("points") == beforePoints + 3);
            }
            case 121 -> {
                for (int index = 0; index < 128; index++) {
                    var skeleton = EntityType.SKELETON.create(level);
                    skeleton.moveTo(platform.getX() + .5, platform.getY() + 1, platform.getZ() + 10, 0, 0);
                    net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(skeleton, level,
                            level.getCurrentDifficultyAt(skeleton.blockPosition()), net.minecraft.world.entity.MobSpawnType.NATURAL, null, null);
                    skeleton.setNoAi(true);
                    if (level.addFreshEntity(skeleton)) SKELETONS.add(skeleton);
                }
            }
            case 128 -> {
                long bows = SKELETONS.stream().filter(mob -> mob.getMainHandItem().is(Items.BOW)).count();
                long swords = SKELETONS.stream().filter(mob -> mob.getMainHandItem().getItem() instanceof net.minecraft.world.item.SwordItem).count();
                LogUtils.getLogger().info("TOE_D009_QA skeleton_sample bows={} swords={} n={}", bows, swords, SKELETONS.size());
                check("skeleton_split", bows + swords == 128 && bows >= 44 && swords >= 44);
                SKELETONS.forEach(net.minecraft.world.entity.Entity::discard);
                SKELETONS.clear();
            }
            case 130 -> {
                player.getInventory().setItem(QuickSlots.WEAPON, ItemStack.EMPTY);
                player.getInventory().setItem(0, ItemStack.EMPTY);
                player.getInventory().setItem(QuickSlots.PICKAXE, new ItemStack(Items.DIAMOND_PICKAXE));
                level.setBlockAndUpdate(platform.offset(0, 1, 2), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(platform.offset(1, 1, 2), Blocks.STONE.defaultBlockState());
            }
            case 136 -> {
                var ore = platform.offset(0, 1, 2);
                player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                        net.minecraft.world.phys.Vec3.atCenterOf(ore));
                Gathering.request(player, ore, net.minecraft.core.Direction.NORTH);
                check("gather_start", Gathering.active(player));
            }
            case 142 -> check("gather_not_early", level.getBlockState(platform.offset(0, 1, 2)).is(Blocks.STONE));
            case 170 -> {
                check("gather_one_block", level.isEmptyBlock(platform.offset(0, 1, 2))
                        && level.getBlockState(platform.offset(1, 1, 2)).is(Blocks.STONE));
                check("gather_durability", player.getInventory().getItem(QuickSlots.PICKAXE).getDamageValue() == 1);
            }
            case 208 -> {
                if(D011) for(int dz=0;dz<=145;dz+=16)
                    level.setChunkForced(platform.getX()>>4,(platform.getZ()+dz)>>4,true);
                for (int z = 0; z < 144; z++) {
                    for (int x = -3; x <= 3; x++) {
                        level.setBlockAndUpdate(platform.offset(x, 0, z), Blocks.STONE.defaultBlockState());
                    }
                }
                move(player, 1);
                data.putInt("class", 2);
                data.putFloat("resource", 100);
                RpgNetwork.sync(player);
                equip(player, new ItemStack(Items.BOW));
            }
            case 220 -> {
                rangePlayer = player.getUUID();
                var vanillaArrow = new net.minecraft.world.entity.projectile.Arrow(level, player);
                oldArrow = vanillaArrow.getUUID();
                vanillaArrow.shootFromRotation(player, 0, 0, 0, 3, 0);
                level.addFreshEntity(vanillaArrow);
                check("range_quick_shot", RpgBow.request(player).equals("accepted"));
            }
            case 224 -> player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                    player.getEyePosition().add(0, 0, 48));
            case 269 -> {
                LogUtils.getLogger().info("TOE_D009_QA flight_range baseline={} quick={}", oldRange, newRange);
                check("range_fourfold", oldRange > 0 && newRange / oldRange >= 3.5 && newRange / oldRange <= 4.5);
                rangePlayer = null;
            }
            case 275 -> {
                data.putInt("class", 3);
                data.putFloat("resource", 60);
                RpgNetwork.sync(player);
                equip(player, new ItemStack(ClassArsenal.GRIMOIRE.get()));
            }
            case 284 -> {
                before = data.getFloat("resource");
                check("mage_prepare_roll", RpgBow.request(player).equals("accepted"));
                check("roll_during_cast", RollController.request(player, 0, 1).equals("accepted"));
            }
            case 293 -> {
                check("cancelled_cast_no_cost", data.getFloat("resource") >= before);
                LogUtils.getLogger().info("TOE_D009_QA RESULT checks={}", passed);
            }
        }
    }

    private static void shot(Minecraft client,String file) {
        clearHud(client);
        if(client.screen==null) client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        Screenshot.grab(client.gameDirectory,file,client.getMainRenderTarget(),ignored->{});
    }

    private static void d011(ServerPlayer player,int step) throws Exception {
        var level=player.serverLevel();
        var data=RpgData.data(player);
        if (fireball!=null) fireRange=Math.max(fireRange,fireball.getZ()-(platform.getZ()+.5));
        switch(step) {
            case 308 -> {
                data.putInt("class",1);
                for(var pos:BlockPos.betweenClosed(platform.offset(-8,0,-3),platform.offset(8,0,10)))
                    level.setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());
                move(player,1);
                equip(player,new ItemStack(Items.STONE_SWORD));
                player.getInventory().setItem(QuickSlots.OFFHAND,new ItemStack(Items.SHIELD));
                RpgNetwork.sync(player);
            }
            case 318 -> {
                data.putInt("class",2);
                data.putFloat("resource",100);
                chargedBow=new ItemStack(Items.BOW);
                equip(player,chargedBow);
                RpgNetwork.sync(player);
            }
            case 333 -> {
                rangePlayer=player.getUUID();
                RpgBow.aim(player,0);
                check("d011_charge_blocks_quick_shot",RpgBow.request(player).equals("busy"));
            }
            case 360 -> {
                before=data.getFloat("resource");
                RpgBow.aim(player,1);
                check("d011_full_charge_cost",Math.abs(before-data.getFloat("resource")-2*RpgBow.cost(false))<.01);
                float expected=2*(1+data.getInt("dex")*RpgConfig.OFFENSE.get().floatValue());
                check("d011_full_charge_multiplier",Math.abs(chargedScale-expected)<.001);
            }
            case 374 -> {
                RpgBow.aim(player,0);
                before=data.getFloat("resource");
                check("d011_roll_during_aim",RollController.request(player,1,0).equals("accepted"));
                RpgBow.aim(player,1);
                check("d011_no_arrow_after_roll",data.getFloat("resource")==before);
            }
            case 412 -> {
                RpgBow.cancel(player);
                move(player,1);
                data.putInt("class",3);
                data.putFloat("resource",65);
                var grimoire=new ItemStack(ClassArsenal.GRIMOIRE.get());
                player.getInventory().setItem(0,ItemStack.EMPTY);
                player.getInventory().setItem(QuickSlots.WEAPON,grimoire);
                check("d011_grimoire_slot_accepts",com.towerofentropy.inventory.EquipmentSlots.accepts(
                        player.inventoryMenu.getSlot(com.towerofentropy.inventory.EquipmentSlots.WEAPON),grimoire));
                WeaponReadiness.toggle(player);
                RpgNetwork.sync(player);
            }
            case 431 -> {
                check("d011_active_dedicated_grimoire",player.getMainHandItem()==player.getInventory().getItem(QuickSlots.WEAPON)
                        && player.getMainHandItem().is(ClassArsenal.GRIMOIRE.get()));
                check("d011_cast_from_dedicated_slot",RpgBow.request(player).equals("accepted"));
            }
            case 486 -> {
                LogUtils.getLogger().info("TOE_D011_QA range={} blocks",fireRange);
                check("d011_fire_range",fireRange>=97 && fireRange<=100);
                player.getInventory().setItem(QuickSlots.WEAPON,ItemStack.EMPTY);
                var base=platform.offset(0,1,2);
                level.setBlockAndUpdate(base.below(),Blocks.DIRT.defaultBlockState());
                for (int i=0;i<4;i++) level.setBlockAndUpdate(base.above(i),Blocks.OAK_LOG.defaultBlockState());
                level.setBlockAndUpdate(base.above(3).east(),Blocks.OAK_LEAVES.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE,1));
                player.getInventory().setItem(QuickSlots.AXE,new ItemStack(Items.DIAMOND_AXE));
                player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,net.minecraft.world.phys.Vec3.atCenterOf(base));
                Gathering.request(player,base,net.minecraft.core.Direction.NORTH);
                check("d011_tree_gather_started",Gathering.active(player));
            }
            case 505 -> {
                check("d011_all_four_logs_felled",java.util.stream.IntStream.range(0,4)
                        .allMatch(i->level.isEmptyBlock(platform.offset(0,1+i,2))));
                check("d011_tree_durability_four",player.getInventory().getItem(QuickSlots.AXE).getDamageValue()==4);
                level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true,player.getServer());
            }
            case 512 -> enterPopulationFixture(player,"swamp");
            case 663 -> observePopulationFixture(player,"swamp");
            case 685 -> enterPopulationFixture(player,"drowned");
            case 836 -> {
                observePopulationFixture(player,"drowned");
                LogUtils.getLogger().info("TOE_D011_QA COMPLETE");
            }
        }
    }

    private static int command(ServerPlayer player,String command) {
        return player.getServer().getCommands().performPrefixedCommand(
                player.createCommandSourceStack().withPermission(4),command);
    }

    private static void enterPopulationFixture(ServerPlayer player,String theme) {
        if(command(player,"toe dungeon enter "+theme+" medium")!=1)
            throw new IllegalStateException("Could not enter "+theme);
        com.towerofentropy.validation.TemporaryDimensionQa.checkSunProtection(player,theme);
    }

    private static void observePopulationFixture(ServerPlayer player,String theme) {
        com.towerofentropy.validation.TemporaryDimensionQa.samplePopulation(player,theme);
        if(command(player,"toe dungeon exit")!=1) throw new IllegalStateException("Could not exit "+theme);
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void projectileCreated(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if(D011 && tick>=94 && tick<=110 && event.getEntity() instanceof net.minecraft.world.entity.projectile.Snowball ball
                && ball.getOwner() instanceof ServerPlayer owner && ball.getPersistentData().contains("TowerFirePower"))
            manaAtLaunch=RpgData.data(owner).getFloat("resource");
        if(D011 && tick>=60 && tick<=70 && event.getEntity() instanceof net.minecraft.world.entity.projectile.Arrow arrow
                && arrow.getOwner() instanceof ServerPlayer)
            LogUtils.getLogger().info("TOE_D011_QA close_arrow pos={} velocity={} target={}",arrow.position(),
                    arrow.getDeltaMovement(),target==null?null:target.getBoundingBox());
        if(D011 && tick>=333 && event.getEntity() instanceof net.minecraft.world.entity.projectile.Projectile shot
                && shot.getOwner() instanceof ServerPlayer) {
            if(shot.getPersistentData().contains("TowerFirePower")) fireball=shot;
            if(shot.getPersistentData().contains("TowerBowDamage")) chargedScale=shot.getPersistentData().getFloat("TowerBowDamage");
        }
        if (rangePlayer == null || !(event.getEntity() instanceof net.minecraft.world.entity.projectile.Arrow arrow)
                || !(arrow.getOwner() instanceof ServerPlayer owner) || !rangePlayer.equals(owner.getUUID())) return;
        LogUtils.getLogger().info("TOE_D009_QA flight_launch baseline={} pos={} delta={}",
                arrow.getUUID().equals(oldArrow), arrow.position(), arrow.getDeltaMovement());
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void confirmManaDebit(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if(D011 && event.phase==net.minecraftforge.event.TickEvent.Phase.END && manaAtLaunch>0 && manaAfterLaunch==0
                && event.player instanceof ServerPlayer player) manaAfterLaunch=RpgData.data(player).getFloat("resource");
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void measuredImpact(net.minecraftforge.event.entity.ProjectileImpactEvent event) {
        if(D011 && tick>=60 && tick<=70 && event.getProjectile() instanceof net.minecraft.world.entity.projectile.Arrow arrow
                && arrow.getOwner() instanceof ServerPlayer)
            LogUtils.getLogger().info("TOE_D011_QA close_impact type={} position={}",event.getRayTraceResult().getType(),
                    event.getRayTraceResult().getLocation());
        if (rangePlayer == null || !(event.getProjectile() instanceof net.minecraft.world.entity.projectile.Arrow arrow)
                || !(arrow.getOwner() instanceof ServerPlayer owner) || !owner.getUUID().equals(rangePlayer)
                || event.getRayTraceResult().getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return;
        double range = event.getRayTraceResult().getLocation().z - (platform.getZ() + .5);
        if (arrow.getUUID().equals(oldArrow)) oldRange = range;
        else if (arrow.getPersistentData().contains("TowerBowDamage")) newRange = range;
    }

    private static void clearHud(Minecraft client) {
        client.getToasts().clear();
        client.gui.getChat().clearMessages(false);
    }

    private static void openAttributes(Minecraft client) {
        if (!(client.screen instanceof com.towerofentropy.client.ui.ArcaneInventory inventory)) return;
        try {
            var type = inventory.getClass();
            var x = type.getDeclaredField("originX");
            var y = type.getDeclaredField("originY");
            var scale = type.getDeclaredField("viewScale");
            x.setAccessible(true);
            y.setAccessible(true);
            scale.setAccessible(true);
            double px = x.getFloat(inventory) + (inventory.getGuiLeft() + 293) * scale.getFloat(inventory);
            double py = y.getFloat(inventory) + (inventory.getGuiTop() + 170) * scale.getFloat(inventory);
            boolean opened = inventory.mouseClicked(px, py, 0) && client.screen != inventory;
            LogUtils.getLogger().info("TOE_D009_QA attribute_panel {}", opened ? "PASS" : "FAIL");
        } catch (ReflectiveOperationException failure) {
            LogUtils.getLogger().warn("TOE_D009_QA attribute panel capture failed", failure);
        }
    }

    private static void move(ServerPlayer player, int height) {
        player.teleportTo(player.serverLevel(), platform.getX() + .5, platform.getY() + height, platform.getZ() + .5, 0, 0);
    }

    private static void equip(ServerPlayer player, ItemStack weapon) {
        player.getInventory().setItem(0, weapon.copy());
        player.getInventory().setItem(QuickSlots.WEAPON, weapon);
        if (WeaponReadiness.posture(player) != WeaponReadiness.WeaponState.DRAWN) WeaponReadiness.toggle(player);
    }

    private static Zombie target(ServerPlayer player, double z) {
        var zombie = EntityType.ZOMBIE.create(player.serverLevel());
        zombie.getPersistentData().putInt("TowerMobDisplayLevel", 1);
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        zombie.moveTo(platform.getX() + .5, platform.getY() + 1, platform.getZ() + z, 0, 0);
        player.serverLevel().addFreshEntity(zombie);
        return zombie;
    }

    private static void aim(ServerPlayer player) {
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
    }

    private static void check(String name, boolean pass) {
        LogUtils.getLogger().info("TOE_D009_QA {} {}", name, pass ? "PASS" : "FAIL");
        if (pass) passed++;
    }
}
