package com.towerofentropy.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.towerofentropy.combat.ClassArmor;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/**
 * Fallback 3D class armor layer attached to vanilla {@link PlayerRenderer} (both "default" and "slim" skins).
 *
 * Whenever R3 falls back to vanilla rendering (e.g., item drop/block-place swing, sleeping, passenger/mount,
 * crawling, lava, riptide, crossbow/shield use, InventoryScreen paperdoll, or remote players), this layer
 * renders the exact same 12 3D class armor meshes from {@code models/item/armor/*.json} aligned to the
 * vanilla {@link PlayerModel} parts — while {@code empty_layer.png} keeps vanilla {@code HumanoidArmorLayer}
 * from ever drawing iron armor or duplicating geometry.
 */
@Mod.EventBusSubscriber(modid = "towerofentropy", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class VanillaArmor3DLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Map<String, VanillaArmorMesh> CACHE = new HashMap<>();

    public VanillaArmor3DLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            var renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new VanillaArmor3DLayer(playerRenderer));
            }
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isSpectator()) return;

        boolean anyCustom = false;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (ClassArmor.modelId(player.getItemBySlot(slot)) != null) {
                anyCustom = true;
                break;
            }
        }
        if (!anyCustom) return;

        PlayerModel<AbstractClientPlayer> model = getParentModel();
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0f);
        Vector3f posTmp = new Vector3f();
        Vector3f normTmp = new Vector3f();

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            String modelId = ClassArmor.modelId(stack);
            if (modelId == null) continue;

            VanillaArmorMesh mesh = CACHE.computeIfAbsent(modelId, VanillaArmor3DLayer::loadMesh);
            if (mesh == null) continue;

            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(mesh.texture));
            for (int region = 0; region < 6; region++) {
                RawVert[] verts = mesh.byRegion[region];
                if (verts == null || verts.length == 0) continue;

                ModelPart part = partForRegion(model, region);
                if (part == null || !part.visible) continue;

                pose.pushPose();
                try {
                    part.translateAndRotate(pose);
                    var poseMat = pose.last().pose();
                    var normMat = pose.last().normal();
                    for (RawVert v : verts) {
                        poseMat.transformPosition(posTmp.set(v.x, v.y, v.z));
                        normMat.transform(normTmp.set(v.nx, v.ny, v.nz)).normalize();
                        out.vertex(posTmp.x, posTmp.y, posTmp.z, 1f, 1f, 1f, 1f,
                                v.u, v.v, overlay, packedLight, normTmp.x, normTmp.y, normTmp.z);
                    }
                } finally {
                    pose.popPose();
                }
            }
        }
    }

    private static ModelPart partForRegion(PlayerModel<AbstractClientPlayer> model, int region) {
        return switch (region) {
            case 0 -> model.head;
            case 1 -> model.body;
            case 2 -> model.leftArm;
            case 3 -> model.rightArm;
            case 4 -> model.leftLeg;
            case 5 -> model.rightLeg;
            default -> null;
        };
    }

    /**
     * Converts glTF rest pixel coordinates (16px = 1 block, +Y up, -Z front, -X right, +X left)
     * into vanilla {@link PlayerModel} part-local coordinates (16px = 1 block, +Y down, -Z front):
     * - region 0 (head):     pivot (0, 24, 0)    -> x = gx,        y = 24 - gy, z = gz
     * - region 1 (body):     pivot (0, 24, 0)    -> x = gx,        y = 24 - gy, z = gz
     * - region 2 (leftArm):  pivot (+5, 22, 0)   -> x = gx - 5,    y = 22 - gy, z = gz
     * - region 3 (rightArm): pivot (-5, 22, 0)   -> x = gx + 5,    y = 22 - gy, z = gz
     * - region 4 (leftLeg):  pivot (+1.9, 12, 0) -> x = gx - 1.9,  y = 12 - gy, z = gz
     * - region 5 (rightLeg): pivot (-1.9, 12, 0) -> x = gx + 1.9,  y = 12 - gy, z = gz
     */
    private static VanillaArmorMesh loadMesh(String modelId) {
        var loc = new ResourceLocation("towerofentropy", "models/item/armor/" + modelId + ".json");
        try (var in = Minecraft.getInstance().getResourceManager().open(loc);
             var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            ResourceLocation texture = new ResourceLocation(root.get("texture").getAsString());
            JsonArray cubes = root.getAsJsonArray("cubes");

            @SuppressWarnings("unchecked")
            List<RawVert>[] lists = new List[6];
            for (int r = 0; r < 6; r++) lists[r] = new ArrayList<>();

            for (var el : cubes) {
                JsonObject cube = el.getAsJsonObject();
                int region = cube.get("region").getAsInt();
                if (region < 0 || region >= 6) continue;

                float px = switch (region) {
                    case 2 -> 5.0f;
                    case 3 -> -5.0f;
                    case 4 -> 1.9f;
                    case 5 -> -1.9f;
                    default -> 0.0f;
                };
                float py = switch (region) {
                    case 0, 1 -> 24.0f;
                    case 2, 3 -> 22.0f;
                    default -> 12.0f;
                };

                JsonArray fArr = cube.getAsJsonArray("from");
                JsonArray tArr = cube.getAsJsonArray("to");
                float x0 = (fArr.get(0).getAsFloat() - px) / 16f;
                float x1 = (tArr.get(0).getAsFloat() - px) / 16f;
                // Flip Y: gy1 (top in glTF) becomes yTop (smaller/more negative in vanilla +Y-down)
                float yTop = (py - tArr.get(1).getAsFloat()) / 16f;
                float yBot = (py - fArr.get(1).getAsFloat()) / 16f;
                float z0 = fArr.get(2).getAsFloat() / 16f;
                float z1 = tArr.get(2).getAsFloat() / 16f;
                JsonObject faces = cube.getAsJsonObject("faces");

                var out = lists[region];
                emitFace(out, faces, "north", x1, yTop, z0, x0, yTop, z0, x0, yBot, z0, x1, yBot, z0, 0f, 0f, -1f);
                emitFace(out, faces, "south", x0, yTop, z1, x1, yTop, z1, x1, yBot, z1, x0, yBot, z1, 0f, 0f, 1f);
                emitFace(out, faces, "west",  x0, yTop, z0, x0, yTop, z1, x0, yBot, z1, x0, yBot, z0, -1f, 0f, 0f);
                emitFace(out, faces, "east",  x1, yTop, z1, x1, yTop, z0, x1, yBot, z0, x1, yBot, z1, 1f, 0f, 0f);
                emitFace(out, faces, "up",    x0, yTop, z0, x1, yTop, z0, x1, yTop, z1, x0, yTop, z1, 0f, -1f, 0f);
                emitFace(out, faces, "down",  x0, yBot, z1, x1, yBot, z1, x1, yBot, z0, x0, yBot, z0, 0f, 1f, 0f);
            }

            RawVert[][] byRegion = new RawVert[6][];
            for (int r = 0; r < 6; r++) {
                byRegion[r] = lists[r].toArray(RawVert[]::new);
            }
            return new VanillaArmorMesh(texture, byRegion);
        } catch (Exception ex) {
            LogUtils.getLogger().error("TOE_VANILLA_ARMOR3D failed to load {}", loc, ex);
            return null;
        }
    }

    private static void emitFace(List<RawVert> out, JsonObject faces, String name,
                                 float ax, float ay, float az, float bx, float by, float bz,
                                 float cx, float cy, float cz, float dx, float dy, float dz,
                                 float nx, float ny, float nz) {
        if (!faces.has(name)) return;
        JsonArray uv = faces.getAsJsonArray(name);
        float u1 = uv.get(0).getAsFloat();
        float v1 = uv.get(1).getAsFloat();
        float u2 = uv.get(2).getAsFloat();
        float v2 = uv.get(3).getAsFloat();
        out.add(new RawVert(ax, ay, az, u1, v1, nx, ny, nz));
        out.add(new RawVert(bx, by, bz, u2, v1, nx, ny, nz));
        out.add(new RawVert(cx, cy, cz, u2, v2, nx, ny, nz));
        out.add(new RawVert(dx, dy, dz, u1, v2, nx, ny, nz));
    }

    private record RawVert(float x, float y, float z, float u, float v, float nx, float ny, float nz) {}
    private record VanillaArmorMesh(ResourceLocation texture, RawVert[][] byRegion) {}
}
