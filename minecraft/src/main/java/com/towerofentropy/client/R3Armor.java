package com.towerofentropy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.phe.polymesh.model.RuntimeModel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Vanilla surfaces and material passes, skinned against the completed R3 pose. */
final class R3Armor {
    private static final String[] JOINTS = {"0", "1", "waist", "pelvis", "2", "102", "3", "103", "4", "104", "5", "105"};
    private static final float[] TORSO_CUTS = {0, 2, 4, 6, 8, 10, 12};
    private static final float[] ARM_CUTS = {0, 4, 5, 6, 7, 8, 12};
    private static final float[] LEG_CUTS = {12, 13, 14, 17, 18, 19, 24};
    private final int[] nodes = new int[JOINTS.length];
    private final Matrix4f[] inverseBind = new Matrix4f[JOINTS.length];
    private final Matrix4f[] position = new Matrix4f[JOINTS.length];
    private final Matrix3f[] normal = new Matrix3f[JOINTS.length];
    private final Vector3f first = new Vector3f(), second = new Vector3f();
    private final HumanoidArmorLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>, ArmorModel> layer;
    private long frame;

    static boolean supports(ItemStack stack) {
        return stack.isEmpty()
                || com.towerofentropy.combat.ClassArmor.isCustomArmor(stack)
                || (stack.getItem() instanceof ArmorItem armor
                && armor.getMaterial() instanceof ArmorMaterials
                && BuiltInRegistries.ITEM.getKey(armor).getNamespace().equals("minecraft"));
    }

    R3Armor(RuntimeModel model, PlayerRenderer playerRenderer, boolean slim) {
        var skin = model.getSkins().get(0);
        int[] jointNodes = skin.getJointNodeIndices();
        for (int i = 0; i < JOINTS.length; i++) {
            int index = 0;
            while (index < jointNodes.length && !model.getNodes().get(jointNodes[index]).getName().equals(JOINTS[i])) index++;
            if (index == jointNodes.length) throw new IllegalStateException("Missing R3 armor joint " + JOINTS[i]);
            nodes[i] = jointNodes[index];
            inverseBind[i] = skin.getInverseBindMatrices()[index];
            position[i] = new Matrix4f();
            normal[i] = new Matrix3f();
        }
        var mc = Minecraft.getInstance();
        var models = mc.getEntityModels();
        var inner = new ArmorModel(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_INNER_ARMOR : ModelLayers.PLAYER_INNER_ARMOR), slim);
        var outer = new ArmorModel(models.bakeLayer(slim ? ModelLayers.PLAYER_SLIM_OUTER_ARMOR : ModelLayers.PLAYER_OUTER_ARMOR), slim);
        layer = new HumanoidArmorLayer<>(playerRenderer, inner, outer, mc.getModelManager());
    }

    private static ModelPart classMesh(com.towerofentropy.rpg.RpgData.Role role, boolean inner) {
        float padding = switch (role) {
            case WARRIOR -> inner ? .56f : 1.02f;
            case ARCHER -> inner ? .4f : .63f;
            case MAGE -> inner ? .48f : .7f;
        };
        var mesh = HumanoidModel.createMesh(new CubeDeformation(padding), 0);
        var root = mesh.getRoot();
        var head = root.getChild("head");
        var body = root.getChild("body");
        var leftArm = root.getChild("left_arm");
        var rightArm = root.getChild("right_arm");
        var leftLeg = root.getChild("left_leg");
        var rightLeg = root.getChild("right_leg");
        switch (role) {
            case WARRIOR -> {
                plate(head, "brow", 0, 0, -4.8f, -6, -5.8f, 9.6f, 2, 1.5f);
                plate(body, "breastplate", 16, 16, -4.3f, 1, -4.2f, 8.6f, 7.3f, 2);
                plate(leftArm, "pauldron", 40, 16, -2, -3.3f, -3.4f, 6, 3.2f, 6.8f);
                plate(rightArm, "pauldron", 40, 16, -4, -3.3f, -3.4f, 6, 3.2f, 6.8f);
                plate(leftLeg, "greave", 0, 16, -1.8f, inner ? 3 : 8, -3.25f, 3.6f, 4.4f, 1.5f);
                plate(rightLeg, "greave", 0, 16, -1.8f, inner ? 3 : 8, -3.25f, 3.6f, 4.4f, 1.5f);
            }
            case ARCHER -> {
                plate(head, "leather_brim", 0, 0, -4.5f, -6.7f, -5.5f, 9, 1.4f, 2);
                plate(head, "short_hood", 0, 0, -4.45f, -7.5f, 3.5f, 8.9f, 6.8f, 1.8f);
                plate(body, "field_pouch", 16, 16, 1.3f, 8, -3.6f, 3.3f, 3.4f, 1.6f);
                plate(leftArm, "vambrace", 40, 16, -1, 3.4f, -3, 4, 3.5f, 1.2f);
                plate(rightArm, "vambrace", 40, 16, -3, 3.4f, -3, 4, 3.5f, 1.2f);
                plate(leftLeg, "wrap", 0, 16, -2.4f, inner ? 1 : 7.4f, -2.55f, 4.8f, 1.8f, 5.1f);
                plate(rightLeg, "wrap", 0, 16, -2.4f, inner ? 1 : 7.4f, -2.55f, 4.8f, 1.8f, 5.1f);
            }
            case MAGE -> {
                head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
                root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
                plate(head, "hood_crown", 0, 0, -4.5f, -9.5f, -4.5f, 9, 2.8f, 9);
                plate(head, "hood_back", 0, 0, -4.7f, -7.4f, 3.6f, 9.4f, 8, 1.8f);
                plate(head, "hood_left", 0, 0, -4.75f, -7.4f, -4.1f, 1.5f, 7.8f, 8.2f);
                plate(head, "hood_right", 0, 0, 3.25f, -7.4f, -4.1f, 1.5f, 7.8f, 8.2f);
                body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16)
                        .addBox(-4.4f, 0, -2.6f, 8.8f, 12, 5.2f), PartPose.ZERO);
                leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-1.25f, -2, -2.25f, 4.5f, 10, 4.5f), PartPose.offset(5, 2, 0));
                rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16)
                        .addBox(-3.25f, -2, -2.25f, 4.5f, 10, 4.5f), PartPose.offset(-5, 2, 0));
                plate(body, "coat_hem", 16, 16, -5, 8.8f, -2.9f, 10, 4.25f, 5.8f);
                plate(body, "stole", 16, 16, -3.1f, 0, -3, 2, 10, .7f);
                plate(body, "stole_right", 16, 16, 1.1f, 0, -3, 2, 10, .7f);
                plate(body, "mantle", 16, 16, -4.1f, 0, 2.4f, 8.2f, 8.5f, 1.1f);
                plate(leftArm, "cuff", 40, 16, -2, 6.1f, -2.9f, 5.8f, 2.5f, 5.8f);
                plate(rightArm, "cuff", 40, 16, -3.8f, 6.1f, -2.9f, 5.8f, 2.5f, 5.8f);
                plate(leftLeg, "robe_panel", 0, 16, -2.55f, inner ? 0 : 8, -3, 5.1f, inner ? 9 : 1.6f, 1.3f);
                plate(rightLeg, "robe_panel", 0, 16, -2.55f, inner ? 0 : 8, -3, 5.1f, inner ? 9 : 1.6f, 1.3f);
            }
        }
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    private static void plate(PartDefinition part, String name, int u, int v, float x, float y, float z,
                              float width, float height, float depth) {
        part.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v)
                .addBox(x, y, z, width, height, depth), PartPose.ZERO);
    }

    void render(AbstractClientPlayer player, Matrix4f[] globals, PoseStack pose, MultiBufferSource buffers, int light) {
        ++frame;
        for (int i = 0; i < JOINTS.length; i++) {
            position[i].set(globals[nodes[i]]).mul(inverseBind[i]);
            normal[i].set(position[i]).invert().transpose();
        }
        boolean hasVanillaArmor = false;
        for (var stack : player.getArmorSlots()) {
            if (!stack.isEmpty() && !com.towerofentropy.combat.ClassArmor.isCustomArmor(stack)) {
                hasVanillaArmor = true;
                break;
            }
        }
        if (!hasVanillaArmor) return;
        // Vanilla owns texture selection, dye, overlays, trims, glint and slot visibility.
        layer.render(pose, buffers, light, player, 0, 0, 0, 0, 0, 0);
    }

    private final class ArmorModel extends HumanoidModel<AbstractClientPlayer> {
        private final Surface[] surfaces;

        ArmorModel(ModelPart root, boolean slim) {
            super(root);
            surfaces = new Surface[]{
                    new Surface(head, 0, slim), new Surface(hat, 0, slim), new Surface(body, 1, slim),
                    new Surface(leftArm, 2, slim), new Surface(rightArm, 3, slim),
                    new Surface(leftLeg, 4, slim), new Surface(rightLeg, 5, slim)
            };
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay,
                float r, float g, float b, float a) {
            for (var surface : surfaces)
                if (surface.part.visible) surface.emit(pose.last(), out, light, overlay, r, g, b, a);
        }
    }

    private final class Surface {
        final ModelPart part;
        final BoundVertex[] mesh;
        final float[] transformed;
        long lastFrame = -1;

        Surface(ModelPart part, int region, boolean slim) {
            this.part = part;
            var capture = new QuadCapture(region, slim);
            part.render(new PoseStack(), capture, 0, 0);
            mesh = capture.result.toArray(BoundVertex[]::new);
            transformed = new float[mesh.length * 6];
        }

        void emit(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float a) {
            if (lastFrame != frame) bakePose(pose);
            for (int i = 0; i < mesh.length; i++) {
                int j = i * 6;
                var uv = mesh[i].source;
                out.vertex(transformed[j], transformed[j + 1], transformed[j + 2], r, g, b, a, uv.u, uv.v,
                        overlay, light, transformed[j + 3], transformed[j + 4], transformed[j + 5]);
            }
        }

        private void bakePose(PoseStack.Pose pose) {
            for (int i = 0; i < mesh.length; i++) {
                var vertex = mesh[i];
                var source = vertex.source;
                int j = i * 6;
                position[vertex.proximal].transformPosition(source.x, source.y, source.z, first);
                if (vertex.weight > 0) first.lerp(position[vertex.distal].transformPosition(source.x, source.y, source.z, second), vertex.weight);
                pose.pose().transformPosition(first);
                transformed[j] = first.x;
                transformed[j + 1] = first.y;
                transformed[j + 2] = first.z;
                normal[vertex.proximal].transform(source.nx, source.ny, source.nz, first);
                if (vertex.weight > 0) first.lerp(normal[vertex.distal].transform(source.nx, source.ny, source.nz, second), vertex.weight);
                pose.normal().transform(first).normalize();
                transformed[j + 3] = first.x;
                transformed[j + 4] = first.y;
                transformed[j + 5] = first.z;
            }
            lastFrame = frame;
        }
    }

    private record SourceVertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        SourceVertex interpolate(SourceVertex to, float amount) {
            return new SourceVertex(x + (to.x - x) * amount, y + (to.y - y) * amount, z + (to.z - z) * amount,
                    u + (to.u - u) * amount, v + (to.v - v) * amount, nx, ny, nz);
        }
    }

    private record BoundVertex(SourceVertex source, int proximal, int distal, float weight) {
        static BoundVertex bind(SourceVertex source, int region) {
            float y = (1.5f - source.y) * 16;
            if (region == 0) return new BoundVertex(source, 0, 0, 0);
            if (region == 1) return y <= 6 ? blend(source, 1, 2, y / 6) : blend(source, 2, 3, (y - 6) / 6);
            int upper = region * 2;
            if (region <= 3) return blend(source, upper, upper + 1, (y - 5) / 2);
            if (y < 14) return blend(source, 3, upper, (y - 12) / 2);
            return blend(source, upper, upper + 1, (y - 17) / 2);
        }

        private static BoundVertex blend(SourceVertex source, int proximal, int distal, float weight) {
            // R3 regularizes the equal-weight ring to avoid a singular blend in a deep fold.
            float w = Math.max(0, Math.min(1, weight));
            return new BoundVertex(source, proximal, distal, w == .5f ? .4f : w);
        }
    }

    /** Captures the vanilla cube UVs once, splitting lateral quads across the R3 bend rings. */
    private static final class QuadCapture implements VertexConsumer {
        private final int region;
        private final boolean slim;
        private final List<BoundVertex> result = new ArrayList<>();
        private final SourceVertex[] quad = new SourceVertex[4];
        private int vertices;

        QuadCapture(int region, boolean slim) {
            this.region = region;
            this.slim = slim;
        }

        @Override
        public void vertex(float x, float y, float z, float red, float green, float blue, float alpha,
                float u, float v, int overlay, int light, float nx, float ny, float nz) {
            if (slim && (region == 2 || region == 3) && Math.abs(x) > .375f) x -= Math.copySign(1f / 16, x);
            quad[vertices++] = new SourceVertex(x, 1.5f - y, z, u, v, nx, -ny, nz);
            if (vertices == 4) {
                emitQuad();
                vertices = 0;
            }
        }

        private void emitQuad() {
            if (region == 0 || quad[0].ny != 0) {
                add(quad[0], quad[1], quad[2], quad[3]);
                return;
            }
            int start = quad[0].y == quad[1].y ? 0 : 1;
            var a = quad[start];
            var b = quad[(start + 1) % 4];
            var c = quad[(start + 2) % 4];
            var d = quad[(start + 3) % 4];
            float[] cuts = region == 1 ? TORSO_CUTS : region <= 3 ? ARM_CUTS : LEG_CUTS;
            float fromY = (1.5f - a.y) * 16, toY = (1.5f - d.y) * 16;
            var left = a;
            var right = b;
            boolean descending = toY > fromY;
            for (int i = 0; i < cuts.length; i++) {
                float y = cuts[descending ? i : cuts.length - 1 - i];
                float t = (y - fromY) / (toY - fromY);
                if (t <= 0 || t >= 1) continue;
                var nextLeft = a.interpolate(d, t);
                var nextRight = b.interpolate(c, t);
                add(left, right, nextRight, nextLeft);
                left = nextLeft;
                right = nextRight;
            }
            add(left, right, c, d);
        }

        private void add(SourceVertex a, SourceVertex b, SourceVertex c, SourceVertex d) {
            result.add(BoundVertex.bind(a, region));
            result.add(BoundVertex.bind(b, region));
            result.add(BoundVertex.bind(c, region));
            result.add(BoundVertex.bind(d, region));
        }

        private UnsupportedOperationException unexpected() {
            return new UnsupportedOperationException("Expected complete vertices from vanilla armor cubes");
        }
        @Override public VertexConsumer vertex(double x, double y, double z) { throw unexpected(); }
        @Override public VertexConsumer color(int r, int g, int b, int a) { throw unexpected(); }
        @Override public VertexConsumer uv(float u, float v) { throw unexpected(); }
        @Override public VertexConsumer overlayCoords(int u, int v) { throw unexpected(); }
        @Override public VertexConsumer uv2(int u, int v) { throw unexpected(); }
        @Override public VertexConsumer normal(float x, float y, float z) { throw unexpected(); }
        @Override public void endVertex() { throw unexpected(); }
        @Override public void defaultColor(int r, int g, int b, int a) { throw unexpected(); }
        @Override public void unsetDefaultColor() { throw unexpected(); }
    }
}
