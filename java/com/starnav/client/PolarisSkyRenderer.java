/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.systems.RenderSystem
 *  com.mojang.blaze3d.vertex.BufferBuilder
 *  com.mojang.blaze3d.vertex.BufferUploader
 *  com.mojang.blaze3d.vertex.DefaultVertexFormat
 *  com.mojang.blaze3d.vertex.MeshData
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.blaze3d.vertex.Tesselator
 *  com.mojang.blaze3d.vertex.VertexFormat$Mode
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.renderer.FogRenderer
 *  net.minecraft.client.renderer.GameRenderer
 *  net.minecraft.util.Mth
 *  net.neoforged.api.distmarker.Dist
 *  net.neoforged.bus.api.SubscribeEvent
 *  net.neoforged.fml.common.EventBusSubscriber
 *  net.neoforged.neoforge.client.event.RenderLevelStageEvent
 *  net.neoforged.neoforge.client.event.RenderLevelStageEvent$Stage
 *  org.joml.Matrix4f
 */
package com.starnav.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.starnav.NavMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

@EventBusSubscriber(modid="starnav", value={Dist.CLIENT})
public final class PolarisSkyRenderer {
    private static final float SKY_DIST = 100.0f;
    private static final float[][] STARS = new float[][]{{2.53f, 89.26f, 1.98f}, {17.537f, 86.59f, 4.36f}, {16.766f, 82.04f, 4.23f}, {15.734f, 77.79f, 4.95f}, {14.845f, 74.16f, 2.08f}, {15.345f, 71.83f, 3.05f}, {16.291f, 75.76f, 4.95f}, {11.062f, 61.75f, 1.79f}, {11.031f, 56.38f, 2.37f}, {11.897f, 53.69f, 2.44f}, {12.257f, 57.03f, 3.31f}, {12.9f, 55.96f, 1.77f}, {13.399f, 54.93f, 2.27f}, {13.792f, 49.31f, 1.86f}, {0.153f, 59.15f, 2.27f}, {0.675f, 56.54f, 2.24f}, {0.945f, 60.72f, 2.47f}, {1.43f, 60.24f, 2.68f}, {1.907f, 63.67f, 3.38f}, {5.919f, 7.41f, 0.42f}, {5.418f, 6.35f, 1.64f}, {5.533f, -0.3f, 2.23f}, {5.604f, -1.2f, 1.69f}, {5.679f, -1.94f, 1.77f}, {5.242f, -8.2f, 0.13f}, {5.796f, -9.67f, 2.09f}, {20.69f, 45.28f, 1.25f}, {20.371f, 40.26f, 2.23f}, {19.512f, 27.96f, 3.05f}, {20.77f, 33.97f, 2.48f}, {19.938f, 45.13f, 2.86f}, {18.616f, 38.78f, 0.03f}, {19.846f, 8.87f, 0.77f}, {6.752f, -16.72f, -1.46f}, {5.278f, 46.0f, 0.08f}, {14.261f, 19.18f, -0.05f}, {4.599f, 16.51f, 0.85f}, {7.655f, 5.22f, 0.34f}, {7.755f, 28.03f, 1.14f}, {7.577f, 31.89f, 1.59f}, {10.14f, 11.97f, 1.4f}};

    private PolarisSkyRenderer() {
    }

    @SubscribeEvent
    public static void onRenderSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !level.dimensionType().natural()) {
            return;
        }
        float starBrightness = level.getStarBrightness(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (starBrightness <= 0.05f) {
            return;
        }
        double playerZ = mc.gameRenderer.getMainCamera().getPosition().z;
        double latDeg = Mth.clamp((double)NavMath.latitudeDeg(playerZ), (double)-60.0, (double)88.0);
        float latRad = (float)Math.toRadians(latDeg);
        float sinLat = Mth.sin((float)latRad);
        float cosLat = Mth.cos((float)latRad);
        long dayTime = Math.floorMod(level.getDayTime(), 24000L);
        float lstDeg = (float)dayTime * 0.015f + 174.0f;
        float lstRad = (float)Math.toRadians(lstDeg);
        PoseStack poseStack = new PoseStack();
        poseStack.pushPose();
        poseStack.mulPose(event.getModelViewMatrix());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask((boolean)false);
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        FogRenderer.setupNoFog();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f matrix = poseStack.last().pose();
        Tesselator tesselator = Tesselator.getInstance();
        float[][] dirs = new float[STARS.length][];
        for (int i = 0; i < STARS.length; ++i) {
            dirs[i] = PolarisSkyRenderer.starDirection(STARS[i][0], STARS[i][1], lstRad, sinLat, cosLat);
        }
        BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float twinkleTime = ((float)level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * 0.35f;
        for (int i = 0; i < STARS.length; ++i) {
            float[] d = dirs[i];
            if (d == null) continue;
            float twinkle = 0.8f + 0.2f * Mth.sin((float)(twinkleTime * (0.8f + (float)(i % 5) * 0.23f) + (float)i * 2.399f));
            if (i == 0) {
                PolarisSkyRenderer.addPolaris(buffer, matrix, d, starBrightness * (0.92f + 0.08f * twinkle));
                continue;
            }
            float mag = STARS[i][2];
            float size = Mth.clamp((float)(0.34f - 0.055f * mag), (float)0.09f, (float)0.45f);
            float alpha = starBrightness * Mth.clamp((float)(1.05f - 0.16f * mag), (float)0.3f, (float)1.0f) * twinkle;
            boolean warm = i == 19 || i == 36 || i == 35;
            boolean cool = i == 24 || i == 31;
            PolarisSkyRenderer.addStar(buffer, matrix, d, size, alpha, warm, cool);
        }
        MeshData meshData = buffer.build();
        if (meshData != null) {
            BufferUploader.drawWithShader((MeshData)meshData);
        }
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.depthMask((boolean)true);
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static float[] starDirection(float raHours, float decDeg, float lstRad, float sinLat, float cosLat) {
        float raRad = (float)Math.toRadians(raHours * 15.0f);
        float decRad = (float)Math.toRadians(decDeg);
        float hourAngle = lstRad - raRad;
        float sinDec = Mth.sin((float)decRad);
        float cosDec = Mth.cos((float)decRad);
        float cosH = Mth.cos((float)hourAngle);
        float sinH = Mth.sin((float)hourAngle);
        float sinAlt = sinDec * sinLat + cosDec * cosLat * cosH;
        if (sinAlt < -0.02f) {
            return null;
        }
        float alt = (float)Math.asin(Mth.clamp((float)sinAlt, (float)-1.0f, (float)1.0f));
        float cosAlt = Mth.cos((float)alt);
        if (cosAlt < 1.0E-4f) {
            cosAlt = 1.0E-4f;
        }
        float sinAz = -cosDec * sinH / cosAlt;
        float cosAz = (sinDec - sinLat * sinAlt) / (cosLat * cosAlt);
        float dx = sinAz * cosAlt;
        float dz = -cosAz * cosAlt;
        float dy = sinAlt;
        float len = Mth.sqrt((float)(dx * dx + dy * dy + dz * dz));
        return new float[]{dx / len * 100.0f, dy / len * 100.0f, dz / len * 100.0f};
    }

    private static void addPolaris(BufferBuilder buffer, Matrix4f m, float[] p, float starBrightness) {
        float a = Mth.clamp((float)(starBrightness * 1.3f), (float)0.0f, (float)1.0f);
        PolarisSkyRenderer.addStar(buffer, m, p, 0.75f, a * 0.18f, false, true);
        PolarisSkyRenderer.addStar(buffer, m, p, 0.38f, a, false, false);
    }

    private static void addStar(BufferBuilder buffer, Matrix4f m, float[] p, float size, float alpha, boolean warm, boolean cool) {
        float[] r = new float[3];
        float[] u = new float[3];
        PolarisSkyRenderer.billboardAxes(p, r, u);
        int red = 255;
        int green = 255;
        int blue = 255;
        if (warm) {
            green = 214;
            blue = 170;
        } else if (cool) {
            red = 200;
            green = 220;
        }
        int a = (int)(Mth.clamp((float)alpha, (float)0.0f, (float)1.0f) * 255.0f);
        float rx = r[0] * size;
        float ry = r[1] * size;
        float rz = r[2] * size;
        float ux = u[0] * size;
        float uy = u[1] * size;
        float uz = u[2] * size;
        buffer.addVertex(m, p[0] - rx - ux, p[1] - ry - uy, p[2] - rz - uz).setColor(red, green, blue, a);
        buffer.addVertex(m, p[0] + rx - ux, p[1] + ry - uy, p[2] + rz - uz).setColor(red, green, blue, a);
        buffer.addVertex(m, p[0] + rx + ux, p[1] + ry + uy, p[2] + rz + uz).setColor(red, green, blue, a);
        buffer.addVertex(m, p[0] - rx + ux, p[1] - ry + uy, p[2] - rz + uz).setColor(red, green, blue, a);
    }

    private static void billboardAxes(float[] p, float[] right, float[] up) {
        float len = Mth.sqrt((float)(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]));
        float nx = p[0] / len;
        float ny = p[1] / len;
        float nz = p[2] / len;
        float horiz = Mth.sqrt((float)(nx * nx + nz * nz));
        if (horiz > 0.001f) {
            right[0] = -nz / horiz;
            right[1] = 0.0f;
            right[2] = nx / horiz;
        } else {
            right[0] = 1.0f;
            right[1] = 0.0f;
            right[2] = 0.0f;
        }
        up[0] = ny * right[2] - nz * right[1];
        up[1] = nz * right[0] - nx * right[2];
        up[2] = nx * right[1] - ny * right[0];
    }
}

