package dev.vexcontrol.ui;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

import java.util.*;
import java.util.function.IntConsumer;

/** Immediate-mode helper: widgets are drawn and registered every frame, clicks hit-test the last frame. */
public final class Ui {
    private record Hit(int x, int y, int w, int h, Runnable action, int key) {}
    public int mx, my;
    public double cx, cy;   // position of the click that is being dispatched
    private final List<Hit> hits = new ArrayList<>();
    private IntConsumer drag;
    private boolean clipOn; private int cx0, cy0, cx1, cy1;
    /** Hits registered while a clip is active only respond inside it (content scrolled out of view cannot be clicked). */
    public void clip(int x, int y, int w, int h) { clipOn = true; cx0 = x; cy0 = y; cx1 = x + w; cy1 = y + h; }
    public void unclip() { clipOn = false; }
    private void add(int x, int y, int w, int h, Runnable r, int key) {
        if (clipOn) {
            int x0 = Math.max(x, cx0), y0 = Math.max(y, cy0), x1 = Math.min(x + w, cx1), y1 = Math.min(y + h, cy1);
            if (x1 <= x0 || y1 <= y0) return;
            x = x0; y = y0; w = x1 - x0; h = y1 - y0;
        }
        hits.add(new Hit(x, y, w, h, r, key));
    }

    public void begin(int mx, int my) { this.mx = mx; this.my = my; hits.clear(); clipOn = false; }
    public boolean over(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    public void hit(int x, int y, int w, int h, Runnable r) { add(x, y, w, h, r, 0); }
    public void hit(int x, int y, int w, int h, Runnable r, int key) { add(x, y, w, h, r, key); }

    public boolean hasHitAt(double px, double py) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (px >= h.x && px < h.x + h.w && py >= h.y && py < h.y + h.h) return true;
        }
        return false;
    }

    public boolean click(double px, double py) {
        cx = px; cy = py;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (px >= h.x && px < h.x + h.w && py >= h.y && py < h.y + h.h) {
                if (ConfigStore.data.uiSounds) Mc.click();
                if (h.key != 0) Anim.pulse(h.key);
                h.action.run();
                return true;
            }
        }
        return false;
    }

    /** Scrollbar-style drags: the consumer receives the mouse Y until the button is released. */
    private boolean dragIsX; private Runnable dragEnd;
    public void startDrag(IntConsumer c) { drag = c; dragIsX = false; dragEnd = null; c.accept((int) cy); }
    /** Horizontal drag (sliders): the consumer receives the mouse X; end runs on release. */
    public void startDragX(IntConsumer c, Runnable end) { drag = c; dragIsX = true; dragEnd = end; c.accept((int) cx); }
    public boolean dragging() { return drag != null; }
    public void dragTo(int px, int py) { if (drag != null) drag.accept(dragIsX ? px : py); }
    public void endDrag() { drag = null; if (dragEnd != null) { Runnable r = dragEnd; dragEnd = null; r.run(); } }

    public float hover(int key, boolean on) { return Anim.to(key, on ? 1f : 0f, 140f); }

    /** style: 0 normal, 1 primary (accent), 2 selected chip. */
    public void button(DrawContext c, TextRenderer f, String label, ItemStack icon, int x, int y, int w, int h, int style, Runnable action) {
        boolean on = over(x, y, w, h);
        int key = x * 7919 + y * 104729 + w;
        float t = hover(key, on), p = Anim.pulseValue(key);
        int base = style == 0 ? Theme.CARD2 : Theme.ACCENT_DK;
        int hi = style == 0 ? 0xFF3A3A3A : Theme.ACCENT;
        int border = style == 0 ? Theme.BORDER : Gfx.lerp(Theme.BORDER_HI, Theme.ACCENT_HI, t);
        int fill = Gfx.lerp(Gfx.lerp(base, hi, t * 0.85f), Theme.ACCENT_HI, p * 0.6f);
        Gfx.rrB(c, x, y, w, h, 5, fill, border);
        int ty = y + (h - 8) / 2;
        int iw = icon != null ? 18 : 0;
        int lw = f.getWidth(label);
        int start = x + (w - lw - iw) / 2;
        if (icon != null) { c.drawItem(icon, start, y + (h - 16) / 2); start += iw; }
        c.drawText(f, f.trimToWidth(label, w - iw - 6), start, ty, Theme.TEXT, true);
        hit(x, y, w, h, action, key);
    }
}
