package dev.vexcontrol.ui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Drawing helpers: rounded rectangles built from fills (no version-specific rendering APIs). */
public final class Gfx {
    private Gfx() {}

    public static int lerp(int a, int b, float t) {
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >> s) & 255, cb = (b >> s) & 255;
            r |= ((int) (ca + (cb - ca) * t) & 255) << s;
        }
        return r;
    }

    public static void rr(DrawContext c, int x, int y, int w, int h, int r, int col) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (w <= 0 || h <= 0) return;
        if (r <= 0) { c.fill(x, y, x + w, y + h, col); return; }
        c.fill(x + r, y, x + w - r, y + h, col);
        c.fill(x, y + r, x + r, y + h - r, col);
        c.fill(x + w - r, y + r, x + w, y + h - r, col);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + r, y + i + 1, col);
            c.fill(x + w - r, y + i, x + w - inset, y + i + 1, col);
            c.fill(x + inset, y + h - i - 1, x + r, y + h - i, col);
            c.fill(x + w - r, y + h - i - 1, x + w - inset, y + h - i, col);
        }
    }

    public static void rrB(DrawContext c, int x, int y, int w, int h, int r, int fill, int border) {
        rr(c, x, y, w, h, r, border);
        rr(c, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
    }

    public static void text(DrawContext c, TextRenderer f, String s, int x, int y, int col) { c.drawText(f, s, x, y, col, false); }
    public static void textS(DrawContext c, TextRenderer f, String s, int x, int y, int col) { c.drawText(f, s, x, y, col, true); }
    public static void fit(DrawContext c, TextRenderer f, String s, int x, int y, int maxW, int col) { c.drawText(f, f.trimToWidth(s, Math.max(4, maxW)), x, y, col, false); }
    public static void center(DrawContext c, TextRenderer f, String s, int cx, int y, int col, boolean shadow) { c.drawText(f, s, cx - f.getWidth(s) / 2, y, col, shadow); }

    /** Card with purple title bar marker, like the concept art. */
    public static void card(DrawContext c, TextRenderer f, int x, int y, int w, int h, String title, String sub) {
        rrB(c, x, y, w, h, 6, Theme.CARD, Theme.BORDER);
        rr(c, x + 8, y + 8, 3, sub == null ? 10 : 20, 1, Theme.ACCENT);
        textS(c, f, title, x + 16, y + 8, Theme.TEXT);
        if (sub != null) text(c, f, sub, x + 16, y + 19, Theme.MUTED);
    }

    public static void dot(DrawContext c, int x, int y, int d, int col) { rr(c, x, y, d, d, d / 2, col); }

    public static java.util.List<String> wrap(TextRenderer f, String s, int width) {
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            String t = line.length() == 0 ? word : line + " " + word;
            if (f.getWidth(t) > width && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); } else line = new StringBuilder(t);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
}
