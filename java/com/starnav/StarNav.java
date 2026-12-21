/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.neoforged.bus.api.IEventBus
 *  net.neoforged.fml.ModContainer
 *  net.neoforged.fml.common.Mod
 *  net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
 *  net.neoforged.neoforge.network.registration.PayloadRegistrar
 */
package com.starnav;

import com.starnav.network.MapSavePayload;
import com.starnav.network.MapTransferPayload;
import com.starnav.network.JournalSavePayload;
import com.starnav.registry.ModBlocks;
import com.starnav.registry.ModCreativeTabs;
import com.starnav.registry.ModDataComponents;
import com.starnav.registry.ModItems;
import com.starnav.registry.ModMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(value="starnav")
public final class StarNav {
    public static final String MODID = "starnav";

    public StarNav(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModDataComponents.DATA_COMPONENTS.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        modBus.addListener(StarNav::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(MapSavePayload.TYPE, MapSavePayload.STREAM_CODEC, MapSavePayload::handle);
        registrar.playToServer(MapTransferPayload.TYPE, MapTransferPayload.STREAM_CODEC, MapTransferPayload::handle);
        registrar.playToServer(JournalSavePayload.TYPE, JournalSavePayload.STREAM_CODEC, JournalSavePayload::handle);
    }
}

