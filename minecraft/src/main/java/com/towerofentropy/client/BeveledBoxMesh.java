package com.towerofentropy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Emits a physically beveled Minecraft-style box (6 recessed flat faces + 12 45-degree edge strips
 * + 8 diagonal corner triangles as degenerate quads) using {@code DefaultVertexFormat.NEW_ENTITY},
 * compatible with vanilla and Oculus shaders, with strict UV clamping inside each face's bounds.
 */
public final class BeveledBoxMesh {
    private static final float INV_SQRT2 = 0.70710678f;
    private static final float INV_SQRT3 = 0.57735027f;

    private BeveledBoxMesh() {}

    /**
     * Emits a beveled box in model units (1/16 block) with safe UV clamping.
     * Coordinates are [x0..x0+w], [y0..y0+h], [z0..z0+d].
     */
    public static void emit(PoseStack.Pose pose, VertexConsumer vc,
                            float x0, float y0, float z0, float w, float h, float d,
                            float uMin, float vMin, float uMax, float vMax,
                            float bevelUnits, int light, int overlay, int argb) {
        float scale = 1.0f / 16.0f;
        float b = ToeSoftPlayerConfig.ENABLE_BEVELED_BODY
                ? Math.max(0f, Math.min(bevelUnits, Math.min(w, Math.min(h, d)) * 0.14f))
                : 0f;

        float x1 = x0 + w, y1 = y0 + h, z1 = z0 + d;
        float ix0 = (x0 + b) * scale, ix1 = (x1 - b) * scale;
        float iy0 = (y0 + b) * scale, iy1 = (y1 - b) * scale;
        float iz0 = (z0 + b) * scale, iz1 = (z1 - b) * scale;
        float ox0 = x0 * scale, ox1 = x1 * scale;
        float oy0 = y0 * scale, oy1 = y1 * scale;
        float oz0 = z0 * scale, oz1 = z1 * scale;

        float uPad = (uMax - uMin) * 0.02f;
        float vPad = (vMax - vMin) * 0.02f;
        float cu0 = uMin + uPad, cu1 = uMax - uPad;
        float cv0 = vMin + vPad, cv1 = vMax - vPad;
        float cuM = (cu0 + cu1) * 0.5f, cvM = (cv0 + cv1) * 0.5f;

        int a = (argb >>> 24) & 255, r = (argb >> 16) & 255, g = (argb >> 8) & 255, bl = argb & 255;

        // 6 main flat faces (CCW outward)
        quad(pose, vc, ix0, iy0, oz1, ix1, iy0, oz1, ix1, iy1, oz1, ix0, iy1, oz1, cu0, cv1, cu1, cv0, 0, 0, 1, r, g, bl, a, overlay, light);
        quad(pose, vc, ix1, iy0, oz0, ix0, iy0, oz0, ix0, iy1, oz0, ix1, iy1, oz0, cu0, cv1, cu1, cv0, 0, 0, -1, r, g, bl, a, overlay, light);
        quad(pose, vc, ox1, iy0, iz1, ox1, iy0, iz0, ox1, iy1, iz0, ox1, iy1, iz1, cu0, cv1, cu1, cv0, 1, 0, 0, r, g, bl, a, overlay, light);
        quad(pose, vc, ox0, iy0, iz0, ox0, iy0, iz1, ox0, iy1, iz1, ox0, iy1, iz0, cu0, cv1, cu1, cv0, -1, 0, 0, r, g, bl, a, overlay, light);
        quad(pose, vc, ix0, oy1, iz1, ix1, oy1, iz1, ix1, oy1, iz0, ix0, oy1, iz0, cu0, cv1, cu1, cv0, 0, 1, 0, r, g, bl, a, overlay, light);
        quad(pose, vc, ix0, oy0, iz0, ix1, oy0, iz0, ix1, oy0, iz1, ix0, oy0, iz1, cu0, cv1, cu1, cv0, 0, -1, 0, r, g, bl, a, overlay, light);

        if (b <= 0.0001f) return;

        // 12 edge bevel strips (45-degree smooth normals)
        // Top 4 edges
        quad(pose, vc, ix0, iy1, oz1, ix1, iy1, oz1, ix1, oy1, iz1, ix0, oy1, iz1, cu0, cv0, cu1, cv0, 0, INV_SQRT2, INV_SQRT2, r, g, bl, a, overlay, light);
        quad(pose, vc, ix1, iy1, oz0, ix0, iy1, oz0, ix0, oy1, iz0, ix1, oy1, iz0, cu0, cv0, cu1, cv0, 0, INV_SQRT2, -INV_SQRT2, r, g, bl, a, overlay, light);
        quad(pose, vc, ox1, iy1, iz1, ox1, iy1, iz0, ix1, oy1, iz0, ix1, oy1, iz1, cu1, cv0, cu1, cv1, INV_SQRT2, INV_SQRT2, 0, r, g, bl, a, overlay, light);
        quad(pose, vc, ox0, iy1, iz0, ox0, iy1, iz1, ix0, oy1, iz1, ix0, oy1, iz0, cu0, cv0, cu0, cv1, -INV_SQRT2, INV_SQRT2, 0, r, g, bl, a, overlay, light);
        // Bottom 4 edges
        quad(pose, vc, ix0, oy0, iz1, ix1, oy0, iz1, ix1, iy0, oz1, ix0, iy0, oz1, cu0, cv1, cu1, cv1, 0, -INV_SQRT2, INV_SQRT2, r, g, bl, a, overlay, light);
        quad(pose, vc, ix1, oy0, iz0, ix0, oy0, iz0, ix0, iy0, oz0, ix1, iy0, oz0, cu0, cv1, cu1, cv1, 0, -INV_SQRT2, -INV_SQRT2, r, g, bl, a, overlay, light);
        quad(pose, vc, ix1, oy0, iz1, ix1, oy0, iz0, ox1, iy0, iz0, ox1, iy0, iz1, cu1, cv1, cu1, cv0, INV_SQRT2, -INV_SQRT2, 0, r, g, bl, a, overlay, light);
        quad(pose, vc, ix0, oy0, iz0, ix0, oy0, iz1, ox0, iy0, iz1, ox0, iy0, iz0, cu0, cv1, cu0, cv0, -INV_SQRT2, -INV_SQRT2, 0, r, g, bl, a, overlay, light);
        // Vertical 4 edges
        quad(pose, vc, ix1, iy0, oz1, ox1, iy0, iz1, ox1, iy1, iz1, ix1, iy1, oz1, cu1, cv1, cu1, cv0, INV_SQRT2, 0, INV_SQRT2, r, g, bl, a, overlay, light);
        quad(pose, vc, ox0, iy0, iz1, ix0, iy0, oz1, ix0, iy1, oz1, ox0, iy1, iz1, cu0, cv1, cu0, cv0, -INV_SQRT2, 0, INV_SQRT2, r, g, bl, a, overlay, light);
        quad(pose, vc, ox1, iy0, iz0, ix1, iy0, oz0, ix1, iy1, oz0, ox1, iy1, iz0, cu1, cv1, cu1, cv0, INV_SQRT2, 0, -INV_SQRT2, r, g, bl, a, overlay, light);
        quad(pose, vc, ix0, iy0, oz0, ox0, iy0, iz0, ox0, iy1, iz0, ix0, iy1, oz0, cu0, cv1, cu0, cv0, -INV_SQRT2, 0, -INV_SQRT2, r, g, bl, a, overlay, light);

        // 8 corner bevel triangles (emitted as degenerate quads for QUADS mode)
        tri(pose, vc, ix1, iy1, oz1, ox1, iy1, iz1, ix1, oy1, iz1, cuM, cvM, INV_SQRT3, INV_SQRT3, INV_SQRT3, r, g, bl, a, overlay, light);
        tri(pose, vc, ox0, iy1, iz1, ix0, iy1, oz1, ix0, oy1, iz1, cuM, cvM, -INV_SQRT3, INV_SQRT3, INV_SQRT3, r, g, bl, a, overlay, light);
        tri(pose, vc, ox1, iy1, iz0, ix1, iy1, oz0, ix1, oy1, iz0, cuM, cvM, INV_SQRT3, INV_SQRT3, -INV_SQRT3, r, g, bl, a, overlay, light);
        tri(pose, vc, ix0, iy1, oz0, ox0, iy1, iz0, ix0, oy1, iz0, cuM, cvM, -INV_SQRT3, INV_SQRT3, -INV_SQRT3, r, g, bl, a, overlay, light);

        tri(pose, vc, ox1, iy0, iz1, ix1, iy0, oz1, ix1, oy0, iz1, cuM, cvM, INV_SQRT3, -INV_SQRT3, INV_SQRT3, r, g, bl, a, overlay, light);
        tri(pose, vc, ix0, iy0, oz1, ox0, iy0, iz1, ix0, oy0, iz1, cuM, cvM, -INV_SQRT3, -INV_SQRT3, INV_SQRT3, r, g, bl, a, overlay, light);
        tri(pose, vc, ix1, iy0, oz0, ox1, iy0, iz0, ix1, oy0, iz0, cuM, cvM, INV_SQRT3, -INV_SQRT3, -INV_SQRT3, r, g, bl, a, overlay, light);
        tri(pose, vc, ox0, iy0, iz0, ix0, iy0, oz0, ix0, oy0, iz0, cuM, cvM, -INV_SQRT3, -INV_SQRT3, -INV_SQRT3, r, g, bl, a, overlay, light);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer vc,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz,
                             int r, int g, int b, int a, int overlay, int light) {
        Matrix4f m = pose.pose();
        Matrix3f nm = pose.normal();
        Vector3f n = new Vector3f(nx, ny, nz).mul(nm).normalize();
        vtx(vc, m, x0, y0, z0, u0, v0, n, r, g, b, a, overlay, light);
        vtx(vc, m, x1, y1, z1, u1, v0, n, r, g, b, a, overlay, light);
        vtx(vc, m, x2, y2, z2, u1, v1, n, r, g, b, a, overlay, light);
        vtx(vc, m, x3, y3, z3, u0, v1, n, r, g, b, a, overlay, light);
    }

    private static void tri(PoseStack.Pose pose, VertexConsumer vc,
                            float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2,
                            float u, float v, float nx, float ny, float nz,
                            int r, int g, int b, int a, int overlay, int light) {
        Matrix4f m = pose.pose();
        Matrix3f nm = pose.normal();
        Vector3f n = new Vector3f(nx, ny, nz).mul(nm).normalize();
        vtx(vc, m, x0, y0, z0, u, v, n, r, g, b, a, overlay, light);
        vtx(vc, m, x1, y1, z1, u, v, n, r, g, b, a, overlay, light);
        vtx(vc, m, x2, y2, z2, u, v, n, r, g, b, a, overlay, light);
        vtx(vc, m, x2, y2, z2, u, v, n, r, g, b, a, overlay, light);
    }

    private static void vtx(VertexConsumer vc, Matrix4f m, float x, float y, float z,
                            float u, float v, Vector3f n, int r, int g, int b, int a, int overlay, int light) {
        Vector4f p = new Vector4f(x, y, z, 1.0f).mul(m);
        vc.vertex(p.x, p.y, p.z, r / 255f, g / 255f, b / 255f, a / 255f, u, v, overlay, light, n.x, n.y, n.z);
    }
}
