package dev.vexcontrol.ui.pages;

import dev.vexcontrol.arena.Arena;
import dev.vexcontrol.arena.CaveScanner;
import dev.vexcontrol.arena.DragonGuard;
import dev.vexcontrol.compat.Heads;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.config.ConfigStore.CaveRec;
import dev.vexcontrol.config.ConfigStore.Place;
import dev.vexcontrol.fight.FightRunner;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Smps;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/**
 * Where bots fight and how: The End (main / outer / custom / saved, never a dragon fight), custom coordinates in any
 * dimension, the automatic cave finder, and the battle setup (mode, SMP, bots, difficulty, kit, player participation).
 */
public class ArenaPage extends Page {
    private static String tab = "end";                 // end | custom | cave | battle
    private static String sx = "", sy = "", sz = "", placeName = "";
    private static int selCave = -1, selPlace = -1, shuffleSeed = 0;
    private static String battleSmp = "";
    private final ListView placesLv = new ListView(24), cavesLv = new ListView(32), botsLv = new ListView(22);
    private int lw, bodyY, bodyH;

    static final String[] MODES = {"1v1 Duel", "2v2", "5v5", "Team Deathmatch", "Free For All", "Survival Battle"};

    // ================================================================== shared API (used by SmpPage and battles)
    public static String arenaSummary() {
        ConfigStore.Data d = ConfigStore.data;
        switch (d.arenaKind) {
            case "cave": { CaveRec c = caveById(d.arenaPlaceId); return c == null ? "Cave: none selected" : "Cave " + c.rank + " at " + c.x + ", " + c.y + ", " + c.z; }
            case "custom": { Place p = placeById(d.arenaPlaceId); if (p != null) return p.name + " (" + Arena.label(p.dim) + " " + p.x + ", " + p.y + ", " + p.z + ")"; return Arena.label(d.customDim) + " " + d.customX + ", " + d.customY + ", " + d.customZ; }
            default:
                return switch (d.endZone) {
                    case "outer" -> "The End: outer islands (auto-located)";
                    case "custom" -> "The End: " + d.customX + ", " + d.customY + ", " + d.customZ;
                    case "saved" -> { Place p = placeById(d.arenaPlaceId); yield p == null ? "The End: saved spot (missing)" : "The End: " + p.name; }
                    default -> "The End: main island";
                };
        }
    }

    private static Place placeById(String id) { for (Place p : ConfigStore.data.places) if (p.id.equals(id)) return p; return null; }
    private static CaveRec caveById(String id) { for (CaveRec c : ConfigStore.data.caves) if (c.id.equals(id)) return c; return null; }

    /** The configured arena as a battle location, or null when nothing usable is selected. */
    public static FightRunner.Place currentPlace() {
        ConfigStore.Data d = ConfigStore.data;
        switch (d.arenaKind) {
            case "cave": { CaveRec c = caveById(d.arenaPlaceId); return c == null ? null : new FightRunner.Place(c.dim, c.x, c.y, c.z, "Cave " + c.rank, false, false); }
            case "custom": { Place p = placeById(d.arenaPlaceId); if (p != null) return new FightRunner.Place(p.dim, p.x, p.y, p.z, p.name, p.surface, false);
                return new FightRunner.Place(d.customDim, d.customX, d.customY, d.customZ, "Custom coordinates", false, false); }
            default:
                return switch (d.endZone) {
                    case "outer" -> new FightRunner.Place("end", 0, 0, 0, "Outer End island", true, true);
                    case "custom" -> new FightRunner.Place("end", d.customX, d.customY, d.customZ, "End custom spot", false, false);
                    case "saved" -> { Place p = placeById(d.arenaPlaceId); yield p == null ? null : new FightRunner.Place(p.dim, p.x, p.y, p.z, p.name, p.surface, false); }
                    default -> new FightRunner.Place("end", 0, 0, 0, "Main End island", true, false);
                };
        }
    }

    /** {botsOnSideA, botsOnSideB} for a mode, not counting you. */
    static int[] modeCounts(String mode, boolean player) {
        ConfigStore.Data d = ConfigStore.data;
        int p = player ? 1 : 0;
        return switch (mode) {
            case "1v1 Duel" -> player ? new int[]{0, 1} : new int[]{1, 1};
            case "2v2" -> new int[]{2 - p, 2};
            case "5v5" -> new int[]{5 - p, 5};
            case "Team Deathmatch" -> new int[]{Math.max(0, d.battleBotsA - p), d.battleBotsB};
            default -> new int[]{Math.max(2, d.battleBotsA), 0};   // FFA / Survival
        };
    }

    public static FightRunner.Plan planFor(List<Smps.Member> members, String mode, boolean player) {
        ConfigStore.Data d = ConfigStore.data;
        int[] n = modeCounts(mode, player);
        boolean teams = mode.equals("2v2") || mode.equals("5v5") || mode.equals("Team Deathmatch") || (mode.equals("1v1 Duel") && !player);
        List<FightRunner.Bot> bots = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            Smps.Member m = members.get(i);
            String team = teams ? (i < n[0] ? "VC_A" : "VC_B") : "";
            bots.add(new FightRunner.Bot(m.mc(), Smps.preset(Smps.resolveTier(m.tier(), d.fightDifficulty)), team));
        }
        return new FightRunner.Plan(currentPlace(), d.teleportPlayer, mode, bots, d.fightKit, d.fightStyle, player);
    }

    // ================================================================== page
    @Override
    protected void init() {
        ConfigStore.Data d = ConfigStore.data;
        if (sx.isEmpty() && sy.isEmpty() && sz.isEmpty()) { sx = "" + d.customX; sy = "" + d.customY; sz = "" + d.customZ; }
        lw = Math.max(300, w * 58 / 100);
        bodyY = y + 30; bodyH = h - 30 - 30;
        if (battleSmp.isEmpty()) battleSmp = d.fightSmp.isEmpty() ? Smps.all().get(0).id() : d.fightSmp;
        boolean coords = tab.equals("custom") || (tab.equals("end") && d.endZone.equals("custom"));
        if (coords) {
            int fy = tab.equals("custom") ? bodyY + 58 : bodyY + 154;
            int fw = (lw - 16) / 3;
            field(x, fy, fw, 20, "X", sx, v -> coordChanged(0, v));
            field(x + fw + 8, fy, fw, 20, "Y", sy, v -> coordChanged(1, v));
            field(x + 2 * (fw + 8), fy, fw, 20, "Z", sz, v -> coordChanged(2, v));
        }
        if (tab.equals("custom")) field(x, bodyY + 134, lw - 80, 20, "Name this location", placeName, v -> placeName = v);
        if (tab.equals("end") && d.endZone.equals("custom")) field(x, bodyY + 182, lw - 80, 20, "Name this spot", placeName, v -> placeName = v);
    }

    private void coordChanged(int axis, String v) {
        if (axis == 0) sx = v; else if (axis == 1) sy = v; else sz = v;
        try {
            ConfigStore.Data d = ConfigStore.data;
            d.customX = Integer.parseInt(sx.trim()); d.customY = Integer.parseInt(sy.trim()); d.customZ = Integer.parseInt(sz.trim());
            ConfigStore.save();
        } catch (NumberFormatException ignored) { /* validation message shows it */ }
    }

    private String coordError(String dim) {
        try { return Arena.validate(dim, Integer.parseInt(sx.trim()), Integer.parseInt(sy.trim()), Integer.parseInt(sz.trim())); }
        catch (NumberFormatException e) { return "X, Y and Z must be whole numbers."; }
    }

    @Override
    protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Arena", "Choose where your bots fight");
        String[] ids = {"end", "custom", "cave", "battle"}, labels = {"The End", "Coordinates", "Cave finder", "Battle"};
        int tw = Math.min(120, (Math.min(w, 520) - 12) / 4);
        for (int i = 0; i < 4; i++) {
            int idx = i;
            ui.button(c, f, labels[i], null, x + w - (4 - i) * (tw + 4), y + 2, tw, 22, tab.equals(ids[i]) ? 2 : 0, () -> { tab = ids[idx]; host.rebuild(); });
        }
        switch (tab) {
            case "custom" -> drawCustom(c, f);
            case "cave" -> drawCave(c, f);
            case "battle" -> drawBattle(c, f);
            default -> drawEnd(c, f);
        }
        // bottom strip: current arena, always visible
        int sy2 = y + h - 26;
        Gfx.rrB(c, x, sy2, w, 24, 6, Theme.PANEL, Theme.BORDER);
        Gfx.fit(c, f, "Arena: " + arenaSummary(), x + 10, sy2 + 8, w - 20, Theme.TEXT);
    }

    // ================================================================== The End
    private void drawEnd(DrawContext c, TextRenderer f) {
        ConfigStore.Data d = ConfigStore.data;
        Gfx.text(c, f, "Where in The End?", x, bodyY, Theme.MUTED);
        endZone(c, f, "main", "Main island", "The central island. Fight area is the end stone ring around the middle.", "end_stone", bodyY + 12);
        endZone(c, f, "outer", "Outer islands", "Finds the nearest End city island automatically when the battle starts.", "purpur_block", bodyY + 12 + 38);
        endZone(c, f, "custom", "Custom End coordinates", "Pick your own X, Y, Z in The End.", "compass", bodyY + 12 + 76);
        int listY;
        if (d.endZone.equals("custom")) {
            Gfx.text(c, f, "X / Y / Z", x, bodyY + 142, Theme.MUTED);
            String err = coordError("end");
            Gfx.fit(c, f, err == null ? "Looks valid" : err, x, bodyY + 178 - 14 + 0, lw - 90, err == null ? Theme.OK : Theme.BAD);
            ui.button(c, f, "Save", null, x + lw - 74, bodyY + 182, 74, 20, 0, () -> savePlace("end"));
            listY = bodyY + 210;
        } else listY = bodyY + 12 + 114 + 8;
        Gfx.text(c, f, "Saved End locations", x, listY, Theme.MUTED);
        List<Place> end = new ArrayList<>();
        for (Place p : d.places) if (p.dim.equals("end")) end.add(p);
        int lh = Math.max(24, y + h - 34 - (listY + 12));
        if (end.isEmpty()) Gfx.fit(c, f, "None yet. Choose custom coordinates and press Save.", x, listY + 14, lw, Theme.MUTED);
        else placesLv.render(ui, c, x, listY + 12, lw, lh, end.size(), -1, (cc, i, rx, ry, rw, rh, sel, hov) -> placeRow(cc, f, end.get(i), rx, ry, rw, rh, true), i -> {
            d.arenaKind = "end"; d.endZone = "saved"; d.arenaPlaceId = end.get(i).id; ConfigStore.save();
        });
        // dragon guard card
        int rx = x + lw + 12, rw = w - lw - 12;
        Gfx.rrB(c, rx, bodyY, rw, 150, 6, Theme.CARD, Theme.BORDER);
        Gfx.rr(c, rx + 8, bodyY + 8, 3, 10, 1, Theme.OK);
        Gfx.textS(c, f, "No Ender Dragon, ever", rx + 16, bodyY + 8, Theme.TEXT);
        int yy = bodyY + 24;
        for (String l : Gfx.wrap(f, "End battles are plain PvP. This mod never summons the dragon or End crystals, and blocks commands that would.", rw - 20)) { Gfx.text(c, f, l, rx + 10, yy, Theme.MUTED); yy += 11; }
        yy += 4;
        for (String l : Gfx.wrap(f, "A client mod cannot stop the SERVER from creating the vanilla dragon, so while you are in The End any dragon it sees is removed with /kill (operator needed). Always on.", rw - 20)) { Gfx.text(c, f, l, rx + 10, yy, Theme.MUTED); yy += 11; }
        boolean hot = DragonGuard.status.startsWith("Ender");
        Gfx.dot(c, rx + 10, bodyY + 136, 6, hot ? Theme.WARN : Theme.OK);
        Gfx.fit(c, f, DragonGuard.status, rx + 20, bodyY + 134, rw - 28, Theme.TEXT);
        ui.button(c, f, "Teleport me there", null, rx, bodyY + 158, rw, 22, 0, this::teleportMe);
        ui.button(c, f, "Teleport selected bots", null, rx, bodyY + 184, rw, 22, 0, this::teleportBots);
    }

    private void endZone(DrawContext c, TextRenderer f, String zone, String label, String desc, String icon, int yy) {
        ConfigStore.Data d = ConfigStore.data;
        boolean sel = d.arenaKind.equals("end") && d.endZone.equals(zone);
        boolean on = ui.over(x, yy, lw, 34);
        float t = ui.hover(yy * 31 + 7, on);
        Gfx.rrB(c, x, yy, lw, 34, 6, sel ? Theme.ACCENT_DK : Gfx.lerp(Theme.CARD, Theme.CARD2, t), sel ? Theme.ACCENT : Theme.BORDER);
        c.drawItem(Icons.item(icon), x + 8, yy + 9);
        Gfx.textS(c, f, label, x + 32, yy + 6, Theme.TEXT);
        Gfx.fit(c, f, desc, x + 32, yy + 18, lw - 40, Theme.MUTED);
        ui.hit(x, yy, lw, 34, () -> { d.arenaKind = "end"; d.endZone = zone; ConfigStore.save(); host.rebuild(); });
    }

    // ================================================================== custom coordinates
    private void drawCustom(DrawContext c, TextRenderer f) {
        ConfigStore.Data d = ConfigStore.data;
        Gfx.text(c, f, "Dimension", x, bodyY, Theme.MUTED);
        int bw = (lw - 8) / 3;
        for (int i = 0; i < 3; i++) {
            String dim = Arena.DIMS[i];
            ui.button(c, f, Arena.label(dim), null, x + i * (bw + 4), bodyY + 12, bw, 22, d.customDim.equals(dim) ? 2 : 0, () -> { d.customDim = dim; ConfigStore.save(); });
        }
        Gfx.text(c, f, "X / Y / Z", x, bodyY + 44, Theme.MUTED);
        String err = coordError(d.customDim);
        Gfx.fit(c, f, err == null ? "Looks valid" : err, x, bodyY + 84, lw, err == null ? Theme.OK : Theme.BAD);
        int b3 = (lw - 8) / 3;
        ui.button(c, f, "Use as arena", null, x, bodyY + 98, b3, 22, 1, () -> {
            String e = coordError(d.customDim);
            if (e != null) { Toasts.push(e, Toasts.BAD); return; }
            d.arenaKind = "custom"; d.arenaPlaceId = ""; ConfigStore.save(); Toasts.push("Arena set to custom coordinates.", Toasts.OK);
        });
        ui.button(c, f, "Teleport me", null, x + b3 + 4, bodyY + 98, b3, 22, 0, this::teleportMe);
        ui.button(c, f, "Teleport bots", null, x + 2 * (b3 + 4), bodyY + 98, b3, 22, 0, this::teleportBots);
        Gfx.text(c, f, "Saved locations", x, bodyY + 124 - 12 + 0, Theme.MUTED);
        ui.button(c, f, "Save", null, x + lw - 74, bodyY + 134, 74, 20, 0, () -> savePlace(d.customDim));
        int listY = bodyY + 160;
        List<Place> all = d.places;
        List<Place> sorted = new ArrayList<>(all);
        sorted.sort((a, b) -> Boolean.compare(b.fav, a.fav));
        int lh = Math.max(24, y + h - 34 - listY);
        if (sorted.isEmpty()) Gfx.fit(c, f, "No saved locations yet.", x, listY + 4, lw, Theme.MUTED);
        else placesLv.render(ui, c, x, listY, lw, lh, sorted.size(), -1, (cc, i, rx, ry, rw, rh, sel, hov) -> placeRow(cc, f, sorted.get(i), rx, ry, rw, rh, false), i -> {
            Place p = sorted.get(i);
            d.arenaKind = "custom"; d.arenaPlaceId = p.id; d.customDim = p.dim; d.customX = p.x; d.customY = p.y; d.customZ = p.z;
            sx = "" + p.x; sy = "" + p.y; sz = "" + p.z; placeName = p.name; selPlace = all.indexOf(p);
            ConfigStore.save(); host.rebuild();
        });
        botList(c, f, x + lw + 12, bodyY, w - lw - 12, bodyH);
    }

    private void placeRow(DrawContext c, TextRenderer f, Place p, int rx, int ry, int rw, int rh, boolean endOnly) {
        boolean used = ConfigStore.data.arenaPlaceId.equals(p.id);
        Gfx.fit(c, f, (p.fav ? "* " : "") + p.name, rx + 8, ry + 3, rw - 110, used ? Theme.OK : Theme.TEXT);
        Gfx.fit(c, f, (endOnly ? "" : Arena.label(p.dim) + " ") + p.x + ", " + p.y + ", " + p.z, rx + 8, ry + 12, rw - 110, Theme.MUTED);
        int bx = rx + rw - 16;
        mini(c, f, "x", bx, ry + 2, () -> { ConfigStore.data.places.remove(p); if (ConfigStore.data.arenaPlaceId.equals(p.id)) ConfigStore.data.arenaPlaceId = ""; ConfigStore.save(); host.rebuild(); }, Theme.BAD);
        mini(c, f, "r", bx - 16, ry + 2, () -> { if (placeName.isBlank()) { Toasts.push("Type the new name in the name box first.", Toasts.INFO); return; } p.name = placeName.trim(); ConfigStore.save(); }, Theme.TEXT);
        mini(c, f, "*", bx - 32, ry + 2, () -> { p.fav = !p.fav; ConfigStore.save(); }, p.fav ? Theme.WARN : Theme.TEXT);
    }

    private void mini(DrawContext c, TextRenderer f, String label, int bx, int by, Runnable r, int col) {
        boolean on = ui.over(bx, by, 14, 16);
        Gfx.rrB(c, bx, by, 14, 16, 4, on ? 0xFF3A3A3A : Theme.CARD2, Theme.BORDER);
        Gfx.center(c, f, label, bx + 7, by + 4, col, false);
        ui.hit(bx, by, 14, 16, r);
    }

    private void savePlace(String dim) {
        String e = coordError(dim);
        if (e != null) { Toasts.push(e, Toasts.BAD); return; }
        Place p = new Place();
        p.name = placeName.isBlank() ? Arena.label(dim) + " " + sx.trim() + "," + sy.trim() + "," + sz.trim() : placeName.trim();
        p.dim = dim; p.x = Integer.parseInt(sx.trim()); p.y = Integer.parseInt(sy.trim()); p.z = Integer.parseInt(sz.trim());
        ConfigStore.data.places.add(p); ConfigStore.save();
        Toasts.push("Saved " + p.name, Toasts.OK);
        host.rebuild();
    }

    private void botList(DrawContext c, TextRenderer f, int bx, int by, int bw, int bh) {
        Gfx.rrB(c, bx, by, bw, bh, 6, Theme.PANEL, Theme.BORDER);
        Gfx.textS(c, f, "Bots (" + BotSelection.current().size() + " selected)", bx + 8, by + 7, Theme.TEXT);
        ui.button(c, f, "All", null, bx + bw - 84, by + 3, 38, 18, 0, BotSelection::all);
        ui.button(c, f, "None", null, bx + bw - 42, by + 3, 38, 18, 0, BotSelection::none);
        List<String> bots = VexState.bots;
        if (bots.isEmpty()) { Gfx.fit(c, f, "No bots listed. Spawn some on the Bots page.", bx + 8, by + 30, bw - 16, Theme.MUTED); return; }
        botsLv.render(ui, c, bx + 4, by + 26, bw - 8, bh - 30, bots.size(), -1, (cc, i, rx, ry, rw, rh, sel, hov) -> {
            String b = bots.get(i);
            Gfx.rrB(cc, rx + 6, ry + 5, 10, 10, 3, BotSelection.has(b) ? Theme.ACCENT : Theme.INPUT, Theme.BORDER);
            Gfx.fit(cc, f, b, rx + 24, ry + 6, rw - 28, Theme.TEXT);
        }, i -> BotSelection.toggle(bots.get(i)));
    }

    // ================================================================== teleports
    private void teleportMe() {
        FightRunner.Place p = currentPlace();
        if (p == null) { Toasts.push("Pick an arena first.", Toasts.WARN); return; }
        if (p.locateEndCity()) { Toasts.push("Outer islands are located when a battle starts. Use the Battle tab.", Toasts.INFO); return; }
        String err = Arena.validate(p.dim(), p.x(), p.y(), p.z());
        if (err != null && !p.safeSurface()) { Toasts.push(err, Toasts.BAD); return; }
        VexLink.runUi(p.safeSurface() ? Arena.spread(p.dim(), p.x(), p.z(), 24, "@s") : Arena.tp(p.dim(), p.x(), p.y(), p.z(), "@s"));
    }

    private void teleportBots() {
        FightRunner.Place p = currentPlace();
        if (p == null || p.locateEndCity()) { Toasts.push("Pick a fixed arena first (not outer islands).", Toasts.WARN); return; }
        List<String> bots = BotSelection.current();
        if (bots.isEmpty()) bots = new ArrayList<>(VexState.bots);
        if (bots.isEmpty()) { Toasts.push("No bots to teleport.", Toasts.WARN); return; }
        String err = Arena.validate(p.dim(), p.x(), p.y(), p.z());
        if (err != null && !p.safeSurface()) { Toasts.push(err, Toasts.BAD); return; }
        List<String> cmds = new ArrayList<>();
        for (String b : bots) cmds.add(p.safeSurface() ? Arena.spread(p.dim(), p.x(), p.z(), 24, b) : Arena.tp(p.dim(), p.x(), p.y(), p.z(), b));
        VexLink.queue(cmds);
        Toasts.push("Teleporting " + bots.size() + " bot(s) (works where the server lets you move them).", Toasts.INFO);
    }

    // ================================================================== cave finder
    private void drawCave(DrawContext c, TextRenderer f) {
        ConfigStore.Data d = ConfigStore.data;
        boolean running = CaveScanner.running();
        ui.button(c, f, running ? "Cancel scan" : "Scan for massive caves", null, x, bodyY, 170, 22, running ? 0 : 1, () -> {
            if (CaveScanner.running()) CaveScanner.cancel(); else { CaveScanner.start(d.caveRadius, d.caveBudgetMs); selCave = -1; }
        });
        Gfx.fit(c, f, "Radius " + d.caveRadius + " chunks, " + d.caveBudgetMs + " ms/tick", x + 178, bodyY + 7, 180, Theme.MUTED);
        ui.button(c, f, "Limits", null, x + lw - 60, bodyY, 60, 22, 0, () -> host.openTab("Settings"));
        int py = bodyY + 28;
        Gfx.rr(c, x, py, lw, 8, 4, Theme.INPUT);
        Gfx.rr(c, x, py, Math.max(0, (int) (lw * CaveScanner.progress)), 8, 4, Theme.ACCENT);
        Gfx.fit(c, f, CaveScanner.status, x, py + 12, lw, Theme.MUTED);
        Gfx.fit(c, f, "Only chunks already loaded around you are read. Overworld only. Figures are estimates.", x, py + 24, lw, Theme.MUTED);
        int listY = py + 40, lh = Math.max(32, y + h - 34 - listY);
        List<CaveRec> caves = d.caves;
        if (caves.isEmpty()) Gfx.fit(c, f, "No caves yet. Stand in the Overworld and press Scan.", x, listY + 6, lw, Theme.MUTED);
        else cavesLv.render(ui, c, x, listY, lw, lh, caves.size(), selCave, (cc, i, rx, ry, rw, rh, sel, hov) -> {
            CaveRec cv = caves.get(i);
            int col = rankColor(cv.rank);
            Gfx.rrB(cc, rx + 5, ry + 5, 22, 20, 5, Theme.INPUT, col);
            Gfx.center(cc, f, cv.rank, rx + 16, ry + 11, col, true);
            Gfx.fit(cc, f, cv.x + ", " + cv.y + ", " + cv.z + (cv.saved ? "  (saved)" : ""), rx + 34, ry + 5, rw - 40, Theme.TEXT);
            Gfx.fit(cc, f, "~" + cv.volume / 1000 + "k blocks, " + cv.width + " wide, hazard " + CaveScanner.hazardLabel(cv.hazard), rx + 34, ry + 16, rw - 40, Theme.MUTED);
        }, i -> { selCave = i; CaveScanner.buildPreview(caves.get(i)); });
        // detail
        int rx = x + lw + 12, rw = w - lw - 12;
        Gfx.rrB(c, rx, bodyY, rw, bodyH, 6, Theme.PANEL, Theme.BORDER);
        if (selCave < 0 || selCave >= caves.size()) { Gfx.fit(c, f, "Select a cave to preview it.", rx + 10, bodyY + 10, rw - 20, Theme.MUTED); return; }
        CaveRec cv = caves.get(selCave);
        int col = rankColor(cv.rank);
        Gfx.textS(c, f, "Rank " + cv.rank + " - " + suitability(cv.rank), rx + 10, bodyY + 8, col);
        Gfx.text(c, f, "Coordinates: " + cv.x + ", " + cv.y + ", " + cv.z, rx + 10, bodyY + 22, Theme.TEXT);
        Gfx.text(c, f, "Usable volume: ~" + cv.volume + " blocks (est.)", rx + 10, bodyY + 33, Theme.TEXT);
        Gfx.text(c, f, "Vertical clearance: ~" + cv.clearance + "   Width: ~" + cv.width, rx + 10, bodyY + 44, Theme.TEXT);
        Gfx.text(c, f, "Hazard: " + CaveScanner.hazardLabel(cv.hazard), rx + 10, bodyY + 55, cv.hazard >= 2 ? Theme.WARN : Theme.OK);
        int cell = Math.max(3, Math.min(6, (rw - 20) / 24));
        if (cv.preview != null) {
            Gfx.rr(c, rx + 10, bodyY + 70, cv.pw * cell, cv.ph * cell, 3, Theme.INPUT);
            for (int gz = 0; gz < cv.ph; gz++) for (int gx = 0; gx < cv.pw; gx++) {
                int v = cv.preview[gz * cv.pw + gx] & 255;
                if (v > 0) c.fill(rx + 10 + gx * cell, bodyY + 70 + gz * cell, rx + 10 + (gx + 1) * cell, bodyY + 70 + (gz + 1) * cell, Gfx.lerp(Theme.CARD2, col, v / 255f));
            }
            Gfx.text(c, f, "Top-down openness (darker = more rock)", rx + 10, bodyY + 74 + cv.ph * cell, Theme.MUTED);
        } else Gfx.fit(c, f, "Preview is only available for caves found this session.", rx + 10, bodyY + 72, rw - 20, Theme.MUTED);
        int by = bodyY + bodyH - 4 * 24 - 4;
        ui.button(c, f, "Use as arena", null, rx + 10, by, rw - 20, 20, 1, () -> { d.arenaKind = "cave"; d.arenaPlaceId = cv.id; ConfigStore.save(); Toasts.push("Arena set to cave " + cv.rank + ".", Toasts.OK); });
        ui.button(c, f, cv.saved ? "Unsave" : "Save cave", null, rx + 10, by + 24, rw - 20, 20, 0, () -> { cv.saved = !cv.saved; ConfigStore.save(); });
        ui.button(c, f, "Teleport me", null, rx + 10, by + 48, rw - 20, 20, 0, () -> {
            String e = Arena.validate(cv.dim, cv.x, cv.y, cv.z);
            if (e != null) Toasts.push(e, Toasts.BAD); else VexLink.runUi(Arena.tp(cv.dim, cv.x, cv.y, cv.z, "@s"));
        });
        ui.button(c, f, "Remove from list", null, rx + 10, by + 72, rw - 20, 20, 0, () -> { d.caves.remove(cv); if (d.arenaPlaceId.equals(cv.id)) d.arenaPlaceId = ""; selCave = -1; ConfigStore.save(); });
    }

    private static int rankColor(String r) { return switch (r) { case "S" -> 0xFFFFD36B; case "A" -> Theme.ACCENT_HI; case "B" -> Theme.INFO; default -> Theme.MUTED; }; }
    private static String suitability(String r) { return switch (r) { case "S" -> "Excellent arena"; case "A" -> "Great arena"; case "B" -> "Good arena"; default -> "Small arena"; }; }

    // ================================================================== battle
    private List<Smps.Member> pickMembers(Smps.Smp smp, int total) {
        List<Smps.Member> pool = new ArrayList<>();
        for (Smps.Member m : Smps.members(smp)) if (m.hasUsername()) pool.add(m);
        pool.sort((a, b) -> b.tier() != a.tier() ? Integer.compare(b.tier(), a.tier()) : a.name().compareToIgnoreCase(b.name()));
        if (shuffleSeed != 0) Collections.shuffle(pool, new Random(shuffleSeed));
        return new ArrayList<>(pool.subList(0, Math.min(total, pool.size())));
    }

    private void drawBattle(DrawContext c, TextRenderer f) {
        ConfigStore.Data d = ConfigStore.data;
        Gfx.text(c, f, "Battle mode", x, bodyY, Theme.MUTED);
        int bw = (lw - 8) / 3;
        for (int i = 0; i < MODES.length; i++) {
            String m = MODES[i];
            ui.button(c, f, m, null, x + (i % 3) * (bw + 4), bodyY + 12 + (i / 3) * 24, bw, 20, d.battleMode.equals(m) ? 2 : 0, () -> { d.battleMode = m; ConfigStore.save(); });
        }
        boolean exp = !d.battleMode.equals("1v1 Duel");
        Gfx.fit(c, f, exp ? "Experimental: bot-vs-bot orders depend on your VexBot version." : "Duel vs one bot: the proven flow.", x, bodyY + 62, lw, exp ? Theme.WARN : Theme.MUTED);
        int yy = bodyY + 78;
        // player participation
        boolean pl = d.playerFights;
        Gfx.rrB(c, x, yy, 12, 12, 3, pl ? Theme.ACCENT : Theme.INPUT, Theme.BORDER);
        Gfx.text(c, f, "I take part in the fight", x + 18, yy + 2, Theme.TEXT);
        ui.hit(x, yy - 2, 200, 16, () -> { d.playerFights = !d.playerFights; ConfigStore.save(); });
        Gfx.rrB(c, x + 210, yy, 12, 12, 3, d.teleportPlayer ? Theme.ACCENT : Theme.INPUT, Theme.BORDER);
        Gfx.text(c, f, "Teleport me to the arena", x + 228, yy + 2, Theme.TEXT);
        ui.hit(x + 208, yy - 2, 200, 16, () -> { d.teleportPlayer = !d.teleportPlayer; ConfigStore.save(); });
        yy += 22;
        if (d.battleMode.equals("Team Deathmatch") || d.battleMode.equals("Free For All") || d.battleMode.equals("Survival Battle")) {
            boolean two = d.battleMode.equals("Team Deathmatch");
            Gfx.text(c, f, two ? "Team A / Team B size (includes you if you take part)" : "Number of bots", x, yy, Theme.MUTED);
            stepper(c, f, x, yy + 12, "A", d.battleBotsA, v -> d.battleBotsA = v);
            if (two) stepper(c, f, x + 120, yy + 12, "B", d.battleBotsB, v -> d.battleBotsB = v);
            yy += 38;
        }
        Gfx.text(c, f, "SMP profile", x, yy, Theme.MUTED);
        Smps.Smp smp = Smps.byId(battleSmp);
        ui.button(c, f, smp.name(), Icons.item(smp.icon()), x, yy + 12, lw, 22, 0, () -> {
            List<Smps.Smp> all = Smps.all();
            int i = all.indexOf(Smps.byId(battleSmp));
            battleSmp = all.get((i + 1) % all.size()).id(); shuffleSeed = 0; d.fightSmp = battleSmp; ConfigStore.save();
        });
        yy += 42;
        Gfx.text(c, f, "Difficulty", x, yy, Theme.MUTED);
        int dw = (lw - 12) / 4;
        for (int i = 0; i < Smps.DIFFS.length; i++) {
            String df = Smps.DIFFS[i];
            ui.button(c, f, df, null, x + i * (dw + 4), yy + 12, dw, 20, d.fightDifficulty.equals(df) ? 2 : 0, () -> { d.fightDifficulty = df; ConfigStore.save(); });
        }
        yy += 40;
        Gfx.text(c, f, "Kit (saved VexBot kit)", x, yy, Theme.MUTED);
        List<String> kits = new ArrayList<>(d.kits.keySet());
        ui.button(c, f, d.fightKit.isBlank() ? "No kit (bots keep what they have)" : d.fightKit, null, x, yy + 12, lw - 54, 20, 0, () -> {
            if (kits.isEmpty()) { Toasts.push("No saved kits yet. Build one in Equipment.", Toasts.INFO); return; }
            int i = kits.indexOf(d.fightKit); d.fightKit = i + 1 >= kits.size() ? "" : kits.get(i + 1); ConfigStore.save();
        });
        ui.button(c, f, "Clear", null, x + lw - 50, yy + 12, 50, 20, 0, () -> { d.fightKit = ""; ConfigStore.save(); });
        // right: who fights, start/stop
        int rx = x + lw + 12, rw = w - lw - 12;
        Gfx.rrB(c, rx, bodyY, rw, bodyH, 6, Theme.PANEL, Theme.BORDER);
        int[] n = modeCounts(d.battleMode, d.playerFights);
        int total = n[0] + n[1];
        List<Smps.Member> picks = pickMembers(smp, total);
        Gfx.textS(c, f, "Fighters from " + smp.name(), rx + 8, bodyY + 7, Theme.TEXT);
        ui.button(c, f, "Shuffle", null, rx + rw - 62, bodyY + 3, 56, 18, 0, () -> shuffleSeed = (int) (System.nanoTime() & 0x7FFFFFFF) | 1);
        int ry = bodyY + 26;
        for (int i = 0; i < picks.size() && ry + 18 < bodyY + bodyH - 90; i++) {
            Smps.Member m = picks.get(i);
            Heads.draw(c, f, m.mc(), rx + 8, ry, 14);
            String side = d.battleMode.equals("Free For All") || d.battleMode.equals("Survival Battle") ? "" : (n[0] > 0 && i < n[0] ? "[A] " : "[B] ");
            Gfx.fit(c, f, side + m.name() + "  (" + Smps.TIER_NAMES[Smps.resolveTier(m.tier(), d.fightDifficulty)] + ")", rx + 28, ry + 3, rw - 36, Theme.TEXT);
            ry += 17;
        }
        if (picks.size() < total) Gfx.fit(c, f, "Only " + picks.size() + " of " + total + " members have valid usernames. Add or fix members on the SMP page.", rx + 8, ry + 2, rw - 16, Theme.WARN);
        int by = bodyY + bodyH - 84;
        Gfx.fit(c, f, d.battleMode + " - " + (currentPlace() == null ? "no arena selected" : currentPlace().label()), rx + 8, by, rw - 16, Theme.MUTED);
        boolean busy = FightRunner.busy();
        ui.button(c, f, busy ? "Setting up..." : "Start battle", null, rx + 8, by + 14, rw - 16, 24, 1, () -> {
            if (busy) return;
            if (currentPlace() == null) { Toasts.push("Pick an arena first.", Toasts.WARN); return; }
            if (picks.isEmpty()) { Toasts.push("No members with valid usernames for this SMP.", Toasts.WARN); return; }
            FightRunner.start(planFor(picks, d.battleMode, d.playerFights));
            if (FightRunner.busy()) { Toasts.push("Battle setup started.", Toasts.OK); ControlScreen.afterCommand(); }
            else Toasts.push(FightRunner.status, Toasts.BAD);
        });
        ui.button(c, f, "Stop battle (remove its bots)", null, rx + 8, by + 42, rw - 16, 20, 0, FightRunner::stop);
        Gfx.fit(c, f, FightRunner.status, rx + 8, by + 68, rw - 16, Theme.MUTED);
    }

    private void stepper(DrawContext c, TextRenderer f, int sxp, int syp, String label, int v, java.util.function.IntConsumer set) {
        Gfx.text(c, f, label, sxp, syp + 6, Theme.TEXT);
        ui.button(c, f, "-", null, sxp + 14, syp, 22, 20, 0, () -> { set.accept(Math.max(1, v - 1)); ConfigStore.save(); });
        Gfx.center(c, f, "" + v, sxp + 52, syp + 6, Theme.TEXT, false);
        ui.button(c, f, "+", null, sxp + 68, syp, 22, 20, 0, () -> { set.accept(Math.min(10, v + 1)); ConfigStore.save(); });
    }

    @Override
    public boolean scrolled(double amount) {
        if (tab.equals("cave")) return cavesLv.wheel(amount, ConfigStore.data.caves.size(), 120);
        return placesLv.wheel(amount, ConfigStore.data.places.size(), 100) || botsLv.wheel(amount, VexState.bots.size(), 100);
    }
}
