package com.starnav.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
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
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The hand-drawn map editor. The player holds a torn parchment over the live world, hands at its lower edge.
 * Beside it lie a pencil and an eraser: click one to take it (a dashed outline stays where it lay), click
 * that outline to put it back. With the pencil, holding the right button opens a radial menu of shapes and
 * brush tips. Two drawer tabs pull out a compass drawer and a tool drawer (colours, size, symbols, eyedropper,
 * undo, zoom, Done). Nothing drawn around the map is saved; only the canvas pixels, markers and compass are.
 */
public final class MapDrawingScreen extends Screen {
    private static final int COMPASS_R = 27;
    private static final double MIN_ZOOM = 0.5;
    private static final double MAX_ZOOM = 8.0;
    private static final int GRID = 0x1CA07E4E;
    private static final int SHEET_INK = 0xFF5A3E24;
    private static final int SHADOW = 0x55000000;
    private static final ResourceLocation PARCHMENT_TILE = MapUi.icon("parchment_tile");
    private static final ResourceLocation ROSE = MapUi.icon("compass_rose");
    private static final ResourceLocation[] ORNAMENTS = {MapUi.icon("ornament_tl"), MapUi.icon("ornament_tr"), MapUi.icon("ornament_bl"), MapUi.icon("ornament_br")};
    private static final ResourceLocation PENCIL = MapUi.icon("desk_pencil");
    private static final ResourceLocation PENCIL_LEAD = MapUi.icon("desk_pencil_lead");
    private static final ResourceLocation PENCIL_GLOW = MapUi.icon("desk_pencil_glow");
    private static final ResourceLocation PENCIL_GHOST = MapUi.icon("desk_pencil_ghost");
    private static final ResourceLocation ERASER = MapUi.icon("desk_eraser");
    private static final ResourceLocation ERASER_GLOW = MapUi.icon("desk_eraser_glow");
    private static final ResourceLocation ERASER_GHOST = MapUi.icon("desk_eraser_ghost");
    private static final ResourceLocation ICON_COMPASS = MapUi.icon("dock_compass");
    private static final ResourceLocation ICON_TOOLS = MapUi.icon("drawer_tools");
    private static final ResourceLocation ICON_EYEDROPPER = MapUi.icon("tool_eyedropper");
    private static final ResourceLocation[] MARKER_ICONS = new ResourceLocation[MapMarkerType.values().length];
    private static final ResourceLocation[] SHAPE_ICONS = new ResourceLocation[MapShapes.Shape.values().length];
    private static final ResourceLocation[] TIP_ICONS = new ResourceLocation[MapShapes.Tip.values().length];

    private final InteractionHand hand;
    private final Map<Long, int[]> tiles;
    private final List<MapMarker> markers;
    private static double centerX;
    private static double centerY;
    private static double pixel;
    private MapDeskLayout layout;
    private final DeskHand desk = new DeskHand();
    private final MapUndo undo = new MapUndo();
    private final MapToolsDrawer toolsDrawer; // tool drawer
    private MapShapes.Shape shape = MapShapes.Shape.FREEHAND;
    private MapShapes.Tip tip = MapShapes.Tip.HARD_SQUARE;
    private MapMarkerType markerType = MapMarkerType.SPRUCE;
    private int currentColor = MapToolsDrawer.SWATCHES[0];
    private int brushSize = 1;
    private int compassCanvasX;
    private int compassCanvasY;
    private boolean compassDocked;
    private boolean compassTrayOpen;
    private float compassSlide;
    private long lastFrameNanos;
    private boolean dirty;
    private boolean panning;
    private boolean stroking;
    private boolean draggingCompass;
    private boolean spaceDown;
    private boolean hasCompass;
    private double compassGrabX;
    private double compassGrabY;
    private double lastX = Double.NaN;
    private double lastY = Double.NaN;
    /** Dragged shape: start and end in canvas pixels, and the cached preview. */
    private boolean shaping;
    private int shapeX0, shapeY0, shapeX1, shapeY1;
    private MapShapes.Mask shapePreview;
    /** Radial menu state. */
    private boolean radialOpen;
    private int radialX, radialY;
    private double radialStartX, radialStartY;
    private boolean radialMoved;
    private boolean cursorHidden;
    private boolean hudHidden;
    private boolean hudWasHidden;

    public MapDrawingScreen(InteractionHand hand) {
        super(Component.translatable("screen.starnav.map_drawing"));
        this.hand = hand;
        ItemStack stack = Minecraft.getInstance().player.getItemInHand(hand);
        MapCanvasData data = stack.get(ModDataComponents.MAP_CANVAS.get());
        this.tiles = data == null ? new HashMap<>() : data.copyTiles();
        this.markers = data == null ? new ArrayList<>() : data.copyMarkers();
        if (data != null && data.hasCompassPosition()) {
            this.compassCanvasX = data.compassX();
            this.compassCanvasY = data.compassY();
        } else {
            this.compassCanvasY = Integer.MIN_VALUE;
            this.compassCanvasX = Integer.MIN_VALUE;
        }
        this.compassDocked = data != null && data.compassDocked();
        this.toolsDrawer = new MapToolsDrawer(new DrawerHost()); // tool drawer
    }

    static ResourceLocation markerIcon(MapMarkerType type) {
        return MARKER_ICONS[type.ordinal()];
    }

    @Override
    protected void init() {
        LocalPlayer player = Minecraft.getInstance().player;
        this.hasCompass = player != null && player.getInventory().hasAnyMatching(stack -> stack.is(Items.COMPASS) || stack.is((Item) ModItems.MARINERS_COMPASS.get()));
        this.layout = new MapDeskLayout(this.width, this.height);
        this.lastFrameNanos = System.nanoTime();
        if (!this.hudHidden) {
            // The map is held in both hands: hide hotbar, crosshair and the held item while it is up.
            this.hudWasHidden = this.minecraft.options.hideGui;
            this.minecraft.options.hideGui = true;
            this.hudHidden = true;
        }
        if (this.compassCanvasX == Integer.MIN_VALUE || this.compassCanvasY == Integer.MIN_VALUE) {
            MapDeskLayout.Rect c = this.layout.canvas;
            this.compassCanvasX = this.screenX(c.right() - COMPASS_R - 30);
            this.compassCanvasY = this.screenY(c.y() + COMPASS_R + 10);
        }
    }

    @Override
    public void removed() {
        this.setCursorHidden(false);
        if (this.hudHidden) {
            this.minecraft.options.hideGui = this.hudWasHidden;
            this.hudHidden = false;
        }
        super.removed();
    }

    private void setCursorHidden(boolean hidden) {
        if (hidden != this.cursorHidden) {
            this.cursorHidden = hidden;
            GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, hidden ? GLFW.GLFW_CURSOR_HIDDEN : GLFW.GLFW_CURSOR_NORMAL);
        }
    }

    // ---------------------------------------------------------------- sounds (client side only)

    private static void sound(SoundEvent event, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }

    private static void sound(Holder<SoundEvent> event, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event.value(), pitch, volume));
    }

    private void handSound(DeskHand.Change change, DeskHand.Held tool) {
        switch (change) {
            case TOOK, SWAPPED -> {
                if (tool == DeskHand.Held.PENCIL) {
                    sound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.3f, 0.6f);
                } else if (tool == DeskHand.Held.ERASER) {
                    sound(SoundEvents.ARMOR_EQUIP_LEATHER, 1.6f, 0.6f);
                } else {
                    sound(SoundEvents.UI_BUTTON_CLICK, 1.6f, 0.25f);
                }
            }
            case PUT_BACK -> sound(SoundEvents.WOOD_PLACE, 1.7f, 0.4f);
            default -> {
            }
        }
    }

    private void take(DeskHand.Held tool) {
        this.cancelGestures();
        this.handSound(this.desk.take(tool), tool);
    }

    private void putBack() {
        this.cancelGestures();
        this.handSound(this.desk.putBack(), DeskHand.Held.EMPTY);
    }

    private void cancelGestures() {
        this.finishStroke();
        this.shaping = false;
        this.shapePreview = null;
        this.radialOpen = false;
    }

    // ---------------------------------------------------------------- rendering

    private void animateUi() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (float) (now - this.lastFrameNanos) / 1.0E9f);
        this.lastFrameNanos = now;
        float factor = 1.0f - (float) Math.exp(-12.0f * dt);
        float target = this.compassTrayOpen ? 1.0f : 0.0f;
        this.compassSlide += (target - this.compassSlide) * factor;
        if (Math.abs(target - this.compassSlide) < 0.002f) {
            this.compassSlide = target;
        }
        this.toolsDrawer.animate(factor); // tool drawer
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        // No dimming and no blur: the world stays visible around the map held in the hands.
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.animateUi();
        this.setCursorHidden(this.desk.held() != DeskHand.Held.EMPTY);
        this.drawSheet(g);
        this.drawArms(g);
        this.drawCanvas(g, mx, my);
        this.drawDeskObjects(g, mx, my);
        this.drawTab(g, this.layout.toolsTab, ICON_TOOLS, this.toolsDrawer.isOpen(), this.layout.toolsTab.contains(mx, my)); // tool drawer
        if (this.hasCompass) {
            this.drawTab(g, this.layout.compassTab, ICON_COMPASS, this.compassTrayOpen, this.layout.compassTab.contains(mx, my));
            this.drawCompassTray(g);
        }
        this.toolsDrawer.render(g, this.font, this.layout, mx, my); // tool drawer
        if (this.draggingCompass && !this.compassDocked) {
            this.drawCompass(g, this.worldX(this.compassCanvasX), this.worldY(this.compassCanvasY));
        }
        this.drawPreview(g, mx, my);
        if (this.radialOpen) {
            this.drawRadial(g, mx, my);
        }
        this.drawHeld(g, mx, my);
        this.drawTooltip(g, mx, my);
    }

    /** Deterministic tear depth 0..4 for position {@code i} along side {@code side}. */
    private static int tear(int side, int i) {
        int knot = Math.floorDiv(i, 6);
        float a = MapShapes.grain(side * 7919 + knot, 31) * 4.6f;
        float b = MapShapes.grain(side * 7919 + knot + 1, 31) * 4.6f;
        float t = Math.floorMod(i, 6) / 6.0f;
        int d = Math.round(a + (b - a) * t);
        if (MapShapes.grain(side * 131 + i, 7) > 0.86f) {
            d += 1;
        }
        return Mth.clamp(d, 0, 4);
    }

    /** The torn sheet in one colour, offset by (dx, dy): used for its shadow. */
    private void fillSheetShape(GuiGraphics g, int dx, int dy, int color) {
        MapDeskLayout.Rect s = this.layout.sheet;
        g.fill(s.x() + 5 + dx, s.y() + 5 + dy, s.right() - 5 + dx, s.bottom() - 5 + dy, color);
        for (int x = s.x(); x < s.right(); x += 2) {
            int w = Math.min(2, s.right() - x);
            g.fill(x + dx, s.y() + tear(0, x - s.x()) + dy, x + w + dx, s.y() + 5 + dy, color);
            g.fill(x + dx, s.bottom() - 5 + dy, x + w + dx, s.bottom() - tear(1, x - s.x()) + dy, color);
        }
        for (int y = s.y() + 5; y < s.bottom() - 5; y += 2) {
            int h = Math.min(2, s.bottom() - 5 - y);
            g.fill(s.x() + tear(2, y - s.y()) + dx, y + dy, s.x() + 5 + dx, y + h + dy, color);
            g.fill(s.right() - 5 + dx, y + dy, s.right() - tear(3, y - s.y()) + dx, y + h + dy, color);
        }
    }

    private void drawSheet(GuiGraphics g) {
        MapDeskLayout.Rect s = this.layout.sheet;
        this.fillSheetShape(g, 2, 3, SHADOW);
        // aged band along the torn edge: ink line, dark, then edge colour
        for (int x = s.x(); x < s.right(); x += 2) {
            int w = Math.min(2, s.right() - x);
            int top = s.y() + tear(0, x - s.x());
            g.fill(x, top, x + w, top + 1, SHEET_INK);
            g.fill(x, top + 1, x + w, top + 2, MapUi.PARCHMENT_DARK);
            g.fill(x, top + 2, x + w, s.y() + 5, MapUi.PARCHMENT_EDGE);
            int bottom = s.bottom() - tear(1, x - s.x());
            g.fill(x, bottom - 1, x + w, bottom, SHEET_INK);
            g.fill(x, bottom - 2, x + w, bottom - 1, MapUi.PARCHMENT_DARK);
            g.fill(x, s.bottom() - 5, x + w, bottom - 2, MapUi.PARCHMENT_EDGE);
        }
        for (int y = s.y() + 5; y < s.bottom() - 5; y += 2) {
            int h = Math.min(2, s.bottom() - 5 - y);
            int left = s.x() + tear(2, y - s.y());
            g.fill(left, y, left + 1, y + h, SHEET_INK);
            g.fill(left + 1, y, left + 2, y + h, MapUi.PARCHMENT_DARK);
            g.fill(left + 2, y, s.x() + 5, y + h, MapUi.PARCHMENT_EDGE);
            int right = s.right() - tear(3, y - s.y());
            g.fill(right - 1, y, right, y + h, SHEET_INK);
            g.fill(right - 2, y, right - 1, y + h, MapUi.PARCHMENT_DARK);
            g.fill(s.right() - 5, y, right - 2, y + h, MapUi.PARCHMENT_EDGE);
        }
        // the body: a seamless parchment tile, 1 texel = 1 GUI pixel
        int x0 = s.x() + 5, y0 = s.y() + 5, x1 = s.right() - 5, y1 = s.bottom() - 5;
        for (int y = y0; y < y1; y += 64) {
            for (int x = x0; x < x1; x += 64) {
                MapUi.sprite(g, PARCHMENT_TILE, x, y, Math.min(64, x1 - x), Math.min(64, y1 - y), 64, 64);
            }
        }
        g.fill(x0, y0, x1, y0 + 1, MapUi.PARCHMENT_EDGE);
        g.fill(x0, y1 - 1, x1, y1, MapUi.PARCHMENT_EDGE);
        g.fill(x0, y0, x0 + 1, y1, MapUi.PARCHMENT_EDGE);
        g.fill(x1 - 1, y0, x1, y1, MapUi.PARCHMENT_EDGE);
        // faint decoration inside the drawing area, always under the drawing
        MapDeskLayout.Rect c = this.layout.canvas;
        MapUi.sprite(g, ORNAMENTS[0], c.x() + 2, c.y() + 2, 16, 16, 16, 16);
        MapUi.sprite(g, ORNAMENTS[1], c.right() - 18, c.y() + 2, 16, 16, 16, 16);
        MapUi.sprite(g, ORNAMENTS[2], c.x() + 2, c.bottom() - 18, 16, 16, 16, 16);
        MapUi.sprite(g, ORNAMENTS[3], c.right() - 18, c.bottom() - 18, 16, 16, 16, 16);
        if (c.w() > 120 && c.h() > 100) {
            MapUi.sprite(g, ROSE, c.x() + 10, c.bottom() - 58, 48, 48, 48, 48);
        }
    }

    /** The player's own arms, sleeves and hands from the skin, holding the lower edge of the sheet. */
    private void drawArms(GuiGraphics g) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        PlayerSkin skin = player.getSkin();
        boolean slim = skin.model() == PlayerSkin.Model.SLIM;
        int aw = slim ? 3 : 4;
        // left arm: front 36,52 sleeve 52,52; right arm: front 44,20 sleeve 44,36
        this.drawArm(g, skin.texture(), this.layout.leftArm, aw, 36, 52, 52, 52);
        this.drawArm(g, skin.texture(), this.layout.rightArm, aw, 44, 20, 44, 36);
    }

    private void drawArm(GuiGraphics g, ResourceLocation texture, MapDeskLayout.Rect r, int aw, int u, int v, int su, int sv) {
        int s = this.layout.armScale;
        int rows = Math.min(12, (r.h() + s - 1) / s);
        int x = r.x() + (4 - aw) * s / 2;
        g.fill(x - 1 + 2, r.y() + 2, x + aw * s + 1 + 2, this.height, SHADOW);
        g.fill(x - 1, r.y() - 1, x + aw * s + 1, this.height, MapUi.OUTLINE);
        RenderSystem.enableBlend();
        for (int i = 0; i < rows; ++i) {
            // the hand is the bottom row of the arm texture: draw it at the top, the sleeve below it
            int texRow = 11 - i;
            g.pose().pushPose();
            g.pose().translate(x, r.y() + i * s, 0);
            g.pose().scale(s, s, 1);
            g.blit(texture, 0, 0, u, v + texRow, aw, 1, 64, 64);
            g.blit(texture, 0, 0, su, sv + texRow, aw, 1, 64, 64);
            g.pose().popPose();
        }
        RenderSystem.disableBlend();
    }

    private void drawCanvas(GuiGraphics g, int mx, int my) {
        MapDeskLayout.Rect c = this.layout.canvas;
        g.enableScissor(c.x(), c.y(), c.right(), c.bottom());
        double halfW = c.w() / (2.0 * pixel);
        double halfH = c.h() / (2.0 * pixel);
        int wx0 = Mth.floor(centerX - halfW) - 1;
        int wx1 = Mth.ceil(centerX + halfW) + 1;
        int wy0 = Mth.floor(centerY - halfH) - 1;
        int wy1 = Mth.ceil(centerY + halfH) + 1;
        for (int x = Math.floorDiv(wx0, 32) * 32; x <= wx1; x += 32) {
            int sx = this.worldX(x);
            g.fill(sx, c.y(), sx + 1, c.bottom(), GRID);
        }
        for (int y = Math.floorDiv(wy0, 32) * 32; y <= wy1; y += 32) {
            int sy = this.worldY(y);
            g.fill(c.x(), sy, c.right(), sy + 1, GRID);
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
        if (this.shaping && this.shapePreview != null) {
            int color = this.currentColor;
            this.shapePreview.forEachSpan((x0, x1, y) -> g.fill(this.worldX(x0), this.worldY(y), this.worldX(x1), this.worldY(y + 1), color));
        }
        this.drawMarkers(g);
        if (this.hasCompass && !this.compassDocked && !this.draggingCompass) {
            this.drawCompass(g, this.worldX(this.compassCanvasX), this.worldY(this.compassCanvasY));
        }
        g.disableScissor();
    }

    private void drawDeskObjects(GuiGraphics g, int mx, int my) {
        MapDeskLayout.Rect p = this.layout.pencil;
        boolean free = !this.radialOpen && !this.draggingCompass && !this.panning && !this.stroking && !this.shaping;
        boolean hoverPencil = free && this.layout.overPencil(mx, my);
        if (this.desk.onDesk(DeskHand.Held.PENCIL)) {
            if (hoverPencil) MapUi.sprite(g, PENCIL_GLOW, p.x(), p.y(), p.w(), p.h(), p.w(), p.h());
            this.drawPencil(g, p.x(), p.y());
        } else {
            if (hoverPencil) MapUi.sprite(g, PENCIL_GLOW, p.x(), p.y(), p.w(), p.h(), p.w(), p.h());
            MapUi.sprite(g, PENCIL_GHOST, p.x(), p.y(), p.w(), p.h(), p.w(), p.h());
        }
        MapDeskLayout.Rect e = this.layout.eraser;
        boolean hoverEraser = free && this.layout.overEraser(mx, my);
        if (hoverEraser) MapUi.sprite(g, ERASER_GLOW, e.x(), e.y(), e.w(), e.h(), e.w(), e.h());
        MapUi.sprite(g, this.desk.onDesk(DeskHand.Held.ERASER) ? ERASER : ERASER_GHOST, e.x(), e.y(), e.w(), e.h(), e.w(), e.h());
    }

    private void drawPencil(GuiGraphics g, int x, int y) {
        int n = MapDeskLayout.PENCIL_SIZE;
        MapUi.sprite(g, PENCIL, x, y, n, n, n, n);
        // the lead takes the current colour
        g.setColor(((this.currentColor >> 16) & 255) / 255f, ((this.currentColor >> 8) & 255) / 255f, (this.currentColor & 255) / 255f, 1f);
        MapUi.sprite(g, PENCIL_LEAD, x, y, n, n, n, n);
        g.setColor(1f, 1f, 1f, 1f);
    }

    /** The object in the hand, on top of everything, its drawing point exactly at the mouse. */
    private void drawHeld(GuiGraphics g, int mx, int my) {
        DeskHand.Held held = this.desk.held();
        if (held == DeskHand.Held.EMPTY) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        switch (held) {
            case PENCIL -> this.drawPencil(g, mx - MapDeskLayout.PENCIL_HOT_X, my - MapDeskLayout.PENCIL_HOT_Y);
            case ERASER -> MapUi.sprite(g, ERASER, mx - MapDeskLayout.ERASER_HOT_X, my - MapDeskLayout.ERASER_HOT_Y, MapDeskLayout.ERASER_W, MapDeskLayout.ERASER_H, MapDeskLayout.ERASER_W, MapDeskLayout.ERASER_H);
            case MARKER -> MapUi.blit(g, MARKER_ICONS[this.markerType.ordinal()], mx - 8, my - 8, 16);
            case EYEDROPPER -> MapUi.blit(g, ICON_EYEDROPPER, mx - 1, my - 15, 16);
            default -> {
            }
        }
        g.pose().popPose();
    }

    /** A drawer front with a brass pull, standing beside the map. */
    private void drawTab(GuiGraphics g, MapDeskLayout.Rect r, ResourceLocation icon, boolean open, boolean hover) {
        g.fill(r.x() + 2, r.y() + 2, r.right() + 2, r.bottom() + 2, SHADOW);
        MapUi.bevel(g, r.x(), r.y(), r.w(), r.h(), hover ? MapUi.WOOD_LIGHT : MapUi.WOOD, hover ? 0xFF8A6446 : MapUi.WOOD_LIGHT, MapUi.WOOD_DARK);
        g.fill(r.x() + 3, r.y() + 3, r.right() - 3, r.bottom() - 3, MapUi.WOOD_DARK);
        g.fill(r.x() + 4, r.y() + 4, r.right() - 4, r.bottom() - 4, hover ? MapUi.WOOD_LIGHT : MapUi.WOOD);
        MapUi.blit(g, icon, r.x() + 5, r.y() + (r.h() - 16) / 2, 16);
        int px = r.x() + 26, py = r.y() + r.h() / 2 - 2;
        MapUi.bevel(g, px, py, 24, 5, open ? MapUi.BRASS_LIGHT : MapUi.BRASS, MapUi.BRASS_LIGHT, MapUi.BRASS_DARK);
        // little arrow: which way the drawer moves
        int ax = px + 8, ay = r.y() + 4;
        for (int i = 0; i < 3; ++i) {
            int w = open ? 2 - i : i;
            g.fill(ax + 3 + w, ay + i, ax + 4 + w, ay + 5 - i, MapUi.BRASS_LIGHT);
        }
    }

    private MapDeskLayout.Rect compassTrayNow() {
        float e = 1.0f - (float) Math.pow(1.0f - this.compassSlide, 3.0);
        MapDeskLayout.Rect t = this.layout.compassTray;
        return new MapDeskLayout.Rect(Math.round(this.layout.compassTab.x() - t.w() * e), t.y(), t.w(), t.h());
    }

    private int dockSlotX() {
        MapDeskLayout.Rect r = this.compassTrayNow();
        return r.x() + r.w() / 2;
    }

    private int dockSlotY() {
        MapDeskLayout.Rect r = this.compassTrayNow();
        return r.y() + r.h() / 2;
    }

    private void drawCompassTray(GuiGraphics g) {
        if (this.compassSlide <= 0.001f) {
            return;
        }
        MapDeskLayout.Rect r = this.compassTrayNow();
        g.enableScissor(0, 0, this.layout.compassTab.x(), this.height);
        g.fill(r.x() + 2, r.y() + 3, r.right(), r.bottom() + 3, SHADOW);
        MapUi.bevel(g, r.x(), r.y(), r.w(), r.h(), MapUi.WOOD, MapUi.WOOD_LIGHT, MapUi.WOOD_DARK);
        g.fill(r.x() + 3, r.y() + 3, r.right() - 3, r.bottom() - 3, MapUi.OUTLINE);
        g.fill(r.x() + 4, r.y() + 4, r.right() - 4, r.bottom() - 4, 0xFF2E4632);
        g.fill(r.x() + 4, r.y() + 4, r.right() - 4, r.y() + 5, 0xFF22352A);
        int sx = this.dockSlotX(), sy = this.dockSlotY();
        MapUi.fillCircle(g, sx, sy, 33, 0xFF22352A);
        if (this.compassDocked && !this.draggingCompass) {
            this.drawCompass(g, sx, sy);
        } else {
            // dashed outline where the compass lies
            for (int k = 0; k < 72; ++k) {
                if (k % 4 >= 2) continue;
                double a = k * Math.PI * 2 / 72;
                int x = sx + (int) Math.round(Math.sin(a) * 31), y = sy - (int) Math.round(Math.cos(a) * 31);
                g.fill(x, y, x + 1, y + 1, MapUi.IVORY);
            }
        }
        g.disableScissor();
    }

    private void drawPreview(GuiGraphics g, int x, int y) {
        DeskHand.Held held = this.desk.held();
        if (!this.layout.canvas.contains(x, y) || this.radialOpen || this.panning || this.draggingCompass || this.overCompass(x, y) || this.overTrays(x, y)) {
            return;
        }
        if (held == DeskHand.Held.ERASER || held == DeskHand.Held.PENCIL && this.shape != MapShapes.Shape.FILL) {
            int size = Math.max(3, (int) Math.round(this.brushSize * pixel));
            g.renderOutline(x - size / 2, y - size / 2, size, size, held == DeskHand.Held.ERASER ? -5162450 : this.currentColor);
        }
    }

    private void drawCompass(GuiGraphics g, int cx, int cy) {
        int lift = this.draggingCompass ? 4 : 0;
        if (this.draggingCompass) {
            MapUi.fillCircle(g, cx + 4, cy + 5, 32, 1427113990);
        }
        g.pose().pushPose();
        g.pose().translate((float) cx, (float) (cy - lift), 0.0f);
        g.pose().mulPose(Axis.ZP.rotationDegrees(this.draggingCompass ? 8.0f : 0.0f));
        MapUi.fillCircle(g, 0, 0, 31, MapUi.OUTLINE);
        MapUi.fillCircle(g, 0, 0, 30, MapUi.BRASS_DARK);
        MapUi.fillCircle(g, 0, 0, 29, MapUi.BRASS);
        MapUi.fillCircle(g, 0, 0, 27, MapUi.OUTLINE);
        MapUi.fillCircle(g, 0, 0, 26, MapUi.IVORY);
        for (int deg = 0; deg < 360; deg += 15) {
            float a = (float) Math.toRadians(deg);
            int r = deg % 45 == 0 ? 19 : 22;
            int x = Math.round(Mth.sin(a) * (float) r);
            int y = -Math.round(Mth.cos(a) * (float) r);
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

    private void drawRadial(GuiGraphics g, int mx, int my) {
        MapRadial.Pick pick = this.radialMoved ? MapRadial.pick(mx - this.radialX, my - this.radialY) : null;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        int cx = this.radialX, cy = this.radialY;
        MapUi.fillCircle(g, cx, cy, MapRadial.REACH - 1, 0x66000000);
        MapUi.fillCircle(g, cx, cy, MapRadial.SPLIT, 0x55000000);
        MapUi.fillCircle(g, cx, cy, MapRadial.DEAD, MapUi.OUTLINE);
        MapUi.fillCircle(g, cx, cy, MapRadial.DEAD - 1, pick == null ? MapUi.BRASS : MapUi.WOOD);
        int half = MapRadial.BUTTON / 2;
        for (int ring = 0; ring < 2; ++ring) {
            int n = ring == 0 ? MapRadial.SHAPES.length : MapRadial.TIPS.length;
            for (int i = 0; i < n; ++i) {
                int[] s = MapRadial.slot(ring, i);
                boolean current = ring == 0 ? this.shape.ordinal() == i : this.tip.ordinal() == i;
                boolean lit = pick != null && pick.ring() == ring && pick.index() == i;
                int bx = cx + s[0] - half, by = cy + s[1] - half;
                if (lit) {
                    g.fill(bx - 2, by - 2, bx + MapRadial.BUTTON + 2, by + MapRadial.BUTTON + 2, 0xFFFFF3C8);
                }
                MapUi.button(g, bx, by, MapRadial.BUTTON, MapRadial.BUTTON, lit, current, true);
                MapUi.icon(g, ring == 0 ? SHAPE_ICONS[i] : TIP_ICONS[i], bx, by, MapRadial.BUTTON, MapRadial.BUTTON, current);
            }
        }
        Component label = pick == null ? Component.translatable("starnav.radial.cancel")
                : pick.ring() == 0 ? Component.translatable("starnav.shape." + MapRadial.SHAPES[pick.index()].id)
                : Component.translatable("starnav.brush." + MapRadial.TIPS[pick.index()].id);
        int lw = Math.min(this.font.width(label) + 8, this.width - 4);
        int lx = Mth.clamp(cx - lw / 2, 2, this.width - lw - 2);
        int ly = cy + MapRadial.REACH - 2;
        MapUi.bevel(g, lx, ly, lw, 13, MapUi.PARCHMENT, MapUi.IVORY, MapUi.PARCHMENT_DARK);
        MapUi.fitted(g, this.font, label, lx + 4, ly + 3, lw - 8, MapUi.LABEL, true);
        g.pose().popPose();
    }

    private void drawTooltip(GuiGraphics g, int mx, int my) {
        if (this.radialOpen || this.draggingCompass || this.panning || this.stroking || this.shaping) {
            return;
        }
        List<Component> lines = this.tooltipAt(mx, my);
        if (!lines.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 500);
            g.renderComponentTooltip(this.font, lines, mx, my);
            g.pose().popPose();
        }
    }

    private List<Component> tooltipAt(double mx, double my) {
        List<Component> lines = this.toolsDrawer.tooltip(this.layout, mx, my); // tool drawer
        if (!lines.isEmpty()) {
            return lines;
        }
        if (this.layout.overPencil(mx, my)) {
            lines.add(Component.translatable("starnav.desk.pencil"));
            lines.add(Component.translatable(this.desk.holding(DeskHand.Held.PENCIL) ? "starnav.desk.put_back" : "starnav.desk.take").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("starnav.desk.pencil_radial").withStyle(ChatFormatting.GRAY));
        } else if (this.layout.overEraser(mx, my)) {
            lines.add(Component.translatable("starnav.desk.eraser"));
            lines.add(Component.translatable(this.desk.holding(DeskHand.Held.ERASER) ? "starnav.desk.put_back" : "starnav.desk.take").withStyle(ChatFormatting.GRAY));
        } else if (this.hasCompass && this.layout.compassTab.contains(mx, my)) {
            lines.add(Component.translatable("starnav.compass.dock"));
            lines.add(Component.translatable("starnav.hint.dock").withStyle(ChatFormatting.GRAY));
        } else if (this.layout.toolsTab.contains(mx, my)) { // tool drawer
            lines.add(Component.translatable("starnav.desk.tools"));
            lines.add(Component.translatable("starnav.desk.tools_hint").withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    // ---------------------------------------------------------------- input

    private boolean overTrays(double x, double y) {
        return this.toolsDrawer.covers(this.layout, x, y) // tool drawer
                || this.hasCompass && this.compassSlide > 0.01f && x < this.layout.compassTab.x() && this.compassTrayNow().contains(x, y);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (this.radialOpen) {
            return true;
        }
        if (button == 1 && this.desk.holding(DeskHand.Held.PENCIL) && !this.toolsDrawer.covers(this.layout, x, y)) {
            int[] c = MapRadial.clampCentre((int) x, (int) y, this.width, this.height);
            this.radialOpen = true;
            this.radialX = c[0];
            this.radialY = c[1];
            this.radialStartX = x;
            this.radialStartY = y;
            this.radialMoved = false;
            return true;
        }
        if (button == 0 && this.toolsDrawer.mouseClicked(this.layout, x, y)) { // tool drawer
            return true;
        }
        if (button == 0 && this.overCompass(x, y)) {
            if (!this.desk.holding(DeskHand.Held.EMPTY)) {
                this.putBack();
            }
            if (this.compassDocked) {
                this.compassDocked = false;
                this.compassCanvasX = this.screenX(this.dockSlotX());
                this.compassCanvasY = this.screenY(this.dockSlotY());
                this.compassGrabX = 0.0;
                this.compassGrabY = 0.0;
            } else {
                this.compassGrabX = x - this.worldX(this.compassCanvasX);
                this.compassGrabY = y - this.worldY(this.compassCanvasY);
            }
            sound(SoundEvents.ITEM_PICKUP, 1.5f, 0.3f);
            this.draggingCompass = true;
            this.dirty = true;
            return true;
        }
        if (this.overTrays(x, y)) {
            return true;
        }
        if (button == 0 && this.hasCompass && this.layout.compassTab.contains(x, y)) {
            this.compassTrayOpen = !this.compassTrayOpen;
            sound(this.compassTrayOpen ? SoundEvents.CHISELED_BOOKSHELF_PICKUP : SoundEvents.CHISELED_BOOKSHELF_INSERT, 1.2f, 0.6f);
            return true;
        }
        if (button == 0 && this.layout.toolsTab.contains(x, y)) { // tool drawer
            this.toolsDrawer.toggle();
            sound(this.toolsDrawer.isOpen() ? SoundEvents.CHISELED_BOOKSHELF_PICKUP : SoundEvents.CHISELED_BOOKSHELF_INSERT, 1.2f, 0.6f);
            return true;
        }
        if (button == 0 && this.layout.overPencil(x, y)) {
            this.cancelGestures();
            this.handSound(this.desk.clickPlace(DeskHand.Held.PENCIL), DeskHand.Held.PENCIL);
            return true;
        }
        if (button == 0 && this.layout.overEraser(x, y)) {
            this.cancelGestures();
            this.handSound(this.desk.clickPlace(DeskHand.Held.ERASER), DeskHand.Held.ERASER);
            return true;
        }
        if (this.layout.canvas.contains(x, y)) {
            DeskHand.Held held = this.desk.held();
            if (button == 2 || this.spaceDown || button == 0 && held == DeskHand.Held.EMPTY) {
                this.panning = true;
                return true;
            }
            switch (held) {
                case PENCIL -> {
                    if (button != 0) return true;
                    int cx = this.screenX(x), cy = this.screenY(y);
                    if (this.shape == MapShapes.Shape.FILL) {
                        this.fillAt(cx, cy);
                    } else if (this.shape.dragged()) {
                        this.shaping = true;
                        this.shapeX0 = this.shapeX1 = cx;
                        this.shapeY0 = this.shapeY1 = cy;
                        this.updateShapePreview();
                    } else {
                        this.startStroke(x, y, false);
                    }
                }
                case ERASER -> {
                    if (button == 0 || button == 1) this.startStroke(x, y, true);
                }
                case MARKER -> {
                    if (button == 0) this.addMarker(x, y);
                    else if (button == 1) this.removeMarker(x, y);
                }
                case EYEDROPPER -> {
                    if (button == 0) {
                        int color = this.getPixel(this.screenX(x), this.screenY(y));
                        if (color != 0) {
                            this.currentColor = color;
                        }
                        this.take(DeskHand.Held.PENCIL);
                    }
                }
                default -> {
                }
            }
            return true;
        }
        if (button == 1 && (this.desk.holding(DeskHand.Held.MARKER) || this.desk.holding(DeskHand.Held.EYEDROPPER))) {
            this.putBack();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    private void startStroke(double x, double y, boolean erase) {
        this.undo.begin();
        this.stroking = true;
        this.paint(x, y, erase);
        this.lastX = x;
        this.lastY = y;
    }

    private void finishStroke() {
        if (this.stroking) {
            this.stroking = false;
            this.undo.end();
        }
        this.lastX = Double.NaN;
        this.lastY = Double.NaN;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (this.radialOpen) {
            if (Math.hypot(x - this.radialStartX, y - this.radialStartY) > 3) {
                this.radialMoved = true;
            }
            return true;
        }
        if (this.draggingCompass) {
            MapDeskLayout.Rect c = this.layout.canvas;
            int sx = Mth.clamp((int) Math.round(x - this.compassGrabX), c.x() + COMPASS_R + 5, c.right() - COMPASS_R - 5);
            int sy = Mth.clamp((int) Math.round(y - this.compassGrabY), c.y() + COMPASS_R + 5, c.bottom() - COMPASS_R - 5);
            this.compassCanvasX = this.screenX(sx);
            this.compassCanvasY = this.screenY(sy);
            this.dirty = true;
            return true;
        }
        if (this.toolsDrawer.mouseDragged(this.layout, x)) { // tool drawer
            return true;
        }
        if (this.panning) {
            centerX -= dx / pixel;
            centerY -= dy / pixel;
            return true;
        }
        if (this.shaping) {
            int cx = this.screenX(Mth.clamp(x, this.layout.canvas.x(), this.layout.canvas.right() - 1));
            int cy = this.screenY(Mth.clamp(y, this.layout.canvas.y(), this.layout.canvas.bottom() - 1));
            if (cx != this.shapeX1 || cy != this.shapeY1) {
                this.shapeX1 = cx;
                this.shapeY1 = cy;
                this.updateShapePreview();
            }
            return true;
        }
        if (this.stroking) {
            boolean erase = this.desk.holding(DeskHand.Held.ERASER);
            if (this.layout.canvas.contains(x, y) && !this.overCompass(x, y) && !this.overTrays(x, y) && !Double.isNaN(this.lastX)) {
                int steps = Math.max(1, (int) Math.ceil(Math.hypot(x - this.lastX, y - this.lastY) / Math.max(1.0, pixel)));
                for (int i = 1; i <= steps; ++i) {
                    double t = (double) i / steps;
                    this.paint(Mth.lerp(t, this.lastX, x), Mth.lerp(t, this.lastY, y), erase);
                }
            }
            this.lastX = x;
            this.lastY = y;
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (this.radialOpen && button == 1) {
            this.radialOpen = false;
            MapRadial.Pick pick = this.radialMoved || Math.hypot(x - this.radialStartX, y - this.radialStartY) > 3
                    ? MapRadial.pick(x - this.radialX, y - this.radialY) : null;
            if (pick != null) {
                if (pick.ring() == 0) {
                    this.shape = MapRadial.SHAPES[pick.index()];
                } else {
                    this.tip = MapRadial.TIPS[pick.index()];
                }
                sound(SoundEvents.UI_BUTTON_CLICK, 1.6f, 0.25f);
            }
            return true;
        }
        if (this.shaping && button == 0) {
            this.shaping = false;
            this.updateShapePreview();
            if (this.shapePreview != null) {
                this.undo.begin();
                this.shapePreview.forEach((px, py) -> this.setPixel(px, py, this.currentColor));
                this.undo.end();
                this.dirty = true;
            }
            this.shapePreview = null;
        }
        if (this.draggingCompass && this.compassTrayOpen && this.compassSlide > 0.8f) {
            double dx = x - this.dockSlotX(), dy = y - this.dockSlotY();
            if (dx * dx + dy * dy <= 1521.0) {
                this.compassDocked = true;
                this.dirty = true;
                sound(SoundEvents.LODESTONE_COMPASS_LOCK, 1.2f, 0.5f);
            }
        }
        this.toolsDrawer.mouseReleased(); // tool drawer
        this.finishStroke();
        this.panning = false;
        this.draggingCompass = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (!this.layout.canvas.contains(x, y) || this.overTrays(x, y) || this.overCompass(x, y)) {
            return super.mouseScrolled(x, y, sx, sy);
        }
        this.zoomAt(x, y, sy > 0.0 ? 1 : -1);
        return true;
    }

    private void zoomAt(double x, double y, int direction) {
        MapDeskLayout.Rect c = this.layout.canvas;
        double wx = centerX + (x - (c.x() + c.w() / 2.0)) / pixel;
        double wy = centerY + (y - (c.y() + c.h() / 2.0)) / pixel;
        pixel = Mth.clamp(pixel + 0.5 * direction, MIN_ZOOM, MAX_ZOOM);
        centerX = wx - (x - (c.x() + c.w() / 2.0)) / pixel;
        centerY = wy - (y - (c.y() + c.h() / 2.0)) / pixel;
    }

    /** Centres the view on everything drawn and zooms so it fits. */
    private void showAll() {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (Map.Entry<Long, int[]> e : this.tiles.entrySet()) {
            boolean any = false;
            for (int p : e.getValue()) {
                if (p != 0) {
                    any = true;
                    break;
                }
            }
            if (!any) continue;
            int tx = MapCanvasData.unpackX(e.getKey()) * 32, ty = MapCanvasData.unpackY(e.getKey()) * 32;
            minX = Math.min(minX, tx);
            minY = Math.min(minY, ty);
            maxX = Math.max(maxX, tx + 32);
            maxY = Math.max(maxY, ty + 32);
        }
        for (MapMarker m : this.markers) {
            minX = Math.min(minX, m.x() - 8);
            minY = Math.min(minY, m.y() - 8);
            maxX = Math.max(maxX, m.x() + 8);
            maxY = Math.max(maxY, m.y() + 8);
        }
        if (minX == Integer.MAX_VALUE) {
            centerX = 0;
            centerY = 0;
            pixel = 4.0;
            return;
        }
        MapDeskLayout.Rect c = this.layout.canvas;
        double fit = Math.min((c.w() - 16) / (double) (maxX - minX), (c.h() - 16) / (double) (maxY - minY));
        pixel = Mth.clamp(Math.floor(fit * 2) / 2.0, MIN_ZOOM, MAX_ZOOM);
        centerX = (minX + maxX) / 2.0;
        centerY = (minY + maxY) / 2.0;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            this.spaceDown = true;
            return true;
        }
        if (key == GLFW.GLFW_KEY_Z && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            this.undoStep();
            return true;
        }
        // Escape goes to Screen.keyPressed -> onClose(), which saves exactly like Done.
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            this.spaceDown = false;
            return true;
        }
        return super.keyReleased(key, scan, mods);
    }

    // ---------------------------------------------------------------- editing

    private void paint(double sx, double sy, boolean erase) {
        int color = erase ? 0 : this.currentColor;
        MapShapes.stamp(this.tip, this.brushSize, this.screenX(sx), this.screenY(sy), (x, y) -> this.setPixel(x, y, color));
        this.dirty = true;
    }

    private void updateShapePreview() {
        int pad = this.brushSize + 1;
        MapShapes.Mask mask = new MapShapes.Mask(Math.min(this.shapeX0, this.shapeX1) - pad, Math.min(this.shapeY0, this.shapeY1) - pad,
                Math.max(this.shapeX0, this.shapeX1) + pad, Math.max(this.shapeY0, this.shapeY1) + pad);
        MapShapes.shape(this.shape, this.tip, this.brushSize, this.shapeX0, this.shapeY0, this.shapeX1, this.shapeY1, mask);
        this.shapePreview = mask;
    }

    /** Fills the area under the point, but only inside what the map view shows now. */
    private void fillAt(int cx, int cy) {
        MapDeskLayout.Rect c = this.layout.canvas;
        int target = this.getPixel(cx, cy);
        if (target == this.currentColor) {
            return;
        }
        int minX = this.screenX(c.x()), minY = this.screenY(c.y());
        int maxX = this.screenX(c.right() - 1), maxY = this.screenY(c.bottom() - 1);
        MapShapes.Mask mask = new MapShapes.Mask(minX, minY, maxX, maxY);
        MapShapes.floodFill(this::getPixel, cx, cy, minX, minY, maxX, maxY, MapShapes.FILL_LIMIT, mask);
        this.undo.begin();
        mask.forEach((x, y) -> this.setPixel(x, y, this.currentColor));
        this.undo.end();
        this.dirty = true;
        sound(SoundEvents.BUCKET_EMPTY, 1.8f, 0.2f);
    }

    private void addMarker(double x, double y) {
        if (this.markers.size() < MapCanvasData.MAX_MARKERS) {
            MapMarker marker = new MapMarker(this.screenX(x), this.screenY(y), this.markerType);
            this.markers.add(marker);
            this.undo.begin();
            this.undo.action(() -> this.markers.remove(marker));
            this.undo.end();
            this.dirty = true;
        }
    }

    private void removeMarker(double x, double y) {
        MapMarker best = null;
        double bestDistance = 14.0;
        for (MapMarker marker : this.markers) {
            double distance = Math.hypot(this.worldX(marker.x()) - x, this.worldY(marker.y()) - y);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = marker;
            }
        }
        if (best != null) {
            int index = this.markers.indexOf(best);
            MapMarker removed = best;
            this.markers.remove(best);
            this.undo.begin();
            this.undo.action(() -> this.markers.add(Math.min(index, this.markers.size()), removed));
            this.undo.end();
            this.dirty = true;
        }
    }

    /** Takes back the last stroke, shape, fill or marker; with nothing left, removes the last marker as before. */
    private void undoStep() {
        this.cancelGestures();
        boolean done = this.undo.undo(this::setPixelRaw);
        if (!done && !this.markers.isEmpty()) {
            this.markers.remove(this.markers.size() - 1);
            done = true;
        }
        if (done) {
            this.dirty = true;
            sound(SoundEvents.BOOK_PAGE_TURN, 1.4f, 0.5f);
        }
    }

    private int getPixel(int x, int y) {
        int[] tile = this.tiles.get(MapCanvasData.pack(Math.floorDiv(x, 32), Math.floorDiv(y, 32)));
        return tile == null ? 0 : tile[Math.floorMod(y, 32) * 32 + Math.floorMod(x, 32)];
    }

    private void setPixel(int x, int y, int color) {
        int old = this.getPixel(x, y);
        if (old == color) {
            return;
        }
        if (this.setPixelRaw(x, y, color)) {
            this.undo.pixel(x, y, old);
        }
    }

    /** Same limits as before: at most MAX_TILES tiles, empty pixels never create a tile. */
    private boolean setPixelRaw(int x, int y, int color) {
        long key = MapCanvasData.pack(Math.floorDiv(x, 32), Math.floorDiv(y, 32));
        int[] tile = this.tiles.get(key);
        if (tile == null) {
            if (color == 0 || this.tiles.size() >= MapCanvasData.MAX_TILES) {
                return false;
            }
            tile = new int[MapCanvasData.TILE_PIXELS];
            this.tiles.put(key, tile);
        }
        tile[Math.floorMod(y, 32) * 32 + Math.floorMod(x, 32)] = color;
        return true;
    }

    private boolean overCompass(double x, double y) {
        if (!this.hasCompass) {
            return false;
        }
        int cx, cy;
        if (this.compassDocked) {
            if (this.compassSlide < 0.8f || x >= this.layout.compassTab.x()) {
                return false;
            }
            cx = this.dockSlotX();
            cy = this.dockSlotY();
        } else {
            if (!this.layout.canvas.contains(x, y)) {
                return false;
            }
            cx = this.worldX(this.compassCanvasX);
            cy = this.worldY(this.compassCanvasY);
        }
        double dx = x - cx;
        double dy = y - cy;
        return dx * dx + dy * dy <= 1156.0;
    }

    private int worldX(int x) {
        MapDeskLayout.Rect c = this.layout.canvas;
        return c.x() + c.w() / 2 + (int) Math.round((x - centerX) * pixel);
    }

    private int worldY(int y) {
        MapDeskLayout.Rect c = this.layout.canvas;
        return c.y() + c.h() / 2 + (int) Math.round((y - centerY) * pixel);
    }

    private int screenX(double x) {
        MapDeskLayout.Rect c = this.layout.canvas;
        return Mth.floor(centerX + (x - (c.x() + c.w() / 2.0)) / pixel);
    }

    private int screenY(double y) {
        MapDeskLayout.Rect c = this.layout.canvas;
        return Mth.floor(centerY + (y - (c.y() + c.h() / 2.0)) / pixel);
    }

    /** Done and Escape both end here, so both save the same way. */
    @Override
    public void onClose() {
        this.cancelGestures();
        if (this.dirty) {
            MapCanvasData data = MapCanvasData.of(this.tiles, this.markers, this.compassCanvasX, this.compassCanvasY, this.compassDocked);
            PacketDistributor.sendToServer((CustomPacketPayload) new MapSavePayload(this.hand == InteractionHand.MAIN_HAND, data), new CustomPacketPayload[0]);
            Minecraft.getInstance().player.getItemInHand(this.hand).set(ModDataComponents.MAP_CANVAS.get(), data);
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** What the tool drawer may read and change. */
    private final class DrawerHost implements MapToolsDrawer.Host {
        @Override
        public int color() {
            return MapDrawingScreen.this.currentColor;
        }

        @Override
        public void pickColor(int color) {
            MapDrawingScreen.this.currentColor = color;
        }

        @Override
        public int size() {
            return MapDrawingScreen.this.brushSize;
        }

        @Override
        public void setSize(int size) {
            MapDrawingScreen.this.brushSize = size;
        }

        @Override
        public boolean holdingMarker(MapMarkerType type) {
            return MapDrawingScreen.this.desk.holding(DeskHand.Held.MARKER) && MapDrawingScreen.this.markerType == type;
        }

        @Override
        public void takeMarker(MapMarkerType type) {
            if (this.holdingMarker(type)) {
                MapDrawingScreen.this.putBack();
            } else {
                MapDrawingScreen.this.markerType = type;
                MapDrawingScreen.this.take(DeskHand.Held.MARKER);
            }
        }

        @Override
        public boolean holdingEyedropper() {
            return MapDrawingScreen.this.desk.holding(DeskHand.Held.EYEDROPPER);
        }

        @Override
        public void takeEyedropper() {
            if (this.holdingEyedropper()) {
                MapDrawingScreen.this.putBack();
            } else {
                MapDrawingScreen.this.take(DeskHand.Held.EYEDROPPER);
            }
        }

        @Override
        public boolean canUndo() {
            return MapDrawingScreen.this.undo.size() > 0 || !MapDrawingScreen.this.markers.isEmpty();
        }

        @Override
        public void undo() {
            MapDrawingScreen.this.undoStep();
        }

        @Override
        public void zoom(int direction) {
            MapDeskLayout.Rect c = MapDrawingScreen.this.layout.canvas;
            MapDrawingScreen.this.zoomAt(c.x() + c.w() / 2.0, c.y() + c.h() / 2.0, direction);
        }

        @Override
        public void showAll() {
            MapDrawingScreen.this.showAll();
        }

        @Override
        public void done() {
            MapDrawingScreen.this.onClose();
        }
    }

    static {
        for (MapMarkerType type : MapMarkerType.values()) {
            MARKER_ICONS[type.ordinal()] = MapUi.icon("marker_" + type.id());
        }
        for (MapShapes.Shape s : MapShapes.Shape.values()) {
            SHAPE_ICONS[s.ordinal()] = MapUi.icon("draw_" + s.id);
        }
        for (MapShapes.Tip t : MapShapes.Tip.values()) {
            TIP_ICONS[t.ordinal()] = MapUi.icon("brush_" + t.id);
        }
        pixel = 4.0;
    }
}
