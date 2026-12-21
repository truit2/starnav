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

public final class HandDrawnMapModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath((String)"starnav", (String)"hand_drawn_map"), "main");
    private final ModelPart root;
    private final ModelPart ink;
    private final ModelPart river;
    private final ModelPart forest;
    private final ModelPart route;
    private final ModelPart waypoint;

    public HandDrawnMapModel(ModelPart root) {
        this.root = root;
        this.ink = root.getChild("ink");
        this.river = this.ink.getChild("river");
        this.forest = this.ink.getChild("forest");
        this.route = this.ink.getChild("route");
        this.waypoint = this.ink.getChild("waypoint");
    }

    public ModelPart root() {
        return this.root;
    }

    public ModelPart ink() {
        return this.ink;
    }

    public void renderColoredInk(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        poseStack.pushPose();
        this.ink.translateAndRotate(poseStack);
        this.river.render(poseStack, consumer, light, overlay, -10041089);
        this.forest.render(poseStack, consumer, light, overlay, -9254822);
        this.route.render(poseStack, consumer, light, overlay, -3831214);
        this.waypoint.render(poseStack, consumer, light, overlay, -40888);
        poseStack.popPose();
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("parchment", CubeListBuilder.create().texOffs(0, 0).addBox(-5.4f, -5.5f, -0.45f, 10.8f, 11.0f, 0.55f), PartPose.ZERO);
        root.addOrReplaceChild("fold_top_left", CubeListBuilder.create().texOffs(0, 0).addBox(-5.7f, -5.6f, -0.58f, 1.5f, 1.4f, 0.72f), PartPose.ZERO);
        root.addOrReplaceChild("fold_bottom_right", CubeListBuilder.create().texOffs(0, 0).addBox(4.2f, 4.2f, -0.58f, 1.5f, 1.4f, 0.72f), PartPose.ZERO);
        root.addOrReplaceChild("top_roller", CubeListBuilder.create().texOffs(32, 0).addBox(-6.35f, -6.45f, -0.25f, 12.7f, 1.05f, 1.2f), PartPose.ZERO);
        root.addOrReplaceChild("bottom_roller", CubeListBuilder.create().texOffs(32, 0).addBox(-6.35f, 5.4f, -0.25f, 12.7f, 1.05f, 1.2f), PartPose.ZERO);
        root.addOrReplaceChild("caps", CubeListBuilder.create().texOffs(16, 0).addBox(-6.75f, -6.55f, -0.35f, 0.65f, 1.25f, 1.4f).addBox(6.1f, -6.55f, -0.35f, 0.65f, 1.25f, 1.4f).addBox(-6.75f, 5.3f, -0.35f, 0.65f, 1.25f, 1.4f).addBox(6.1f, 5.3f, -0.35f, 0.65f, 1.25f, 1.4f), PartPose.ZERO);
        root.addOrReplaceChild("strap", CubeListBuilder.create().texOffs(0, 32).addBox(-0.72f, -6.35f, 0.55f, 1.44f, 12.7f, 0.5f), PartPose.ZERO);
        root.addOrReplaceChild("buckle", CubeListBuilder.create().texOffs(18, 32).addBox(-1.25f, -0.85f, 0.42f, 2.5f, 1.7f, 0.72f), PartPose.ZERO);
        PartDefinition ink = root.addOrReplaceChild("ink", CubeListBuilder.create(), PartPose.offset((float)0.0f, (float)0.0f, (float)-0.72f));
        ink.addOrReplaceChild("river", CubeListBuilder.create().texOffs(2, 2).addBox(-4.4f, -2.7f, -0.08f, 2.8f, 0.42f, 0.16f).addBox(-1.9f, -2.3f, -0.08f, 0.55f, 2.15f, 0.16f).addBox(-1.65f, -0.25f, -0.08f, 3.0f, 0.42f, 0.16f).addBox(1.1f, 0.05f, -0.08f, 0.55f, 2.2f, 0.16f).addBox(1.35f, 2.0f, -0.08f, 3.1f, 0.42f, 0.16f), PartPose.ZERO);
        ink.addOrReplaceChild("forest", CubeListBuilder.create().texOffs(2, 2).addBox(-3.8f, 0.5f, -0.09f, 1.0f, 1.0f, 0.18f).addBox(-2.8f, 1.2f, -0.09f, 1.2f, 1.1f, 0.18f).addBox(2.3f, -3.1f, -0.09f, 1.1f, 1.2f, 0.18f), PartPose.ZERO);
        ink.addOrReplaceChild("route", CubeListBuilder.create().texOffs(2, 2).addBox(-0.25f, -4.1f, -0.1f, 0.5f, 1.4f, 0.2f).addBox(0.25f, -3.0f, -0.1f, 1.3f, 0.45f, 0.2f).addBox(1.3f, -2.8f, -0.1f, 0.45f, 1.1f, 0.2f), PartPose.ZERO);
        ink.addOrReplaceChild("waypoint", CubeListBuilder.create().texOffs(2, 2).addBox(3.2f, 3.0f, -0.12f, 0.38f, 1.7f, 0.24f).addBox(2.55f, 3.65f, -0.12f, 1.7f, 0.38f, 0.24f), PartPose.ZERO);
        return LayerDefinition.create((MeshDefinition)mesh, (int)64, (int)64);
    }
}

