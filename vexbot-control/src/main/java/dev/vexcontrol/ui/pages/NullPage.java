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

/** VexBot's Null system: spawn a cluster of null bots through portals, set how they behave, hand out the null items. */
public class NullPage extends Page {
    private static final String OP_ANY = "tools:Any command";
    private static final String[] CHANCES = {"leaderchance", "commanderchance", "specialchance", "jamatopchance"};
    private static int chanSel = 0, chanVal = 10;
    private int cw, c1x, c2x, c3x, top, bh;

    @Override public int minHeight() { return 400; }

    private ConfigStore.NullCfg n() { return ConfigStore.data.nullCfg; }

    @Override protected void init() {
        VexState.refreshIfStale();
        cw = (w - 12) / 3; c1x = x; c2x = x + cw + 6; c3x = x + 2 * (cw + 6);
        top = y + 28; bh = h - 28;
        ConfigStore.NullCfg c = n();
        field(c1x + 8, row(0), cw - 16, 18, "Where (~ ~ ~ = here)", c.pos, v -> { c.pos = v; });
        field(c1x + 8, row(4), cw - 16, 18, "Kit ID (optional)", c.kitId, v -> { c.kitId = v; });
    }

    private int row(int i) { return top + 40 + i * 28; }

    private void lab(DrawContext c, TextRenderer f, String t, int x0, int ry) { Gfx.text(c, f, t, x0 + 8, ry - 10, Theme.MUTED); }

    private List<String> teamOpts() { List<String> t = new ArrayList<>(); t.add(""); t.addAll(VexState.teams.keySet()); return t; }

    private void cycle(DrawContext c, TextRenderer f, int x0, int ry, String cur, List<String> opts, Consumer<String> set) {
        ui.button(c, f, cur.isEmpty() ? "(none)" : cur, null, x0 + 8, ry, cw - 16, 18, 0, () -> { int k = opts.indexOf(cur); set.accept(opts.get((k + 1) % opts.size())); ConfigStore.save(); });
    }

    private void stepper(DrawContext c, TextRenderer f, int x0, int ry, String val, IntConsumer step) {
        ui.button(c, f, "-", null, x0 + 8, ry, 24, 18, 0, () -> { step.accept(-1); ConfigStore.save(); });
        Gfx.center(c, f, val, x0 + cw / 2, ry + 5, Theme.TEXT, false);
        ui.button(c, f, "+", null, x0 + cw - 8 - 24, ry, 24, 18, 0, () -> { step.accept(1); ConfigStore.save(); });
    }

    private void onOff(DrawContext c, TextRenderer f, int x0, int ry, String label, String key) {
        Gfx.fit(c, f, label, x0 + 8, ry + 5, cw - 90, Theme.TEXT);
        ui.button(c, f, "On", null, x0 + cw - 80, ry, 34, 18, 0, () -> VexLink.runUi("vexbot null config " + key + " true"));
        ui.button(c, f, "Off", null, x0 + cw - 42, ry, 34, 18, 0, () -> VexLink.runUi("vexbot null config " + key + " false"));
    }

    private String spawnCmd() {
        ConfigStore.NullCfg c = n();
        String pos = c.pos.isBlank() ? "~ ~ ~" : c.pos.trim();
        String s = "vexbot null portalspawn " + pos + " " + c.count + " " + c.portals + " " + c.shape;
        if (!c.kitId.isBlank()) s += " " + c.kitId.trim();
        return s;
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        ConfigStore.NullCfg cfg = n();
        title(c, "Null", "VexBot's null system: portals, a null team, the Totem of Null and null rods");
        if (!CommandTree.hasRoot("vexbot")) Gfx.fit(c, f, "VexBot is not on this server.", x + w - 200, y + 8, 196, 0xFFE0A050);

        // ---------- 1: spawn
        Gfx.card(c, f, c1x, top, cw, bh, "1  Call out Null", null);
        lab(c, f, "Where", c1x, row(0));
        lab(c, f, "How many null bots", c1x, row(1)); stepper(c, f, c1x, row(1), String.valueOf(cfg.count), d -> cfg.count = Math.max(1, Math.min(200, cfg.count + d * (cfg.count >= 20 ? 5 : 1))));
        lab(c, f, "Portals they come through", c1x, row(2)); stepper(c, f, c1x, row(2), String.valueOf(cfg.portals), d -> cfg.portals = Math.max(1, Math.min(20, cfg.portals + d)));
        lab(c, f, "Shape", c1x, row(3)); cycle(c, f, c1x, row(3), cfg.shape, List.of("cluster", "square", "tntminecart"), v -> cfg.shape = v);
        lab(c, f, "Kit ID (from /vexbot getkitid)", c1x, row(4));
        ui.button(c, f, "Get a kit's ID...", Icons.item("chest"), c1x + 8, row(5), cw - 16, 18, 0, () -> {
            EquipmentPage.openPicker(k -> { VexLink.runUi("vexbot getkitid " + k); Toasts.push("ID printed in chat. Paste it in the Kit ID box.", Toasts.INFO); }, "Null"); host.openTab("Equipment");
        });
        Gfx.fit(c, f, "/" + spawnCmd(), c1x + 8, row(6) - 2, cw - 16, Theme.ACCENT_HI);
        ui.button(c, f, "Spawn the Null", Icons.item("ender_eye"), c1x + 8, row(6) + 10, cw - 16, 26, 1, () -> VexLink.runUi(spawnCmd()));
        ui.button(c, f, "Bind to a key", Icons.item("lever"), c1x + 8, row(6) + 42, (cw - 20) / 2, 18, 0, () -> {
            Binding b = new Binding(); b.actionId = OP_ANY; b.args.put("command", spawnCmd()); ConfigStore.bindings().add(b); ConfigStore.save();
            KeybindsPage.select(ConfigStore.bindings().size() - 1); Toasts.push("Added. Press a key for it in Keybinds.", Toasts.OK); host.openTab("Keybinds");
        });
        ui.button(c, f, "Home button", Icons.item("compass"), c1x + 12 + (cw - 20) / 2, row(6) + 42, (cw - 20) / 2, 18, 0, () -> {
            QuickActions.list().add(QuickActions.op("Null x" + cfg.count, "ender_eye", OP_ANY, "command", spawnCmd())); ConfigStore.save(); Toasts.push("Added to Home.", Toasts.OK);
        });

        // ---------- 2: rules
        Gfx.card(c, f, c2x, top, cw, bh, "2  How the Null behaves", null);
        lab(c, f, "Null team (they join it)", c2x, row(0));
        cycle(c, f, c2x, row(0), cfg.nullTeam, teamOpts(), v -> { cfg.nullTeam = v; if (!v.isEmpty()) VexLink.runUi("vexbot null config team " + v); });
        onOff(c, f, c2x, row(1) - 6, "Join team", "jointeam");
        onOff(c, f, c2x, row(2) - 6, "Break portals", "breakportal");
        onOff(c, f, c2x, row(3) - 6, "Join msgs", "joinmessages");
        onOff(c, f, c2x, row(4) - 6, "Null skins", "skin");
        lab(c, f, "Null hunts team", c2x, row(5) - 2);
        cycle(c, f, c2x, row(5) - 2, cfg.huntTeam, teamOpts(), v -> cfg.huntTeam = v);
        int hw = (cw - 20) / 2;
        ui.button(c, f, "Hunt it", null, c2x + 8, row(6) - 8, hw, 18, 1, () -> {
            if (cfg.nullTeam.isEmpty() || cfg.huntTeam.isEmpty()) { Toasts.push("Pick the null team and a team to hunt.", Toasts.WARN); return; }
            VexLink.runUi("vexbot teamtargets " + cfg.nullTeam + " addteam " + cfg.huntTeam);
        });
        ui.button(c, f, "Clear targets", null, c2x + 12 + hw, row(6) - 8, hw, 18, 0, () -> { if (!cfg.nullTeam.isEmpty()) VexLink.runUi("vexbot teamtargets " + cfg.nullTeam + " clear"); });
        lab(c, f, "Chance of a special role", c2x, row(7) - 6 + 2);
        ui.button(c, f, CHANCES[chanSel].replace("chance", ""), null, c2x + 8, row(7) - 6 + 2, cw - 16, 18, 0, () -> chanSel = (chanSel + 1) % CHANCES.length);
        ui.button(c, f, "-", null, c2x + 8, row(8) - 8, 24, 18, 0, () -> chanVal = Math.max(0, chanVal - 5));
        Gfx.center(c, f, chanVal + "%", c2x + cw / 2, row(8) - 3, Theme.TEXT, false);
        ui.button(c, f, "+", null, c2x + cw - 32, row(8) - 8, 24, 18, 0, () -> chanVal = Math.min(100, chanVal + 5));
        ui.button(c, f, "Set it", null, c2x + 8, row(8) + 14, hw, 18, 0, () -> VexLink.runUi("vexbot null config " + CHANCES[chanSel] + " " + chanVal));
        ui.button(c, f, "Show settings", null, c2x + 12 + hw, row(8) + 14, hw, 18, 0, () -> VexLink.runUi("vexbot null config list"));

        // ---------- 3: items & chaos
        Gfx.card(c, f, c3x, top, cw, bh, "3  Null items", null);
        int iy = top + 24;
        ui.button(c, f, "Totem of Null", Icons.item("totem_of_undying"), c3x + 8, iy, cw - 16, 20, 1, () -> VexLink.runUi("vexbot null totemofnull"));
        iy += 30;
        Gfx.text(c, f, "Null rods (put in YOUR inventory)", c3x + 8, iy - 4, Theme.MUTED); iy += 8;
        Gfx.text(c, f, "Bots per throw", c3x + 8, iy, Theme.MUTED); iy += 9;
        stepper(c, f, c3x, iy, String.valueOf(cfg.rodCount), d -> cfg.rodCount = Math.max(1, Math.min(200, cfg.rodCount + d * (cfg.rodCount >= 20 ? 5 : 1)))); iy += 24;
        Gfx.text(c, f, "Portals", c3x + 8, iy, Theme.MUTED); iy += 9;
        stepper(c, f, c3x, iy, String.valueOf(cfg.rodPortals), d -> cfg.rodPortals = Math.max(1, Math.min(20, cfg.rodPortals + d))); iy += 24;
        ui.button(c, f, cfg.rodAim.equals("aim") ? "Aim at target: on" : "Aim at target: off", null, c3x + 8, iy, cw - 16, 18, cfg.rodAim.equals("aim") ? 2 : 0, () -> { cfg.rodAim = cfg.rodAim.equals("aim") ? "noaim" : "aim"; ConfigStore.save(); }); iy += 24;
        String[][] rods = {{"Pearl orbital rod", "pearlorbitalrod"}, {"Pearl cannon rod", "pearlcannonrod"}, {"Null portal rod", "nullportalrod"}};
        for (String[] r : rods) { ui.button(c, f, r[0], Icons.item("fishing_rod"), c3x + 8, iy, cw - 16, 18, 0, () -> VexLink.runUi(rodCmd(r[1]))); iy += 21; }
        iy += 4;
        Gfx.text(c, f, "Rods for a whole team (needs a kit)", c3x + 8, iy, Theme.MUTED); iy += 11;
        ui.button(c, f, cfg.rodKit.isEmpty() ? "Pick the kit..." : "Kit: " + cfg.rodKit, Icons.item("chest"), c3x + 8, iy, cw - 16, 18, cfg.rodKit.isEmpty() ? 1 : 0, () -> { EquipmentPage.openPicker(k -> { cfg.rodKit = k; ConfigStore.save(); }, "Null"); host.openTab("Equipment"); }); iy += 21;
        ui.button(c, f, "Team pearl orbital rod", Icons.item("fishing_rod"), c3x + 8, iy, cw - 16, 18, 0, () -> teamRod("teampearlorbital")); iy += 21;
        ui.button(c, f, "Team portal rod", Icons.item("fishing_rod"), c3x + 8, iy, cw - 16, 18, 0, () -> teamRod("teamportalrod")); iy += 25;
        ui.button(c, f, "Grief " + cfg.graSecs + "s", Icons.item("tnt"), c3x + 8, iy, hw, 18, 0, () -> VexLink.runUi("vexbot null grief " + cfg.graSecs + " " + cfg.graTnt + " " + cfg.graFire));
        ui.button(c, f, "Stop grief", null, c3x + 12 + hw, iy, hw, 18, 0, () -> VexLink.runUi("vexbot null grief stop"));
    }

    private String rodCmd(String rod) {
        ConfigStore.NullCfg c = n();
        return "vexbot null " + rod + " " + c.rodCount + " " + c.rodPortals + " " + c.rodAim;
    }

    private void teamRod(String cmd) {
        String t = n().nullTeam;
        if (t.isEmpty()) { Toasts.push("Pick the null team first (column 2).", Toasts.WARN); return; }
        if (n().rodKit.isEmpty()) { Toasts.push("Pick the kit for the rods first.", Toasts.WARN); return; }
        VexLink.runUi("vexbot " + cmd + " " + t + " " + n().rodKit + " " + n().rodCount);
    }
}
