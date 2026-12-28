package com.towerofentropy.client;

import com.towerofentropy.animation.ActionNetwork;
import com.towerofentropy.combat.EffectiveEquipment;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Consumes the remappable ATTACK mapping only in the implemented combat context. */
@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class CombatInput {
 private static boolean heldAttack;
 private static boolean aiming;
 private static boolean heldUse;
 private static boolean qBlocking;
 private static int chargeTicks;
 private static float zoom;
 private static long lastFrame;
 @SubscribeEvent(priority=EventPriority.HIGHEST)
 public static void weaponBlock(InputEvent.InteractionKeyMappingTriggered event) {
  var mc=Minecraft.getInstance();
  if(event.isUseItem() && (aiming || canAim(mc))) {
   event.setSwingHand(false);
   event.setCanceled(true);
   if(!heldUse && canAim(mc)) {
    heldUse=aiming=true;
    chargeTicks=0;
    ActionNetwork.bowCharge(0);
   }
   return;
  }
  if (event.isAttack() && event.getHand() == InteractionHand.MAIN_HAND && mc.player != null
          && com.towerofentropy.rpg.RpgBow.rangedWeapon(mc.player.getMainHandItem(), com.towerofentropy.client.ui.ClientRpg.role())) {
   event.setSwingHand(false);
   event.setCanceled(true);
   if (!heldAttack) {
    heldAttack = true;
    com.towerofentropy.client.camera.CameraAim.sendRangedAim();
    ActionNetwork.requestAttack(false);
    if (aiming) {
     aiming = false;
     chargeTicks = 0;
    }
   }
   return;
  }
  if(!event.isAttack()||mc.player==null||mc.hitResult==null||mc.hitResult.getType()!=HitResult.Type.BLOCK
          ||!EffectiveEquipment.blocksMining(mc.player))return;
  event.setSwingHand(false);
  event.setCanceled(true);
  if(mc.gameMode!=null&&mc.gameMode.isDestroying())mc.gameMode.stopDestroyBlock();
  if(event.getHand()==InteractionHand.MAIN_HAND&&mc.player.getMainHandItem().getItem() instanceof SwordItem
          &&canUseCombo(mc)) lightAttack(mc);
 }
 @SubscribeEvent public static void useItem(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
  if(!event.getLevel().isClientSide || !event.getEntity().isLocalPlayer()
          || EffectiveEquipment.canUse(event.getEntity(),event.getHand()))return;
  event.setCancellationResult(net.minecraft.world.InteractionResult.PASS);
  event.setCanceled(true);
 }
 @SubscribeEvent public static void useBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
  if(event.getLevel().isClientSide && event.getEntity().isLocalPlayer()
          && !EffectiveEquipment.canUse(event.getEntity(),event.getHand()))
   event.setUseItem(net.minecraftforge.eventbus.api.Event.Result.DENY);
 }
 @SubscribeEvent public static void interaction(InputEvent.InteractionKeyMappingTriggered e){
  var mc=Minecraft.getInstance();
  if(!canUseCombo(mc)||!ClientWeaponState.canUse(e.getHand()))return;
  if(!(mc.player.getMainHandItem().getItem() instanceof SwordItem))return;
  // Mining and contextual USE (including offhand/shields) retain vanilla semantics.
  if(e.getKeyMapping()!=mc.options.keyAttack||e.getHand()!=InteractionHand.MAIN_HAND)return;
  if(mc.hitResult!=null&&mc.hitResult.getType()==HitResult.Type.BLOCK){heldAttack=true;return;}
  e.setSwingHand(false);e.setCanceled(true);
  lightAttack(mc);
 }
 private static boolean canUseCombo(Minecraft mc){
  return mc.player!=null&&mc.level!=null&&mc.player.isAlive()&&!mc.player.isSpectator()
      &&mc.screen==null&&mc.getOverlay()==null&&ClientCombatState.available();
 }
 private static boolean canAim(Minecraft mc) {
  return mc.player!=null && mc.player.isAlive() && !mc.player.isSpectator()
      && !mc.player.isUsingItem() && !mc.player.isFallFlying() && mc.screen==null && mc.getOverlay()==null
      && ActionNetwork.ready(mc.getConnection()==null?null:mc.getConnection().getConnection())
      && ClientWeaponState.drawn() && !ClientRollMotion.busy()
      && mc.player.getMainHandItem().getItem() instanceof net.minecraft.world.item.BowItem
      && com.towerofentropy.client.ui.ClientRpg.role()==com.towerofentropy.rpg.RpgData.Role.ARCHER;
 }
 private static boolean canShieldBlock(Minecraft mc) {
  return mc.player!=null && mc.level!=null && mc.player.isAlive() && !mc.player.isSpectator()
      && mc.screen==null && mc.getOverlay()==null
      && ClientWeaponState.drawn() && !ClientRollMotion.busy()
      && mc.player.getOffhandItem().getItem() instanceof net.minecraft.world.item.ShieldItem
      && com.towerofentropy.client.ui.ClientRpg.role()==com.towerofentropy.rpg.RpgData.Role.WARRIOR;
 }
 @SubscribeEvent(priority=EventPriority.HIGHEST)
 public static void blockDropDuringCombat(InputEvent.Key event) {
  var mc=Minecraft.getInstance();
  if(event.getKey()==org.lwjgl.glfw.GLFW.GLFW_KEY_Q && canShieldBlock(mc)) {
   while(mc.options.keyDrop.consumeClick()) {}
  }
 }
 @SubscribeEvent(priority=EventPriority.LOWEST)
 public static void aimFov(net.minecraftforge.client.event.ViewportEvent.ComputeFov event) {
  if(!event.usedConfiguredFov()) return;
  long now=System.nanoTime();
  float blend=(float)(1-Math.exp(-Math.min(.1,Math.max(0,(now-lastFrame)*1e-9))*13));
  lastFrame=now;
  zoom+=((aiming?1:0)-zoom)*blend;
  event.setFOV(event.getFOV()*(1-.24*zoom));
 }
 public static float bowCharge() {
  return aiming ? Math.min(1,chargeTicks/(float)com.towerofentropy.rpg.RpgConfig.BOW_CHARGE_TICKS.get()) : -1;
 }
 private static void lightAttack(Minecraft mc){
  if(heldAttack)return;
  heldAttack=true;
  if(mc.player.onGround())ClientAttackMotion.pending();
  ActionNetwork.requestAttack(false);
 }
 @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
  if(e.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
  boolean qDown=mc.getWindow()!=null && com.mojang.blaze3d.platform.InputConstants.isKeyDown(
      mc.getWindow().getWindow(),org.lwjgl.glfw.GLFW.GLFW_KEY_Q);
  if(qDown && canShieldBlock(mc)) {
   while(mc.options.keyDrop.consumeClick()) {}
   if(!qBlocking) {
    qBlocking=true;
    if(!mc.player.isUsingItem() && mc.gameMode!=null)
     mc.gameMode.useItem(mc.player,InteractionHand.OFF_HAND);
   }
   mc.options.keyUse.setDown(true);
  } else if(qBlocking) {
   qBlocking=false;
   mc.options.keyUse.setDown(false);
   if(mc.gameMode!=null && mc.player!=null && mc.player.isUsingItem())
    mc.gameMode.releaseUsingItem(mc.player);
  }
  boolean useDown=mc.options.keyUse.isDown();
  if(aiming) {
   boolean valid=canAim(mc);
   if(!valid || !useDown) {
    aiming=false;
    if(mc.getConnection()!=null && ActionNetwork.ready(mc.getConnection().getConnection())) {
     if(valid) com.towerofentropy.client.camera.CameraAim.sendRangedAim();
     ActionNetwork.bowCharge(valid?1:2);
    }
   } else chargeTicks++;
  }
  if(!useDown) heldUse=false;
  if(mc.screen!=null||mc.getOverlay()!=null){heldAttack=true;}
  else{if(!mc.options.keyAttack.isDown())heldAttack=false;}
 }
}
