package dev.vexcontrol.ui.pages;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.keys.Binding;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.*;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/** Pick bots (or a whole team), pick an action, send /vexbot control for each one, or bind it to a key. */
public class ControlPage extends Page {
    private static final String OP_ONE = "bots:Control a bot or player", OP_TEAM = "bots:Control every bot in a team";
    private static boolean teamMode;
    private static final LinkedHashSet<String> selBots = new LinkedHashSet<>();
    private static String selTeam = "", action = "";
    private final ListView who = new ListView(24), what = new ListView(22);
    private int c1, c2, c3;

    @Override public int minHeight() { return 380; }

    @Override protected void init() {
        VexState.refreshIfStale();
        c1 = Math.max(170, w * 30 / 100); c2 = Math.max(200, w * 36 / 100); c3 = w - c1 - c2 - 12;
        int x2 = x + c1 + 6;
        field(x2 + 8, y + 56, c2 - 16, 18, "Action (type it, or click one below)", action, v -> action = v);
    }

    private String suggestPrefix() {
        String b = selBots.isEmpty() ? (VexState.bots.isEmpty() ? "" : VexState.bots.get(0)) : selBots.iterator().next();
        return "vexbot control " + (b.isEmpty() ? "" : b + " ");
    }

    private List<String> targets() {
        if (teamMode) return selTeam.isEmpty() ? List.of() : ControlTeam.members(selTeam);
        return new ArrayList<>(selBots);
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Control", "Make bots (or a whole team) do an action: no typing /vexbot control");
        int top = y + 28, bh = h - 28;
        // ---------------- 1: who
        Gfx.card(c, f, x, top, c1, bh, "1  Who", null);
        int hw = (c1 - 20) / 2;
        ui.button(c, f, "Bots", Icons.item("armor_stand"), x + 8, top + 22, hw, 18, !teamMode ? 2 : 0, () -> { teamMode = false; host.rebuild(); });
        ui.button(c, f, "A team", Icons.item("white_banner"), x + 12 + hw, top + 22, hw, 18, teamMode ? 2 : 0, () -> { teamMode = true; host.rebuild(); });
        List<String> names = teamMode ? new ArrayList<>(VexState.teams.keySet()) : new ArrayList<>(VexState.bots);
        if (names.isEmpty()) Gfx.fit(c, f, teamMode ? "No teams yet. Create one in Teams." : "No bots active. Spawn some in Bots.", x + 12, top + 50, c1 - 20, Theme.MUTED);
        who.render(ui, c, x + 6, top + 44, c1 - 12, bh - 44 - (teamMode ? 56 : 30), names.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            String n = names.get(i); boolean on = teamMode ? n.equals(selTeam) : selBots.contains(n);
            Gfx.rrB(cc, rx + 4, ry + (rh - 12) / 2, 12, 12, 3, on ? Theme.ACCENT : Theme.INPUT, Theme.BORDER);
            if (on) Gfx.center(cc, f, "x", rx + 10, ry + (rh - 8) / 2, 0xFFFFFFFF, false);
            Gfx.fit(cc, f, n, rx + 22, ry + (rh - 8) / 2, rw - 26, on ? Theme.TEXT : Theme.MUTED);
        }, i -> { String n = names.get(i); if (teamMode) selTeam = n; else if (!selBots.remove(n)) selBots.add(n); });
        if (!teamMode) {
            ui.button(c, f, "Select all", null, x + 8, top + bh - 26, hw, 18, 0, () -> { selBots.clear(); selBots.addAll(VexState.bots); });
            ui.button(c, f, "None", null, x + 12 + hw, top + bh - 26, hw, 18, 0, selBots::clear);
        } else {
            List<String> mem = selTeam.isEmpty() ? List.of() : ControlTeam.members(selTeam);
            Gfx.fit(c, f, selTeam.isEmpty() ? "Pick a team." : mem.isEmpty() ? "Members not read yet." : mem.size() + " members: " + String.join(", ", mem), x + 8, top + bh - 50, c1 - 16, Theme.MUTED);
            ui.button(c, f, "Read members from server", Icons.item("compass"), x + 8, top + bh - 26, c1 - 16, 18, 0, () -> { if (!selTeam.isEmpty()) ControlTeam.sync(selTeam, ""); });
        }
        // ---------------- 2: what
        int x2 = x + c1 + 6;
        Gfx.card(c, f, x2, top, c2, bh, "2  What", null);
        Gfx.text(c, f, "Action", x2 + 8, top + 22, Theme.MUTED);
        List<String> favs = ConfigStore.data.controlFavs;
        List<String> sug = Suggest.get(suggestPrefix());
        List<String> rows = new ArrayList<>(); for (String s : favs) rows.add(s); for (String s : sug) if (!favs.contains(s)) rows.add(s);
        Gfx.text(c, f, sug.isEmpty() ? "Starred actions (the server listed no actions to pick from):" : "Starred first, then what the server offers:", x2 + 8, top + 62, Theme.MUTED);
        what.render(ui, c, x2 + 6, top + 74, c2 - 12, bh - 80, rows.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            String a = rows.get(i); boolean fav = favs.contains(a);
            Gfx.fit(cc, f, a, rx + 6, ry + (rh - 8) / 2, rw - 40, a.equals(action) ? Theme.ACCENT_HI : Theme.TEXT);
            ui.button(cc, f, fav ? "*" : "+", null, rx + rw - 26, ry + 1, 22, rh - 2, fav ? 2 : 0, () -> { if (!favs.remove(a)) favs.add(a); ConfigStore.save(); });
        }, i -> { action = rows.get(i); host.rebuild(); });
        // ---------------- 3: do it
        int x3 = x2 + c2 + 6, bw = c3 - 16;
        Gfx.card(c, f, x3, top, c3, bh, "3  Do it", null);
        List<String> tg = targets();
        String who2 = teamMode ? (selTeam.isEmpty() ? "no team" : "team " + selTeam) : (selBots.isEmpty() ? "nobody" : selBots.size() + " bot" + (selBots.size() == 1 ? "" : "s"));
        Gfx.fit(c, f, "Who: " + who2, x3 + 8, top + 24, bw, Theme.TEXT);
        Gfx.fit(c, f, "Action: " + (action.isBlank() ? "(none)" : action), x3 + 8, top + 36, bw, Theme.TEXT);
        Gfx.fit(c, f, !teamMode && !selBots.isEmpty() && !action.isBlank() ? "/vexbot control " + selBots.iterator().next() + " " + action + (selBots.size() > 1 ? "  (+" + (selBots.size() - 1) + " more)" : "") : "", x3 + 8, top + 50, bw, Theme.ACCENT_HI);
        ui.button(c, f, "Send now", Icons.item("lime_dye"), x3 + 8, top + 68, bw, 24, 1, this::send);
        Gfx.text(c, f, "Make it a button", x3 + 8, top + 104, Theme.MUTED);
        ui.button(c, f, "Bind to a key", Icons.item("lever"), x3 + 8, top + 116, bw, 20, 0, this::bind);
        ui.button(c, f, "Add to Home buttons", Icons.item("compass"), x3 + 8, top + 140, bw, 20, 0, this::addHome);
        Gfx.fit(c, f, "Binding a team sends the action to every member (read them first).", x3 + 8, top + 168, bw, Theme.MUTED);
    }

    private boolean ready() {
        if (action.isBlank()) { Toasts.push("Pick or type an action first.", Toasts.WARN); return false; }
        if (teamMode ? selTeam.isEmpty() : selBots.isEmpty()) { Toasts.push("Pick who first.", Toasts.WARN); return false; }
        return true;
    }

    private void send() {
        if (!ready()) return;
        if (teamMode) { ControlTeam.run(selTeam, action); return; }
        List<String> cmds = new ArrayList<>(); for (String b : selBots) cmds.add("vexbot control " + b + " " + action.trim());
        VexLink.queue(cmds); Toasts.push("Control " + action.trim() + " -> " + cmds.size() + " bot(s)", Toasts.INFO);
    }

    private void bind() {
        if (!ready()) return;
        int last = -1;
        if (teamMode) { Binding b = new Binding(); b.actionId = OP_TEAM; b.args.put("team", selTeam); b.args.put("action", action.trim()); ConfigStore.bindings().add(b); }
        else for (String bot : selBots) { Binding b = new Binding(); b.actionId = OP_ONE; b.args.put("player", bot); b.args.put("action", action.trim()); ConfigStore.bindings().add(b); }
        last = ConfigStore.bindings().size() - 1;
        ConfigStore.save();
        KeybindsPage.select(last);
        Toasts.push("Added. Now press a key for it in Keybinds.", Toasts.OK);
        host.openTab("Keybinds");
    }

    private void addHome() {
        if (!ready()) return;
        if (teamMode) QuickActions.list().add(QuickActions.op("Control " + selTeam + ": " + action.trim(), "command_block", OP_TEAM, "team", selTeam, "action", action.trim()));
        else for (String bot : selBots) QuickActions.list().add(QuickActions.op(bot + ": " + action.trim(), "command_block", OP_ONE, "player", bot, "action", action.trim()));
        ConfigStore.save(); Toasts.push("Added to Home Quick Actions.", Toasts.OK);
    }

    @Override public boolean scrolled(double a) {
        if (ui.mx < x + c1) return who.wheel(a, teamMode ? VexState.teams.size() : VexState.bots.size(), h - 120);
        if (ui.mx < x + c1 + c2 + 6) return what.wheel(a, ConfigStore.data.controlFavs.size() + 12, h - 110);
        return false;
    }
}
