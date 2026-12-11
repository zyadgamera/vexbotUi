package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.keys.Binding;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.*;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Orbital+ weapons from /orbital, plus three custom rods (Call out null, Storm, Spawner) you can give to any player and configure. */
public class WeaponsPage extends Page {
    private static final String[] TABS = {"Orbital+", "Null rod", "Storm rod", "Spawner rod"};
    private static int tab = 0;
    private final ListView list = new ListView(20);
    private static boolean datapack = false;
    /** Give functions found inside the Orbital Strike Cannon datapack (run as the chosen player). */
    private static final String[][] DP = {
        {"Everything (all rods)", "orbital_strike_cannon:get/get_everything"}, {"Nuke shot", "orbital_strike_cannon:get/get_nuke"},
        {"Wither nuke", "orbital_strike_cannon:get/get_wither_nuke"}, {"Leowook nuke", "orbital_strike_cannon:get/get_leowook_nuke"},
        {"Lawnuke", "orbital_strike_cannon:get/get_lawnuke"}, {"Stab", "orbital_strike_cannon:get/get_stab"},
        {"Arrow rod", "orbital_strike_cannon:get/get_arrow_rod"}, {"Wolf rod", "orbital_strike_cannon:get/get_wolf_rod"},
        {"Wither cannon rod (shulker)", "orbital_strike_cannon:get/get_wither_cannon_rod_shulker"}, {"Nuke (shulker)", "orbital_strike_cannon:get/get_nuke_shulker"},
        {"Stab (shulker)", "orbital_strike_cannon:get/get_stab_shulker"}, {"Lawnuke (shulker)", "orbital_strike_cannon:get/get_lawnuke_shulker"},
        {"Wolf rod (shulker)", "orbital_strike_cannon:get/get_wolf_rod_shulker"}, {"Arrow shot (shulker)", "orbital_strike_cannon:get/get_arrow_shot_shulker"},
        {"Jaden rod", "jaden:get_jaden_rod"}, {"Stasis rod 1", "stasistp:get_stasis_1"}, {"Stasis rod 2", "stasistp:get_stasis_2"},
        {"Stasis rod 3", "stasistp:get_stasis_3"}, {"Stasis rod 4", "stasistp:get_stasis_4"}, {"Stasis rod 5", "stasistp:get_stasis_5"}};
    private int lw, rw, rx, top, bodyY, bh;

    @Override public int minHeight() { return 400; }

    private ConfigStore.Weapons wc() { return ConfigStore.data.weapons; }

    @Override protected void init() {
        VexState.refreshIfStale();
        lw = w * 54 / 100; rx = x + lw + 6; rw = w - lw - 6;
        top = y + 28; bodyY = top + 26; bh = h - 54;
        ConfigStore.Weapons c = wc();
        // who receives things (all tabs)
        field(rx + 8, bodyY + 40, rw - 16, 18, "Player (me = you)", c.giveTo, v -> { c.giveTo = v; ConfigStore.save(); });
        switch (tab) {
            case 0 -> field(x + 8, bodyY + 40, lw - 16, 18, "Command (pick below or type)", c.orbCmd.isEmpty() ? c.orbPrefix : c.orbCmd, v -> { c.orbCmd = v; });
            case 1 -> field(x + 8, bodyY + 46, lw - 16, 18, "Spawn command(s), ; between", c.nullCmd, v -> { c.nullCmd = v; ConfigStore.save(); });
            case 2 -> field(x + lw / 2, bodyY + 46 + 8 * 24, lw / 2 - 8, 18, "Player name", c.stormName, v -> { c.stormName = v; ConfigStore.save(); });
            case 3 -> field(x + lw / 2, bodyY + 46 + 24, lw / 2 - 8, 18, "Bot name prefix", c.spPrefix, v -> { c.spPrefix = v; ConfigStore.save(); });
            default -> { }
        }
    }

    private String giveTarget() { String g = wc().giveTo.trim(); return g.isEmpty() || g.equalsIgnoreCase("me") ? Mc.selfName() : g; }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Weapons", "Orbital+ weapons and custom rods: give them to any player and configure them");
        int tw = (w - 18) / 4;
        for (int i = 0; i < 4; i++) { int ii = i; ui.button(c, f, TABS[i], null, x + i * (tw + 6), top, tw, 20, tab == i ? 2 : 0, () -> { tab = ii; host.rebuild(); }); }
        Gfx.card(c, f, x, bodyY, lw, bh, tab == 0 ? "Pick an /orbital weapon" : TABS[tab] + " settings", null);
        Gfx.card(c, f, rx, bodyY, rw, bh, "Give it", null);
        Gfx.text(c, f, "Give to / run as", rx + 8, bodyY + 28, Theme.MUTED);
        switch (tab) {
            case 0 -> orbital(c, f);
            case 1 -> nullRod(c, f);
            case 2 -> stormRod(c, f);
            default -> spawnerRod(c, f);
        }
    }

    // ---------------------------------------------------------------- helpers
    private int row(int i) { return bodyY + 46 + i * 24; }

    private void label(DrawContext c, TextRenderer f, String t, int i) { Gfx.fit(c, f, t, x + 8, row(i) + 5, lw / 2 - 12, Theme.MUTED); }

    private void cycle(DrawContext c, TextRenderer f, String lab, int i, String cur, List<String> opts, Consumer<String> set) {
        label(c, f, lab, i);
        String shown = cur.isEmpty() ? "(none)" : cur;
        ui.button(c, f, shown, null, x + lw / 2, row(i), lw / 2 - 8, 18, 0, () -> {
            int k = opts.indexOf(cur); set.accept(opts.get((k + 1) % opts.size())); ConfigStore.save();
        });
    }

    private void stepper(DrawContext c, TextRenderer f, String lab, int i, String val, IntConsumer step) {
        label(c, f, lab, i);
        int bx = x + lw / 2;
        ui.button(c, f, "-", null, bx, row(i), 22, 18, 0, () -> { step.accept(-1); ConfigStore.save(); });
        Gfx.center(c, f, val, bx + 22 + (lw / 2 - 8 - 44) / 2, row(i) + 5, Theme.TEXT, false);
        ui.button(c, f, "+", null, bx + lw / 2 - 8 - 22, row(i), 22, 18, 0, () -> { step.accept(1); ConfigStore.save(); });
    }

    private void toggle(DrawContext c, TextRenderer f, String lab, int i, boolean on, Consumer<Boolean> set) {
        label(c, f, lab, i);
        ui.button(c, f, on ? "On" : "Off", null, x + lw / 2, row(i), lw / 2 - 8, 18, on ? 2 : 0, () -> { set.accept(!on); ConfigStore.save(); });
    }

    private List<String> teamOpts() { List<String> t = new ArrayList<>(); t.add(""); t.addAll(VexState.teams.keySet()); return t; }

    private static List<String> L(String... s) { return Arrays.asList(s); }

    private void give(DrawContext c, TextRenderer f, String id, String what) {
        String cmd = WeaponWatcher.giveCommand(id, giveTarget());
        ui.button(c, f, "Give the " + what, Icons.item("fishing_rod"), rx + 8, bodyY + 68, rw - 16, 24, 1, () -> VexLink.runUi(cmd));
        Gfx.fit(c, f, "Needs permission to /give.", rx + 8, bodyY + 98, rw - 16, Theme.MUTED);
        ui.button(c, f, "Copy give command", null, rx + 8, bodyY + 112, rw - 16, 18, 0, () -> { Mc.copy(cmd); Toasts.push("Copied.", Toasts.OK); });
    }

    private void note(DrawContext c, TextRenderer f, int yy, String... lines) {
        int cy = yy;
        for (String l : lines) for (String part : wrap(f, l, rw - 16)) { Gfx.text(c, f, part, rx + 8, cy, Theme.MUTED); cy += 11; }
    }

    private List<String> wrap(TextRenderer f, String s, int width) {
        List<String> out = new ArrayList<>(); StringBuilder cur = new StringBuilder();
        for (String word : s.split(" ")) {
            if (f.getWidth(cur + word) > width && cur.length() > 0) { out.add(cur.toString().trim()); cur.setLength(0); }
            cur.append(word).append(' ');
        }
        if (cur.length() > 0) out.add(cur.toString().trim());
        return out;
    }

    // ---------------------------------------------------------------- Orbital+
    private List<String> prefixWords() { String p = wc().orbPrefix.trim(); return p.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(p.split(" +"))); }

    private void orbital(DrawContext c, TextRenderer f) {
        ConfigStore.Weapons w0 = wc();
        String prefix = w0.orbPrefix.endsWith(" ") ? w0.orbPrefix : w0.orbPrefix + " ";
        ui.button(c, f, "Start over", null, x + 8, bodyY + 22, 70, 16, 0, () -> { w0.orbPrefix = "orbital "; w0.orbCmd = ""; ConfigStore.save(); host.rebuild(); });
        ui.button(c, f, "Back", null, x + 82, bodyY + 22, 50, 16, 0, () -> {
            List<String> ws = prefixWords(); if (ws.size() > 1) ws.remove(ws.size() - 1);
            w0.orbPrefix = String.join(" ", ws) + " "; w0.orbCmd = ""; ConfigStore.save(); host.rebuild();
        });
        boolean dpHere = !Suggest.get("function orbital_strike_cannon:get/get_").isEmpty();
        ui.button(c, f, datapack ? "Mod /orbital" : "Datapack rods", null, x + lw - 92, bodyY + 22, 84, 16, datapack ? 2 : 0, () -> { datapack = !datapack; host.rebuild(); });
        List<String> sug = datapack ? new ArrayList<>() : Suggest.get(prefix);
        if (datapack) for (String[] d : DP) sug.add(d[0]);
        Gfx.fit(c, f, datapack ? "Orbital Strike Cannon datapack" : "/" + prefix.trim(), x + 138, bodyY + 26, lw - 238, Theme.ACCENT_HI);
        if (datapack && !dpHere) Gfx.fit(c, f, "Datapack not found on this server (the rods are still listed).", x + 8, bodyY + 52, lw - 16, 0xFFE0A050);
        if (sug.isEmpty() && !datapack) {
            Gfx.fit(c, f, "Nothing more to pick here. Type the rest in the box above, then Run.", x + 8, bodyY + 64, lw - 16, Theme.MUTED);
            if (!CommandTree.hasRoot("orbital"))
                Gfx.fit(c, f, "The server did not list /orbital. Is Orbital+ installed there?", x + 8, bodyY + 76, lw - 16, 0xFFE0A050);
        }
        List<String> favs = w0.orbFavs;
        List<String> rows = new ArrayList<>(); rows.addAll(sug);
        list.render(ui, c, x + 6, bodyY + 64, lw - 12, bh - 70, rows.size(), -1, (cc, i, rx2, ry, rw2, rh, s, hv) -> {
            String full = datapack ? dpId(rows.get(i)) : (prefix + rows.get(i)).trim();
            Gfx.fit(cc, f, rows.get(i), rx2 + 6, ry + (rh - 8) / 2, rw2 - 40, Theme.TEXT);
            boolean fav = favs.contains(full);
            ui.button(cc, f, fav ? "*" : "+", null, rx2 + rw2 - 26, ry + 1, 22, rh - 2, fav ? 2 : 0, () -> { if (!favs.remove(full)) favs.add(full); ConfigStore.save(); });
        }, i -> { if (datapack) w0.orbCmd = "function " + dpId(rows.get(i)); else { w0.orbPrefix = (prefix + rows.get(i)).trim() + " "; w0.orbCmd = ""; } ConfigStore.save(); host.rebuild(); });

        String cmd = currentOrbCmd();
        Gfx.fit(c, f, "/" + cmd, rx + 8, bodyY + 142, rw - 16, Theme.ACCENT_HI);
        ui.button(c, f, "Run it", Icons.item("lime_dye"), rx + 8, bodyY + 68, rw - 16, 24, 1, () -> VexLink.runUi(runAs(cmd)));
        ui.button(c, f, "Bind to a key", Icons.item("lever"), rx + 8, bodyY + 98, rw - 16, 18, 0, () -> {
            Binding b = new Binding(); b.actionId = "tools:Any command"; b.args.put("command", runAs(cmd)); ConfigStore.bindings().add(b); ConfigStore.save();
            KeybindsPage.select(ConfigStore.bindings().size() - 1); Toasts.push("Added. Press a key for it in Keybinds.", Toasts.OK); host.openTab("Keybinds");
        });
        ui.button(c, f, "Add to Home buttons", Icons.item("compass"), rx + 8, bodyY + 120, rw - 16, 18, 0, () -> {
            QuickActions.list().add(QuickActions.op("Orbital: " + cmd.replaceFirst("^orbital ?", ""), "fishing_rod", "tools:Any command", "command", runAs(cmd))); ConfigStore.save(); Toasts.push("Added to Home.", Toasts.OK);
        });
        // starred
        Gfx.text(c, f, "Starred", rx + 8, bodyY + 158, Theme.MUTED);
        int yy = bodyY + 170;
        for (String s : favs) {
            if (yy > bodyY + bh - 22) break;
            ui.button(c, f, s, null, rx + 8, yy, rw - 16, 16, 0, () -> { w0.orbPrefix = s + " "; w0.orbCmd = s; ConfigStore.save(); host.rebuild(); });
            yy += 19;
        }
        if (favs.isEmpty()) Gfx.fit(c, f, "Click + on a weapon to keep it here.", rx + 8, bodyY + 172, rw - 16, Theme.MUTED);
    }

    private static String dpId(String label) { for (String[] d : DP) if (d[0].equals(label)) return d[1]; return label; }

    private String currentOrbCmd() { ConfigStore.Weapons w0 = wc(); String s = (w0.orbCmd.isEmpty() ? w0.orbPrefix : w0.orbCmd).trim(); return s.startsWith("/") ? s.substring(1) : s; }

    private String runAs(String cmd) {
        String g = wc().giveTo.trim();
        return g.isEmpty() || g.equalsIgnoreCase("me") ? cmd : "execute as " + g + " at " + g + " run " + cmd;
    }

    // ---------------------------------------------------------------- Null rod
    private void nullRod(DrawContext c, TextRenderer f) {
        ConfigStore.Weapons w0 = wc();
        Gfx.text(c, f, "Command that spawns the null bots", x + 8, bodyY + 24, Theme.MUTED);
        cycle(c, f, "Put them in team", 1, w0.nullTeam, teamOpts(), v -> w0.nullTeam = v);
        cycle(c, f, "They attack team", 2, w0.nullTarget, teamOpts(), v -> w0.nullTarget = v);
        cycle(c, f, "Triggers when", 3, w0.nullTrigger, L("break", "cast"), v -> w0.nullTrigger = v);
        cycle(c, f, "Portals", 4, w0.nullPortals, L("leave", "break", "keep"), v -> w0.nullPortals = v);
        stepper(c, f, "Rod durability", 5, String.valueOf(w0.nullDur), d -> w0.nullDur = Math.max(1, w0.nullDur + d));
        toggle(c, f, "Works for other players", 6, w0.nullAnyone, v -> w0.nullAnyone = v);
        give(c, f, "null", "Call out null rod");
        note(c, f, bodyY + 140, "Breaking the rod (or casting it, if you pick that) runs the spawn command, then puts the new bots in your team and sends them at the target team.",
            "Portals: break/keep use this server's own portal setting from /vexbot settings" + (WeaponWatcher.portalKey() == null ? " (none found, so nothing is sent)." : " (" + WeaponWatcher.portalKey() + ")."));
        ui.button(c, f, "Test it now", null, rx + 8, bodyY + bh - 26, rw - 16, 18, 0, () -> WeaponWatcher.nullBots(Mc.client().player));
        // discovery of the real command
        List<String> sug = new ArrayList<>();
        for (String s : Suggest.get("vexbot null ")) sug.add("vexbot null " + s);
        if (sug.isEmpty()) for (String s : Suggest.get("vexbot ")) if (s.toLowerCase(Locale.ROOT).contains("null") || s.toLowerCase(Locale.ROOT).contains("cluster")) sug.add("vexbot " + s);
        int yy = row(7) + 2;
        Gfx.fit(c, f, sug.isEmpty() ? "Server lists no null/cluster command. Type yours above." : "This server offers (click to use):", x + 8, yy, lw - 16, Theme.MUTED);
        yy += 12;
        for (String s : sug) { if (yy > bodyY + bh - 20) break; ui.button(c, f, s, null, x + 8, yy, lw - 16, 16, 0, () -> { w0.nullCmd = s; ConfigStore.save(); host.rebuild(); }); yy += 19; }
    }

    // ---------------------------------------------------------------- Storm rod
    private void stormRod(DrawContext c, TextRenderer f) {
        ConfigStore.Weapons w0 = wc();
        Gfx.text(c, f, "A yellow hurricane forms in the sky; a thick beam chases the target.", x + 8, bodyY + 24, Theme.MUTED);
        cycle(c, f, "Triggers when", 0, w0.stormTrigger, L("break", "cast"), v -> w0.stormTrigger = v);
        cycle(c, f, "Beam trail", 1, w0.stormTrail, L("tnt", "carve", "off"), v -> w0.stormTrail = v);
        stepper(c, f, "Lasts (seconds)", 2, String.valueOf(w0.stormSecs), d -> w0.stormSecs = Math.max(2, Math.min(120, w0.stormSecs + d)));
        stepper(c, f, "Damage per second", 3, String.format(Locale.ROOT, "%.1f", w0.stormDps), d -> w0.stormDps = Math.max(0, w0.stormDps + d * 0.5f));
        stepper(c, f, "Chase speed", 4, String.format(Locale.ROOT, "%.2f", w0.stormSpeed), d -> w0.stormSpeed = Math.max(0.05f, Math.min(1f, w0.stormSpeed + d * 0.05f)));
        cycle(c, f, "Beam goes after", 5, w0.stormTarget, L("nearest", "caster", "me", "name"), v -> w0.stormTarget = v);
        stepper(c, f, "Rod durability", 6, String.valueOf(w0.stormDur), d -> w0.stormDur = Math.max(1, w0.stormDur + d));
        label(c, f, "Player (if 'name')", 8);
        toggle(c, f, "Works for other players", 7, w0.stormAnyone, v -> w0.stormAnyone = v);
        give(c, f, "storm", "Storm rod");
        note(c, f, bodyY + 140, "Damage is 2 = one heart per second. Someone who keeps moving outruns the beam; someone who stands still gets hit. TNT trail blows up blocks along its path (needs commands permission).");
        ui.button(c, f, "Test it now", null, rx + 8, bodyY + bh - 26, rw - 16, 18, 0, WeaponWatcher::testStorm);
    }

    // ---------------------------------------------------------------- Spawner rod
    private void spawnerRod(DrawContext c, TextRenderer f) {
        ConfigStore.Weapons w0 = wc();
        Gfx.text(c, f, "Spawns bots where the rod user stands.", x + 8, bodyY + 24, Theme.MUTED);
        stepper(c, f, "How many bots", 0, String.valueOf(w0.spCount), d -> w0.spCount = Math.max(1, Math.min(100, w0.spCount + d)));
        label(c, f, "Name prefix", 1);
        label(c, f, "Kit", 2);
        ui.button(c, f, w0.spKit.isEmpty() ? "Pick a kit..." : w0.spKit, Icons.item("chest"), x + lw / 2, row(2), lw / 2 - 8, 18, 0, () -> { EquipmentPage.openPicker(k -> { w0.spKit = k; ConfigStore.save(); }, "Weapons"); host.openTab("Equipment"); });
        cycle(c, f, "Bots join team", 3, w0.spTeam, teamOpts(), v -> w0.spTeam = v);
        cycle(c, f, "They attack team", 4, w0.spTarget, teamOpts(), v -> w0.spTarget = v);
        cycle(c, f, "Triggers when", 5, w0.spTrigger, L("cast", "break"), v -> w0.spTrigger = v);
        cycle(c, f, "Portals", 6, w0.spPortals, L("leave", "break", "keep"), v -> w0.spPortals = v);
        stepper(c, f, "Rod durability", 7, String.valueOf(w0.spDur), d -> w0.spDur = Math.max(1, w0.spDur + d));
        toggle(c, f, "Works for other players", 8, w0.spAnyone, v -> w0.spAnyone = v);
        give(c, f, "spawner", "Spawner rod");
        ui.button(c, f, "Clear kit", null, rx + 8, bodyY + 136, rw - 16, 18, 0, () -> { w0.spKit = ""; ConfigStore.save(); });
        note(c, f, bodyY + 160, "Pick any kit from the server list or your own (e.g. an elytra + mace kit). Bots are put in the team you choose and told to attack the target team.");
        ui.button(c, f, "Test it now", null, rx + 8, bodyY + bh - 26, rw - 16, 18, 0, () -> WeaponWatcher.spawnerBots(Mc.client().player));
    }

    @Override public boolean scrolled(double a) {
        if (tab == 0 && ui.mx < x + lw) return list.wheel(a, 30, bh - 70);
        return false;
    }
}
