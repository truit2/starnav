/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.blaze3d.vertex.VertexConsumer
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.model.geom.EntityModelSet
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
 *  net.minecraft.client.renderer.MultiBufferSource
 *  net.minecraft.client.renderer.RenderType
 *  net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher
 *  net.minecraft.client.renderer.texture.OverlayTexture
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.util.Mth
 *  net.minecraft.world.item.ItemDisplayContext
 *  net.minecraft.world.item.ItemStack
 */
package com.starnav.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starnav.client.MarinersCompassModel;
import com.starnav.item.EngravedCompassItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class MarinersCompassRenderer
extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath((String)"starnav", (String)"textures/item/mariners_compass.png");
    private final MarinersCompassModel model;

    public MarinersCompassRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
        this.model = new MarinersCompassModel(modelSet.bakeLayer(MarinersCompassModel.LAYER));
    }

    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        float angle = 0.0f;
        if (player != null) {
            angle = EngravedCompassItem.isMagneticFieldPresent(player.level()) ? -Mth.wrapDegrees((float)(player.getYRot() - 180.0f)) : (float)player.level().getGameTime() * 23.0f % 360.0f;
        }
        this.model.setDialDegrees(-angle);
        this.model.setNeedleDegrees(0.0f);
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);
        poseStack.scale(1.0f, -1.0f, -1.0f);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)TEXTURE));
        this.model.fixedMarks().visible = false;
        this.model.needle().visible = false;
        this.model.root().render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        this.model.fixedMarks().visible = true;
        this.model.fixedMarks().render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, -4902360);
        this.model.renderColoredNeedle(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        this.model.needle().visible = true;
        poseStack.popPose();
    }
}

