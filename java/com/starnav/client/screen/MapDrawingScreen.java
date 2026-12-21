/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.math.Axis
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphics
 *  net.minecraft.client.gui.components.Button
 *  net.minecraft.client.gui.components.events.GuiEventListener
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.util.Mth
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.neoforged.neoforge.network.PacketDistributor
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

public final class MapDrawingScreen
extends Screen {
    private static final int TILE = 32;
    private static final int ICON_SRC = 32;
    private static final int ICON_SIZE = 16;
    private static final int TOOL = 28;
    private static final int GAP = 4;
    private static final int RAIL_H = 44;
    private static final int TRAY_H = 58;
    private static final int TRAY_TAB_H = 18;
    private static final int MAX_BRUSH = 20;
    private static final int TRAY_TOGGLE_W = 18;
    private static final int TRAY_TOGGLE_H = 36;
    private static final int COMPASS_R = 27;
    private static final int DOCK_W = 88;
    private static final int DOCK_H = 78;
    private static final int DOCK_BUTTON_W = 20;
    private static final int DOCK_BUTTON_H = 52;
    private static final double MIN_ZOOM = 0.5;
    private static final double MAX_ZOOM = 8.0;
    private static final int PARCHMENT = -1517136;
    private static final int GRID = 609961520;
    private static final int WALNUT = -14018032;
    private static final int WALNUT_LIGHT = -11915232;
    private static final int WALNUT_HOVER = -10798555;
    private static final int BRASS = -6655692;
    private static final int BRASS_LIGHT = -3102628;
    private static final int IVORY = -989753;
    private static final int RED = -5162450;
    private static final ResourceLocation ICON_BRUSH = MapDrawingScreen.icon("tool_brush");
    private static final ResourceLocation ICON_ERASER = MapDrawingScreen.icon("tool_eraser");
    private static final ResourceLocation ICON_EYEDROPPER = MapDrawingScreen.icon("tool_eyedropper");
    private static final ResourceLocation ICON_MARKER = MapDrawingScreen.icon("tool_marker");
    private static final ResourceLocation[] BRUSH_ICONS = new ResourceLocation[]{MapDrawingScreen.icon("brush_hard_square"), MapDrawingScreen.icon("brush_soft_round"), MapDrawingScreen.icon("brush_calligraphy"), MapDrawingScreen.icon("brush_textured")};
    private static final ResourceLocation[] MARKER_ICONS = new ResourceLocation[MapMarkerType.values().length];
    private static final int[] SWATCHES = new int[]{-13621473, -9418964, -13275480, -9066033, -13214154, -9267881, -8947859, -3033492, -5162450, -989753};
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
    private int railX;
    private int railY;
    private int railW;
    private int railOpenY;
    private int trayX;
    private int trayY;
    private int trayW;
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
    private float panelSlide;
    private float traySlide;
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
    private Button brushButton;
    private Button eraserButton;
    private Button eyedropperButton;
    private Button markerButton;
    private Button panButton;
    private Button undoButton;
    private Button doneButton;
    private Button panelToggleButton;
    private Button trayToggleButton;
    private final List<Button> brushButtons = new ArrayList<Button>();
    private final List<Button> markerButtons = new ArrayList<Button>();

    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath((String)"starnav", (String)("textures/gui/map/" + name + ".png"));
    }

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
        this.brushButtons.clear();
        this.markerButtons.clear();
        LocalPlayer player = Minecraft.getInstance().player;
        this.hasCompass = player != null && player.getInventory().hasAnyMatching(stack -> stack.is(Items.COMPASS) || stack.is((Item)ModItems.MARINERS_COMPASS.get()));
        int margin = Math.max(12, this.width / 90);
        this.railW = Math.min(590, this.width - 24);
        this.railX = (this.width - this.railW) / 2;
        this.railY = this.railOpenY = this.height - 44 - margin;
        this.vpX = margin + 18;
        this.vpY = margin + 12;
        this.vpW = this.width - this.vpX * 2;
        this.vpH = Math.max(100, this.height - this.vpY - margin - 8);
        this.trayW = 270;
        this.trayX = this.vpX + 8;
        this.trayY = this.railY - 58 - 8;
        if (this.compassCanvasX == Integer.MIN_VALUE || this.compassCanvasY == Integer.MIN_VALUE) {
            this.compassCanvasX = this.screenX(this.vpX + this.vpW - 27 - 14);
            this.compassCanvasY = this.screenY(this.vpY + 27 + 14);
        }
        int x = this.railX + 12;
        int y = this.railY + 8;
        this.brushButton = this.addTool(x, y, Tool.BRUSH);
        this.eraserButton = this.addTool(x += 32, y, Tool.ERASER);
        this.eyedropperButton = this.addTool(x += 32, y, Tool.EYEDROPPER);
        this.markerButton = this.addTool(x += 32, y, Tool.MARKER);
        this.panButton = this.addTool(x += 32, y, Tool.PAN);
        this.sliderX = x += 42;
        this.sliderY = this.railY + 21;
        this.sliderW = 78;
        this.undoButton = (Button)this.addRenderableWidget(Button.builder((Component)Component.empty(), b -> this.undoMarker()).bounds(x += this.sliderW + 50, y, 28, 28).build());
        this.doneButton = (Button)this.addRenderableWidget(Button.builder((Component)Component.empty(), b -> this.onClose()).bounds(x += 32, y, Math.max(56, this.railX + this.railW - 12 - x), 28).build());
        int bx = this.trayX + 10;
        int by = this.trayY + 25;
        for (BrushType brushType : BrushType.values()) {
            Button b2 = (Button)this.addRenderableWidget(Button.builder((Component)Component.empty(), ignored -> {
                this.brushType = brushType;
            }).bounds(bx, by, 24, 24).build());
            this.brushButtons.add(b2);
            bx += 28;
        }
        bx = this.trayX + 12;
        by = this.trayY + 28;
        for (Enum enum_ : MARKERS) {
            Button b2 = (Button)this.addRenderableWidget(Button.builder((Component)Component.empty(), arg_0 -> this.lambda$init$4((MapMarkerType)enum_, arg_0)).bounds(bx, by, 18, 18).build());
            this.markerButtons.add(b2);
            bx += 22;
        }
        this.panelToggleButton = (Button)this.addRenderableWidget(Button.builder((Component)Component.empty(), b -> this.togglePanel()).bounds(this.railX + this.railW - 96, this.railOpenY - 20, 92, 18).build());
        this.trayToggleButton = (Button)this.addRenderableWidget(Button.builder((Component)Component.empty(), b -> this.toggleTray()).bounds(this.trayX + this.trayW - 2, this.trayY + 11, 18, 36).build());
        this.dockY = this.vpY + 12;
        this.lastFrameNanos = System.nanoTime();
        this.updateUiLayout();
    }

    private Button addTool(int x, int y, Tool selected) {
        return (Button)this.addRenderableWidget(Button.builder((Component)Component.empty(), b -> {
            this.tool = selected;
            if (this.tool == Tool.BRUSH || this.tool == Tool.MARKER) {
                this.trayCollapsed = false;
            }
            this.updateUiLayout();
        }).bounds(x, y, 28, 28).build());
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
        this.panelSlide = MapDrawingScreen.approach(this.panelSlide, this.panelCollapsed ? 1.0f : 0.0f, factor);
        this.traySlide = MapDrawingScreen.approach(this.traySlide, this.trayCollapsed ? 1.0f : 0.0f, factor);
        this.dockSlide = MapDrawingScreen.approach(this.dockSlide, this.dockOpen ? 1.0f : 0.0f, factor);
        this.updateUiLayout();
    }

    private static float approach(float value, float target, float factor) {
        return Math.abs(target - (value += (target - value) * factor)) < 0.001f ? target : value;
    }

    private void updateUiLayout() {
        int margin = Math.max(12, this.width / 90);
        float panelEase = MapDrawingScreen.easeOut(this.panelSlide);
        this.railY = Math.round(Mth.lerp((float)panelEase, (float)this.railOpenY, (float)(this.height + 58 + 8)));
        this.sliderY = this.railY + 21;
        this.panelToggleButton.setX(this.railX + this.railW - 96);
        this.panelToggleButton.setY(Math.round(Mth.lerp((float)panelEase, (float)(this.railOpenY - 20), (float)(this.height - margin - 18))));
        int trayOpenY = this.railY - 58 - 8;
        int trayClosedY = this.railY - 18 - 5;
        this.trayY = Math.round(Mth.lerp((float)MapDrawingScreen.easeOut(this.traySlide), (float)trayOpenY, (float)trayClosedY));
        int visibleTrayHeight = Math.round(Mth.lerp((float)MapDrawingScreen.easeOut(this.traySlide), (float)58.0f, (float)18.0f));
        this.trayToggleButton.setX(this.trayX + this.trayW - 2);
        this.trayToggleButton.setY(this.trayY + (visibleTrayHeight - 36) / 2);
        int x = this.railX + 12;
        int y = this.railY + 8;
        MapDrawingScreen.setPos(this.brushButton, x, y);
        MapDrawingScreen.setPos(this.eraserButton, x += 32, y);
        MapDrawingScreen.setPos(this.eyedropperButton, x += 32, y);
        MapDrawingScreen.setPos(this.markerButton, x += 32, y);
        MapDrawingScreen.setPos(this.panButton, x += 32, y);
        this.sliderX = x += 42;
        MapDrawingScreen.setPos(this.undoButton, x += this.sliderW + 50, y);
        MapDrawingScreen.setPos(this.doneButton, x += 32, y);
        int bx = this.trayX + 10;
        int by = this.trayY + 25;
        for (Button b : this.brushButtons) {
            MapDrawingScreen.setPos(b, bx, by);
            bx += 28;
        }
        bx = this.trayX + 12;
        by = this.trayY + 28;
        for (Button b : this.markerButtons) {
            MapDrawingScreen.setPos(b, bx, by);
            bx += 22;
        }
        boolean panelVisible = !this.panelCollapsed && this.panelSlide < 0.995f;
        boolean panelActive = !this.panelCollapsed && this.panelSlide < 0.05f;
        for (Button b : List.of(this.brushButton, this.eraserButton, this.eyedropperButton, this.markerButton, this.panButton, this.undoButton, this.doneButton)) {
            b.visible = panelVisible;
            b.active = panelActive;
        }
        boolean trayContentVisible = panelVisible && !this.trayCollapsed;
        boolean trayContentActive = panelActive && !this.trayCollapsed && this.traySlide < 0.05f;
        this.trayToggleButton.visible = panelVisible && (this.tool == Tool.BRUSH || this.tool == Tool.MARKER);
        this.trayToggleButton.active = panelActive;
        for (Button b : this.brushButtons) {
            b.visible = trayContentVisible && this.tool == Tool.BRUSH;
            b.active = trayContentActive;
        }
        for (Button b : this.markerButtons) {
            b.visible = trayContentVisible && this.tool == Tool.MARKER;
            b.active = trayContentActive;
        }
        int dockHiddenX = this.vpX + this.vpW + 6;
        int dockOpenX = this.vpX + this.vpW - 88 - 18;
        this.dockX = Math.round(Mth.lerp((float)MapDrawingScreen.easeOut(this.dockSlide), (float)dockHiddenX, (float)dockOpenX));
        this.dockButtonX = this.dockX - 20;
        this.dockButtonY = this.dockY + 13;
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
        g.fill(0, 0, this.width, this.height, -15200245);
        this.drawWorkbench(g);
        this.drawParchment(g);
        this.drawCanvas(g);
        this.drawCompassDock(g, mx, my);
        if (this.panelSlide < 0.999f) {
            this.drawTray(g);
            this.drawRail(g);
        }
        this.drawButtonSkins(g);
        if (!this.panelCollapsed && this.panelSlide < 0.995f) {
            this.drawIcons(g);
            this.drawSelections(g);
        }
        this.drawPreview(g, mx, my);
        this.drawTooltip(g, mx, my);
    }

    private void drawWorkbench(GuiGraphics g) {
        g.fill(this.vpX - 22, this.vpY - 8, this.vpX - 12, this.vpY + this.vpH + 8, -14018032);
        g.fill(this.vpX + this.vpW + 12, this.vpY - 8, this.vpX + this.vpW + 22, this.vpY + this.vpH + 8, -14018032);
        g.fill(this.vpX - 20, this.vpY - 6, this.vpX - 17, this.vpY + this.vpH + 6, -11915232);
        g.fill(this.vpX + this.vpW + 15, this.vpY - 6, this.vpX + this.vpW + 18, this.vpY + this.vpH + 6, -11915232);
        for (int y = this.vpY - 5; y < this.vpY + this.vpH + 5; y += 18) {
            g.fill(this.vpX - 24, y, this.vpX - 10, y + 3, -6655692);
            g.fill(this.vpX + this.vpW + 10, y, this.vpX + this.vpW + 24, y + 3, -6655692);
        }
    }

    private void drawParchment(GuiGraphics g) {
        g.fill(this.vpX - 5, this.vpY - 5, this.vpX + this.vpW + 5, this.vpY + this.vpH + 5, -15725816);
        g.fill(this.vpX - 3, this.vpY - 3, this.vpX + this.vpW + 3, this.vpY + this.vpH + 3, -6655692);
        g.fill(this.vpX, this.vpY, this.vpX + this.vpW, this.vpY + this.vpH, -1517136);
        for (int y = this.vpY; y < this.vpY + this.vpH; y += 16) {
            g.fill(this.vpX, y, this.vpX + this.vpW, y + 1, (y / 16 & 1) == 0 ? 174803499 : 106645040);
        }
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
            g.fill(sx, this.vpY, sx + 1, this.vpY + this.vpH, 609961520);
        }
        for (int y = Math.floorDiv(wy0, 32) * 32; y <= wy1; y += 32) {
            int sy = this.worldY(y);
            g.fill(this.vpX, sy, this.vpX + this.vpW, sy + 1, 609961520);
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
        g.enableScissor(this.vpX, this.vpY, this.vpX + this.vpW + 1, this.vpY + this.vpH);
        boolean hover = this.overDockButton(mx, my);
        g.fill(this.dockButtonX, this.dockButtonY, this.dockButtonX + 20, this.dockButtonY + 52, -15725816);
        g.fill(this.dockButtonX + 1, this.dockButtonY + 1, this.dockButtonX + 20 - 1, this.dockButtonY + 52 - 1, -6655692);
        g.fill(this.dockButtonX + 2, this.dockButtonY + 2, this.dockButtonX + 20 - 2, this.dockButtonY + 52 - 2, hover ? -10798555 : -11915232);
        g.drawCenteredString(this.font, this.dockOpen ? ">" : "<", this.dockButtonX + 10, this.dockButtonY + 26 - 4, -989753);
        if (this.dockSlide > 0.001f) {
            g.fill(this.dockX - 2, this.dockY - 2, this.dockX + 88 + 2, this.dockY + 78 + 2, -15725816);
            g.fill(this.dockX, this.dockY, this.dockX + 88, this.dockY + 78, -14018032);
            int sx = this.dockSlotX();
            int sy = this.dockSlotY();
            MapDrawingScreen.fillCircle(g, sx + 2, sy + 3, 32, -15725816);
            MapDrawingScreen.fillCircle(g, sx, sy, 30, -10863835);
            MapDrawingScreen.fillCircle(g, sx, sy, 27, -15331831);
            if (this.compassDocked) {
                this.drawCompass(g, sx, sy);
            } else {
                g.drawCenteredString(this.font, "+", sx, sy - 4, -3102628);
            }
            g.fill(this.dockX - 2, this.dockY - 2, this.dockX + 88 + 2, this.dockY + 3, -15725816);
            g.fill(this.dockX - 2, this.dockY + 78 - 3, this.dockX + 88 + 2, this.dockY + 78 + 2, -15725816);
            g.fill(this.dockX + 88 - 7, this.dockY - 2, this.dockX + 88 + 2, this.dockY + 78 + 2, -15725816);
            g.fill(this.dockX + 3, this.dockY + 3, this.dockX + 88 - 7, this.dockY + 5, -6655692);
        }
        g.disableScissor();
    }

    private void drawTray(GuiGraphics g) {
        if (this.tool != Tool.BRUSH && this.tool != Tool.MARKER) {
            return;
        }
        int visibleHeight = Math.round(Mth.lerp((float)MapDrawingScreen.easeOut(this.traySlide), (float)58.0f, (float)18.0f));
        g.enableScissor(this.trayX - 3, this.trayY - 3, this.trayX + this.trayW + 18 + 3, this.trayY + visibleHeight + 3);
        g.fill(this.trayX - 2, this.trayY - 2, this.trayX + this.trayW + 2, this.trayY + 58 + 2, -15725816);
        g.fill(this.trayX, this.trayY, this.trayX + this.trayW, this.trayY + 58, -12966376);
        g.fill(this.trayX + 3, this.trayY + 3, this.trayX + this.trayW - 3, this.trayY + 5, -6655692);
        g.drawString(this.font, (Component)Component.translatable((String)(this.tool == Tool.BRUSH ? "starnav.panel.brushes" : "starnav.panel.symbols")), this.trayX + 10, this.trayY + 9, -989753, false);
        if (this.tool == Tool.BRUSH && !this.trayCollapsed) {
            int start = this.trayX + 142;
            for (int i = 0; i < SWATCHES.length; ++i) {
                int x = start + i % 5 * 22;
                int y = this.trayY + 10 + i / 5 * 22;
                g.fill(x - 1, y - 1, x + 19, y + 19, this.currentColor == SWATCHES[i] ? -3102628 : -14018032);
                g.fill(x + 2, y + 2, x + 16, y + 16, SWATCHES[i]);
            }
        }
        g.disableScissor();
    }

    private void drawRail(GuiGraphics g) {
        g.fill(this.railX - 3, this.railY - 3, this.railX + this.railW + 3, this.railY + 44 + 3, -15725816);
        g.fill(this.railX - 1, this.railY - 1, this.railX + this.railW + 1, this.railY + 44 + 1, -6655692);
        g.fill(this.railX, this.railY, this.railX + this.railW, this.railY + 44, -14018032);
        g.fill(this.railX + 3, this.railY + 3, this.railX + this.railW - 3, this.railY + 6, -11915232);
        g.drawString(this.font, (Component)Component.translatable((String)"starnav.panel.size"), this.sliderX, this.railY + 7, -3102628, false);
        g.fill(this.sliderX, this.sliderY, this.sliderX + this.sliderW, this.sliderY + 4, -15594231);
        int fill = Math.round((float)(this.brushSize - 1) / 19.0f * (float)this.sliderW);
        g.fill(this.sliderX, this.sliderY, this.sliderX + fill, this.sliderY + 4, -3102628);
        g.fill(this.sliderX + fill - 2, this.sliderY - 3, this.sliderX + fill + 2, this.sliderY + 7, -989753);
        g.drawString(this.font, this.brushSize + "px", this.sliderX + this.sliderW + 5, this.railY + 17, -989753, false);
    }

    private void drawButtonSkins(GuiGraphics g) {
        for (Button b : this.allButtons()) {
            if (b == null || !b.visible) continue;
            if (this.markerButtons.contains(b)) {
                MapDrawingScreen.markerStamp(g, b);
                continue;
            }
            MapDrawingScreen.skin(g, b);
        }
        if (!this.panelCollapsed && this.panelSlide < 0.995f) {
            g.drawCenteredString(this.font, "PAN", this.panButton.getX() + 14, this.panButton.getY() + 10, -989753);
            g.drawCenteredString(this.font, "<", this.undoButton.getX() + 14, this.undoButton.getY() + 10, -989753);
            g.drawCenteredString(this.font, (Component)Component.translatable((String)"gui.done"), this.doneButton.getX() + this.doneButton.getWidth() / 2, this.doneButton.getY() + 10, -989753);
        }
        g.drawCenteredString(this.font, (Component)Component.translatable((String)(this.panelCollapsed ? "starnav.panel.show" : "starnav.panel.hide")), this.panelToggleButton.getX() + this.panelToggleButton.getWidth() / 2, this.panelToggleButton.getY() + 5, -989753);
        if (this.trayToggleButton.visible) {
            g.drawCenteredString(this.font, this.trayCollapsed ? "^" : "v", this.trayToggleButton.getX() + this.trayToggleButton.getWidth() / 2, this.trayToggleButton.getY() + this.trayToggleButton.getHeight() / 2 - 4, -989753);
        }
    }

    private List<Button> allButtons() {
        ArrayList<Button> result = new ArrayList<Button>(List.of(this.brushButton, this.eraserButton, this.eyedropperButton, this.markerButton, this.panButton, this.undoButton, this.doneButton, this.panelToggleButton, this.trayToggleButton));
        result.addAll(this.brushButtons);
        result.addAll(this.markerButtons);
        return result;
    }

    private static void skin(GuiGraphics g, Button b) {
        int x = b.getX();
        int y = b.getY();
        int w = b.getWidth();
        int h = b.getHeight();
        int face = b.isHoveredOrFocused() ? -10798555 : -11915232;
        g.fill(x, y, x + w, y + h, -15725816);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, -6655692);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, face);
        g.fill(x + 3, y + 3, x + w - 3, y + 4, b.isHoveredOrFocused() ? -3102628 : -6655692);
    }

    private static void markerStamp(GuiGraphics g, Button b) {
        int cx = b.getX() + b.getWidth() / 2;
        int cy = b.getY() + b.getHeight() / 2;
        MapDrawingScreen.fillCircle(g, cx, cy, 9, -15725816);
        MapDrawingScreen.fillCircle(g, cx, cy, 8, b.isHoveredOrFocused() ? -3102628 : -6655692);
        MapDrawingScreen.fillCircle(g, cx, cy, 6, -11915232);
    }

    private void drawIcons(GuiGraphics g) {
        block3: {
            block2: {
                MapDrawingScreen.blit(g, ICON_BRUSH, this.brushButton, 16);
                MapDrawingScreen.blit(g, ICON_ERASER, this.eraserButton, 16);
                MapDrawingScreen.blit(g, ICON_EYEDROPPER, this.eyedropperButton, 16);
                MapDrawingScreen.blit(g, ICON_MARKER, this.markerButton, 16);
                if (this.trayCollapsed || this.tool != Tool.BRUSH) break block2;
                for (int i = 0; i < this.brushButtons.size(); ++i) {
                    MapDrawingScreen.blit(g, BRUSH_ICONS[i], this.brushButtons.get(i), 16);
                }
                break block3;
            }
            if (this.trayCollapsed || this.tool != Tool.MARKER) break block3;
            for (int i = 0; i < this.markerButtons.size(); ++i) {
                MapDrawingScreen.blit(g, MARKER_ICONS[MARKERS[i].ordinal()], this.markerButtons.get(i), 12);
            }
        }
    }

    private static void blit(GuiGraphics g, ResourceLocation texture, Button b, int size) {
        if (!b.visible) {
            return;
        }
        Minecraft.getInstance().getTextureManager().getTexture(texture).setFilter(false, false);
        g.blit(texture, b.getX() + (b.getWidth() - size) / 2, b.getY() + (b.getHeight() - size) / 2, size, size, 0.0f, 0.0f, 32, 32, 32, 32);
    }

    private static void blit(GuiGraphics g, ResourceLocation texture, int x, int y) {
        Minecraft.getInstance().getTextureManager().getTexture(texture).setFilter(false, false);
        g.blit(texture, x, y, 16, 16, 0.0f, 0.0f, 32, 32, 32, 32);
    }

    private void drawSelections(GuiGraphics g) {
        MapDrawingScreen.outline(g, switch (this.tool.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> this.brushButton;
            case 1 -> this.eraserButton;
            case 2 -> this.eyedropperButton;
            case 3 -> this.markerButton;
            case 4 -> this.panButton;
        });
        if (!this.trayCollapsed && this.tool == Tool.BRUSH) {
            MapDrawingScreen.outline(g, this.brushButtons.get(this.brushType.ordinal()));
        }
        if (!this.trayCollapsed && this.tool == Tool.MARKER) {
            for (int i = 0; i < MARKERS.length; ++i) {
                if (MARKERS[i] != this.markerType) continue;
                Button b = this.markerButtons.get(i);
                MapDrawingScreen.fillCircle(g, b.getX() + 9, b.getY() + 9, 10, -3102628);
                MapDrawingScreen.markerStamp(g, b);
                MapDrawingScreen.blit(g, MARKER_ICONS[MARKERS[i].ordinal()], b, 12);
            }
        }
    }

    private static void outline(GuiGraphics g, Button b) {
        g.renderOutline(b.getX() - 2, b.getY() - 2, b.getWidth() + 4, b.getHeight() + 4, -3102628);
    }

    private void drawTooltip(GuiGraphics g, int mx, int my) {
        if (!this.panelCollapsed && this.panelSlide <= 0.05f) {
            String key = null;
            if (MapDrawingScreen.inside(this.brushButton, mx, my)) {
                key = "starnav.tool.brush";
            } else if (MapDrawingScreen.inside(this.eraserButton, mx, my)) {
                key = "starnav.tool.eraser";
            } else if (MapDrawingScreen.inside(this.eyedropperButton, mx, my)) {
                key = "starnav.tool.eyedropper";
            } else if (MapDrawingScreen.inside(this.markerButton, mx, my)) {
                key = "starnav.tool.marker";
            } else if (MapDrawingScreen.inside(this.panButton, mx, my)) {
                key = "starnav.tool.pan";
            } else if (MapDrawingScreen.inside(this.undoButton, mx, my)) {
                key = "starnav.tool.undo";
            }
            if (key != null) {
                g.renderTooltip(this.font, (Component)Component.translatable((String)key), mx, my);
            }
        }
        if (this.overDockButton(mx, my)) {
            g.renderTooltip(this.font, (Component)Component.translatable((String)"starnav.compass.dock"), mx, my);
        }
    }

    private void drawPreview(GuiGraphics g, int x, int y) {
        if (!this.overCanvas(x, y) || this.overOpenTray(x, y) || this.overCompass(x, y) || this.overPanel(x, y) || this.overDock(x, y) || this.panning || this.draggingCompass || this.tool == Tool.PAN || this.tool == Tool.EYEDROPPER) {
            return;
        }
        if (this.tool == Tool.MARKER) {
            MapDrawingScreen.blit(g, MARKER_ICONS[this.markerType.ordinal()], x - 8, y - 8);
        } else {
            int size = Math.max(3, (int)Math.round((double)this.brushSize * pixel));
            g.renderOutline(x - size / 2, y - size / 2, size, size, this.tool == Tool.ERASER ? -5162450 : this.currentColor);
        }
    }

    private void drawCompass(GuiGraphics g, int cx, int cy) {
        int lift;
        int n = lift = this.draggingCompass ? 4 : 0;
        if (this.draggingCompass) {
            MapDrawingScreen.fillCircle(g, cx + 4, cy + 5, 32, 1427113990);
        }
        g.pose().pushPose();
        g.pose().translate((float)cx, (float)(cy - lift), 0.0f);
        g.pose().mulPose(Axis.ZP.rotationDegrees(this.draggingCompass ? 8.0f : 0.0f));
        MapDrawingScreen.fillCircle(g, 0, 0, 31, -14018032);
        MapDrawingScreen.fillCircle(g, 0, 0, 29, -6655692);
        MapDrawingScreen.fillCircle(g, 0, 0, 27, -989753);
        for (int deg = 0; deg < 360; deg += 15) {
            float a = (float)Math.toRadians(deg);
            int r = deg % 45 == 0 ? 19 : 22;
            int x = Math.round(Mth.sin((float)a) * (float)r);
            int y = -Math.round(Mth.cos((float)a) * (float)r);
            g.fill(x, y, x + 1, y + 1, -10861006);
        }
        g.drawCenteredString(this.font, "N", 0, -21, -5162450);
        g.drawCenteredString(this.font, "S", 0, 14, -5162450);
        g.drawCenteredString(this.font, "W", -18, -4, -5162450);
        g.drawCenteredString(this.font, "E", 18, -4, -5162450);
        float yaw = Minecraft.getInstance().player == null ? 0.0f : Minecraft.getInstance().player.getYRot();
        g.pose().pushPose();
        g.pose().mulPose(Axis.ZP.rotationDegrees(yaw + 180.0f));
        g.fill(-2, -16, 3, 0, -2542038);
        g.fill(-2, 0, 3, 16, -14270901);
        g.fill(-4, -4, 5, 5, -6655692);
        g.pose().popPose();
        g.pose().popPose();
    }

    private static void fillCircle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; ++y) {
            int dx = (int)Math.sqrt(r * r - y * y);
            g.fill(cx - dx, cy + y, cx + dx + 1, cy + y + 1, color);
        }
    }

    private void drawMarkers(GuiGraphics g) {
        for (MapMarker marker : this.markers) {
            int x = this.worldX(marker.x());
            int y = this.worldY(marker.y());
            if (pixel < 1.5) {
                g.fill(x - 3, y - 3, x + 4, y + 4, marker.type().swatchColor);
                continue;
            }
            MapDrawingScreen.blit(g, MARKER_ICONS[marker.type().ordinal()], x - 8, y - 8);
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
        if (!this.panelCollapsed && this.panelSlide < 0.05f) {
            int swatch;
            if (!this.trayCollapsed && this.tool == Tool.BRUSH && this.overTray(x, y) && (swatch = this.swatchAt(x, y)) >= 0) {
                this.currentColor = SWATCHES[swatch];
                return true;
            }
            if (this.overSlider(x, y)) {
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
        int cy;
        if (!this.hasCompass) {
            return false;
        }
        int cx = this.compassDocked ? this.dockSlotX() : this.worldX(this.compassCanvasX);
        int n = cy = this.compassDocked ? this.dockSlotY() : this.worldY(this.compassCanvasY);
        if (this.compassDocked && this.dockSlide < 0.8f) {
            return false;
        }
        double dx = x - (double)cx;
        double dy = y - (double)cy;
        return dx * dx + dy * dy <= 1156.0;
    }

    private boolean overDockButton(double x, double y) {
        return this.hasCompass && x >= (double)this.dockButtonX && x < (double)(this.dockButtonX + 20) && y >= (double)this.dockButtonY && y < (double)(this.dockButtonY + 52);
    }

    private boolean overDock(double x, double y) {
        return this.hasCompass && this.dockSlide > 0.01f && x >= (double)(this.dockX - 2) && x < (double)(this.dockX + 88 + 2) && y >= (double)(this.dockY - 2) && y < (double)(this.dockY + 78 + 2);
    }

    private int dockSlotX() {
        return this.dockX + 44 - 3;
    }

    private int dockSlotY() {
        return this.dockY + 39 + 2;
    }

    private boolean overTray(double x, double y) {
        int h = this.trayCollapsed ? 18 : 58;
        return x >= (double)this.trayX && x < (double)(this.trayX + this.trayW + 18) && y >= (double)this.trayY && y < (double)(this.trayY + h);
    }

    private boolean overOpenTray(double x, double y) {
        return this.panelSlide < 0.995f && (this.tool == Tool.BRUSH || this.tool == Tool.MARKER) && this.overTray(x, y);
    }

    private boolean overPanel(double x, double y) {
        if (this.panelSlide >= 0.995f) {
            return false;
        }
        boolean rail = x >= (double)(this.railX - 3) && x < (double)(this.railX + this.railW + 3) && y >= (double)(this.railY - 3) && y < (double)(this.railY + 44 + 3);
        return rail || this.overOpenTray(x, y);
    }

    private boolean overSlider(double x, double y) {
        return x >= (double)(this.sliderX - 3) && x <= (double)(this.sliderX + this.sliderW + 3) && y >= (double)(this.sliderY - 6) && y <= (double)(this.sliderY + 10);
    }

    private static boolean inside(Button b, double x, double y) {
        return b != null && b.visible && x >= (double)b.getX() && x < (double)(b.getX() + b.getWidth()) && y >= (double)b.getY() && y < (double)(b.getY() + b.getHeight());
    }

    private int swatchAt(double mx, double my) {
        int start = this.trayX + 142;
        for (int i = 0; i < SWATCHES.length; ++i) {
            int x = start + i % 5 * 22;
            int y = this.trayY + 10 + i / 5 * 22;
            if (!(mx >= (double)x) || !(mx < (double)(x + 19)) || !(my >= (double)y) || !(my < (double)(y + 19))) continue;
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

    private /* synthetic */ void lambda$init$4(MapMarkerType selected, Button ignored) {
        this.markerType = selected;
    }

    static {
        for (MapMarkerType type : MapMarkerType.values()) {
            MapDrawingScreen.MARKER_ICONS[type.ordinal()] = MapDrawingScreen.icon("marker_" + type.id());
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

