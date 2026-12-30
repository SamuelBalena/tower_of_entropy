package com.towerofentropy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.towerofentropy.combat.ClassArmor;
import dev.phe.polymesh.animation.AnimationController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * Renders 3D voxel armor parts split per sub-bone directly on the R3 player rig joints.
 *
 * Coordinate contract (under PlayerRendererR3's root ps.scale(-0.9375, 0.9375, 0.9375)):
 * - Applying pose.scale(-1, 1, 1) cancels the negative root determinant so ItemRenderer keeps positive
 *   winding (no OpenGL backface culling), and negates model-local X.
 * - export_armor_parts.js pre-mirrors X around 8 (and swaps east/west + horizontal UVs) so that
 *   scale(-1, 1, 1) maps every armor cube back to its exact glTF bone-local (+X, +Y, +Z) coordinates.
 * - "pelvis" (Y=12px) and "waist" (Y=18px) have rest rotation = identity (+Y up).
 * - "1" (torso), "0" (head), "2"/"102" (left arm/forearm), "3"/"103" (right arm/forearm),
 *   "4"/"104" (left leg/shin), "5"/"105" (right leg/shin) have rest rotation = RotX(180°);
 *   flipX180 applies RotX(180°) to cancel that rest rotation.
 */
final class R3Armor3D {
    private record BoneBinding(String suffix, String joint, boolean flipX180, float scale) {}

    private static final BoneBinding[] HEAD_PARTS = {
            new BoneBinding("head", "0", true, 1.06f)
    };
    private static final BoneBinding[] CHEST_PARTS = {
            new BoneBinding("body_upper", "1", true, 1.05f),
            new BoneBinding("body_lower", "pelvis", false, 1.05f),
            new BoneBinding("right_arm_upper", "3", true, 1.05f),
            new BoneBinding("right_arm_lower", "103", true, 1.05f),
            new BoneBinding("left_arm_upper", "2", true, 1.05f),
            new BoneBinding("left_arm_lower", "102", true, 1.05f)
    };
    private static final BoneBinding[] LEGS_PARTS = {
            new BoneBinding("waist", "pelvis", false, 1.05f),
            new BoneBinding("right_leg_upper", "5", true, 1.05f),
            new BoneBinding("right_leg_lower", "105", true, 1.05f),
            new BoneBinding("left_leg_upper", "4", true, 1.05f),
            new BoneBinding("left_leg_lower", "104", true, 1.05f)
    };
    private static final BoneBinding[] FEET_PARTS = {
            new BoneBinding("right_leg_lower", "105", true, 1.05f),
            new BoneBinding("left_leg_lower", "104", true, 1.05f)
    };

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private R3Armor3D() {}

    static void render(AbstractClientPlayer player, Matrix4f[] globals, AnimationController controller,
                       PoseStack pose, MultiBufferSource buffers, int light) {
        var mc = Minecraft.getInstance();
        var modelManager = mc.getModelManager();
        var itemRenderer = mc.getItemRenderer();

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            String modelId = ClassArmor.modelId(stack);
            if (modelId == null) continue;

            BoneBinding[] bindings = switch (slot) {
                case HEAD -> HEAD_PARTS;
                case CHEST -> CHEST_PARTS;
                case LEGS -> LEGS_PARTS;
                case FEET -> FEET_PARTS;
                default -> null;
            };
            if (bindings == null) continue;

            for (BoneBinding b : bindings) {
                int nodeIndex = controller.getNodeIndex(b.joint);
                if (nodeIndex < 0 || nodeIndex >= globals.length || globals[nodeIndex] == null) continue;

                pose.pushPose();
                try {
                    pose.mulPoseMatrix(globals[nodeIndex]);
                    pose.scale(-b.scale, b.scale, b.scale); // Cancels root ps.scale(-0.9375, ...) -> total det = +1, with skin outer-layer clearance.
                    if (b.flipX180) {
                        pose.mulPose(Axis.XP.rotationDegrees(180f)); // Cancels R3 joint rest RotX(180°).
                    }
                    pose.last().pose().normal(pose.last().normal());
                    var model = modelManager.getModel(new ResourceLocation("towerofentropy", "item/armor/" + modelId + "_" + b.suffix));
                    itemRenderer.render(stack, ItemDisplayContext.FIXED, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
                } finally {
                    pose.popPose();
                }
            }
        }
    }
}
