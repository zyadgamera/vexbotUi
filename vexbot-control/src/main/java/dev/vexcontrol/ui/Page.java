package dev.vexcontrol.ui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A dedicated page. Instances are cached per tab so state survives screen rebuilds. */
public abstract class Page {
    protected ControlScreen host;
    protected Ui ui;
    protected int x, y, w, h;
    private final List<int[]> fieldRects = new ArrayList<>();

    public final void layout(ControlScreen host, Ui ui, int x, int y, int w, int h) { this.host = host; this.ui = ui; this.x = x; this.y = y; this.w = w; this.h = h; }
    public final void initPage() { fieldRects.clear(); init(); }
    protected abstract void init();
    protected abstract void draw(DrawContext c, int mx, int my);
    public final void renderPage(DrawContext c, int mx, int my) {
        draw(c, mx, my);
        for (int[] r : fieldRects) Gfx.rrB(c, r[0], r[1], r[2], r[3], 5, Theme.INPUT, Theme.BORDER);
    }
    public boolean scrolled(double amount) { return false; }
    /** Content height the page needs; shorter windows scroll the whole page instead of squeezing it. */
    public int minHeight() { return 330; }
    public boolean keyPressed(int key) { return false; }

    /** Borderless vanilla text field drawn inside a rounded box. */
    protected TextFieldWidget field(int fx, int fy, int fw, int fh, String placeholder, String initial, Consumer<String> onChange) {
        fieldRects.add(new int[]{fx, fy, fw, fh});
        TextFieldWidget f = new TextFieldWidget(host.font(), fx + 5, fy + (fh - 8) / 2, fw - 10, 10, Text.literal(placeholder));
        f.setDrawsBackground(false);
        f.setMaxLength(2000);
        f.setPlaceholder(Text.literal(placeholder));
        f.setText(initial == null ? "" : initial);
        if (onChange != null) f.setChangedListener(onChange);
        host.add(f);
        return f;
    }

    protected void title(DrawContext c, String t, String sub) {
        Gfx.rr(c, x, y, 3, 22, 1, Theme.ACCENT);
        int tw = Math.max(90, w * 56 / 100 - 12);
        Gfx.textS(c, host.font(), host.font().trimToWidth(t, tw), x + 9, y + 2, Theme.TEXT);
        Gfx.fit(c, host.font(), sub, x + 9, y + 13, tw, Theme.MUTED);
    }
}
