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
 * Renders 3D voxel armor parts split per bone directly on the R3 player rig joints.
 * Each per-bone model JSON is exported from Blockbench with its bone pivot centered at [8, 8, 8].
 */
final class R3Armor3D {
    private record BoneBinding(String suffix, String joint, float ox, float oy, float oz) {}

    // Centralized per-bone offsets in block units (1/16 = 1 Steve pixel) for easy in-game tuning.
    private static final BoneBinding[] HEAD_PARTS = {
            new BoneBinding("head", "0", 0f, 0f, 0f)
    };
    private static final BoneBinding[] CHEST_PARTS = {
            new BoneBinding("body", "1", 0f, 0f, 0f),
            new BoneBinding("right_arm", "3", 0f, 0f, 0f),
            new BoneBinding("left_arm", "2", 0f, 0f, 0f)
    };
    private static final BoneBinding[] LEGS_PARTS = {
            new BoneBinding("waist", "waist", 0f, 0f, 0f),
            new BoneBinding("right_leg", "5", 0f, 0f, 0f),
            new BoneBinding("left_leg", "4", 0f, 0f, 0f)
    };
    private static final BoneBinding[] FEET_PARTS = {
            new BoneBinding("right_leg", "5", 0f, 0f, 0f),
            new BoneBinding("left_leg", "4", 0f, 0f, 0f)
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
                    pose.scale(-1f, 1f, 1f); // Restore vanilla quad winding under R3 mirrored root (prevents backface culling).
                    pose.translate(b.ox, b.oy, b.oz);
                    pose.mulPose(Axis.ZP.rotationDegrees(180f)); // R3 bone +Y points down: flip 180° around Z.
                    pose.mulPose(Axis.YP.rotationDegrees(180f)); // Align Blockbench -Z front with R3 forward.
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
