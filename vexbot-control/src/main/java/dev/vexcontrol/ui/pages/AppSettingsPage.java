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
