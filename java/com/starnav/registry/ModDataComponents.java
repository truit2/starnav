/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.component.DataComponentType
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.resources.ResourceKey
 *  net.neoforged.neoforge.registries.DeferredRegister
 */
package com.starnav.registry;

import com.starnav.map.MapCanvasData;
import com.starnav.journal.JournalData;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS = DeferredRegister.create((ResourceKey)Registries.DATA_COMPONENT_TYPE, (String)"starnav");
    public static final Supplier<DataComponentType<MapCanvasData>> MAP_CANVAS = DATA_COMPONENTS.register("map_canvas", () -> DataComponentType.<MapCanvasData>builder().persistent(MapCanvasData.CODEC).networkSynchronized(MapCanvasData.STREAM_CODEC).cacheEncoding().build());
    public static final Supplier<DataComponentType<JournalData>> JOURNAL = DATA_COMPONENTS.register("journal", () -> DataComponentType.<JournalData>builder().persistent(JournalData.CODEC).networkSynchronized(JournalData.STREAM_CODEC).cacheEncoding().build());

    private ModDataComponents() {
    }
}

