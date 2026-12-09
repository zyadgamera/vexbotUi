package dev.vexcontrol.ui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Small slide-in notifications. Drawn by the window while open and by the HUD while minimized/closed. */
public final class Toasts {
    public static final int INFO = 0, OK = 1, WARN = 2, BAD = 3;
    private record T(String text, int kind, long t0) {}
    private static final List<T> LIST = new ArrayList<>();
    private static final long LIFE = 3400, IN = 240, OUT = 420;
    private Toasts() {}

    public static void push(String text, int kind) {
        if (text == null || text.isBlank()) return;
        if (text.length() > 90) text = text.substring(0, 87) + "...";
        if (kind == BAD) dev.vexcontrol.vex.Activity.add("error", text); else if (kind == WARN) dev.vexcontrol.vex.Activity.add("warn", text);
        LIST.add(new T(text, kind, System.currentTimeMillis()));
        while (LIST.size() > 4) LIST.remove(0);
    }

    /** Right edge at rightX, first toast at topY. */
    public static void render(DrawContext c, TextRenderer f, int rightX, int topY) {
        if (LIST.isEmpty()) return;
        long now = System.currentTimeMillis();
        LIST.removeIf(t -> now - t.t0 > LIFE);
        int y = topY;
        for (T t : LIST) {
            long age = now - t.t0;
            float in = Math.min(1f, age / (float) IN);
            float fade = age > LIFE - OUT ? Math.max(0f, (LIFE - age) / (float) OUT) : 1f;
            int w = Math.min(260, f.getWidth(t.text) + 32), h = 22;
            int slide = (int) ((1f - Anim.easeOutBack(in)) * (w + 12));
            int x = rightX - w + slide;
            int col = switch (t.kind) { case OK -> Theme.OK; case WARN -> Theme.WARN; case BAD -> Theme.BAD; default -> Theme.INFO; };
            Gfx.rrB(c, x, y, w, h, 5, Gfx.alpha(Theme.CARD, fade), Gfx.alpha(col, fade));
            Gfx.rr(c, x + 8, y + 8, 6, 6, 3, Gfx.alpha(col, fade));
            c.drawText(f, f.trimToWidth(t.text, w - 28), x + 20, y + 7, Gfx.alpha(Theme.TEXT, fade), false);
            y += h + 4;
        }
    }
}
