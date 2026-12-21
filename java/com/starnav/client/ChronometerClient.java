package com.starnav.client;

import com.starnav.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "starnav", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ChronometerClient {
    private static final ResourceLocation TIME_PROPERTY = ResourceLocation.fromNamespaceAndPath("starnav", "chronometer_time");

    private ChronometerClient() {}

    @SubscribeEvent
    public static void registerItemProperties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(
            ModItems.CHRONOMETER.get(),
            TIME_PROPERTY,
            (stack, level, entity, seed) -> level == null
                ? 0.0F
                : (float) Math.floorMod(level.getDayTime(), 24000L) / 24000.0F
        ));
    }
}
