/*
 * Decompiled with CFR 0.152.
 */
package com.starnav.client.screen;

import com.mojang.math.Axis;
import com.starnav.map.MapCanvasData;
import com.starnav.map.MapMarker;
import com.starnav.map.MapMarkerType;
import com.starnav.network.MapSavePayload;
import com.starnav.registry.ModDataComponents;
import com.starnav.registry.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The hand-drawn map editor. Layout: a tool rail on the left (tools, undo, hide, done), next to it an
 * options column for the selected tool (brush shape, colours, size or map symbols), and the parchment
 * filling the rest of the screen. The compass pocket slides in from the right edge of the parchment.
 */
public final class MapDrawingScreen
extends Screen {
    private static final int TILE = 32;
    private static final int MAX_BRUSH = 20;
    private static final int COMPASS_R = 27;
    private static final int DOCK_W = 88;
    private static final int DOCK_H = 78;
    private static final int DOCK_BUTTON_W = 20;
    private static final int DOCK_BUTTON_H = 28;
    private static final double MIN_ZOOM = 0.5;
    private static final double MAX_ZOOM = 8.0;
    /** Outer margin, rail width, tool button size and pitch, options column width, tray handle width. */
    private static final int MARGIN = 4;
    private static final int RAIL_W = 28;
    private static final int TOOL = 20;
    private static final int PITCH = 22;
    private static final int OPT_W = 56;
    private static final int HANDLE_W = 9;
    private static final int SWATCH = 18;
    private static final int GRID = 0x24A07E4E;
    private static final ResourceLocation[] TOOL_ICONS = new ResourceLocation[]{MapUi.icon("tool_brush"), MapUi.icon("tool_eraser"), MapUi.icon("tool_eyedropper"), MapUi.icon("tool_marker"), MapUi.icon("tool_pan")};
    private static final String[] TOOL_KEYS = new String[]{"starnav.tool.brush", "starnav.tool.eraser", "starnav.tool.eyedropper", "starnav.tool.marker", "starnav.tool.pan"};
    private static final String[] TOOL_HINTS = new String[]{"starnav.hint.brush", "starnav.hint.eraser", "starnav.hint.eyedropper", "starnav.hint.marker", "starnav.hint.pan"};
    private static final ResourceLocation ICON_UNDO = MapUi.icon("tool_undo");
    private static final ResourceLocation ICON_DONE = MapUi.icon("icon_done");
    private static final ResourceLocation ICON_HIDE = MapUi.icon("panel_hide");
    private static final ResourceLocation ICON_SHOW = MapUi.icon("panel_show");
    private static final ResourceLocation ICON_DOCK = MapUi.icon("dock_compass");
    private static final ResourceLocation[] BRUSH_ICONS = new ResourceLocation[]{MapUi.icon("brush_hard_square"), MapUi.icon("brush_soft_round"), MapUi.icon("brush_calligraphy"), MapUi.icon("brush_textured")};
    private static final String[] BRUSH_KEYS = new String[]{"starnav.brush.hard_square", "starnav.brush.soft_round", "starnav.brush.calligraphy", "starnav.brush.textured"};
    private static final ResourceLocation[] MARKER_ICONS = new ResourceLocation[MapMarkerType.values().length];
    private static final int[] SWATCHES = new int[]{-13621473, -9418964, -13275480, -9066033, -13214154, -9267881, -8947859, -3033492, -5162450, -989753};
    private static final String[] SWATCH_KEYS = new String[]{"starnav.tool.charcoal", "starnav.tool.path", "starnav.tool.water", "starnav.color.shallows", "starnav.tool.forest", "starnav.tool.grass", "starnav.tool.mountain", "starnav.tool.sand", "starnav.color.red", "starnav.color.white"};
    private static final MapMarkerType[] MARKERS = new MapMarkerType[]{MapMarkerType.SPRUCE, MapMarkerType.BIRCH, MapMarkerType.OAK, MapMarkerType.DARK_OAK, MapMarkerType.ROCK, MapMarkerType.HOUSE, MapMarkerType.DANGER, MapMarkerType.CAMP, MapMarkerType.WATER_SOURCE};
    private final InteractionHand hand;
    private final Map<Long, int[]> tiles;
    private final List<MapMarker> markers;
    private static double centerX;
    private static double centerY;
    private static double pixel;
    private int vpX;
    private int vpY;
    private int vpW;
    private int vpH;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int optX;
    private int optY;
    private int swatchY;
    private int sliderX;
    private int sliderY;
    private int sliderW;
    private int compassCanvasX;
    private int compassCanvasY;
    private int dockX;
    private int dockY;
    private int dockButtonX;
    private int dockButtonY;
    private Tool tool = Tool.BRUSH;
    private BrushType brushType = BrushType.HARD_SQUARE;
    private MapMarkerType markerType = MapMarkerType.SPRUCE;
    private int currentColor = SWATCHES[0];
    private int brushSize = 1;
    private boolean panelCollapsed;
    private boolean trayCollapsed;
    private boolean dockOpen;
    private boolean compassDocked;
    private float dockSlide;
    private long lastFrameNanos;
    private boolean dirty;
    private boolean panning;
    private boolean draggingSize;
    private boolean draggingCompass;
    private boolean spaceDown;
    private boolean hasCompass;
    private double compassGrabX;
    private double compassGrabY;
    private double lastX = Double.NaN;
    private double lastY = Double.NaN;
    private final List<Button> toolButtons = new ArrayList<Button>();
    private Button undoButton;
    private Button doneButton;
    private Button panelToggleButton;
    private Button trayToggleButton;
    private final List<Button> brushButtons = new ArrayList<Button>();
    private final List<Button> markerButtons = new ArrayList<Button>();

    public MapDrawingScreen(InteractionHand hand) {
        super((Component)Component.translatable((String)"screen.starnav.map_drawing"));
        this.hand = hand;
        ItemStack stack = Minecraft.getInstance().player.getItemInHand(hand);
        MapCanvasData data = (MapCanvasData)stack.get(ModDataComponents.MAP_CANVAS.get());
        this.tiles = data == null ? new HashMap() : data.copyTiles();
        this.markers = data == null ? new ArrayList<>() : data.copyMarkers();
        if (data != null && data.hasCompassPosition()) {
            this.compassCanvasX = data.compassX();
            this.compassCanvasY = data.compassY();
        } else {
            this.compassCanvasY = Integer.MIN_VALUE;
            this.compassCanvasX = Integer.MIN_VALUE;
        }
        this.compassDocked = data != null && data.compassDocked();
    }

    protected void init() {
        this.clearWidgets();
        this.toolButtons.clear();
        this.brushButtons.clear();
        this.markerButtons.clear();
        LocalPlayer player = Minecraft.getInstance().player;
        this.hasCompass = player != null && player.getInventory().hasAnyMatching(stack -> stack.is(Items.COMPASS) || stack.is((Item)ModItems.MARINERS_COMPASS.get()));
        for (Tool t : Tool.values()) {
            this.toolButtons.add(this.addButton(TOOL, TOOL, b -> {
                this.tool = t;
                if (this.tool == Tool.BRUSH || this.tool == Tool.MARKER) {
                    this.trayCollapsed = false;
                }
                this.updateUiLayout();
            }));
        }
        this.undoButton = this.addButton(TOOL, TOOL, b -> this.undoMarker());
        this.doneButton = this.addButton(TOOL, TOOL, b -> this.onClose());
        this.panelToggleButton = this.addButton(TOOL, TOOL, b -> this.togglePanel());
        this.trayToggleButton = this.addButton(HANDLE_W, 36, b -> this.toggleTray());
        for (BrushType type : BrushType.values()) {
            this.brushButtons.add(this.addButton(TOOL, TOOL, b -> {
                this.brushType = type;
            }));
        }
        for (MapMarkerType type : MARKERS) {
            this.markerButtons.add(this.addButton(TOOL, TOOL, b -> {
                this.markerType = type;
            }));
        }
        this.lastFrameNanos = System.nanoTime();
        this.updateUiLayout();
        if (this.compassCanvasX == Integer.MIN_VALUE || this.compassCanvasY == Integer.MIN_VALUE) {
            this.compassCanvasX = this.screenX(this.vpX + this.vpW - 27 - 30);
            this.compassCanvasY = this.screenY(this.vpY + 27 + 10);
        }
    }

    private Button addButton(int w, int h, Button.OnPress press) {
        return (Button)this.addRenderableWidget(Button.builder((Component)Component.empty(), press).bounds(0, 0, w, h).build());
    }

    private void togglePanel() {
        this.panelCollapsed = !this.panelCollapsed;
        this.draggingSize = false;
        this.lastY = Double.NaN;
        this.lastX = Double.NaN;
        this.updateUiLayout();
    }

    private void toggleTray() {
        this.trayCollapsed = !this.trayCollapsed;
        this.updateUiLayout();
    }

    private void animateUi() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (float)(now - this.lastFrameNanos) / 1.0E9f);
        this.lastFrameNanos = now;
        float factor = 1.0f - (float)Math.exp(-12.0f * dt);
        float target = this.dockOpen ? 1.0f : 0.0f;
        this.dockSlide += (target - this.dockSlide) * factor;
        if (Math.abs(target - this.dockSlide) < 0.001f) {
            this.dockSlide = target;
        }
        this.updateDock();
    }

    private boolean trayOpen() {
        return !this.panelCollapsed && !this.trayCollapsed;
    }

    /** Places every control. The parchment keeps its content still on screen when the panel changes width. */
    private void updateUiLayout() {
        int oldCenterX = this.vpX + this.vpW / 2;
        int oldCenterY = this.vpY + this.vpH / 2;
        boolean hadLayout = this.vpW > 0;
        this.panelX = MARGIN;
        this.panelY = MARGIN;
        this.panelH = this.height - 2 * MARGIN;
        this.panelW = this.panelCollapsed ? 0 : RAIL_W + (this.trayOpen() ? OPT_W : 0) + HANDLE_W;
        int left = this.panelCollapsed ? MARGIN + TOOL + 2 : this.panelX + this.panelW;
        this.vpX = left + 7;
        this.vpY = MARGIN + 5;
        this.vpW = Math.max(60, this.width - this.vpX - MARGIN - 5);
        this.vpH = Math.max(60, this.height - this.vpY - MARGIN - 5);
        if (hadLayout) {
            centerX += (double)(this.vpX + this.vpW / 2 - oldCenterX) / pixel;
            centerY += (double)(this.vpY + this.vpH / 2 - oldCenterY) / pixel;
        }
        int x = this.panelX + 4;
        int y = this.panelY + 5;
        for (Button b : this.toolButtons) {
            MapDrawingScreen.setPos(b, x, y);
            y += PITCH;
        }
        MapDrawingScreen.setPos(this.undoButton, x, y + 6);
        MapDrawingScreen.setPos(this.doneButton, x, this.panelY + this.panelH - 5 - TOOL);
        if (this.panelCollapsed) {
            MapDrawingScreen.setPos(this.panelToggleButton, MARGIN, MARGIN + 5);
        } else {
            MapDrawingScreen.setPos(this.panelToggleButton, x, this.panelY + this.panelH - 5 - TOOL - PITCH);
        }
        this.trayToggleButton.setHeight(Math.min(48, this.panelH - 16));
        MapDrawingScreen.setPos(this.trayToggleButton, this.panelX + this.panelW - HANDLE_W - 1, this.panelY + (this.panelH - this.trayToggleButton.getHeight()) / 2);
        this.optX = this.panelX + RAIL_W;
        this.optY = this.panelY + 5;
        int cx = this.optX + (OPT_W - (2 * TOOL + 2)) / 2;
        int by = this.optY + 12;
        for (int i = 0; i < this.brushButtons.size(); ++i) {
            MapDrawingScreen.setPos(this.brushButtons.get(i), cx + i % 2 * PITCH, by + i / 2 * PITCH);
        }
        this.swatchY = by + 2 * PITCH + 13;
        int my = this.optY + 12;
        for (int i = 0; i < this.markerButtons.size(); ++i) {
            MapDrawingScreen.setPos(this.markerButtons.get(i), cx + i % 2 * PITCH, my + i / 2 * PITCH);
        }
        this.sliderX = this.optX + 4;
        this.sliderW = OPT_W - 8;
        this.sliderY = this.tool == Tool.BRUSH ? this.swatchY + 5 * (SWATCH + 2) + 16 : this.optY + 16;
        boolean panelVisible = !this.panelCollapsed;
        for (Button b : this.toolButtons) {
            b.visible = b.active = panelVisible;
        }
        this.undoButton.visible = this.undoButton.active = panelVisible;
        this.doneButton.visible = this.doneButton.active = panelVisible;
        this.trayToggleButton.visible = this.trayToggleButton.active = panelVisible;
        for (Button b : this.brushButtons) {
            b.visible = b.active = this.trayOpen() && this.tool == Tool.BRUSH;
        }
        for (Button b : this.markerButtons) {
            b.visible = b.active = this.trayOpen() && this.tool == Tool.MARKER;
        }
        this.dockY = this.vpY + 6;
        this.updateDock();
    }

    private void updateDock() {
        int dockHiddenX = this.vpX + this.vpW + 6;
        int dockOpenX = this.vpX + this.vpW - DOCK_W - 4;
        this.dockX = Math.round(Mth.lerp((float)MapDrawingScreen.easeOut(this.dockSlide), (float)dockHiddenX, (float)dockOpenX));
        this.dockButtonX = Math.min(this.dockX, this.vpX + this.vpW) - DOCK_BUTTON_W;
        this.dockButtonY = this.dockY + (DOCK_H - DOCK_BUTTON_H) / 2;
    }

    private static float easeOut(float t) {
        return 1.0f - (float)Math.pow(1.0f - t, 3.0);
    }

    private static void setPos(Button b, int x, int y) {
        b.setX(x);
        b.setY(y);
    }

    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.animateUi();
        super.render(g, mx, my, partialTick);
        g.fill(0, 0, this.width, this.height, 0xFF17110C);
        this.drawParchment(g);
        this.drawCanvas(g);
        this.drawCompassDock(g, mx, my);
        if (!this.panelCollapsed) {
            this.drawPanel(g, mx, my);
        }
        this.drawPanelToggle(g, mx, my);
        this.drawPreview(g, mx, my);
        this.drawTooltip(g, mx, my);
    }

    private void drawParchment(GuiGraphics g) {
        int x0 = this.vpX - 5;
        int y0 = this.vpY - 5;
        int x1 = this.vpX + this.vpW + 5;
        int y1 = this.vpY + this.vpH + 5;
        MapUi.bevel(g, x0, y0, x1 - x0, y1 - y0, MapUi.WOOD, MapUi.WOOD_LIGHT, MapUi.WOOD_DARK);
        MapUi.corner(g, x0, y0);
        MapUi.corner(g, x1 - 5, y0);
        MapUi.corner(g, x0, y1 - 5);
        MapUi.corner(g, x1 - 5, y1 - 5);
        g.fill(this.vpX - 1, this.vpY - 1, this.vpX + this.vpW + 1, this.vpY + this.vpH + 1, MapUi.OUTLINE);
        g.fill(this.vpX, this.vpY, this.vpX + this.vpW, this.vpY + this.vpH, MapUi.PARCHMENT);
        g.fill(this.vpX, this.vpY, this.vpX + this.vpW, this.vpY + 2, MapUi.PARCHMENT_EDGE);
        g.fill(this.vpX, this.vpY, this.vpX + 2, this.vpY + this.vpH, MapUi.PARCHMENT_EDGE);
        g.fill(this.vpX, this.vpY + this.vpH - 2, this.vpX + this.vpW, this.vpY + this.vpH, MapUi.PARCHMENT_EDGE);
        g.fill(this.vpX + this.vpW - 2, this.vpY, this.vpX + this.vpW, this.vpY + this.vpH, MapUi.PARCHMENT_EDGE);
    }

    private void drawCanvas(GuiGraphics g) {
        g.enableScissor(this.vpX, this.vpY, this.vpX + this.vpW, this.vpY + this.vpH);
        double halfW = (double)this.vpW / (2.0 * pixel);
        double halfH = (double)this.vpH / (2.0 * pixel);
        int wx0 = Mth.floor((double)(centerX - halfW)) - 1;
        int wx1 = Mth.ceil((double)(centerX + halfW)) + 1;
        int wy0 = Mth.floor((double)(centerY - halfH)) - 1;
        int wy1 = Mth.ceil((double)(centerY + halfH)) + 1;
        for (int x = Math.floorDiv(wx0, 32) * 32; x <= wx1; x += 32) {
            int sx = this.worldX(x);
            g.fill(sx, this.vpY, sx + 1, this.vpY + this.vpH, GRID);
        }
        for (int y = Math.floorDiv(wy0, 32) * 32; y <= wy1; y += 32) {
            int sy = this.worldY(y);
            g.fill(this.vpX, sy, this.vpX + this.vpW, sy + 1, GRID);
        }
        for (int ty = Math.floorDiv(wy0, 32); ty <= Math.floorDiv(wy1, 32); ++ty) {
            for (int tx = Math.floorDiv(wx0, 32); tx <= Math.floorDiv(wx1, 32); ++tx) {
                int[] tile = this.tiles.get(MapCanvasData.pack(tx, ty));
                if (tile == null) continue;
                int baseX = tx * 32;
                int baseY = ty * 32;
                for (int row = 0; row < 32; ++row) {
                    int col = 0;
                    while (col < 32) {
                        int color = tile[row * 32 + col];
                        if (color == 0) {
                            ++col;
                            continue;
                        }
                        int start = col;
                        while (col < 32 && tile[row * 32 + col] == color) {
                            ++col;
                        }
                        g.fill(this.worldX(baseX + start), this.worldY(baseY + row), this.worldX(baseX + col), this.worldY(baseY + row + 1), color);
                    }
                }
            }
        }
        this.drawMarkers(g);
        if (this.hasCompass && !this.compassDocked) {
            this.drawCompass(g, this.worldX(this.compassCanvasX), this.worldY(this.compassCanvasY));
        }
        g.disableScissor();
    }

    private void drawCompassDock(GuiGraphics g, int mx, int my) {
        if (!this.hasCompass) {
            return;
        }
        g.enableScissor(this.vpX, this.vpY, this.vpX + this.vpW, this.vpY + this.vpH);
        boolean hover = this.overDockButton(mx, my);
        MapUi.button(g, this.dockButtonX, this.dockButtonY, DOCK_BUTTON_W + 3, DOCK_BUTTON_H, hover, this.dockOpen, true);
        MapUi.icon(g, ICON_DOCK, this.dockButtonX, this.dockButtonY, DOCK_BUTTON_W, DOCK_BUTTON_H, this.dockOpen);
        if (this.dockSlide > 0.001f) {
            MapUi.casing(g, this.dockX, this.dockY, DOCK_W, DOCK_H);
            int sx = this.dockSlotX();
            int sy = this.dockSlotY();
            MapUi.fillCircle(g, sx, sy, 32, MapUi.OUTLINE);
            MapUi.fillCircle(g, sx, sy, 31, MapUi.BRASS_DARK);
            MapUi.fillCircle(g, sx, sy, 29, MapUi.WOOD_DARK);
            if (this.compassDocked) {
                this.drawCompass(g, sx, sy);
            } else {
                g.drawCenteredString(this.font, "+", sx, sy - 4, MapUi.BRASS_LIGHT);
            }
        }
        g.disableScissor();
    }

    private void drawPanel(GuiGraphics g, int mx, int my) {
        MapUi.casing(g, this.panelX, this.panelY, this.panelW, this.panelH);
        g.fill(this.panelX + RAIL_W - 1, this.panelY + 4, this.panelX + RAIL_W, this.panelY + this.panelH - 4, MapUi.ANDESITE_DARK);
        for (int i = 0; i < this.toolButtons.size(); ++i) {
            Button b = this.toolButtons.get(i);
            boolean selected = this.tool.ordinal() == i;
            MapUi.button(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), b.isHovered(), selected, true);
            MapUi.icon(g, TOOL_ICONS[i], b.getX(), b.getY(), b.getWidth(), b.getHeight(), selected);
            if (selected && this.trayOpen()) {
                g.fill(b.getX() + TOOL + 1, b.getY() + 7, b.getX() + TOOL + 2, b.getY() + 13, MapUi.OUTLINE);
                g.fill(b.getX() + TOOL + 2, b.getY() + 8, b.getX() + TOOL + 3, b.getY() + 12, MapUi.BRASS);
            }
        }
        int sepY = this.undoButton.getY() - 4;
        g.fill(this.panelX + 6, sepY, this.panelX + RAIL_W - 6, sepY + 1, MapUi.ANDESITE_DARK);
        g.fill(this.panelX + 6, sepY + 1, this.panelX + RAIL_W - 6, sepY + 2, MapUi.ANDESITE_LIGHT);
        this.drawIconButton(g, this.undoButton, ICON_UNDO, this.markers.isEmpty());
        this.drawIconButton(g, this.doneButton, ICON_DONE, false);
        Button t = this.trayToggleButton;
        MapUi.button(g, t.getX(), t.getY(), t.getWidth(), t.getHeight(), t.isHovered(), false, true);
        int ax = t.getX() + 3;
        int ay = t.getY() + t.getHeight() / 2 - 3;
        for (int i = 0; i < 4; ++i) {
            int w = this.trayCollapsed ? i : 3 - i;
            g.fill(ax + w, ay + i, ax + w + 1, ay + 7 - i, MapUi.LABEL);
        }
        if (this.trayOpen()) {
            this.drawOptions(g, mx, my);
        }
    }

    private void drawIconButton(GuiGraphics g, Button b, ResourceLocation icon, boolean dim) {
        MapUi.button(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), b.isHovered(), false, !dim);
        MapUi.icon(g, icon, b.getX(), b.getY(), b.getWidth(), b.getHeight(), false);
    }

    private void drawPanelToggle(GuiGraphics g, int mx, int my) {
        Button b = this.panelToggleButton;
        if (this.panelCollapsed) {
            MapUi.casing(g, b.getX() - 2, b.getY() - 3, b.getWidth() + 4, b.getHeight() + 6);
        }
        this.drawIconButton(g, b, this.panelCollapsed ? ICON_SHOW : ICON_HIDE, false);
    }

    private void drawOptions(GuiGraphics g, int mx, int my) {
        int x = this.optX + 3;
        int w = OPT_W - 6;
        MapUi.inset(g, this.optX, this.panelY + 3, OPT_W - 1, this.panelH - 6, MapUi.ANDESITE);
        switch (this.tool) {
            case BRUSH: {
                MapUi.label(g, this.font, Component.translatable("starnav.panel.brush_shape"), x, this.optY, w);
                for (int i = 0; i < this.brushButtons.size(); ++i) {
                    Button b = this.brushButtons.get(i);
                    boolean selected = this.brushType.ordinal() == i;
                    MapUi.button(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), b.isHovered(), selected, true);
                    MapUi.icon(g, BRUSH_ICONS[i], b.getX(), b.getY(), b.getWidth(), b.getHeight(), selected);
                }
                MapUi.label(g, this.font, Component.translatable("starnav.panel.color"), x, this.swatchY - 12, w);
                for (int i = 0; i < SWATCHES.length; ++i) {
                    int sx = this.swatchX(i);
                    int sy = this.swatchTop(i);
                    boolean selected = this.currentColor == SWATCHES[i];
                    boolean hover = MapUi.inside(mx, my, sx, sy, SWATCH, SWATCH);
                    if (selected) {
                        g.fill(sx - 2, sy - 2, sx + SWATCH + 2, sy + SWATCH + 2, MapUi.OUTLINE);
                        g.fill(sx - 1, sy - 1, sx + SWATCH + 1, sy + SWATCH + 1, MapUi.BRASS_LIGHT);
                    }
                    MapUi.inset(g, sx, sy, SWATCH, SWATCH, SWATCHES[i]);
                    if (hover && !selected) {
                        g.renderOutline(sx, sy, SWATCH, SWATCH, MapUi.IVORY);
                    }
                }
                this.drawSizeSlider(g, x, w);
                break;
            }
            case ERASER: {
                this.drawSizeSlider(g, x, w);
                MapUi.wrapped(g, this.font, Component.translatable("starnav.hint.eraser"), x, this.sliderY + 30, w, MapUi.LABEL);
                break;
            }
            case MARKER: {
                MapUi.label(g, this.font, Component.translatable("starnav.panel.marks"), x, this.optY, w);
                for (int i = 0; i < this.markerButtons.size(); ++i) {
                    Button b = this.markerButtons.get(i);
                    boolean selected = MARKERS[i] == this.markerType;
                    MapUi.button(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), b.isHovered(), selected, true);
                    MapUi.icon(g, MARKER_ICONS[MARKERS[i].ordinal()], b.getX(), b.getY(), b.getWidth(), b.getHeight(), selected);
                }
                int hy = this.markerButtons.get(this.markerButtons.size() - 1).getY() + PITCH + 4;
                MapUi.wrapped(g, this.font, Component.translatable("starnav.hint.marker"), x, hy, w, MapUi.LABEL);
                break;
            }
            case EYEDROPPER: {
                MapUi.label(g, this.font, Component.translatable("starnav.panel.color"), x, this.optY, w);
                MapUi.inset(g, x + (w - 26) / 2, this.optY + 14, 26, 26, this.currentColor);
                MapUi.wrapped(g, this.font, Component.translatable("starnav.hint.eyedropper"), x, this.optY + 46, w, MapUi.LABEL);
                break;
            }
            case PAN: {
                MapUi.label(g, this.font, Component.translatable("starnav.panel.view"), x, this.optY, w);
                int y = MapUi.wrapped(g, this.font, Component.translatable("starnav.hint.pan"), x, this.optY + 14, w, MapUi.LABEL);
                MapUi.wrapped(g, this.font, Component.translatable("starnav.hint.zoom"), x, y + 6, w, MapUi.LABEL);
                break;
            }
        }
    }

    private void drawSizeSlider(GuiGraphics g, int x, int w) {
        MapUi.label(g, this.font, Component.translatable("starnav.panel.size"), x, this.sliderY - 13, w);
        MapUi.inset(g, this.sliderX, this.sliderY, this.sliderW, 5, MapUi.ANDESITE_DEEP);
        int fill = Math.round((float)(this.brushSize - 1) / (float)(MAX_BRUSH - 1) * (float)(this.sliderW - 2));
        g.fill(this.sliderX + 1, this.sliderY + 1, this.sliderX + 1 + fill, this.sliderY + 4, MapUi.BRASS);
        int kx = this.sliderX + 1 + fill;
        MapUi.bevel(g, kx - 2, this.sliderY - 3, 5, 11, MapUi.BRASS, MapUi.BRASS_LIGHT, MapUi.BRASS_DARK);
        int dot = Math.min(10, Math.max(1, this.brushSize / 2 + 1));
        int dy = this.sliderY + 12;
        g.fill(x, dy, x + 12, dy + 12, MapUi.PARCHMENT_DARK);
        g.fill(x + 1, dy + 1, x + 12, dy + 12, MapUi.PARCHMENT);
        int c = this.tool == Tool.ERASER ? MapUi.MUTED : this.currentColor;
        g.fill(x + 6 - dot / 2, dy + 6 - dot / 2, x + 6 - dot / 2 + dot, dy + 6 - dot / 2 + dot, c);
        g.drawString(this.font, this.brushSize + " px", x + 15, dy + 2, MapUi.LABEL, false);
    }

    private int swatchX(int i) {
        return this.optX + (OPT_W - (2 * SWATCH + 4)) / 2 + i % 2 * (SWATCH + 4);
    }

    private int swatchTop(int i) {
        return this.swatchY + i / 2 * (SWATCH + 2);
    }

    private void drawTooltip(GuiGraphics g, int mx, int my) {
        List<Component> lines = this.tooltipAt(mx, my);
        if (!lines.isEmpty()) {
            g.renderComponentTooltip(this.font, lines, mx, my);
        }
    }

    private List<Component> tooltipAt(double mx, double my) {
        List<Component> lines = new ArrayList<Component>();
        if (MapDrawingScreen.inside(this.panelToggleButton, mx, my)) {
            lines.add(Component.translatable(this.panelCollapsed ? "starnav.panel.show_tip" : "starnav.panel.hide_tip"));
        } else if (this.overDockButton(mx, my)) {
            lines.add(Component.translatable("starnav.compass.dock"));
            lines.add(Component.translatable("starnav.hint.dock").withStyle(ChatFormatting.GRAY));
        }
        if (this.panelCollapsed || !lines.isEmpty()) {
            return lines;
        }
        for (int i = 0; i < this.toolButtons.size(); ++i) {
            if (!MapDrawingScreen.inside(this.toolButtons.get(i), mx, my)) continue;
            lines.add(Component.translatable(TOOL_KEYS[i]));
            lines.add(Component.translatable(TOOL_HINTS[i]).withStyle(ChatFormatting.GRAY));
            return lines;
        }
        if (MapDrawingScreen.inside(this.undoButton, mx, my)) {
            lines.add(Component.translatable("starnav.tool.undo"));
        } else if (MapDrawingScreen.inside(this.doneButton, mx, my)) {
            lines.add(Component.translatable("gui.done"));
            lines.add(Component.translatable("starnav.hint.done").withStyle(ChatFormatting.GRAY));
        } else if (MapDrawingScreen.inside(this.trayToggleButton, mx, my)) {
            lines.add(Component.translatable(this.trayCollapsed ? "starnav.panel.tray_show" : "starnav.panel.tray_hide"));
        } else if (this.trayOpen() && this.tool == Tool.BRUSH && this.swatchAt(mx, my) >= 0) {
            lines.add(Component.translatable(SWATCH_KEYS[this.swatchAt(mx, my)]));
        } else if (this.trayOpen() && (this.tool == Tool.BRUSH || this.tool == Tool.ERASER) && this.overSlider(mx, my)) {
            lines.add(Component.translatable("starnav.panel.size_tip", this.brushSize));
        } else {
            for (int i = 0; i < this.brushButtons.size(); ++i) {
                if (MapDrawingScreen.inside(this.brushButtons.get(i), mx, my)) {
                    lines.add(Component.translatable(BRUSH_KEYS[i]));
                }
            }
            for (int i = 0; i < this.markerButtons.size(); ++i) {
                if (MapDrawingScreen.inside(this.markerButtons.get(i), mx, my)) {
                    lines.add(Component.translatable("starnav.marker." + MARKERS[i].id()));
                }
            }
        }
        return lines;
    }

    private void drawPreview(GuiGraphics g, int x, int y) {
        if (!this.overCanvas(x, y) || this.overCompass(x, y) || this.overPanel(x, y) || this.overDock(x, y) || this.overDockButton(x, y) || this.panning || this.draggingCompass || this.tool == Tool.PAN || this.tool == Tool.EYEDROPPER) {
            return;
        }
        if (this.tool == Tool.MARKER) {
            MapUi.blit(g, MARKER_ICONS[this.markerType.ordinal()], x - 8, y - 8, 16);
        } else {
            int size = Math.max(3, (int)Math.round((double)this.brushSize * pixel));
            g.renderOutline(x - size / 2, y - size / 2, size, size, this.tool == Tool.ERASER ? -5162450 : this.currentColor);
        }
    }

    private void drawCompass(GuiGraphics g, int cx, int cy) {
        int lift = this.draggingCompass ? 4 : 0;
        if (this.draggingCompass) {
            MapUi.fillCircle(g, cx + 4, cy + 5, 32, 1427113990);
        }
        g.pose().pushPose();
        g.pose().translate((float)cx, (float)(cy - lift), 0.0f);
        g.pose().mulPose(Axis.ZP.rotationDegrees(this.draggingCompass ? 8.0f : 0.0f));
        MapUi.fillCircle(g, 0, 0, 31, MapUi.OUTLINE);
        MapUi.fillCircle(g, 0, 0, 30, MapUi.BRASS_DARK);
        MapUi.fillCircle(g, 0, 0, 29, MapUi.BRASS);
        MapUi.fillCircle(g, 0, 0, 27, MapUi.OUTLINE);
        MapUi.fillCircle(g, 0, 0, 26, MapUi.IVORY);
        for (int deg = 0; deg < 360; deg += 15) {
            float a = (float)Math.toRadians(deg);
            int r = deg % 45 == 0 ? 19 : 22;
            int x = Math.round(Mth.sin((float)a) * (float)r);
            int y = -Math.round(Mth.cos((float)a) * (float)r);
            g.fill(x, y, x + 1, y + 1, -10861006);
        }
        g.drawString(this.font, "N", -this.font.width("N") / 2, -21, -5162450, false);
        g.drawString(this.font, "S", -this.font.width("S") / 2, 14, MapUi.LABEL, false);
        g.drawString(this.font, "W", -18 - this.font.width("W") / 2, -4, MapUi.LABEL, false);
        g.drawString(this.font, "E", 18 - this.font.width("E") / 2, -4, MapUi.LABEL, false);
        float yaw = Minecraft.getInstance().player == null ? 0.0f : Minecraft.getInstance().player.getYRot();
        g.pose().pushPose();
        g.pose().mulPose(Axis.ZP.rotationDegrees(yaw + 180.0f));
        g.fill(-2, -16, 3, 0, -2542038);
        g.fill(-2, 0, 3, 16, -14270901);
        g.fill(-3, -3, 4, 4, MapUi.OUTLINE);
        g.fill(-2, -2, 3, 3, MapUi.BRASS);
        g.pose().popPose();
        g.pose().popPose();
    }

    private void drawMarkers(GuiGraphics g) {
        for (MapMarker marker : this.markers) {
            int x = this.worldX(marker.x());
            int y = this.worldY(marker.y());
            if (pixel < 1.5) {
                g.fill(x - 3, y - 3, x + 4, y + 4, marker.type().swatchColor);
                continue;
            }
            MapUi.blit(g, MARKER_ICONS[marker.type().ordinal()], x - 8, y - 8, 16);
        }
    }

    public boolean mouseClicked(double x, double y, int button) {
        if (MapDrawingScreen.inside(this.panelToggleButton, x, y) || MapDrawingScreen.inside(this.trayToggleButton, x, y)) {
            return super.mouseClicked(x, y, button);
        }
        if (button == 0 && this.overDockButton(x, y)) {
            this.dockOpen = !this.dockOpen;
            return true;
        }
        if (button == 0 && this.overCompass(x, y) && !this.overPanel(x, y)) {
            if (this.compassDocked) {
                this.compassDocked = false;
                this.compassCanvasX = this.screenX(this.dockSlotX());
                this.compassCanvasY = this.screenY(this.dockSlotY());
                this.compassGrabY = 0.0;
                this.compassGrabX = 0.0;
            } else {
                this.compassGrabX = x - (double)this.worldX(this.compassCanvasX);
                this.compassGrabY = y - (double)this.worldY(this.compassCanvasY);
            }
            this.draggingCompass = true;
            this.panning = false;
            this.dirty = true;
            return true;
        }
        if (!this.panelCollapsed) {
            int swatch;
            if (this.trayOpen() && this.tool == Tool.BRUSH && (swatch = this.swatchAt(x, y)) >= 0) {
                this.currentColor = SWATCHES[swatch];
                return true;
            }
            if (this.trayOpen() && (this.tool == Tool.BRUSH || this.tool == Tool.ERASER) && this.overSlider(x, y)) {
                this.draggingSize = true;
                this.setSize(x);
                return true;
            }
            for (Button control : this.allButtons()) {
                if (control == this.panelToggleButton || control == this.trayToggleButton || !control.visible || !control.active || !MapDrawingScreen.inside(control, x, y)) continue;
                return super.mouseClicked(x, y, button);
            }
            if (this.overPanel(x, y)) {
                return true;
            }
        }
        if (this.overDock(x, y)) {
            return true;
        }
        if (this.overCanvas(x, y)) {
            if (button == 2 || this.spaceDown || this.tool == Tool.PAN) {
                this.panning = true;
                return true;
            }
            if (this.tool == Tool.EYEDROPPER) {
                int color = this.getPixel(this.screenX(x), this.screenY(y));
                if (color != 0) {
                    this.currentColor = color;
                }
                this.tool = Tool.BRUSH;
                this.updateUiLayout();
                return true;
            }
            if (this.tool == Tool.MARKER) {
                if (button == 0) {
                    this.addMarker(x, y);
                } else if (button == 1) {
                    this.removeMarker(x, y);
                }
                return true;
            }
            this.paint(x, y, button == 1 || this.tool == Tool.ERASER);
            this.lastX = x;
            this.lastY = y;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    private List<Button> allButtons() {
        ArrayList<Button> result = new ArrayList<Button>(this.toolButtons);
        result.addAll(List.of(this.undoButton, this.doneButton, this.panelToggleButton, this.trayToggleButton));
        result.addAll(this.brushButtons);
        result.addAll(this.markerButtons);
        return result;
    }

    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (this.draggingCompass) {
            int sx = Mth.clamp((int)((int)Math.round(x - this.compassGrabX)), (int)(this.vpX + 27 + 5), (int)(this.vpX + this.vpW - 27 - 5));
            int sy = Mth.clamp((int)((int)Math.round(y - this.compassGrabY)), (int)(this.vpY + 27 + 5), (int)(this.vpY + this.vpH - 27 - 5));
            this.compassCanvasX = this.screenX(sx);
            this.compassCanvasY = this.screenY(sy);
            this.dirty = true;
            return true;
        }
        if (this.draggingSize) {
            this.setSize(x);
            return true;
        }
        if (this.panning) {
            centerX -= dx / pixel;
            centerY -= dy / pixel;
            return true;
        }
        if (!(this.overPanel(x, y) || this.overDock(x, y) || this.overCompass(x, y) || !this.overCanvas(x, y) || this.tool != Tool.BRUSH && this.tool != Tool.ERASER)) {
            if (!Double.isNaN(this.lastX)) {
                int steps = Math.max(1, (int)Math.ceil(Math.hypot(x - this.lastX, y - this.lastY) / Math.max(1.0, pixel)));
                for (int i = 1; i <= steps; ++i) {
                    double t = (double)i / (double)steps;
                    this.paint(Mth.lerp((double)t, (double)this.lastX, (double)x), Mth.lerp((double)t, (double)this.lastY, (double)y), button == 1 || this.tool == Tool.ERASER);
                }
            }
            this.lastX = x;
            this.lastY = y;
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    public boolean mouseReleased(double x, double y, int button) {
        double dy;
        double dx;
        if (this.draggingCompass && this.dockOpen && this.dockSlide > 0.8f && (dx = x - (double)this.dockSlotX()) * dx + (dy = y - (double)this.dockSlotY()) * dy <= 1521.0) {
            this.compassDocked = true;
            this.dirty = true;
        }
        this.draggingSize = false;
        this.panning = false;
        this.draggingCompass = false;
        this.lastY = Double.NaN;
        this.lastX = Double.NaN;
        return super.mouseReleased(x, y, button);
    }

    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (!this.overCanvas(x, y) || this.overPanel(x, y) || this.overDock(x, y) || this.overCompass(x, y)) {
            return super.mouseScrolled(x, y, sx, sy);
        }
        double wx = centerX + (x - ((double)this.vpX + (double)this.vpW / 2.0)) / pixel;
        double wy = centerY + (y - ((double)this.vpY + (double)this.vpH / 2.0)) / pixel;
        pixel = Mth.clamp((double)(pixel + (sy > 0.0 ? 0.5 : -0.5)), (double)0.5, (double)8.0);
        centerX = wx - (x - ((double)this.vpX + (double)this.vpW / 2.0)) / pixel;
        centerY = wy - (y - ((double)this.vpY + (double)this.vpH / 2.0)) / pixel;
        return true;
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 32) {
            this.spaceDown = true;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    public boolean keyReleased(int key, int scan, int mods) {
        if (key == 32) {
            this.spaceDown = false;
            return true;
        }
        return super.keyReleased(key, scan, mods);
    }

    private void paint(double sx, double sy, boolean erase) {
        int cx = this.screenX(sx);
        int cy = this.screenY(sy);
        int half = Math.max(0, this.brushSize / 2);
        Random random = new Random();
        for (int y = -half; y <= half; ++y) {
            for (int x = -half; x <= half; ++x) {
                double distance = Math.hypot(x, y);
                boolean inside = switch (this.brushType) {
                    case HARD_SQUARE -> true;
                    case SOFT_ROUND -> distance <= (double)half + 0.5;
                    case CALLIGRAPHY -> Math.abs(x + y) <= Math.max(1, half / 2) && distance <= (double)(half + 1);
                    case TEXTURED -> distance <= (double)half + 0.5 && random.nextFloat() > 0.28f;
                };
                if (!inside) continue;
                this.setPixel(cx + x, cy + y, erase ? 0 : this.currentColor);
            }
        }
        this.dirty = true;
    }

    private void addMarker(double x, double y) {
        if (this.markers.size() < 512) {
            this.markers.add(new MapMarker(this.screenX(x), this.screenY(y), this.markerType));
            this.dirty = true;
        }
    }

    private void removeMarker(double x, double y) {
        MapMarker best = null;
        double bestDistance = 14.0;
        for (MapMarker marker : this.markers) {
            double distance = Math.hypot((double)this.worldX(marker.x()) - x, (double)this.worldY(marker.y()) - y);
            if (!(distance < bestDistance)) continue;
            bestDistance = distance;
            best = marker;
        }
        if (best != null) {
            this.markers.remove(best);
            this.dirty = true;
        }
    }

    private void undoMarker() {
        if (!this.markers.isEmpty()) {
            this.markers.remove(this.markers.size() - 1);
            this.dirty = true;
        }
    }

    private int getPixel(int x, int y) {
        int[] tile = this.tiles.get(MapCanvasData.pack(Math.floorDiv(x, 32), Math.floorDiv(y, 32)));
        return tile == null ? 0 : tile[Math.floorMod(y, 32) * 32 + Math.floorMod(x, 32)];
    }

    private void setPixel(int x, int y, int color) {
        long key = MapCanvasData.pack(Math.floorDiv(x, 32), Math.floorDiv(y, 32));
        int[] tile = this.tiles.get(key);
        if (tile == null) {
            if (color == 0 || this.tiles.size() >= 4096) {
                return;
            }
            tile = new int[1024];
            this.tiles.put(key, tile);
        }
        tile[Math.floorMod((int)y, (int)32) * 32 + Math.floorMod((int)x, (int)32)] = color;
    }

    private boolean overCanvas(double x, double y) {
        return x >= (double)this.vpX && x < (double)(this.vpX + this.vpW) && y >= (double)this.vpY && y < (double)(this.vpY + this.vpH);
    }

    private boolean overCompass(double x, double y) {
        if (!this.hasCompass) {
            return false;
        }
        int cx = this.compassDocked ? this.dockSlotX() : this.worldX(this.compassCanvasX);
        int cy = this.compassDocked ? this.dockSlotY() : this.worldY(this.compassCanvasY);
        if (this.compassDocked && this.dockSlide < 0.8f) {
            return false;
        }
        double dx = x - (double)cx;
        double dy = y - (double)cy;
        return dx * dx + dy * dy <= 1156.0;
    }

    private boolean overDockButton(double x, double y) {
        return this.hasCompass && x >= (double)this.dockButtonX && x < (double)(this.dockButtonX + DOCK_BUTTON_W) && y >= (double)this.dockButtonY && y < (double)(this.dockButtonY + DOCK_BUTTON_H);
    }

    private boolean overDock(double x, double y) {
        return this.hasCompass && this.dockSlide > 0.01f && x >= (double)(this.dockX - 2) && x < (double)(this.dockX + DOCK_W + 2) && y >= (double)(this.dockY - 2) && y < (double)(this.dockY + DOCK_H + 2);
    }

    private int dockSlotX() {
        return this.dockX + DOCK_W / 2;
    }

    private int dockSlotY() {
        return this.dockY + DOCK_H / 2;
    }

    private boolean overPanel(double x, double y) {
        if (this.panelCollapsed) {
            return MapDrawingScreen.inside(this.panelToggleButton, x, y);
        }
        return x >= (double)this.panelX && x < (double)(this.panelX + this.panelW) && y >= (double)this.panelY && y < (double)(this.panelY + this.panelH);
    }

    private boolean overSlider(double x, double y) {
        return x >= (double)(this.sliderX - 3) && x <= (double)(this.sliderX + this.sliderW + 3) && y >= (double)(this.sliderY - 4) && y <= (double)(this.sliderY + 9);
    }

    private static boolean inside(Button b, double x, double y) {
        return b != null && b.visible && x >= (double)b.getX() && x < (double)(b.getX() + b.getWidth()) && y >= (double)b.getY() && y < (double)(b.getY() + b.getHeight());
    }

    private int swatchAt(double mx, double my) {
        for (int i = 0; i < SWATCHES.length; ++i) {
            if (!MapUi.inside(mx, my, this.swatchX(i), this.swatchTop(i), SWATCH, SWATCH)) continue;
            return i;
        }
        return -1;
    }

    private void setSize(double x) {
        float t = (float)Mth.clamp((double)((x - (double)this.sliderX) / (double)this.sliderW), (double)0.0, (double)1.0);
        this.brushSize = 1 + Math.round(t * 19.0f);
    }

    private int worldX(int x) {
        return this.vpX + this.vpW / 2 + (int)Math.round(((double)x - centerX) * pixel);
    }

    private int worldY(int y) {
        return this.vpY + this.vpH / 2 + (int)Math.round(((double)y - centerY) * pixel);
    }

    private int screenX(double x) {
        return Mth.floor((double)(centerX + (x - ((double)this.vpX + (double)this.vpW / 2.0)) / pixel));
    }

    private int screenY(double y) {
        return Mth.floor((double)(centerY + (y - ((double)this.vpY + (double)this.vpH / 2.0)) / pixel));
    }

    public void onClose() {
        if (this.dirty) {
            MapCanvasData data = MapCanvasData.of(this.tiles, this.markers, this.compassCanvasX, this.compassCanvasY, this.compassDocked);
            PacketDistributor.sendToServer((CustomPacketPayload)new MapSavePayload(this.hand == InteractionHand.MAIN_HAND, data), (CustomPacketPayload[])new CustomPacketPayload[0]);
            Minecraft.getInstance().player.getItemInHand(this.hand).set(ModDataComponents.MAP_CANVAS.get(), data);
        }
        super.onClose();
    }

    public boolean isPauseScreen() {
        return false;
    }

    static {
        for (MapMarkerType type : MapMarkerType.values()) {
            MapDrawingScreen.MARKER_ICONS[type.ordinal()] = MapUi.icon("marker_" + type.id());
        }
        pixel = 4.0;
    }

    private static enum Tool {
        BRUSH,
        ERASER,
        EYEDROPPER,
        MARKER,
        PAN;

    }

    private static enum BrushType {
        HARD_SQUARE,
        SOFT_ROUND,
        CALLIGRAPHY,
        TEXTURED;

    }
}
