package dev.vexcontrol.ui.pages;

import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Activity;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Searchable, filterable history of what this window did (commands, bot/team/arena/config changes, warnings, errors). */
public class ActivityPage extends Page {
    private final Runnable onDone;
    private final ListView lv = new ListView(14);
    private String filter = "all", query = "";
    private int selected = -1;
    private List<Activity.Entry> rows = List.of();
    public ActivityPage(Runnable onDone) { this.onDone = onDone; }
    @Override public int minHeight() { return 340; }

    @Override protected void init() {
        rows = Activity.view(filter, query);
        field(x + 170, y + 28, Math.max(120, w - 170 - 6), 18, "Search history...", query, v -> { query = v; lv.scroll = 0; selected = -1; host.rebuild(); });
    }

    private static int color(String k) { return switch (k) { case "error" -> Theme.BAD; case "warn" -> Theme.WARN; case "bots" -> Theme.OK; case "teams" -> Theme.INFO; case "arena" -> Theme.ACCENT_HI; case "config" -> 0xFFBBBBBB; default -> Theme.MUTED; }; }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Recent Activity", Activity.size() + " entries kept this session (not saved to disk)");
        ui.button(c, f, "Done", null, x + w - 70, y, 66, 20, 1, onDone);
        ui.button(c, f, "Clear history", null, x + w - 176, y, 100, 20, 0, () -> { Activity.clear(); selected = -1; host.rebuild(); });
        int top = y + 54;
        int fw = Math.max(36, Math.min(54, (w - 6) / Activity.FILTERS.length - 2));
        for (int i = 0; i < Activity.FILTERS.length; i++) {
            String id = Activity.FILTERS[i];
            ui.button(c, f, id, null, x + i * (fw + 2), top - 2, fw, 18, filter.equals(id) ? 2 : 0, () -> { filter = id; lv.scroll = 0; selected = -1; host.rebuild(); });
        }
        top += 22;
        int detail = 44, lh = h - (top - y) - detail - 6;
        lv.rowH = 14;
        lv.render(ui, c, x, top, w, lh, rows.size(), selected, (cc, i, rx, ry, rw, rh, s, hv) -> {
            Activity.Entry e = rows.get(i);
            Gfx.text(cc, f, Activity.time(e), rx + 4, ry + 3, Theme.MUTED);
            Gfx.dot(cc, rx + 54, ry + 4, 5, color(e.kind()));
            Gfx.fit(cc, f, e.text(), rx + 64, ry + 3, rw - 70, Theme.TEXT);
        }, i -> selected = i);
        if (rows.isEmpty()) Gfx.fit(c, f, "Nothing matches.", x + 10, top + 6, w - 20, Theme.MUTED);
        int dy = top + lh + 4;
        Gfx.rrB(c, x, dy, w, detail, 5, Theme.CARD, Theme.BORDER);
        if (selected >= 0 && selected < rows.size()) {
            Activity.Entry e = rows.get(selected);
            Gfx.text(c, f, e.kind() + " at " + Activity.time(e), x + 8, dy + 5, color(e.kind()));
            int ly = dy + 16;
            for (String ln : Gfx.wrap(f, e.text(), w - 16)) { if (ly + 9 > dy + detail) break; Gfx.text(c, f, ln, x + 8, ly, Theme.TEXT); ly += 10; }
        } else Gfx.text(c, f, "Select an entry for details.", x + 8, dy + 8, Theme.MUTED);
    }

    @Override public boolean scrolled(double a) { return lv.wheel(a, rows.size(), Math.max(40, h - 120)); }
}
