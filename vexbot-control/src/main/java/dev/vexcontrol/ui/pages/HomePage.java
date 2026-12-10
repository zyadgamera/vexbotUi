package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Heads;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.keys.Binding;
import dev.vexcontrol.keys.KeybindManager;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Activity;
import dev.vexcontrol.vex.QuickActions;
import dev.vexcontrol.vex.Operation;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Dashboard like the concept art: overview, quick actions, teams, bots, keybinds, SMP, settings, activity. */
public class HomePage extends Page {
    private final ListView bots = new ListView(28);
    private int mode;                       // 0 dashboard, 1 quick-action editor, 2 activity, 3 customize Home
    private final ListView presetLv = new ListView(22);
    private static final String[] PANELS = {"Overview", "Quick Actions", "Active Teams", "Bot List", "Keybinds", "Settings", "Notes", "Activity"};
    private QuickEditorPage qe;
    private ActivityPage ap;
    private final ListView qaList = new ListView(22);
    private int qx0, qy0, qw0, qh0;
    private void openMode(int m) {
        if (m == 1) qe = new QuickEditorPage(() -> { mode = 0; host.rebuild(); });
        if (m == 2) ap = new ActivityPage(() -> { mode = 0; host.rebuild(); });
        mode = m; host.rebuild();
    }
    @Override protected void init() {
        if (mode == 1 && qe != null) { qe.layout(host, ui, x, y, w, h); qe.initPage(); }
        if (mode == 2 && ap != null) { ap.layout(host, ui, x, y, w, h); ap.initPage(); }
        if (mode == 3) field(x + 10, y + h - 40, w / 2 - 20, 18, "A note shown on Home", ConfigStore.data.homeNote, v -> ConfigStore.data.homeNote = v);
    }
    @Override public int minHeight() { return 470; }

    private void drawCustomize(DrawContext c, TextRenderer f) {
        title(c, "Customize Home", "Show or hide panels, resize rows, write a note, add one-click buttons");
        ui.button(c, f, "Done", null, x + w - 70, y, 70, 20, 1, () -> { ConfigStore.save(); mode = 0; host.rebuild(); });
        int half = w / 2 - 4, top = y + 30;
        Gfx.card(c, f, x, top, half, h - 30, "Panels", null);
        int bw = (half - 24) / 2;
        for (int i = 0; i < PANELS.length; i++) {
            String n = PANELS[i];
            ui.button(c, f, (hid(n) ? "Show " : "Hide ") + n, null, x + 8 + (i % 2) * (bw + 8), top + 24 + (i / 2) * 22, bw, 18, hid(n) ? 0 : 2, () -> { if (!ConfigStore.data.homeHide.remove(n)) ConfigStore.data.homeHide.add(n); ConfigStore.save(); });
        }
        int ry = top + 24 + 4 * 22 + 8;
        Gfx.text(c, f, "Row heights (top / middle / bottom)", x + 10, ry, Theme.MUTED);
        String[] rn = {"Top", "Middle", "Bottom"};
        for (int i = 0; i < 3; i++) {
            int ri = i, yy = ry + 12 + i * 22;
            if (ConfigStore.data.homeRows == null || ConfigStore.data.homeRows.length < 3) ConfigStore.data.homeRows = new int[]{30, 40, 30};
            Gfx.text(c, f, rn[i], x + 12, yy + 5, Theme.TEXT);
            ui.button(c, f, "-", null, x + 80, yy, 20, 18, 0, () -> { ConfigStore.data.homeRows[ri] = Math.max(10, ConfigStore.data.homeRows[ri] - 5); ConfigStore.save(); });
            Gfx.center(c, f, String.valueOf(ConfigStore.data.homeRows[i]), x + 118, yy + 5, Theme.ACCENT_HI, false);
            ui.button(c, f, "+", null, x + 136, yy, 20, 18, 0, () -> { ConfigStore.data.homeRows[ri] = Math.min(70, ConfigStore.data.homeRows[ri] + 5); ConfigStore.save(); });
        }
        ui.button(c, f, "Reset layout", null, x + 170, ry + 12, 90, 18, 0, () -> { ConfigStore.data.homeRows = new int[]{30, 40, 30}; ConfigStore.data.homeHide.clear(); ConfigStore.save(); });
        Gfx.text(c, f, "Note (shown in the Notes panel)", x + 10, y + h - 54, Theme.MUTED);
        int px = x + half + 8, pw = w - half - 8;
        Gfx.card(c, f, px, top, pw, h - 30, "One-click buttons (click to add to Quick Actions)", null);
        String[][] ps = QuickActions.PRESETS;
        presetLv.render(ui, c, px + 6, top + 24, pw - 12, h - 30 - 30, ps.length, -1, (cc, i, rx, ry2, rw, rh, s2, hv) -> {
            cc.drawItem(Icons.item(ps[i][1]), rx + 4, ry2 + (rh - 16) / 2);
            Gfx.fit(cc, f, ps[i][0], rx + 26, ry2 + (rh - 8) / 2, rw - 80, Theme.TEXT);
            ui.button(cc, f, "Add", null, rx + rw - 48, ry2 + 1, 44, rh - 2, 1, () -> { QuickActions.addPreset(ps[i]); Toasts.push("Added " + ps[i][0], Toasts.OK); });
        }, i -> {});
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        if (mode == 1 && qe != null) { qe.renderPage(c, mx, my); return; }
        if (mode == 2 && ap != null) { ap.renderPage(c, mx, my); return; }
        if (mode == 3) { drawCustomize(c, f); return; }
        int gap = ConfigStore.data.panelGap > 0 ? Math.max(3, ConfigStore.data.panelGap - 2) : 6;
        boolean[] v1 = {!hid("Overview"), !hid("Quick Actions"), !hid("Active Teams")}, v2 = {!hid("Bot List"), !hid("Keybinds")}, v3 = {!hid("Notes"), !hid("Settings"), !hid("Activity")};
        boolean[] rv = {any(v1), any(v2), any(v3)};
        int[] hr = ConfigStore.data.homeRows == null || ConfigStore.data.homeRows.length < 3 ? new int[]{30, 40, 30} : ConfigStore.data.homeRows;
        int[] mn = {150, 160, 130}, wt = {hr[0], hr[1], hr[2]}, rowH = new int[3];
        int nv = 0, sw = 0; for (int i = 0; i < 3; i++) if (rv[i]) { nv++; sw += wt[i]; }
        if (nv == 0) { Gfx.fit(c, f, "All Home panels are hidden. Turn some on in Settings > Advanced.", x + 10, y + 10, w - 20, Theme.MUTED); return; }
        int avail = h - gap * (nv - 1);
        for (int i = 0; i < 3; i++) if (rv[i]) rowH[i] = Math.max(mn[i], avail * wt[i] / sw);
        int r1 = rowH[0], r2 = rowH[1], r3 = rowH[2];
        int y2 = y + r1 + (r1 > 0 ? gap : 0), y3 = y2 + r2 + (r2 > 0 ? gap : 0);
        // ---- row 1
        int[] w1 = split(w, gap, new int[]{42, 29, 29}, v1);
        int ow = w1[0], qw = w1[1], tw = w1[2];
        qx0 = 0; qy0 = 0; qw0 = 0; qh0 = 0;
        if (ow > 0) {
        Gfx.card(c, f, x, y, ow, r1, "Overview", null);
        Logo.draw(c, x + 10, y + 26, 48);
        Gfx.textS(c, f, "VexBot Control", x + 64, y + 30, Theme.TEXT);
        Gfx.fit(c, f, "Manage, customize and control your VexBot bots with ease!", x + 64, y + 43, ow - 72, Theme.MUTED);
        boolean ok = VexLink.compatible();
        int sy = y + r1 - 24;
        Gfx.dot(c, x + 14, sy + 4, 8, ok ? Theme.OK : Theme.WARN);
        Gfx.fit(c, f, ok ? "Connected" : VexLink.installedLocally() ? "Untested" : "Server-side", x + 28, sy, ow / 3 - 20, ok ? Theme.OK : Theme.WARN);
        c.drawItem(Icons.item("armor_stand"), x + ow / 3, sy - 4);
        Gfx.fit(c, f, "Active bots: " + VexState.bots.size(), x + ow / 3 + 20, sy, ow / 3 - 20, Theme.TEXT);
        c.drawItem(Icons.item("white_banner"), x + ow * 2 / 3, sy - 4);
        Gfx.fit(c, f, "Teams: " + VexState.teams.size(), x + ow * 2 / 3 + 20, sy, ow / 3 - 24, Theme.TEXT);
        }
        int qx = x + ow + (ow > 0 ? gap : 0);
        if (qw > 0) {
        Gfx.card(c, f, qx, y, qw, r1, "Quick Actions", null);
        ui.button(c, f, "Edit", Icons.item("writable_book"), qx + qw - 58, y + 6, 50, 14, 0, () -> openMode(1));
        ui.button(c, f, "Home", Icons.item("compass"), qx + qw - 112, y + 6, 50, 14, 0, () -> openMode(3));
        List<ConfigStore.QA> qas = QuickActions.list();
        qx0 = qx; qy0 = y; qw0 = qw; qh0 = r1;
        int cols = qw - 16 >= 230 ? 2 : 1, nrows = (qas.size() + cols - 1) / cols, tw0 = (qw - 16 - (cols - 1) * 4 - 8) / cols;
        qaList.rowH = 26;
        qaList.render(ui, c, qx + 8, y + 26, qw - 16, r1 - 32, nrows, -1, (cc, i, rx, ry, rw, rh, sl, hv) -> {
            for (int k = 0; k < cols; k++) {
                int qi = i * cols + k; if (qi >= qas.size()) break;
                ConfigStore.QA q = qas.get(qi);
                ui.button(cc, f, q.label.isBlank() ? "(no label)" : q.label, QuickActions.icon(q), rx + 2 + k * (tw0 + 4), ry + 1, tw0, rh - 2, 0, () -> QuickActions.run(q, host));
            }
        }, i -> {});
        if (qas.isEmpty()) Gfx.fit(c, f, "No actions. Press Edit to add some.", qx + 12, y + 32, qw - 20, Theme.MUTED);
        }
        int tx = qx + qw + (qw > 0 ? gap : 0);
        if (tw > 0) {
        Gfx.card(c, f, tx, y, tw, r1, "Active Teams", null);
        ui.button(c, f, "View All", null, tx + tw - 64, y + 6, 56, 14, 0, () -> host.openTab("Teams"));
        int ty = y + 28;
        if (VexState.teams.isEmpty()) Gfx.fit(c, f, "No teams yet. Create one in Teams.", tx + 12, ty + 4, tw - 20, Theme.MUTED);
        for (Map.Entry<String, String> e : VexState.teams.entrySet()) {
            if (ty + 22 > y + r1) break;
            c.drawItem(Icons.item("white_banner"), tx + 10, ty);
            Gfx.textS(c, f, e.getKey(), tx + 32, ty, Theme.TEXT);
            Gfx.fit(c, f, e.getValue(), tx + 32, ty + 10, tw - 40, Theme.MUTED);
            ty += 22;
        }
        }
        // ---- row 2
        int[] w2 = split(w, gap, new int[]{55, 45}, v2);
        int bw = w2[0], kw = w2[1];
        if (bw > 0) {
        Gfx.card(c, f, x, y2, bw, r2, "Bot List", "Manage your bots");
        ui.button(c, f, "Refresh", Icons.item("clock"), x + bw - 82, y2 + 7, 74, 16, 0, VexState::refresh);
        bots.rowH = 28;
        bots.render(ui, c, x + 8, y2 + 34, bw - 16, r2 - 40, VexState.bots.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            String b = VexState.bots.get(i);
            Heads.draw(cc, f, b, rx + 5, ry + 3, 20);
            Gfx.textS(cc, f, b, rx + 31, ry + 3, Theme.TEXT);
            Gfx.dot(cc, rx + 31, ry + 15, 6, Theme.OK); Gfx.text(cc, f, "Online", rx + 40, ry + 13, Theme.OK);
            ui.button(cc, f, "Remove", null, rx + rw - 62, ry + 4, 58, rh - 8, 0, () -> { VexLink.runUi("vexbot kill " + b); VexState.refresh(); });
            ui.button(cc, f, "Configure", null, rx + rw - 128, ry + 4, 62, rh - 8, 0, () -> host.openTab("Behaviour"));
        }, i -> {});
        if (VexState.bots.isEmpty()) Gfx.fit(c, f, "No bots active. Press Spawn Bots or open Bots.", x + 16, y2 + 44, bw - 30, Theme.MUTED);
        }
        int kx = x + bw + (bw > 0 ? gap : 0);
        if (kw > 0) {
        Gfx.card(c, f, kx, y2, kw, r2, "Keybinds", "Profile: " + ConfigStore.data.activeProfile);
        ui.button(c, f, "Edit", Icons.item("lever"), kx + kw - 58, y2 + 7, 50, 16, 0, () -> host.openTab("Keybinds"));
        List<Binding> bl = ConfigStore.bindings();
        int ky = y2 + 36;
        if (bl.isEmpty()) Gfx.fit(c, f, "No keybinds yet. Use Bind key on any action.", kx + 12, ky, kw - 20, Theme.MUTED);
        for (int i = 0; i < bl.size() && ky + 16 < y2 + r2; i++) {
            Binding b = bl.get(i);
            Operation op = Catalog.byId(b.actionId).orElse(null);
            if (op == null) continue;
            c.drawItem(Icons.forOp(op), kx + 8, ky - 2);
            Gfx.fit(c, f, op.label() + KeybindManager.describeTarget(b), kx + 28, ky + 2, kw - 130, Theme.TEXT);
            Gfx.rrB(c, kx + kw - 96, ky - 1, 24, 14, 4, Theme.INPUT, Theme.BORDER);
            Gfx.center(c, f, b.key < 0 ? "-" : Mc.keyName(b.key), kx + kw - 84, ky + 2, Theme.TEXT, false);
            Gfx.text(c, f, b.mode.name().substring(0, 1) + b.mode.name().substring(1).toLowerCase(), kx + kw - 68, ky + 2, Theme.MUTED);
            Gfx.dot(c, kx + kw - 22, ky + 2, 6, !b.enabled ? Theme.MUTED : KeybindManager.hasConflict(b) ? Theme.BAD : Theme.OK);
            ky += 18;
        }
        }
        // ---- row 3
        int[] w33 = split(w, gap, new int[]{1, 1, 1}, v3);
        int w3 = w33[0];
        int ws = w33[1];
        if (w3 > 0) {
            Gfx.card(c, f, x, y3, w3, r3, "Notes", null);
            ui.button(c, f, "Edit", null, x + w3 - 50, y3 + 7, 42, 14, 0, () -> openMode(3));
            String note = ConfigStore.data.homeNote == null ? "" : ConfigStore.data.homeNote;
            int ny = y3 + 28;
            if (note.isBlank()) Gfx.fit(c, f, "Your own notes. Press Edit to write something.", x + 10, ny, w3 - 20, Theme.MUTED);
            else for (String l : Gfx.wrap(f, note, w3 - 20)) { if (ny + 10 > y3 + r3) break; Gfx.text(c, f, l, x + 10, ny, Theme.TEXT); ny += 11; }
        }
        int x3 = x + w3 + (w3 > 0 ? gap : 0);
        if (ws > 0) {
        Gfx.card(c, f, x3, y3, ws, r3, "Settings & Extensions", "Configure everything");
        ui.button(c, f, "General Settings", Icons.item("repeater"), x3 + 8, y3 + 32, ws - 16, 18, 0, () -> host.openTab("Settings"));
        ui.button(c, f, "Extensions", Icons.item("piston"), x3 + 8, y3 + 54, ws - 16, 18, 0, () -> host.openTab("Extensions"));
        ui.button(c, f, "Kit Editor", Icons.item("chest"), x3 + 8, y3 + 76, ws - 16, 18, 0, () -> host.openTab("Equipment"));
        }
        int wa = w33[2];
        int x4 = x3 + ws + (ws > 0 ? gap : 0);
        if (wa > 0) {
        Gfx.card(c, f, x4, y3, wa, r3, "Recent Activity", "Commands, bots, teams, errors");
        ui.button(c, f, "More", null, x4 + wa - 50, y3 + 7, 42, 14, 0, () -> openMode(2));
        int ay = y3 + 34;
        for (Activity.Entry e : Activity.view("all", "")) { if (ay + 10 > y3 + r3) break; Gfx.dot(c, x4 + 12, ay + 2, 5, e.kind().equals("error") ? Theme.BAD : e.kind().equals("warn") ? Theme.WARN : Theme.ACCENT); Gfx.fit(c, f, e.text(), x4 + 22, ay, wa - 30, Theme.MUTED); ay += 11; }
        if (Activity.size() == 0) Gfx.fit(c, f, "Nothing yet.", x4 + 12, ay, 100, Theme.MUTED);
        }
    }

    private static boolean hid(String n) { return ConfigStore.data.homeHide.contains(n); }
    private static boolean any(boolean[] v) { for (boolean b : v) if (b) return true; return false; }
    private static int[] split(int total, int gap, int[] wt, boolean[] vis) {
        int n = 0, sw = 0; for (int i = 0; i < wt.length; i++) if (vis[i]) { n++; sw += wt[i]; }
        int[] out = new int[wt.length];
        if (n == 0) return out;
        int avail = total - gap * (n - 1), used = 0, last = -1;
        for (int i = 0; i < wt.length; i++) if (vis[i]) { out[i] = avail * wt[i] / sw; used += out[i]; last = i; }
        out[last] += avail - used;
        return out;
    }

    @Override public boolean scrolled(double a) {
        if (mode == 1 && qe != null) return qe.scrolled(a);
        if (mode == 2 && ap != null) return ap.scrolled(a);
        if (mode == 3) return presetLv.wheel(a, QuickActions.PRESETS.length, h - 60);
        if (ui.mx >= qx0 && ui.mx < qx0 + qw0 && ui.my >= qy0 && ui.my < qy0 + qh0) return qaList.wheel(a, (QuickActions.list().size() + 1) / 2, qh0 - 32);
        return bots.wheel(a, VexState.bots.size(), 100);
    }
}
