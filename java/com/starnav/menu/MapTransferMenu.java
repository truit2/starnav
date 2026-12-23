/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.Container
 *  net.minecraft.world.SimpleContainer
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.inventory.AbstractContainerMenu
 *  net.minecraft.world.inventory.ContainerLevelAccess
 *  net.minecraft.world.inventory.MenuType
 *  net.minecraft.world.inventory.Slot
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.Blocks
 */
package com.starnav.menu;

import com.starnav.map.MapCanvasData;
import com.starnav.registry.ModDataComponents;
import com.starnav.registry.ModItems;
import com.starnav.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class MapTransferMenu
extends AbstractContainerMenu {
    public static final int SOURCE_SLOT = 0;
    public static final int TARGET_SLOT = 1;
    private static final int PLAYER_START = 2;
    /** Slot positions, shared with MapTransferScreen's layout. */
    public static final int SOURCE_X = 10;
    public static final int TARGET_X = 346;
    public static final int MAP_SLOT_Y = 22;
    public static final int INVENTORY_X = 105;
    public static final int INVENTORY_Y = 150;
    public static final int HOTBAR_Y = 208;
    private final Container maps = new SimpleContainer(2);
    private final ContainerLevelAccess access;

    public MapTransferMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    public MapTransferMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super((MenuType)ModMenus.MAP_TRANSFER.get(), containerId);
        this.access = access;
        this.addSlot(new MapSlot(this.maps, 0, SOURCE_X, MAP_SLOT_Y));
        this.addSlot(new MapSlot(this.maps, 1, TARGET_X, MAP_SLOT_Y));
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot((Container)inventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot((Container)inventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
        }
    }

    public MapCanvasData sourceData() {
        return MapTransferMenu.dataOf(this.getSlot(0).getItem());
    }

    public MapCanvasData targetData() {
        return MapTransferMenu.dataOf(this.getSlot(1).getItem());
    }

    public boolean canApply() {
        return MapTransferMenu.isMap(this.getSlot(0).getItem()) && MapTransferMenu.isMap(this.getSlot(1).getItem());
    }

    public void applyToTarget(MapCanvasData data) {
        if (!this.canApply() || data.tileCount() > 4096 || data.markerCount() > 512) {
            return;
        }
        this.getSlot(1).getItem().set(ModDataComponents.MAP_CANVAS.get(), data);
        this.maps.setChanged();
        this.broadcastChanges();
    }

    public boolean clickMenuButton(Player player, int id) {
        if (id != 0) {
            return false;
        }
        ItemStack source = this.maps.getItem(0);
        ItemStack target = this.maps.getItem(1);
        this.maps.setItem(0, target);
        this.maps.setItem(1, source);
        this.broadcastChanges();
        return true;
    }

    public boolean stillValid(Player player) {
        return MapTransferMenu.stillValid((ContainerLevelAccess)this.access, (Player)player, (Block)Blocks.CARTOGRAPHY_TABLE);
    }

    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = (Slot)this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();
        if (index < 2) {
            if (!this.moveItemStackTo(original, 2, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!MapTransferMenu.isMap(original)) {
                return ItemStack.EMPTY;
            }
            if (!this.getSlot(0).hasItem()) {
                if (!this.moveItemStackTo(original, 0, 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.getSlot(1).hasItem()) {
                if (!this.moveItemStackTo(original, 1, 2, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (original.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    public void removed(Player player) {
        super.removed(player);
        this.clearContainer(player, this.maps);
    }

    private static boolean isMap(ItemStack stack) {
        return stack.is((Item)ModItems.HAND_DRAWN_MAP.get());
    }

    private static MapCanvasData dataOf(ItemStack stack) {
        MapCanvasData data = (MapCanvasData)stack.get(ModDataComponents.MAP_CANVAS.get());
        return data == null ? MapCanvasData.EMPTY : data;
    }

    private static final class MapSlot
    extends Slot {
        private MapSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        public boolean mayPlace(ItemStack stack) {
            return MapTransferMenu.isMap(stack);
        }

        public int getMaxStackSize() {
            return 1;
        }
    }
}

