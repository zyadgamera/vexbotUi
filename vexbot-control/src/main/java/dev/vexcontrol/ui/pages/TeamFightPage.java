package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Sequence;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/** Set up two teams, pick kits and styles, place them somewhere and let them fight. Players can be added next to the bots. */
public class TeamFightPage extends Page {
    private static final String[] STYLES = {"default", "safe", "defensive", "balanced", "aggressive", "adaptive"};
    private static final String[] LEVELS = {"", "easy", "medium", "hard", "expert", "perfect"};
    private static final String[] SIDES = {"Watch only", "I join Team A", "I join Team B"};
    private static String nameA = "red", nameB = "blue", cntA = "3", cntB = "3", friendsA = "", friendsB = "", kitA = "", kitB = "";
    private static String styleA = "aggressive", styleB = "aggressive", lvA = "", lvB = "", dist = "20";
    private static int placeIdx = -1, side = 0;
    private int cw;
    private static final Set<String> pa = new LinkedHashSet<>(), pb = new LinkedHashSet<>();
    private final ListView plist = new ListView(20);
    private static String joinAll(String typed, Set<String> set) { List<String> l = new ArrayList<>(); if (!typed.isEmpty()) l.add(typed); l.addAll(set); return String.join(" ", l); }

    @Override public int minHeight() { return 450; }

    @Override protected void init() {
        cw = (w - 8) / 2;
        field(x + 8, y + 54, cw - 16, 18, "Team name", nameA, v -> nameA = v.trim());
        field(x + 8, y + 78, 56, 18, "Bots", cntA, v -> cntA = v.trim());
        field(x + 70, y + 78, cw - 78, 18, "Friends to add (names, spaces between)", friendsA, v -> friendsA = v.trim());
        int bx = x + cw + 8;
        field(bx + 8, y + 54, cw - 16, 18, "Team name", nameB, v -> nameB = v.trim());
        field(bx + 8, y + 78, 56, 18, "Bots", cntB, v -> cntB = v.trim());
        field(bx + 70, y + 78, cw - 78, 18, "Friends to add (names, spaces between)", friendsB, v -> friendsB = v.trim());
        field(x + 200, y + 278, 50, 18, "Gap", dist, v -> dist = v.trim());
    }

    private static int num(String s, int def) { try { return Math.max(0, Math.min(50, Integer.parseInt(s.trim()))); } catch (Exception e) { return def; } }
    private static String next(String[] a, String cur) { int i = -1; for (int k = 0; k < a.length; k++) if (a[k].equals(cur)) i = k; return a[(i + 1) % a.length]; }

    private List<String> setup() {
        List<String> l = new ArrayList<>();
        l.add("vexbot team create " + nameA); l.add("vexbot team create " + nameB);
        l.add("vexbot team " + nameA + " allies remove " + nameB); l.add("vexbot team " + nameB + " allies remove " + nameA);
        for (int i = 0; i < num(cntA, 0); i++) l.add("vexbot team " + nameA + " spawn");
        for (int i = 0; i < num(cntB, 0); i++) l.add("vexbot team " + nameB + " spawn");
        String fa = joinAll(friendsA, pa), fb = joinAll(friendsB, pb);
        if (!fa.isEmpty()) l.add("vexbot team " + nameA + " members add " + fa);
        if (!fb.isEmpty()) l.add("vexbot team " + nameB + " members add " + fb);
        if (side == 1) l.add("vexbot team join " + nameA); else if (side == 2) l.add("vexbot team join " + nameB);
        return l;
    }

    private List<String> gear() {
        List<String> l = new ArrayList<>();
        if (!kitA.isEmpty()) l.add("vexbot team " + nameA + " kit " + kitA);
        if (!kitB.isEmpty()) l.add("vexbot team " + nameB + " kit " + kitB);
        String me = Mc.selfName();
        if (!kitA.isEmpty()) { for (String p : pa) l.add("vexbot givekit " + kitA + " " + p); if (side == 1 && !me.isEmpty()) l.add("vexbot givekit " + kitA + " " + me); }
        if (!kitB.isEmpty()) { for (String p : pb) l.add("vexbot givekit " + kitB + " " + p); if (side == 2 && !me.isEmpty()) l.add("vexbot givekit " + kitB + " " + me); }
        l.add("vexbot team " + nameA + " playstyle " + styleA); l.add("vexbot team " + nameB + " playstyle " + styleB);
        if (!lvA.isEmpty()) l.add("vexbot teamdifficulty " + nameA + " preset " + lvA);
        if (!lvB.isEmpty()) l.add("vexbot teamdifficulty " + nameB + " preset " + lvB);
        return l;
    }

    /** Teleport commands for both teams, or null with a toast when no position can be worked out. */
    private List<String> place() {
        var pl = Mc.client().player;
        if (pl == null) { Toasts.push("Join a world first.", Toasts.WARN); return null; }
        int px, py, pz; String name = "here";
        List<ConfigStore.Place> ps = ConfigStore.data.places;
        if (placeIdx >= 0 && placeIdx < ps.size()) {
            ConfigStore.Place p = ps.get(placeIdx); name = p.name;
            if (p.surface) { Toasts.push(p.name + " has no exact height. Go there first, then use 'Where I stand'.", Toasts.WARN); return null; }
            if (!p.dim.equals(Mc.currentDimension()) && !(p.dim.equals("overworld") && Mc.currentDimension().equals("overworld"))) { Toasts.push("You are in another dimension than " + p.name + ".", Toasts.WARN); return null; }
            px = p.x; py = p.y; pz = p.z;
        } else { px = (int) Math.floor(pl.getX()); py = (int) Math.floor(pl.getY()); pz = (int) Math.floor(pl.getZ()); }
        int half = Math.max(2, num(dist, 20) / 2);
        List<String> l = new ArrayList<>();
        l.add("vexbot team " + nameA + " tp " + (px - half) + " " + py + " " + pz);
        l.add("vexbot team " + nameB + " tp " + (px + half) + " " + py + " " + pz);
        return l;
    }

    private List<String> fight() {
        List<String> l = new ArrayList<>();
        l.add("vexbot team " + nameA + " playstyle " + styleA); l.add("vexbot team " + nameB + " playstyle " + styleB);
        l.add("vexbot movement unfreeze");
        return l;
    }

    private boolean valid() {
        if (nameA.isBlank() || nameB.isBlank() || nameA.equalsIgnoreCase(nameB) || nameA.contains(" ") || nameB.contains(" ")) { Toasts.push("Give both teams different one-word names.", Toasts.WARN); return false; }
        return true;
    }

    private void card(DrawContext c, TextRenderer f, int cx, String label, String name, String kit, String style, String lv, Runnable pickKit, Runnable cycleStyle, Runnable cycleLevel, Runnable clearKit) {
        Gfx.card(c, f, cx, y + 30, cw, 112, label, null);
        int bw = (cw - 20) / 2;
        ui.button(c, f, kit.isEmpty() ? "Pick a kit..." : "Kit: " + kit, Icons.item("chest"), cx + 8, y + 102, cw - 16 - (kit.isEmpty() ? 0 : 22), 18, 0, pickKit);
        if (!kit.isEmpty()) ui.button(c, f, "x", null, cx + cw - 26, y + 102, 18, 18, 0, clearKit);
        ui.button(c, f, "Style: " + style, Icons.item("iron_sword"), cx + 8, y + 122, bw, 18, 0, cycleStyle);
        ui.button(c, f, "Level: " + (lv.isEmpty() ? "default" : lv), Icons.item("experience_bottle"), cx + 12 + bw, y + 122, bw, 18, 0, cycleLevel);
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Team fight", "Spawn two teams, give kits, place them and let them fight");
        int bx = x + cw + 8;
        card(c, f, x, "Team A", nameA, kitA, styleA, lvA, () -> { EquipmentPage.openPicker(k -> kitA = k, "Arena"); host.openTab("Equipment"); }, () -> styleA = next(STYLES, styleA), () -> lvA = next(LEVELS, lvA), () -> kitA = "");
        card(c, f, bx, "Team B", nameB, kitB, styleB, lvB, () -> { EquipmentPage.openPicker(k -> kitB = k, "Arena"); host.openTab("Equipment"); }, () -> styleB = next(STYLES, styleB), () -> lvB = next(LEVELS, lvB), () -> kitB = "");
        // fields are drawn over the card top: labels
        Gfx.text(c, f, "Team name", x + 8, y + 44, Theme.MUTED); Gfx.text(c, f, "Team name", bx + 8, y + 44, Theme.MUTED);
        // arena + actions
        int py = y + 148;
        Gfx.card(c, f, x, py, w, 100, "Players on the teams (online now)", null);
        List<String> names = new ArrayList<>(Mc.onlinePlayerNames());
        String meName = Mc.selfName();
        names.remove(meName);
        if (names.isEmpty()) Gfx.fit(c, f, "No other players online. Bots fill the teams; type names above for friends who join later.", x + 8, py + 28, w - 16, Theme.MUTED);
        plist.render(ui, c, x + 6, py + 20, w - 12, 76, names.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            String n = names.get(i);
            Gfx.fit(cc, f, n, rx + 6, ry + 5, rw - 150, Theme.TEXT);
            ui.button(cc, f, "Team A", null, rx + rw - 140, ry + 1, 44, rh - 2, pa.contains(n) ? 2 : 0, () -> { pb.remove(n); if (!pa.remove(n)) pa.add(n); });
            ui.button(cc, f, "Team B", null, rx + rw - 92, ry + 1, 44, rh - 2, pb.contains(n) ? 2 : 0, () -> { pa.remove(n); if (!pb.remove(n)) pb.add(n); });
            ui.button(cc, f, "None", null, rx + rw - 44, ry + 1, 40, rh - 2, 0, () -> { pa.remove(n); pb.remove(n); });
        }, i -> {});
        int ay = y + 254;
        Gfx.card(c, f, x, ay, w, 60, "Where to fight", null);
        List<ConfigStore.Place> ps = ConfigStore.data.places;
        String place = placeIdx >= 0 && placeIdx < ps.size() ? ps.get(placeIdx).name : "Where I stand";
        ui.button(c, f, "Place: " + place, Icons.item("filled_map"), x + 8, ay + 22, 188, 18, 0, () -> { placeIdx++; if (placeIdx >= ps.size()) placeIdx = -1; });
        Gfx.text(c, f, "Gap", x + 202, ay + 6, Theme.MUTED);
        ui.button(c, f, SIDES[side], Icons.item("player_head"), x + 258, ay + 22, 140, 18, 0, () -> side = (side + 1) % SIDES.length);
        Gfx.fit(c, f, "Chosen kits go to the bots and to every player you put on a team. Places come from Arena > Places. The teams are put " + num(dist, 20) + " blocks apart.", x + 8, ay + 44, w - 16, Theme.MUTED);
        int by = ay + 70, bw = (w - 5 * 6) / 6;
        ui.button(c, f, "Do everything", Icons.item("nether_star"), x, by, w, 22, 1, () -> {
            if (!valid()) return;
            List<String> pl = place(); if (pl == null) return;
            Sequence.start(); Sequence.add(0, setup()); Sequence.add(80, gear()); Sequence.add(120, pl); Sequence.add(170, fight());
            Toasts.push("Setting up the fight, about 9 seconds...", Toasts.INFO);
        });
        by += 28;
        ui.button(c, f, "1 Spawn", null, x, by, bw, 20, 0, () -> { if (valid()) VexLink.queue(setup()); });
        ui.button(c, f, "2 Kits+style", null, x + (bw + 6), by, bw, 20, 0, () -> { if (valid()) VexLink.queue(gear()); });
        ui.button(c, f, "3 Place", null, x + 2 * (bw + 6), by, bw, 20, 0, () -> { if (valid()) { List<String> pl = place(); if (pl != null) VexLink.queue(pl); } });
        ui.button(c, f, "4 Fight!", Icons.item("iron_sword"), x + 3 * (bw + 6), by, bw, 20, 1, () -> { if (valid()) VexLink.queue(fight()); });
        ui.button(c, f, "Freeze all", Icons.item("blue_ice"), x + 4 * (bw + 6), by, bw, 20, 0, () -> { Sequence.cancel(); VexLink.runUi("vexbot movement freeze"); });
        ui.button(c, f, "Delete teams", Icons.item("barrier"), x + 5 * (bw + 6), by, bw, 20, 0, () -> { if (valid()) { VexLink.queue(List.of("vexbot team delete " + nameA + " confirm", "vexbot team delete " + nameB + " confirm")); } });
        Gfx.fit(c, f, "Teams that are not allies fight each other. Needs operator permission on the server.", x, by + 26, w, Theme.MUTED);
    }
}
