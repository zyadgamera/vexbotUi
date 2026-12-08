package dev.vexcontrol.ui.pages;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.*;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Settings for this window itself: window, animations, theme, behaviour after commands, arena defaults, cave limits. */
public class AppSettingsPage extends Page {
    private static final int[] ACCENTS = {0x8A4DFF, 0x4D8AFF, 0x35C46B, 0xFF9A3D, 0xFF4D6A, 0xE05CC8};
    private static final float[] SPEEDS = {0.5f, 1f, 1.5f, 2f};

    @Override protected void init() { }
    @Override public int minHeight() { return 560; }
    private static final int[] SIDEBAR = {0, 38, 90, 120, 150, 180, 200};

    private int colW() { return (w - 12) / 2; }

    @Override
    protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        ConfigStore.Data d = ConfigStore.data;
        int cw = colW(), lx = x, rx = x + cw + 12, top = y + 30;

        // ---- left column: window + animation + theme
        int yy = top;
        yy = card(c, f, lx, yy, cw, "Window", 74);
        Gfx.text(c, f, "Position and size are remembered. Drag the title bar to move, drag any edge or corner to resize.", lx + 10, yy - 58 + 18 > 0 ? top + 20 : top + 20, Theme.MUTED);
        ui.button(c, f, "Reset window size and position", null, lx + 10, top + 40, cw - 20, 20, 0, () -> { d.winX = -1; d.winY = -1; d.winW = 0; d.winH = 0; d.winMax = false; ConfigStore.save(); Toasts.push("Window reset. Reopen it to apply.", Toasts.INFO); });
        yy += 8;

        int ay = yy;
        yy = card(c, f, lx, yy, cw, "Animations and sound", 96);
        toggle(c, f, lx + 10, ay + 22, cw - 20, "Animations", d.animations, () -> d.animations = !d.animations);
        Gfx.text(c, f, "Speed", lx + 10, ay + 46, Theme.MUTED);
        int sw = (cw - 70) / 4;
        for (int i = 0; i < 4; i++) { float s = SPEEDS[i]; ui.button(c, f, s + "x", null, lx + 56 + i * (sw + 2), ay + 42, sw, 18, Math.abs(d.animSpeed - s) < 0.01f ? 2 : 0, () -> { d.animSpeed = s; ConfigStore.save(); }); }
        toggle(c, f, lx + 10, ay + 68, cw - 20, "UI click sounds", d.uiSounds, () -> d.uiSounds = !d.uiSounds);
        yy += 8;

        int ty = yy;
        yy = card(c, f, lx, yy, cw, "Theme", 70);
        Gfx.text(c, f, "Accent colour", lx + 10, ty + 22, Theme.MUTED);
        for (int i = 0; i < ACCENTS.length; i++) {
            int rgb = ACCENTS[i], sx = lx + 10 + i * 30;
            boolean sel = (d.accent & 0xFFFFFF) == rgb;
            Gfx.rrB(c, sx, ty + 36, 24, 22, 5, 0xFF000000 | rgb, sel ? 0xFFFFFFFF : Theme.BORDER);
            ui.hit(sx, ty + 36, 24, 22, () -> { d.accent = rgb; Theme.setAccent(rgb); ConfigStore.save(); });
        }
        toggle(c, f, lx + 10 + 6 * 30 + 6, ty + 36, cw - 10 - 6 * 30 - 16, "Dim game", d.dimBackground, () -> d.dimBackground = !d.dimBackground);

        // ---- right column: behaviour + arena defaults + cave limits + touch
        yy = top;
        int by = yy;
        yy = card(c, f, rx, yy, cw, "After a command runs", 66);
        String[] ids = {"KEEP", "MINIMIZE", "CLOSE"}, labels = {"Keep open", "Minimize", "Close"};
        int bw = (cw - 20 - 8) / 3;
        for (int i = 0; i < 3; i++) { String id = ids[i]; ui.button(c, f, labels[i], null, rx + 10 + i * (bw + 4), by + 24, bw, 22, d.afterCommand.equals(id) ? 2 : 0, () -> { d.afterCommand = id; ConfigStore.save(); }); }
        Gfx.fit(c, f, "Minimizing keeps bots and queued commands running.", rx + 10, by + 50, cw - 20, Theme.MUTED);
        yy += 8;

        int ry = yy;
        yy = card(c, f, rx, yy, cw, "Default arena", 66);
        String[] ak = {"end", "custom", "cave"}, al = {"The End", "Coordinates", "Cave"};
        for (int i = 0; i < 3; i++) { String id = ak[i]; ui.button(c, f, al[i], null, rx + 10 + i * (bw + 4), ry + 24, bw, 22, d.arenaKind.equals(id) ? 2 : 0, () -> { d.arenaKind = id; ConfigStore.save(); }); }
        Gfx.fit(c, f, "Used when you start a fight from the SMP page.", rx + 10, ry + 50, cw - 20, Theme.MUTED);
        yy += 8;

        int cy2 = yy;
        yy = card(c, f, rx, yy, cw, "Cave scan limits", 70);
        stepper(c, f, rx + 10, cy2 + 24, "Radius (chunks)", d.caveRadius, 2, 16, v -> d.caveRadius = v);
        stepper(c, f, rx + 10, cy2 + 46, "Budget (ms per tick)", d.caveBudgetMs, 1, 12, v -> d.caveBudgetMs = v);
        yy += 8;

        int py = yy;
        card(c, f, rx, yy, cw, "Touch and performance", 72);
        toggle(c, f, rx + 10, py + 22, cw - 20, "Touch mode (bigger window controls and scrollbars)", d.touchMode, () -> { d.touchMode = !d.touchMode; host.rebuild(); });
        Gfx.fit(c, f, "Lowest cost: turn Animations off. Rounded panels are batched.", rx + 10, py + 48, cw - 20, Theme.MUTED);

        // ---------------- appearance (2.1)
        int ap = top + 310;
        Gfx.textS(c, f, "Appearance", lx, ap, Theme.ACCENT_HI);
        ap += 14;
        int t1 = ap;
        card(c, f, lx, ap, cw, "Transparency", 92);
        slider(c, f, lx + 10, t1 + 24, cw - 20, "UI opacity", (d.uiOpacity - 0.3f) / 0.7f, v -> { d.uiOpacity = 0.3f + 0.7f * v; ConfigStore.applyAppearance(); }, Math.round(d.uiOpacity * 100) + "%");
        toggle(c, f, lx + 10, t1 + 48, cw - 20, "Transparent mode (45% opacity)", d.uiOpacity < 0.5f, () -> { d.uiOpacity = d.uiOpacity < 0.5f ? 1f : 0.45f; ConfigStore.applyAppearance(); });
        Gfx.fit(c, f, "Applies live. Text is always drawn at full strength.", lx + 10, t1 + 72, cw - 20, Theme.MUTED);
        int l1 = ap + 100;
        card(c, f, lx, l1, cw, "Layout", 118);
        toggle(c, f, lx + 10, l1 + 22, cw - 20, "Compact layout (tighter spacing, smaller rows)", d.compactLayout, () -> { d.compactLayout = !d.compactLayout; host.rebuild(); });
        int si = 0; for (int i = 0; i < SIDEBAR.length; i++) if (SIDEBAR[i] == d.sidebarW) si = i;
        final int sIdx = si;
        Gfx.text(c, f, "Sidebar width", lx + 10, l1 + 50, Theme.TEXT);
        int bxs = lx + 10 + Math.max(110, f.getWidth("Sidebar width") + 10);
        ui.button(c, f, "-", null, bxs, l1 + 45, 20, 18, 0, () -> { d.sidebarW = SIDEBAR[Math.max(0, sIdx - 1)]; ConfigStore.save(); host.rebuild(); });
        Gfx.center(c, f, d.sidebarW == 0 ? "Auto" : "" + d.sidebarW, bxs + 36, l1 + 50, Theme.TEXT, false);
        ui.button(c, f, "+", null, bxs + 52, l1 + 45, 20, 18, 0, () -> { d.sidebarW = SIDEBAR[Math.min(SIDEBAR.length - 1, sIdx + 1)]; ConfigStore.save(); host.rebuild(); });
        stepper(c, f, lx + 10, l1 + 72, "Corner radius", d.cornerRadius, 0, 10, v -> { d.cornerRadius = v; ConfigStore.applyAppearance(); });
        Gfx.fit(c, f, "Panel spacing follows Compact layout.", lx + 10, l1 + 98, cw - 20, Theme.MUTED);

        int g1 = ap;
        card(c, f, rx, g1, cw, "GUI scale", 118);
        String mode = d.guiScale < 0 ? "Game setting (not changed)" : d.guiScale == 0 ? "Auto-fit to this screen" : "Fixed " + d.guiScale;
        Gfx.fit(c, f, "Mode: " + mode, rx + 10, g1 + 24, cw - 20, Theme.TEXT);
        int eff = (int) Math.round(net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor());
        int b3 = (cw - 20 - 8) / 3;
        ui.button(c, f, "Smaller", null, rx + 10, g1 + 40, b3, 20, 0, () -> { d.guiScale = Math.max(1, eff - 1); ConfigStore.save(); ControlScreen.rescale(); });
        ui.button(c, f, "Auto", null, rx + 14 + b3, g1 + 40, b3, 20, d.guiScale == 0 ? 2 : 0, () -> { d.guiScale = 0; ConfigStore.save(); ControlScreen.rescale(); });
        ui.button(c, f, "Larger", null, rx + 18 + b3 * 2, g1 + 40, b3, 20, 0, () -> { d.guiScale = Math.min(6, eff + 1); ConfigStore.save(); ControlScreen.rescale(); });
        ui.button(c, f, "Do not change the game's GUI scale", null, rx + 10, g1 + 64, cw - 20, 18, d.guiScale < 0 ? 2 : 0, () -> { d.guiScale = -1; ConfigStore.save(); ControlScreen.rescale(); });
        Gfx.fit(c, f, "Current scale: " + eff + ". Restored when the window closes.", rx + 10, g1 + 88, cw - 20, Theme.MUTED);
        int o1 = g1 + 126;
        card(c, f, rx, o1, cw, "Menu", 92);
        toggle(c, f, rx + 10, o1 + 22, cw - 20, "Remember last opened tab", d.rememberTab, () -> d.rememberTab = !d.rememberTab);
        ui.button(c, f, "Reset appearance to defaults", null, rx + 10, o1 + 48, cw - 20, 20, 0, () -> {
            d.uiOpacity = 1f; d.compactLayout = false; d.sidebarW = 0; d.cornerRadius = 8; d.guiScale = 0; d.accent = 0x8A4DFF; Theme.setAccent(d.accent);
            ConfigStore.applyAppearance(); ConfigStore.save(); ControlScreen.rescale();
        });
        Gfx.fit(c, f, "Accent, opacity, layout and scale only. Bots and SMPs are untouched.", rx + 10, o1 + 72, cw - 20, Theme.MUTED);
    }

    private void slider(DrawContext c, TextRenderer f, int sx, int sy, int sw, String label, float v01, java.util.function.Consumer<Float> set, String shown) {
        Gfx.text(c, f, label, sx, sy + 4, Theme.TEXT);
        int tx = sx + 80, tw = sw - 80 - 40;
        Gfx.rr(c, tx, sy + 7, tw, 4, 2, Theme.INPUT);
        int kx = tx + Math.round(Math.max(0f, Math.min(1f, v01)) * tw);
        Gfx.rr(c, tx, sy + 7, kx - tx, 4, 2, Theme.ACCENT);
        Gfx.rrB(c, kx - 4, sy + 2, 8, 14, 3, Theme.ACCENT_HI, Theme.BORDER);
        Gfx.text(c, f, shown, tx + tw + 8, sy + 4, Theme.MUTED);
        ui.hit(tx - 4, sy, tw + 8, 18, () -> ui.startDragX(px -> set.accept(Math.max(0f, Math.min(1f, (px - tx) / (float) tw))), ConfigStore::save));
    }

    private int card(DrawContext c, TextRenderer f, int cx, int cy, int cw, String title, int ch) {
        Gfx.rrB(c, cx, cy, cw, ch, 6, Theme.CARD, Theme.BORDER);
        Gfx.rr(c, cx + 8, cy + 7, 3, 10, 1, Theme.ACCENT);
        Gfx.textS(c, f, title, cx + 16, cy + 7, Theme.TEXT);
        return cy + ch;
    }

    private void toggle(DrawContext c, TextRenderer f, int tx, int ty, int tw, String label, boolean on, Runnable flip) {
        Gfx.rrB(c, tx, ty, 14, 14, 4, on ? Theme.ACCENT : Theme.INPUT, Theme.BORDER);
        if (on) Gfx.center(c, f, "x", tx + 7, ty + 3, 0xFFFFFFFF, false);
        Gfx.fit(c, f, label, tx + 20, ty + 3, tw - 20, Theme.TEXT);
        ui.hit(tx, ty - 2, tw, 18, () -> { flip.run(); ConfigStore.save(); });
    }

    private void stepper(DrawContext c, TextRenderer f, int sx, int sy, String label, int v, int lo, int hi, java.util.function.IntConsumer set) {
        Gfx.text(c, f, label, sx, sy + 5, Theme.TEXT);
        int bx = sx + Math.max(110, f.getWidth(label) + 10);
        ui.button(c, f, "-", null, bx, sy, 20, 18, 0, () -> { set.accept(Math.max(lo, v - 1)); ConfigStore.save(); });
        Gfx.center(c, f, "" + v, bx + 36, sy + 5, Theme.TEXT, false);
        ui.button(c, f, "+", null, bx + 52, sy, 20, 18, 0, () -> { set.accept(Math.min(hi, v + 1)); ConfigStore.save(); });
    }
}
