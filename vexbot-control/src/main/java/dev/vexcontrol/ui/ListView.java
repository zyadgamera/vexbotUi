package dev.vexcontrol.ui;

import net.minecraft.client.gui.DrawContext;

/** Scrollable list of rounded rows. Rows are drawn by the caller; clicks are routed through Ui. */
public final class ListView {
    public interface Row { void draw(DrawContext c, int index, int x, int y, int w, int h, boolean selected, boolean hover); }
    public int scroll = 0, rowH;
    public ListView(int rowH) { this.rowH = rowH; }

    public int visible(int h) { return Math.max(1, h / rowH); }

    public void render(Ui ui, DrawContext c, int x, int y, int w, int h, int count, int selected, Row row, java.util.function.IntConsumer onClick) {
        int vis = visible(h);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, count - vis)));
        for (int i = scroll; i < Math.min(count, scroll + vis); i++) {
            int ry = y + (i - scroll) * rowH;
            boolean sel = i == selected, hov = ui.over(x, ry, w - 6, rowH - 2);
            float t = ui.hover(x * 31 + ry * 977 + i, hov);
            int bg = sel ? Theme.ACCENT_DK : Gfx.lerp(Theme.CARD, Theme.CARD2, t);
            Gfx.rrB(c, x, ry, w - 6, rowH - 2, 5, bg, sel ? Theme.ACCENT : Theme.BORDER);
            row.draw(c, i, x, ry, w - 6, rowH - 2, sel, hov);
            int idx = i;
            ui.hit(x, ry, w - 6, rowH - 2, () -> onClick.accept(idx));
        }
        if (count > vis) {  // slim scrollbar
            int bh = Math.max(14, h * vis / count), by = y + (h - bh) * scroll / Math.max(1, count - vis);
            Gfx.rr(c, x + w - 4, y, 3, h, 1, Theme.CARD);
            Gfx.rr(c, x + w - 4, by, 3, bh, 1, Theme.ACCENT);
        }
    }

    public boolean wheel(double amount, int count, int h) {
        int max = Math.max(0, count - visible(h));
        int n = Math.max(0, Math.min(max, scroll - (int) Math.signum(amount)));
        boolean changed = n != scroll; scroll = n; return changed;
    }
}
