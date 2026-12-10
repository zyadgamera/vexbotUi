package dev.vexcontrol.ui.pages;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.vexcontrol.compat.Heads;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Activity;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/**
 * Bots: live list with multi-select, bulk actions and a behaviour editor. Behaviour values are what you WANT; "Apply" sends
 * only the values you set, through the real VexBot commands. VexBot does not report a bot's team, health or current action,
 * so those are not shown.
 */
public class BotsPage extends Page {
    private static final String[] STYLES = {"", "default", "safe", "defensive", "balanced", "aggressive", "adaptive"};
    private static final String[] LEVELS = {"", "easy", "medium", "hard", "expert", "perfect"};
    private final ListView list = new ListView(26), profs = new ListView(18);
    private final OpsPage ops = new OpsPage("bots", "Bots", "Spawn, remove and manage bots");
    private boolean cmds;
    private String filter = "", follow = "", profName = "", selProf = "", teamPick = "";
    private int c1, c2, c3;

    @Override public int minHeight() { return 450; }

    @Override protected void init() {
        if (cmds) { ops.layout(host, ui, x, y + 26, w, h - 26); ops.initPage(); return; }
        VexState.refreshIfStale();
        c1 = (w - 12) * 36 / 100; c2 = (w - 12) * 28 / 100; c3 = w - c1 - c2 - 12;
        int x3 = x + c1 + c2 + 12, top = y + 28;
        field(x + 6, top + 26, c1 - 12, 18, "Search bots...", filter, v -> { filter = v; list.scroll = 0; host.rebuild(); });
        field(x3 + 8, top + 96, c3 - 16, 18, "Player to follow", follow, v -> follow = v);
        field(x3 + 8, top + 194, c3 - 16, 18, "Profile name", profName, v -> profName = v);
    }

    private List<String> shown() {
        String q = filter.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String b : VexState.bots) if (q.isEmpty() || b.toLowerCase(Locale.ROOT).contains(q)) out.add(b);
        return out;
    }
    private static String next(String[] arr, String cur) { int i = Arrays.asList(arr).indexOf(cur); return arr[(i + 1) % arr.length]; }
    private ConfigStore.BotCfg cfgOf(String bot) { return ConfigStore.data.botCfg.computeIfAbsent(bot, k -> new ConfigStore.BotCfg()); }
    private static ConfigStore.BotCfg copy(ConfigStore.BotCfg s) { ConfigStore.BotCfg t = new ConfigStore.BotCfg(); t.playstyle = s.playstyle; t.level = s.level; t.kit = s.kit; t.follow = s.follow; return t; }
    private void send(List<String> cmds) { if (cmds.isEmpty()) return; VexLink.queue(cmds); dev.vexcontrol.ui.ControlScreen.afterCommand(); }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Bots", "Select bots, then act on them");
        ui.button(c, f, cmds ? "Bot List" : "All Bot Commands", Icons.item(cmds ? "armor_stand" : "command_block"), x + w - 140, y, 134, 20, 0, () -> { cmds = !cmds; host.rebuild(); });
        if (cmds) { ops.renderPage(c, mx, my); return; }
        int top = y + 28, bh = h - 28;
        List<String> bots = shown();
        List<String> chosen = BotSelection.current();
        // ---------------- list
        Gfx.card(c, f, x, top, c1, bh, "Active bots (" + VexState.bots.size() + ")", null);
        ui.button(c, f, "Refresh", null, x + c1 - 62, top + 6, 56, 14, 0, VexState::refresh);
        list.rowH = 26;
        list.render(ui, c, x + 6, top + 48, c1 - 12, bh - 54, bots.size(), -1, (cc, i, rx, ry, rw, rhh, s, hv) -> {
            String b = bots.get(i);
            boolean on = BotSelection.has(b);
            Gfx.rrB(cc, rx + 3, ry + 5, 14, 14, 3, on ? Theme.ACCENT : Theme.INPUT, Theme.BORDER);
            if (on) Gfx.center(cc, f, "x", rx + 10, ry + 8, 0xFFFFFFFF, false);
            Heads.draw(cc, f, b, rx + 22, ry + 2, 20);
            Gfx.textS(cc, f, b, rx + 48, ry + 3, Theme.TEXT);
            ConfigStore.BotCfg bc = ConfigStore.data.botCfg.get(b);
            String note = bc == null ? "Online" : "Online - " + (bc.playstyle.isEmpty() ? "" : bc.playstyle + " ") + (bc.level.isEmpty() ? "" : bc.level);
            Gfx.fit(cc, f, note.trim(), rx + 48, ry + 13, rw - 52, Theme.MUTED);
        }, i -> BotSelection.toggle(bots.get(i)));
        if (VexState.bots.isEmpty()) Gfx.fit(c, f, "No bots active. Use Spawn.", x + 14, top + 56, c1 - 24, Theme.MUTED);
        // ---------------- bulk actions
        int x2 = x + c1 + 6, bw = c2 - 16, hw = (bw - 4) / 2;
        Gfx.card(c, f, x2, top, c2, bh, "Bulk actions", chosen.size() + " selected");
        int yy = top + 30;
        ui.button(c, f, "Spawn bot", Icons.item("zombie_spawn_egg"), x2 + 8, yy, bw, 20, 1, () -> { VexLink.runUi("vexbot spawn"); VexState.refresh(); }); yy += 24;
        ui.button(c, f, "Remove selected", Icons.item("barrier"), x2 + 8, yy, bw, 20, 0, () -> { if (chosen.isEmpty()) { Toasts.push("Select bots first.", Toasts.WARN); return; } List<String> l = new ArrayList<>(); for (String b : chosen) l.add("vexbot kill " + b); send(l); BotSelection.none(); VexState.refresh(); }); yy += 24;
        ui.button(c, f, "Remove all", Icons.item("tnt"), x2 + 8, yy, bw, 20, 0, () -> { VexLink.runUi("vexbot kill"); BotSelection.none(); VexState.refresh(); }); yy += 28;
        ui.button(c, f, "Select all", null, x2 + 8, yy, hw, 18, 0, BotSelection::all);
        ui.button(c, f, "Select none", null, x2 + 12 + hw, yy, hw, 18, 0, BotSelection::none); yy += 24;
        ui.button(c, f, "Hide selected", null, x2 + 8, yy, hw, 18, 0, () -> each(chosen, b -> "vexbot hide " + b));
        ui.button(c, f, "Unhide", null, x2 + 12 + hw, yy, hw, 18, 0, () -> each(chosen, b -> "vexbot hide " + b + " stop")); yy += 22;
        ui.button(c, f, "Stop following", null, x2 + 8, yy, bw, 18, 0, () -> each(chosen, b -> "vexbot follow " + b + " stop")); yy += 22;
        ui.button(c, f, "Stop wandering", Icons.item("lead"), x2 + 8, yy, hw, 18, 0, () -> VexLink.runUi("vexbot settings wander false"));
        ui.button(c, f, "Allow wandering", null, x2 + 12 + hw, yy, hw, 18, 0, () -> VexLink.runUi("vexbot settings wander true")); yy += 28;
        List<String> tn = new ArrayList<>(VexState.teams.keySet());
        if (teamPick.isEmpty() && !tn.isEmpty()) teamPick = tn.get(0);
        final String tp = teamPick;
        ui.button(c, f, tn.isEmpty() ? "No teams yet" : "Team: " + (tn.contains(tp) ? tp : tn.get(0)), Icons.item("white_banner"), x2 + 8, yy, bw, 18, 0, () -> { if (tn.isEmpty()) return; int i = tn.indexOf(teamPick); teamPick = tn.get((i + 1) % tn.size()); }); yy += 22;
        ui.button(c, f, "Add selected to team", null, x2 + 8, yy, bw, 18, 1, () -> {
            String t = tn.contains(teamPick) ? teamPick : tn.isEmpty() ? "" : tn.get(0);
            if (t.isEmpty() || chosen.isEmpty()) { Toasts.push("Pick a team and select bots first.", Toasts.WARN); return; }
            VexLink.runUi("vexbot team " + t + " members add " + String.join(" ", chosen)); VexState.refresh();
        }); yy += 22;
        ui.button(c, f, "Open Teams tab", null, x2 + 8, yy, bw, 18, 0, () -> host.openTab("Teams"));
        // ---------------- behaviour
        int x3 = x2 + c2 + 6, bw3 = c3 - 16;
        Gfx.card(c, f, x3, top, c3, bh, "Behaviour", chosen.isEmpty() ? "Select bots to edit them" : (chosen.size() == 1 ? chosen.get(0) : chosen.size() + " bots (edits apply to all)"));
        if (!chosen.isEmpty()) {
            ConfigStore.BotCfg bc = cfgOf(chosen.get(0));
            ui.button(c, f, "Play style: " + (bc.playstyle.isEmpty() ? "not set" : bc.playstyle), null, x3 + 8, top + 30, bw3, 18, 0, () -> { String v = next(STYLES, bc.playstyle); for (String b : chosen) cfgOf(b).playstyle = v; ConfigStore.save(); });
            ui.button(c, f, "Difficulty: " + (bc.level.isEmpty() ? "not set" : bc.level), null, x3 + 8, top + 52, bw3, 18, 0, () -> { String v = next(LEVELS, bc.level); for (String b : chosen) cfgOf(b).level = v; ConfigStore.save(); });
            List<String> kits = new ArrayList<>(ConfigStore.data.kits.keySet());
            ui.button(c, f, bc.kit.isEmpty() ? "Pick a kit..." : "Kit: " + bc.kit + " (click to clear)", null, x3 + 8, top + 74, bw3, 18, 0, () -> {
                if (bc.kit.isEmpty()) { EquipmentPage.openPicker(k -> { for (String b : chosen) cfgOf(b).kit = k; ConfigStore.save(); }, "Bots"); host.openTab("Equipment"); }
                else { for (String b : chosen) cfgOf(b).kit = ""; ConfigStore.save(); }
            });
            ui.button(c, f, "Apply to selected", Icons.item("redstone"), x3 + 8, top + 120, bw3, 22, 1, () -> apply(chosen));
            int tw3 = (bw3 - 4) / 2;
            ui.button(c, f, "Follow", null, x3 + 8, top + 146, tw3, 18, 0, () -> {
                if (follow.isBlank()) { Toasts.push("Type a player name to follow.", Toasts.WARN); return; }
                String p = follow.trim().equalsIgnoreCase("me") ? Mc.selfName() : follow.trim();
                for (String b : chosen) cfgOf(b).follow = p; ConfigStore.save(); each(chosen, b -> "vexbot follow " + b + " " + p);
            });
            ui.button(c, f, "Clear settings", null, x3 + 12 + tw3, top + 146, tw3, 18, 0, () -> { for (String b : chosen) ConfigStore.data.botCfg.remove(b); ConfigStore.save(); });
        }
        // profiles
        Gfx.rrB(c, x3 + 4, top + 172, c3 - 8, bh - 176, 6, Theme.PANEL, Theme.BORDER);
        Gfx.textS(c, f, "Bot profiles", x3 + 12, top + 177, Theme.TEXT);
        List<String> pn = new ArrayList<>(ConfigStore.data.botProfiles.keySet());
        profs.rowH = 18;
        profs.render(ui, c, x3 + 8, top + 216, c3 - 16, 54, pn.size(), pn.indexOf(selProf), (cc, i, rx, ry, rw, rhh, s, hv) -> {
            Gfx.fit(cc, f, pn.get(i), rx + 6, ry + 5, rw - 10, Theme.TEXT);
        }, i -> selProf = pn.get(i));
        if (pn.isEmpty()) Gfx.fit(c, f, "No profiles. Select a bot, name it above, Save.", x3 + 12, top + 222, c3 - 24, Theme.MUTED);
        int py = top + 274, p3 = (bw3 - 8) / 3;
        ui.button(c, f, "Save", null, x3 + 8, py, p3, 18, 1, () -> {
            String n = profName.trim();
            if (n.isEmpty()) { Toasts.push("Type a profile name.", Toasts.WARN); return; }
            if (chosen.isEmpty()) { Toasts.push("Select a bot to save its settings.", Toasts.WARN); return; }
            ConfigStore.data.botProfiles.put(n, copy(cfgOf(chosen.get(0)))); selProf = n; ConfigStore.save(); Activity.add("config", "Saved bot profile " + n); Toasts.push("Saved " + n, Toasts.OK);
        });
        ui.button(c, f, "Load", null, x3 + 12 + p3, py, p3, 18, 0, () -> {
            ConfigStore.BotCfg p = ConfigStore.data.botProfiles.get(selProf);
            if (p == null || chosen.isEmpty()) { Toasts.push("Select a profile and bots.", Toasts.WARN); return; }
            for (String b : chosen) ConfigStore.data.botCfg.put(b, copy(p)); ConfigStore.save(); Toasts.push("Loaded " + selProf + ". Press Apply to send it.", Toasts.OK);
        });
        ui.button(c, f, "Duplicate", null, x3 + 16 + p3 * 2, py, p3, 18, 0, () -> {
            ConfigStore.BotCfg p = ConfigStore.data.botProfiles.get(selProf); if (p == null) return;
            String n = selProf + " copy"; ConfigStore.data.botProfiles.put(n, copy(p)); selProf = n; ConfigStore.save();
        });
        py += 22;
        int p4 = (bw3 - 12) / 4;
        ui.button(c, f, "Rename", null, x3 + 8, py, p4, 18, 0, () -> {
            String n = profName.trim(); ConfigStore.BotCfg p = ConfigStore.data.botProfiles.get(selProf);
            if (p == null || n.isEmpty() || ConfigStore.data.botProfiles.containsKey(n)) { Toasts.push("Pick a profile and type a new, unused name.", Toasts.WARN); return; }
            ConfigStore.data.botProfiles.remove(selProf); ConfigStore.data.botProfiles.put(n, p); selProf = n; ConfigStore.save();
        });
        ui.button(c, f, "Delete", null, x3 + 12 + p4, py, p4, 18, 0, () -> { ConfigStore.data.botProfiles.remove(selProf); selProf = ""; ConfigStore.save(); });
        ui.button(c, f, "Export", null, x3 + 16 + p4 * 2, py, p4, 18, 0, () -> {
            ConfigStore.BotCfg p = ConfigStore.data.botProfiles.get(selProf); if (p == null) { Toasts.push("Select a profile.", Toasts.WARN); return; }
            JsonObject o = new Gson().toJsonTree(p).getAsJsonObject(); o.addProperty("vexbotBotProfile", selProf); Mc.copy(new Gson().toJson(o)); Toasts.push("Profile copied.", Toasts.OK);
        });
        ui.button(c, f, "Import", null, x3 + 20 + p4 * 3, py, p4, 18, 0, () -> {
            try {
                JsonObject o = new Gson().fromJson(Mc.client().keyboard.getClipboard(), JsonObject.class);
                if (o == null || !o.has("vexbotBotProfile")) throw new IllegalStateException();
                ConfigStore.BotCfg p = new Gson().fromJson(o, ConfigStore.BotCfg.class);
                String n = o.get("vexbotBotProfile").getAsString(); ConfigStore.data.botProfiles.put(n, p); selProf = n; ConfigStore.save(); Toasts.push("Imported " + n, Toasts.OK);
            } catch (Exception e) { Toasts.push("Clipboard does not hold a bot profile.", Toasts.BAD); }
        });
    }

    private void each(List<String> chosen, java.util.function.Function<String, String> f) {
        if (chosen.isEmpty()) { Toasts.push("Select bots first.", Toasts.WARN); return; }
        List<String> l = new ArrayList<>(); for (String b : chosen) l.add(f.apply(b)); send(l);
    }

    /** Sends only what is set for each selected bot, spread over ticks. */
    private void apply(List<String> chosen) {
        List<String> out = new ArrayList<>();
        for (String b : chosen) {
            ConfigStore.BotCfg bc = cfgOf(b);
            if (!bc.playstyle.isEmpty()) out.add("vexbot playstyle " + bc.playstyle + " " + b);
            if (!bc.level.isEmpty()) out.add("vexbot difficulty player " + b + " preset " + bc.level);
            if (!bc.kit.isEmpty()) out.add("vexbot givekit " + bc.kit + " " + b);
            if (!bc.follow.isEmpty()) out.add("vexbot follow " + b + " " + bc.follow);
        }
        if (out.isEmpty()) { Toasts.push("Nothing set. Choose a play style, difficulty, kit or follow target.", Toasts.WARN); return; }
        Toasts.push("Applying " + out.size() + " command(s)", Toasts.OK);
        send(out);
    }

    @Override public boolean scrolled(double a) {
        if (cmds) return ops.scrolled(a);
        if (ui.mx > x + c1 + c2 + 12) return profs.wheel(a, ConfigStore.data.botProfiles.size(), 54);
        return list.wheel(a, shown().size(), 100);
    }
}
