package dev.vexcontrol.ui.pages;

import dev.vexcontrol.arena.Arena;
import dev.vexcontrol.arena.Locations;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.*;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Saved locations (what you were looking at), used as battle arenas. Also a /locate biome finder. */
public class LocationsPage extends Page {
    private static final String[] OW = {"plains", "sunflower_plains", "forest", "birch_forest", "dark_forest", "flower_forest", "taiga", "snowy_taiga", "old_growth_pine_taiga",
        "snowy_plains", "ice_spikes", "desert", "savanna", "badlands", "jungle", "bamboo_jungle", "swamp", "mangrove_swamp", "meadow", "cherry_grove", "grove", "snowy_slopes",
        "jagged_peaks", "frozen_peaks", "stony_peaks", "windswept_hills", "beach", "stony_shore", "river", "frozen_river", "ocean", "deep_ocean", "warm_ocean", "frozen_ocean",
        "mushroom_fields", "lush_caves", "dripstone_caves", "deep_dark", "pale_garden"};
    private static final String[] NETHER = {"nether_wastes", "crimson_forest", "warped_forest", "soul_sand_valley", "basalt_deltas"};
    private static final String[] END = {"the_end", "end_highlands", "end_midlands", "small_end_islands", "end_barrens"};
    private static final String[] STRUCTS = {"#village", "ancient_city", "trial_chambers", "mansion", "monument", "pillager_outpost", "stronghold", "desert_pyramid", "jungle_pyramid", "igloo",
        "swamp_hut", "#shipwreck", "#ruined_portal", "#mineshaft", "trail_ruins", "buried_treasure", "fortress", "bastion_remnant", "end_city", "#ocean_ruin"};
    private static boolean structMode;

    private static String selId = "", biomeQ = "", confirmDel = "", newName = "";
    private final ListView lv = new ListView(46), bio = new ListView(18);
    private int lw, bodyY, rx, rw, detailH;

    @Override public int minHeight() { return 500; }

    private static List<ConfigStore.Place> places() { return ConfigStore.data.places; }

    private ConfigStore.Place selected() {
        for (ConfigStore.Place p : places()) if (p.id.equals(selId)) return p;
        if (!places().isEmpty()) { selId = places().get(0).id; return places().get(0); }
        return null;
    }

    private static String dimLabel(ConfigStore.Place p) { return Arena.label(p.dim); }

    @Override
    protected void init() {
        lw = Math.max(230, w * 38 / 100);
        bodyY = y + 30;
        rx = x + lw + 8; rw = w - lw - 8;
        field(x, bodyY, lw, 20, "Name for the new location (optional)", newName, v -> newName = v);
        ConfigStore.Place p = selected();
        int tw = thumbW(), th = tw * 9 / 16;
        detailH = th + 150;
        if (p != null) {
            int fx = rx + 8 + tw + 8, fw = rx + rw - 8 - fx;
            field(fx, bodyY + 24, fw, 18, "Name", p.name, v -> { p.name = v; ConfigStore.save(); });
            field(fx, bodyY + 62, fw, 18, "Notes", p.note, v -> { p.note = v; ConfigStore.save(); });
            field(fx, bodyY + 100, fw, 18, "Biome", p.biome, v -> { p.biome = v; ConfigStore.save(); });
            int cy = bodyY + 8 + th + 24, cw = (rw - 16 - 12) / 3;
            field(rx + 8, cy, cw, 18, "X", "" + p.x, v -> { try { p.x = Integer.parseInt(v.trim()); ConfigStore.save(); } catch (NumberFormatException ignored) {} });
            field(rx + 8 + cw + 6, cy, cw, 18, "Y", "" + p.y, v -> { try { p.y = Integer.parseInt(v.trim()); ConfigStore.save(); } catch (NumberFormatException ignored) {} });
            field(rx + 8 + 2 * (cw + 6), cy, cw, 18, "Z", "" + p.z, v -> { try { p.z = Integer.parseInt(v.trim()); ConfigStore.save(); } catch (NumberFormatException ignored) {} });
        }
        field(rx + 8, bodyY + detailH + 36, rw - 16 - 66, 18, structMode ? "Structure, e.g. ancient_city" : "Biome id, e.g. cherry_grove", biomeQ, v -> biomeQ = v);
    }

    private int thumbW() { return Math.max(110, Math.min(176, rw * 38 / 100)); }

    @Override
    protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Locations", "Save what you are looking at. Saved spots are also arenas.");
        ConfigStore.Data d = ConfigStore.data;
        // ---------------- left: list
        int bw = (lw - 6) * 62 / 100;
        ui.button(c, f, "Save my view", Icons.item("spyglass"), x, bodyY + 24, bw, 22, 1, () -> { Locations.saveView(newName); newName = ""; });
        ui.button(c, f, "Add blank", Icons.item("paper"), x + bw + 6, bodyY + 24, lw - bw - 6, 22, 0, () -> {
            ConfigStore.Place p = new ConfigStore.Place();
            p.name = newName.isBlank() ? "New location" : newName.trim(); newName = "";
            String dm = Mc.currentDimension(); p.dim = dm.equals("nether") || dm.equals("end") ? dm : "overworld";
            p.y = 64; d.places.add(p); selId = p.id; ConfigStore.save(); host.rebuild();
        });
        List<ConfigStore.Place> ps = places();
        int ly = bodyY + 52, lh = y + h - ly;
        if (ps.isEmpty()) {
            Gfx.fit(c, f, "No locations yet.", x + 4, ly + 6, lw - 8, Theme.MUTED);
            Gfx.fit(c, f, "Stand where you want to fight, aim the camera,", x + 4, ly + 20, lw - 8, Theme.MUTED);
            Gfx.fit(c, f, "then press Save my view.", x + 4, ly + 32, lw - 8, Theme.MUTED);
        }
        int selIdx = -1; for (int i = 0; i < ps.size(); i++) if (ps.get(i).id.equals(selId)) selIdx = i;
        lv.render(ui, c, x, ly, lw, lh, ps.size(), selIdx, (cc, i, rx0, ry, rw0, rh, sel, hov) -> {
            ConfigStore.Place p = ps.get(i);
            Identifier t = Locations.thumb(p);
            if (t != null) Locations.drawThumb(cc, t, rx0 + 5, ry + 6, 56, 32);
            else { Gfx.rrB(cc, rx0 + 5, ry + 6, 56, 32, 4, Theme.INPUT, Theme.BORDER); cc.drawItem(Icons.item(biomeIcon(p)), rx0 + 25, ry + 14); }
            Gfx.fit(cc, f, (p.fav ? "* " : "") + p.name, rx0 + 67, ry + 5, rw0 - 72, Theme.TEXT);
            Gfx.fit(cc, f, dimLabel(p) + (p.biome.isEmpty() ? "" : " - " + Locations.pretty(p.biome)), rx0 + 67, ry + 17, rw0 - 72, Theme.MUTED);
            boolean arena = d.arenaKind.equals("custom") && p.id.equals(d.arenaPlaceId);
            Gfx.fit(cc, f, (p.surface ? p.x + ", ~, " + p.z : p.x + ", " + p.y + ", " + p.z) + (arena ? "  ARENA" : ""), rx0 + 67, ry + 29, rw0 - 72, arena ? Theme.OK : Theme.MUTED);
        }, i -> { selId = ps.get(i).id; confirmDel = ""; host.rebuild(); });
        // ---------------- right: details
        ConfigStore.Place p = selected();
        int tw = thumbW(), th = tw * 9 / 16;
        Gfx.card(c, f, rx, bodyY, rw, detailH, p == null ? "No location selected" : "Location", null);
        if (p != null) drawDetail(c, f, p, tw, th, d);
        drawFinder(c, f);
    }

    private static String biomeIcon(ConfigStore.Place p) {
        String b = p.biome == null ? "" : p.biome;
        if (b.contains("desert") || b.contains("badlands")) return "sand";
        if (b.contains("snow") || b.contains("ice") || b.contains("frozen")) return "snowball";
        if (b.contains("jungle")) return "jungle_log";
        if (b.contains("swamp") || b.contains("mangrove")) return "lily_pad";
        if (b.contains("ocean") || b.contains("beach") || b.contains("river")) return "water_bucket";
        if (b.contains("cherry")) return "cherry_leaves";
        if (b.contains("cave") || b.contains("deep_dark")) return "deepslate";
        if (b.contains("mushroom")) return "red_mushroom";
        if (b.contains("forest") || b.contains("taiga") || b.contains("grove")) return "oak_log";
        if (b.contains("peak") || b.contains("hills") || b.contains("slopes")) return "stone";
        if (p.dim.equals("nether")) return "netherrack";
        if (p.dim.equals("end")) return "end_stone";
        return "grass_block";
    }

    private void drawDetail(DrawContext c, TextRenderer f, ConfigStore.Place p, int tw, int th, ConfigStore.Data d) {
        int tx = rx + 8, ty = bodyY + 22;
        Identifier t = Locations.thumb(p);
        if (t != null) Locations.drawThumb(c, t, tx, ty, tw, th);
        else {
            Gfx.rrB(c, tx, ty, tw, th, 5, Theme.INPUT, Theme.BORDER);
            c.drawItem(Icons.item(biomeIcon(p)), tx + tw / 2 - 8, ty + th / 2 - 14);
            Gfx.center(c, f, "No screenshot", tx + tw / 2, ty + th / 2 + 6, Theme.MUTED, false);
        }
        Gfx.outline(c, tx, ty, tw, th, Theme.BORDER);
        int fx = tx + tw + 8;
        Gfx.text(c, f, "Name", fx, bodyY + 24 - 11, Theme.MUTED);
        Gfx.text(c, f, "Notes", fx, bodyY + 62 - 11, Theme.MUTED);
        Gfx.text(c, f, "Biome", fx, bodyY + 100 - 11, Theme.MUTED);
        int cy = ty + th + 4;
        Gfx.text(c, f, "X                              Y                              Z", rx + 12, cy, Theme.MUTED);
        int by = bodyY + 8 + th + 24 + 24, bw3 = (rw - 16 - 12) / 3;
        ui.button(c, f, d.arenaKind.equals("custom") && p.id.equals(d.arenaPlaceId) ? "Is the arena" : "Use as arena", Icons.item("iron_sword"), rx + 8, by, bw3, 22, 1, () -> { Locations.useAsArena(p); host.rebuild(); });
        ui.button(c, f, "Go there", Icons.item("ender_pearl"), rx + 8 + bw3 + 6, by, bw3, 22, 0, () -> Locations.go(p));
        ui.button(c, f, "Re-save view", Icons.item("spyglass"), rx + 8 + 2 * (bw3 + 6), by, bw3, 22, 0, () -> Locations.updateFromView(p));
        by += 28;
        ui.button(c, f, "Dimension: " + dimLabel(p), Icons.item("compass"), rx + 8, by, bw3, 22, 0, () -> {
            int i = java.util.Arrays.asList(Arena.DIMS).indexOf(p.dim);
            p.dim = Arena.DIMS[(i + 1) % Arena.DIMS.length]; ConfigStore.save();
        });
        ui.button(c, f, p.surface ? "Y: find surface" : "Y: exact", Icons.item("ladder"), rx + 8 + bw3 + 6, by, bw3, 22, 0, () -> { p.surface = !p.surface; ConfigStore.save(); });
        ui.button(c, f, p.fav ? "Unfavourite" : "Favourite", Icons.item("nether_star"), rx + 8 + 2 * (bw3 + 6), by, bw3, 22, 0, () -> { p.fav = !p.fav; ConfigStore.save(); });
        by += 28;
        ui.button(c, f, "Copy /tp", Icons.item("paper"), rx + 8, by, bw3, 22, 0, () -> { Mc.copy("/" + (p.surface ? Arena.spread(p.dim, p.x, p.z, 24, "@s") : Arena.tpFacing(p.dim, p.x, p.y, p.z, p.yaw, p.pitch, "@s"))); Toasts.push("Copied", Toasts.OK); });
        ui.button(c, f, "Duplicate", Icons.item("book"), rx + 8 + bw3 + 6, by, bw3, 22, 0, () -> {
            ConfigStore.Place k = new ConfigStore.Place(); k.name = p.name + " copy"; k.dim = p.dim; k.x = p.x; k.y = p.y; k.z = p.z; k.yaw = p.yaw; k.pitch = p.pitch; k.biome = p.biome; k.note = p.note; k.surface = p.surface;
            ConfigStore.data.places.add(k); selId = k.id; ConfigStore.save(); host.rebuild();
        });
        boolean sure = confirmDel.equals(p.id);
        ui.button(c, f, sure ? "Click again" : "Delete", Icons.item("barrier"), rx + 8 + 2 * (bw3 + 6), by, bw3, 22, sure ? 1 : 0, () -> {
            if (confirmDel.equals(p.id)) { Locations.delete(p); confirmDel = ""; selId = ""; host.rebuild(); } else confirmDel = p.id;
        });
    }

    private void drawFinder(DrawContext c, TextRenderer f) {
        int fy = bodyY + detailH + 8, fh = y + h - fy;
        if (fh < 90) return;
        Gfx.card(c, f, rx, fy, rw, fh, structMode ? "Find a structure" : "Find a biome", "Uses /locate (needs operator). The result is saved as a location.");
        ui.button(c, f, "Biomes", null, rx + rw - 142, fy + 6, 66, 18, structMode ? 0 : 2, () -> { structMode = false; biomeQ = ""; host.rebuild(); });
        ui.button(c, f, "Structures", null, rx + rw - 72, fy + 6, 64, 18, structMode ? 2 : 0, () -> { structMode = true; biomeQ = ""; host.rebuild(); });
        ui.button(c, f, Locations.searching() ? "..." : "Find", Icons.item("compass"), rx + rw - 8 - 58, bodyY + detailH + 36, 58, 18, 1, () -> { if (structMode) Locations.findStructure(biomeQ); else Locations.findBiome(biomeQ); });
        String dm = Mc.currentDimension();
        String[] src = structMode ? STRUCTS : dm.equals("nether") ? NETHER : dm.equals("end") ? END : OW;
        String q = biomeQ.toLowerCase().replace(' ', '_');
        List<String> list = new ArrayList<>();
        for (String s : src) if (q.isEmpty() || s.contains(q)) list.add(s);
        int ly = bodyY + detailH + 60, lh = y + h - ly - 6;
        if (lh < 18) return;
        if (list.isEmpty()) Gfx.fit(c, f, "No match in the list. You can still type any biome id and press Find.", rx + 10, ly + 4, rw - 20, Theme.MUTED);
        bio.render(ui, c, rx + 8, ly, rw - 16, lh, list.size(), -1, (cc, i, x0, y0, w0, h0, sel, hov) -> {
            Gfx.fit(cc, f, Locations.pretty(list.get(i).replace("#", "")) + (list.get(i).startsWith("#") ? " (any kind)" : ""), x0 + 8, y0 + 4, w0 - 16, Theme.TEXT);
        }, i -> { biomeQ = list.get(i); host.rebuild(); });
    }

    @Override public boolean scrolled(double amount) { return false; }
}
