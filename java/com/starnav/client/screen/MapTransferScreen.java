/*
 * Decompiled with CFR 0.152.
 */
package com.starnav.client.screen;

import com.mojang.math.Axis;
import com.starnav.map.MapCanvasData;
import com.starnav.map.MapMarker;
import com.starnav.menu.MapTransferMenu;
import com.starnav.network.MapTransferPayload;
import com.starnav.registry.ModDataComponents;
import com.starnav.registry.ModItems;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The cartographer's workbench: source map on the left, target map on the right, the player's
 * inventory between the two control groups. Fits a 427x240 GUI (854x480 at GUI scale 2).
 * Slot positions must match {@link MapTransferMenu}.
 */
public final class MapTransferScreen
extends AbstractContainerScreen<MapTransferMenu> {
    static final int IMAGE_W = 372;
    static final int IMAGE_H = 232;
    private static final int LEFT_X = 8;
    private static final int RIGHT_X = 200;
    private static final int CANVAS_Y = 44;
    private static final int CANVAS_W = 164;
    private static final int CANVAS_H = 98;
    private static final double MIN_ZOOM = 0.1;
    private static final double MAX_ZOOM = 12.0;
    private static final int INK = -14412017;
    private static final int SELECT = -1456277;
    /** Control rectangles in screen-local coordinates: x, y, width, height. */
    private static final int[] RECT = new int[]{8, 150, 28, 20};
    private static final int[] CIRCLE = new int[]{39, 150, 28, 20};
    private static final int[] LASSO = new int[]{70, 150, 28, 20};
    private static final int[] SRC_OUT = new int[]{8, 174, 28, 20};
    private static final int[] SRC_FIT = new int[]{39, 174, 28, 20};
    private static final int[] SRC_IN = new int[]{70, 174, 28, 20};
    private static final int[] DST_OUT = new int[]{274, 150, 28, 20};
    private static final int[] DST_FIT = new int[]{305, 150, 28, 20};
    private static final int[] DST_IN = new int[]{336, 150, 28, 20};
    private static final int[] APPLY = new int[]{274, 174, 90, 22};
    private static final int[] SWAP = new int[]{178, CANVAS_Y + CANVAS_H / 2 - 12, 16, 24};
    private static final ResourceLocation ICON_RECT = MapUi.icon("shape_rect");
    private static final ResourceLocation ICON_CIRCLE = MapUi.icon("shape_circle");
    private static final ResourceLocation ICON_LASSO = MapUi.icon("shape_lasso");
    private static final ResourceLocation ICON_FIT = MapUi.icon("zoom_fit");
    private static final ResourceLocation ICON_SWAP = MapUi.icon("swap");
    private static final ResourceLocation ICON_APPLY = MapUi.icon("apply_arrow");
    private static final ResourceLocation ICON_SLOT = MapUi.icon("slot_map");
    private Shape shape = Shape.RECTANGLE;
    private int startX;
    private int startY;
    private int endX;
    private int endY;
    private final List<Point> lasso = new ArrayList<Point>();
    private boolean selecting;
    private boolean moving;
    private boolean panningLeft;
    private boolean panningRight;
    private double sourceCenterX;
    private double sourceCenterY;
    private double targetCenterX;
    private double targetCenterY;
    private double sourceZoom = 2.0;
    private double targetZoom = 2.0;
    private double transferScale = 1.0;
    private int pasteX;
    private int pasteY;
    private MapCanvasData sourceSnapshot;
    private MapCanvasData targetSnapshot;
    private boolean hasCompass;

    public MapTransferScreen(MapTransferMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = IMAGE_W;
        this.imageHeight = IMAGE_H;
        this.titleLabelX = 9;
        this.titleLabelY = 8;
        this.inventoryLabelX = 105;
        this.inventoryLabelY = 140;
    }

    protected void init() {
        super.init();
        this.updateCompass();
        this.refreshAndFit(true);
    }

    public void containerTick() {
        super.containerTick();
        this.updateCompass();
        this.refreshAndFit(false);
    }

    private void updateCompass() {
        this.hasCompass = this.minecraft != null && this.minecraft.player != null && this.minecraft.player.getInventory().hasAnyMatching(stack -> stack.is((Item)ModItems.MARINERS_COMPASS.get()));
    }

    private void refreshAndFit(boolean force) {
        MapCanvasData source = ((MapTransferMenu)this.menu).sourceData();
        MapCanvasData target = ((MapTransferMenu)this.menu).targetData();
        if (force || this.sourceSnapshot != source) {
            this.sourceSnapshot = source;
            this.fitMap(source, true);
            this.clearSelection();
        }
        if (force || this.targetSnapshot != target) {
            this.targetSnapshot = target;
            this.fitMap(target, false);
        }
    }

    private void fitMap(MapCanvasData data, boolean source) {
        ContentBounds bounds = MapTransferScreen.contentBounds(data);
        if (bounds == null) {
            if (source) {
                this.sourceCenterY = 0.0;
                this.sourceCenterX = 0.0;
                this.sourceZoom = 2.0;
            } else {
                this.targetCenterY = 0.0;
                this.targetCenterX = 0.0;
                this.targetZoom = 2.0;
            }
            return;
        }
        double centerX = (double)(bounds.minX + bounds.maxX + 1) / 2.0;
        double centerY = (double)(bounds.minY + bounds.maxY + 1) / 2.0;
        double zoomX = (double)(CANVAS_W - 16) / (double)Math.max(1, bounds.maxX - bounds.minX + 1);
        double zoomY = (double)(CANVAS_H - 16) / (double)Math.max(1, bounds.maxY - bounds.minY + 1);
        double zoom = Mth.clamp((double)Math.min(zoomX, zoomY), (double)0.1, (double)5.0);
        if (source) {
            this.sourceCenterX = centerX;
            this.sourceCenterY = centerY;
            this.sourceZoom = zoom;
        } else {
            this.targetCenterX = centerX;
            this.targetCenterY = centerY;
            this.targetZoom = zoom;
        }
    }

    private static ContentBounds contentBounds(MapCanvasData data) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        Iterator<Long> iterator = data.copyTiles().keySet().iterator();
        while (iterator.hasNext()) {
            long key = iterator.next();
            int x = MapCanvasData.unpackX(key) * 32;
            int y = MapCanvasData.unpackY(key) * 32;
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x + 32 - 1);
            maxY = Math.max(maxY, y + 32 - 1);
        }
        for (MapMarker marker : data.copyMarkers()) {
            minX = Math.min(minX, marker.x());
            minY = Math.min(minY, marker.y());
            maxX = Math.max(maxX, marker.x());
            maxY = Math.max(maxY, marker.y());
        }
        return minX == Integer.MAX_VALUE ? null : new ContentBounds(minX, minY, maxX, maxY);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        this.drawControls(g, mouseX, mouseY);
        this.renderTooltip(g, mouseX, mouseY);
        if (this.menu.getCarried().isEmpty() && (this.hoveredSlot == null || !this.hoveredSlot.hasItem())) {
            List<Component> lines = this.controlTooltip(mouseX, mouseY);
            if (!lines.isEmpty()) {
                g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            }
        }
    }

    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        MapUi.fitted(g, this.font, this.title, this.titleLabelX, this.titleLabelY, 150, MapUi.IVORY, false);
        MapUi.fitted(g, this.font, Component.translatable("starnav.map_transfer.source"), 30, 28, 136, MapUi.LABEL, false);
        Component target = Component.translatable("starnav.map_transfer.target");
        int width = Math.min(136, this.font.width(target));
        MapUi.fitted(g, this.font, target, 340 - width, 28, 136, MapUi.LABEL, false);
        if (this.hasSelection()) {
            Component scale = Component.translatable("starnav.map_transfer.scale", Math.round(this.transferScale * 100.0));
            MapUi.fitted(g, this.font, scale, APPLY[0], APPLY[1] + APPLY[3] + 6, APPLY[2], MapUi.LABEL, true);
        }
        int hintY = SRC_OUT[1] + SRC_OUT[3] + 4;
        MapUi.wrapped(g, this.font, Component.translatable(this.hasSelection() ? "starnav.map_transfer.target_hint" : "starnav.map_transfer.source_hint"), 8, hintY, 92, IMAGE_H - 4 - hintY, MapUi.LABEL);
    }

    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        MapUi.casing(g, x, y, this.imageWidth, this.imageHeight);
        MapUi.bevel(g, x + 4, y + 4, this.imageWidth - 8, 16, MapUi.WOOD, MapUi.WOOD_LIGHT, MapUi.WOOD_DARK);
        this.drawCanvasFrame(g, LEFT_X);
        this.drawCanvasFrame(g, RIGHT_X);
        this.drawMap(g, ((MapTransferMenu)this.menu).sourceData(), LEFT_X, this.sourceCenterX, this.sourceCenterY, this.sourceZoom);
        this.drawMap(g, ((MapTransferMenu)this.menu).targetData(), RIGHT_X, this.targetCenterX, this.targetCenterY, this.targetZoom);
        this.drawEmptyHint(g, 0, LEFT_X);
        this.drawEmptyHint(g, 1, RIGHT_X);
        this.drawSelection(g);
        this.drawTransferPreview(g);
        for (int i = 0; i < this.menu.slots.size(); ++i) {
            this.drawSlotFrame(g, i);
        }
        this.drawCompassPocket(g);
    }

    private void drawEmptyHint(GuiGraphics g, int slot, int localX) {
        if (((MapTransferMenu)this.menu).getSlot(slot).hasItem()) {
            return;
        }
        int x = this.leftPos + localX;
        int y = this.topPos + CANVAS_Y + CANVAS_H / 2 - 4;
        MapUi.fitted(g, this.font, Component.translatable("starnav.map_transfer.empty"), x + 4, y, CANVAS_W - 8, MapUi.PARCHMENT_DARK, true);
    }

    private void drawControls(GuiGraphics g, int mouseX, int mouseY) {
        this.button(g, mouseX, mouseY, RECT, ICON_RECT, null, this.shape == Shape.RECTANGLE, true);
        this.button(g, mouseX, mouseY, CIRCLE, ICON_CIRCLE, null, this.shape == Shape.CIRCLE, true);
        this.button(g, mouseX, mouseY, LASSO, ICON_LASSO, null, this.shape == Shape.LASSO, true);
        this.button(g, mouseX, mouseY, SRC_OUT, null, "-", false, true);
        this.button(g, mouseX, mouseY, SRC_FIT, ICON_FIT, null, false, true);
        this.button(g, mouseX, mouseY, SRC_IN, null, "+", false, true);
        this.button(g, mouseX, mouseY, DST_OUT, null, "-", false, true);
        this.button(g, mouseX, mouseY, DST_FIT, ICON_FIT, null, false, true);
        this.button(g, mouseX, mouseY, DST_IN, null, "+", false, true);
        this.button(g, mouseX, mouseY, SWAP, ICON_SWAP, null, false, true);
        boolean canApply = ((MapTransferMenu)this.menu).canApply() && this.hasSelection();
        int sx = this.leftPos + APPLY[0];
        int sy = this.topPos + APPLY[1];
        boolean hover = this.hit(mouseX, mouseY, APPLY);
        MapUi.button(g, sx, sy, APPLY[2], APPLY[3], hover && canApply, canApply, canApply);
        MapUi.blit(g, ICON_APPLY, sx + 3, sy + (APPLY[3] - 16) / 2, 16);
        MapUi.fitted(g, this.font, Component.translatable("starnav.map_transfer.apply"), sx + 20, sy + (APPLY[3] - 8) / 2, APPLY[2] - 23, canApply ? MapUi.LABEL : MapUi.ANDESITE_LIGHT, true);
    }

    private void button(GuiGraphics g, int mouseX, int mouseY, int[] r, ResourceLocation icon, String text, boolean selected, boolean active) {
        int sx = this.leftPos + r[0];
        int sy = this.topPos + r[1];
        boolean hover = active && this.hit(mouseX, mouseY, r);
        MapUi.button(g, sx, sy, r[2], r[3], hover, selected, active);
        if (icon != null) {
            MapUi.icon(g, icon, sx, sy, r[2], r[3], selected);
        } else {
            g.drawString(this.font, text, sx + (r[2] - this.font.width(text) + 1) / 2, sy + (r[3] - 7) / 2, MapUi.LABEL, false);
        }
    }

    private List<Component> controlTooltip(double mouseX, double mouseY) {
        List<Component> lines = new ArrayList<Component>();
        String key = null;
        if (this.hit(mouseX, mouseY, RECT)) {
            key = "starnav.map_transfer.rect";
        } else if (this.hit(mouseX, mouseY, CIRCLE)) {
            key = "starnav.map_transfer.circle";
        } else if (this.hit(mouseX, mouseY, LASSO)) {
            key = "starnav.map_transfer.lasso";
        } else if (this.hit(mouseX, mouseY, SRC_OUT) || this.hit(mouseX, mouseY, DST_OUT)) {
            key = "starnav.map_transfer.zoom_out";
        } else if (this.hit(mouseX, mouseY, SRC_FIT) || this.hit(mouseX, mouseY, DST_FIT)) {
            key = "starnav.map_transfer.fit";
        } else if (this.hit(mouseX, mouseY, SRC_IN) || this.hit(mouseX, mouseY, DST_IN)) {
            key = "starnav.map_transfer.zoom_in";
        } else if (this.hit(mouseX, mouseY, SWAP)) {
            key = "starnav.map_transfer.swap";
        } else if (this.hit(mouseX, mouseY, APPLY)) {
            lines.add(Component.translatable("starnav.map_transfer.apply_tip"));
            if (!((MapTransferMenu)this.menu).canApply()) {
                lines.add(Component.translatable("starnav.map_transfer.need_maps").withStyle(ChatFormatting.RED));
            } else if (!this.hasSelection()) {
                lines.add(Component.translatable("starnav.map_transfer.need_selection").withStyle(ChatFormatting.RED));
            }
            return lines;
        } else if (this.hit(mouseX, mouseY, new int[]{MapTransferMenu.SOURCE_X, MapTransferMenu.MAP_SLOT_Y, 16, 16})) {
            key = "starnav.map_transfer.source_slot";
        } else if (this.hit(mouseX, mouseY, new int[]{MapTransferMenu.TARGET_X, MapTransferMenu.MAP_SLOT_Y, 16, 16})) {
            key = "starnav.map_transfer.target_slot";
        }
        if (key != null) {
            lines.add(Component.translatable(key));
        }
        return lines;
    }

    private void drawCanvasFrame(GuiGraphics g, int localX) {
        int x = this.leftPos + localX;
        int y = this.topPos + CANVAS_Y;
        MapUi.bevel(g, x - 3, y - 3, CANVAS_W + 6, CANVAS_H + 6, MapUi.WOOD, MapUi.WOOD_LIGHT, MapUi.WOOD_DARK);
        g.fill(x - 1, y - 1, x + CANVAS_W + 1, y + CANVAS_H + 1, MapUi.OUTLINE);
        g.fill(x, y, x + CANVAS_W, y + CANVAS_H, MapUi.PARCHMENT);
        g.fill(x, y, x + CANVAS_W, y + 1, MapUi.PARCHMENT_EDGE);
        g.fill(x, y, x + 1, y + CANVAS_H, MapUi.PARCHMENT_EDGE);
    }

    private void drawSlotFrame(GuiGraphics g, int index) {
        boolean mapSlot = index < 2;
        int x = this.leftPos + this.menu.slots.get(index).x;
        int y = this.topPos + this.menu.slots.get(index).y;
        if (mapSlot) {
            MapUi.bevel(g, x - 3, y - 3, 22, 22, MapUi.BRASS, MapUi.BRASS_LIGHT, MapUi.BRASS_DARK);
        }
        MapUi.inset(g, x - 1, y - 1, 18, 18, MapUi.ANDESITE_DARK);
        if (mapSlot && !this.menu.getSlot(index).hasItem()) {
            g.setColor(1.0f, 1.0f, 1.0f, 0.35f);
            MapUi.blit(g, ICON_SLOT, x, y, 16);
            g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        }
    }

    private void drawCompassPocket(GuiGraphics g) {
        int cx = this.leftPos + this.imageWidth / 2;
        int cy = this.topPos + 25;
        MapUi.fillCircle(g, cx, cy, 14, MapUi.OUTLINE);
        MapUi.fillCircle(g, cx, cy, 13, MapUi.BRASS);
        MapUi.fillCircle(g, cx, cy, 11, MapUi.OUTLINE);
        MapUi.fillCircle(g, cx, cy, 10, this.hasCompass ? MapUi.IVORY : MapUi.WOOD_DARK);
        if (this.hasCompass) {
            this.drawCompass(g, cx, cy);
        } else {
            g.drawCenteredString(this.font, "+", cx, cy - 4, MapUi.BRASS_LIGHT);
        }
    }

    private void drawCompass(GuiGraphics g, int cx, int cy) {
        g.pose().pushPose();
        g.pose().translate((float)cx, (float)cy, 0.0f);
        float yaw = Minecraft.getInstance().player == null ? 0.0f : Minecraft.getInstance().player.getYRot();
        g.pose().pushPose();
        g.pose().mulPose(Axis.ZP.rotationDegrees(yaw + 180.0f));
        g.fill(-1, -8, 2, 0, -2542038);
        g.fill(-1, 0, 2, 8, -14270901);
        g.fill(-2, -2, 3, 3, MapUi.BRASS);
        g.pose().popPose();
        g.pose().popPose();
    }

    private void drawMap(GuiGraphics g, MapCanvasData data, int localX, double centerX, double centerY, double zoom) {
        int clipX = this.leftPos + localX;
        int clipY = this.topPos + CANVAS_Y;
        int clipRight = clipX + CANVAS_W;
        int clipBottom = clipY + CANVAS_H;
        double screenCenterX = (double)clipX + (double)CANVAS_W / 2.0;
        double screenCenterY = (double)clipY + (double)CANVAS_H / 2.0;
        g.enableScissor(clipX, clipY, clipRight, clipBottom);
        for (int screenY = clipY; screenY < clipBottom; ++screenY) {
            int worldY = Mth.floor((double)(centerY + ((double)screenY + 0.5 - screenCenterY) / zoom));
            int runStart = clipX;
            int firstWorldX = Mth.floor((double)(centerX + ((double)clipX + 0.5 - screenCenterX) / zoom));
            int runColor = data.getPixel(firstWorldX, worldY);
            for (int screenX = clipX + 1; screenX <= clipRight; ++screenX) {
                int color;
                if (screenX == clipRight) {
                    color = Integer.MIN_VALUE;
                } else {
                    int worldX = Mth.floor((double)(centerX + ((double)screenX + 0.5 - screenCenterX) / zoom));
                    color = data.getPixel(worldX, worldY);
                }
                if (color == runColor) continue;
                if (runColor != 0) {
                    g.fill(runStart, screenY, screenX, screenY + 1, runColor);
                }
                runStart = screenX;
                runColor = color;
            }
        }
        for (MapMarker marker : data.copyMarkers()) {
            int x = this.mapX(localX, marker.x(), centerX, zoom);
            int y = this.mapY(marker.y(), centerY, zoom);
            if (x < clipX - 5 || x > clipRight + 5 || y < clipY - 5 || y > clipBottom + 5) continue;
            int radius = zoom < 0.7 ? 1 : 3;
            g.fill(x - radius, y - radius, x + radius + 1, y + radius + 1, marker.type().swatchColor);
            if (!(zoom >= 0.7)) continue;
            g.renderOutline(x - 4, y - 4, 9, 9, -14412017);
        }
        g.disableScissor();
    }

    private void drawSelection(GuiGraphics g) {
        if (!this.hasSelection() && !this.selecting) {
            return;
        }
        int clipX = this.leftPos + LEFT_X;
        int clipY = this.topPos + CANVAS_Y;
        g.enableScissor(clipX, clipY, clipX + CANVAS_W, clipY + CANVAS_H);
        if (this.shape == Shape.LASSO) {
            for (int i = 1; i < this.lasso.size(); ++i) {
                Point a = this.lasso.get(i - 1);
                Point b = this.lasso.get(i);
                MapTransferScreen.drawLine(g, this.mapX(LEFT_X, a.x, this.sourceCenterX, this.sourceZoom), this.mapY(a.y, this.sourceCenterY, this.sourceZoom), this.mapX(LEFT_X, b.x, this.sourceCenterX, this.sourceZoom), this.mapY(b.y, this.sourceCenterY, this.sourceZoom), -1456277);
            }
            if (!this.selecting && this.lasso.size() > 2) {
                Point a = this.lasso.get(this.lasso.size() - 1);
                Point b = this.lasso.get(0);
                MapTransferScreen.drawLine(g, this.mapX(LEFT_X, a.x, this.sourceCenterX, this.sourceZoom), this.mapY(a.y, this.sourceCenterY, this.sourceZoom), this.mapX(LEFT_X, b.x, this.sourceCenterX, this.sourceZoom), this.mapY(b.y, this.sourceCenterY, this.sourceZoom), -1456277);
            }
        } else {
            Bounds b = this.bounds();
            int x0 = this.mapX(LEFT_X, b.minX, this.sourceCenterX, this.sourceZoom);
            int y0 = this.mapY(b.minY, this.sourceCenterY, this.sourceZoom);
            int x1 = this.mapX(LEFT_X, b.maxX + 1, this.sourceCenterX, this.sourceZoom);
            int y1 = this.mapY(b.maxY + 1, this.sourceCenterY, this.sourceZoom);
            if (this.shape == Shape.RECTANGLE) {
                g.renderOutline(x0, y0, x1 - x0, y1 - y0, -1456277);
            } else {
                MapTransferScreen.drawEllipse(g, x0, y0, x1, y1, -1456277);
            }
        }
        g.disableScissor();
    }

    private void drawTransferPreview(GuiGraphics g) {
        if (!this.hasSelection() || !((MapTransferMenu)this.menu).canApply()) {
            return;
        }
        Bounds b = this.bounds();
        int outW = Math.max(1, (int)Math.round((double)b.width() * this.transferScale));
        int outH = Math.max(1, (int)Math.round((double)b.height() * this.transferScale));
        int clipX = this.leftPos + RIGHT_X;
        int clipY = this.topPos + CANVAS_Y;
        MapCanvasData source = ((MapTransferMenu)this.menu).sourceData();
        g.enableScissor(clipX, clipY, clipX + CANVAS_W, clipY + CANVAS_H);
        for (int screenY = clipY; screenY < clipY + CANVAS_H; ++screenY) {
            int targetY = Mth.floor((double)(this.targetCenterY + ((double)screenY + 0.5 - ((double)clipY + (double)CANVAS_H / 2.0)) / this.targetZoom));
            int dy = targetY - this.pasteY;
            if (dy < 0 || dy >= outH) continue;
            int sourceY = b.minY + Math.min(b.height() - 1, (int)Math.floor((double)dy / this.transferScale));
            for (int screenX = clipX; screenX < clipX + CANVAS_W; ++screenX) {
                int color;
                int sourceX;
                int targetX = Mth.floor((double)(this.targetCenterX + ((double)screenX + 0.5 - ((double)clipX + (double)CANVAS_W / 2.0)) / this.targetZoom));
                int dx = targetX - this.pasteX;
                if (dx < 0 || dx >= outW || !this.contains(sourceX = b.minX + Math.min(b.width() - 1, (int)Math.floor((double)dx / this.transferScale)), sourceY) || (color = source.getPixel(sourceX, sourceY)) == 0) continue;
                g.fill(screenX, screenY, screenX + 1, screenY + 1, color);
            }
        }
        int x0 = this.mapX(RIGHT_X, this.pasteX, this.targetCenterX, this.targetZoom);
        int y0 = this.mapY(this.pasteY, this.targetCenterY, this.targetZoom);
        int x1 = this.mapX(RIGHT_X, this.pasteX + outW, this.targetCenterX, this.targetZoom);
        int y1 = this.mapY(this.pasteY + outH, this.targetCenterY, this.targetZoom);
        g.renderOutline(x0, y0, x1 - x0, y1 - y0, -1456277);
        g.disableScissor();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (this.hit(mouseX, mouseY, RECT)) {
                this.shape = Shape.RECTANGLE;
                this.clearSelection();
                return true;
            }
            if (this.hit(mouseX, mouseY, CIRCLE)) {
                this.shape = Shape.CIRCLE;
                this.clearSelection();
                return true;
            }
            if (this.hit(mouseX, mouseY, LASSO)) {
                this.shape = Shape.LASSO;
                this.clearSelection();
                return true;
            }
            if (this.hit(mouseX, mouseY, SRC_OUT)) {
                this.sourceZoom = MapTransferScreen.clampZoom(this.sourceZoom / 1.35);
                return true;
            }
            if (this.hit(mouseX, mouseY, SRC_FIT)) {
                this.fitMap(((MapTransferMenu)this.menu).sourceData(), true);
                return true;
            }
            if (this.hit(mouseX, mouseY, SRC_IN)) {
                this.sourceZoom = MapTransferScreen.clampZoom(this.sourceZoom * 1.35);
                return true;
            }
            if (this.hit(mouseX, mouseY, DST_OUT)) {
                this.targetZoom = MapTransferScreen.clampZoom(this.targetZoom / 1.35);
                return true;
            }
            if (this.hit(mouseX, mouseY, DST_FIT)) {
                this.fitMap(((MapTransferMenu)this.menu).targetData(), false);
                return true;
            }
            if (this.hit(mouseX, mouseY, DST_IN)) {
                this.targetZoom = MapTransferScreen.clampZoom(this.targetZoom * 1.35);
                return true;
            }
            if (this.hit(mouseX, mouseY, APPLY) && ((MapTransferMenu)this.menu).canApply() && this.hasSelection()) {
                this.applyTransfer();
                return true;
            }
            if (this.hit(mouseX, mouseY, SWAP)) {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(((MapTransferMenu)this.menu).containerId, 0);
                    this.clearSelection();
                }
                return true;
            }
        }
        if (this.insideCanvas(mouseX, mouseY, LEFT_X) && (button == 1 || button == 2)) {
            this.panningLeft = true;
            this.selecting = false;
            this.moving = false;
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, RIGHT_X) && (button == 1 || button == 2)) {
            this.panningRight = true;
            this.selecting = false;
            this.moving = false;
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, LEFT_X) && button == 0 && ((MapTransferMenu)this.menu).getSlot(0).hasItem()) {
            this.startX = this.endX = this.canvasX(mouseX, LEFT_X, this.sourceCenterX, this.sourceZoom);
            this.startY = this.endY = this.canvasY(mouseY, this.sourceCenterY, this.sourceZoom);
            this.lasso.clear();
            if (this.shape == Shape.LASSO) {
                this.lasso.add(new Point(this.startX, this.startY));
            }
            this.selecting = true;
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, RIGHT_X) && button == 0 && this.hasSelection()) {
            Bounds b = this.bounds();
            int outW = Math.max(1, (int)Math.round((double)b.width() * this.transferScale));
            int outH = Math.max(1, (int)Math.round((double)b.height() * this.transferScale));
            int targetX = this.canvasX(mouseX, RIGHT_X, this.targetCenterX, this.targetZoom);
            int targetY = this.canvasY(mouseY, this.targetCenterY, this.targetZoom);
            this.pasteX = targetX - outW / 2;
            this.pasteY = targetY - outH / 2;
            this.moving = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.panningLeft) {
            this.sourceCenterX -= dragX / this.sourceZoom;
            this.sourceCenterY -= dragY / this.sourceZoom;
            return true;
        }
        if (this.panningRight) {
            this.targetCenterX -= dragX / this.targetZoom;
            this.targetCenterY -= dragY / this.targetZoom;
            return true;
        }
        if (this.selecting) {
            this.endX = this.canvasX(mouseX, LEFT_X, this.sourceCenterX, this.sourceZoom);
            this.endY = this.canvasY(mouseY, this.sourceCenterY, this.sourceZoom);
            if (this.shape == Shape.LASSO && !this.lasso.isEmpty()) {
                Point last = this.lasso.get(this.lasso.size() - 1);
                if (Math.abs(last.x - this.endX) + Math.abs(last.y - this.endY) >= 2) {
                    this.lasso.add(new Point(this.endX, this.endY));
                }
            }
            return true;
        }
        if (this.moving) {
            this.pasteX += (int)Math.round(dragX / this.targetZoom);
            this.pasteY += (int)Math.round(dragY / this.targetZoom);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.selecting) {
            this.selecting = false;
            if (this.hasSelection()) {
                this.initializePaste();
            }
        }
        this.panningRight = false;
        this.panningLeft = false;
        this.moving = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.insideCanvas(mouseX, mouseY, RIGHT_X) && this.hasSelection()) {
            this.transferScale = Mth.clamp((double)(this.transferScale + (scrollY > 0.0 ? 0.1 : -0.1)), (double)0.2, (double)5.0);
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, LEFT_X)) {
            this.sourceZoom = MapTransferScreen.clampZoom(this.sourceZoom * (scrollY > 0.0 ? 1.2 : 0.8333333333333334));
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, RIGHT_X)) {
            this.targetZoom = MapTransferScreen.clampZoom(this.targetZoom * (scrollY > 0.0 ? 1.2 : 0.8333333333333334));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static double clampZoom(double zoom) {
        return Mth.clamp((double)zoom, (double)0.1, (double)12.0);
    }

    private boolean hit(double mouseX, double mouseY, int[] r) {
        int x = r[0];
        int y = r[1];
        int width = r[2];
        int height = r[3];
        int sx = this.leftPos + x;
        int sy = this.topPos + y;
        return mouseX >= (double)sx && mouseX < (double)(sx + width) && mouseY >= (double)sy && mouseY < (double)(sy + height);
    }

    private void initializePaste() {
        Bounds b = this.bounds();
        this.transferScale = 1.0;
        this.pasteX = Mth.floor((double)(this.targetCenterX - (double)b.width() / 2.0));
        this.pasteY = Mth.floor((double)(this.targetCenterY - (double)b.height() / 2.0));
    }

    private void applyTransfer() {
        if (!((MapTransferMenu)this.menu).canApply() || !this.hasSelection()) {
            return;
        }
        MapCanvasData source = ((MapTransferMenu)this.menu).sourceData();
        MapCanvasData target = ((MapTransferMenu)this.menu).targetData();
        Map<Long, int[]> tiles = target.copyTiles();
        List<MapMarker> markers = target.copyMarkers();
        Bounds b = this.bounds();
        int outW = Math.max(1, (int)Math.round((double)b.width() * this.transferScale));
        int outH = Math.max(1, (int)Math.round((double)b.height() * this.transferScale));
        for (int dy = 0; dy < outH; ++dy) {
            int sy = b.minY + Math.min(b.height() - 1, (int)Math.floor((double)dy / this.transferScale));
            for (int dx = 0; dx < outW; ++dx) {
                int color;
                int sx = b.minX + Math.min(b.width() - 1, (int)Math.floor((double)dx / this.transferScale));
                if (!this.contains(sx, sy) || (color = source.getPixel(sx, sy)) == 0) continue;
                MapTransferScreen.putPixel(tiles, this.pasteX + dx, this.pasteY + dy, color);
            }
        }
        for (MapMarker marker : source.copyMarkers()) {
            if (!this.contains(marker.x(), marker.y()) || markers.size() >= 512) continue;
            int x = this.pasteX + (int)Math.round((double)(marker.x() - b.minX) * this.transferScale);
            int y = this.pasteY + (int)Math.round((double)(marker.y() - b.minY) * this.transferScale);
            markers.add(new MapMarker(x, y, marker.type()));
        }
        MapCanvasData result = MapCanvasData.of(tiles, markers, target.compassX(), target.compassY(), target.compassDocked());
        PacketDistributor.sendToServer((CustomPacketPayload)new MapTransferPayload(((MapTransferMenu)this.menu).containerId, result), (CustomPacketPayload[])new CustomPacketPayload[0]);
        ((MapTransferMenu)this.menu).getSlot(1).getItem().set(ModDataComponents.MAP_CANVAS.get(), result);
        this.targetSnapshot = result;
        this.clearSelection();
    }

    private static void putPixel(Map<Long, int[]> tiles, int x, int y, int color) {
        long key = MapCanvasData.pack(Math.floorDiv(x, 32), Math.floorDiv(y, 32));
        int[] tile = tiles.get(key);
        if (tile == null) {
            if (tiles.size() >= 4096) {
                return;
            }
            tile = new int[1024];
            tiles.put(key, tile);
        }
        tile[Math.floorMod((int)y, (int)32) * 32 + Math.floorMod((int)x, (int)32)] = color;
    }

    private void clearSelection() {
        this.moving = false;
        this.selecting = false;
        this.endY = 0;
        this.endX = 0;
        this.startY = 0;
        this.startX = 0;
        this.lasso.clear();
        this.transferScale = 1.0;
    }

    private boolean hasSelection() {
        return this.shape == Shape.LASSO ? this.lasso.size() >= 3 : this.startX != this.endX && this.startY != this.endY;
    }

    private Bounds bounds() {
        if (this.shape == Shape.LASSO && !this.lasso.isEmpty()) {
            int minX = Integer.MAX_VALUE;
            int minY = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int maxY = Integer.MIN_VALUE;
            for (Point p : this.lasso) {
                minX = Math.min(minX, p.x);
                minY = Math.min(minY, p.y);
                maxX = Math.max(maxX, p.x);
                maxY = Math.max(maxY, p.y);
            }
            return new Bounds(minX, minY, maxX, maxY);
        }
        return new Bounds(Math.min(this.startX, this.endX), Math.min(this.startY, this.endY), Math.max(this.startX, this.endX), Math.max(this.startY, this.endY));
    }

    private boolean contains(int x, int y) {
        Bounds b = this.bounds();
        if (this.shape == Shape.RECTANGLE) {
            return x >= b.minX && x <= b.maxX && y >= b.minY && y <= b.maxY;
        }
        if (this.shape == Shape.CIRCLE) {
            double ry;
            double cy;
            double ny;
            double rx = Math.max(0.5, (double)b.width() / 2.0);
            double cx = (double)b.minX + rx;
            double nx = ((double)x + 0.5 - cx) / rx;
            return nx * nx + (ny = ((double)y + 0.5 - (cy = (double)b.minY + (ry = Math.max(0.5, (double)b.height() / 2.0)))) / ry) * ny <= 1.0;
        }
        boolean inside = false;
        int i = 0;
        int j = this.lasso.size() - 1;
        while (i < this.lasso.size()) {
            Point a = this.lasso.get(i);
            Point c = this.lasso.get(j);
            if (a.y > y != c.y > y && (double)x < (double)(c.x - a.x) * (double)(y - a.y) / (double)(c.y - a.y) + (double)a.x) {
                inside = !inside;
            }
            j = i++;
        }
        return inside;
    }

    private boolean insideCanvas(double mouseX, double mouseY, int localX) {
        int x = this.leftPos + localX;
        int y = this.topPos + CANVAS_Y;
        return mouseX >= (double)x && mouseX < (double)(x + CANVAS_W) && mouseY >= (double)y && mouseY < (double)(y + CANVAS_H);
    }

    private int mapX(int localX, int worldX, double centerX, double zoom) {
        return this.leftPos + localX + CANVAS_W / 2 + (int)Math.round(((double)worldX - centerX) * zoom);
    }

    private int mapY(int worldY, double centerY, double zoom) {
        return this.topPos + CANVAS_Y + CANVAS_H / 2 + (int)Math.round(((double)worldY - centerY) * zoom);
    }

    private int canvasX(double mouseX, int localX, double centerX, double zoom) {
        return Mth.floor((double)(centerX + (mouseX - ((double)(this.leftPos + localX) + (double)CANVAS_W / 2.0)) / zoom));
    }

    private int canvasY(double mouseY, double centerY, double zoom) {
        return Mth.floor((double)(centerY + (mouseY - ((double)(this.topPos + CANVAS_Y) + (double)CANVAS_H / 2.0)) / zoom));
    }

    private static void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int sx = x0 < x1 ? 1 : -1;
        int dy = -Math.abs(y1 - y0);
        int sy = y0 < y1 ? 1 : -1;
        int error = dx + dy;
        while (true) {
            g.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) break;
            int doubled = error * 2;
            if (doubled >= dy) {
                error += dy;
                x0 += sx;
            }
            if (doubled > dx) continue;
            error += dx;
            y0 += sy;
        }
    }

    private static void drawEllipse(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        double cx = (double)(x0 + x1) / 2.0;
        double cy = (double)(y0 + y1) / 2.0;
        double rx = Math.max(1.0, (double)Math.abs(x1 - x0) / 2.0);
        double ry = Math.max(1.0, (double)Math.abs(y1 - y0) / 2.0);
        int lastX = (int)Math.round(cx + rx);
        int lastY = (int)Math.round(cy);
        for (int i = 1; i <= 96; ++i) {
            double angle = Math.PI * 2 * (double)i / 96.0;
            int x = (int)Math.round(cx + Math.cos(angle) * rx);
            int y = (int)Math.round(cy + Math.sin(angle) * ry);
            MapTransferScreen.drawLine(g, lastX, lastY, x, y, color);
            lastX = x;
            lastY = y;
        }
    }

    private static enum Shape {
        RECTANGLE,
        CIRCLE,
        LASSO;

    }

    private record ContentBounds(int minX, int minY, int maxX, int maxY) {
    }

    private record Point(int x, int y) {
    }

    private record Bounds(int minX, int minY, int maxX, int maxY) {
        private int width() {
            return this.maxX - this.minX + 1;
        }

        private int height() {
            return this.maxY - this.minY + 1;
        }
    }
}

