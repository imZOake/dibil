package com.robloxanimation.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

/** Small immediate-mode helpers for flat-colour geometry (position + colour vertex format). */
public final class Draw {
    private Draw() {}

    public static BufferBuilder begin(VertexFormat.DrawMode mode) {
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        return Tessellator.getInstance().begin(mode, VertexFormats.POSITION_COLOR);
    }

    /** Ends and draws the buffer. Safe to call even when nothing was added. */
    public static void finish(BufferBuilder b) {
        BuiltBuffer built = b.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    public static void v(BufferBuilder b, Matrix4f m, float x, float y, float z, float r, float g, float bl, float a) {
        b.vertex(m, x, y, z).color(r, g, bl, a);
    }

    public static void quad(BufferBuilder b, Matrix4f m,
                            float x1, float y1, float z1, float x2, float y2, float z2,
                            float x3, float y3, float z3, float x4, float y4, float z4,
                            float r, float g, float bl, float a) {
        v(b, m, x1, y1, z1, r, g, bl, a);
        v(b, m, x2, y2, z2, r, g, bl, a);
        v(b, m, x3, y3, z3, r, g, bl, a);
        v(b, m, x4, y4, z4, r, g, bl, a);
    }

    /** Axis-aligned shaded box (QUADS mode). */
    public static void box(BufferBuilder b, Matrix4f m, float x1, float y1, float z1, float x2, float y2, float z2,
                           float r, float g, float bl, float a) {
        quad(b, m, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, r, g, bl, a);
        quad(b, m, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r * .5f, g * .5f, bl * .5f, a);
        quad(b, m, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, r * .8f, g * .8f, bl * .8f, a);
        quad(b, m, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r * .8f, g * .8f, bl * .8f, a);
        quad(b, m, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r * .6f, g * .6f, bl * .6f, a);
        quad(b, m, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, r * .6f, g * .6f, bl * .6f, a);
    }

    /** Flat disc on the ground (TRIANGLES mode), alpha fades towards the rim by rimAlpha. */
    public static void groundDisc(BufferBuilder b, Matrix4f m, float cx, float y, float cz, float rx, float rz,
                                  float r, float g, float bl, float a, float rimAlpha) {
        int n = 20;
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            v(b, m, cx, y, cz, r, g, bl, a);
            v(b, m, cx + (float) Math.cos(a0) * rx, y, cz + (float) Math.sin(a0) * rz, r, g, bl, rimAlpha);
            v(b, m, cx + (float) Math.cos(a1) * rx, y, cz + (float) Math.sin(a1) * rz, r, g, bl, rimAlpha);
        }
    }
}
