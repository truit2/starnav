/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.item.BlockItem
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.Item$Properties
 *  net.neoforged.neoforge.registries.DeferredItem
 *  net.neoforged.neoforge.registries.DeferredRegister
 *  net.neoforged.neoforge.registries.DeferredRegister$Items
 */
package com.starnav.registry;

import com.starnav.item.AstrolabeItem;
import com.starnav.item.ChronometerItem;
import com.starnav.item.EngravedCompassItem;
import com.starnav.item.HandDrawnMapItem;
import com.starnav.item.JournalItem;
import com.starnav.item.SextantItem;
import com.starnav.registry.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems((String)"starnav");
    public static final DeferredItem<Item> IRON_NEEDLE = ITEMS.registerSimpleItem("iron_needle");
    public static final DeferredItem<Item> MAGNETIZED_NEEDLE = ITEMS.registerSimpleItem("magnetized_needle");
    public static final DeferredItem<Item> INCOMPLETE_MAGNETIZED_NEEDLE = ITEMS.registerSimpleItem("incomplete_magnetized_needle");
    public static final DeferredItem<Item> OIL_FLASK = ITEMS.registerSimpleItem("oil_flask", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> COMPASS_HOUSING = ITEMS.registerSimpleItem("compass_housing");
    public static final DeferredItem<Item> INCOMPLETE_COMPASS_HOUSING = ITEMS.registerSimpleItem("incomplete_compass_housing");
    public static final DeferredItem<Item> ENGRAVED_DIAL = ITEMS.registerSimpleItem("engraved_dial");
    public static final DeferredItem<Item> STYLUS = ITEMS.registerSimpleItem("stylus", new Item.Properties().stacksTo(1).durability(64));
    public static final DeferredItem<Item> INCOMPLETE_COMPASS = ITEMS.registerSimpleItem("incomplete_compass");
    public static final DeferredItem<Item> MARINERS_COMPASS = ITEMS.register("mariners_compass", () -> new EngravedCompassItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> SEXTANT = ITEMS.register("sextant", () -> new SextantItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> ASTROLABE = ITEMS.register("astrolabe", () -> new AstrolabeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> HAND_DRAWN_MAP = ITEMS.register("hand_drawn_map", () -> new HandDrawnMapItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> JOURNAL = ITEMS.register("journal", () -> new JournalItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> CHRONOMETER = ITEMS.register("chronometer", () -> new ChronometerItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> SUNDIAL = ITEMS.registerSimpleBlockItem("sundial", ModBlocks.SUNDIAL);

    private ModItems() {
    }
}

