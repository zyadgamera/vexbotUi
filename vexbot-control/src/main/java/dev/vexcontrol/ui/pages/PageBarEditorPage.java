package dev.vexcontrol.ui.pages;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.config.ConfigStore.PageBar;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.QuickActions;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Edit layout for any page: add a coloured strip with a note and your own buttons above it. */
public class PageBarEditorPage extends Page {
    public static final int[] SIZES = {0, 26, 40, 64};
    public static final String[] SIZE_NAMES = {"Off", "Small", "Medium", "Large"};
    public static final int[] COLORS = {0x6E6E6E, 0x8A4DFF, 0xFF4D6A, 0x4D8AFF, 0x35C46B, 0xFF9A3D, 0xE05CC8, 0xF0E050};
    private final String tab; private final Runnable done;
    private final ListView presets = new ListView(22), mine = new ListView(22);

    public PageBarEditorPage(String tab, Runnable done) { this.tab = tab; this.done = done; }
    private PageBar bar() { return ConfigStore.data.pageBars.computeIfAbsent(tab, k -> new PageBar()); }

    @Override public int minHeight() { return 340; }
    @Override protected void init() {
        field(x + 10, y + 78, w - 20, 18, "Text shown in the strip (a note, a reminder...)", bar().note, v -> bar().note = v);
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font(); PageBar b = bar();
        title(c, "Edit layout: " + tab, "Add a strip on top of this page with a note and your own buttons");
        ui.button(c, f, "Done", null, x + w - 70, y, 70, 20, 1, () -> { ConfigStore.save(); done.run(); });
        Gfx.card(c, f, x, y + 28, w, 44, "Strip", null);
        int bx = x + 70;
        for (int i = 0; i < 4; i++) { int k = i; ui.button(c, f, SIZE_NAMES[i], null, bx + i * 64, y + 44, 60, 18, b.size == i ? 2 : 0, () -> { b.size = k; ConfigStore.save(); }); }
        for (int i = 0; i < COLORS.length; i++) { int col = COLORS[i], sx = bx + 4 * 64 + 14 + i * 22; Gfx.rrB(c, sx, y + 45, 18, 16, 4, 0xFF000000 | col, b.color == col ? 0xFFFFFFFF : Theme.BORDER); ui.hit(sx, y + 45, 18, 16, () -> { b.color = col; ConfigStore.save(); }); }
        Gfx.text(c, f, "Size", x + 10, y + 49, Theme.MUTED);
        Gfx.text(c, f, "Text", x + 10, y + 66, Theme.MUTED);
        int top = y + 104, half = w / 2 - 4, lh = h - 104;
        Gfx.card(c, f, x, top, half, lh, "Add a one-click button", null);
        String[][] ps = QuickActions.PRESETS;
        presets.render(ui, c, x + 6, top + 22, half - 12, lh - 28, ps.length, -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            cc.drawItem(Icons.item(ps[i][1]), rx + 4, ry + (rh - 16) / 2);
            Gfx.fit(cc, f, ps[i][0], rx + 26, ry + (rh - 8) / 2, rw - 80, Theme.TEXT);
            ui.button(cc, f, "Add", null, rx + rw - 46, ry + 1, 42, rh - 2, 1, () -> { b.buttons.add(QuickActions.op(ps[i][0], ps[i][1], "tools:Any command", "command", ps[i][2])); ConfigStore.save(); if (b.size == 0) b.size = 2; });
        }, i -> {});
        Gfx.card(c, f, x + half + 8, top, w - half - 8, lh, "Buttons on this strip (" + b.buttons.size() + ")", null);
        if (b.buttons.isEmpty()) Gfx.fit(c, f, "None yet. Add some from the left.", x + half + 18, top + 28, w - half - 28, Theme.MUTED);
        mine.render(ui, c, x + half + 14, top + 22, w - half - 20, lh - 28, b.buttons.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            var q = b.buttons.get(i);
            cc.drawItem(QuickActions.icon(q), rx + 4, ry + (rh - 16) / 2);
            Gfx.fit(cc, f, q.label, rx + 26, ry + (rh - 8) / 2, rw - 80, Theme.TEXT);
            ui.button(cc, f, "Remove", null, rx + rw - 54, ry + 1, 50, rh - 2, 0, () -> { b.buttons.remove(i); ConfigStore.save(); });
        }, i -> {});
    }
    @Override public boolean scrolled(double a) { return ui.mx < x + w / 2 ? presets.wheel(a, QuickActions.PRESETS.length, h - 130) : mine.wheel(a, bar().buttons.size(), h - 130); }
}
