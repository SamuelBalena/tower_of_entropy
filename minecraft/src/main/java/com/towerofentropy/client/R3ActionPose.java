package com.towerofentropy.client;

import com.towerofentropy.combat.ActiveTools;
import com.towerofentropy.inventory.QuickSlots;
import dev.phe.polymesh.model.RuntimeModel;
import dev.phe.polymesh.animation.AnimationController;
import com.towerofentropy.combat.CombatMove;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid="towerofentropy",value=Dist.CLIENT)
public final class R3ActionPose {
    private enum Action { NONE, CLIMB, PICK, CHOP, DIG }
    private static Action action=Action.NONE;
    private static float phase, rate, strength, previousStrength;
    private static int hoeTicks;
    private static int toolTicks, targetGap;
    private static ItemStack hoe=ItemStack.EMPTY;
    private static ItemStack shownTool=ItemStack.EMPTY;
    private static Object owner;
    private final RuntimeModel model;
    private final AnimationController toolAnimation;
    private String toolClip="";
    private final Matrix4f turn=new Matrix4f();
    private final Vector3f pivot=new Vector3f();

    R3ActionPose(RuntimeModel model) {
        this.model=model;
        toolAnimation=new AnimationController(model);
    }

    static void prepare(ItemStack stack) {
        var item=stack.getItem();
        var next=item instanceof PickaxeItem?Action.PICK:item instanceof AxeItem?Action.CHOP:
                item instanceof ShovelItem||item instanceof HoeItem?Action.DIG:Action.NONE;
        if(next==Action.NONE) return;
        if(action!=next) {
            action=next;
            phase=0;
            toolTicks=0;
            strength=previousStrength=0;
        }
        targetGap=0;
        shownTool=stack;
    }

    static void beginCycle(ItemStack stack) {
        prepare(stack);
        toolTicks=0;
        phase=0;
    }

    @SubscribeEvent
    public static void till(PlayerInteractEvent.RightClickBlock event) {
        var mc=Minecraft.getInstance();
        if (event.getEntity()!=mc.player || event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND
                || mc.player.isShiftKeyDown() || !mc.player.getInventory().getSelected().isEmpty()
                || ClientWeaponState.drawn() || !event.getLevel().getBlockState(event.getPos().above()).isAir()) return;
        var equipped=mc.player.getInventory().getItem(QuickSlots.HOE);
        var context=new net.minecraft.world.item.context.UseOnContext(mc.player,event.getHand(),event.getHitVec()) {
            @Override public ItemStack getItemInHand() { return equipped; }
        };
        if (equipped.getItem() instanceof HoeItem && event.getLevel().getBlockState(event.getPos())
                .getToolModifiedState(context,net.minecraftforge.common.ToolActions.HOE_TILL,true)!=null) {
            hoe=equipped;
            hoeTicks=15;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if (owner!=p) { reset(); owner=p; }
        if (p==null) return;
        var next=Action.NONE;
        float targetRate=0;
        boolean incompatible=mc.screen!=null || !p.isAlive() || p.isPassenger() || p.isFallFlying()
                || p.isInWaterOrBubble() || p.isInLava() || ClientWallVisual.ownsJump()
                || ClientRollMotion.busy() || !ClientCombatState.clip().isEmpty();
        if (!incompatible && p.onClimbable()) {
            next=Action.CLIMB;
            double vertical=p.getY()-p.yo;
            if (Math.abs(vertical)>.018) targetRate=(float)Mth.clamp(vertical*1.2,-.12,.12);
        } else if (!incompatible && !ClientWeaponState.drawn()) {
            if (mc.options.keyAttack.isDown() || ClientGathering.active()) {
                var tool=ClientGathering.active()?ClientGathering.stack():ActiveTools.current(p);
                if(!tool.isEmpty()) { prepare(tool); next=action; }
                else if(tooling() && !shownTool.isEmpty() && ++targetGap<=3
                        && !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                        && hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK
                        && !p.level().getBlockState(hit.getBlockPos()).isAir())) next=action;
            }
            if (next==Action.NONE && hoeTicks>0) next=Action.DIG;
            targetRate=next==Action.PICK ? .034f : next==Action.CHOP ? .052f : .060f;
        }
        if (incompatible) { reset(); owner=p; return; }
        if (hoeTicks>0 && --hoeTicks==0) hoe=ItemStack.EMPTY;
        if (next!=Action.NONE && next!=action) { action=next; phase=0; rate=0; toolTicks=0; }
        previousStrength=strength;
        strength=Mth.clamp(strength+(next==Action.NONE ? -.25f : .25f),0,1);
        rate=Mth.lerp(.4f,rate,targetRate);
        phase=(phase+rate)%1;
        if(tooling()) toolTicks++;
        if (strength==0) { action=Action.NONE; shownTool=ItemStack.EMPTY; }
    }

    static boolean climbing() { return action==Action.CLIMB; }
    static boolean tooling() { return action!=Action.NONE && action!=Action.CLIMB && !ClientWeaponState.drawn(); }
    static boolean chopping() { return action==Action.CHOP && tooling(); }
    static ItemStack hoe() { return tooling() ? hoe : ItemStack.EMPTY; }
    static ItemStack shownTool() { return tooling()?shownTool:ItemStack.EMPTY; }

    void apply(Matrix4f[] pose, HumanoidArm arm, float partial, UpperBodyPose upper) {
        float blend=Mth.lerp(partial,previousStrength,strength);
        if (blend==0 || action==Action.NONE) return;
        float rhythm=(phase+rate*partial)*Mth.TWO_PI;
        if (action==Action.CLIMB) {
            float sway=Mth.sin(rhythm)*.40f*Math.min(1,Math.abs(rate)*17);
            rotate(pose,"2",-1.65f+sway,0,.10f,blend);
            rotate(pose,"3",-1.65f-sway,0,-.10f,blend);
            rotate(pose,"4",-.30f-sway,0,0,blend);
            rotate(pose,"5",-.30f+sway,0,0,blend);
            return;
        }
        if (ClientGathering.active() || action==Action.PICK || action==Action.CHOP) {
            swing(pose,arm,partial,blend,upper);
            return;
        }
        dig(pose,arm,partial,blend);
    }

    private void swing(Matrix4f[] pose, HumanoidArm arm, float partial, float blend, UpperBodyPose upper) {
        var move=ClientGathering.active() || action==Action.PICK ? CombatMove.HEAVY_ATTACK : CombatMove.LIGHT_ATTACK_A;
        String clip=move.clip;
        if(!toolClip.equals(clip)) {
            toolAnimation.play("UAL_"+clip,true);
            toolClip=clip;
        }
        float loop=move.durationTicks+4f;
        float cursor=ClientGathering.active()?ClientGathering.elapsed(partial)/ClientGathering.duration()*loop:(toolTicks+partial)%loop;
        float time=CombatMove.visualTime(clip,Math.min(move.durationTicks,cursor)/20);
        toolAnimation.setAnimationTime(Math.min(time,toolAnimation.getCurrentAnimation().getDuration()));
        var strike=toolAnimation.computeGlobalTransforms(0);
        if(arm==HumanoidArm.LEFT) upper.mirrorUpperBody(strike);
        int hips=toolAnimation.getNodeIndex("pelvis");
        var translation=pose[hips].getTranslation(new Vector3f()).sub(strike[hips].getTranslation(new Vector3f()));
        float envelope=blend*(1-smooth(move.durationTicks,loop,cursor));
        String[] joints = action == Action.CHOP
                ? new String[]{"pelvis","waist","1","0","2","3","4","5","102","103","104","105"}
                : new String[]{"waist","1","0","2","3","102","103"};
        for(String joint:joints) {
            int index=toolAnimation.getNodeIndex(joint);
            if(index<0||index>=pose.length||index>=strike.length) continue;
            var from=pose[index];
            var to=strike[index];
            var position=from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()).add(translation),envelope);
            var rotation=from.getNormalizedRotation(new org.joml.Quaternionf())
                    .slerp(to.getNormalizedRotation(new org.joml.Quaternionf()),envelope);
            from.translationRotate(position,rotation);
        }
    }

    private void dig(Matrix4f[] pose, HumanoidArm arm, float partial, float blend) {
        float cycle=ClientGathering.active()?ClientGathering.elapsed(partial)/ClientGathering.duration():(phase+rate*partial)%1;
        float prep=smooth(0,.30f,cycle);
        float impact=smooth(.30f,.45f,cycle);
        float recover=smooth(.52f,.94f,cycle);
        float load=prep*(1-impact), follow=impact*(1-recover);
        boolean hoeAction=!hoe.isEmpty();
        float side=arm==HumanoidArm.LEFT ? -1 : 1;
        rotate(pose,"1",.14f*load+.37f*follow,-side*.23f*load+side*.13f*follow,0,blend);
        rotate(pose,arm==HumanoidArm.LEFT?"2":"3",-.35f-1.45f*load+.64f*follow,0,side*.22f,blend);
        rotate(pose,arm==HumanoidArm.LEFT?"3":"2",-.21f-.64f*load-.42f*follow,0,-side*(hoeAction?.38f:.54f),blend);
    }

    private static float smooth(float start,float end,float value) {
        float t=Mth.clamp((value-start)/(end-start),0,1);
        return t*t*(3-2*t);
    }

    private void rotate(Matrix4f[] pose,String joint,float pitch,float yaw,float roll,float weight) {
        int index=-1;
        for(int i=0;i<pose.length;i++) if(model.getNodes().get(i).getName().equals(joint)) { index=i; break; }
        if(index<0) return;
        pose[index].getTranslation(pivot);
        turn.translation(pivot).rotateXYZ(pitch*weight,yaw*weight,roll*weight).translate(-pivot.x,-pivot.y,-pivot.z);
        for(int i=0;i<pose.length;i++) {
            for(int ancestor=i;ancestor>=0;ancestor=model.getNodes().get(ancestor).getParentIndex()) {
                if (ancestor!=index) continue;
                turn.mul(pose[i],pose[i]);
                break;
            }
        }
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { reset(); owner=null; }

    private static void reset() {
        action=Action.NONE;
        phase=rate=strength=previousStrength=0;
        hoeTicks=0;
        hoe=ItemStack.EMPTY;
        shownTool=ItemStack.EMPTY;
        toolTicks=targetGap=0;
    }
}
