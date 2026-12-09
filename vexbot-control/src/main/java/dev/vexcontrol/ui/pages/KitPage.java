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
        field(px + 8, y + 6 + 44 + 6, pw - 16, 18, "Search items...", pq, v -> { pq = v; pickScroll = 0; host.rebuild(); });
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
            c.drawItem(Icons.item(d.mcId()), sx + (cs - 16) / 2, sy + (cs - 16) / 2);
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
        Gfx.fit(c, f, ConfigStore.data.kits.size() + " saved kits. 'Load' cycles through them.", lx + 10, by + 26, lw - 20, Theme.MUTED);

        // ---------- middle: picker
        Gfx.rrB(c, px, y + 4, pw, h - 4, 6, Theme.CARD, Theme.BORDER);
        String[] chips = KitData.CATS; int chipW = (pw - 16) / 4;
        for (int i = 0; i < chips.length; i++) { String n = chips[i]; ui.button(c, f, n, null, px + 8 + (i % 4) * chipW, y + 8 + (i / 4) * 20, chipW - 2, 18, n.equals(cat) ? 2 : 0, () -> { cat = n; pickScroll = 0; host.rebuild(); }); }
        List<ItemDef> items = filtered();
        int gx = px + 8, gy = y + 6 + 44 + 30, cols = Math.max(1, (pw - 16) / 24), rows = Math.max(1, (h - (gy - y) - 22) / 24);
        pickScroll = Math.max(0, Math.min(pickScroll, Math.max(0, (items.size() + cols - 1) / cols - rows)));
        hoverName = "";
        for (int i = pickScroll * cols; i < Math.min(items.size(), (pickScroll + rows) * cols); i++) {
            ItemDef d = items.get(i); int cx = gx + ((i - pickScroll * cols) % cols) * 24, cy = gy + ((i - pickScroll * cols) / cols) * 24;
            boolean hov = ui.over(cx, cy, 22, 22); if (hov) hoverName = d.name();
            Gfx.rrB(c, cx, cy, 22, 22, 4, hov ? Theme.CARD2 : Theme.INPUT, hov ? Theme.ACCENT : Theme.BORDER);
            c.drawItem(Icons.item(d.mcId()), cx + 3, cy + 3);
            ui.hit(cx, cy, 22, 22, () -> place(d));
        }
        Gfx.fit(c, f, hoverName.isEmpty() ? "Click an item to put it in the selected slot." : hoverName, px + 10, y + h - 14, pw - 20, hoverName.isEmpty() ? Theme.MUTED : Theme.TEXT);

        // ---------- right: enchants + apply
        Gfx.rrB(c, rx, y + 4, rw, h - 4, 6, Theme.CARD, Theme.BORDER);
        SlotItem it = draft.slots.get(selected); ItemDef d = it == null ? null : KitData.def(it.key);
        Gfx.textS(c, f, d == null ? "Empty slot (" + selected + ")" : d.name(), rx + 10, y + 10, Theme.TEXT);
        if (d != null) {
            c.drawItem(Icons.item(d.mcId()), rx + rw - 28, y + 8);
            Gfx.text(c, f, "Amount", rx + 10, y + 28, Theme.MUTED);
            ui.button(c, f, "-", null, rx + 60, y + 24, 18, 16, 0, () -> it.count = Math.max(1, it.count - (it.count > 16 ? 16 : 1)));
            Gfx.center(c, f, String.valueOf(it.count), rx + 92, y + 28, Theme.TEXT, true);
            ui.button(c, f, "+", null, rx + 106, y + 24, 18, 16, 0, () -> it.count = Math.min(64, it.count + (it.count >= 16 ? 16 : 1)));
            ui.button(c, f, "Remove", Icons.item("barrier"), rx + rw - 84, y + 24, 76, 16, 0, () -> draft.slots.remove(selected));
            List<Ench> en = KitData.enchantsFor(d);
            if (en.isEmpty()) Gfx.fit(c, f, "This item has no enchantments.", rx + 10, y + 52, rw - 20, Theme.MUTED);
            else {
                int bw3 = (rw - 24) / 3, ey = y + 46;
                ui.button(c, f, "Max all", Icons.item("enchanted_book"), rx + 8, ey, bw3, 18, 1, () -> { for (Ench e : en) it.ench.put(e.id(), e.max()); });
                ui.button(c, f, "PvP set", Icons.item("diamond_sword"), rx + 10 + bw3, ey, bw3, 18, 0, () -> { it.ench.clear(); for (Ench e : en) if (e.pvp()) it.ench.put(e.id(), e.max()); });
                ui.button(c, f, "Clear", null, rx + 12 + bw3 * 2, ey, bw3, 18, 0, () -> it.ench.clear());
                int avail = Math.max(1, (h - 46 - 22 - 120) / 17), shown = Math.min(avail, en.size());
                for (int i = 0; i < shown; i++) {
                    Ench e = en.get(i); int lvl = it.ench.getOrDefault(e.id(), 0), r = ey + 24 + i * 17;
                    Gfx.fit(c, f, e.name(), rx + 10, r + 4, rw - 100, lvl > 0 ? Theme.TEXT : Theme.MUTED);
                    ui.button(c, f, "-", null, rx + rw - 76, r, 16, 15, 0, () -> { int v = it.ench.getOrDefault(e.id(), 0) - 1; if (v <= 0) it.ench.remove(e.id()); else it.ench.put(e.id(), v); });
                    Gfx.center(c, f, lvl + "/" + e.max(), rx + rw - 40, r + 4, lvl > 0 ? Theme.ACCENT_HI : Theme.MUTED, false);
                    ui.button(c, f, "+", null, rx + rw - 22, r, 16, 15, 0, () -> it.ench.put(e.id(), Math.min(e.max(), it.ench.getOrDefault(e.id(), 0) + 1)));
                }
                if (shown < en.size()) Gfx.text(c, f, "+" + (en.size() - shown) + " more (use Max all)", rx + 10, ey + 24 + shown * 17, Theme.MUTED);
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
        if (ui.mx >= px && ui.mx < px + pw) { pickScroll = Math.max(0, pickScroll - (int) Math.signum(a)); return true; }
        return false;
    }
}
