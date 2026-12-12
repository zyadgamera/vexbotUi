package dev.vexcontrol.ui;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.pages.*;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Floating application window: draggable title bar, resizable edges/corners, minimize / maximize / close,
 * remembered position and size, animated page switches. Minimizing closes the screen (so the game is playable)
 * and leaves a small pill on the HUD; bots and queued commands keep running either way.
 */
public class ControlScreen extends Screen {
    private record Tab(String icon, Supplier<Page> factory) {}
    private static final Map<String, Tab> TABS = new LinkedHashMap<>();
    private static final Map<String, Page> PAGES = new HashMap<>();
    static {
        TABS.put("Home", new Tab("compass", HomePage::new));
        TABS.put("Bots", new Tab("armor_stand", BotsPage::new));
        TABS.put("Control", new Tab("command_block", ControlPage::new));
        TABS.put("Teams", new Tab("white_banner", TeamsHubPage::new));
        TABS.put("Tactics", new Tab("filled_map", () -> new OpsPage("tactics", "Tactics", "March, raid, guard, surround, wander, attack and event triggers")));
        TABS.put("Null", new Tab("ender_eye", NullPage::new));
        TABS.put("SMP", new Tab("grass_block", SmpPage::new));
        TABS.put("Arena", new Tab("iron_sword", ArenaHubPage::new));
        TABS.put("Behaviour", new Tab("redstone", () -> new OpsPage("behaviour", "Behaviour", "Difficulty, play style and team orders")));
        TABS.put("Movement", new Tab("leather_boots", () -> new OpsPage("movement", "Movement", "Follow, navigate and saved paths")));
        TABS.put("Appearance", new Tab("leather_chestplate", () -> new OpsPage("appearance", "Appearance", "Nicknames, skins, name pools, language")));
        TABS.put("Equipment", new Tab("chest", EquipmentPage::new));
        TABS.put("Keybinds", new Tab("lever", KeybindsPage::new));
        TABS.put("Presets", new Tab("bookshelf", PresetsPage::new));
        TABS.put("Settings", new Tab("repeater", SettingsPage::new));
        TABS.put("Command Reference", new Tab("writable_book", ReferencePage::new));
        TABS.put("More", new Tab("ender_chest", () -> new OpsPage("tools,extensions", "More", "Recording, extensions, version and any command")));
    }
    public static String currentTab = "Home";
    private static String searchQuery = "";
    private static ControlScreen open;
    private static int pendingAfter = -1;

    private static final int TITLE_H = 30, MIN_W = 720, MIN_H = 430;
    private static final int K_OPEN = 0x0A110001, K_SEL = 0x0A110002, K_PAGE = 0x0A110003;

    private final Ui ui = new Ui();
    private Page page;
    private boolean rectReady;
    private int wx, wy, ww, wh;                 // window rect
    private int navW, cx, cy, cw, ch;           // sidebar width and page rect
    private boolean maximized;
    private int dragMode;                       // 0 none, 1 move, 2 resize
    private int edge, startX, startY, startW, startH;
    private double pressX, pressY;
    private long lastRebuild;
    private boolean dirty;
    private TextFieldWidget search;
    private int pageScroll, pageVh;
    private boolean gone;
    private static boolean tabInit, scaleBusy;
    private static Integer savedGuiScale;
    private static float appliedScale = 1f;

    public ControlScreen() {
        super(Text.literal("VexBot Control"));
        if (!tabInit) { tabInit = true; if (ConfigStore.data.rememberTab && TABS.containsKey(ConfigStore.data.lastTab)) currentTab = ConfigStore.data.lastTab; }
        ConfigStore.data.minimized = false;
        if (Mc.client().player != null) VexState.refreshIfStale();
        Anim.restart(K_OPEN);
        Anim.restart(K_PAGE + currentTab.hashCode());
    }

    // ---------------------------------------------------------------- static hooks
    /** Called after the user ran a command from the window: keep open, minimize or close per the setting. */
    public static void afterCommand() { if (open != null) pendingAfter = 8; }

    public static void tickStatic() {
        if (pendingAfter > 0 && --pendingAfter == 0) {
            pendingAfter = -1;
            ControlScreen s = open;
            if (s == null) return;
            switch (ConfigStore.data.afterCommand) {
                case "MINIMIZE" -> s.minimize();
                case "CLOSE" -> s.close();
                default -> {}
            }
        }
    }

    public TextRenderer font() { return this.textRenderer; }
    public <T extends Element & Drawable & Selectable> T add(T widget) { return this.addDrawableChild(widget); }
    public void rebuild() { lastRebuild = System.currentTimeMillis(); dirty = false; this.clearAndInit(); }
    private boolean editBar; private int barY, barH;
    public void openTab(String name) { editBar = false; currentTab = name; pageScroll = 0; searchQuery = ""; Anim.restart(K_PAGE + name.hashCode()); rebuild(); }

    public void minimize() {
        ConfigStore.data.minimized = true;
        saveRect();
        Anim.restart(Hud.K_PILL);
        Toasts.push("Minimized - press J to restore", Toasts.INFO);
        this.close();
    }

    @Override public void removed() {
        gone = true;
        if (open == this) open = null;
        if (ConfigStore.data.rememberTab && !currentTab.equals(ConfigStore.data.lastTab)) { ConfigStore.data.lastTab = currentTab; ConfigStore.save(); }
        restoreScale();
        super.removed();
    }

    // ---------------------------------------------------------------- GUI scale (auto-fit to small screens)
    /** Puts the player's own GUI scale option back. Safe to call any time. */
    public static void restoreScale() {
        if (savedGuiScale == null) return;
        var cl = Mc.client();
        cl.options.getGuiScale().setValue(savedGuiScale);
        savedGuiScale = null;
        scaleBusy = true;
        try { cl.onResolutionChanged(); } finally { scaleBusy = false; }
    }

    /** Lowers (or sets) the GUI scale while this window is open. Returns true when it changed and re-initialised the screen. */
    private boolean applyScale() {
        ConfigStore.Data d = ConfigStore.data;
        if (d.guiScale < 0 || scaleBusy) return false;
        var cl = Mc.client();
        var win = cl.getWindow();
        int cur = (int) Math.round(win.getScaleFactor());
        int max = Math.max(1, win.calculateScaleFactor(0, cl.forcesUnicodeFont()));
        int target;
        if (d.guiScale == 0) {
            target = cur;
            while (target > 1 && (win.getFramebufferWidth() / target < MIN_W + 40 || win.getFramebufferHeight() / target < MIN_H - 40)) target--;
        } else target = Math.min(d.guiScale, max);
        if (target == cur) return false;
        if (savedGuiScale == null) savedGuiScale = cl.options.getGuiScale().getValue();
        cl.options.getGuiScale().setValue(target);
        scaleBusy = true;
        try { cl.onResolutionChanged(); } finally { scaleBusy = false; }
        return true;
    }

    /** Re-evaluates the scale after the setting changed. */
    public static void rescale() {
        ControlScreen s = open;
        if (s == null) return;
        restoreScale();
        if (!s.applyScale()) { scaleBusy = true; try { Mc.client().onResolutionChanged(); } finally { scaleBusy = false; } }
    }

    // ---------------------------------------------------------------- geometry
    private int minW() { return Math.min(MIN_W, width - 8); }
    private int minH() { return Math.min(MIN_H, height - 8); }

    private void initRect() {
        ConfigStore.Data d = ConfigStore.data;
        maximized = d.winMax;
        ww = d.winW > 0 ? d.winW : Math.min(1050, width - 24);
        wh = d.winH > 0 ? d.winH : Math.min(680, height - 24);
        wx = d.winX >= 0 ? d.winX : (width - ww) / 2;
        wy = d.winY >= 0 ? d.winY : (height - wh) / 2;
        rectReady = true;
        clampRect();
    }

    /** Keeps the window on screen and above the minimum size; maximized windows fill the screen. */
    private void clampRect() {
        if (maximized) { wx = 4; wy = 4; ww = width - 8; wh = height - 8; return; }
        ww = Math.max(minW(), Math.min(ww, width - 4));
        wh = Math.max(minH(), Math.min(wh, height - 4));
        wx = Math.max(0, Math.min(wx, width - ww));
        wy = Math.max(0, Math.min(wy, height - wh));
    }

    private void saveRect() {
        ConfigStore.Data d = ConfigStore.data;
        d.winMax = maximized;
        if (!maximized) { d.winX = wx; d.winY = wy; d.winW = ww; d.winH = wh; }
        ConfigStore.save();
    }

    private void toggleMax() { maximized = !maximized; if (!maximized) { ConfigStore.Data d = ConfigStore.data; if (d.winW > 0) { ww = d.winW; wh = d.winH; wx = d.winX; wy = d.winY; } } clampRect(); saveRect(); rebuild(); }

    /** Window scale (0.5x - 3x). The window is drawn through a scaled matrix, so any size works, not only whole GUI scales. */
    public static float uiScale() { return scale(); }
    private static float scale() {
        float requested = ConfigStore.data.uiScale;
        if (requested < 0.5f || requested > 3f) requested = 1f;
        // Keep enough logical space for the window's minimum layout. Without this cap,
        // high UI scales shrink the coordinate space below the page layouts' minimum
        // widths, causing columns and labels to collapse into each other on small screens.
        try {
            var win = Mc.client().getWindow();
            float fitW = win.getScaledWidth() / (float) (MIN_W + 24);
            float fitH = win.getScaledHeight() / (float) (MIN_H + 24);
            float maxFit = Math.max(0.5f, Math.min(3f, Math.min(fitW, fitH)));
            return Math.min(requested, maxFit);
        } catch (Throwable ignored) {
            return requested;
        }
    }
    private Click sc(Click k) { float s = scale(); return s == 1f ? k : new Click(k.x() / s, k.y() / s, k.buttonInfo()); }
    /** Re-lays the open window out at the current scale. */
    public static void reflow() {
        ControlScreen s = open;
        if (s == null) return;
        // Window dimensions are stored in logical UI coordinates. Convert through
        // physical pixels when the scale changes so the window does not suddenly
        // become tiny or oversized after moving the scale slider.
        float oldScale = appliedScale;
        int physicalW = Math.round(s.ww * oldScale);
        int physicalH = Math.round(s.wh * oldScale);
        int physicalX = Math.round(s.wx * oldScale);
        int physicalY = Math.round(s.wy * oldScale);
        float newScale = scale();
        if (oldScale > 0f && newScale > 0f && s.rectReady && !s.maximized) {
            s.ww = Math.max(1, Math.round(physicalW / newScale));
            s.wh = Math.max(1, Math.round(physicalH / newScale));
            s.wx = Math.round(physicalX / newScale);
            s.wy = Math.round(physicalY / newScale);
            s.clampRect();
        }
        s.clearAndInit();
    }

    private int btn() { return ConfigStore.data.touchMode ? 26 : 22; }
    private int margin() { return ConfigStore.data.touchMode ? 10 : 5; }

    private int edgeAt(double px, double py) {
        int m = margin();
        if (px < wx - m || px > wx + ww + m || py < wy - m || py > wy + wh + m) return 0;
        int e = 0;
        if (px < wx + m) e |= 1;
        if (px > wx + ww - m) e |= 2;
        if (py < wy + m) e |= 4;
        if (py > wy + wh - m) e |= 8;
        return e;
    }

    private boolean inTitle(double px, double py) { return px >= wx && px < wx + ww && py >= wy && py < wy + TITLE_H; }
    private boolean overSearch(double px, double py) { return search != null && px >= search.getX() - 4 && px < search.getX() + search.getWidth() + 4 && py >= wy && py < wy + TITLE_H; }

    private void requestRebuild() {
        if (System.currentTimeMillis() - lastRebuild > 45) rebuild(); else dirty = true;
    }

    // ---------------------------------------------------------------- layout
    @Override
    protected void init() {
        if (gone) return;
        open = this;
        float sc0 = scale();
        { var win = Mc.client().getWindow(); this.width = Math.round(win.getScaledWidth() / sc0); this.height = Math.round(win.getScaledHeight() / sc0); }
        if (applyScale()) return;   // the nested resize already laid everything out
        if (!rectReady) initRect(); else clampRect();
        ConfigStore.Data dd = ConfigStore.data;
        int autoNav = Math.max(124, Math.min(170, ww / 6));
        navW = dd.sidebarW > 0 ? Math.max(38, Math.min(200, dd.sidebarW)) : autoNav;
        int g = dd.panelGap > 0 ? dd.panelGap : dd.compactLayout ? 4 : 8;
        int b = btn();
        int searchW = Math.max(100, Math.min(210, ww / 4));
        int sx = wx + ww - 6 - b * 3 - 12 - searchW;
        search = new TextFieldWidget(font(), sx + 6, wy + (TITLE_H - 10) / 2, searchW - 12, 12, Text.literal("Search"));
        search.setDrawsBackground(false); search.setMaxLength(60); search.setPlaceholder(Text.literal("Search anything...")); search.setText(searchQuery);
        search.setChangedListener(v -> { searchQuery = v; rebuild(); });
        this.addDrawableChild(search);
        if (!searchQuery.isEmpty()) this.setInitialFocus(search);
        cx = wx + 6 + navW + g; cy = wy + TITLE_H + g; cw = wx + ww - 6 - cx; ch = wy + wh - 6 - cy;
        barH = 0;
        { ConfigStore.PageBar pb = ConfigStore.data.pageBars.get(currentTab);
          if (!editBar && searchQuery.isEmpty() && pb != null && pb.size > 0 && (!pb.note.isBlank() || !pb.buttons.isEmpty())) { barH = PageBarEditorPage.SIZES[Math.min(3, pb.size)]; barY = cy; cy += barH + g; ch -= barH + g; } }
        page = editBar ? new PageBarEditorPage(currentTab, () -> { editBar = false; rebuild(); }) : searchQuery.isEmpty() ? PAGES.computeIfAbsent(currentTab, k -> TABS.get(k).factory().get()) : new SearchPage(searchQuery);
        pageVh = Math.max(ch, page.minHeight());
        pageScroll = Math.max(0, Math.min(pageScroll, pageVh - ch));
        page.layout(this, ui, cx, cy - pageScroll, pageVh > ch ? cw - 10 : cw, pageVh);
        page.initPage();
        appliedScale = sc0;
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) { /* no vanilla blur/dim: drawn in render() */ }

    // ---------------------------------------------------------------- drawing
    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        float s = scale();
        if (s == 1f) { renderInner(c, mx, my, delta); return; }
        c.getMatrices().pushMatrix();
        c.getMatrices().scale(s, s);
        try { renderInner(c, Math.round(mx / s), Math.round(my / s), delta); } finally { c.getMatrices().popMatrix(); }
    }

    private void renderInner(DrawContext c, int mx, int my, float delta) {
        if (dirty && System.currentTimeMillis() - lastRebuild > 45 && dragMode != 0) rebuild();
        ui.begin(mx, my);
        TextRenderer f = font();
        float open = Anim.to(K_OPEN, 1f, 200f);
        if (ConfigStore.data.dimBackground) c.fill(0, 0, width, height, Gfx.alpha(Theme.SCRIM, 0.40f * open));
        float po = Gfx.opacity; Gfx.opacity = po * Gfx.bgOpacity;
        Gfx.rrB(c, wx, wy, ww, wh, 8, Theme.WINDOW, Theme.BORDER_HI);
        Gfx.opacity = po;
        drawTitleBar(c, f, mx, my);
        drawSidebar(c, f);
        if (barH > 0) drawBar(c, f);
        c.enableScissor(cx, cy, cx + cw, cy + ch);
        ui.clip(cx, cy, cw, ch);
        page.renderPage(c, mx, my);
        ui.unclip();
        c.disableScissor();
        drawPageScrollbar(c);
        super.render(c, mx, my, delta);
        // resize affordance: highlight the edge under the cursor
        if (!maximized && dragMode != 2) {
            int e = edgeAt(mx, my);
            if (e != 0) drawEdge(c, e);
        }
        // fade-ins (window open, page switch): cover with decaying window colour
        float pf = Anim.to(K_PAGE + currentTab.hashCode(), 1f, 220f);
        if (pf < 1f && dragMode == 0) c.fill(cx, cy, cx + cw, cy + ch, Gfx.alpha(Theme.WINDOW, 1f - pf));
        if (open < 1f && dragMode == 0) c.fill(wx, wy, wx + ww, wy + wh, Gfx.alpha(Theme.WINDOW, 1f - open));
        Toasts.render(c, f, wx + ww - 10, wy + TITLE_H + 10);
    }

    private void drawBar(DrawContext c, TextRenderer f) {
        ConfigStore.PageBar pb = ConfigStore.data.pageBars.get(currentTab);
        if (pb == null) return;
        int bx = cx, bw = cw;
        Gfx.rrB(c, bx, barY, bw, barH, 6, Gfx.alpha(0xFF000000 | pb.color, 0.30f), 0xFF000000 | pb.color);
        int right = bx + bw - 8, rows = Math.max(1, (barH - 6) / 22);
        int n = pb.buttons.size(), per = Math.max(1, (n + rows - 1) / rows), bwid = Math.min(140, Math.max(70, bw / 3 / Math.max(1, per)));
        for (int i = 0; i < n; i++) {
            var q = pb.buttons.get(i); int col = i / rows, row = i % rows;
            int px = right - (col + 1) * (bwid + 4) + 4;
            if (px < bx + bw / 3) break;
            ui.button(c, f, q.label, dev.vexcontrol.vex.QuickActions.icon(q), px, barY + 4 + row * 22, bwid, 18, 0, () -> dev.vexcontrol.vex.QuickActions.run(q, this));
        }
        int tw = Math.max(40, right - (per * (bwid + 4)) - bx - 20);
        int ty = barY + 6;
        for (String l : Gfx.wrap(f, pb.note, tw)) { if (ty + 9 > barY + barH) break; Gfx.text(c, f, l, bx + 10, ty, Theme.TEXT); ty += 11; }
    }

    private void drawPageScrollbar(DrawContext c) {
        if (pageVh <= ch) return;
        int bw = ConfigStore.data.touchMode ? 8 : 6, bx = cx + cw - bw - 1, max = pageVh - ch;
        int th = Math.max(20, ch * ch / pageVh), travel = Math.max(1, ch - th), ty = cy + travel * pageScroll / max;
        Gfx.rr(c, bx, cy, bw, ch, 3, Theme.CARD);
        Gfx.rr(c, bx, ty, bw, th, 3, ui.over(bx - 3, cy, bw + 6, ch) ? Theme.ACCENT_HI : Theme.ACCENT);
        ui.hit(bx - 4, cy, bw + 8, ch, () -> ui.startDrag(py -> {
            float f = (py - cy - th / 2f) / travel;
            int ns = Math.max(0, Math.min(max, Math.round(f * max)));
            if (ns != pageScroll) { pageScroll = ns; requestRebuild(); }
        }));
    }

    private boolean scrollPage(double v) {
        if (pageVh <= ch) return false;
        int ns = Math.max(0, Math.min(pageVh - ch, pageScroll - (int) Math.signum(v) * 28));
        if (ns == pageScroll) return false;
        pageScroll = ns; rebuild(); return true;
    }

    private void drawEdge(DrawContext c, int e) {
        int col = Theme.ACCENT_HI;
        if ((e & 1) != 0) c.fill(wx, wy + 6, wx + 2, wy + wh - 6, col);
        if ((e & 2) != 0) c.fill(wx + ww - 2, wy + 6, wx + ww, wy + wh - 6, col);
        if ((e & 4) != 0) c.fill(wx + 6, wy, wx + ww - 6, wy + 2, col);
        if ((e & 8) != 0) c.fill(wx + 6, wy + wh - 2, wx + ww - 6, wy + wh, col);
    }

    private void drawTitleBar(DrawContext c, TextRenderer f, int mx, int my) {
        Gfx.rr(c, wx + 1, wy + 1, ww - 2, TITLE_H - 1, 7, Theme.PANEL);
        c.fill(wx + 1, wy + TITLE_H, wx + ww - 1, wy + TITLE_H + 1, Theme.BORDER);
        Logo.draw(c, wx + 7, wy + 2, 26);
        if (ww >= 600) {
            Gfx.textS(c, f, "VexBot Control", wx + 38, wy + 6, Theme.TEXT);
            Gfx.fit(c, f, VexLink.installedLocally() ? "Control Center 2.2 - VexBot " + VexLink.version() : "Control Center 2.2 - server commands", wx + 38, wy + 17, Math.max(40, search.getX() - wx - 50 - 34), Theme.MUTED);
        }
        // search box background (the TextFieldWidget itself is drawn borderless by super.render)
        Gfx.rrB(c, search.getX() - 6, wy + 5, search.getWidth() + 12, TITLE_H - 10, 5, Theme.INPUT, Theme.BORDER);
        ui.button(c, f, "", Icons.item("writable_book"), search.getX() - 6 - 28, wy + 5, 22, TITLE_H - 10, editBar ? 2 : 0, () -> { editBar = !editBar; pageScroll = 0; rebuild(); });
        // window controls
        int b = btn(), by = wy + (TITLE_H - b) / 2 + 1, bx = wx + ww - 6 - b * 3 - 4;
        windowButton(c, bx, by, b, 0, mx, my);
        windowButton(c, bx + b + 2, by, b, 1, mx, my);
        windowButton(c, bx + (b + 2) * 2, by, b, 2, mx, my);
    }

    /** kind: 0 minimize, 1 maximize/restore, 2 close. Glyphs are drawn from fills so they never depend on font coverage. */
    private void windowButton(DrawContext c, int x, int y, int s, int kind, int mx, int my) {
        boolean on = ui.over(x, y, s, s);
        int key = 0x0B000000 + kind;
        float t = ui.hover(key, on);
        int hot = kind == 2 ? Theme.BAD : Theme.ACCENT;
        Gfx.rr(c, x, y, s, s, 5, Gfx.lerp(Theme.CARD2, hot, t * 0.85f));
        int g = Gfx.lerp(0xFFD0D0D0, 0xFFFFFFFF, t), m = s / 2, o = 5;
        switch (kind) {
            case 0 -> c.fill(x + o, y + m + 3, x + s - o, y + m + 5, g);
            case 1 -> {
                if (!maximized) Gfx.outline(c, x + o, y + o, s - 2 * o, s - 2 * o, g);
                else { Gfx.outline(c, x + o + 2, y + o, s - 2 * o - 2, s - 2 * o - 2, g); Gfx.outline(c, x + o, y + o + 2, s - 2 * o - 2, s - 2 * o - 2, g); }
            }
            default -> { for (int i = 0; i < s - 2 * o; i++) { c.fill(x + o + i, y + o + i, x + o + i + 2, y + o + i + 1, g); c.fill(x + s - o - 1 - i, y + o + i, x + s - o + 1 - i, y + o + i + 1, g); } }
        }
        Runnable act = kind == 0 ? this::minimize : kind == 1 ? this::toggleMax : this::close;
        ui.hit(x, y, s, s, act, key);
    }

    /** Tabs in the order and visibility you chose (Home and Settings can never be hidden). */
    public static java.util.List<String> orderedTabs() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String n : ConfigStore.data.tabOrder) if (TABS.containsKey(n) && !out.contains(n)) out.add(n);
        for (String n : TABS.keySet()) if (!out.contains(n)) out.add(n);
        return out;
    }
    public static java.util.List<String> visibleTabs() {
        java.util.List<String> out = orderedTabs();
        out.removeIf(n -> ConfigStore.data.tabHidden.contains(n) && !n.equals("Home") && !n.equals("Settings"));
        return out;
    }
    public static String tabIcon(String n) { Tab t = TABS.get(n); return t == null ? "paper" : t.icon(); }

    private void drawSidebar(DrawContext c, TextRenderer f) {
        int sx = wx + 6, sy = wy + TITLE_H + 6, sh = wh - TITLE_H - 12;
        Gfx.rrB(c, sx, sy, navW, sh, 6, Theme.PANEL, Theme.BORDER);
        boolean compact = navW < 60;
        int statusH = compact ? 0 : 40;
        // Build the visible tab list once per frame; the old code rebuilt it twice.
        java.util.List<String> vis = visibleTabs();
        int rowH = Math.max(18, Math.min(ConfigStore.data.compactLayout ? 22 : 27, (sh - 12 - statusH) / Math.max(1, vis.size())));
        int ny = sy + 6, idx = 0, selIdx = -1;
        for (String name : vis) { if (searchQuery.isEmpty() && name.equals(currentTab)) selIdx = idx; idx++; }
        if (selIdx >= 0) {   // animated selection pill
            float yy = Anim.to(K_SEL, ny + selIdx * rowH, 200f);
            Gfx.rr(c, sx + 4, (int) yy, navW - 8, rowH - 2, 5, Theme.ACCENT);
        }
        for (String name : vis) {
            boolean sel = searchQuery.isEmpty() && name.equals(currentTab), hov = ui.over(sx + 4, ny, navW - 8, rowH - 2);
            float hover = ui.hover(ny * 13 + 5, hov);
            if (!sel && hover > 0.01f) Gfx.rr(c, sx + 4, ny, navW - 8, rowH - 2, 5, Gfx.alpha(Theme.CARD2, hover));
            if (Glyphs.has(name)) Glyphs.draw(c, name, sx + (compact ? (navW - 16) / 2 : 8), ny + (rowH - 2 - 16) / 2, sel, hover);
            else c.drawItem(Icons.item(TABS.get(name).icon()), sx + (compact ? (navW - 16) / 2 : 8), ny + (rowH - 2 - 16) / 2);
            if (!compact) Gfx.fit(c, f, name, sx + 28, ny + (rowH - 10) / 2, navW - 32, sel ? 0xFFFFFFFF : Theme.TEXT);
            String n2 = name;
            ui.hit(sx + 4, ny, navW - 8, rowH - 2, () -> openTab(n2));
            ny += rowH;
        }
        if (compact) return;
        int by = sy + sh - 36;
        Gfx.rrB(c, sx + 4, by, navW - 8, 30, 6, Theme.CARD, Theme.BORDER);
        boolean ok = VexLink.compatible();
        Gfx.dot(c, sx + 10, by + 11, 7, ok ? Theme.OK : Theme.WARN);
        Gfx.fit(c, f, VexLink.installedLocally() ? "VexBot " + VexLink.version() : "VexBot (server-side)", sx + 22, by + 6, navW - 30, Theme.TEXT);
        Gfx.fit(c, f, ok ? "Connected" : VexLink.installedLocally() ? "Untested version" : "Commands only", sx + 22, by + 17, navW - 30, Theme.MUTED);
    }

    // ---------------------------------------------------------------- input
    @Override
    public boolean mouseClicked(Click click0, boolean doubled) {
        Click click = sc(click0);
        double px = click.x(), py = click.y();
        if (!maximized) {
            int e = edgeAt(px, py);
            if (e != 0) { dragMode = 2; edge = e; pressX = px; pressY = py; startX = wx; startY = wy; startW = ww; startH = wh; return true; }
        }
        if (inTitle(px, py) && !ui.hasHitAt(px, py) && !overSearch(px, py)) {
            if (doubled) { toggleMax(); return true; }
            if (!maximized) { dragMode = 1; pressX = px; pressY = py; startX = wx; startY = wy; }
            return true;
        }
        boolean handledByWidget = super.mouseClicked(click, doubled);
        if (ui.click(px, py)) return true;
        return handledByWidget;
    }

    @Override
    public boolean mouseDragged(Click click0, double dx0, double dy0) {
        Click click = sc(click0); double dx = dx0 / scale(), dy = dy0 / scale();
        double px = click.x(), py = click.y();
        if (dragMode == 1) {
            wx = (int) (startX + px - pressX); wy = (int) (startY + py - pressY);
            wx = Math.max(0, Math.min(wx, width - ww)); wy = Math.max(0, Math.min(wy, height - wh));
            requestRebuild();
            return true;
        }
        if (dragMode == 2) {
            int ddx = (int) (px - pressX), ddy = (int) (py - pressY);
            int nx = startX, ny = startY, nw = startW, nh = startH;
            if ((edge & 1) != 0) { nw = startW - ddx; nx = startX + ddx; }
            if ((edge & 2) != 0) nw = startW + ddx;
            if ((edge & 4) != 0) { nh = startH - ddy; ny = startY + ddy; }
            if ((edge & 8) != 0) nh = startH + ddy;
            if (nw < minW()) { if ((edge & 1) != 0) nx -= (minW() - nw); nw = minW(); }
            if (nh < minH()) { if ((edge & 4) != 0) ny -= (minH() - nh); nh = minH(); }
            if (nx < 0) { nw += nx; nx = 0; }
            if (ny < 0) { nh += ny; ny = 0; }
            if (nx + nw > width) nw = width - nx;
            if (ny + nh > height) nh = height - ny;
            wx = nx; wy = ny; ww = nw; wh = nh;
            requestRebuild();
            return true;
        }
        if (ui.dragging()) { ui.dragTo((int) px, (int) py); return true; }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click0) {
        Click click = sc(click0);
        boolean was = dragMode != 0 || ui.dragging();
        if (dragMode != 0) { dragMode = 0; saveRect(); rebuild(); }
        ui.endDrag();
        return was || super.mouseReleased(click);
    }

    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { float s = scale(); return page.scrolled(v) || scrollPage(v) || super.mouseScrolled(mx / s, my / s, h, v); }
    @Override public boolean keyPressed(KeyInput input) { return page.keyPressed(input.key()) || super.keyPressed(input); }
    @Override public boolean shouldPause() { return false; }
}
