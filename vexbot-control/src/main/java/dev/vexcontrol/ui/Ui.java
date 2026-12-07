package dev.vexcontrol.ui;

import dev.vexcontrol.compat.Mc;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

import java.util.*;

/** Immediate-mode helper: widgets are drawn and registered every frame, clicks hit-test the last frame. */
public final class Ui {
    private record Hit(int x, int y, int w, int h, Runnable action) {}
    public int mx, my;
    private final List<Hit> hits = new ArrayList<>();
    private final Map<Integer, Float> anim = new HashMap<>();

    public void begin(int mx, int my) { this.mx = mx; this.my = my; hits.clear(); }
    public boolean over(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    public void hit(int x, int y, int w, int h, Runnable r) { hits.add(new Hit(x, y, w, h, r)); }

    public boolean click(double px, double py) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (px >= h.x && px < h.x + h.w && py >= h.y && py < h.y + h.h) { Mc.click(); h.action.run(); return true; }
        }
        return false;
    }

    public float hover(int key, boolean on) {
        float v = anim.getOrDefault(key, 0f);
        v += ((on ? 1f : 0f) - v) * 0.3f;
        anim.put(key, v);
        return v;
    }

    /** style: 0 normal, 1 primary (purple), 2 selected chip. */
    public void button(DrawContext c, TextRenderer f, String label, ItemStack icon, int x, int y, int w, int h, int style, Runnable action) {
        boolean on = over(x, y, w, h);
        float t = hover(x * 7919 + y * 104729 + w, on);
        int base = style == 1 ? Theme.ACCENT_DK : style == 2 ? Theme.ACCENT_DK : Theme.CARD2;
        int hi = style == 0 ? 0xFF3A3A4D : Theme.ACCENT;
        int border = style == 0 ? Theme.BORDER : Gfx.lerp(Theme.BORDER_HI, Theme.ACCENT_HI, t);
        Gfx.rrB(c, x, y, w, h, 5, Gfx.lerp(base, hi, t * 0.85f), border);
        int tx = x + w / 2, ty = y + (h - 8) / 2;
        int iw = icon != null ? 18 : 0;
        int lw = f.getWidth(label);
        int start = x + (w - lw - iw) / 2;
        if (icon != null) { c.drawItem(icon, start, y + (h - 16) / 2); start += iw; }
        c.drawText(f, f.trimToWidth(label, w - iw - 6), start, ty, Theme.TEXT, true);
        hit(x, y, w, h, action);
    }
}
