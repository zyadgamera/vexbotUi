package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Heads;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.keys.Binding;
import dev.vexcontrol.keys.KeybindManager;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Catalog;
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
    @Override protected void init() {}

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        int gap = 6, r1 = Math.max(80, h * 27 / 100), r2 = Math.max(100, h * 40 / 100), r3 = h - r1 - r2 - gap * 2;
        int y2 = y + r1 + gap, y3 = y2 + r2 + gap;
        // ---- row 1
        int ow = (w - gap * 2) * 42 / 100, qw = (w - gap * 2) * 29 / 100, tw = w - ow - qw - gap * 2;
        Gfx.card(c, f, x, y, ow, r1, "Overview", null);
        Gfx.rr(c, x + 12, y + 28, 44, 44, 8, Theme.ACCENT);
        Gfx.center(c, f, "V", x + 34, y + 46, 0xFFFFFFFF, true);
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
        int qx = x + ow + gap;
        Gfx.card(c, f, qx, y, qw, r1, "Quick Actions", null);
        int bh = Math.max(16, Math.min(22, (r1 - 34) / 4)), by = y + 26;
        ui.button(c, f, "Spawn Bots", Icons.item("zombie_spawn_egg"), qx + 8, by, qw - 16, bh, 1, () -> VexLink.runRaw("vexbot spawn")); by += bh + 2;
        ui.button(c, f, "Remove All Bots", Icons.item("barrier"), qx + 8, by, qw - 16, bh, 0, () -> VexLink.runRaw("vexbot kill")); by += bh + 2;
        ui.button(c, f, "Open Teams", Icons.item("white_banner"), qx + 8, by, qw - 16, bh, 0, () -> host.openTab("Teams")); by += bh + 2;
        ui.button(c, f, "Open Settings", Icons.item("repeater"), qx + 8, by, qw - 16, bh, 0, () -> host.openTab("Settings"));
        int tx = qx + qw + gap;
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
        // ---- row 2
        int bw = (w - gap) * 55 / 100, kw = w - bw - gap;
        Gfx.card(c, f, x, y2, bw, r2, "Bot List", "Manage your bots");
        ui.button(c, f, "Refresh", Icons.item("clock"), x + bw - 82, y2 + 7, 74, 16, 0, VexState::refresh);
        bots.rowH = 28;
        bots.render(ui, c, x + 8, y2 + 34, bw - 16, r2 - 40, VexState.bots.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            String b = VexState.bots.get(i);
            Heads.draw(cc, f, b, rx + 5, ry + 3, 20);
            Gfx.textS(cc, f, b, rx + 31, ry + 3, Theme.TEXT);
            Gfx.dot(cc, rx + 31, ry + 15, 6, Theme.OK); Gfx.text(cc, f, "Online", rx + 40, ry + 13, Theme.OK);
            ui.button(cc, f, "Remove", null, rx + rw - 62, ry + 4, 58, rh - 8, 0, () -> { VexLink.runRaw("vexbot kill " + b); VexState.refresh(); });
            ui.button(cc, f, "Configure", null, rx + rw - 128, ry + 4, 62, rh - 8, 0, () -> host.openTab("Behaviour"));
        }, i -> {});
        if (VexState.bots.isEmpty()) Gfx.fit(c, f, "No bots active. Press Spawn Bots or open Bots.", x + 16, y2 + 44, bw - 30, Theme.MUTED);
        int kx = x + bw + gap;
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
        // ---- row 3
        int w3 = (w - gap * 2) / 3;
        Gfx.card(c, f, x, y3, w3, r3, "SMP & Profiles", "Fight members of popular SMPs");
        c.drawItem(Icons.item("grass_block"), x + 12, y3 + 34);
        Gfx.fit(c, f, "Arena + rosters", x + 34, y3 + 38, w3 - 44, Theme.TEXT);
        ui.button(c, f, "Open SMP Arena", Icons.item("diamond_sword"), x + 8, y3 + r3 - 26, w3 - 16, 20, 1, () -> host.openTab("SMP"));
        int x3 = x + w3 + gap;
        Gfx.card(c, f, x3, y3, w3, r3, "Settings & Extensions", "Configure everything");
        ui.button(c, f, "General Settings", Icons.item("repeater"), x3 + 8, y3 + 32, w3 - 16, 18, 0, () -> host.openTab("Settings"));
        ui.button(c, f, "Extensions", Icons.item("piston"), x3 + 8, y3 + 54, w3 - 16, 18, 0, () -> host.openTab("Extensions"));
        ui.button(c, f, "Kit Editor", Icons.item("chest"), x3 + 8, y3 + 76, w3 - 16, 18, 0, () -> host.openTab("Equipment"));
        int x4 = x3 + w3 + gap;
        Gfx.card(c, f, x4, y3, w - (x4 - x), r3, "Recent Activity", "Commands sent by this mod");
        int ay = y3 + 34;
        for (String s : VexLink.RECENT) { if (ay + 10 > y3 + r3) break; Gfx.dot(c, x4 + 12, ay + 2, 5, Theme.ACCENT); Gfx.fit(c, f, "/" + s, x4 + 22, ay, w - (x4 - x) - 30, Theme.MUTED); ay += 11; }
        if (VexLink.RECENT.isEmpty()) Gfx.fit(c, f, "Nothing yet.", x4 + 12, ay, 100, Theme.MUTED);
    }

    @Override public boolean scrolled(double a) { return bots.wheel(a, VexState.bots.size(), 100); }
}
