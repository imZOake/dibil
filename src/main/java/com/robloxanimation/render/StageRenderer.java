package com.robloxanimation.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The temporary backyard. It is a private list of boxes drawn with vanilla block textures in our own
 * render pass; nothing is ever placed in the real world.
 */
public final class StageRenderer {
    private static final class Box {
        float x1, y1, z1, x2, y2, z2;
        String top, side, bottom;
        float r = 1, g = 1, b = 1, a = 1;
        boolean topOnly;
    }
    private static final class Cross { float x, y, z, size; String sprite; }

    private static final List<Box> BOXES = new ArrayList<>();
    private static final List<Cross> CROSSES = new ArrayList<>();
    private static final Map<String, Sprite> SPRITES = new HashMap<>();

    static { build(); }

    private static Box box(float x1, float y1, float z1, float x2, float y2, float z2,
                           String top, String side, String bottom, float r, float g, float b) {
        Box o = new Box();
        o.x1 = x1; o.y1 = y1; o.z1 = z1; o.x2 = x2; o.y2 = y2; o.z2 = z2;
        o.top = top; o.side = side; o.bottom = bottom; o.r = r; o.g = g; o.b = b;
        BOXES.add(o);
        return o;
    }
    private static Box box(float x1, float y1, float z1, float x2, float y2, float z2, String all, float r, float g, float b) {
        return box(x1, y1, z1, x2, y2, z2, all, all, all, r, g, b);
    }

    private static void tree(float x, float z, float height) {
        box(x - 0.5f, 0, z - 0.5f, x + 0.5f, height, z + 0.5f, "oak_log_top", "oak_log", "oak_log_top", 1, 1, 1);
        float lr = 0.40f, lg = 0.68f, lb = 0.22f;
        box(x - 2.5f, height - 2, z - 2.5f, x + 2.5f, height, z + 2.5f, "oak_leaves", lr, lg, lb);
        box(x - 1.5f, height, z - 1.5f, x + 1.5f, height + 1.5f, z + 1.5f, "oak_leaves", lr * .95f, lg * .95f, lb);
        box(x - 0.5f, height + 1.5f, z - 0.5f, x + 0.5f, height + 2.2f, z + 0.5f, "oak_leaves", lr, lg, lb);
    }

    private static void bush(float x, float z) {
        box(x - 0.7f, 0, z - 0.7f, x + 0.7f, 1.1f, z + 0.7f, "oak_leaves", 0.35f, 0.62f, 0.20f);
    }

    private static void flower(float x, float z, String name) {
        Cross c = new Cross();
        c.x = x; c.y = 0.1f; c.z = z; c.size = 0.8f; c.sprite = name;
        CROSSES.add(c);
    }

    private static void build() {
        // ground
        Box ground = box(-22, -1, -20, 22, 0, 26, "grass_block_top", "dirt", "dirt", 0.50f, 0.78f, 0.30f);
        ground.topOnly = true;
        // stone path to the door
        Box path = box(-1, 0.0f, 3, 1, 0.02f, 10, "dirt_path_top", "dirt_path_side", "dirt", 1, 1, 1);
        path.topOnly = true;

        // house
        box(-9, 0, 10, 9, 5, 20, "white_concrete", 1, 1, 1);
        for (int k = 0; k < 5; k++) box(-9 + 2 * k, 5 + k, 9.5f, 9 - 2 * k, 6 + k, 20.5f, "dark_oak_planks", 1, 1, 1);
        box(4, 8, 14, 5.5f, 12, 15.5f, "bricks", 1, 1, 1);
        box(-1, 0, 9.9f, 1, 2.2f, 10.0f, "dark_oak_planks", 1, 1, 1);
        box(-6, 1.5f, 9.9f, -3, 3.5f, 10.0f, "glass", 0.8f, 0.9f, 1);
        box(3, 1.5f, 9.9f, 6, 3.5f, 10.0f, "glass", 0.8f, 0.9f, 1);
        box(-2, 0, 8.5f, 2, 0.3f, 10, "stone_bricks", 1, 1, 1);

        // fence (posts + two rails) around the yard
        for (int i = -16; i <= 16; i += 2) {
            fencePost(i, -16);
            fencePost(i, 24);
        }
        for (int i = -16; i <= 24; i += 2) {
            fencePost(-16, i);
            fencePost(16, i);
        }
        for (float h : new float[]{0.55f, 1.15f}) {
            box(-16, h, -16.08f, 16, h + 0.18f, -15.92f, "oak_planks", 1, 1, 1);
            box(-16, h, 23.92f, 16, h + 0.18f, 24.08f, "oak_planks", 1, 1, 1);
            box(-16.08f, h, -16, -15.92f, h + 0.18f, 24, "oak_planks", 1, 1, 1);
            box(15.92f, h, -16, 16.08f, h + 0.18f, 24, "oak_planks", 1, 1, 1);
        }

        // trees and bushes
        tree(-9, -9, 5); tree(10, -8, 6); tree(-12, 6, 5); tree(13, 3, 6); tree(-13, -2, 5);
        for (float bx = -14; bx <= 14; bx += 4.5f) bush(bx, -14.6f);
        bush(-8, 8.8f); bush(8, 8.8f); bush(-10.5f, 12); bush(10.5f, 12);

        // garden bed with flowers
        Box bed = box(-7, 0, -8, -2, 0.1f, -4, "farmland", "dirt", "dirt", 1, 1, 1);
        String[] fl = {"poppy", "dandelion", "blue_orchid", "allium", "azure_bluet", "cornflower"};
        int n = 0;
        for (float fx = -6.6f; fx < -2; fx += 0.9f)
            for (float fz = -7.6f; fz < -4; fz += 0.9f) flower(fx, fz, fl[(n++) % fl.length]);
        // wider meadow flowers
        flower(5, -5, "poppy"); flower(6.5f, -3, "dandelion"); flower(7.2f, -6, "cornflower"); flower(3.5f, -9, "allium");
        flower(-4, 3, "dandelion"); flower(-3, 5, "poppy"); flower(5, 6, "azure_bluet");

        // bench
        box(4, 0.4f, -3.0f, 7, 0.55f, -2.4f, "oak_planks", 1, 1, 1);
        box(4, 0.55f, -2.5f, 7, 1.1f, -2.4f, "oak_planks", 1, 1, 1);
        box(4.2f, 0, -2.9f, 4.4f, 0.4f, -2.5f, "oak_planks", 1, 1, 1);
        box(6.6f, 0, -2.9f, 6.8f, 0.4f, -2.5f, "oak_planks", 1, 1, 1);

        // flower pots near the door
        box(-3.2f, 0, 8.7f, -2.6f, 0.5f, 9.3f, "terracotta", 1, 1, 1);
        box(2.6f, 0, 8.7f, 3.2f, 0.5f, 9.3f, "terracotta", 1, 1, 1);
        flower(-2.9f, 9.0f, "poppy"); flower(2.9f, 9.0f, "dandelion");

        // clouds
        for (int i = 0; i < 6; i++) {
            float cx = -80 + i * 34, cz = -60 + (i % 3) * 40;
            Box c = box(cx, 55, cz, cx + 14, 57, cz + 7, "white_concrete", 1, 1, 1);
            c.a = 0.9f;
        }
    }

    private static void fencePost(float x, float z) {
        box(x - 0.12f, 0, z - 0.12f, x + 0.12f, 1.5f, z + 0.12f, "oak_planks", 1, 1, 1);
    }

    private static Sprite spr(String name) {
        return SPRITES.computeIfAbsent(name, n -> MinecraftClient.getInstance()
                .getSpriteAtlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).apply(Identifier.of("minecraft", "block/" + n)));
    }

    public static void clearCache() { SPRITES.clear(); }

    // ------------------------------------------------------------------ sky
    public static void drawSky(Matrix4f view, float ex, float ey, float ez) {
        BufferBuilder b = Draw.begin(VertexFormat.DrawMode.TRIANGLES);
        int rings = 12, segs = 28;
        float radius = 300f;
        for (int i = 0; i < rings; i++) {
            float e0 = (float) Math.toRadians(-15 + 105.0 * i / rings), e1 = (float) Math.toRadians(-15 + 105.0 * (i + 1) / rings);
            for (int j = 0; j < segs; j++) {
                float a0 = (float) (j * Math.PI * 2 / segs), a1 = (float) ((j + 1) * Math.PI * 2 / segs);
                float[] c0 = skyColour(e0), c1 = skyColour(e1);
                float[] p00 = dir(e0, a0, radius, ex, ey, ez), p01 = dir(e0, a1, radius, ex, ey, ez);
                float[] p10 = dir(e1, a0, radius, ex, ey, ez), p11 = dir(e1, a1, radius, ex, ey, ez);
                tri(b, view, p00, c0, p01, c0, p10, c1);
                tri(b, view, p01, c0, p11, c1, p10, c1);
            }
        }
        Draw.finish(b);
    }

    private static void tri(BufferBuilder b, Matrix4f m, float[] p, float[] c, float[] q, float[] d, float[] r, float[] e) {
        Draw.v(b, m, p[0], p[1], p[2], c[0], c[1], c[2], 1);
        Draw.v(b, m, q[0], q[1], q[2], d[0], d[1], d[2], 1);
        Draw.v(b, m, r[0], r[1], r[2], e[0], e[1], e[2], 1);
    }

    private static float[] dir(float el, float az, float r, float ex, float ey, float ez) {
        return new float[]{ex + (float) (Math.cos(el) * Math.cos(az)) * r, ey + (float) Math.sin(el) * r, ez + (float) (Math.cos(el) * Math.sin(az)) * r};
    }

    private static float[] skyColour(float el) {
        float f = (float) Math.pow(Math.max(0, Math.min(1, el / 1.2f)), 0.6);
        float[] hor = {0.68f, 0.84f, 0.97f}, top = {0.12f, 0.36f, 0.82f};
        return new float[]{hor[0] + (top[0] - hor[0]) * f, hor[1] + (top[1] - hor[1]) * f, hor[2] + (top[2] - hor[2]) * f};
    }

    public static void drawFarGround(Matrix4f view) {
        BufferBuilder b = Draw.begin(VertexFormat.DrawMode.QUADS);
        Draw.quad(b, view, -290, -0.03f, -290, -290, -0.03f, 290, 290, -0.03f, 290, 290, -0.03f, -290, 0.36f, 0.58f, 0.22f, 1);
        Draw.finish(b);
    }

    public static void drawShadow(Matrix4f view, float x, float z, float rx, float rz, float alpha) {
        BufferBuilder b = Draw.begin(VertexFormat.DrawMode.TRIANGLES);
        Draw.groundDisc(b, view, x, 0.03f, z, rx, rz, 0f, 0f, 0f, alpha, 0f);
        Draw.finish(b);
    }

    // ------------------------------------------------------------------ blocks
    public static void drawWorld(Matrix4f m) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
        RenderSystem.setShaderTexture(0, SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        for (Box o : BOXES) {
            Sprite st = spr(o.top), ss = spr(o.side), sb = spr(o.bottom);
            face(b, m, st, 1, o.y2, o.x1, o.x2, o.z1, o.z2, 1.0f, o);
            if (o.topOnly) continue;
            if (o.y1 > 0.01f) face(b, m, sb, 1, o.y1, o.x1, o.x2, o.z1, o.z2, 0.5f, o);
            face(b, m, ss, 2, o.z1, o.x1, o.x2, o.y1, o.y2, 0.8f, o);
            face(b, m, ss, 2, o.z2, o.x1, o.x2, o.y1, o.y2, 0.8f, o);
            face(b, m, ss, 0, o.x1, o.y1, o.y2, o.z1, o.z2, 0.6f, o);
            face(b, m, ss, 0, o.x2, o.y1, o.y2, o.z1, o.z2, 0.6f, o);
        }
        for (Cross c : CROSSES) {
            Sprite s = spr(c.sprite);
            float h = c.size, w = c.size * 0.5f;
            cq(b, m, s, c.x - w, c.y, c.z - w, c.x + w, c.y, c.z + w, h);
            cq(b, m, s, c.x - w, c.y, c.z + w, c.x + w, c.y, c.z - w, h);
        }
        BuiltBuffer built = b.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    private static void cq(BufferBuilder b, Matrix4f m, Sprite s, float xa, float y, float za, float xb, float yb, float zb, float h) {
        float u0 = s.getMinU(), u1 = s.getMaxU(), v0 = s.getMinV(), v1 = s.getMaxV();
        b.vertex(m, xa, y, za).texture(u0, v1).color(1f, 1f, 1f, 1f);
        b.vertex(m, xb, y, zb).texture(u1, v1).color(1f, 1f, 1f, 1f);
        b.vertex(m, xb, y + h, zb).texture(u1, v0).color(1f, 1f, 1f, 1f);
        b.vertex(m, xa, y + h, za).texture(u0, v0).color(1f, 1f, 1f, 1f);
    }

    /** axis 0: x fixed (a=y,c=z) ; axis 1: y fixed (a=x,c=z) ; axis 2: z fixed (a=x,c=y). Tiled in 1x1 cells. */
    private static void face(BufferBuilder b, Matrix4f m, Sprite s, int axis, float fixed,
                             float a1, float a2, float c1, float c2, float shade, Box o) {
        float r = o.r * shade, g = o.g * shade, bl = o.b * shade, al = o.a;
        float minU = s.getMinU(), maxU = s.getMaxU(), minV = s.getMinV(), maxV = s.getMaxV();
        for (float aa = a1; aa < a2 - 1e-4f; aa += 1f) {
            float wa = Math.min(1f, a2 - aa);
            for (float cc = c1; cc < c2 - 1e-4f; cc += 1f) {
                float wc = Math.min(1f, c2 - cc);
                float[][] pos = new float[4][];
                float[] uu = new float[4], vv = new float[4];
                float[] fa = {0, 1, 1, 0}, fc = {0, 0, 1, 1};
                float du = maxU - minU, dv = maxV - minV;
                for (int k = 0; k < 4; k++) {
                    float pa = aa + fa[k] * wa, pc = cc + fc[k] * wc;
                    pos[k] = axis == 0 ? new float[]{fixed, pa, pc} : axis == 1 ? new float[]{pa, fixed, pc} : new float[]{pa, pc, fixed};
                    if (axis == 0) { uu[k] = minU + du * wc * fc[k]; vv[k] = maxV - dv * wa * fa[k]; }
                    else if (axis == 1) { uu[k] = minU + du * wa * fa[k]; vv[k] = minV + dv * wc * fc[k]; }
                    else { uu[k] = minU + du * wa * fa[k]; vv[k] = maxV - dv * wc * fc[k]; }
                }
                for (int k = 0; k < 4; k++) b.vertex(m, pos[k][0], pos[k][1], pos[k][2]).texture(uu[k], vv[k]).color(r, g, bl, al);
            }
        }
    }
}
