package com.towerofentropy.validation;

import com.mojang.logging.LogUtils;
import com.towerofentropy.client.ClientGathering;
import com.towerofentropy.client.ui.ArcaneFont;
import com.towerofentropy.inventory.QuickSlots;
import com.towerofentropy.rpg.RpgData;
import com.towerofentropy.rpg.RpgNetwork;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class PlacementRuntimeTest {
    private enum Gather { NONE, STONE, CANCEL, TREE, VEIN }
    private record Trial(Block block, CameraType camera, Gather gather, Direction face, boolean offhand) {
        Trial(Block block,CameraType camera,Gather gather) { this(block,camera,gather,Direction.UP,false); }
    }
    private static final List<Trial> TRIALS=List.of(
            new Trial(Blocks.STONE,CameraType.FIRST_PERSON,Gather.NONE),
            new Trial(Blocks.OAK_PLANKS,CameraType.THIRD_PERSON_BACK,Gather.NONE),
            new Trial(Blocks.DIRT,CameraType.FIRST_PERSON,Gather.STONE),
            new Trial(Blocks.TORCH,CameraType.THIRD_PERSON_BACK,Gather.CANCEL),
            new Trial(Blocks.OAK_DOOR,CameraType.FIRST_PERSON,Gather.NONE),
            new Trial(Blocks.CHEST,CameraType.THIRD_PERSON_BACK,Gather.TREE),
            new Trial(Blocks.OAK_STAIRS,CameraType.FIRST_PERSON,Gather.VEIN),
            new Trial(Blocks.GLASS,CameraType.THIRD_PERSON_BACK,Gather.NONE,Direction.WEST,false),
            new Trial(Blocks.COBBLESTONE,CameraType.FIRST_PERSON,Gather.NONE,Direction.UP,true));
    private static boolean opening;
    private static final boolean MIGRATION=Boolean.getBoolean("toe.placement.migration");
    private static final boolean BELT_MIGRATION=Boolean.getBoolean("toe.belt.migration");
    private static final boolean BELT_LIFECYCLE=Boolean.getBoolean("toe.belt.lifecycle");
    private static final boolean ELYTRA=Boolean.getBoolean("toe.placement.elytra");
    private static final boolean CAPTURE=Boolean.getBoolean("toe.equipment.capture");
    private static final int KIT_CLASS=Integer.getInteger("toe.placement.kitClass",-1);
    private static int tick, stage, trial, failed;
    private static net.minecraft.world.entity.Mob hitstunTarget;
    private static net.minecraft.world.entity.Mob arenaAttacker;
    private static int startImpacts, startAttacks, lastDamagedAttack, damageDuringAttacks;
    private static boolean arenaComplete;
    private static BlockPos support;
    private static Method startUse;
    private static long backpackDraws;
    private static ItemStack chamberLantern=ItemStack.EMPTY;
    private static net.minecraft.client.player.LocalPlayer beforeRespawn;
    private static final EquipmentCapture capture=new EquipmentCapture();

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) throws ReflectiveOperationException {
        if(event.phase!=TickEvent.Phase.END || !Boolean.getBoolean("toe.placement.test")
                || Boolean.getBoolean("toe.macro.world.qa")) return;
        var mc=Minecraft.getInstance();
        if(!opening && mc.screen instanceof TitleScreen && mc.getOverlay()==null) {
            opening=true;
            mc.options.pauseOnLostFocus=false;
            String name="Placement QA "+System.currentTimeMillis();
            String temporaryReopen = System.getProperty("toe.temporary.reopen");
            if (Boolean.getBoolean("toe.temporary.qa") && temporaryReopen != null
                    && temporaryReopen.matches("Placement QA [a-zA-Z0-9 _-]{1,64}")) {
                var open = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(
                        net.minecraft.client.gui.screens.worldselection.WorldOpenFlows.class, "m_233145_",
                        net.minecraft.client.gui.screens.Screen.class, String.class, boolean.class, boolean.class);
                open.invoke(mc.createWorldOpenFlows(), mc.screen, temporaryReopen, false, false);
            }
            else if(BELT_LIFECYCLE) mc.createWorldOpenFlows().loadLevel(mc.screen,"Belt Lifecycle QA");
            else if(BELT_MIGRATION) mc.createWorldOpenFlows().loadLevel(mc.screen,"Belt Migration QA");
            else if(MIGRATION) mc.createWorldOpenFlows().loadLevel(mc.screen,"External Migration QA");
            else mc.createWorldOpenFlows().createFreshLevel(name,new LevelSettings(name,GameType.SURVIVAL,false,
                    Difficulty.PEACEFUL,false,new GameRules(),WorldDataConfiguration.DEFAULT),
                    new WorldOptions(5481,false,false),WorldPresets::createNormalWorldDimensions);
        }
        if(mc.player==null || mc.level==null || mc.getOverlay()!=null || mc.getSingleplayerServer()==null) return;
        if (Boolean.getBoolean("toe.temporary.qa")) return;
        tick++;
        if(BELT_LIFECYCLE) {
            testLanternLifecycle(mc);
            return;
        }
        if(KIT_CLASS>=0 && stage==99) {
            if(tick>=60) mc.stop();
            return;
        }
        if(trial==TRIALS.size()) {
            int flightEnd=CAPTURE?70:38;
            int chamberReady=flightEnd+(CAPTURE?52:72);
            if(tick==20) {
                check("inventory_screen",mc.screen instanceof com.towerofentropy.client.ui.ArcaneInventory);
                var font=ArcaneFont.get();
                check("real_bold_digits_and_style",font.width("0123456789")>0
                        && font.width(Component.literal("0123456789").withStyle(net.minecraft.ChatFormatting.BOLD))
                        ==font.width("0123456789"));
                if (!MIGRATION && !BELT_MIGRATION && !CAPTURE) checkEquipmentModels(mc);
                Screenshot.grab(mc.gameDirectory,"placement-qa-inventory.png",mc.getMainRenderTarget(),message->{});
                if(!ELYTRA) finish(mc);
                else {
                    var texture=new net.minecraft.resources.ResourceLocation("minecraft","textures/entity/elytra.png");
                    check("elytra_texture_pack",mc.getResourceManager().getResource(texture)
                            .map(resource->resource.sourcePackId().contains("elytra_ender_dragon")).orElse(false));
                    mc.setScreen(null);
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    var server=mc.getSingleplayerServer();
                    var id=mc.player.getUUID();
                    server.execute(()->{
                        var player=server.getPlayerList().getPlayer(id);
                        if (!MIGRATION && !BELT_MIGRATION && !CAPTURE) checkClassEquipment(mc, player);
                        player.inventoryMenu.getSlot(com.towerofentropy.inventory.EquipmentSlots.WINGS)
                                .set(new ItemStack(Items.ELYTRA));
                        player.inventoryMenu.broadcastChanges();
                        player.teleportTo(player.getX(),player.getY()+(CAPTURE?48:32),player.getZ());
                    });
                }
            }
            if(ELYTRA && tick==23) {
                mc.setWindowActive(true);
                mc.options.keyJump.setDown(true);
            }
            if(ELYTRA && tick==25) mc.options.keyJump.setDown(false);
            if(ELYTRA && tick==28) {
                check("short_airborne_press_keeps_elytra_closed",!mc.player.isFallFlying());
                mc.options.keyJump.setDown(true);
            }
            if(ELYTRA && CAPTURE && tick>=32 && tick<=flightEnd && tick%2==0 && mc.player.isFallFlying()) capture.sample(mc);
            if(ELYTRA && tick==flightEnd) {
                mc.options.keyJump.setDown(false);
                check("elytra_glide_with_backpack",mc.player.isFallFlying() && com.towerofentropy.inventory.BackpackSlot
                        .functional(mc.player.getInventory().getItem(com.towerofentropy.inventory.BackpackSlot.INDEX)));
                Screenshot.grab(mc.gameDirectory,"external-qa-elytra.png",mc.getMainRenderTarget(),message->{});
                if(CAPTURE) capture.save(mc,"external-qa-elytra-flight.gif");
                if(CAPTURE) {
                    if(com.towerofentropy.inventory.BeltLantern.equipped(mc.player)==null) finish(mc);
                    else prepareLanternChamber(mc);
                }
            }
            if(ELYTRA && !CAPTURE && tick==flightEnd+3) mc.options.keyJump.setDown(true);
            if(ELYTRA && !CAPTURE && tick==flightEnd+5) {
                mc.options.keyJump.setDown(false);
                check("jump_in_open_flight_keeps_elytra",mc.player.isFallFlying());
                prepareFlightWall(mc);
            }
            if(ELYTRA && !CAPTURE && tick==flightEnd+10) mc.options.keyJump.setDown(true);
            if(ELYTRA && !CAPTURE && tick>=flightEnd-4 && tick<=flightEnd+18 && tick%2==0) capture.sample(mc);
            if(ELYTRA && !CAPTURE && tick==flightEnd+13) {
                mc.options.keyJump.setDown(false);
                check("new_press_transfers_flight_to_wall",!mc.player.isFallFlying()
                        && com.towerofentropy.client.ClientWallVisual.ownsJump());
                Screenshot.grab(mc.gameDirectory,"m012-elytra-wall.png",mc.getMainRenderTarget(),message->{});
            }
            if(ELYTRA && !CAPTURE && tick==flightEnd+15) mc.options.keyJump.setDown(true);
            if(ELYTRA && !CAPTURE && tick==flightEnd+19) {
                mc.options.keyJump.setDown(false);
                capture.save(mc,"m012-elytra-wall.gif");
                check("wall_jump_available_after_glide_grab",com.towerofentropy.client.ClientWallVisual.jumping());
                if(com.towerofentropy.inventory.BeltLantern.equipped(mc.player)==null) finish(mc);
                else prepareLanternChamber(mc);
            }
            if(ELYTRA && stage!=99 && tick==chamberReady) {
                check("belt_light_source_without_backpack_or_hands",mc.player.getMainHandItem().isEmpty()
                        && mc.player.getOffhandItem().isEmpty()
                        && mc.player.getInventory().getItem(com.towerofentropy.inventory.BackpackSlot.INDEX).isEmpty()
                        && com.towerofentropy.client.lighting.EquippedLightSources.needsAttachments(mc.player));
                if(!CAPTURE) Screenshot.grab(mc.gameDirectory,"external-qa-belt-cave.png",mc.getMainRenderTarget(),message->{});
                var equipped=com.towerofentropy.inventory.BeltLantern.equipped(mc.player);
                if(equipped==null) finish(mc);
                else {
                    chamberLantern=equipped.stack().copy();
                    setChamberLantern(mc,ItemStack.EMPTY);
                }
            }
            if(ELYTRA && stage!=99 && tick==chamberReady+25) {
                check("belt_light_source_removed",com.towerofentropy.inventory.BeltLantern.equipped(mc.player)==null
                        && !com.towerofentropy.client.lighting.EquippedLightSources.needsAttachments(mc.player));
                if(!CAPTURE) Screenshot.grab(mc.gameDirectory,"external-qa-belt-cave-off.png",mc.getMainRenderTarget(),message->{});
                setChamberLantern(mc,chamberLantern);
            }
            if(ELYTRA && stage!=99 && tick==chamberReady+50) {
                check("belt_lantern_reequipped",com.towerofentropy.inventory.BeltLantern.equipped(mc.player)!=null);
                if(CAPTURE) mc.options.keyUp.setDown(true);
                else prepareWall(mc);
            }
            if(ELYTRA && !CAPTURE && stage!=99 && tick==chamberReady+57) {
                check("wall_contact_does_not_grab_automatically",!com.towerofentropy.client.ClientWallVisual.ownsJump());
                mc.options.keyJump.setDown(true);
            }
            if(ELYTRA && !CAPTURE && stage!=99 && tick==chamberReady+59) mc.options.keyJump.setDown(false);
            if(ELYTRA && !CAPTURE && stage!=99 && tick==chamberReady+63) {
                check("short_airborne_press_grabs_wall",com.towerofentropy.client.ClientWallVisual.ownsJump());
            }
            if(ELYTRA && !CAPTURE && stage!=99 && tick>=chamberReady+70) testCombatSequence(mc,tick-chamberReady-70);
            if(ELYTRA && CAPTURE && stage!=99 && tick>=chamberReady+52 && tick<=chamberReady+80 && tick%2==0) {
                capture.sample(mc);
            }
            if(ELYTRA && CAPTURE && stage!=99 && tick==chamberReady+81) {
                mc.options.keyUp.setDown(false);
                capture.save(mc,"external-qa-belt-walk.gif");
                finish(mc);
            }
            if(stage==99 && tick>=60) mc.stop();
            return;
        }
        var scenario=TRIALS.get(trial);
        var server=mc.getSingleplayerServer();
        var id=mc.player.getUUID();
        if(stage==0 && tick>=20) {
            stage=1;
            mc.setScreen(null);
            mc.options.setCameraType(scenario.camera);
            server.execute(()->{
                ServerPlayer player=server.getPlayerList().getPlayer(id);
                RpgData.select(player,KIT_CLASS<0?0:KIT_CLASS);
                if(KIT_CLASS>=0) {
                    boolean selected=RpgData.role(RpgData.data(player))==RpgData.Role.values()[KIT_CLASS];
                    mc.execute(()->check("selected_class_"+RpgData.Role.values()[KIT_CLASS],selected));
                }
                var feet=player.blockPosition().atY(190);
                var base=feet.offset(2,-1,0);
                var level=player.serverLevel();
                for(int x=0;x<=3;x++) for(int y=0;y<=3;y++) for(int z=-2;z<=1;z++)
                    level.setBlockAndUpdate(feet.offset(x,y,z),Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(feet.below(),Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(base,Blocks.STONE.defaultBlockState());
                for(int y=1;y<=3;y++) level.setBlockAndUpdate(base.above(y),Blocks.AIR.defaultBlockState());
                prepareGather(player,base.north().above(),scenario.gather);
                player.teleportTo(feet.getX()+.5,feet.getY(),feet.getZ()+.5);
                player.getInventory().selected=0;
                player.getInventory().setItem(0,scenario.offhand?ItemStack.EMPTY:new ItemStack(scenario.block,4));
                player.getInventory().setItem(QuickSlots.OFFHAND,scenario.offhand?new ItemStack(scenario.block,4):ItemStack.EMPTY);
                if(scenario.face!=Direction.UP) level.setBlockAndUpdate(base.relative(scenario.face),Blocks.AIR.defaultBlockState());
                player.getInventory().setItem(QuickSlots.WEAPON,new ItemStack(Items.IRON_SWORD));
                player.getInventory().setItem(QuickSlots.PICKAXE,new ItemStack(Items.DIAMOND_PICKAXE));
                player.getInventory().setItem(QuickSlots.AXE,new ItemStack(Items.DIAMOND_AXE));
                player.inventoryMenu.broadcastFullState();
                mc.execute(()->{support=base;tick=0;stage=2;});
            });
        } else if(stage==2) {
            var target=support.north().above();
            if(trial==1 && KIT_CLASS<0 && !MIGRATION && !BELT_MIGRATION) {
                if(tick==6) testImpact(mc);
                if(tick==20) server.execute(()->{
                    if(hitstunTarget==null) return;
                    boolean ended=!com.towerofentropy.combat.CombatImpact.stunned(hitstunTarget)
                            && hitstunTarget.getTarget()==server.getPlayerList().getPlayer(id);
                    hitstunTarget.discard();
                    hitstunTarget=null;
                    mc.execute(()->check("hitstun_expires_and_keeps_target",ended));
                });
            }
            if(trial==1 && net.minecraftforge.fml.ModList.get().isLoaded("sophisticatedbackpacks")) {
                if(tick==4) backpackDraws=com.towerofentropy.client.PlayerRendererR3.backpackDraws;
                if(tick==20) {
                    check("worn_backpack_draw",com.towerofentropy.client.PlayerRendererR3.backpackDraws>backpackDraws);
                    Screenshot.grab(mc.gameDirectory,"external-qa-worn.png",mc.getMainRenderTarget(),message->{});
                }
            }
            if(trial==0 && net.minecraftforge.fml.ModList.get().isLoaded("sophisticatedbackpacks")) {
                var pack=mc.player.getInventory().getItem(com.towerofentropy.inventory.BackpackSlot.INDEX);
                if(tick==14) {
                    boolean attached=!com.towerofentropy.inventory.BackpackSlot.lantern(pack).isEmpty();
                    int loose=0;
                    var inventory=mc.player.getInventory();
                    for(int slot=0;slot<inventory.getContainerSize();slot++) {
                        var stack=inventory.getItem(slot);
                        if(stack.is(Items.LANTERN)) loose+=stack.getCount();
                    }
                    var belt=com.towerofentropy.inventory.BeltLantern.equipped(mc.player);
                    if(BELT_MIGRATION) {
                        check("old_attached_lantern_in_native_belt", com.towerofentropy.inventory.BackpackSlot.functional(pack)
                                && !attached && loose==0 && belt!=null && belt.stack().getCount()==1);
                    } else if(MIGRATION) {
                        check("old_character_backpack_and_existing_lantern",com.towerofentropy.inventory.BackpackSlot.functional(pack)
                                && !attached && loose+(belt==null?0:belt.stack().getCount())==1);
                    } else {
                        boolean nativeBelt=net.minecraftforge.fml.ModList.get().isLoaded("curios");
                        LogUtils.getLogger().info("TOE_BELT_STARTER pack={} legacy={} belt={} loose={}",pack,attached,
                                belt,loose);
                        check("starter_backpack_and_lantern",com.towerofentropy.inventory.BackpackSlot.functional(pack)
                                && !attached && (nativeBelt ? belt!=null && loose==0 : loose==1));
                    }
                    net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
                            .getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_B));
                }
                if(tick==27) {
                    check("native_backpack_key",mc.screen!=null
                            && mc.screen.getClass().getName().startsWith("net.p3pp3rf1y.sophisticatedbackpacks"));
                    if(mc.screen!=null) {
                        Screenshot.grab(mc.gameDirectory,"external-qa-backpack.png",mc.getMainRenderTarget(),message->{});
                        mc.player.closeContainer();
                    }
                }
                if(KIT_CLASS>=0 && tick==32) {
                    mc.setWindowActive(true);
                    net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
                            .getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_Y));
                }
                if(KIT_CLASS>=0 && tick==42) {
                    check("native_curios_key",mc.screen!=null
                            && mc.screen.getClass().getName().startsWith("top.theillusivec4.curios"));
                    finish(mc);
                    return;
                }
            }
            if(tick==15 && scenario.gather!=Gather.NONE) RpgNetwork.gather(target,Direction.UP);
            if(KIT_CLASS<0 && tick==(trial==0?34:22) && (scenario.gather==Gather.CANCEL || scenario.gather==Gather.NONE)) {
                if(scenario.gather==Gather.CANCEL) check("gather_started_before_right_click",ClientGathering.active());
                use(mc,support,scenario.face);
                stage=3;
                tick=0;
            } else if(tick>22 && scenario.gather!=Gather.NONE && scenario.gather!=Gather.CANCEL
                    && (!ClientGathering.active() || tick>90)) {
                var other=scenario.gather==Gather.TREE?target.above(2):target.north();
                check("gather_completed_"+scenario.gather,!ClientGathering.active()
                        && mc.level.getBlockState(target).isAir()
                        && (scenario.gather==Gather.STONE || mc.level.getBlockState(other).isAir()));
                use(mc,support,scenario.face);
                stage=3;
                tick=0;
            }
        } else if(stage==3 && tick==24) {
            stage=1;
            var pos=support;
            server.execute(()->{
                ServerPlayer player=server.getPlayerList().getPlayer(id);
                boolean placed=player.serverLevel().getBlockState(pos.relative(scenario.face)).is(scenario.block);
                boolean consumed=player.getInventory().getItem(scenario.offhand?QuickSlots.OFFHAND:0).getCount()==3;
                boolean cancelled=scenario.gather!=Gather.CANCEL
                        || (!com.towerofentropy.rpg.Gathering.active(player)
                            && player.serverLevel().getBlockState(pos.north().above()).is(Blocks.STONE));
                mc.execute(()->{
                    check(scenario.block+"_"+scenario.camera+"_"+scenario.face+(scenario.offhand?"_offhand":""),placed && consumed && cancelled);
                    if(placed && (scenario.block==Blocks.OAK_DOOR || scenario.block==Blocks.CHEST)) {
                        stage=4;
                        tick=0;
                    } else next(mc);
                });
            });
        } else if(stage==4 && tick==8) {
            use(mc,support.above(),Direction.UP);
        } else if(stage==4 && tick==28) {
            if(scenario.block==Blocks.CHEST) {
                check("open_chest",mc.screen instanceof ContainerScreen);
                mc.player.closeContainer();
            } else {
                var door=mc.level.getBlockState(support.above());
                check("open_door",door.is(Blocks.OAK_DOOR) && door.getValue(DoorBlock.OPEN));
            }
            next(mc);
        }
    }

    private static void testImpact(Minecraft mc) {
        var server=mc.getSingleplayerServer();
        var id=mc.player.getUUID();
        server.execute(()->{
            var player=server.getPlayerList().getPlayer(id);
            var level=player.serverLevel();
            var attacker=net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
            var mob=net.minecraft.world.entity.EntityType.COW.create(level);
            var boss=net.minecraft.world.entity.EntityType.WARDEN.create(level);
            if(attacker==null || mob==null || boss==null) return;
            attacker.setPos(player.getX()+2,player.getY(),player.getZ());
            mob.setPos(player.getX()+3,player.getY(),player.getZ());
            mob.setTarget(player);
            hitstunTarget=mob;
            var before=player.getDeltaMovement();
            float health=player.getHealth();
            server.setDifficulty(Difficulty.NORMAL,true);
            boolean accepted=player.hurt(level.damageSources().mobAttack(attacker),2);
            boolean normal=player.getHealth()<health && player.getDeltaMovement().distanceToSqr(before)<1e-9;
            LogUtils.getLogger().info("TOE_M012_IMPACT accepted={} hp={}->{} velocity={}->{}",
                    accepted,health,player.getHealth(),before,player.getDeltaMovement());
            mob.hurt(level.damageSources().playerAttack(player),1);
            boolean stunned=com.towerofentropy.combat.CombatImpact.stunned(mob) && mob.getTarget()==player;
            player.invulnerableTime=0;
            float second=player.getHealth();
            player.hurt(level.damageSources().mobAttack(mob),2);
            boolean interrupted=player.getHealth()==second;
            server.setDifficulty(Difficulty.PEACEFUL,true);
            boss.hurt(level.damageSources().playerAttack(player),1);
            boolean resistant=!com.towerofentropy.combat.CombatImpact.stunned(boss);
            mc.execute(()->{
                check("mob_attack_damages_without_knockback",normal);
                check("ordinary_mob_hitstun",stunned);
                check("stunned_mob_cannot_deal_pending_melee",interrupted);
                check("boss_hitstun_resistance",resistant);
            });
        });
    }

    private static void testLanternLifecycle(Minecraft mc) {
        if(tick==20) {
            beforeRespawn=mc.player;
            var belt=com.towerofentropy.inventory.BeltLantern.equipped(mc.player);
            check("reload_preserves_one_migrated_lantern",belt!=null && belt.stack().getCount()==1);
            var server=mc.getSingleplayerServer();
            var id=mc.player.getUUID();
            server.execute(()->{
                var player=server.getPlayerList().getPlayer(id);
                player.level().getGameRules().getRule(GameRules.RULE_DO_IMMEDIATE_RESPAWN).set(true,server);
                player.kill();
            });
        }
        if(tick==60) {
            var belt=com.towerofentropy.inventory.BeltLantern.equipped(mc.player);
            check("death_preserves_equipped_lantern",mc.player!=beforeRespawn && mc.player.isAlive()
                    && belt!=null && belt.stack().getCount()==1);
            finish(mc);
        }
        if(tick>=70) mc.stop();
    }

    private static void prepareLanternChamber(Minecraft mc) {
        var server=mc.getSingleplayerServer();
        var id=mc.player.getUUID();
        server.execute(()->{
            var player=server.getPlayerList().getPlayer(id);
            var center=player.blockPosition().atY(-40);
            var level=player.serverLevel();
            int radius=CAPTURE?8:4;
            for(int x=-radius;x<=radius;x++) for(int y=-1;y<=4;y++) for(int z=-radius;z<=radius;z++) {
                boolean wall=Math.abs(x)==radius || Math.abs(z)==radius || y==-1 || y==4;
                level.setBlockAndUpdate(center.offset(x,y,z),(wall?Blocks.STONE:Blocks.AIR).defaultBlockState());
            }
            var pack=player.getInventory().removeItemNoUpdate(com.towerofentropy.inventory.BackpackSlot.INDEX);
            if(!pack.isEmpty()) player.getInventory().add(pack);
            player.getInventory().setItem(player.getInventory().selected,ItemStack.EMPTY);
            player.getInventory().setItem(QuickSlots.OFFHAND,ItemStack.EMPTY);
            player.stopFallFlying();
            player.teleportTo(center.getX()+.5,center.getY(),center.getZ()+.5);
            player.inventoryMenu.broadcastFullState();
        });
    }

    private static void prepareWall(Minecraft mc) {
        var server=mc.getSingleplayerServer();
        var id=mc.player.getUUID();
        server.execute(()->{
            var player=server.getPlayerList().getPlayer(id);
            var base=player.blockPosition().atY(217);
            for(int y=-9;y<=11;y++) for(int z=-2;z<=2;z++)
                player.serverLevel().setBlockAndUpdate(base.offset(1,y,z),Blocks.STONE.defaultBlockState());
            player.teleportTo(base.getX()+.68,base.getY()+5,base.getZ()+.5);
        });
    }

    private static void prepareFlightWall(Minecraft mc) {
        var server=mc.getSingleplayerServer();
        var id=mc.player.getUUID();
        server.execute(()->{
            var player=server.getPlayerList().getPlayer(id);
            var base=player.blockPosition();
            for(int y=-10;y<=12;y++) for(int z=-8;z<=8;z++)
                player.serverLevel().setBlockAndUpdate(base.offset(1,y,z),Blocks.STONE.defaultBlockState());
            player.teleportTo(player.serverLevel(),base.getX()+.68,base.getY()+.5,base.getZ()+.5,0,0);
            player.setDeltaMovement(0,-.01,0);
            player.hurtMarked=true;
        });
    }

    private static void checkEquipmentModels(Minecraft mc) {
        var registry = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        for (String type : new String[]{"pickaxe", "axe", "shovel", "hoe", "sword"}) {
            int baked = 0;
            for (String material : new String[]{"wooden", "stone", "iron", "golden", "diamond", "netherite"}) {
                var item = registry.get(new net.minecraft.resources.ResourceLocation("minecraft", material + "_" + type));
                var model = mc.getItemRenderer().getModel(new ItemStack(item), mc.level, mc.player, 0);
                if (model != mc.getModelManager().getMissingModel() && model.isGui3d()
                        && model.getQuads(null, null, net.minecraft.util.RandomSource.create(0)).size() >= 6) baked++;
            }
            check("six_baked_3d_" + type, baked == 6);
        }
    }

    private static void checkClassEquipment(Minecraft mc, net.minecraft.server.level.ServerPlayer player) {
        var data = RpgData.data(player);
        int originalRole = data.getInt("class");
        try {
            var access = net.minecraft.world.inventory.ContainerLevelAccess.create(player.level(), player.blockPosition());
            var otherClass = new ItemStack(Items.IRON_CHESTPLATE);
            for (var role : RpgData.Role.values()) {
                data.putInt("class", role.ordinal() + 1);
                var crafting = new net.minecraft.world.inventory.CraftingMenu(1, player.getInventory(), access);
                checkArmorMatrix(mc, player, role, access, crafting);
                checkArsenalRecipes(mc, player, role, crafting);
                for (int i = 1; i <= 9; i++) {
                    crafting.getSlot(i).set(i == 2 ? ItemStack.EMPTY : new ItemStack(Items.IRON_INGOT));
                }
                ItemStack preview = crafting.getSlot(0).getItem();
                boolean correct = preview.is(Items.IRON_CHESTPLATE)
                        && com.towerofentropy.rpg.ClassEquipment.required(preview) == role
                        && preview.getHoverName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents name
                        && name.getKey().equals("toe.equipment.armor_name");
                mc.execute(() -> check("class_iron_crafting_preview_" + role, correct));

                var smithing = new net.minecraft.world.inventory.SmithingMenu(2, player.getInventory(), access);
                smithing.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
                ItemStack diamond = new ItemStack(Items.DIAMOND_CHESTPLATE);
                diamond.enchant(net.minecraft.world.item.enchantment.Enchantments.ALL_DAMAGE_PROTECTION, 2);
                diamond.setDamageValue(17);
                smithing.getSlot(1).set(diamond);
                smithing.getSlot(2).set(new ItemStack(Items.NETHERITE_INGOT));
                ItemStack upgraded = smithing.getSlot(3).getItem();
                boolean preserved = upgraded.is(Items.NETHERITE_CHESTPLATE)
                        && com.towerofentropy.rpg.ClassEquipment.required(upgraded) == role
                        && upgraded.isEnchanted() && upgraded.getDamageValue() == 17;
                mc.execute(() -> check("class_netherite_preview_" + role, preserved));

                if (role == RpgData.Role.WARRIOR) otherClass = preview.copy();
                else {
                    boolean disallowed = !otherClass.isEmpty() && !player.inventoryMenu.getSlot(6).mayPlace(otherClass);
                    mc.execute(() -> check("class_foreign_chest_slot_" + role, disallowed));
                }
            }
        } catch (Exception error) {
            LogUtils.getLogger().error("Class equipment fixture failed", error);
            mc.execute(() -> check("class_equipment_fixture", false));
        } finally {
            if (originalRole == 0) data.remove("class");
            else data.putInt("class", originalRole);
        }
    }

    private static void checkArsenalRecipes(Minecraft mc, net.minecraft.server.level.ServerPlayer player,
            RpgData.Role role, net.minecraft.world.inventory.CraftingMenu crafting) {
        var roles = RpgData.Role.values();
        var names = new String[]{"greataxe", "ranger_dagger", "arcane_dagger"};
        var patterns = new String[]{"III" + "IS " + " S ", "I  C  S  ", "I  A  S  "};
        var registry = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        int allowed = 0, denied = 0;
        for (int recipe = 0; recipe < names.length; recipe++) {
            for (int index = 0; index < 9; index++) {
                var item = switch (patterns[recipe].charAt(index)) {
                    case 'I' -> Items.IRON_INGOT;
                    case 'S' -> Items.STICK;
                    case 'C' -> Items.COPPER_INGOT;
                    case 'A' -> Items.AMETHYST_SHARD;
                    default -> Items.AIR;
                };
                crafting.getSlot(index + 1).set(new ItemStack(item));
            }
            var item = registry.get(new net.minecraft.resources.ResourceLocation("towerofentropy", names[recipe]));
            var result = crafting.getSlot(0).getItem();
            var stack = new ItemStack(item);
            var equipment = player.inventoryMenu.getSlot(com.towerofentropy.inventory.EquipmentSlots.WEAPON);
            if (roles[recipe] == role && result.is(item) && equipment.mayPlace(stack)) allowed++;
            if (roles[recipe] != role && result.isEmpty() && !equipment.mayPlace(stack)) denied++;
        }
        boolean correct = allowed == 1 && denied == 2;
        mc.execute(() -> check("class_arsenal_recipes_and_equip_" + role, correct));
    }

    private static void checkArmorMatrix(Minecraft mc, net.minecraft.server.level.ServerPlayer player,
            RpgData.Role role, net.minecraft.world.inventory.ContainerLevelAccess access,
            net.minecraft.world.inventory.CraftingMenu crafting) {
        var smithing = new net.minecraft.world.inventory.SmithingMenu(2, player.getInventory(), access);
        smithing.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        smithing.getSlot(2).set(new ItemStack(Items.NETHERITE_INGOT));
        var materials = new net.minecraft.world.item.Item[]{Items.LEATHER, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND};
        var prefixes = new String[]{"leather", "iron", "golden", "diamond"};
        var suffixes = new String[]{"helmet", "chestplate", "leggings", "boots"};
        var recipes = new String[]{"####.#...", "#.#######", "####.##.#", "#.##.#..."};
        var registry = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        int crafted = 0;
        int upgraded = 0;
        for (int material = 0; material < materials.length; material++) {
            for (int piece = 0; piece < suffixes.length; piece++) {
                for (int cell = 0; cell < 9; cell++) {
                    crafting.getSlot(cell + 1).set(recipes[piece].charAt(cell) == '#'
                            ? new ItemStack(materials[material]) : ItemStack.EMPTY);
                }
                ItemStack preview = crafting.getSlot(0).getItem();
                var expected = registry.get(new net.minecraft.resources.ResourceLocation("minecraft",
                        prefixes[material] + "_" + suffixes[piece]));
                if (preview.is(expected) && com.towerofentropy.rpg.ClassEquipment.required(preview) == role) crafted++;
                if (material != 3) continue;
                smithing.getSlot(1).set(preview.copy());
                ItemStack result = smithing.getSlot(3).getItem();
                var netherite = registry.get(new net.minecraft.resources.ResourceLocation("minecraft",
                        "netherite_" + suffixes[piece]));
                if (result.is(netherite) && com.towerofentropy.rpg.ClassEquipment.required(result) == role) upgraded++;
            }
        }
        boolean complete = crafted == 16 && upgraded == 4;
        LogUtils.getLogger().info("TOE_CLASS_ARMOR_MATRIX role={} crafted={} upgraded={}",role,crafted,upgraded);
        mc.execute(() -> check("twenty_armor_previews_" + role, complete));
    }

    private static void testCombatSequence(Minecraft mc,int age) {
        var server=mc.getSingleplayerServer();
        var id=mc.player.getUUID();
        if(age>=14 && age<=42 && age%2==0) capture.sample(mc);
        if(age==43) capture.save(mc,"m012-combat.gif");
        if(age!=0 && age!=3 && age<12) return;
        server.execute(()->{
            if (arenaComplete) return;
            var player=server.getPlayerList().getPlayer(id);
            try {
                switch(age) {
                    case 0 -> {
                        var level=player.serverLevel();
                        server.setDifficulty(Difficulty.NORMAL,true);
                        var floor=player.blockPosition().atY(195);
                        for(int x=-3;x<=3;x++) for(int z=-3;z<=12;z++)
                            level.setBlockAndUpdate(floor.offset(x,0,z),Blocks.STONE.defaultBlockState());
                        player.teleportTo(level,floor.getX()+.5,floor.getY()+1,floor.getZ()+.5,0,0);
                        player.getInventory().setItem(QuickSlots.WEAPON,new ItemStack(Items.IRON_SWORD));
                        for(int side : new int[]{-1,1}) {
                            var target=net.minecraft.world.entity.EntityType.COW.create(level);
                            if(target==null) continue;
                            target.setNoAi(true);
                            target.setPos(player.getX()+side*.55,player.getY(),player.getZ()+1.6);
                            level.addFreshEntity(target);
                        }
                        arenaAttacker=net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
                        if(arenaAttacker!=null) arenaAttacker.setPos(player.getX()+2,player.getY(),player.getZ());
                        var status=com.towerofentropy.combat.CombatController.status(id);
                        startImpacts=status==null?0:status.impacts();
                        startAttacks=status==null?0:status.accepted();
                    }
                    case 3 -> com.towerofentropy.combat.WeaponReadiness.toggle(player);
                    case 12,15,18,21,74 -> {
                        var result=com.towerofentropy.combat.CombatController.requestAttack(player,age==74);
                        LogUtils.getLogger().info("TOE_M012_COMBAT age={} result={} posture={} ground={} hand={}",
                                age,result,com.towerofentropy.combat.WeaponReadiness.posture(player),
                                player.onGround(),player.getMainHandItem());
                        mc.execute(()->check("combat_input_"+age,result.equals(age==12||age==74?"accepted":"queued")));
                    }
                    default -> { }
                }
                var status=com.towerofentropy.combat.CombatController.status(id);
                long serverTick=player.serverLevel().getGameTime();
                int attacks=status==null?0:status.accepted()-startAttacks;
                if (status!=null && status.attacking() && arenaAttacker!=null && attacks>lastDamagedAttack
                        && serverTick>=status.startedTick()+2) {
                    lastDamagedAttack=attacks;
                    player.invulnerableTime=0;
                    float health=player.getHealth();
                    var movement=player.getDeltaMovement();
                    player.hurt(player.damageSources().mobAttack(arenaAttacker),2);
                    boolean survivedDamage=player.getHealth()<health
                            && player.getDeltaMovement().distanceToSqr(movement)<1e-9;
                    if (survivedDamage) damageDuringAttacks++;
                    LogUtils.getLogger().info("TOE_M012_COMBAT_DAMAGE attack={} serverTick={} result={} status={}",
                            attacks,serverTick,survivedDamage,status);
                }
                if (age>=140 || (attacks==5 && status!=null && !status.attacking())) {
                    arenaComplete=true;
                    LogUtils.getLogger().info("TOE_M012_COMBAT_FINAL startImpacts={} status={}",startImpacts,status);
                    mc.execute(()->{
                        check("normal_damage_during_five_attacks_without_knockback",damageDuringAttacks==5);
                        check("five_combat_impact_windows_survive_damage",status!=null && status.impacts()-startImpacts==5);
                        check("combat_sequence_hits_mobs",status!=null && status.hits()>0);
                        finish(mc);
                    });
                }
            } catch (Exception problem) {
                arenaComplete=true;
                mc.execute(()->{
                    LogUtils.getLogger().error("Combat sequence fixture failed",problem);
                    check("combat_sequence_fixture",false);
                    finish(mc);
                });
            }
        });
    }

    private static void setChamberLantern(Minecraft mc,ItemStack lantern) {
        var server=mc.getSingleplayerServer();
        var id=mc.player.getUUID();
        server.execute(()->{
            var player=server.getPlayerList().getPlayer(id);
            try {
                var curios=Class.forName("top.theillusivec4.curios.api.CuriosApi");
                var handler=Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
                var capability=(net.minecraftforge.common.util.LazyOptional<?>)curios.getMethod("getCuriosInventory",
                        net.minecraft.world.entity.LivingEntity.class).invoke(null,player);
                handler.getMethod("setEquippedCurio",String.class,int.class,ItemStack.class)
                        .invoke(capability.resolve().orElseThrow(),"belt",0,lantern);
            } catch (ReflectiveOperationException error) {
                mc.execute(()->check("set_chamber_lantern",false));
                LogUtils.getLogger().error("Could not change the QA belt state",error);
            }
        });
    }

    private static void finish(Minecraft mc) {
        LogUtils.getLogger().info("TOE_PLACEMENT_RESULT failures={} framebuffer={}x{}",failed,
                mc.getWindow().getWidth(),mc.getWindow().getHeight());
        stage=99;
    }

    private static void next(Minecraft mc) {
        trial++;
        tick=0;
        stage=0;
        if(trial==TRIALS.size()) {
            mc.getToasts().clear();
            mc.setScreen(new InventoryScreen(mc.player));
        }
    }

    private static void prepareGather(ServerPlayer player,BlockPos target,Gather gather) {
        var level=player.serverLevel();
        for(int y=0;y<=3;y++) {
            level.setBlockAndUpdate(target.above(y),Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(target.north().above(y),Blocks.AIR.defaultBlockState());
        }
        switch(gather) {
            case STONE,CANCEL -> level.setBlockAndUpdate(target,Blocks.STONE.defaultBlockState());
            case TREE -> {
                level.setBlockAndUpdate(target.below(),Blocks.DIRT.defaultBlockState());
                for(int y=0;y<3;y++) level.setBlockAndUpdate(target.above(y),Blocks.OAK_LOG.defaultBlockState());
                level.setBlockAndUpdate(target.above(3),Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE,1));
            }
            case VEIN -> {
                level.setBlockAndUpdate(target,Blocks.IRON_ORE.defaultBlockState());
                level.setBlockAndUpdate(target.north(),Blocks.DEEPSLATE_IRON_ORE.defaultBlockState());
            }
            default -> {}
        }
    }

    private static void use(Minecraft mc,BlockPos pos,Direction face) throws ReflectiveOperationException {
        if(startUse==null) startUse=ObfuscationReflectionHelper.findMethod(Minecraft.class,"m_91277_");
        mc.hitResult=new BlockHitResult(Vec3.atCenterOf(pos).add(face.getStepX()*.5,face.getStepY()*.5,face.getStepZ()*.5),
                face,pos,false);
        startUse.invoke(mc);
    }

    private static void check(String name,boolean pass) {
        if(!pass) failed++;
        LogUtils.getLogger().info("TOE_PLACEMENT_CHECK {} {}",name,pass?"PASS":"FAIL");
    }
}
