package dev.vexcontrol.ui.pages;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.config.ConfigStore.Kit;
import dev.vexcontrol.config.ConfigStore.SlotItem;
import dev.vexcontrol.kit.KitData;
import dev.vexcontrol.kit.KitData.Ench;
import dev.vexcontrol.kit.KitData.ItemDef;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;

import java.util.*;

/** Visual kit editor: click a slot, pick an item, tune enchants with +/- or presets, apply to a bot. */
public class KitPage extends Page {
    private static Kit draft = new Kit();
    /** Starts a fresh, empty kit draft with this name (used by SMP kit shortcuts). */
    public static void startDraft(String name) { draft = new Kit(); draft.name = name; }
    private static String selected = "hotbar.0", cat = "All", pq = "", target = "";
    private static boolean confirmSelf = false;
    private final ListView pickLv = new ListView(22), enchLv = new ListView(18);
    private int pickScroll = 0, lw, pw, rw, lx, px, rx, cs, kitY;
    private String hoverName = "";

    private void geometry() {
        lw = Math.min(270, Math.max(190, w * 34 / 100)); pw = Math.max(200, w * 30 / 100); rw = w - lw - pw - 12;
        lx = x; px = x + lw + 6; rx = px + pw + 6;
        cs = Math.max(16, Math.min(24, (lw - 10) / 9 - 2));
        kitY = y + 30 + (cs + 2) + 10 + 3 * (cs + 2) + 6 + cs + 8;
    }

    private static int defaultCount(ItemDef d) {
        return switch (d.mcId()) { case "arrow", "spectral_arrow", "cobblestone", "obsidian" -> 64;
            case "ender_pearl", "cobweb", "glowstone", "end_crystal", "tnt", "respawn_anchor", "firework_rocket", "wind_charge", "golden_apple", "cooked_beef", "golden_carrot", "cooked_porkchop" -> 16;
            default -> 1; };
    }

    private List<ItemDef> filtered() {
        List<ItemDef> out = new ArrayList<>(); String q = pq.toLowerCase(Locale.ROOT);
        for (ItemDef d : KitData.ITEMS) {
            if (!cat.equals("All") && !d.cat().equals(cat)) continue;
            if (!q.isEmpty() && !d.name().toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(d);
        }
        return out;
    }

    @Override protected void init() {
        geometry();
        field(lx + 8, kitY + 12, lw - 16, 18, "Kit name", draft.name, v -> draft.name = v);
        field(px + 8, y + 6 + 44 + 6, pw - 16, 18, "Search items...", pq, v -> { pq = v; pickLv.scroll = 0; });
        field(rx + 8, y + h - 70, rw - 16 - 22, 18, "Bot name (or @s)", target, v -> target = v);
    }

    private String firstFreeHotbar() { for (int i = 0; i < 9; i++) if (!draft.slots.containsKey("hotbar." + i)) return "hotbar." + i; return "hotbar.0"; }

    private void place(ItemDef d) {
        int es = KitData.equipSlotFor(d);
        String slot = es >= 0 ? KitData.SLOTS_EQUIP[es] : selected;
        if (es < 0 && slot.startsWith("armor.")) slot = firstFreeHotbar();
        SlotItem it = new SlotItem(); it.key = d.key(); it.count = defaultCount(d);
        draft.slots.put(slot, it); selected = slot;
    }

    private static Kit copy(Kit k) {
        Kit n = new Kit(); n.name = k.name;
        for (var e : k.slots.entrySet()) { SlotItem s = new SlotItem(); s.key = e.getValue().key; s.count = e.getValue().count; s.ench = new LinkedHashMap<>(e.getValue().ench); n.slots.put(e.getKey(), s); }
        return n;
    }

    private void slot(DrawContext c, TextRenderer f, String slot, int sx, int sy, String hint) {
        boolean s = slot.equals(selected), hov = ui.over(sx, sy, cs, cs);
        Gfx.rrB(c, sx, sy, cs, cs, 4, s ? Theme.ACCENT_DK : hov ? Theme.CARD2 : Theme.INPUT, s ? Theme.ACCENT : Theme.BORDER);
        SlotItem it = draft.slots.get(slot); ItemDef d = it == null ? null : KitData.def(it.key);
        if (d != null) {
            c.drawItem(Icons.forDef(d.mcId(), d.comp()), sx + (cs - 16) / 2, sy + (cs - 16) / 2);
            if (!it.ench.isEmpty()) Gfx.dot(c, sx + cs - 6, sy + 2, 4, Theme.ACCENT_HI);
            if (it.count > 1) { String t = String.valueOf(it.count); c.drawText(f, t, sx + cs - f.getWidth(t) - 1, sy + cs - 9, 0xFFFFFFFF, true); }
        } else if (hint != null) Gfx.center(c, f, hint, sx + cs / 2, sy + (cs - 8) / 2, 0xFF555555, false);
        ui.hit(sx, sy, cs, cs, () -> selected = slot);
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font(); geometry();
        // ---------- left: slots
        Gfx.rrB(c, lx, y + 4, lw, h - 4, 6, Theme.CARD, Theme.BORDER);
        Gfx.textS(c, f, "Kit slots", lx + 10, y + 10, Theme.TEXT);
        int sy = y + 30;
        for (int i = 0; i < 5; i++) slot(c, f, KitData.SLOTS_EQUIP[i], lx + 8 + i * (cs + 2), sy, KitData.EQUIP_NAMES[i].substring(0, 1));
        Gfx.text(c, f, "armor + offhand", lx + 8 + 5 * (cs + 2) + 4, sy + (cs - 8) / 2, Theme.MUTED);
        int iy = sy + cs + 12;
        for (int r = 0; r < 3; r++) for (int col = 0; col < 9; col++) slot(c, f, "inventory." + (r * 9 + col), lx + 8 + col * (cs + 2), iy + r * (cs + 2), null);
        int hy = iy + 3 * (cs + 2) + 6;
        for (int col = 0; col < 9; col++) slot(c, f, "hotbar." + col, lx + 8 + col * (cs + 2), hy, String.valueOf(col + 1));
        Gfx.text(c, f, "Kit name", lx + 10, kitY + 2, Theme.MUTED);
        int bw = (lw - 16 - 6) / 4, by = kitY + 36;
        ui.button(c, f, "Save", null, lx + 8, by, bw, 20, 1, () -> { if (draft.name.isBlank()) { Mc.chat("Give the kit a name first."); return; } ConfigStore.data.kits.put(draft.name.trim(), copy(draft)); ConfigStore.save(); });
        ui.button(c, f, "Load", null, lx + 10 + bw, by, bw, 20, 0, () -> {
            List<String> k = new ArrayList<>(ConfigStore.data.kits.keySet()); if (k.isEmpty()) return;
            int i = k.indexOf(draft.name); draft = copy(ConfigStore.data.kits.get(k.get((i + 1) % k.size()))); draft.name = k.get((i + 1) % k.size()); host.rebuild();
        });
        ui.button(c, f, "New", null, lx + 12 + bw * 2, by, bw, 20, 0, () -> { draft = new Kit(); selected = "hotbar.0"; host.rebuild(); });
        ui.button(c, f, "Delete", null, lx + 14 + bw * 3, by, bw, 20, 0, () -> { ConfigStore.data.kits.remove(draft.name); ConfigStore.save(); });
        ui.button(c, f, "Preview on armor stand + trims", Icons.item("armor_stand"), lx + 8, by + 24, lw - 16, 20, 1, () -> {
            if (draft.name.isBlank()) draft.name = "my_kit";
            KitStudioPage.beginLocal(draft.name.trim(), draft.slots); EquipmentPage.showStudio(); host.rebuild();
        });
        Gfx.fit(c, f, ConfigStore.data.kits.size() + " saved kits. 'Load' cycles through them.", lx + 10, by + 26, lw - 20, Theme.MUTED);

        // ---------- middle: picker
        Gfx.rrB(c, px, y + 4, pw, h - 4, 6, Theme.CARD, Theme.BORDER);
        String[] chips = KitData.CATS; int chipW = (pw - 16) / 4;
        for (int i = 0; i < chips.length; i++) { String n = chips[i]; ui.button(c, f, n, null, px + 8 + (i % 4) * chipW, y + 8 + (i / 4) * 20, chipW - 2, 18, n.equals(cat) ? 2 : 0, () -> { cat = n; pickLv.scroll = 0; host.rebuild(); }); }
        List<ItemDef> items = filtered();
        int gy = y + 6 + 44 + 30, lh = h - (gy - y) - 22;
        pickLv.render(ui, c, px + 6, gy, pw - 12, lh, items.size(), -1, (cc, i, rx0, ry0, rw0, rh0, sel, hov) -> {
            ItemDef d = items.get(i);
            cc.drawItem(Icons.forDef(d.mcId(), d.comp()), rx0 + 4, ry0 + (rh0 - 16) / 2);
            Gfx.fit(cc, f, d.name(), rx0 + 26, ry0 + (rh0 - 8) / 2, rw0 - 30, Theme.TEXT);
        }, i -> place(items.get(i)));
        Gfx.fit(c, f, "Click an item to put it in the selected slot.", px + 10, y + h - 14, pw - 20, Theme.MUTED);

        // ---------- right: enchants + apply
        Gfx.rrB(c, rx, y + 4, rw, h - 4, 6, Theme.CARD, Theme.BORDER);
        SlotItem it = draft.slots.get(selected); ItemDef d = it == null ? null : KitData.def(it.key);
        Gfx.textS(c, f, d == null ? "Empty slot (" + selected + ")" : d.name(), rx + 10, y + 10, Theme.TEXT);
        if (d != null) {
            c.drawItem(Icons.forDef(d.mcId(), d.comp()), rx + rw - 28, y + 8);
            Gfx.text(c, f, "Amount", rx + 10, y + 28, Theme.MUTED);
            ui.button(c, f, "-", null, rx + 60, y + 24, 18, 16, 0, () -> it.count = Math.max(1, it.count - (it.count > 16 ? 16 : 1)));
            Gfx.center(c, f, String.valueOf(it.count), rx + 92, y + 28, Theme.TEXT, true);
            ui.button(c, f, "+", null, rx + 106, y + 24, 18, 16, 0, () -> it.count = Math.min(64, it.count + (it.count >= 16 ? 16 : 1)));
            ui.button(c, f, "Remove", Icons.item("barrier"), rx + rw - 84, y + 24, 76, 16, 0, () -> draft.slots.remove(selected));
            List<Ench> en = KitData.enchantsFor(d);
            if (en.isEmpty()) Gfx.fit(c, f, "This item has no enchantments.", rx + 10, y + 52, rw - 20, Theme.MUTED);
            else {
                int bw3 = (rw - 24) / 3, ey = y + 46;
                ui.button(c, f, "Max all", Icons.item("enchanted_book"), rx + 8, ey, bw3, 18, 1, () -> { it.ench.clear(); for (Ench e : en) if (KitData.wanted(e, en)) it.ench.put(e.id(), e.max()); });
                ui.button(c, f, "PvP set", Icons.item("diamond_sword"), rx + 10 + bw3, ey, bw3, 18, 0, () -> { it.ench.clear(); for (Ench e : en) if (KitData.isPvp(e) && KitData.wanted(e, en)) it.ench.put(e.id(), e.max()); });
                ui.button(c, f, "Clear", null, rx + 12 + bw3 * 2, ey, bw3, 18, 0, () -> it.ench.clear());
                int ly0 = ey + 22;
                KitData.Group g = KitData.groupFor(en);
                if (g != null) {
                    ui.button(c, f, g.label() + ": " + KitData.nice(KitData.pref(g, en)) + "  (click to change)", null, rx + 8, ly0, rw - 16, 18, 0, () -> KitData.nextPref(g, en));
                    ly0 += 22;
                }
                int lh2 = y + h - 90 - ly0;
                enchLv.render(ui, c, rx + 6, ly0, rw - 12, lh2, en.size(), -1, (cc, i, x0, y0, w0, h0, sl, hv) -> {
                    Ench e = en.get(i); int lvl = it.ench.getOrDefault(e.id(), 0);
                    Gfx.fit(cc, f, e.name(), x0 + 6, y0 + 5, w0 - 134, lvl > 0 ? Theme.TEXT : Theme.MUTED);
                    if (KitData.pvpEditable(e)) ui.button(cc, f, "PvP", null, x0 + w0 - 108, y0 + 1, 30, h0 - 2, KitData.isPvp(e) ? 2 : 0, () -> KitData.togglePvp(e));
                    ui.button(cc, f, "-", null, x0 + w0 - 74, y0 + 1, 16, h0 - 2, 0, () -> { int v = it.ench.getOrDefault(e.id(), 0) - 1; if (v <= 0) it.ench.remove(e.id()); else it.ench.put(e.id(), v); });
                    Gfx.center(cc, f, lvl + "/" + e.max(), x0 + w0 - 40, y0 + 5, lvl > 0 ? Theme.ACCENT_HI : Theme.MUTED, false);
                    ui.button(cc, f, "+", null, x0 + w0 - 22, y0 + 1, 16, h0 - 2, 0, () -> { KitData.applyExclusive(it.ench, e.id()); it.ench.put(e.id(), Math.min(e.max(), it.ench.getOrDefault(e.id(), 0) + 1)); });
                }, i -> {});
            }
        } else Gfx.fit(c, f, "Pick an item from the middle list.", rx + 10, y + 28, rw - 20, Theme.MUTED);
        // apply
        Gfx.text(c, f, "Apply kit", rx + 10, y + h - 82, Theme.MUTED);
        ui.button(c, f, "v", null, rx + rw - 30, y + h - 70, 18, 18, 0, () -> { List<String> b = dev.vexcontrol.vex.VexState.bots; if (b.isEmpty()) return; int i = b.indexOf(target); target = b.get((i + 1) % b.size()); host.rebuild(); });
        ui.button(c, f, "Give to bot  (" + draft.slots.size() + " items)", Icons.item("chest"), rx + 8, y + h - 46, rw - 16, 20, 1, () -> {
            if (target.isBlank() || draft.slots.isEmpty()) { Mc.chat("Pick a target and add items first."); return; }
            VexLink.queue(KitData.applyCommands(target.trim(), draft.slots, true)); Mc.chat("Applying kit to " + target + "...");
        });
        ui.button(c, f, confirmSelf ? "Click again: this REPLACES your inventory" : "Save as VexBot kit (uses my inventory)", Icons.item(confirmSelf ? "tnt" : "anvil"), rx + 8, y + h - 24, rw - 16, 18, confirmSelf ? 2 : 0, () -> {
            if (draft.name.isBlank() || draft.slots.isEmpty()) { Mc.chat("Name the kit and add items first."); return; }
            if (!confirmSelf) { confirmSelf = true; return; }
            confirmSelf = false;
            List<String> cmds = KitData.applyCommands("@s", draft.slots, true);
            cmds.add("vexbot createkit " + draft.name.trim().replace(' ', '_'));
            VexLink.queue(cmds); Mc.chat("Building kit in your inventory, then saving it in VexBot.");
        });
    }

    @Override public boolean scrolled(double a) {
        if (ui.mx >= px && ui.mx < px + pw) return pickLv.wheel(a, filtered().size(), h - 100);
        if (ui.mx >= rx) return enchLv.wheel(a, 40, h - 160);
        return false;
    }
}
