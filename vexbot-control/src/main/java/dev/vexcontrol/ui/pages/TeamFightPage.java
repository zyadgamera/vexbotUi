package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.ControlTeam;
import dev.vexcontrol.vex.Sequence;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/**
 * Team fight in four steps: 1 teams and who is in them (bots AND real players), 2 kits, 3 what each team may do, 4 place and start.
 * Starting runs a timed sequence: create teams, spawn bots, gear, teleport, read the members back, then give every
 * bot an explicit attack order against the other side so they really fight.
 */
public class TeamFightPage extends Page {
    private static final String[] STYLES = {"default", "safe", "defensive", "balanced", "aggressive", "adaptive"};
    private static final String[] LEVELS = {"", "easy", "medium", "hard", "expert", "perfect"};
    private static final String[] SIDES = {"I only watch", "I fight for Team A", "I fight for Team B"};
    private static final String[][] RULES = {{"autotarget", "Hunt on their own"}, {"targetbots", "Bots target bots"}, {"targetplayers", "Bots target players"},
        {"revengemode", "Hit back when hit"}, {"retreat", "Retreat to heal"}, {"usepotions", "Use potions"}};
    private static final int[] rule = new int[RULES.length];   // 0 leave as is, 1 on, 2 off
    private static int step = 0;
    private static String nameA = "red", nameB = "blue", cntA = "3", cntB = "3", kitA = "", kitB = "", fmA = "", fmB = "", dist = "20";
    private static String styleA = "aggressive", styleB = "aggressive", lvA = "", lvB = "";
    private static int placeIdx = -1, side = 0, abTeam = 0;
    private static boolean vanillaTeams = true;
    private static String abCachedQ = null;
    private static final List<dev.vexcontrol.vex.SettingDef> abCache = new ArrayList<>();
    private static String abQuery = "";
    private static final Map<String, Integer> abA = new LinkedHashMap<>(), abB = new LinkedHashMap<>();
    private final ListView abList = new ListView(24);
    private static final Set<String> asgA = new LinkedHashSet<>(), asgB = new LinkedHashSet<>();
    private int cw;
    private final ListView who = new ListView(22);

    @Override public int minHeight() { return 430; }

    @Override protected void init() {
        cw = (w - 8) / 2;
        int bx = x + cw + 8, y0 = y + 54;
        if (step == 0) {
            field(x + 60, y0 + 22, cw - 68, 18, "Team name (one word)", nameA, v -> nameA = v.trim());
            field(bx + 60, y0 + 22, cw - 68, 18, "Team name (one word)", nameB, v -> nameB = v.trim());
            field(x + cw - 8 - 50, y0 + 68, 50, 18, "0", cntA, v -> cntA = v.trim());
            field(bx + cw - 8 - 50, y0 + 68, 50, 18, "0", cntB, v -> cntB = v.trim());
        } else if (step == 1) {
            field(x + 8, y0 + 100, cw - 16, 18, "Formation shape (optional, e.g. circle)", fmA, v -> fmA = v.trim());
            field(bx + 8, y0 + 100, cw - 16, 18, "Formation shape (optional, e.g. circle)", fmB, v -> fmB = v.trim());
        } else if (step == 2) {
            field(x + 8, y0 + 24, cw - 16, 18, "Search abilities (e.g. mace, pearl, totem)", abQuery, v -> { abQuery = v; abList.scroll = 0; host.rebuild(); });
        } else field(x + 250, y0 + 24, 50, 18, "20", dist, v -> dist = v.trim());
    }

    private static int num(String s, int def) { try { return Math.max(0, Math.min(50, Integer.parseInt(s.trim()))); } catch (Exception e) { return def; } }
    private static String next(String[] a, String cur) { int i = -1; for (int k = 0; k < a.length; k++) if (a[k].equals(cur)) i = k; return a[(i + 1) % a.length]; }

    private boolean isBot(String n) { return VexState.bots.contains(n); }
    private int botsIn(boolean a) { int n = num(a ? cntA : cntB, 0); for (String p : (a ? asgA : asgB)) if (isBot(p)) n++; return n; }
    private List<String> humansIn(boolean a) {
        List<String> l = new ArrayList<>(); for (String p : (a ? asgA : asgB)) if (!isBot(p)) l.add(p);
        if (side == (a ? 1 : 2) && !Mc.selfName().isEmpty()) l.add(Mc.selfName());
        return l;
    }

    private boolean valid() {
        if (nameA.isBlank() || nameB.isBlank() || nameA.equalsIgnoreCase(nameB) || nameA.contains(" ") || nameB.contains(" ")) { Toasts.push("Give both teams different one-word names (step 1).", Toasts.WARN); return false; }
        if (botsIn(true) + botsIn(false) + humansIn(true).size() + humansIn(false).size() == 0) { Toasts.push("Nobody is on a team yet: spawn bots or put players on a team (step 1).", Toasts.WARN); return false; }
        return true;
    }

    // ------------------------------------------------------------ the fight
    private List<String> setup() {
        List<String> l = new ArrayList<>();
        l.add("vexbot teamcreate " + nameA); l.add("vexbot teamcreate " + nameB);
        l.add("vexbot teamalliance " + nameA + " remove " + nameB); l.add("vexbot teamalliance " + nameB + " remove " + nameA);
        if (vanillaTeams) for (int t = 0; t < 2; t++) {
            String vt = "vf_" + (t == 0 ? nameA : nameB);
            l.add("team add " + vt); l.add("team modify " + vt + " friendlyFire false"); l.add("team modify " + vt + " color " + (t == 0 ? "red" : "blue"));
        }
        for (int i = 0; i < RULES.length; i++) if (rule[i] != 0) l.add("vexbot settings " + RULES[i][0] + " " + (rule[i] == 1));
        return l;
    }

    private List<String> members() {
        List<String> l = new ArrayList<>();
        for (int i = 0; i < num(cntA, 0); i++) l.add("vexbot team " + nameA + " spawn");
        for (int i = 0; i < num(cntB, 0); i++) l.add("vexbot team " + nameB + " spawn");
        for (int t = 0; t < 2; t++) {
            boolean a = t == 0; String tn = a ? nameA : nameB;
            for (String p : (a ? asgA : asgB)) l.add("vexbot teamcreate " + tn + (isBot(p) ? " addbot " : " addplayer ") + p);
            if (side == (a ? 1 : 2) && !Mc.selfName().isEmpty()) l.add("vexbot teamcreate " + tn + " addplayer " + Mc.selfName());
            if (vanillaTeams) { List<String> hs = humansIn(a); if (!hs.isEmpty()) l.add("team join vf_" + tn + " " + String.join(" ", hs)); }
        }
        return l;
    }

    private List<String> gear() {
        List<String> l = new ArrayList<>();
        for (int t = 0; t < 2; t++) {
            boolean a = t == 0; String tn = a ? nameA : nameB, kit = a ? kitA : kitB, style = a ? styleA : styleB, lv = a ? lvA : lvB, fm = a ? fmA : fmB;
            boolean bots = botsIn(a) > 0;
            if (!kit.isEmpty()) {
                if (bots) l.add("vexbot teamgivekit " + tn + " " + kit);
                for (String p : humansIn(a)) l.add("vexbot givekit " + kit + " " + p);
            }
            if (!bots) continue;   // these only make sense for bots; VexBot complains about a team with no bots
            l.add("vexbot teamplaystyle " + tn + " " + style);
            if (!lv.isEmpty()) l.add("vexbot teamdifficulty " + tn + " preset " + lv);
            if (!fm.isEmpty()) l.add("vexbot team " + tn + " settings formation " + fm);
            for (var e : (a ? abA : abB).entrySet()) l.add("vexbot team " + tn + " settings " + e.getKey() + " " + (e.getValue() == 1));
        }
        return l;
    }

    private List<String> place() {
        var pl = Mc.client().player;
        if (pl == null) { Toasts.push("Join a world first.", Toasts.WARN); return null; }
        int px, py, pz;
        List<ConfigStore.Place> ps = ConfigStore.data.places;
        if (placeIdx >= 0 && placeIdx < ps.size()) {
            ConfigStore.Place p = ps.get(placeIdx);
            if (p.surface) { Toasts.push(p.name + " has no exact height. Go there first, then use 'Where I stand'.", Toasts.WARN); return null; }
            if (!p.dim.equals(Mc.currentDimension())) { Toasts.push("You are in another dimension than " + p.name + ".", Toasts.WARN); return null; }
            px = p.x; py = p.y; pz = p.z;
        } else { px = (int) Math.floor(pl.getX()); py = (int) Math.floor(pl.getY()); pz = (int) Math.floor(pl.getZ()); }
        int half = Math.max(2, num(dist, 20) / 2);
        List<String> out = new ArrayList<>();
        if (botsIn(true) > 0) out.add("vexbot teamtp " + nameA + " " + (px - half) + " " + py + " " + pz);
        if (botsIn(false) > 0) out.add("vexbot teamtp " + nameB + " " + (px + half) + " " + py + " " + pz);
        for (String p : humansIn(true)) out.add("tp " + p + " " + (px - half) + " " + py + " " + pz);
        for (String p : humansIn(false)) out.add("tp " + p + " " + (px + half) + " " + py + " " + pz);
        return out;
    }

    /** Orders every known bot to attack someone on the other side. */
    private void attackOrders() {
        List<String> a = new ArrayList<>(ControlTeam.members(nameA)), b = new ArrayList<>(ControlTeam.members(nameB));
        for (String s : asgA) if (VexState.bots.contains(s) && !a.contains(s)) a.add(s);
        for (String s : asgB) if (VexState.bots.contains(s) && !b.contains(s)) b.add(s);
        String me = Mc.selfName();
        List<String> pa = new ArrayList<>(), pb = new ArrayList<>();
        pa.addAll(humansIn(true)); pb.addAll(humansIn(false));
        List<String> out = new ArrayList<>();
        out.add("vexbot movement unfreeze");
        if (botsIn(true) > 0) out.add("vexbot teamtargets " + nameA + " addteam " + nameB);
        if (botsIn(false) > 0) out.add("vexbot teamtargets " + nameB + " addteam " + nameA);
        for (int i = 0; i < a.size(); i++) { String t = !b.isEmpty() ? b.get(i % b.size()) : !pb.isEmpty() ? pb.get(i % pb.size()) : ""; if (!t.isEmpty()) out.add("vexbot attack " + t + " " + a.get(i)); }
        for (int i = 0; i < b.size(); i++) { String t = !a.isEmpty() ? a.get(i % a.size()) : !pa.isEmpty() ? pa.get(i % pa.size()) : ""; if (!t.isEmpty()) out.add("vexbot attack " + t + " " + b.get(i)); }
        VexLink.queue(out);
        Toasts.push("Fight! " + (a.size() + pa.size()) + " vs " + (b.size() + pb.size()) + ".", Toasts.OK);
    }

    private void start() {
        if (!valid()) return;
        List<String> pl = place(); if (pl == null) return;
        Sequence.start();
        Sequence.add(0, setup());
        Sequence.add(30, members());
        Sequence.add(120, gear());
        Sequence.add(170, pl);
        Sequence.addTask(200, () -> ControlTeam.sync(nameA, ""));
        Sequence.addTask(245, () -> ControlTeam.sync(nameB, ""));
        Sequence.addTask(290, this::attackOrders);
        Toasts.push("Setting up the fight. About 15 seconds, then they attack.", Toasts.INFO);
    }

    // ------------------------------------------------------------ drawing
    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Team fight", "Teams (bots and real players), kits, abilities, then place and start");
        String[] sn = {"1  Teams", "2  Kits and rules", "3  Abilities", "4  Place and start"};
        int tw = (w - 12) / 4;
        for (int i = 0; i < 4; i++) { int k = i; ui.button(c, f, sn[i], null, x + i * (tw + 4), y + 28, tw, 20, step == i ? 2 : 0, () -> { step = k; host.rebuild(); }); }
        int y0 = y + 54, bx = x + cw + 8;
        if (step == 0) drawTeams(c, f, y0, bx);
        else if (step == 1) drawGear(c, f, y0, bx);
        else if (step == 2) drawAbilities(c, f, y0, bx);
        else drawStart(c, f, y0);
    }

    private void teamCard(DrawContext c, TextRenderer f, int cx, int y0, String label, int col, String name, java.util.function.Consumer<String> setName, boolean first) {
        Gfx.rrB(c, cx, y0, cw, h - 54 > 0 ? 96 : 96, 6, Theme.CARD, Theme.BORDER);
        Gfx.rr(c, cx, y0, 4, 96, 2, 0xFF000000 | col);
        Gfx.textS(c, f, label, cx + 10, y0 + 6, Theme.TEXT);
        Gfx.text(c, f, "Name", cx + 10, y0 + 27, Theme.MUTED);
        int bw = (cw - 20 - 8) / 3, by = y0 + 44;
        ui.button(c, f, "Red", Icons.item("red_banner"), cx + 8, by, bw, 18, 0, () -> { setName.accept("red"); host.rebuild(); });
        ui.button(c, f, "Blue", Icons.item("blue_banner"), cx + 12 + bw, by, bw, 18, 0, () -> { setName.accept("blue"); host.rebuild(); });
        List<String> ex = new ArrayList<>(VexState.teams.keySet());
        ui.button(c, f, "Existing >", Icons.item("white_banner"), cx + 16 + bw * 2, by, bw, 18, 0, () -> { if (ex.isEmpty()) { Toasts.push("No teams exist yet.", Toasts.INFO); return; } int i = ex.indexOf(name); setName.accept(ex.get((i + 1) % ex.size())); host.rebuild(); });
        Gfx.text(c, f, "Spawn new bots into it:", cx + 10, y0 + 72, Theme.MUTED);
    }

    private void drawTeams(DrawContext c, TextRenderer f, int y0, int bx) {
        teamCard(c, f, x, y0, "Team A", 0xFF4D6A, nameA, v -> nameA = v, true);
        teamCard(c, f, bx, y0, "Team B", 0x4D8AFF, nameB, v -> nameB = v, false);
        int ly = y0 + 126;
        int qw = (w - 16) / 3;
        ui.button(c, f, "Split online players evenly", Icons.item("player_head"), x, y0 + 100, qw, 20, 0, () -> splitPlayers());
        ui.button(c, f, "Clear assignments", Icons.item("barrier"), x + qw + 8, y0 + 100, qw, 20, 0, () -> { asgA.clear(); asgB.clear(); });
        ui.button(c, f, vanillaTeams ? "No friendly fire: ON" : "No friendly fire: OFF", Icons.item("shield"), x + 2 * (qw + 8), y0 + 100, qw, 20, vanillaTeams ? 2 : 0, () -> vanillaTeams = !vanillaTeams);
        Gfx.card(c, f, x, ly, w, h - (ly - y), "Put real players and bots on a team. No bots are needed: 2v2 with friends works.", null);
        List<String> names = new ArrayList<>(VexState.bots);
        String me = Mc.selfName();
        for (String p : Mc.onlinePlayerNames()) if (!names.contains(p) && !p.equals(me)) names.add(p);
        int nb = VexState.bots.size();
        if (names.isEmpty()) Gfx.fit(c, f, "No bots or other players online. Spawn bots above, or use Bots first.", x + 10, ly + 28, w - 20, Theme.MUTED);
        who.render(ui, c, x + 6, ly + 20, w - 12, h - (ly - y) - 26, names.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            String n = names.get(i); boolean bot = VexState.bots.contains(n);
            Gfx.fit(cc, f, n, rx + 6, ry + (rh - 8) / 2, rw - 220, Theme.TEXT);
            Gfx.text(cc, f, bot ? "bot" : "player", rx + rw - 210, ry + (rh - 8) / 2, Theme.MUTED);
            ui.button(cc, f, "A: " + f.trimToWidth(nameA, 40), null, rx + rw - 160, ry + 1, 74, rh - 2, asgA.contains(n) ? 2 : 0, () -> { asgB.remove(n); if (!asgA.remove(n)) asgA.add(n); });
            ui.button(cc, f, "B: " + f.trimToWidth(nameB, 40), null, rx + rw - 82, ry + 1, 74, rh - 2, asgB.contains(n) ? 2 : 0, () -> { asgA.remove(n); if (!asgB.remove(n)) asgB.add(n); });
        }, i -> {});
        Gfx.text(c, f, asgA.size() + " in A, " + asgB.size() + " in B", x + w - 110, ly + 8, Theme.MUTED);
    }

    private void splitPlayers() {
        List<String> ps = new ArrayList<>(); String me = Mc.selfName();
        for (String p : Mc.onlinePlayerNames()) if (!isBot(p) && !p.equals(me)) ps.add(p);
        asgA.clear(); asgB.clear(); side = 0;
        Collections.shuffle(ps);
        if (!me.isEmpty()) side = 1;
        for (int i = 0; i < ps.size(); i++) ((i + (me.isEmpty() ? 0 : 1)) % 2 == 0 ? asgA : asgB).add(ps.get(i));
        Toasts.push("Split: " + (asgA.size() + (side == 1 ? 1 : 0)) + " vs " + (asgB.size() + (side == 2 ? 1 : 0)) + " players. You are on A.", Toasts.INFO);
        host.rebuild();
    }

    private void drawAbilities(DrawContext c, TextRenderer f, int y0, int bx) {
        Map<String, Integer> m = abTeam == 0 ? abA : abB;
        String tn = abTeam == 0 ? nameA : nameB;
        int tw = (cw - 16) / 1;
        ui.button(c, f, "Editing: Team " + (abTeam == 0 ? "A" : "B") + " (" + tn + ")  - click to switch", Icons.item(abTeam == 0 ? "red_banner" : "blue_banner"), bx + 8, y0 + 24, cw - 16, 18, 1, () -> { abTeam = 1 - abTeam; host.rebuild(); });
        Gfx.text(c, f, "Each ability: leave (server value), ON or OFF for this team only. All optional.", x + 8, y0 + 4, Theme.MUTED);
        if (!abQuery.equals(abCachedQ) || abCache.isEmpty()) {
            abCachedQ = abQuery; abCache.clear();
            String q = abQuery.toLowerCase(Locale.ROOT);
            for (var d : dev.vexcontrol.vex.Catalog.settings()) if (d.kind().equals("bool") && (q.isEmpty() || (d.key() + " " + d.desc()).toLowerCase(Locale.ROOT).contains(q))) abCache.add(d);
        }
        List<dev.vexcontrol.vex.SettingDef> all = abCache;
        Gfx.card(c, f, x, y0 + 48, w, h - 48 - 54, all.size() + " abilities" + (m.isEmpty() ? "" : "  -  " + m.size() + " changed for this team"), null);
        abList.render(ui, c, x + 6, y0 + 70, w - 12, h - 48 - 54 - 28, all.size(), -1, (cc, i, rx, ry, rw, rh, sl, hv) -> {
            var d = all.get(i); Integer v = m.get(d.key());
            Gfx.fit(cc, f, d.key(), rx + 6, ry + 3, rw / 3 - 10, v == null ? Theme.TEXT : Theme.ACCENT_HI);
            Gfx.fit(cc, f, d.desc(), rx + 6, ry + 13, rw - 150, Theme.MUTED);
            ui.button(cc, f, "Leave", null, rx + rw - 140, ry + 3, 44, rh - 6, v == null ? 2 : 0, () -> m.remove(d.key()));
            ui.button(cc, f, "ON", null, rx + rw - 92, ry + 3, 40, rh - 6, v != null && v == 1 ? 2 : 0, () -> m.put(d.key(), 1));
            ui.button(cc, f, "OFF", null, rx + rw - 48, ry + 3, 42, rh - 6, v != null && v == 2 ? 2 : 0, () -> m.put(d.key(), 2));
        }, i -> {});
    }

    private void gearCard(DrawContext c, TextRenderer f, int cx, int y0, String label, int col, String kit, String style, String lv, Runnable pick, Runnable clear, Runnable cs, Runnable cl, String name) {
        Gfx.rrB(c, cx, y0, cw, 126, 6, Theme.CARD, Theme.BORDER);
        Gfx.rr(c, cx, y0, 4, 126, 2, 0xFF000000 | col);
        Gfx.textS(c, f, label + ": " + name, cx + 10, y0 + 6, Theme.TEXT);
        ui.button(c, f, kit.isEmpty() ? "Pick a server kit..." : "Kit: " + kit, Icons.item("chest"), cx + 8, y0 + 24, cw - 16 - (kit.isEmpty() ? 0 : 22), 20, kit.isEmpty() ? 1 : 0, pick);
        if (!kit.isEmpty()) ui.button(c, f, "x", null, cx + cw - 26, y0 + 24, 18, 20, 0, clear);
        int bw = (cw - 20) / 2;
        ui.button(c, f, "Style: " + style, Icons.item("iron_sword"), cx + 8, y0 + 50, bw, 18, 0, cs);
        ui.button(c, f, "Skill: " + (lv.isEmpty() ? "default" : lv), Icons.item("experience_bottle"), cx + 12 + bw, y0 + 50, bw, 18, 0, cl);
        Gfx.text(c, f, "Formation (optional)", cx + 10, y0 + 80, Theme.MUTED);
        ui.button(c, f, "Shapes >", null, cx + cw - 100, y0 + 76, 92, 14, 0, () -> {
            List<String> sh = dev.vexcontrol.vex.Suggest.get("vexbot team " + name + " settings formation ");
            if (sh.isEmpty()) { Toasts.push("The server listed no shapes. Type one in the box.", Toasts.INFO); return; }
            boolean a = name.equals(nameA); String cur = a ? fmA : fmB; int i = sh.indexOf(cur); String nx = sh.get((i + 1) % sh.size());
            if (a) fmA = nx; else fmB = nx; host.rebuild(); });
    }

    private void drawGear(DrawContext c, TextRenderer f, int y0, int bx) {
        gearCard(c, f, x, y0, "Team A", 0xFF4D6A, kitA, styleA, lvA, () -> { EquipmentPage.openPicker(k -> kitA = k, "Arena"); host.openTab("Equipment"); }, () -> kitA = "", () -> styleA = next(STYLES, styleA), () -> lvA = next(LEVELS, lvA), nameA);
        gearCard(c, f, bx, y0, "Team B", 0x4D8AFF, kitB, styleB, lvB, () -> { EquipmentPage.openPicker(k -> kitB = k, "Arena"); host.openTab("Equipment"); }, () -> kitB = "", () -> styleB = next(STYLES, styleB), () -> lvB = next(LEVELS, lvB), nameB);
        int ry = y0 + 132;
        Gfx.card(c, f, x, ry, w, 96, "Rules for the fight (apply to ALL bots on the server)", null);
        int cols = 3, bw = (w - 16 - (cols - 1) * 4) / cols;
        for (int i = 0; i < RULES.length; i++) {
            int k = i; String st = rule[i] == 0 ? "leave" : rule[i] == 1 ? "ON" : "OFF";
            ui.button(c, f, RULES[i][1] + ": " + st, null, x + 8 + (i % cols) * (bw + 4), ry + 24 + (i / cols) * 24, bw, 20, rule[i] == 1 ? 2 : 0, () -> rule[k] = (rule[k] + 1) % 3);
        }
        Gfx.fit(c, f, "Kits go to the bots (team kit) and to every real player you put on a team. 'leave' keeps the server's current setting.", x + 8, ry + 76, w - 16, Theme.MUTED);
    }

    private void drawStart(DrawContext c, TextRenderer f, int y0) {
        Gfx.card(c, f, x, y0, w, 96, "Where", null);
        List<ConfigStore.Place> ps = ConfigStore.data.places;
        String place = placeIdx >= 0 && placeIdx < ps.size() ? ps.get(placeIdx).name : "Where I stand";
        ui.button(c, f, "Place: " + place + "  (click to change)", Icons.item("filled_map"), x + 8, y0 + 22, 230, 20, 0, () -> { placeIdx++; if (placeIdx >= ps.size()) placeIdx = -1; });
        Gfx.text(c, f, "Blocks apart", x + 246 - 0, y0 + 8, Theme.MUTED);
        ui.button(c, f, SIDES[side], Icons.item("player_head"), x + 8, y0 + 48, 230, 20, 0, () -> side = (side + 1) % SIDES.length);
        Gfx.fit(c, f, "Teams are put " + num(dist, 20) + " blocks apart facing each other. Places come from Arena > Places.", x + 8, y0 + 76, w - 16, Theme.MUTED);
        int sy = y0 + 104;
        Gfx.card(c, f, x, sy, w, 112, "Summary", null);
        Gfx.fit(c, f, nameA + ": " + num(cntA, 0) + " new bots + " + (asgA.size() + (side == 1 ? 1 : 0)) + " assigned" + (kitA.isEmpty() ? "" : ", kit " + kitA) + ", " + styleA, x + 10, sy + 24, w - 20, Theme.TEXT);
        Gfx.fit(c, f, nameB + ": " + num(cntB, 0) + " new bots + " + (asgB.size() + (side == 2 ? 1 : 0)) + " assigned" + (kitB.isEmpty() ? "" : ", kit " + kitB) + ", " + styleB, x + 10, sy + 36, w - 20, Theme.TEXT);
        Gfx.fit(c, f, Sequence.running() ? "Setting up... (takes about 15 seconds)" : "Order: create teams, add bots and players, give kits, set abilities, teleport, then attack orders.", x + 10, sy + 50, w - 20, Sequence.running() ? Theme.WARN : Theme.MUTED);
        ui.button(c, f, "START THE FIGHT", Icons.item("nether_star"), x + 8, sy + 68, w - 16, 28, 1, this::start);
        int by = sy + 118, bw = (w - 12) / 3;
        ui.button(c, f, "Freeze everyone", Icons.item("blue_ice"), x, by, bw, 20, 0, () -> { Sequence.cancel(); VexLink.runUi("vexbot movement freeze"); });
        ui.button(c, f, "Send attack orders again", Icons.item("iron_sword"), x + bw + 6, by, bw, 20, 0, () -> { if (valid()) attackOrders(); });
        ui.button(c, f, "Delete both teams", Icons.item("barrier"), x + 2 * (bw + 6), by, bw, 20, 0, () -> { if (valid()) VexLink.queue(List.of("vexbot teamdelete " + nameA + " confirm", "vexbot teamdelete " + nameB + " confirm")); });
        Gfx.fit(c, f, "Needs operator permission. Teams that are not allies fight each other.", x, by + 26, w, Theme.MUTED);
    }

    @Override public boolean scrolled(double a) {
        if (step == 2) return abList.wheel(a, 85, h - 130);
        return step == 0 && who.wheel(a, VexState.bots.size() + Mc.onlinePlayerNames().size(), 100);
    }
}
