package com.towerofentropy.client;

import java.util.UUID;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.towerofentropy.client.lighting.EquippedLightSources;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.towerofentropy.animation.ToeCpmPlugin;
import dev.phe.polymesh.api.PolymeshApi;
import dev.phe.polymesh.animation.AnimationController;
import dev.phe.polymesh.client.GltfModelRenderer;
import dev.phe.polymesh.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Official R3 wrapper around Polymesh. Rendering never changes an entity. */
@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class PlayerRendererR3 {
    public static final boolean PREVIOUS=Boolean.getBoolean("toe.a2.previous");
    public static final ResourceLocation MODEL=new ResourceLocation("towerofentropy",PREVIOUS?"steve_r3":VisualContext.PREVIOUS?"steve_a2":"steve_a3_wall_prototypes");
    private static final ResourceLocation SLIM_MODEL=new ResourceLocation("towerofentropy","steve_a3_slim_wall_prototypes");
    public static boolean enabled=true;
    public static UUID selected;
    public static String forcedClip;
    public static float frozenTime=-1;
    public static long drawCalls,attachmentDraws,backpackDraws,localPosts,otherPre,otherCanceled,renderNanos,maxNanos;
    public static int errors,lastLight,lastVertices;
    public static float lastYaw;
    public static String fallbackReason="";
    public static long equipmentFallbackFrames;
    private static String notifiedReason="";
    private static RuntimeModel loaded;
    private static SkinRenderer renderer;
    private static boolean slimUnavailable;
    private static JsonObject poses;
    private static double lastClock=Double.NaN;
    private static String requested="";
    private static long combatStart=Long.MIN_VALUE;
    private static ResourceLocation skin;
    private static R3VisualPose visualPose;
    private static UpperBodyPose upperBody;
    private static Matrix4f[] displayed;
    private static double jogClock;
    private static double cyclePhase,playbackRate=1;
    private static final Matrix4f sampledAnchor=new Matrix4f();
    private static final Quaternionf wrist0 = new Quaternionf();
    private static final org.joml.Vector3f wristPivot = new org.joml.Vector3f();
    private static final java.util.Map<JsonObject, WristFrame> wristFrames = new java.util.IdentityHashMap<>();
    private record Wrist(float x, float y, float z, Quaternionf rotation) {}
    private record WristFrame(Wrist right, Wrist left) {}
    public static long pipelineNanos,poseNanos,armorNanos,armorDraws;
    public static long skinNanos;
    private static final boolean STUDIO_PROFILE = Boolean.getBoolean("toe.studio.qa");
    public static R3VisualPose visualPose(){return visualPose;}
    public static Matrix4f[] displayed(){return displayed;}
    private static final class SkinRenderer extends GltfModelRenderer {
        private R3Armor armor;
        private R3Armor3D armor3d;
        private PlayerRenderer armorParent;
        private net.minecraft.client.renderer.entity.layers.ElytraLayer<AbstractClientPlayer,
                net.minecraft.client.model.PlayerModel<AbstractClientPlayer>> wings;
        private PlayerRenderer wingsParent;
        private R3GlidePose glide;
        R3ActionPose actionPose;
        SkinRenderer(ResourceLocation model){super(model);}
        @Override protected ResourceLocation resolveTexture(RuntimeMaterial material){return skin;}
    }
    public static AnimationController controller(){return renderer==null?null:renderer.getAnimationController();}
    public static RuntimeModel model(){return loaded;}
    public static void select(boolean on){
        enabled=on;slimUnavailable=false;selected=Minecraft.getInstance().player==null?null:Minecraft.getInstance().player.getUUID();
        forcedClip=null;frozenTime=-1;requested="";lastClock=Double.NaN;
        if(visualPose!=null)visualPose.reset();
    }
    public static void pose(String name,float time){forcedClip=name;frozenTime=time;requested="";lastClock=Double.NaN;}
    private static String base(){if(!PREVIOUS)return VisualContext.PREVIOUS?HorizontalLocomotion.MOTION.clip():VisualContext.locomotion();return ToeCpmPlugin.client!=null&&ToeCpmPlugin.client.getAnimationPlaying("toe_jog")==1?"jog":"idle";}
    public static boolean laboratory(){return Boolean.getBoolean("toe.r1")||Boolean.getBoolean("toe.r2")||Boolean.getBoolean("toe.r3")||Boolean.getBoolean("toe.r31")||Boolean.getBoolean("toe.qa");}
    private static String desired(){
        if(forcedClip!=null)return forcedClip;
        if(!PREVIOUS&&!VisualContext.PREVIOUS&&Minecraft.getInstance().player.isDeadOrDying())return "death";
        if(ClientRollMotion.busy())return ClientRollMotion.visual()||(!R3VisualPose.LEGACY&&ClientRollMotion.pending())?"roll":base();
        if(!ClientCombatState.clip().isEmpty())return ClientCombatState.clip();
        if(ToeCpmPlugin.client!=null){if(ToeCpmPlugin.client.getAnimationPlaying("toe_roll")==1&&!ClientRollMotion.recentlyFinished())return "roll";if(ToeCpmPlugin.client.getAnimationPlaying("toe_sword")==1)return "sword";}
        var p=Minecraft.getInstance().player;
        if(!PREVIOUS&&!VisualContext.PREVIOUS){String context=VisualContext.selected();if(context!=null)return context;}
        return !PREVIOUS?base():p!=null&&Math.hypot(p.getX()-p.xo,p.getZ()-p.zo)>.025?"jog":base();
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void render(RenderPlayerEvent.Pre event){
        if(laboratory())return;
        var local=Minecraft.getInstance().player;
        if(local==null)return;
        selected=local.getUUID();
        if(!event.getEntity().getUUID().equals(selected)){++otherPre;return;}
        if(!enabled||!(event.getEntity() instanceof AbstractClientPlayer player)||(!player.isAlive()&&(PREVIOUS||VisualContext.PREVIOUS||!player.isDeadOrDying()))||player.isSpectator()||player.isInvisible())return;
        boolean slim=player.getModelName().equals("slim");
        if(slim&&slimUnavailable){com.towerofentropy.client.studio.StudioWorld.unavailable();fallbackReason="Slim render error: vanilla/CPM";return;}
        if(!player.getModelName().equals("default")&&(!slim||PREVIOUS||VisualContext.PREVIOUS)){com.towerofentropy.client.studio.StudioWorld.unavailable();fallbackReason="unsupported skin variant: vanilla/CPM";return;}
        fallbackReason=equipmentReason(player);
        if(!fallbackReason.isEmpty()){
            ++equipmentFallbackFrames;
            if(!fallbackReason.equals(notifiedReason)){player.displayClientMessage(net.minecraft.network.chat.Component.literal("Renderlab: CPM/vanilla preserva "+fallbackReason+"; equipamento ainda nao homologado."),true);notifiedReason=fallbackReason;}
            return;
        }
        notifiedReason="";
        if(PREVIOUS||VisualContext.PREVIOUS){if(player.getPose()!=net.minecraft.world.entity.Pose.STANDING||player.isPassenger()||player.isFallFlying()
            ||player.isInWaterOrBubble()||player.isInLava()||player.onClimbable()||player.getAbilities().flying
            ||player.isUsingItem()||player.swinging||player.hurtTime>0||(PREVIOUS&&player.isSprinting())||(forcedClip==null&&!player.onGround()&&!ClientRollMotion.visual()))return;}
        else if(!player.isDeadOrDying()&&!player.isFallFlying()&&forcedClip==null&&VisualContext.unsupported()){fallbackReason="vanilla context";return;}
        if(VisualContext.PREVIOUS&&!PREVIOUS&&forcedClip==null&&!ClientRollMotion.busy()&&ClientCombatState.clip().isEmpty()&&HorizontalLocomotion.MOTION.directionalFallback()){fallbackReason="directional clip pending: "+HorizontalLocomotion.MOTION.state();return;}
        var mc=Minecraft.getInstance();
        // The local first-person body is not replaced. Vanilla/CPM hands remain the fallback.
        if(player==mc.player&&mc.options.getCameraType().isFirstPerson())return;
        String wanted=player.isFallFlying() && forcedClip==null ? "idle" : desired();
        if(!PREVIOUS&&!VisualContext.PREVIOUS&&forcedClip==null&&!ClientRollMotion.busy()
                &&ClientCombatState.clip().isEmpty()&&!wanted.startsWith("sword")&&!wanted.equals("roll")&&!wanted.equals("heavy")
                &&VisualContext.vanillaSwing(wanted)){
            fallbackReason="vanilla swing";
            return;
        }
        boolean swordBlock=!PREVIOUS&&!VisualContext.PREVIOUS&&forcedClip==null
                &&wanted.equals(com.towerofentropy.combat.CombatMove.LIGHT_ATTACK_A.clip)
                &&!ClientRollMotion.busy()&&ClientCombatState.clip().isEmpty()&&ClientSwingPose.swordBlock(local);
        var resource=slim?SLIM_MODEL:MODEL;
        var model=PolymeshApi.loadModel(resource);
        if(model==null){com.towerofentropy.client.studio.StudioWorld.unavailable();fallbackReason="missing model "+resource+": vanilla/CPM";return;}
        var profiler=mc.getProfiler();
        profiler.push("toeR3");
        boolean profilingPose=false;
        try{
            if(loaded!=model){wristFrames.clear();loaded=model;renderer=new SkinRenderer(resource);requested="";upperBody=new UpperBodyPose(model);visualPose=R3VisualPose.LEGACY?null:new R3VisualPose(model,PREVIOUS?"visual-support.json":VisualContext.PREVIOUS?"a2-support.json":"a3-support.json");
                try(var in=mc.getResourceManager().open(new ResourceLocation("towerofentropy",PREVIOUS?"r3-poses.json":VisualContext.PREVIOUS?"a2-poses.json":"a3-poses.json"))){poses=JsonParser.parseReader(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();}
                if(!PREVIOUS&&!VisualContext.PREVIOUS){
                    try(var in=mc.getResourceManager().open(new ResourceLocation("towerofentropy","expansion-poses.json"))){
                        var additions=JsonParser.parseReader(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                        additions.entrySet().forEach(entry->poses.add(entry.getKey(),entry.getValue()));
                    }
                    for(String file:new String[]{"parkour-poses.json","wall-prototype-poses.json"}){
                        try(var in=mc.getResourceManager().open(new ResourceLocation("towerofentropy",file))){
                            var additions=JsonParser.parseReader(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                            additions.entrySet().forEach(entry->poses.add(entry.getKey(),entry.getValue()));
                        }
                    }
                }
            }
            long pipelineStart=System.nanoTime();
            profiler.push("toeR3Pose");profilingPose=true;
            var c=controller();boolean loop=HorizontalLocomotion.loop(wanted);
            if(!requested.equals(wanted)||(forcedClip==null&&!ClientCombatState.clip().isEmpty()&&combatStart!=ClientCombatState.started())){c.play("UAL_"+wanted,loop);if(R3VisualPose.LEGACY||!loop)c.setAnimationTime(0);requested=wanted;combatStart=ClientCombatState.started();}
            double now=player.level().getGameTime()+event.getPartialTick();
            if(!PREVIOUS&&Double.isFinite(lastClock)){
                double dt=Math.max(0,Math.min(.25,(now-lastClock)/20));
                String moving=VisualContext.PREVIOUS?HorizontalLocomotion.MOTION.clip():HorizontalLocomotion.gait();double target=HorizontalLocomotion.MOTION.state()==com.towerofentropy.animation.HorizontalMotion.State.IDLE?0:Math.max(.45,Math.min(1.5,HorizontalLocomotion.MOTION.speed()/HorizontalLocomotion.referenceSpeed(moving)));
                playbackRate+=(target-playbackRate)*(1-Math.exp(-dt/.10));
                double seconds=switch(moving){case "walk"->1.333333;case "sprint"->.666667;default->.933333;};cyclePhase=(cyclePhase+dt*playbackRate/seconds)%1;
            }
            if(!R3VisualPose.LEGACY&&Double.isFinite(lastClock)&&(wanted.equals("jog")||Math.hypot(player.getX()-player.xo,player.getZ()-player.zo)>.025))jogClock+=Math.max(0,Math.min(.25,(now-lastClock)/20));
            if(forcedClip==null&&ClientRollMotion.busy()&&ClientRollMotion.pending()&&!R3VisualPose.LEGACY)c.setAnimationTime(0);
            else if(forcedClip==null&&ClientRollMotion.visual())c.setAnimationTime(ClientRollMotion.visualTime(event.getPartialTick()));
            else if (forcedClip == null && !ClientCombatState.clip().isEmpty()) {
                String clip = ClientCombatState.clip();
                float elapsed = ClientCombatState.time(event.getPartialTick());
                if (clip.equals("bow_hold")) {
                    elapsed %= c.getCurrentAnimation().getDuration();
                } else if (clip.startsWith("bow_") || clip.equals("punch_cross")) {
                    elapsed = Math.min(1, elapsed * 20 / Math.max(1, ClientCombatState.durationTicks()))
                            * c.getCurrentAnimation().getDuration();
                } else {
                    elapsed = com.towerofentropy.combat.CombatMove.visualTime(clip, elapsed);
                }
                c.setAnimationTime(elapsed);
            }
            else if(swordBlock){
                if(!c.isPlaying())c.play("UAL_"+wanted,false);
                c.setAnimationTime(ClientSwingPose.time(local,c.getCurrentAnimation().getDuration(),event.getPartialTick()));
            }
            else if(frozenTime>=0)c.setAnimationTime(frozenTime);
            else if(Double.isFinite(lastClock)&&now>lastClock)c.tick((float)Math.min(.25,(now-lastClock)/20));
            if(!PREVIOUS&&forcedClip==null&&loop&&!wanted.equals("idle")){var info=poses.getAsJsonObject(wanted);double offset=info.has("phaseOffset")?info.get("phaseOffset").getAsDouble():0;c.setAnimationTime((float)(((cyclePhase+offset)%1)*c.getCurrentAnimation().getDuration()));}
            else if(!R3VisualPose.LEGACY&&forcedClip==null&&wanted.equals("jog"))c.setAnimationTime((float)(jogClock%c.getCurrentAnimation().getDuration()));
            if(!PREVIOUS&&!VisualContext.PREVIOUS&&forcedClip==null&&((VisualContext.own(wanted)&&!ClientRollMotion.busy()&&ClientCombatState.clip().isEmpty())||wanted.equals("death"))){if(!c.isPlaying())c.play("UAL_"+wanted,loop);c.setAnimationTime(VisualContext.time(wanted,c.getCurrentAnimation().getDuration(),event.getPartialTick()));}
            lastClock=now;
            if(frozenTime<0&&!loop&&!c.isPlaying()&&!swordBlock&&!VisualContext.own(wanted)){c.play("UAL_"+base(),true);forcedClip=null;}
            Matrix4f[] globals=c.computeGlobalTransforms(0);
            if((swordBlock&&ClientSwingPose.swordBlockLeft(local))||(forcedClip==null&&wanted.startsWith("punch_")&&ClientSwingPose.mirrored(local)))upperBody.mirrorUpperBody(globals);
            boolean bowAim=wanted.startsWith("bow_")&&!wanted.equals("bow_idle");
            if(!PREVIOUS&&!VisualContext.PREVIOUS&&bowAim)UpperBodyPose.aim(c,globals,player.getXRot());
            boolean airSword=forcedClip==null&&!player.onGround()&&!ClientCombatState.clip().isEmpty()&&wanted.equals(ClientCombatState.clip());
            boolean bowMoving=bowAim&&(!player.onGround()||player.isCrouching()||HorizontalLocomotion.MOTION.speed()>.025);
            if(!PREVIOUS&&!VisualContext.PREVIOUS&&(airSword||swordBlock||VisualContext.upper(wanted)&&!wanted.startsWith("bow_")||bowMoving)){String lower=player.isCrouching()?(HorizontalLocomotion.MOTION.speed()>.012?"crouch_move":"crouch_idle"):!player.onGround()?(airSword||bowAim?VisualContext.airbornePose():"jump_loop"):HorizontalLocomotion.gait();globals=upperBody.compose(globals,lower,(float)cyclePhase,0,event.getPartialTick());}
            Matrix4f anchorTransform=null;
            if(!R3VisualPose.LEGACY){anchorTransform=sampleAnchor(wanted,c.getAnimationTime());globals=visualPose.apply(globals,wanted,ClientCombatState.started(),c.getAnimationTime(),now/20,anchorTransform,player.onGround());anchorTransform=visualPose.anchor();}
            if (forcedClip==null && wanted.equals("punch_cross")
                    && player.getMainHandItem().is(com.towerofentropy.combat.ClassArsenal.GRIMOIRE.get())) {
                upperBody.holdGrimoire(globals);
            }
            boolean studioPose = false;
            if (!R3VisualPose.LEGACY && forcedClip == null) {
                var replacement = com.towerofentropy.client.studio.StudioWorld.pose(local, model, slim, wanted,
                        event.getPartialTick(), cyclePhase, globals);
                studioPose = replacement != globals;
                if (studioPose) anchorTransform = sampleAnchor("idle", 0);
                globals = replacement;
            }
            if (!PREVIOUS && !VisualContext.PREVIOUS && forcedClip==null && (R3ActionPose.climbing() || R3ActionPose.tooling())) {
                if (renderer.actionPose==null) renderer.actionPose=new R3ActionPose(model);
                renderer.actionPose.apply(globals,R3ActionPose.chopping()?HumanoidArm.RIGHT:player.getMainArm(),
                        event.getPartialTick(),upperBody);
            }
            if (player.isFallFlying()) {
                if (renderer.glide == null) renderer.glide = new R3GlidePose(model);
                globals = renderer.glide.transforms();
            }
            profiler.pop();profilingPose=false;
            displayed=globals;poseNanos+=System.nanoTime()-pipelineStart;
            skin=SoftSkinCache.resolve(player.getSkinTextureLocation());lastYaw=ClientRollMotion.visual()||(!R3VisualPose.LEGACY&&ClientRollMotion.pending())?ClientRollMotion.yaw():wanted.startsWith("bow_")?player.getYRot()-UpperBodyPose.facing(model,c,globals):Mth.rotLerp(event.getPartialTick(),player.yBodyRotO,player.yBodyRot);lastLight=event.getPackedLight();
            if(forcedClip==null&&ClientWallVisual.owns(wanted))lastYaw=ClientWallVisual.yaw();
            if(!VisualContext.PREVIOUS&&(wanted.equals("backward")||wanted.startsWith("strafe_")))lastYaw=player.getYRot();
            if(!PREVIOUS&&!VisualContext.PREVIOUS&&forcedClip==null&&(airSword||wanted.equals("idle")||wanted.equals("walk")||wanted.equals("jog")||wanted.equals("sprint")||wanted.startsWith("jump_")||wanted.startsWith("swim")))
                lastYaw=HorizontalLocomotion.travelYaw(event.getPartialTick(),lastYaw);
            if (player.isFallFlying()) lastYaw=player.getViewYRot(event.getPartialTick());
            if (forcedClip==null && R3ActionPose.tooling()) {
                lastYaw=ClientGathering.active()?ClientGathering.targetYaw():player.getViewYRot(event.getPartialTick());
            }
            boolean smoothBusy = ClientRollMotion.busy() || !ClientCombatState.clip().isEmpty() || player.isFallFlying() || R3ActionPose.tooling() || swordBlock;
            var smooth = SmoothPlayerAnim.sample(player, lastYaw, now / 20.0, smoothBusy);
            lastYaw = smooth.yaw();
            long start=System.nanoTime();var ps=event.getPoseStack();ps.pushPose();
            Matrix4f lightRoot = EquippedLightSources.needsAttachments(player) ? new Matrix4f(ps.last().pose()).invert() : null;
            try{
                // glTF is Y-up. Reflect X to preserve the original Minecraft model handedness.
                ps.mulPose(Axis.YP.rotationDegrees(180-lastYaw));ps.scale(-.9375f,.9375f,.9375f);
                if (smooth.breathY() != 0f || smooth.leanPitchDeg() != 0f) {
                    ps.translate(0, smooth.breathY(), 0);
                    ps.mulPose(Axis.XP.rotationDegrees(smooth.leanPitchDeg()));
                }
                if (player.isFallFlying()) {
                    ps.translate(0,.95,0);
                    ps.mulPose(Axis.XP.rotationDegrees(-90-player.getViewXRot(event.getPartialTick())));
                    ps.translate(0,-.95,0);
                }
                if(wanted.startsWith("swim"))ps.translate(0,-.40,0);
                ps.last().pose().normal(ps.last().normal()); // exact inverse transpose for the handedness reflection
                if (lightRoot != null) {
                    var torso = new Matrix4f(ps.last().pose()).mul(globals[c.getNodeIndex("1")]);
                    EquippedLightSources.captureBody(player, lightRoot, torso);
                }
                long skinStart = STUDIO_PROFILE ? System.nanoTime() : 0;
                int hitOverlay=player.hurtTime>=8
                        ? OverlayTexture.pack(0,OverlayTexture.v(true)) : OverlayTexture.NO_OVERLAY;
                renderer.renderModel(model,globals,ps.last(),event.getMultiBufferSource(),event.getPackedLight(),hitOverlay,0xffffffff);
                if (STUDIO_PROFILE) skinNanos += System.nanoTime() - skinStart;
                if (hasArmor(player)) {
                    long armorStarted = System.nanoTime();
                    if (renderer.armorParent != event.getRenderer()) {
                        renderer.armor = new R3Armor(model, event.getRenderer(), slim);
                        renderer.armor3d = new R3Armor3D(model);
                        renderer.armorParent = event.getRenderer();
                    }
                    renderer.armor.render(player, globals, ps, event.getMultiBufferSource(), event.getPackedLight());
                    renderer.armor3d.render(player, globals, ps, event.getMultiBufferSource(), event.getPackedLight(), hitOverlay);
                    armorNanos += System.nanoTime() - armorStarted;
                    armorDraws++;
                }
                if(!PREVIOUS && !VisualContext.PREVIOUS && forcedClip==null) {
                    R3BeltLantern.render(event,globals[c.getNodeIndex("pelvis")]);
                    coinPouch(player,ps,event,globals[c.getNodeIndex("pelvis")]);
                    quiver(player,ps,event,globals[c.getNodeIndex("1")]);
                    mageScroll(player,ps,event,globals[c.getNodeIndex("1")]);
                }
                if (player.isFallFlying()) {
                    if (renderer.wingsParent != event.getRenderer()) {
                        renderer.wings = new net.minecraft.client.renderer.entity.layers.ElytraLayer<>(
                                event.getRenderer(), mc.getEntityModels());
                        renderer.wingsParent = event.getRenderer();
                    }
                    ps.pushPose();
                    try {
                        ps.scale(1,-1,1);
                        ps.translate(0,-1.501,0);
                        renderer.wings.render(ps,event.getMultiBufferSource(),event.getPackedLight(),player,
                                0,0,event.getPartialTick(),player.tickCount+event.getPartialTick(),0,0);
                    } finally {
                        ps.popPose();
                    }
                }
                String clip=c.getAnimationName();
                var bowHand=!studioPose&&!PREVIOUS&&!VisualContext.PREVIOUS ? BowVisual.hand(player) : null;
                boolean aiming=clip.startsWith("UAL_bow_")&&!clip.equals("UAL_bow_idle");
                var actionHand=clip.equals("UAL_consume")&&player.isUsingItem()?player.getUsedItemHand():InteractionHand.MAIN_HAND;
                boolean dedicatedLeft=!studioPose&&(clip.equals("UAL_consume")||clip.equals("UAL_torch"));
                var storedWeapon = com.towerofentropy.combat.EffectiveEquipment.selected(player);
                if (!player.isFallFlying() && !storedWeapon.isEmpty() && !ClientWeaponState.canUse(InteractionHand.MAIN_HAND)) {
                    sheathed(player,storedWeapon,ps,event,c,globals);
                }
                for(var hand:InteractionHand.values()){
                    var stack=hand==InteractionHand.MAIN_HAND ? player.getMainHandItem() : player.getOffhandItem();
                    if (hand==InteractionHand.MAIN_HAND && R3ActionPose.tooling()) {
                        if(!R3ActionPose.hoe().isEmpty()) stack=R3ActionPose.hoe();
                        else if(!R3ActionPose.shownTool().isEmpty()) stack=R3ActionPose.shownTool();
                    }
                    if(stack.isEmpty())continue;
                    if (stack.is(com.towerofentropy.combat.ClassArsenal.QUIVER.get())
                            || stack.is(com.towerofentropy.combat.ClassArsenal.MAGE_SCROLL.get())) continue; // Render back-only off-hand items only on back.
                    if (BowVisual.obstructed(player, hand, stack, bowHand)) continue;
                    boolean bow=hand==bowHand&&stack.getItem() instanceof net.minecraft.world.item.BowItem;
                    boolean grimoire=hand==InteractionHand.MAIN_HAND && stack.is(com.towerofentropy.combat.ClassArsenal.GRIMOIRE.get());
                    // Hide common hotbar items while walking/exploring; show only during active use, tooling, or combat.
                    if (hand == InteractionHand.MAIN_HAND && !ClientWeaponState.drawn() && !R3ActionPose.tooling()
                            && !player.isUsingItem() && !bow && !grimoire) continue;
                    if(hand==InteractionHand.OFF_HAND && player.getMainHandItem().is(com.towerofentropy.combat.ClassArsenal.GRIMOIRE.get())) continue;
                    boolean left=grimoire||bow||bowHand==null&&(R3ActionPose.chopping()?hand==InteractionHand.OFF_HAND
                        :dedicatedLeft?hand==actionHand
                        :(hand==InteractionHand.MAIN_HAND)==(player.getMainArm()==HumanoidArm.LEFT));
                    attachment(player,stack,left,bow,aiming,dedicatedLeft,ps,event,c,globals,anchorTransform,hand,lightRoot,studioPose);
                }
            }finally{ps.popPose();}
            long elapsed=System.nanoTime()-start;renderNanos+=elapsed;maxNanos=Math.max(maxNanos,elapsed);++drawCalls;
            pipelineNanos+=System.nanoTime()-pipelineStart;
            // Cancel only after a complete successful draw; suppresses vanilla and CPM layers/items once.
            event.setCanceled(true);
        }catch(Exception ex){com.towerofentropy.client.studio.StudioWorld.unavailable();++errors;if(slim)slimUnavailable=true;else enabled=false;LogUtils.getLogger().error("TOE_R3 RENDER_DISABLED_FALLBACK",ex);}
        finally{if(profilingPose)profiler.pop();profiler.pop();}
    }
    private static JsonObject anchor(String clip,float time){
        var info=poses.getAsJsonObject(clip);if(info==null)info=poses.getAsJsonObject("idle");
        var frames=info.getAsJsonArray("frames");float duration=info.get("duration").getAsFloat()/1000;
        boolean loop=HorizontalLocomotion.loop(clip);float phase=loop?time%duration:Math.min(time,duration);
        int i=Math.min(frames.size()-1,(int)(phase/duration*(loop?frames.size():frames.size()-1)));
        for(var value:frames.get(i).getAsJsonObject().getAsJsonArray("components")){var a=value.getAsJsonObject();if(a.get("storeID").getAsInt()==303)return a;}
        throw new IllegalStateException("Original wrist anchor missing");
    }
    private static Matrix4f sampleAnchor(String clip,float time){
        return sampleAnchor(clip,time,303);
    }
    private static Matrix4f sampleAnchor(String clip, float time, int id) {
        var info = poses.getAsJsonObject(clip);
        if (info == null) info = poses.getAsJsonObject("idle");
        var frames = info.getAsJsonArray("frames");
        float duration = info.get("duration").getAsFloat() / 1000;
        boolean loop = HorizontalLocomotion.loop(clip);
        float phase = loop ? time % duration : Math.min(time, duration);
        float index = phase / duration * (loop ? frames.size() : frames.size() - 1);
        int i = Math.min(frames.size() - 1, (int) index);
        int j = loop ? (i + 1) % frames.size() : Math.min(frames.size() - 1, i + 1);
        float t = index - i;
        var first = wristFrames.computeIfAbsent(frames.get(i).getAsJsonObject(), PlayerRendererR3::readWrists);
        var second = wristFrames.computeIfAbsent(frames.get(j).getAsJsonObject(), PlayerRendererR3::readWrists);
        boolean left = id == 302;
        var a = left ? first.left() : first.right();
        var b = left ? second.left() : second.right();
        if (a == null || b == null) throw new IllegalStateException("Original wrist anchor missing: " + id);
        wrist0.set(a.rotation()).slerp(b.rotation(), t).normalize();
        if (left) {
            wrist0.transform(wristPivot.set(1/16f, 10/16f, -2/16f));
            return sampledAnchor.translation(1/16f - wristPivot.x, 6/16f - wristPivot.y, -2/16f - wristPivot.z).rotate(wrist0);
        }
        return sampledAnchor.translation(Mth.lerp(t, a.x(), b.x()) / 16,
                Mth.lerp(t, a.y(), b.y()) / 16, Mth.lerp(t, a.z(), b.z()) / 16).rotate(wrist0);
    }

    private static WristFrame readWrists(JsonObject frame) {
        Wrist right = null, left = null;
        for (var entry : frame.getAsJsonArray("components")) {
            var component = entry.getAsJsonObject();
            int id = component.get("storeID").getAsInt();
            if (id != 302 && id != 303) continue;
            var position = component.getAsJsonObject("pos");
            var rotation = component.getAsJsonObject("rotation");
            var wrist = new Wrist(position.get("x").getAsFloat(), position.get("y").getAsFloat(),
                    position.get("z").getAsFloat(), new Quaternionf().rotationZYX(
                            rad(rotation, "z"), rad(rotation, "y"), rad(rotation, "x")));
            if (id == 302) left = wrist;
            else right = wrist;
        }
        return new WristFrame(right, left);
    }

    private static void sheathed(AbstractClientPlayer player,ItemStack stack,PoseStack pose,
            RenderPlayerEvent.Pre event,AnimationController controller,Matrix4f[] globals){
        pose.pushPose();
        try{
            boolean grimoire = stack.is(com.towerofentropy.combat.ClassArsenal.GRIMOIRE.get());
            boolean hasChest = !player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty();
            Matrix4f back;
            if (grimoire) {
                float clearance = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).isEmpty() ? .18f : .22f;
                if (hasChest) clearance += .025f;
                back = new Matrix4f(globals[controller.getNodeIndex("pelvis")]).translate(0, .04f, clearance)
                        .rotateZ((float) Math.toRadians(25));
            } else {
                // Parent stowed weapons to upper torso ("1", +Y down, -Z back) like quiver/mageScroll:
                // iron_sword_3d_proto display.fixed tilts 45° (mirrored to -45° by scale -X); +15° gives a crisp ~30° diagonal.
                float backOffset = hasChest ? 5.1f / 16f : 3.7f / 16f;
                back = new Matrix4f(globals[controller.getNodeIndex("1")])
                        .translate(0.02f, 0.34f, -backOffset)
                        .rotateZ((float) Math.toRadians(15));
            }
            float hand = ClientWeaponState.handProgress(player,event.getPartialTick());
            if (hand>0) {
                int wrist=controller.getNodeIndex(player.getMainArm()==HumanoidArm.LEFT ? "102" : "103");
                Matrix4f end=new Matrix4f(globals[wrist]).translate(0,.32f,.08f);
                var position=back.getTranslation(new org.joml.Vector3f()).lerp(end.getTranslation(new org.joml.Vector3f()),hand);
                var rotation=back.getNormalizedRotation(new Quaternionf()).slerp(end.getNormalizedRotation(new Quaternionf()),hand);
                back.translationRotate(position,rotation);
            }
            pose.mulPoseMatrix(back);
            if (grimoire) {
                // Flip 180° around Y so the front cover/rune (-Z in Blockbench) faces outward from the player's back.
                pose.mulPose(Axis.YP.rotationDegrees(180));
                var closed = Minecraft.getInstance().getModelManager().getModel(
                        new ResourceLocation("towerofentropy", "item/grimoire_closed_3d_proto"));
                Minecraft.getInstance().getItemRenderer().render(stack, ItemDisplayContext.FIXED, false,
                        pose, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, closed);
            } else {
                // Restore positive determinant (+1) under R3 mirrored root so stowed weapon quads never backface-cull.
                pose.scale(-.83f,.83f,.83f);
                pose.last().pose().normal(pose.last().normal());
                Minecraft.getInstance().getItemRenderer().renderStatic(player,stack,ItemDisplayContext.FIXED,false,
                        pose,event.getMultiBufferSource(),player.level(),event.getPackedLight(),OverlayTexture.NO_OVERLAY,player.getId());
            }
            ++attachmentDraws;
        }finally{pose.popPose();}
    }

    private static void coinPouch(AbstractClientPlayer player,PoseStack pose,RenderPlayerEvent event,Matrix4f pelvis) {
        ItemStack pouch = player.getInventory().getItem(com.towerofentropy.inventory.BackpackSlot.INDEX);
        if (!com.towerofentropy.inventory.BackpackSlot.functional(pouch)) return;
        pose.pushPose();
        try {
            pose.mulPoseMatrix(pelvis);
            pose.scale(-1, 1, 1); // Match backpack(): R3 root mirrors X, so restore vanilla quad winding (fixes backface culling).
            pose.translate(-0.35f, -0.02f, 0.0f); // Clear the 0.25 torso half-width so the pouch never clips inside the hip.
            pose.last().pose().normal(pose.last().normal());
            var model = Minecraft.getInstance().getModelManager().getModel(
                    new ResourceLocation("towerofentropy", "item/coin_pouch_3d_proto"));
            Minecraft.getInstance().getItemRenderer().render(pouch, ItemDisplayContext.FIXED, false,
                    pose, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, model);
        } finally { pose.popPose(); }
    }

    private static void quiver(AbstractClientPlayer player,PoseStack pose,RenderPlayerEvent event,Matrix4f torso) {
        if (com.towerofentropy.client.ui.ClientRpg.role() != com.towerofentropy.rpg.RpgData.Role.ARCHER) return;
        ItemStack stack = player.getOffhandItem();
        if (!stack.is(com.towerofentropy.combat.ClassArsenal.QUIVER.get())) return;
        pose.pushPose();
        try {
            double backOffset = 4.2 / 16.0;
            if (!player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()) backOffset += 1.0 / 16.0;
            pose.mulPoseMatrix(torso);
            pose.scale(-1, 1, 1); // Restore vanilla quad winding under R3 mirrored root (prevents backface culling).
            pose.translate(-0.08, 0.34, -backOffset);
            pose.mulPose(Axis.ZP.rotationDegrees(180)); // Torso +Y points down in R3: flip 180° around Z so arrows point up.
            pose.mulPose(Axis.YP.rotationDegrees(180)); // Face buckles/straps outward from the player's back.
            pose.mulPose(Axis.ZP.rotationDegrees(-25)); // Natural diagonal tilt across the back.
            pose.scale(1.30f, 1.30f, 1.30f); // +30% scale for clear 3rd-person readability.
            pose.last().pose().normal(pose.last().normal());
            var model = Minecraft.getInstance().getModelManager().getModel(
                    new ResourceLocation("towerofentropy", "item/quiver_3d_proto"));
            Minecraft.getInstance().getItemRenderer().render(stack, ItemDisplayContext.FIXED, false,
                    pose, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, model);
        } finally { pose.popPose(); }
    }

    private static void mageScroll(AbstractClientPlayer player,PoseStack pose,RenderPlayerEvent event,Matrix4f torso) {
        if (com.towerofentropy.client.ui.ClientRpg.role() != com.towerofentropy.rpg.RpgData.Role.MAGE) return;
        ItemStack stack = player.getOffhandItem();
        if (!stack.is(com.towerofentropy.combat.ClassArsenal.MAGE_SCROLL.get())) return;
        pose.pushPose();
        try {
            double backOffset = 5.7 / 16.0;
            if (!player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()) backOffset += 1.0 / 16.0;
            pose.mulPoseMatrix(torso);
            pose.scale(-1, 1, 1); // Restore vanilla quad winding under R3 mirrored root (prevents backface culling).
            pose.translate(0.0, 0.36, -backOffset);
            pose.mulPose(Axis.ZP.rotationDegrees(180)); // Torso +Y points down in R3: flip 180° around Z.
            pose.mulPose(Axis.YP.rotationDegrees(180)); // Face arcane seal and front straps outward from the player's back.
            pose.mulPose(Axis.ZP.rotationDegrees(32)); // Diagonal tilt across the back without clipping torso or head.
            pose.scale(1.65f, 1.65f, 1.65f); // Imposing Ryze-style presence on the Mage's back.
            pose.last().pose().normal(pose.last().normal());
            var model = Minecraft.getInstance().getModelManager().getModel(
                    new ResourceLocation("towerofentropy", "item/mage_scroll_3d_proto"));
            Minecraft.getInstance().getItemRenderer().render(stack, ItemDisplayContext.FIXED, false,
                    pose, event.getMultiBufferSource(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, model);
        } finally { pose.popPose(); }
    }

    @SubscribeEvent
    public static void hideQuiverInFirstPerson(net.minecraftforge.client.event.RenderHandEvent event) {
        if (event.getItemStack().is(com.towerofentropy.combat.ClassArsenal.QUIVER.get())
                || event.getItemStack().is(com.towerofentropy.combat.ClassArsenal.MAGE_SCROLL.get())) {
            event.setCanceled(true);
        }
    }

    private static void attachment(AbstractClientPlayer player,ItemStack stack,boolean leftItem,boolean bow,boolean aiming,boolean dedicatedLeft,PoseStack ps,RenderPlayerEvent.Pre e,AnimationController c,Matrix4f[] globals,Matrix4f blendedAnchor,InteractionHand logicalHand,Matrix4f lightRoot,boolean studioPose){
        String hand=leftItem?"102":"103";
        Matrix4f forearm=R3VisualPose.LEGACY?c.getNodeGlobalTransform(hand,0):globals[c.getNodeIndex(hand)];if(forearm==null)return;
        if(leftItem&&!bow)blendedAnchor=sampleAnchor(studioPose?"idle":c.getAnimationName().replace("UAL_",""),studioPose?0:c.getAnimationTime(),302);
        ps.pushPose();try{
            if(bow && aiming){
                // Use the model's Blockbench third-person display directly; only align yaw/pitch while aiming.
                var grip=new org.joml.Vector3f((player.getModelName().equals("slim")?.5f:1f)/16f,6/16f,2/16f);
                forearm.transformPosition(grip);ps.translate(grip.x,grip.y,grip.z);
                var rotation=forearm.getNormalizedRotation(new Quaternionf());
                var aim=Axis.YP.rotationDegrees(player.getYRot()-lastYaw)
                        .mul(Axis.XP.rotationDegrees(-player.getXRot()));
                rotation.slerp(aim,VisualContext.bowAimWeight(player,e.getPartialTick()));
                ps.mulPose(rotation);
                Minecraft.getInstance().getItemRenderer().renderStatic(player,stack,
                        leftItem?ItemDisplayContext.THIRD_PERSON_LEFT_HAND:ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                        leftItem,ps,e.getMultiBufferSource(),player.level(),e.getPackedLight(),OverlayTexture.NO_OVERLAY,player.getId());
                ++attachmentDraws;return;
            }
            ps.mulPoseMatrix(forearm);
            if(player.getModelName().equals("slim"))ps.translate((leftItem?-.5f:.5f)/16f,0,0);
            ps.scale(1,1,-1); // glTF bone axes -> original CPM forearm axes
            boolean chopping=logicalHand==InteractionHand.MAIN_HAND && R3ActionPose.chopping()
                    && stack.getItem() instanceof net.minecraft.world.item.AxeItem;
            boolean grimoire=stack.is(com.towerofentropy.combat.ClassArsenal.GRIMOIRE.get());
            if(chopping || bow || grimoire) {
                // Fixed wrist socket in CPM forearm space: moves strictly with the forearm, zero extra idle sway.
                ps.mulPoseMatrix(sampleAnchor("idle",0));
            } else if(blendedAnchor!=null)ps.mulPoseMatrix(blendedAnchor);
            else{String name=studioPose?"idle":c.getAnimationName().replace("UAL_","");var a=anchor(name,studioPose?0:c.getAnimationTime());var p=a.getAsJsonObject("pos");var r=a.getAsJsonObject("rotation");ps.translate(p.get("x").getAsFloat()/16,p.get("y").getAsFloat()/16,p.get("z").getAsFloat()/16);var q=new Quaternionf().rotationZYX(rad(r,"z"),rad(r,"y"),rad(r,"x"));ps.mulPose(q);}
            ps.mulPose(Axis.XP.rotationDegrees(-90));
            ps.mulPose(Axis.YP.rotationDegrees(180));
            boolean sword = stack.getItem() instanceof net.minecraft.world.item.SwordItem
                    && com.towerofentropy.combat.ClassArsenal.profile(stack) == null;
            boolean shield = stack.getItem() instanceof net.minecraft.world.item.ShieldItem;
            if (shield) {
                boolean hasChest = !player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty();
                // Offset outward from the left forearm so the buckler hugs the outside of the vambrace cleanly.
                double shieldOut = hasChest ? 0.16 : 0.12;
                ps.translate((leftItem && !dedicatedLeft ? -1 : 1) * shieldOut, 0.08, -0.44);
            } else {
                ps.translate((leftItem&&!dedicatedLeft?-1:1)*(sword ? .043 : .0625),
                        sword ? .065 : .125, sword ? -.675 : -.625);
            }
            EquippedLightSources.captureHand(player, logicalHand, logicalHand == InteractionHand.MAIN_HAND
                    ? player.getMainArm() : player.getMainArm().getOpposite(), lightRoot, ps.last().pose());
            ps.last().pose().normal(ps.last().normal()); // mulPoseMatrix does not update normals in MC 1.20.1
            Minecraft.getInstance().getItemRenderer().renderStatic(player,stack,leftItem?ItemDisplayContext.THIRD_PERSON_LEFT_HAND:ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,leftItem,ps,e.getMultiBufferSource(),player.level(),e.getPackedLight(),OverlayTexture.NO_OVERLAY,player.getId());
            ++attachmentDraws;
        }finally{ps.popPose();}
    }
    private static float rad(JsonObject r,String k){return (float)Math.toRadians(r.get(k).getAsFloat());}
    private static boolean hasArmor(AbstractClientPlayer player) {
        for (var item : player.getArmorSlots()) if (!item.isEmpty()) return true;
        return false;
    }

    public static String equipmentReason(AbstractClientPlayer p){
        for(var part:new net.minecraft.world.entity.player.PlayerModelPart[]{net.minecraft.world.entity.player.PlayerModelPart.HAT,net.minecraft.world.entity.player.PlayerModelPart.JACKET,net.minecraft.world.entity.player.PlayerModelPart.LEFT_SLEEVE,net.minecraft.world.entity.player.PlayerModelPart.RIGHT_SLEEVE,net.minecraft.world.entity.player.PlayerModelPart.LEFT_PANTS_LEG,net.minecraft.world.entity.player.PlayerModelPart.RIGHT_PANTS_LEG})if(!p.isModelPartShown(part))return "camadas da skin";
        if((PREVIOUS||VisualContext.PREVIOUS)&&p.getMainArm()!=HumanoidArm.RIGHT)return "mao esquerda";
        for (var item : p.getArmorSlots()) if (!item.isEmpty() && (PREVIOUS || VisualContext.PREVIOUS || !R3Armor.supports(item))) return "armadura";
        if((PREVIOUS||VisualContext.PREVIOUS)&&!p.getOffhandItem().isEmpty())return "offhand";
        if(p.getCloakTextureLocation()!=null&&p.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.CAPE))return "capa";
        return "";
    }
    @SubscribeEvent public static void post(RenderPlayerEvent.Post event) {
        var mc=Minecraft.getInstance();
        if(event.getEntity()!=mc.player || !(event.getEntity() instanceof AbstractClientPlayer player)) return;
        ++localPosts;
        if(!mc.options.getCameraType().isFirstPerson() && !PREVIOUS && !VisualContext.PREVIOUS
                && !player.isInvisible() && !player.isSpectator()) R3BeltLantern.vanillaFallback(event);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true) public static void observe(RenderPlayerEvent.Pre event){if(!event.getEntity().getUUID().equals(selected)&&event.isCanceled())++otherCanceled;}
    @SubscribeEvent public static void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e){enabled=true;slimUnavailable=false;selected=null;loaded=null;renderer=null;upperBody=null;VisualContext.reset();ClientSwingPose.reset();visualPose=null;displayed=null;jogClock=0;cyclePhase=0;playbackRate=1;HorizontalLocomotion.MOTION.reset();forcedClip=null;frozenTime=-1;lastClock=Double.NaN;requested="";}
}
