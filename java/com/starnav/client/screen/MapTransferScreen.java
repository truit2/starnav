/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.math.Axis
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphics
 *  net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload
 *  net.minecraft.util.Mth
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.inventory.AbstractContainerMenu
 *  net.minecraft.world.item.Item
 *  net.neoforged.neoforge.network.PacketDistributor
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;

public final class MapTransferScreen
extends AbstractContainerScreen<MapTransferMenu> {
    private static final int LEFT_X = 14;
    private static final int RIGHT_X = 194;
    private static final int CANVAS_Y = 48;
    private static final int CANVAS_W = 164;
    private static final int CANVAS_H = 126;
    private static final double MIN_ZOOM = 0.1;
    private static final double MAX_ZOOM = 12.0;
    private static final int COMPASS_R = 14;
    private static final int PARCHMENT = -1517136;
    private static final int INK = -14412017;
    private static final int SHADOW = -15725816;
    private static final int WOOD = -14018032;
    private static final int WALNUT = -11915232;
    private static final int WALNUT_HOVER = -10798555;
    private static final int BRASS = -6655692;
    private static final int BRASS_LIGHT = -3102628;
    private static final int IVORY = -989753;
    private static final int RED = -5162450;
    private static final int SELECT = -1456277;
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
        this.imageWidth = 372;
        this.imageHeight = 274;
        this.titleLabelX = 46;
        this.titleLabelY = 11;
        this.inventoryLabelX = 105;
        this.inventoryLabelY = 183;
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
        double zoomX = 148.0 / (double)Math.max(1, bounds.maxX - bounds.minX + 1);
        double zoomY = 110.0 / (double)Math.max(1, bounds.maxY - bounds.minY + 1);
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
    }

    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, -989753, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, -3688554, false);
    }

    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, -14018032);
        g.renderOutline(this.leftPos, this.topPos, this.imageWidth, this.imageHeight, -6655692);
        g.fill(this.leftPos + 4, this.topPos + 4, this.leftPos + this.imageWidth - 4, this.topPos + 34, -11915232);
        g.fill(this.leftPos + 7, this.topPos + 36, this.leftPos + this.imageWidth - 7, this.topPos + 38, -15725816);
        this.drawCanvasFrame(g, 14, (Component)Component.translatable((String)"starnav.map_transfer.source"));
        this.drawCanvasFrame(g, 194, (Component)Component.translatable((String)"starnav.map_transfer.target"));
        this.drawMap(g, ((MapTransferMenu)this.menu).sourceData(), 14, this.sourceCenterX, this.sourceCenterY, this.sourceZoom);
        this.drawMap(g, ((MapTransferMenu)this.menu).targetData(), 194, this.targetCenterX, this.targetCenterY, this.targetZoom);
        this.drawSelection(g);
        this.drawTransferPreview(g);
        this.drawSlotFrame(g, 14, 18);
        this.drawSlotFrame(g, 342, 18);
        this.drawCompassPocket(g);
    }

    private void drawControls(GuiGraphics g, int mouseX, int mouseY) {
        this.button(g, mouseX, mouseY, 14, 178, 26, 18, "\u25a1", this.shape == Shape.RECTANGLE, true);
        this.button(g, mouseX, mouseY, 43, 178, 26, 18, "\u25cb", this.shape == Shape.CIRCLE, true);
        this.button(g, mouseX, mouseY, 72, 178, 26, 18, "\u2301", this.shape == Shape.LASSO, true);
        this.button(g, mouseX, mouseY, 102, 178, 22, 18, "-", false, true);
        this.button(g, mouseX, mouseY, 127, 178, 34, 18, "FIT", false, true);
        this.button(g, mouseX, mouseY, 164, 178, 22, 18, "+", false, true);
        this.button(g, mouseX, mouseY, 194, 178, 22, 18, "-", false, true);
        this.button(g, mouseX, mouseY, 219, 178, 34, 18, "FIT", false, true);
        this.button(g, mouseX, mouseY, 256, 178, 22, 18, "+", false, true);
        this.button(g, mouseX, mouseY, 282, 178, 76, 18, Component.translatable((String)"starnav.map_transfer.apply").getString(), false, ((MapTransferMenu)this.menu).canApply() && this.hasSelection());
        this.button(g, mouseX, mouseY, 174, 96, 24, 26, "\u21c4", false, true);
        if (this.hasSelection()) {
            g.drawCenteredString(this.font, Math.round(this.transferScale * 100.0) + "%", this.leftPos + 186, this.topPos + 165, -3102628);
        }
    }

    private void button(GuiGraphics g, int mouseX, int mouseY, int x, int y, int width, int height, String text, boolean selected, boolean active) {
        int sx = this.leftPos + x;
        int sy = this.topPos + y;
        boolean hover = active && mouseX >= sx && mouseX < sx + width && mouseY >= sy && mouseY < sy + height;
        g.fill(sx, sy, sx + width, sy + height, -15725816);
        g.fill(sx + 1, sy + 1, sx + width - 1, sy + height - 1, selected ? -3102628 : -6655692);
        g.fill(sx + 3, sy + 3, sx + width - 3, sy + height - 3, !active ? -13556193 : (hover ? -10798555 : -11915232));
        g.fill(sx + 4, sy + 4, sx + width - 4, sy + 5, selected || hover ? -3102628 : -6655692);
        g.drawCenteredString(this.font, text, sx + width / 2, sy + (height - 8) / 2, active ? -989753 : -9016741);
    }

    private void drawCanvasFrame(GuiGraphics g, int localX, Component label) {
        int x = this.leftPos + localX;
        int y = this.topPos + 48;
        g.fill(x - 3, y - 3, x + 164 + 3, y + 126 + 3, -15725816);
        g.fill(x - 1, y - 1, x + 164 + 1, y + 126 + 1, -6655692);
        g.fill(x, y, x + 164, y + 126, -1517136);
        for (int lineY = y; lineY < y + 126; lineY += 14) {
            g.fill(x, lineY, x + 164, lineY + 1, (lineY / 14 & 1) == 0 ? 174803499 : 106645040);
        }
        g.drawString(this.font, label, x, y - 13, -989753, false);
    }

    private void drawSlotFrame(GuiGraphics g, int x, int y) {
        g.fill((x += this.leftPos) - 2, (y += this.topPos) - 2, x + 18, y + 18, -15725816);
        g.renderOutline(x - 3, y - 3, 22, 22, -6655692);
    }

    private void drawCompassPocket(GuiGraphics g) {
        int cx = this.leftPos + this.imageWidth / 2;
        int cy = this.topPos + 18;
        MapTransferScreen.fillCircle(g, cx, cy, 17, -15725816);
        MapTransferScreen.fillCircle(g, cx, cy, 15, -6655692);
        MapTransferScreen.fillCircle(g, cx, cy, 13, this.hasCompass ? -989753 : -15331831);
        if (this.hasCompass) {
            this.drawCompass(g, cx, cy);
        } else {
            g.drawCenteredString(this.font, "+", cx, cy - 4, -3102628);
        }
    }

    private void drawCompass(GuiGraphics g, int cx, int cy) {
        g.pose().pushPose();
        g.pose().translate((float)cx, (float)cy, 0.0f);
        for (int degrees = 0; degrees < 360; degrees += 45) {
            float angle = (float)Math.toRadians(degrees);
            int radius = 10;
            int x = Math.round(Mth.sin((float)angle) * (float)radius);
            int y = -Math.round(Mth.cos((float)angle) * (float)radius);
            g.fill(x, y, x + 1, y + 1, -10861006);
        }
        g.drawCenteredString(this.font, "N", 0, -13, -5162450);
        float yaw = Minecraft.getInstance().player == null ? 0.0f : Minecraft.getInstance().player.getYRot();
        g.pose().pushPose();
        g.pose().mulPose(Axis.ZP.rotationDegrees(yaw + 180.0f));
        g.fill(-1, -8, 2, 0, -2542038);
        g.fill(-1, 0, 2, 8, -14270901);
        g.fill(-2, -2, 3, 3, -6655692);
        g.pose().popPose();
        g.pose().popPose();
    }

    private static void fillCircle(GuiGraphics g, int cx, int cy, int radius, int color) {
        for (int y = -radius; y <= radius; ++y) {
            int dx = (int)Math.sqrt(radius * radius - y * y);
            g.fill(cx - dx, cy + y, cx + dx + 1, cy + y + 1, color);
        }
    }

    private void drawMap(GuiGraphics g, MapCanvasData data, int localX, double centerX, double centerY, double zoom) {
        int clipX = this.leftPos + localX;
        int clipY = this.topPos + 48;
        int clipRight = clipX + 164;
        int clipBottom = clipY + 126;
        double screenCenterX = (double)clipX + 82.0;
        double screenCenterY = (double)clipY + 63.0;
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
        int clipX = this.leftPos + 14;
        int clipY = this.topPos + 48;
        g.enableScissor(clipX, clipY, clipX + 164, clipY + 126);
        if (this.shape == Shape.LASSO) {
            for (int i = 1; i < this.lasso.size(); ++i) {
                Point a = this.lasso.get(i - 1);
                Point b = this.lasso.get(i);
                MapTransferScreen.drawLine(g, this.mapX(14, a.x, this.sourceCenterX, this.sourceZoom), this.mapY(a.y, this.sourceCenterY, this.sourceZoom), this.mapX(14, b.x, this.sourceCenterX, this.sourceZoom), this.mapY(b.y, this.sourceCenterY, this.sourceZoom), -1456277);
            }
            if (!this.selecting && this.lasso.size() > 2) {
                Point a = this.lasso.get(this.lasso.size() - 1);
                Point b = this.lasso.get(0);
                MapTransferScreen.drawLine(g, this.mapX(14, a.x, this.sourceCenterX, this.sourceZoom), this.mapY(a.y, this.sourceCenterY, this.sourceZoom), this.mapX(14, b.x, this.sourceCenterX, this.sourceZoom), this.mapY(b.y, this.sourceCenterY, this.sourceZoom), -1456277);
            }
        } else {
            Bounds b = this.bounds();
            int x0 = this.mapX(14, b.minX, this.sourceCenterX, this.sourceZoom);
            int y0 = this.mapY(b.minY, this.sourceCenterY, this.sourceZoom);
            int x1 = this.mapX(14, b.maxX + 1, this.sourceCenterX, this.sourceZoom);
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
        int clipX = this.leftPos + 194;
        int clipY = this.topPos + 48;
        MapCanvasData source = ((MapTransferMenu)this.menu).sourceData();
        g.enableScissor(clipX, clipY, clipX + 164, clipY + 126);
        for (int screenY = clipY; screenY < clipY + 126; ++screenY) {
            int targetY = Mth.floor((double)(this.targetCenterY + ((double)screenY + 0.5 - ((double)clipY + 63.0)) / this.targetZoom));
            int dy = targetY - this.pasteY;
            if (dy < 0 || dy >= outH) continue;
            int sourceY = b.minY + Math.min(b.height() - 1, (int)Math.floor((double)dy / this.transferScale));
            for (int screenX = clipX; screenX < clipX + 164; ++screenX) {
                int color;
                int sourceX;
                int targetX = Mth.floor((double)(this.targetCenterX + ((double)screenX + 0.5 - ((double)clipX + 82.0)) / this.targetZoom));
                int dx = targetX - this.pasteX;
                if (dx < 0 || dx >= outW || !this.contains(sourceX = b.minX + Math.min(b.width() - 1, (int)Math.floor((double)dx / this.transferScale)), sourceY) || (color = source.getPixel(sourceX, sourceY)) == 0) continue;
                g.fill(screenX, screenY, screenX + 1, screenY + 1, color);
            }
        }
        int x0 = this.mapX(194, this.pasteX, this.targetCenterX, this.targetZoom);
        int y0 = this.mapY(this.pasteY, this.targetCenterY, this.targetZoom);
        int x1 = this.mapX(194, this.pasteX + outW, this.targetCenterX, this.targetZoom);
        int y1 = this.mapY(this.pasteY + outH, this.targetCenterY, this.targetZoom);
        g.renderOutline(x0, y0, x1 - x0, y1 - y0, -1456277);
        g.disableScissor();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (this.hit(mouseX, mouseY, 14, 178, 26, 18)) {
                this.shape = Shape.RECTANGLE;
                this.clearSelection();
                return true;
            }
            if (this.hit(mouseX, mouseY, 43, 178, 26, 18)) {
                this.shape = Shape.CIRCLE;
                this.clearSelection();
                return true;
            }
            if (this.hit(mouseX, mouseY, 72, 178, 26, 18)) {
                this.shape = Shape.LASSO;
                this.clearSelection();
                return true;
            }
            if (this.hit(mouseX, mouseY, 102, 178, 22, 18)) {
                this.sourceZoom = MapTransferScreen.clampZoom(this.sourceZoom / 1.35);
                return true;
            }
            if (this.hit(mouseX, mouseY, 127, 178, 34, 18)) {
                this.fitMap(((MapTransferMenu)this.menu).sourceData(), true);
                return true;
            }
            if (this.hit(mouseX, mouseY, 164, 178, 22, 18)) {
                this.sourceZoom = MapTransferScreen.clampZoom(this.sourceZoom * 1.35);
                return true;
            }
            if (this.hit(mouseX, mouseY, 194, 178, 22, 18)) {
                this.targetZoom = MapTransferScreen.clampZoom(this.targetZoom / 1.35);
                return true;
            }
            if (this.hit(mouseX, mouseY, 219, 178, 34, 18)) {
                this.fitMap(((MapTransferMenu)this.menu).targetData(), false);
                return true;
            }
            if (this.hit(mouseX, mouseY, 256, 178, 22, 18)) {
                this.targetZoom = MapTransferScreen.clampZoom(this.targetZoom * 1.35);
                return true;
            }
            if (this.hit(mouseX, mouseY, 282, 178, 76, 18) && ((MapTransferMenu)this.menu).canApply() && this.hasSelection()) {
                this.applyTransfer();
                return true;
            }
            if (this.hit(mouseX, mouseY, 174, 96, 24, 26)) {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(((MapTransferMenu)this.menu).containerId, 0);
                    this.clearSelection();
                }
                return true;
            }
        }
        if (this.insideCanvas(mouseX, mouseY, 14) && (button == 1 || button == 2)) {
            this.panningLeft = true;
            this.selecting = false;
            this.moving = false;
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, 194) && (button == 1 || button == 2)) {
            this.panningRight = true;
            this.selecting = false;
            this.moving = false;
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, 14) && button == 0 && ((MapTransferMenu)this.menu).getSlot(0).hasItem()) {
            this.startX = this.endX = this.canvasX(mouseX, 14, this.sourceCenterX, this.sourceZoom);
            this.startY = this.endY = this.canvasY(mouseY, this.sourceCenterY, this.sourceZoom);
            this.lasso.clear();
            if (this.shape == Shape.LASSO) {
                this.lasso.add(new Point(this.startX, this.startY));
            }
            this.selecting = true;
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, 194) && button == 0 && this.hasSelection()) {
            Bounds b = this.bounds();
            int outW = Math.max(1, (int)Math.round((double)b.width() * this.transferScale));
            int outH = Math.max(1, (int)Math.round((double)b.height() * this.transferScale));
            int targetX = this.canvasX(mouseX, 194, this.targetCenterX, this.targetZoom);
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
            this.endX = this.canvasX(mouseX, 14, this.sourceCenterX, this.sourceZoom);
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
        if (this.insideCanvas(mouseX, mouseY, 194) && this.hasSelection()) {
            this.transferScale = Mth.clamp((double)(this.transferScale + (scrollY > 0.0 ? 0.1 : -0.1)), (double)0.2, (double)5.0);
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, 14)) {
            this.sourceZoom = MapTransferScreen.clampZoom(this.sourceZoom * (scrollY > 0.0 ? 1.2 : 0.8333333333333334));
            return true;
        }
        if (this.insideCanvas(mouseX, mouseY, 194)) {
            this.targetZoom = MapTransferScreen.clampZoom(this.targetZoom * (scrollY > 0.0 ? 1.2 : 0.8333333333333334));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static double clampZoom(double zoom) {
        return Mth.clamp((double)zoom, (double)0.1, (double)12.0);
    }

    private boolean hit(double mouseX, double mouseY, int x, int y, int width, int height) {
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
        int y = this.topPos + 48;
        return mouseX >= (double)x && mouseX < (double)(x + 164) && mouseY >= (double)y && mouseY < (double)(y + 126);
    }

    private int mapX(int localX, int worldX, double centerX, double zoom) {
        return this.leftPos + localX + 82 + (int)Math.round(((double)worldX - centerX) * zoom);
    }

    private int mapY(int worldY, double centerY, double zoom) {
        return this.topPos + 48 + 63 + (int)Math.round(((double)worldY - centerY) * zoom);
    }

    private int canvasX(double mouseX, int localX, double centerX, double zoom) {
        return Mth.floor((double)(centerX + (mouseX - ((double)(this.leftPos + localX) + 82.0)) / zoom));
    }

    private int canvasY(double mouseY, double centerY, double zoom) {
        return Mth.floor((double)(centerY + (mouseY - ((double)(this.topPos + 48) + 63.0)) / zoom));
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

