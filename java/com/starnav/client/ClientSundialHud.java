package com.starnav.client;

import com.starnav.block.SundialBlock;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = "starnav", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientSundialHud {
    // Match the instrument HUD's bronze rim, brass highlights, dark face and ivory lettering.
    private static final int BRONZE = -6594262;
    private static final int BRASS = -2578090;
    private static final int FACE = -12965345;
    private static final int IVORY = -993376;

    private ClientSundialHud() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath("starnav", "sundial_hud"),
            ClientSundialHud::render);
    }

    private static void render(GuiGraphics g, DeltaTracker ignored) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui
            || mc.player.isSpectator() || mc.screen != null) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        double reach = mc.player.blockInteractionRange();
        if (mc.player.getEyePosition().distanceToSqr(hit.getLocation()) > reach * reach) return;
        BlockPos pos = hit.getBlockPos();
        if (!(mc.level.getBlockState(pos).getBlock() instanceof SundialBlock)) return;

        // canSeeSky is shared Level/BlockAndTintGetter logic backed by the client's light engine.
        // Use the very same position and dimension check as the server's redstone calculation.
        SundialBlock.Reading reading = SundialBlock.Reading.at(mc.level.getDayTime(), pos.getX(),
            mc.level.dimensionType().hasSkyLight(), mc.level.canSeeSky(pos.above()));
        Component message = Component.translatable(reading.key(),
            Component.translatable(reading.shadowKey()), reading.localTime());
        int width = Math.min(220, g.guiWidth() - 24);
        if (width < 40) return;
        List<FormattedCharSequence> lines = mc.font.split(message, width - 16);
        int height = 23 + lines.size() * mc.font.lineHeight;
        int x = (g.guiWidth() - width) / 2;
        // Above the reticle, not in the instrument/hotbar area. Omit at unusably small sizes.
        int y = Math.min(g.guiHeight() / 2 - 18, g.guiHeight() - 65) - height;
        if (y < 4) return;
        g.fill(x + 2, y + 3, x + width + 2, y + height + 3, 0x66000000);
        g.fill(x, y, x + width, y + height, BRONZE);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, BRASS);
        g.fill(x + 3, y + 3, x + width - 3, y + height - 3, FACE);
        g.drawCenteredString(mc.font, Component.translatable("block.starnav.sundial"),
            g.guiWidth() / 2, y + 6, BRASS);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(mc.font, lines.get(i), x + 8, y + 18 + i * mc.font.lineHeight, IVORY, false);
        }
        g.fill(x + 4, y + 4, x + 6, y + 6, BRONZE);
        g.fill(x + width - 6, y + 4, x + width - 4, y + 6, BRONZE);
        g.fill(x + 4, y + height - 6, x + 6, y + height - 4, BRONZE);
        g.fill(x + width - 6, y + height - 6, x + width - 4, y + height - 4, BRONZE);
    }
}
