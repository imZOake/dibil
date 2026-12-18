package com.robloxanimation.render;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.robloxanimation.anim.Choreography;
import com.robloxanimation.anim.Pose;
import com.robloxanimation.client.CinematicController;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexSorter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;

import java.util.Random;

/**
 * Draws the whole private cinematic scene on top of (and instead of) the real world each frame,
 * using the cinematic camera. The real world is never touched.
 */
public final class CinematicRenderer {
    private static final FxSystem FX = new FxSystem();
    private static float lastT = -1f;
    private static float flash = 0f;
    private static final float[] POSE = new float[Pose.SIZE];
    private static final float[] CAM = new float[8];
    private static final float[] BALL = new float[8];

    private CinematicRenderer() {}

    public static void reset() {
        lastT = -1f; flash = 0f; FX.clear(); ActorRenderer.reset(); StageRenderer.clearCache();
    }

    public static void render(WorldRenderContext ctx) {
        if (!CinematicController.isPlaying()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;

        float t = (float) Choreography.timelineTime(CinematicController.getRealSeconds());
        float dt = lastT < 0 ? 0f : Math.max(0f, t - lastT);

        Choreography.POSE.eval(t, POSE);
        Choreography.CAMERA.eval(t, CAM);
        Choreography.BALL.eval(t, BALL);
        boolean ballVisible = BALL[7] > 0.5f;

        // fire one-shot events passed since the last frame
        for (Choreography.FxEvent e : Choreography.FX) {
            if (e.t() > lastT && e.t() <= t) {
                FX.fire(e);
                if (e.kind() == Choreography.Fx.FLASH) flash = 1f;
                playSound(mc, e.kind());
            }
        }
        FX.update(dt, ballVisible, BALL[0], BALL[1], BALL[2]);
        flash = Math.max(0f, flash - dt * 5f);
        lastT = t;

        Choreography.Impact impact = null;
        for (Choreography.Impact i : Choreography.IMPACTS) if (t >= i.start() && t < i.end()) impact = i;

        int w = mc.getWindow().getFramebufferWidth(), h = mc.getWindow().getFramebufferHeight();
        float aspect = (float) w / Math.max(1, h);

        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(CAM[7]), aspect, 0.05f, 400f);
        Matrix4f view = new Matrix4f().rotateZ((float) Math.toRadians(CAM[6]))
                .lookAt(CAM[0], CAM[1], CAM[2], CAM[3], CAM[4], CAM[5], 0, 1, 0);

        RenderSystem.setProjectionMatrix(proj, VertexSorter.BY_DISTANCE);
        Matrix4fStack mv = RenderSystem.getModelViewStack();
        mv.pushMatrix();
        mv.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        RenderSystem.setShaderFogEnd(Float.MAX_VALUE);

        boolean silhouette = impact != null && impact.type() != Choreography.ImpactType.FLASH && impact.type() != Choreography.ImpactType.INVERT;
        float[] bg = {0, 0, 0};
        if (impact != null) {
            switch (impact.type()) {
                case WHITE -> bg = new float[]{1, 1, 1};
                case BLACK -> bg = new float[]{0.02f, 0.02f, 0.02f};
                case YELLOW -> bg = new float[]{1f, 0.85f, 0.1f};
                default -> { }
            }
        }
        RenderSystem.clearColor(bg[0], bg[1], bg[2], 1f);
        RenderSystem.clear(GlConst.GL_COLOR_BUFFER_BIT | GlConst.GL_DEPTH_BUFFER_BIT, MinecraftClient.IS_SYSTEM_MAC);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();

        VertexConsumerProvider.Immediate vcp = mc.getBufferBuilders().getEntityVertexConsumers();
        float charAlphaShadow = 0.35f / (1f + Math.max(0f, POSE[1]) * 0.8f);

        if (!silhouette) {
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            StageRenderer.drawSky(view, CAM[0], CAM[1], CAM[2]);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            StageRenderer.drawFarGround(view);
            StageRenderer.drawWorld(view);
            RenderSystem.depthMask(false);
            StageRenderer.drawShadow(view, POSE[0], POSE[2], 0.55f * POSE[6], 0.55f * POSE[6], charAlphaShadow);
            if (ballVisible) {
                float bs = 1f / (1f + Math.max(0f, BALL[1] - BALL[5]) * 0.6f);
                StageRenderer.drawShadow(view, BALL[0], BALL[2], BALL[5] * 1.1f, BALL[5] * 1.1f, 0.35f * bs);
            }
            RenderSystem.depthMask(true);
        }

        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);

        // prop: pistol + gold "LEFT DIRECT" plate (3.0 - 4.25 s)
        if (!silhouette && t >= 3.0f && t < 4.25f) drawProp(mc, view, t, vcp);

        // actor
        ActorRenderer.render(mc, view, POSE, silhouette ? 0xFF000000 : 0xFFFFFFFF, vcp);

        // ball
        if (ballVisible) {
            BallRenderer.draw(view, BALL[0], BALL[1], BALL[2], BALL[5], BALL[3], BALL[4], BALL[6], silhouette ? 0f : -1f);
        }

        if (!silhouette) FX.render(view, CAM[0], CAM[1], CAM[2]);

        // ---------------- 2D overlay (screen space)
        Matrix4f ortho = new Matrix4f().setOrtho(0, w, h, 0, -10, 10);
        RenderSystem.setProjectionMatrix(ortho, VertexSorter.BY_Z);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Matrix4f id = new Matrix4f();

        if (silhouette) drawSpeedLines(id, w, h, t, impact.type() == Choreography.ImpactType.BLACK);

        if (impact != null && impact.type() == Choreography.ImpactType.INVERT) {
            RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.ONE_MINUS_DST_COLOR, GlStateManager.DstFactor.ZERO,
                    GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ZERO);
            BufferBuilder b = Draw.begin(VertexFormat.DrawMode.QUADS);
            Draw.quad(b, id, 0, 0, 0, 0, h, 0, w, h, 0, w, 0, 0, 1, 1, 1, 1);
            Draw.finish(b);
            RenderSystem.defaultBlendFunc();
        }
        if (flash > 0.01f) {
            BufferBuilder b = Draw.begin(VertexFormat.DrawMode.QUADS);
            Draw.quad(b, id, 0, 0, 0, 0, h, 0, w, h, 0, w, 0, 0, 1, 1, 1, flash * 0.85f);
            Draw.finish(b);
        }
        // cinematic letterbox bars
        float bar = h * 0.085f;
        BufferBuilder bb = Draw.begin(VertexFormat.DrawMode.QUADS);
        Draw.quad(bb, id, 0, 0, 0, 0, bar, 0, w, bar, 0, w, 0, 0, 0, 0, 0, 1);
        Draw.quad(bb, id, 0, h - bar, 0, 0, h, 0, w, h, 0, w, h - bar, 0, 0, 0, 0, 1);
        Draw.finish(bb);

        // restore state
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        mv.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void drawSpeedLines(Matrix4f id, int w, int h, float t, boolean whiteLines) {
        Random r = new Random((long) (t * 60f) * 7919L);
        float cx = w / 2f, cy = h / 2f, maxR = (float) Math.sqrt(cx * cx + cy * cy) * 1.1f;
        float c = whiteLines ? 1f : 0f;
        BufferBuilder b = Draw.begin(VertexFormat.DrawMode.TRIANGLES);
        for (int i = 0; i < 90; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            float inner = maxR * (0.25f + r.nextFloat() * 0.35f);
            float half = (float) (0.004 + r.nextDouble() * 0.012);
            float x0 = cx + (float) Math.cos(a) * inner, y0 = cy + (float) Math.sin(a) * inner;
            float x1 = cx + (float) Math.cos(a - half) * maxR, y1 = cy + (float) Math.sin(a - half) * maxR;
            float x2 = cx + (float) Math.cos(a + half) * maxR, y2 = cy + (float) Math.sin(a + half) * maxR;
            Draw.v(b, id, x0, y0, 0, c, c, c, 0.9f);
            Draw.v(b, id, x1, y1, 0, c, c, c, 0.9f);
            Draw.v(b, id, x2, y2, 0, c, c, c, 0.9f);
        }
        Draw.finish(b);
    }

    private static void drawProp(MinecraftClient mc, Matrix4f view, float t, VertexConsumerProvider.Immediate vcp) {
        float bob = (float) Math.sin(t * 5f) * 0.04f;
        float px = -1.3f, py = 0.8f + bob, pz = 0.3f;
        BufferBuilder b = Draw.begin(VertexFormat.DrawMode.QUADS);
        // pistol: barrel, slide, grip
        Draw.box(b, view, px - 0.28f, py + 0.12f, pz - 0.05f, px + 0.28f, py + 0.28f, pz + 0.05f, 0.08f, 0.08f, 0.09f, 1f);
        Draw.box(b, view, px - 0.28f, py + 0.05f, pz - 0.04f, px + 0.12f, py + 0.12f, pz + 0.04f, 0.15f, 0.15f, 0.17f, 1f);
        Draw.box(b, view, px - 0.1f, py - 0.2f, pz - 0.04f, px + 0.04f, py + 0.05f, pz + 0.04f, 0.10f, 0.10f, 0.12f, 1f);
        // shell casing above
        Draw.box(b, view, px - 0.04f, py + 0.5f + bob, pz - 0.04f, px + 0.04f, py + 0.62f + bob, pz + 0.04f, 0.55f, 0.35f, 0.15f, 1f);
        // gold plate
        float gx = px - 0.5f, gy = py - 0.75f, gz = pz;
        Draw.box(b, view, gx, gy, gz - 0.03f, gx + 1.3f, gy + 0.4f, gz + 0.03f, 0.95f, 0.75f, 0.2f, 1f);
        Draw.finish(b);

        // text on the plate, billboarded to the camera
        Quaternionf q = view.getNormalizedRotation(new Quaternionf()).conjugate();
        net.minecraft.client.util.math.MatrixStack ms = new net.minecraft.client.util.math.MatrixStack();
        ms.multiplyPositionMatrix(view);
        ms.translate(gx + 0.65f, gy + 0.2f, gz + 0.05f);
        ms.multiply(q);
        float sc = 0.0125f;
        ms.scale(-sc, -sc, sc);
        String text = "LEFT DIRECT";
        float tw = mc.textRenderer.getWidth(text);
        mc.textRenderer.draw(text, -tw / 2f, -4f, 0xFF3A2400, false, ms.peek().getPositionMatrix(), vcp,
                TextRenderer.TextLayerType.NORMAL, 0, 15728880);
        vcp.draw();
    }

    private static void playSound(MinecraftClient mc, Choreography.Fx kind) {
        SoundEvent s = null; float pitch = 1f, vol = 0.8f;
        switch (kind) {
            case S_CRACK -> { s = SoundEvents.BLOCK_GLASS_BREAK; pitch = 0.9f; }
            case S_KICK -> { s = SoundEvents.ENTITY_PLAYER_ATTACK_STRONG; pitch = 0.7f; vol = 1f; }
            case S_WHOOSH -> { s = SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP; pitch = 1.2f; vol = 0.6f; }
            case S_LAND -> { s = SoundEvents.BLOCK_GRASS_BREAK; pitch = 0.8f; }
            default -> { }
        }
        if (s != null) mc.getSoundManager().play(PositionedSoundInstance.master(s, pitch, vol));
    }
}
