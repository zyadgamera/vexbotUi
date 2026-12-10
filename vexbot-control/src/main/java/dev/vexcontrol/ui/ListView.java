package dev.vexcontrol.ui;

import dev.vexcontrol.config.ConfigStore;
import net.minecraft.client.gui.DrawContext;

/** Scrollable list of rounded rows (only visible rows are drawn). Has a draggable scrollbar. */
public final class ListView {
    public interface Row { void draw(DrawContext c, int index, int x, int y, int w, int h, boolean selected, boolean hover); }
    public int scroll = 0, rowH;
    public ListView(int rowH) { this.rowH = rowH; }

    public int visible(int h) { return Math.max(1, h / rowH); }

    public void render(Ui ui, DrawContext c, int x, int y, int w, int h, int count, int selected, Row row, java.util.function.IntConsumer onClick) {
        int vis = visible(h);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, count - vis)));
        int bar = ConfigStore.data.touchMode ? 12 : 8;
        for (int i = scroll; i < Math.min(count, scroll + vis); i++) {
            int ry = y + (i - scroll) * rowH;
            boolean sel = i == selected, hov = ui.over(x, ry, w - bar - 2, rowH - 2);
            float t = ui.hover(x * 31 + ry * 977 + i, hov);
            int bg = sel ? Theme.ACCENT_DK : Gfx.lerp(Theme.CARD, Theme.CARD2, t);
            Gfx.rrB(c, x, ry, w - bar - 2, rowH - 2, 5, bg, sel ? Theme.ACCENT : Theme.BORDER);
            int idx = i;
            ui.hit(x, ry, w - bar - 2, rowH - 2, () -> onClick.accept(idx));
            row.draw(c, i, x, ry, w - bar - 2, rowH - 2, sel, hov);
        }
        if (count > vis) {
            int bh = Math.max(16, h * vis / count), travel = Math.max(1, h - bh), maxScroll = count - vis;
            int by = y + travel * scroll / maxScroll;
            int bx = x + w - bar;
            Gfx.rr(c, bx, y, bar - 2, h, 2, Theme.CARD);
            Gfx.rr(c, bx, by, bar - 2, bh, 2, ui.over(bx, y, bar, h) ? Theme.ACCENT_HI : Theme.ACCENT);
            ui.hit(bx - 2, y, bar + 2, h, () -> ui.startDrag(py -> {
                float f = (py - y - bh / 2f) / travel;
                scroll = Math.max(0, Math.min(maxScroll, Math.round(f * maxScroll)));
            }));
        }
    }

    public boolean wheel(double amount, int count, int h) {
        int max = Math.max(0, count - visible(h));
        int n = Math.max(0, Math.min(max, scroll - (int) Math.signum(amount)));
        boolean changed = n != scroll; scroll = n; return changed;
    }
}
