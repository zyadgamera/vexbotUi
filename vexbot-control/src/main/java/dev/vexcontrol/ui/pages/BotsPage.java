package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Heads;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Bots: live list with multi-select; only shows data VexBot actually reports (names, online state). */
public class BotsPage extends Page {
    private final ListView list = new ListView(26);
    private final OpsPage ops = new OpsPage("bots", "Bots", "Spawn, remove and manage bots");
    private boolean cmds;

    @Override protected void init() { if (cmds) { ops.layout(host, ui, x, y + 26, w, h - 26); ops.initPage(); } else VexState.refreshIfStale(); }

    @Override protected void draw(DrawContext c, int mx, int my) {
        var f = host.font();
        title(c, "Bots", "Select bots, then act on them");
        ui.button(c, f, cmds ? "Bot List" : "All Bot Commands", Icons.item(cmds ? "armor_stand" : "command_block"), x + w - 140, y, 134, 20, 0, () -> { cmds = !cmds; host.rebuild(); });
        if (cmds) { ops.renderPage(c, mx, my); return; }
        int top = y + 28, bw = w * 62 / 100, rw = w - bw - 6;
        Gfx.card(c, f, x, top, bw, h - 28, "Active bots (" + VexState.bots.size() + ")", "Selected: " + BotSelection.current().size());
        ui.button(c, f, "Refresh", Icons.item("clock"), x + bw - 70, top + 6, 64, 16, 0, VexState::refresh);
        list.rowH = 26;
        list.render(ui, c, x + 8, top + 32, bw - 16, h - 28 - 38, VexState.bots.size(), -1, (cc, i, rx, ry, rww, rh, s, hv) -> {
            String b = VexState.bots.get(i);
            boolean on = BotSelection.has(b);
            Gfx.rrB(cc, rx + 2, ry + 5, 14, 14, 3, on ? Theme.ACCENT : Theme.INPUT, Theme.BORDER);
            if (on) Gfx.center(cc, f, "x", rx + 9, ry + 8, 0xFFFFFFFF, false);
            Heads.draw(cc, f, b, rx + 22, ry + 2, 20);
            Gfx.textS(cc, f, b, rx + 48, ry + 3, Theme.TEXT);
            Gfx.text(cc, f, "Online - team/health/action not reported by VexBot", rx + 48, ry + 13, Theme.MUTED);
        }, i -> BotSelection.toggle(VexState.bots.get(i)));
        if (VexState.bots.isEmpty()) Gfx.fit(c, f, "No bots active. Use Spawn.", x + 16, top + 40, bw - 30, Theme.MUTED);
        int rx = x + bw + 6, by = top;
        Gfx.card(c, f, rx, top, rw, h - 28, "Actions", null);
        by += 28; int bh = 20, bx = rx + 8, bwid = rw - 16;
        ui.button(c, f, "Spawn bot", Icons.item("zombie_spawn_egg"), bx, by, bwid, bh, 1, () -> { VexLink.runUi("vexbot spawn"); VexState.refresh(); }); by += bh + 3;
        ui.button(c, f, "Remove selected", Icons.item("barrier"), bx, by, bwid, bh, 0, () -> { for (String b : BotSelection.current()) VexLink.runUi("vexbot kill " + b); BotSelection.none(); VexState.refresh(); }); by += bh + 3;
        ui.button(c, f, "Remove all", Icons.item("tnt"), bx, by, bwid, bh, 0, () -> { VexLink.runUi("vexbot kill"); BotSelection.none(); VexState.refresh(); }); by += bh + 8;
        ui.button(c, f, "Select all", null, bx, by, bwid / 2 - 2, 16, 0, BotSelection::all);
        ui.button(c, f, "Select none", null, bx + bwid / 2 + 2, by, bwid / 2 - 2, 16, 0, BotSelection::none); by += 22;
        ui.button(c, f, "Teams...", Icons.item("white_banner"), bx, by, bwid, bh, 0, () -> host.openTab("Teams")); by += bh + 3;
        ui.button(c, f, "Kits...", Icons.item("chest"), bx, by, bwid, bh, 0, () -> host.openTab("Equipment")); by += bh + 3;
        ui.button(c, f, "Behaviour...", Icons.item("redstone"), bx, by, bwid, bh, 0, () -> host.openTab("Behaviour"));
    }

    @Override public boolean scrolled(double a) { return cmds ? ops.scrolled(a) : list.wheel(a, VexState.bots.size(), 100); }
}
