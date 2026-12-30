package com.towerofentropy.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.towerofentropy.combat.ClassArmor;
import dev.phe.polymesh.model.RuntimeModel;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Renders 3D voxel class armor as a smooth-skinned mesh deformed by the exact same 12-joint R3 skeleton
 * palette as {@link R3Armor} and {@code steve_a3_wall_prototypes.glb}.
 *
 * All side quads crossing elbow (Y=17..19), waist/torso (Y=12..24), and knee (Y=5..7) bend zones are
 * subdivided along the exact R3 bend rings and linearly blended between proximal and distal bones so
 * armor bends continuously with the player skin without gaps or rigid detachment.
 */
final class R3Armor3D {
    private static final String[] JOINTS = {"0", "1", "waist", "pelvis", "2", "102", "3", "103", "4", "104", "5", "105"};
    // Bend rings in glTF rest pixel coordinates (16px = 1 block, floor Y = 0)
    private static final float[] TORSO_CUTS = {12f, 14f, 16f, 18f, 20f, 22f, 24f};
    private static final float[] ARM_CUTS = {12f, 16f, 17f, 18f, 19f, 20f, 24f};
    private static final float[] LEG_CUTS = {0f, 4f, 5f, 6f, 7f, 8f, 10f, 12f};

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static final Map<String, SkinnedMesh> CACHE = new HashMap<>();

    private final int[] nodes = new int[JOINTS.length];
    private final Matrix4f[] inverseBind = new Matrix4f[JOINTS.length];
    private final Matrix4f[] position = new Matrix4f[JOINTS.length];
    private final Matrix3f[] normal = new Matrix3f[JOINTS.length];
    private final Vector3f first = new Vector3f();
    private final Vector3f second = new Vector3f();

    R3Armor3D(RuntimeModel model) {
        var skin = model.getSkins().get(0);
        int[] jointNodes = skin.getJointNodeIndices();
        for (int i = 0; i < JOINTS.length; i++) {
            int index = 0;
            while (index < jointNodes.length && !model.getNodes().get(jointNodes[index]).getName().equals(JOINTS[i])) {
                index++;
            }
            if (index == jointNodes.length) {
                throw new IllegalStateException("Missing R3 3D armor joint " + JOINTS[i]);
            }
            nodes[i] = jointNodes[index];
            inverseBind[i] = skin.getInverseBindMatrices()[index];
            position[i] = new Matrix4f();
            normal[i] = new Matrix3f();
        }
    }

    static void clearCache() {
        CACHE.clear();
    }

    void render(AbstractClientPlayer player, Matrix4f[] globals, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
        boolean anyCustom = false;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (ClassArmor.modelId(player.getItemBySlot(slot)) != null) {
                anyCustom = true;
                break;
            }
        }
        if (!anyCustom) return;

        for (int i = 0; i < JOINTS.length; i++) {
            position[i].set(globals[nodes[i]]).mul(inverseBind[i]);
            normal[i].set(position[i]).invert().transpose();
        }

        var poseEntry = pose.last();
        var poseMat = poseEntry.pose();
        var normMat = poseEntry.normal();

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            String modelId = ClassArmor.modelId(stack);
            if (modelId == null) continue;

            SkinnedMesh mesh = CACHE.computeIfAbsent(modelId, R3Armor3D::loadMesh);
            if (mesh == null || mesh.vertices.length == 0) continue;

            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(mesh.texture));
            for (BoundVertex v : mesh.vertices) {
                position[v.proximal].transformPosition(v.x, v.y, v.z, first);
                if (v.weight > 0f) {
                    first.lerp(position[v.distal].transformPosition(v.x, v.y, v.z, second), v.weight);
                }
                poseMat.transformPosition(first);
                float px = first.x, py = first.y, pz = first.z;

                normal[v.proximal].transform(v.nx, v.ny, v.nz, first);
                if (v.weight > 0f) {
                    first.lerp(normal[v.distal].transform(v.nx, v.ny, v.nz, second), v.weight);
                }
                normMat.transform(first).normalize();

                out.vertex(px, py, pz, 1f, 1f, 1f, 1f, v.u, v.v, overlay, light, first.x, first.y, first.z);
            }
        }
    }

    private static SkinnedMesh loadMesh(String modelId) {
        var loc = new ResourceLocation("towerofentropy", "models/item/armor/" + modelId + ".json");
        try (var in = Minecraft.getInstance().getResourceManager().open(loc);
             var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            ResourceLocation texture = new ResourceLocation(root.get("texture").getAsString());
            JsonArray cubes = root.getAsJsonArray("cubes");
            List<BoundVertex> verts = new ArrayList<>(cubes.size() * 36);

            for (var el : cubes) {
                JsonObject cube = el.getAsJsonObject();
                int region = cube.get("region").getAsInt();
                JsonArray fArr = cube.getAsJsonArray("from");
                JsonArray tArr = cube.getAsJsonArray("to");
                float x0 = fArr.get(0).getAsFloat() / 16f;
                float y0 = fArr.get(1).getAsFloat() / 16f;
                float z0 = fArr.get(2).getAsFloat() / 16f;
                float x1 = tArr.get(0).getAsFloat() / 16f;
                float y1 = tArr.get(1).getAsFloat() / 16f;
                float z1 = tArr.get(2).getAsFloat() / 16f;
                JsonObject faces = cube.getAsJsonObject("faces");

                emitFace(verts, region, faces, "north", x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, 0f, 0f, -1f, true);
                emitFace(verts, region, faces, "south", x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, 0f, 0f, 1f, true);
                emitFace(verts, region, faces, "west",  x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, -1f, 0f, 0f, true);
                emitFace(verts, region, faces, "east",  x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, 1f, 0f, 0f, true);
                emitFace(verts, region, faces, "up",    x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0f, 1f, 0f, false);
                emitFace(verts, region, faces, "down",  x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0f, -1f, 0f, false);
            }
            return new SkinnedMesh(texture, verts.toArray(BoundVertex[]::new));
        } catch (Exception ex) {
            LogUtils.getLogger().error("TOE_R3 failed to load skinned 3D armor mesh {}", loc, ex);
            return null;
        }
    }

    private static void emitFace(List<BoundVertex> out, int region, JsonObject faces, String name,
                                 float ax, float ay, float az, float bx, float by, float bz,
                                 float cx, float cy, float cz, float dx, float dy, float dz,
                                 float nx, float ny, float nz, boolean side) {
        if (!faces.has(name)) return;
        JsonArray uv = faces.getAsJsonArray(name);
        float u1 = uv.get(0).getAsFloat();
        float v1 = uv.get(1).getAsFloat();
        float u2 = uv.get(2).getAsFloat();
        float v2 = uv.get(3).getAsFloat();

        RawVertex a = new RawVertex(ax, ay, az, u1, v1, nx, ny, nz);
        RawVertex b = new RawVertex(bx, by, bz, u2, v1, nx, ny, nz);
        RawVertex c = new RawVertex(cx, cy, cz, u2, v2, nx, ny, nz);
        RawVertex d = new RawVertex(dx, dy, dz, u1, v2, nx, ny, nz);

        if (!side || region == 0) {
            addQuad(out, region, a, b, c, d);
            return;
        }

        // Side faces have a,b at yTop (y1) and c,d at yBot (y0)
        float[] cuts = region == 1 ? TORSO_CUTS : region <= 3 ? ARM_CUTS : LEG_CUTS;
        float topPx = ay * 16f;
        float botPx = dy * 16f;
        RawVertex curLeft = a;
        RawVertex curRight = b;
        for (int i = cuts.length - 1; i >= 0; i--) {
            float yCut = cuts[i];
            if (yCut >= topPx - 1e-3f || yCut <= botPx + 1e-3f) continue;
            float t = (topPx - yCut) / (topPx - botPx);
            RawVertex nextLeft = a.lerp(d, t);
            RawVertex nextRight = b.lerp(c, t);
            addQuad(out, region, curLeft, curRight, nextRight, nextLeft);
            curLeft = nextLeft;
            curRight = nextRight;
        }
        addQuad(out, region, curLeft, curRight, c, d);
    }

    private static void addQuad(List<BoundVertex> out, int region,
                                RawVertex a, RawVertex b, RawVertex c, RawVertex d) {
        out.add(bind(a, region));
        out.add(bind(b, region));
        out.add(bind(c, region));
        out.add(bind(d, region));
    }

    /**
     * Computes exact GLB skin weights matching {@code steve_a3_wall_prototypes.glb} and {@link R3Armor}:
     * Joint indices: 0="0"(head), 1="1"(upper torso), 2="waist", 3="pelvis",
     *                4="2"(L arm), 5="102"(L forearm), 6="3"(R arm), 7="103"(R forearm),
     *                8="4"(L thigh), 9="104"(L shin), 10="5"(R thigh), 11="105"(R shin).
     */
    private static BoundVertex bind(RawVertex v, int region) {
        float yPx = v.y * 16f;
        if (region == 0) {
            return new BoundVertex(v, 0, 0, 0f);
        }
        if (region == 1) {
            if (yPx >= 24f) return new BoundVertex(v, 1, 1, 0f);
            if (yPx >= 18f) return blend(v, 1, 2, (24f - yPx) / 6f);
            if (yPx >= 12f) return blend(v, 2, 3, (18f - yPx) / 6f);
            return new BoundVertex(v, 3, 3, 0f);
        }
        int upper = region * 2;
        if (region <= 3) {
            // Arms: elbow ring at Y = 17..19 (50/50 at Y = 18)
            return blend(v, upper, upper + 1, (19f - yPx) / 2f);
        }
        // Legs: hip blend pelvis <-> upper leg at Y = 10..12, knee ring at Y = 5..7 (50/50 at Y = 6)
        if (yPx > 10f) {
            return blend(v, 3, upper, (12f - yPx) / 2f);
        }
        return blend(v, upper, upper + 1, (7f - yPx) / 2f);
    }

    private static BoundVertex blend(RawVertex v, int proximal, int distal, float w) {
        float clamped = Math.max(0f, Math.min(1f, w));
        return new BoundVertex(v, proximal, distal, clamped);
    }

    private record RawVertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        RawVertex lerp(RawVertex to, float t) {
            return new RawVertex(
                    x + (to.x - x) * t,
                    y + (to.y - y) * t,
                    z + (to.z - z) * t,
                    u + (to.u - u) * t,
                    v + (to.v - v) * t,
                    nx, ny, nz
            );
        }
    }

    private record BoundVertex(float x, float y, float z, float u, float v,
                               float nx, float ny, float nz, int proximal, int distal, float weight) {
        BoundVertex(RawVertex r, int proximal, int distal, float weight) {
            this(r.x, r.y, r.z, r.u, r.v, r.nx, r.ny, r.nz, proximal, distal, weight);
        }
    }

    private record SkinnedMesh(ResourceLocation texture, BoundVertex[] vertices) {}
}
