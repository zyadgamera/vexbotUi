package dev.vexcontrol.ui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Drawing helpers: rounded rectangles built from fills (no version-specific rendering APIs).
 * Corner rows with the same inset are merged into one fill, so a rounded rect costs ~7 fills instead of ~23.
 */
public final class Gfx {
    private static final int[][] INSETS = new int[16][];
    public static float opacity = 1f, bgOpacity = 1f;
    public static int maxRadius = 8;
    public static boolean borders = true;
    private Gfx() {}

    public static int lerp(int a, int b, float t) {
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >> s) & 255, cb = (b >> s) & 255;
            r |= ((int) (ca + (cb - ca) * t) & 255) << s;
        }
        return r;
    }

    /** Multiplies the alpha channel of an ARGB colour. */
    public static int alpha(int col, float a) {
        int al = (int) (((col >>> 24) & 255) * Math.max(0f, Math.min(1f, a)));
        return (al << 24) | (col & 0xFFFFFF);
    }

    private static int[] insets(int r) {
        int[] in = r < INSETS.length ? INSETS[r] : null;
        if (in != null) return in;
        in = new int[r];
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            in[i] = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
        }
        if (r < INSETS.length) INSETS[r] = in;
        return in;
    }

    public static void rr(DrawContext c, int x, int y, int w, int h, int r, int col) {
        if (w <= 0 || h <= 0) return;
        if (opacity < 0.999f) col = alpha(col, opacity);
        r = Math.min(Math.min(r, maxRadius), Math.min(w, h) / 2);
        if (r <= 0) { c.fill(x, y, x + w, y + h, col); return; }
        int[] in = insets(r);
        int i = 0;
        while (i < r) {
            int j = i;
            while (j + 1 < r && in[j + 1] == in[i]) j++;
            c.fill(x + in[i], y + i, x + w - in[i], y + j + 1, col);
            c.fill(x + in[i], y + h - j - 1, x + w - in[i], y + h - i, col);
            i = j + 1;
        }
        if (h - 2 * r > 0) c.fill(x, y + r, x + w, y + h - r, col);
    }

    public static void rrB(DrawContext c, int x, int y, int w, int h, int r, int fill, int border) {
        if (!borders) { rr(c, x, y, w, h, r, fill); return; }
        if (opacity < 0.999f) {   // no double blending: fill once, border as thin strips
            rr(c, x, y, w, h, r, fill);
            int b = alpha(border, opacity);
            c.fill(x + 1, y, x + w - 1, y + 1, b); c.fill(x + 1, y + h - 1, x + w - 1, y + h, b);
            c.fill(x, y + 1, x + 1, y + h - 1, b); c.fill(x + w - 1, y + 1, x + w, y + h - 1, b);
            return;
        }
        // Draw the rounded fill once, then the thin outline as four strips.
        // The previous outer+inner rounded rectangles doubled the fill work for
        // every card and button (the most common operation in the menu).
        rr(c, x, y, w, h, r, fill);
        int b = border;
        c.fill(x + 1, y, x + w - 1, y + 1, b);
        c.fill(x + 1, y + h - 1, x + w - 1, y + h, b);
        c.fill(x, y + 1, x + 1, y + h - 1, b);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, b);
    }

    public static void text(DrawContext c, TextRenderer f, String s, int x, int y, int col) { c.drawText(f, s, x, y, col, false); }
    public static void textS(DrawContext c, TextRenderer f, String s, int x, int y, int col) { c.drawText(f, s, x, y, col, true); }
    public static void fit(DrawContext c, TextRenderer f, String s, int x, int y, int maxW, int col) { c.drawText(f, f.trimToWidth(s, Math.max(4, maxW)), x, y, col, false); }
    public static void center(DrawContext c, TextRenderer f, String s, int cx, int y, int col, boolean shadow) { c.drawText(f, s, cx - f.getWidth(s) / 2, y, col, shadow); }

    /** Card with purple title bar marker. */
    public static void card(DrawContext c, TextRenderer f, int x, int y, int w, int h, String title, String sub) {
        rrB(c, x, y, w, h, 6, Theme.CARD, Theme.BORDER);
        rr(c, x + 8, y + 8, 3, sub == null ? 10 : 20, 1, Theme.ACCENT);
        textS(c, f, title, x + 16, y + 8, Theme.TEXT);
        if (sub != null) text(c, f, sub, x + 16, y + 19, Theme.MUTED);
    }

    public static void dot(DrawContext c, int x, int y, int d, int col) { rr(c, x, y, d, d, d / 2, col); }

    /** Hollow 1px rectangle outline. */
    public static void outline(DrawContext c, int x, int y, int w, int h, int col) {
        c.fill(x, y, x + w, y + 1, col); c.fill(x, y + h - 1, x + w, y + h, col);
        c.fill(x, y + 1, x + 1, y + h - 1, col); c.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
    }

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
