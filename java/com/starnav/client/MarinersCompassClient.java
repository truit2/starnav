package com.starnav.client;

import com.starnav.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Client wiring for the mariner's compass: two baked OBJ parts (case and turning card) and the item renderer. */
@EventBusSubscriber(modid = "starnav", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MarinersCompassClient {
    public static final ModelResourceLocation BODY = ModelResourceLocation.standalone(
        ResourceLocation.fromNamespaceAndPath("starnav", "item/mariners_compass_body"));
    public static final ModelResourceLocation ROSE = ModelResourceLocation.standalone(
        ResourceLocation.fromNamespaceAndPath("starnav", "item/mariners_compass_rose"));

    private MarinersCompassClient() {
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(BODY);
        event.register(ROSE);
    }

    @SubscribeEvent
    public static void registerRenderer(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    Minecraft mc = Minecraft.getInstance();
                    this.renderer = new MarinersCompassRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
                }
                return this.renderer;
            }
        }, ModItems.MARINERS_COMPASS.get());
    }
}
