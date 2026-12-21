/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.world.item.CreativeModeTab
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.ItemLike
 *  net.neoforged.neoforge.registries.DeferredRegister
 */
package com.starnav.registry;

import com.starnav.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create((ResourceKey)Registries.CREATIVE_MODE_TAB, (String)"starnav");
    public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder().title((Component)Component.translatable((String)"itemGroup.starnav")).icon(() -> new ItemStack((ItemLike)ModItems.SEXTANT.get())).displayItems((params, output) -> {
        output.accept((ItemLike)ModItems.SEXTANT.get());
        output.accept((ItemLike)ModItems.CHRONOMETER.get());
        output.accept((ItemLike)ModItems.ASTROLABE.get());
        output.accept((ItemLike)ModItems.MARINERS_COMPASS.get());
        output.accept((ItemLike)ModItems.HAND_DRAWN_MAP.get());
        output.accept((ItemLike)ModItems.JOURNAL.get());
        output.accept((ItemLike)ModItems.SUNDIAL.get());
        output.accept((ItemLike)ModItems.IRON_NEEDLE.get());
        output.accept((ItemLike)ModItems.MAGNETIZED_NEEDLE.get());
        output.accept((ItemLike)ModItems.OIL_FLASK.get());
        output.accept((ItemLike)ModItems.COMPASS_HOUSING.get());
        output.accept((ItemLike)ModItems.ENGRAVED_DIAL.get());
        output.accept((ItemLike)ModItems.STYLUS.get());
    }).build());

    private ModCreativeTabs() {
    }
}

