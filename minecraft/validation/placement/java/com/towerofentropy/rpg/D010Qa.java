package com.towerofentropy.rpg;

import com.mojang.logging.LogUtils;
import com.towerofentropy.client.ui.WorldMapScreen;
import com.towerofentropy.exploration.WaypointNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;

public final class D010Qa {
    private static boolean started;
    private static volatile boolean ready,failed;
    private static int ticks;
    private static final boolean WILDLIFE_QA=Boolean.getBoolean("toe.wildlife.qa");
    private D010Qa(){}

    public static void tick(Minecraft mc, IntegratedServer server) {
        if(failed) {mc.stop();return;}
        if(!started) {
            started=true;
            UUID id=mc.player.getUUID();
            server.execute(()->{
                try {
                    var player=server.getPlayerList().getPlayer(id);
                    if (Boolean.getBoolean("toe.balance.qa")) checkBalance(player);
                    RpgData.select(player,0);
                    if (WILDLIFE_QA) {
                        checkProgression(player);
                        player.serverLevel().setDayTime(2000);
                    }
                    var random=RandomSource.create(45030);
                    for(var rank:GearRolls.Rank.values()) {
                        var stack=new ItemStack(Items.DIAMOND_SWORD);
                        stack.setDamageValue(3);
                        GearRolls.generate(stack,random,GearRolls.Source.CRAFT,rank);
                        var tag=stack.getTag().getCompound("TowerGear");
                        var snapshot=stack.copy();
                        GearRolls.generate(stack,random,GearRolls.Source.GUARDIAN,GearRolls.Rank.LEGENDARY);
                        require("rarity_"+rank.name(),tag.getInt("Quality")>=0 && tag.getInt("Quality")<=100
                                && tag.getList("Affixes",10).size()==rank.count && GearRolls.rank(stack)==rank
                                && stack.getDamageValue()==3 && ItemStack.isSameItemSameTags(stack,snapshot));
                        if(rank==GearRolls.Rank.LEGENDARY) require("legendary_enchanted",stack.isEnchanted());
                        player.getInventory().setItem(rank.ordinal(),stack);
                    }
                    Titles.add(player,"kills",1000); Titles.add(player,"biomes",20);
                    Titles.toggle(player,Titles.Title.HUNTER.ordinal());
                    Titles.toggle(player,Titles.Title.EXTERMINATOR.ordinal());
                    long held=RpgData.data(player).getCompound("titles").getLong("equipped");
                    require("exclusive_chain",held==Titles.Title.EXTERMINATOR.bit());
                    Titles.toggle(player,Titles.Title.ASCENDANT.ordinal());
                    require("locked",RpgData.data(player).getCompound("titles").getLong("equipped")==held);
                    player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,ClassEquipment.bind(new ItemStack(Items.DIAMOND_HELMET),RpgData.Role.WARRIOR));
                    player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,ClassEquipment.bind(new ItemStack(Items.DIAMOND_CHESTPLATE),RpgData.Role.WARRIOR));
                    player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,ClassEquipment.bind(new ItemStack(Items.DIAMOND_LEGGINGS),RpgData.Role.WARRIOR));
                    player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET,ClassEquipment.bind(new ItemStack(Items.DIAMOND_BOOTS),RpgData.Role.WARRIOR));
                    ready=true;
                } catch(Exception error) {
                    failed=true;
                    LogUtils.getLogger().error("TOE_D010_QA failure",error);
                }
            });
        }
        if(!ready)return;
        int now=++ticks;
        if(now==35) {
            mc.getToasts().clear();
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            WaypointNetwork.send(new WaypointNetwork.Request(WaypointNetwork.Operation.HERE,WaypointNetwork.NONE,"QA Waypoint",4,0,0));
        }
        if(now==66) {
            shot(mc,"d010-armor.png");
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_M));
        }
        if(now==94 && mc.screen instanceof WorldMapScreen map) {
            int left=(map.width-(int)(map.width*.67))/2-Math.round(map.width*.016f);
            int top=(map.height-(int)(map.height*.69))/2-4;
            boolean handled=map.mouseClicked(left+25,top+12,0);
            LogUtils.getLogger().info("TOE_D010_QA waypoint_tab {} {}",handled,mc.screen.getClass().getSimpleName());
        }
        if(now==105) shot(mc,"d010-waypoints.png");
        if(now==121) {
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        }
        if(now==137) openTitles(mc);
        if(now==149) shot(mc,"d010-titles.png");
        if(now==(WILDLIFE_QA?440:165)) {
            LogUtils.getLogger().info("TOE_D010_QA COMPLETE framebuffer={}x{}",mc.getWindow().getWidth(),mc.getWindow().getHeight());
            mc.stop();
        }
    }

    private static void checkProgression(net.minecraft.server.level.ServerPlayer player) {
        var mob=net.minecraft.world.entity.EntityType.ZOMBIE.create(player.serverLevel());
        var data=RpgData.data(player);
        mob.getPersistentData().putInt("TowerMobLevel",1);
        RpgEvents.death(new net.minecraftforge.event.entity.living.LivingDeathEvent(
                mob,player.damageSources().playerAttack(player)));
        require("wildlife_rpg_kill_xp",data.getInt("xp")==17);
        var drop=new net.minecraftforge.event.entity.living.LivingExperienceDropEvent(mob,player,5);
        RpgEvents.mobExperience(drop);
        require("wildlife_vanilla_orbs",drop.getDroppedExperience()==9);
        int points=data.getInt("points");
        RpgData.grantXp(player,RpgData.required(1)-data.getInt("xp"));
        require("wildlife_level_four_points",RpgData.level(data)==2 && data.getInt("points")==points+4);
    }

    private static void checkBalance(net.minecraft.server.level.ServerPlayer player) {
        var level=player.serverLevel();
        var zombie=net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
        zombie.getPersistentData().putInt("TowerMobLevel",60);
        zombie.setPos(player.getX(),player.getY(),player.getZ());
        zombie.setHealth(zombie.getMaxHealth()/2);
        float originalMax=zombie.getMaxHealth();
        var damage=net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE;
        double originalDamage=zombie.getAttributeValue(damage);
        require("balance_hostile_join",level.addFreshEntity(zombie));
        require("balance_legacy_health",Math.abs(zombie.getMaxHealth()/originalMax-1.30)<.001
                && Math.abs(zombie.getHealth()/zombie.getMaxHealth()-.5)<.001);
        require("balance_hostile_melee",Math.abs(zombie.getAttributeValue(damage)/originalDamage-1.20)<.001);
        var clone=net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
        var saved=zombie.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        zombie.discard();
        saved.remove("UUID");
        clone.load(saved);
        require("balance_hostile_reload",level.addFreshEntity(clone)
                && Math.abs(clone.getMaxHealth()/originalMax-1.30)<.001);
        clone.discard();
        var cow=net.minecraft.world.entity.EntityType.COW.create(level);
        cow.getPersistentData().putInt("TowerMobLevel",60);
        cow.setPos(player.getX(),player.getY(),player.getZ());
        float cowHealth=cow.getMaxHealth();
        require("balance_passive_unchanged",level.addFreshEntity(cow) && cow.getMaxHealth()==cowHealth);
        cow.discard();
    }
    private static void openTitles(Minecraft mc) {
        if(!(mc.screen instanceof com.towerofentropy.client.ui.ArcaneInventory inventory)) return;
        try {
            var type=inventory.getClass();
            var x=type.getDeclaredField("originX");
            var y=type.getDeclaredField("originY");
            var scale=type.getDeclaredField("viewScale");
            x.setAccessible(true);y.setAccessible(true);scale.setAccessible(true);
            boolean selected=inventory.mouseClicked(x.getFloat(inventory)+(inventory.getGuiLeft()+124)*scale.getFloat(inventory),
                    y.getFloat(inventory)+(inventory.getGuiTop()+15)*scale.getFloat(inventory),0);
            LogUtils.getLogger().info("TOE_D010_QA titles_screen {} {}",selected,mc.screen.getClass().getSimpleName());
        } catch(ReflectiveOperationException error) {
            LogUtils.getLogger().error("TOE_D010_QA titles screen",error);
        }
    }
    private static void shot(Minecraft mc,String name) {
        Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),ignored->{});
    }
    private static void require(String name,boolean success) {
        LogUtils.getLogger().info("TOE_D010_QA {} {}",name,success?"PASS":"FAIL");
        if(!success)throw new IllegalStateException(name);
    }
}
