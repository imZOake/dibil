package com.robloxanimation.render;

import com.robloxanimation.anim.Pose;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Renders the player's own skin on a freely posable vanilla player model. */
public final class ActorRenderer {
    private static PlayerEntityModel<AbstractClientPlayerEntity> wide, slim;
    private static float[][] wideDef, slimDef;

    private ActorRenderer() {}

    public static void reset() { wide = null; slim = null; }

    private static float[][] pivots(PlayerEntityModel<AbstractClientPlayerEntity> m) {
        ModelPart[] parts = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        float[][] d = new float[6][3];
        for (int i = 0; i < 6; i++) { d[i][0] = parts[i].pivotX; d[i][1] = parts[i].pivotY; d[i][2] = parts[i].pivotZ; }
        return d;
    }

    /** @param color ARGB multiplier, 0xFFFFFFFF = normal skin, 0xFF000000 = silhouette */
    public static void render(MinecraftClient mc, Matrix4f view, float[] p, int color, VertexConsumerProvider.Immediate vcp) {
        AbstractClientPlayerEntity player = mc.player;
        if (player == null) return;
        SkinTextures skin = player.getSkinTextures();
        boolean isSlim = skin.model() == SkinTextures.Model.SLIM;
        Identifier tex = skin.texture();

        if (isSlim && slim == null) {
            slim = new PlayerEntityModel<>(mc.getEntityModelLoader().getModelPart(EntityModelLayers.PLAYER_SLIM), true);
            slimDef = pivots(slim);
        } else if (!isSlim && wide == null) {
            wide = new PlayerEntityModel<>(mc.getEntityModelLoader().getModelPart(EntityModelLayers.PLAYER), false);
            wideDef = pivots(wide);
        }
        PlayerEntityModel<AbstractClientPlayerEntity> model = isSlim ? slim : wide;
        float[][] def = isSlim ? slimDef : wideDef;

        ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        int[] base = {Pose.HEAD, Pose.BODY, Pose.RARM, Pose.LARM, Pose.RLEG, Pose.LLEG};
        for (int i = 0; i < 6; i++) {
            ModelPart mp = parts[i];
            int b = base[i];
            mp.pitch = (float) Math.toRadians(p[b]);
            mp.yaw = (float) Math.toRadians(p[b + 1]);
            mp.roll = (float) Math.toRadians(p[b + 2]);
            mp.pivotX = def[i][0] + p[b + 3];
            mp.pivotY = def[i][1] + p[b + 4];
            mp.pivotZ = def[i][2] + p[b + 5];
        }
        model.hat.copyTransform(model.head);
        model.jacket.copyTransform(model.body);
        model.rightSleeve.copyTransform(model.rightArm);
        model.leftSleeve.copyTransform(model.leftArm);
        model.rightPants.copyTransform(model.rightLeg);
        model.leftPants.copyTransform(model.leftLeg);
        model.setVisible(true);

        float s = p[6];
        MatrixStack ms = new MatrixStack();
        ms.multiplyPositionMatrix(view);
        ms.peek().getNormalMatrix().set(new Matrix3f(view));
        ms.translate(p[0], p[1], p[2]);
        ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - p[3]));
        ms.translate(0, 0.75f * s, 0);
        ms.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(p[5]));
        ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-p[4]));
        ms.translate(0, -0.75f * s, 0);
        ms.scale(-s, -s, s);
        ms.translate(0, -1.501f, 0);

        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucent(tex));
        model.render(ms, vc, 15728880, OverlayTexture.DEFAULT_UV, color);
        vcp.draw();
    }
}
