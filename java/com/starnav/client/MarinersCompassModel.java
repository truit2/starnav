/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.blaze3d.vertex.VertexConsumer
 *  net.minecraft.client.model.geom.ModelLayerLocation
 *  net.minecraft.client.model.geom.ModelPart
 *  net.minecraft.client.model.geom.PartPose
 *  net.minecraft.client.model.geom.builders.CubeListBuilder
 *  net.minecraft.client.model.geom.builders.LayerDefinition
 *  net.minecraft.client.model.geom.builders.MeshDefinition
 *  net.minecraft.client.model.geom.builders.PartDefinition
 *  net.minecraft.resources.ResourceLocation
 */
package com.starnav.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public final class MarinersCompassModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath((String)"starnav", (String)"mariners_compass"), "main");
    private final ModelPart root;
    private final ModelPart dial;
    private final ModelPart needle;
    private final ModelPart needleNorth;
    private final ModelPart needleSouth;
    private final ModelPart needlePivot;
    private final ModelPart fixedMarks;

    public MarinersCompassModel(ModelPart root) {
        this.root = root;
        this.dial = root.getChild("dial");
        this.needle = root.getChild("needle");
        this.needleNorth = this.needle.getChild("north");
        this.needleSouth = this.needle.getChild("south");
        this.needlePivot = this.needle.getChild("pivot");
        this.fixedMarks = root.getChild("fixed_marks");
        this.dial.xScale = 0.290625f;
        this.dial.yScale = 0.290625f;
    }

    public ModelPart root() {
        return this.root;
    }

    public ModelPart needle() {
        return this.needle;
    }

    public ModelPart fixedMarks() {
        return this.fixedMarks;
    }

    public void setDialDegrees(float degrees) {
        float radians = (float)Math.toRadians(degrees);
        this.dial.zRot = radians;
        this.fixedMarks.zRot = radians;
    }

    public void setNeedleDegrees(float degrees) {
        this.needle.zRot = (float)Math.toRadians(degrees);
    }

    public void renderColoredNeedle(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        poseStack.pushPose();
        this.needle.translateAndRotate(poseStack);
        this.needleNorth.render(poseStack, consumer, light, overlay, -50384);
        this.needleSouth.render(poseStack, consumer, light, overlay, -14403003);
        this.needlePivot.render(poseStack, consumer, light, overlay, -3102644);
        poseStack.popPose();
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("wood_case", CubeListBuilder.create().texOffs(0, 32).addBox(-6.0f, -6.0f, -1.0f, 12.0f, 12.0f, 2.0f), PartPose.ZERO);
        root.addOrReplaceChild("back_plate", CubeListBuilder.create().texOffs(32, 0).addBox(-5.5f, -5.5f, -1.35f, 11.0f, 11.0f, 0.45f), PartPose.ZERO);
        root.addOrReplaceChild("bezel_top", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5f, -5.7f, -1.75f, 9.0f, 1.0f, 0.8f), PartPose.ZERO);
        root.addOrReplaceChild("bezel_bottom", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5f, 4.7f, -1.75f, 9.0f, 1.0f, 0.8f), PartPose.ZERO);
        root.addOrReplaceChild("bezel_left", CubeListBuilder.create().texOffs(0, 0).addBox(-5.7f, -4.5f, -1.75f, 1.0f, 9.0f, 0.8f), PartPose.ZERO);
        root.addOrReplaceChild("bezel_right", CubeListBuilder.create().texOffs(0, 0).addBox(4.7f, -4.5f, -1.75f, 1.0f, 9.0f, 0.8f), PartPose.ZERO);
        root.addOrReplaceChild("dial", CubeListBuilder.create().texOffs(32, 32).addBox(-16.0f, -16.0f, -2.15f, 32.0f, 32.0f, 0.3f), PartPose.ZERO);
        root.addOrReplaceChild("latch", CubeListBuilder.create().texOffs(12, 38).addBox(-1.25f, -6.65f, -0.5f, 2.5f, 1.0f, 1.3f), PartPose.ZERO);
        PartDefinition marks = root.addOrReplaceChild("fixed_marks", CubeListBuilder.create(), PartPose.offset((float)0.0f, (float)0.0f, (float)-2.49f));
        marks.addOrReplaceChild("N", CubeListBuilder.create().texOffs(56, 37).addBox(-0.88f, -3.95f, -0.1f, 0.25f, 0.95f, 0.16f).addBox(0.63f, -3.95f, -0.1f, 0.25f, 0.95f, 0.16f).addBox(-0.63f, -3.78f, -0.1f, 0.3f, 0.24f, 0.16f).addBox(-0.33f, -3.54f, -0.1f, 0.3f, 0.24f, 0.16f).addBox(-0.03f, -3.3f, -0.1f, 0.3f, 0.24f, 0.16f).addBox(0.27f, -3.06f, -0.1f, 0.36f, 0.24f, 0.16f), PartPose.ZERO);
        marks.addOrReplaceChild("S", CubeListBuilder.create().texOffs(49, 33).addBox(-0.78f, 2.88f, -0.1f, 1.56f, 0.24f, 0.16f).addBox(-0.78f, 3.12f, -0.1f, 0.24f, 0.34f, 0.16f).addBox(-0.78f, 3.46f, -0.1f, 1.56f, 0.24f, 0.16f).addBox(0.54f, 3.7f, -0.1f, 0.24f, 0.34f, 0.16f).addBox(-0.78f, 4.04f, -0.1f, 1.56f, 0.24f, 0.16f), PartPose.ZERO);
        marks.addOrReplaceChild("E", CubeListBuilder.create().texOffs(49, 33).addBox(2.88f, -0.78f, -0.1f, 0.24f, 1.56f, 0.16f).addBox(3.12f, -0.78f, -0.1f, 0.92f, 0.24f, 0.16f).addBox(3.12f, -0.12f, -0.1f, 0.72f, 0.24f, 0.16f).addBox(3.12f, 0.54f, -0.1f, 0.92f, 0.24f, 0.16f), PartPose.ZERO);
        marks.addOrReplaceChild("W", CubeListBuilder.create().texOffs(49, 33).addBox(-4.04f, -0.78f, -0.1f, 0.24f, 1.56f, 0.16f).addBox(-2.86f, -0.78f, -0.1f, 0.24f, 1.56f, 0.16f).addBox(-3.8f, 0.42f, -0.1f, 0.32f, 0.36f, 0.16f).addBox(-3.48f, 0.18f, -0.1f, 0.36f, 0.6f, 0.16f).addBox(-3.12f, 0.42f, -0.1f, 0.26f, 0.36f, 0.16f), PartPose.ZERO);
        PartDefinition needle = root.addOrReplaceChild("needle", CubeListBuilder.create(), PartPose.offset((float)0.0f, (float)0.0f, (float)-2.78f));
        needle.addOrReplaceChild("north", CubeListBuilder.create().texOffs(49, 33).addBox(-0.52f, -3.05f, -0.2f, 1.04f, 3.05f, 0.4f), PartPose.ZERO);
        needle.addOrReplaceChild("south", CubeListBuilder.create().texOffs(49, 33).addBox(-0.52f, 0.0f, -0.2f, 1.04f, 3.05f, 0.4f), PartPose.ZERO);
        needle.addOrReplaceChild("pivot", CubeListBuilder.create().texOffs(49, 33).addBox(-0.82f, -0.82f, -0.3f, 1.64f, 1.64f, 0.6f), PartPose.ZERO);
        return LayerDefinition.create((MeshDefinition)mesh, (int)64, (int)64);
    }
}

