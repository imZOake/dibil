package com.robloxanimation.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.robloxanimation.anim.Choreography;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormat;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Self-contained particle, shockwave and motion-trail system drawn inside the private scene. */
public final class FxSystem {
    private static final class P {
        float x, y, z, vx, vy, vz, life, max, size, gravity, drag, r, g, b, a;
        boolean additive, grow;
    }

    private final List<P> ps = new ArrayList<>();
    private final List<float[]> rings = new ArrayList<>();   // x,y,z,age,dur,maxR
    private final List<float[]> trail = new ArrayList<>();   // x,y,z,age
    private final Random rnd = new Random(7);
    private float ambientAcc = 0f;

    public void clear() { ps.clear(); rings.clear(); trail.clear(); ambientAcc = 0f; }

    private float rf(float a, float b) { return a + rnd.nextFloat() * (b - a); }

    private P add(float x, float y, float z) {
        P p = new P(); p.x = x; p.y = y; p.z = z; ps.add(p); return p;
    }

    public void dust(float x, float y, float z, int n) {
        for (int i = 0; i < n; i++) {
            P p = add(x + rf(-.2f, .2f), y, z + rf(-.2f, .2f));
            double a = rnd.nextDouble() * Math.PI * 2; float s = rf(0.6f, 2.2f);
            p.vx = (float) Math.cos(a) * s; p.vz = (float) Math.sin(a) * s; p.vy = rf(0.3f, 1.4f);
            p.max = p.life = rf(0.7f, 1.4f); p.size = rf(0.18f, 0.4f); p.gravity = -0.2f; p.drag = 2.2f;
            p.r = 0.86f; p.g = 0.80f; p.b = 0.64f; p.a = 0.55f; p.grow = true;
        }
    }

    public void sparks(float x, float y, float z, int n) {
        for (int i = 0; i < n; i++) {
            P p = add(x, y, z);
            double a = rnd.nextDouble() * Math.PI * 2, e = rnd.nextDouble() * Math.PI - Math.PI / 2;
            float s = rf(3f, 9f);
            p.vx = (float) (Math.cos(a) * Math.cos(e)) * s; p.vy = (float) Math.sin(e) * s; p.vz = (float) (Math.sin(a) * Math.cos(e)) * s;
            p.max = p.life = rf(0.35f, 0.8f); p.size = rf(0.05f, 0.11f); p.gravity = 9f; p.drag = 0.8f;
            p.r = 1f; p.g = rf(0.75f, 0.95f); p.b = 0.45f; p.a = 1f; p.additive = true;
        }
    }

    public void shards(float x, float y, float z, int n) {
        for (int i = 0; i < n; i++) {
            P p = add(x + rf(-.3f, .3f), y + rf(-.3f, .3f), z + rf(-.3f, .3f));
            double a = rnd.nextDouble() * Math.PI * 2, e = rnd.nextDouble() * Math.PI - Math.PI / 2;
            float s = rf(2f, 7f);
            p.vx = (float) (Math.cos(a) * Math.cos(e)) * s; p.vy = (float) Math.sin(e) * s + 1.5f; p.vz = (float) (Math.sin(a) * Math.cos(e)) * s;
            p.max = p.life = rf(0.9f, 1.5f); p.size = rf(0.07f, 0.16f); p.gravity = 8f; p.drag = 0.3f;
            boolean dark = rnd.nextBoolean();
            p.r = p.g = p.b = dark ? 0.12f : 0.95f; p.a = 0.95f;
        }
    }

    public void ring(float x, float y, float z, float maxR, float dur) { rings.add(new float[]{x, y, z, 0f, dur, maxR}); }

    public void fire(Choreography.FxEvent e) {
        switch (e.kind()) {
            case DUST -> dust(e.x(), e.y(), e.z(), 28);
            case SPARKS -> sparks(e.x(), e.y(), e.z(), 60);
            case SHARDS -> shards(e.x(), e.y(), e.z(), 70);
            case RING -> ring(e.x(), e.y(), e.z(), 4.5f, 0.7f);
            default -> { }
        }
    }

    public void update(float dt, boolean ballVisible, float bx, float by, float bz) {
        // ambient pollen / specks
        ambientAcc += dt * 14f;
        while (ambientAcc >= 1f) {
            ambientAcc -= 1f;
            P p = add(rf(-9f, 9f), rf(0.2f, 4f), rf(-8f, 8f));
            p.vx = rf(-0.15f, 0.25f); p.vy = rf(0f, 0.12f); p.vz = rf(-0.15f, 0.15f);
            p.max = p.life = rf(3f, 6f); p.size = rf(0.025f, 0.05f); p.gravity = 0; p.drag = 0;
            p.r = 1f; p.g = 0.98f; p.b = 0.8f; p.a = 0.55f; p.additive = true;
        }
        for (int i = ps.size() - 1; i >= 0; i--) {
            P p = ps.get(i);
            p.life -= dt;
            if (p.life <= 0) { ps.remove(i); continue; }
            p.vy -= p.gravity * dt;
            float k = Math.max(0f, 1f - p.drag * dt);
            p.vx *= k; p.vz *= k; if (p.drag > 0) p.vy *= k;
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt;
            if (p.gravity > 0 && p.y < 0.03f) { p.y = 0.03f; p.vy *= -0.3f; p.vx *= 0.6f; p.vz *= 0.6f; }
        }
        for (int i = rings.size() - 1; i >= 0; i--) {
            float[] r = rings.get(i); r[3] += dt;
            if (r[3] >= r[4]) rings.remove(i);
        }
        for (int i = trail.size() - 1; i >= 0; i--) {
            float[] t = trail.get(i); t[3] += dt;
            if (t[3] > 0.35f) trail.remove(i);
        }
        if (ballVisible) {
            if (trail.isEmpty()) trail.add(new float[]{bx, by, bz, 0});
            else {
                float[] last = trail.get(trail.size() - 1);
                float dx = bx - last[0], dy = by - last[1], dz = bz - last[2];
                if (dx * dx + dy * dy + dz * dz > 0.0025f) trail.add(new float[]{bx, by, bz, 0});
            }
        }
    }

    public void render(Matrix4f view, float ex, float ey, float ez) {
        float rx = view.m00(), ry = view.m10(), rz = view.m20();
        float ux = view.m01(), uy = view.m11(), uz = view.m21();

        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        // ---- normal alpha pass: dust, shards
        RenderSystem.defaultBlendFunc();
        BufferBuilder b = Draw.begin(VertexFormat.DrawMode.TRIANGLES);
        for (P p : ps) if (!p.additive) glow(b, view, p, rx, ry, rz, ux, uy, uz, 0.9f);
        Draw.finish(b);

        // ---- additive pass: sparks, pollen, rings, trail
        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        b = Draw.begin(VertexFormat.DrawMode.TRIANGLES);
        for (P p : ps) if (p.additive) glow(b, view, p, rx, ry, rz, ux, uy, uz, 0.0f);
        for (float[] r : rings) ringMesh(b, view, r);
        trailMesh(b, view, ex, ey, ez);
        Draw.finish(b);

        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
    }

    private void glow(BufferBuilder b, Matrix4f m, P p, float rx, float ry, float rz, float ux, float uy, float uz, float rimAlpha) {
        float f = 1f - p.life / p.max;
        float size = p.size * (p.grow ? 1f + 1.2f * f : 1f);
        float a = p.a * (1f - f) * (p.additive ? 1f : 1f);
        int n = 6;
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            float c0 = (float) Math.cos(a0) * size, s0 = (float) Math.sin(a0) * size;
            float c1 = (float) Math.cos(a1) * size, s1 = (float) Math.sin(a1) * size;
            Draw.v(b, m, p.x, p.y, p.z, p.r, p.g, p.b, a);
            Draw.v(b, m, p.x + rx * c0 + ux * s0, p.y + ry * c0 + uy * s0, p.z + rz * c0 + uz * s0, p.r, p.g, p.b, a * rimAlpha);
            Draw.v(b, m, p.x + rx * c1 + ux * s1, p.y + ry * c1 + uy * s1, p.z + rz * c1 + uz * s1, p.r, p.g, p.b, a * rimAlpha);
        }
    }

    private void ringMesh(BufferBuilder b, Matrix4f m, float[] r) {
        float f = r[3] / r[4];
        float radius = r[5] * (1f - (1f - f) * (1f - f));
        float width = 0.10f + 0.35f * (1f - f);
        float a = (1f - f) * 0.9f;
        int n = 40;
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float ri = Math.max(0f, radius - width), ro = radius + width * 0.4f;
            Draw.v(b, m, r[0] + c0 * ri, r[1], r[2] + s0 * ri, 1f, 0.95f, 0.7f, 0f);
            Draw.v(b, m, r[0] + c0 * radius, r[1], r[2] + s0 * radius, 1f, 0.95f, 0.7f, a);
            Draw.v(b, m, r[0] + c1 * radius, r[1], r[2] + s1 * radius, 1f, 0.95f, 0.7f, a);
            Draw.v(b, m, r[0] + c0 * ri, r[1], r[2] + s0 * ri, 1f, 0.95f, 0.7f, 0f);
            Draw.v(b, m, r[0] + c1 * radius, r[1], r[2] + s1 * radius, 1f, 0.95f, 0.7f, a);
            Draw.v(b, m, r[0] + c1 * ri, r[1], r[2] + s1 * ri, 1f, 0.95f, 0.7f, 0f);
            Draw.v(b, m, r[0] + c0 * radius, r[1], r[2] + s0 * radius, 1f, 0.95f, 0.7f, a);
            Draw.v(b, m, r[0] + c0 * ro, r[1], r[2] + s0 * ro, 1f, 0.95f, 0.7f, 0f);
            Draw.v(b, m, r[0] + c1 * ro, r[1], r[2] + s1 * ro, 1f, 0.95f, 0.7f, 0f);
            Draw.v(b, m, r[0] + c0 * radius, r[1], r[2] + s0 * radius, 1f, 0.95f, 0.7f, a);
            Draw.v(b, m, r[0] + c1 * ro, r[1], r[2] + s1 * ro, 1f, 0.95f, 0.7f, 0f);
            Draw.v(b, m, r[0] + c1 * radius, r[1], r[2] + s1 * radius, 1f, 0.95f, 0.7f, a);
        }
    }

    private void trailMesh(BufferBuilder b, Matrix4f m, float ex, float ey, float ez) {
        for (int i = 0; i + 1 < trail.size(); i++) {
            float[] p = trail.get(i), q = trail.get(i + 1);
            float dx = q[0] - p[0], dy = q[1] - p[1], dz = q[2] - p[2];
            float vx = p[0] - ex, vy = p[1] - ey, vz = p[2] - ez;
            // side = dir x viewDir
            float sx = dy * vz - dz * vy, sy = dz * vx - dx * vz, sz = dx * vy - dy * vx;
            float len = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (len < 1e-5f) continue;
            sx /= len; sy /= len; sz /= len;
            float w0 = 0.26f * (1f - p[3] / 0.35f), w1 = 0.26f * (1f - q[3] / 0.35f);
            float a0 = 0.7f * (1f - p[3] / 0.35f), a1 = 0.7f * (1f - q[3] / 0.35f);
            Draw.v(b, m, p[0] - sx * w0, p[1] - sy * w0, p[2] - sz * w0, 0.75f, 0.9f, 1f, 0f);
            Draw.v(b, m, p[0], p[1], p[2], 1f, 1f, 1f, a0);
            Draw.v(b, m, q[0], q[1], q[2], 1f, 1f, 1f, a1);
            Draw.v(b, m, p[0] - sx * w0, p[1] - sy * w0, p[2] - sz * w0, 0.75f, 0.9f, 1f, 0f);
            Draw.v(b, m, q[0], q[1], q[2], 1f, 1f, 1f, a1);
            Draw.v(b, m, q[0] - sx * w1, q[1] - sy * w1, q[2] - sz * w1, 0.75f, 0.9f, 1f, 0f);
            Draw.v(b, m, p[0] + sx * w0, p[1] + sy * w0, p[2] + sz * w0, 0.75f, 0.9f, 1f, 0f);
            Draw.v(b, m, p[0], p[1], p[2], 1f, 1f, 1f, a0);
            Draw.v(b, m, q[0], q[1], q[2], 1f, 1f, 1f, a1);
            Draw.v(b, m, p[0] + sx * w0, p[1] + sy * w0, p[2] + sz * w0, 0.75f, 0.9f, 1f, 0f);
            Draw.v(b, m, q[0], q[1], q[2], 1f, 1f, 1f, a1);
            Draw.v(b, m, q[0] + sx * w1, q[1] + sy * w1, q[2] + sz * w1, 0.75f, 0.9f, 1f, 0f);
        }
    }
}
