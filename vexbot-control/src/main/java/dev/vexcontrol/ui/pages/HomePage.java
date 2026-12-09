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
    private int mode;                       // 0 dashboard, 1 quick-action editor, 2 activity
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
    }
    @Override public int minHeight() { return 360; }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        if (mode == 1 && qe != null) { qe.renderPage(c, mx, my); return; }
        if (mode == 2 && ap != null) { ap.renderPage(c, mx, my); return; }
        int gap = 6;
        boolean[] v1 = {!hid("Overview"), !hid("Quick Actions"), !hid("Active Teams")}, v2 = {!hid("Bot List"), !hid("Keybinds")}, v3 = {!hid("SMP"), !hid("Settings"), !hid("Activity")};
        boolean[] rv = {any(v1), any(v2), any(v3)};
        int[] mn = {112, 120, 104}, wt = {27, 40, 33}, rowH = new int[3];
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
        List<ConfigStore.QA> qas = QuickActions.list();
        qx0 = qx; qy0 = y; qw0 = qw; qh0 = r1;
        qaList.rowH = 22;
        qaList.render(ui, c, qx + 8, y + 26, qw - 16, r1 - 32, qas.size(), -1, (cc, i, rx, ry, rw, rh, sl, hv) -> {
            ConfigStore.QA q = qas.get(i);
            cc.drawItem(QuickActions.icon(q), rx + 4, ry + (rh - 16) / 2);
            Gfx.fit(cc, f, q.label.isBlank() ? "(no label)" : q.label, rx + 26, ry + (rh - 8) / 2, rw - 30, hv ? 0xFFFFFFFF : Theme.TEXT);
        }, i -> QuickActions.run(qas.get(i), host));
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
        if (w3 > 0) {
        Gfx.card(c, f, x, y3, w3, r3, "SMP & Profiles", "Fight members of popular SMPs");
        c.drawItem(Icons.item("grass_block"), x + 12, y3 + 34);
        Gfx.fit(c, f, "Arena + rosters", x + 34, y3 + 38, w3 - 44, Theme.TEXT);
        ui.button(c, f, "Open SMP Arena", Icons.item("diamond_sword"), x + 8, y3 + r3 - 26, w3 - 16, 20, 1, () -> host.openTab("SMP"));
        }
        int ws = w33[1];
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
        if (ui.mx >= qx0 && ui.mx < qx0 + qw0 && ui.my >= qy0 && ui.my < qy0 + qh0) return qaList.wheel(a, QuickActions.list().size(), qh0 - 32);
        return bots.wheel(a, VexState.bots.size(), 100);
    }
}
