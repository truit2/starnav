package com.starnav.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starnav.item.EngravedCompassItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the compass from two baked OBJ models (blender/compass.py): the case, then the card turned
 * about the dial axis (block centre, +Z) so that its north keeps pointing north.
 */
public final class MarinersCompassRenderer extends BlockEntityWithoutLevelRenderer {
    public MarinersCompassRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    /** Card angle in degrees, counter-clockwise seen from the dial; the same reading as before the 3D model. */
    static float cardDegrees(LocalPlayer player) {
        if (player == null) {
            return 0.0f;
        }
        return EngravedCompassItem.isMagneticFieldPresent(player.level())
            ? -Mth.wrapDegrees(player.getYRot() - 180.0f)
            : (float) player.level().getGameTime() * 23.0f % 360.0f;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource buffers,
                             int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        float angle = cardDegrees(mc.player);
        BakedModel body = mc.getModelManager().getModel(MarinersCompassClient.BODY);
        BakedModel rose = mc.getModelManager().getModel(MarinersCompassClient.ROSE);
        ItemRenderer items = mc.getItemRenderer();
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffers, Sheets.cutoutBlockSheet(), true, stack.hasFoil());
        items.renderModelLists(body, stack, packedLight, packedOverlay, poseStack, consumer);
        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(angle));
        poseStack.translate(-0.5f, -0.5f, -0.5f);
        items.renderModelLists(rose, stack, packedLight, packedOverlay, poseStack, consumer);
        poseStack.popPose();
    }
}
