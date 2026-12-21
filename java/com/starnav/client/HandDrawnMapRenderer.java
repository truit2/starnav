/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.blaze3d.vertex.VertexConsumer
 *  net.minecraft.client.model.geom.EntityModelSet
 *  net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
 *  net.minecraft.client.renderer.MultiBufferSource
 *  net.minecraft.client.renderer.RenderType
 *  net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher
 *  net.minecraft.client.renderer.texture.OverlayTexture
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.world.item.ItemDisplayContext
 *  net.minecraft.world.item.ItemStack
 */
package com.starnav.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starnav.client.HandDrawnMapModel;
import com.starnav.map.MapCanvasData;
import com.starnav.registry.ModDataComponents;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class HandDrawnMapRenderer
extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath((String)"starnav", (String)"textures/item/hand_drawn_map_3d.png");
    private final HandDrawnMapModel model;

    public HandDrawnMapRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
        this.model = new HandDrawnMapModel(modelSet.bakeLayer(HandDrawnMapModel.LAYER));
    }

    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        MapCanvasData data = (MapCanvasData)stack.get(ModDataComponents.MAP_CANVAS.get());
        boolean drawn = data != null && !data.isBlank();
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);
        poseStack.scale(1.0f, -1.0f, -1.0f);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull((ResourceLocation)TEXTURE));
        this.model.ink().visible = false;
        this.model.root().render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        if (drawn) {
            this.model.renderColoredInk(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        }
        this.model.ink().visible = true;
        poseStack.popPose();
    }
}

