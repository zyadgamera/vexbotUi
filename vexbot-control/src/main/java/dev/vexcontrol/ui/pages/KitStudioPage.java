package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore.SlotItem;
import dev.vexcontrol.kit.KitData;
import dev.vexcontrol.kit.KitData.Ench;
import dev.vexcontrol.kit.KitData.ItemDef;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringNbtReader;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryOps;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kit Studio: edit ANY server kit. The kit is given to you, read back from your inventory (nothing is lost: unknown
 * items keep every component), shown on an armor stand you can spin, edited slot by slot, then written back with
 * /vexbot updatekit.
 */
public class KitStudioPage extends Page {
    private static final String[] PATTERNS = {"sentry", "dune", "coast", "wild", "ward", "eye", "vex", "tide", "snout", "rib", "spire", "wayfinder", "shaper", "silence", "raiser", "host", "flow", "bolt"};
    private static final String[] MATERIALS = {"quartz", "iron", "netherite", "redstone", "copper", "gold", "emerald", "diamond", "lapis", "amethyst", "resin"};
    private static final int[] MAT_COL = {0xFFE3D4C4, 0xFFCECACA, 0xFF625859, 0xFF971607, 0xFFB4684D, 0xFFDEB12D, 0xFF11A036, 0xFF6EECD2, 0xFF416E97, 0xFF9A5CC6, 0xFFFC7812};

    private static int state = 0; // 0 start, 1 confirm, 2 loading, 3 editing
    private static String kitName = "", newName = "", sel = "hotbar.0";
    private static int tab = 0, ver = 0, appliedVer = -1;
    private static long readAt;
    private static boolean confirmSave, spin = true;
    private static float yaw = 160f, speed = 1f, tilt = 0f;
    private static long lastNs;
    private static int lastX = Integer.MIN_VALUE;
    private static final Map<String, SlotItem> slots = new LinkedHashMap<>();
    private static Map<String, SlotItem> backup = null;
    private static String localKit = null;   // non-null: editing one of your own saved kits, not a server kit
    private static final com.google.gson.Gson GSON = new com.google.gson.Gson();
    private static final Map<String, ItemStack> stacks = new HashMap<>();
    private static ArmorStandEntity stand;
    private static Object standWorld;
    private static net.minecraft.client.render.entity.EntityRenderer previewRenderer;
    private static net.minecraft.client.render.entity.state.EntityRenderState previewState;
    private static float previewHeight = 1.975f;
    private static String swapQ = "";
    private final ListView enchLv = new ListView(18), swapLv = new ListView(20);

    /** Called from the Server Kits list. */
    /** Opens one of your own kits (from the Kit Builder) in the studio. */
    public static void beginLocal(String name, Map<String, SlotItem> src) {
        kitName = name; newName = name; localKit = name; backup = null; slots.clear();
        for (var e : src.entrySet()) slots.put(e.getKey(), GSON.fromJson(GSON.toJson(e.getValue()), SlotItem.class));
        sel = "hotbar.0"; tab = 0; state = 3; changed();
    }
    public static void begin(String kit) { localKit = null; kitName = kit; newName = kit + "_v2"; state = 1; confirmSave = false; sel = "hotbar.0"; tab = 0; }

    // ------------------------------------------------------------------ importing
    private static final String[] INV_SLOT = invSlots();
    private static String[] invSlots() {
        String[] s = new String[41];
        for (int i = 0; i < 9; i++) s[i] = "hotbar." + i;
        for (int i = 9; i < 36; i++) s[i] = "inventory." + (i - 9);
        s[36] = "armor.feet"; s[37] = "armor.legs"; s[38] = "armor.chest"; s[39] = "armor.head"; s[40] = "weapon.offhand";
        return s;
    }

    private static Map<String, SlotItem> readInventory() {
        Map<String, SlotItem> out = new LinkedHashMap<>();
        var p = Mc.client().player;
        if (p == null) return out;
        for (int i = 0; i < 41; i++) {
            ItemStack st = p.getInventory().getStack(i);
            if (st == null || st.isEmpty()) continue;
            try { out.put(INV_SLOT[i], fromStack(st, p)); } catch (Throwable t) { /* skip an item we cannot read */ }
        }
        return out;
    }

    private static final Pattern ENCH = Pattern.compile("\"?minecraft:(\\w+)\"?\\s*:\\s*(\\d+)");

    private static SlotItem fromStack(ItemStack st, net.minecraft.client.network.ClientPlayerEntity p) {
        SlotItem it = new SlotItem(); it.count = st.getCount();
        String id = Registries.ITEM.getId(st.getItem()).getPath();
        NbtElement el = ItemStack.CODEC.encodeStart(RegistryOps.of(NbtOps.INSTANCE, p.getRegistryManager()), st).result().orElse(null);
        List<String> other = new ArrayList<>();
        if (el instanceof NbtCompound nc && nc.get("components") instanceof NbtCompound cc) {
            for (String k : cc.getKeys()) {
                NbtElement v = cc.get(k);
                if (v == null) continue;
                if (k.endsWith("enchantments") && !k.contains("stored")) { Matcher m = ENCH.matcher(v.toString()); while (m.find()) it.ench.put(m.group(1), Integer.parseInt(m.group(2))); }
                else other.add(k + "=" + v);
            }
        }
        for (ItemDef d : KitData.ITEMS) if (d.mcId().equals(id) && d.comp().isEmpty()) { it.key = d.key(); break; }
        if (it.key.isEmpty()) it.id = id;
        it.extra = String.join(",", other);
        return it;
    }

    // ------------------------------------------------------------------ component text helpers
    /** Splits "a=1,b={x:1,y:2}" at top-level commas. */
    static List<String> split(String s) {
        List<String> out = new ArrayList<>(); int depth = 0; boolean q = false; StringBuilder cur = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"' && (i == 0 || s.charAt(i - 1) != '\\')) q = !q;
            if (!q) { if (ch == '{' || ch == '[') depth++; else if (ch == '}' || ch == ']') depth--; }
            if (ch == ',' && depth == 0 && !q) { if (cur.length() > 0) out.add(cur.toString()); cur.setLength(0); } else cur.append(ch);
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    private static String trimOf(SlotItem it, int which) {
        for (String e : split(it.extra)) if (e.startsWith("trim=") || e.startsWith("minecraft:trim=")) {
            Matcher m = Pattern.compile((which == 0 ? "pattern" : "material") + "\\s*:\\s*\"minecraft:(\\w+)\"").matcher(e);
            if (m.find()) return m.group(1);
        }
        return "";
    }

    private static void setTrim(SlotItem it, String pattern, String material) {
        List<String> es = new ArrayList<>();
        for (String e : split(it.extra)) if (!(e.startsWith("trim=") || e.startsWith("minecraft:trim="))) es.add(e);
        if (!pattern.isEmpty() && !material.isEmpty()) es.add("trim={pattern:\"minecraft:" + pattern + "\",material:\"minecraft:" + material + "\"}");
        it.extra = String.join(",", es);
    }

    private static boolean isArmor(SlotItem it) {
        String id = KitData.itemId(it);
        return id.endsWith("_helmet") || id.endsWith("_chestplate") || id.endsWith("_leggings") || id.endsWith("_boots");
    }

    private static ItemDef defOf(SlotItem it) {
        ItemDef d = KitData.def(it.key);
        if (d != null) return d;
        String id = KitData.itemId(it);
        return id.isEmpty() ? null : new ItemDef(id, id, KitData.nice(id), "", "");
    }

    // ------------------------------------------------------------------ stacks for preview (cached)
    private static ItemStack stackOf(String slot) {
        SlotItem it = slots.get(slot);
        if (it == null) return ItemStack.EMPTY;
        ItemStack st = stacks.get(slot);
        if (st != null) return st;
        st = ItemStack.EMPTY;
        try {
            var p = Mc.client().player;
            String is = KitData.itemString(it);
            if (p != null && is != null) {
                String comps = "";
                int b = is.indexOf('[');
                StringBuilder sb = new StringBuilder();
                if (b >= 0) for (String e : split(is.substring(b + 1, is.lastIndexOf(']')))) {
                    int eq = e.indexOf('=');
                    if (eq < 0) continue;
                    if (sb.length() > 0) sb.append(',');
                    sb.append('"').append(e, 0, eq).append("\":").append(e.substring(eq + 1));
                }
                comps = sb.toString();
                String id = b >= 0 ? is.substring(0, b) : is;
                String snbt = "{id:\"" + id + "\",count:" + Math.max(1, it.count) + (comps.isEmpty() ? "" : ",components:{" + comps + "}") + "}";
                NbtCompound nbt = StringNbtReader.readCompound(snbt);
                st = ItemStack.CODEC.parse(RegistryOps.of(NbtOps.INSTANCE, p.getRegistryManager()), nbt).result().orElse(ItemStack.EMPTY);
            }
        } catch (Throwable ignored) { }
        if (st.isEmpty()) { ItemDef d = defOf(it); if (d != null) st = Icons.forDef(d.mcId(), d.comp()); }
        stacks.put(slot, st);
        return st;
    }

    private static void changed() { ver++; stacks.clear(); confirmSave = false; }

    private void syncStand() {
        var mc = Mc.client();
        if (mc.world == null) return;
        if (stand == null || standWorld != mc.world) {
            stand = new ArmorStandEntity(EntityType.ARMOR_STAND, mc.world);
            stand.setShowArms(true);
            standWorld = mc.world; appliedVer = -1;
            previewRenderer = null; previewState = null; previewHeight = 1.975f;
        }
        if (appliedVer == ver) return;
        stand.equipStack(EquipmentSlot.HEAD, stackOf("armor.head"));
        stand.equipStack(EquipmentSlot.CHEST, stackOf("armor.chest"));
        stand.equipStack(EquipmentSlot.LEGS, stackOf("armor.legs"));
        stand.equipStack(EquipmentSlot.FEET, stackOf("armor.feet"));
        stand.equipStack(EquipmentSlot.OFFHAND, stackOf("weapon.offhand"));
        stand.equipStack(EquipmentSlot.MAINHAND, stackOf("hotbar.0"));
        // Equipment and trim components changed: rebuild the expensive render state once.
        previewState = null;
        appliedVer = ver;
    }

    // ------------------------------------------------------------------ layout
    private int cs, pw, gw, iw, px, gx, ix;
    private void geometry() {
        pw = Math.max(150, w * 28 / 100);
        cs = Math.max(16, Math.min(26, (w * 36 / 100 - 16) / 9 - 2));
        gw = 9 * (cs + 2) + 14;
        iw = w - pw - gw - 12;
        px = x; gx = x + pw + 6; ix = gx + gw + 6;
    }

    @Override public int minHeight() { return 380; }

    @Override protected void init() {
        geometry();
        if (state == 3) {
            field(gx + 8, y + h - 30, gw - 16, 18, "Save as a new kit name", newName, v -> newName = v);
            if (tab == 2) field(ix + 8, y + 86, iw - 16, 18, "Search items...", swapQ, v -> { swapQ = v; swapLv.scroll = 0; });
        }
    }

    private void slotCell(DrawContext c, TextRenderer f, String slot, int sx, int sy, String hint) {
        boolean s = slot.equals(sel), hov = ui.over(sx, sy, cs, cs);
        float t = ui.hover(sx * 53 + sy * 17 + 7, hov || s);
        Gfx.rrB(c, sx, sy, cs, cs, 4, s ? Theme.ACCENT_DK : Gfx.lerp(Theme.INPUT, Theme.CARD2, t), s ? Theme.ACCENT : Gfx.lerp(Theme.BORDER, Theme.ACCENT, t * 0.6f));
        SlotItem it = slots.get(slot);
        if (it != null) {
            ItemStack st = stackOf(slot);
            if (!st.isEmpty()) c.drawItem(st, sx + (cs - 16) / 2, sy + (cs - 16) / 2);
            if (!it.ench.isEmpty()) Gfx.dot(c, sx + cs - 6, sy + 2, 4, Theme.ACCENT_HI);
            if (it.count > 1) { String n = String.valueOf(it.count); c.drawText(f, n, sx + cs - f.getWidth(n) - 1, sy + cs - 9, 0xFFFFFFFF, true); }
        } else if (hint != null) Gfx.center(c, f, hint, sx + cs / 2, sy + (cs - 8) / 2, 0xFF555555, false);
        ui.hit(sx, sy, cs, cs, () -> { sel = slot; if (tab == 2) swapLv.scroll = 0; host.rebuild(); });
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font(); geometry();
        if (state != 3) { drawGate(c, f); return; }
        long now = System.nanoTime(); float dt = lastNs == 0 ? 0 : Math.min(0.1f, (now - lastNs) / 1e9f); lastNs = now;
        if (spin && !ui.dragging()) yaw = (yaw + dt * 22f * speed) % 360f;
        syncStand();

        // ---------- armor stand preview
        Gfx.rrB(c, px, y + 4, pw, h - 4, 6, Theme.CARD, Theme.BORDER);
        Gfx.textS(c, f, "Preview", px + 10, y + 10, Theme.TEXT);
        int sx1 = px + 4, sy1 = y + 24, sx2 = px + pw - 4, sy2 = y + h - 52;
        Gfx.rr(c, sx1, sy1, sx2 - sx1, sy2 - sy1, 5, Theme.INPUT);
        if (stand != null) {
            try {
                Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI).rotateX((float) Math.toRadians(-tilt));
                if (previewState == null) {
                    @SuppressWarnings({"rawtypes", "unchecked"})
                    net.minecraft.client.render.entity.EntityRenderer r = Mc.client().getEntityRenderDispatcher().getRenderer(stand);
                    previewRenderer = r;
                    previewState = r.getAndUpdateRenderState(stand, 1.0f);
                    previewState.light = 15728880;
                    previewState.shadowPieces.clear();
                    previewState.outlineColor = 0;
                    previewHeight = 1.975f;
                    if (previewState instanceof net.minecraft.client.render.entity.state.LivingEntityRenderState ls) {
                        ls.width = ls.width / ls.baseScale; ls.height = ls.height / ls.baseScale; ls.baseScale = 1f;
                        previewHeight = ls.height;
                    }
                }
                net.minecraft.client.render.entity.state.EntityRenderState st = previewState;
                if (st instanceof net.minecraft.client.render.entity.state.LivingEntityRenderState ls) {
                    ls.bodyYaw = yaw; ls.relativeHeadYaw = 0f; ls.pitch = 0f;
                }
                float hgt = previewHeight;
                float k = dev.vexcontrol.ui.ControlScreen.uiScale();   // addEntity does not apply the window matrix to its box
                float size = Math.max(20f, (sy2 - sy1) * 0.8f / hgt);
                c.addEntity(st, size * k, new Vector3f(0f, hgt / 2f + 0.0625f, 0f), rot, null, Math.round(sx1 * k), Math.round(sy1 * k), Math.round(sx2 * k), Math.round(sy2 * k));
            } catch (Throwable t) { Gfx.fit(c, f, "3D preview not available here.", sx1 + 8, sy1 + 8, sx2 - sx1 - 16, Theme.MUTED); }
        }
        ui.hit(sx1, sy1, sx2 - sx1, sy2 - sy1, () -> { lastX = Integer.MIN_VALUE; ui.startDragX(xx -> { if (lastX != Integer.MIN_VALUE) yaw = (yaw + (xx - lastX) * 1.1f) % 360f; lastX = xx; }, () -> lastX = Integer.MIN_VALUE); });
        Gfx.center(c, f, "Drag to rotate", px + pw / 2, sy2 - 11, Theme.MUTED, false);
        int by = y + h - 46, half2 = (pw - 16 - 4) / 2, third = (pw - 16 - 8) / 3;
        ui.button(c, f, spin ? "Auto-spin: on" : "Auto-spin: off", null, px + 8, by, half2, 18, spin ? 2 : 0, () -> spin = !spin);
        ui.button(c, f, "Speed: " + (speed < 1f ? "slow" : speed > 1.5f ? "fast" : "normal"), null, px + 12 + half2, by, half2, 18, 0, () -> speed = speed < 1f ? 1f : speed < 1.5f ? 2.2f : 0.45f);
        ui.button(c, f, "Front", null, px + 8, by + 22, third, 18, 0, () -> { yaw = 160f; tilt = 0f; });
        ui.button(c, f, "Tilt -", null, px + 12 + third, by + 22, third, 18, 0, () -> tilt = Math.max(-40, tilt - 10));
        ui.button(c, f, "Tilt +", null, px + 16 + third * 2, by + 22, third, 18, 0, () -> tilt = Math.min(40, tilt + 10));

        // ---------- slot grid
        Gfx.rrB(c, gx, y + 4, gw, h - 4, 6, Theme.CARD, Theme.BORDER);
        Gfx.textS(c, f, "Kit: " + f.trimToWidth(kitName, gw - 60), gx + 10, y + 10, Theme.TEXT);
        int sy = y + 26;
        for (int i = 0; i < 5; i++) slotCell(c, f, KitData.SLOTS_EQUIP[i], gx + 7 + i * (cs + 2), sy, KitData.EQUIP_NAMES[i].substring(0, 1));
        Gfx.text(c, f, "armor + offhand", gx + 7 + 5 * (cs + 2) + 4, sy + (cs - 8) / 2, Theme.MUTED);
        int iy = sy + cs + 10;
        for (int r = 0; r < 3; r++) for (int col = 0; col < 9; col++) slotCell(c, f, "inventory." + (r * 9 + col), gx + 7 + col * (cs + 2), iy + r * (cs + 2), null);
        int hy = iy + 3 * (cs + 2) + 6;
        for (int col = 0; col < 9; col++) slotCell(c, f, "hotbar." + col, gx + 7 + col * (cs + 2), hy, String.valueOf(col + 1));
        int ay = hy + cs + 10;
        int half = (gw - 16 - 4) / 2;
        if (localKit != null) ui.button(c, f, "Save into my kit \"" + localKit + "\"", Icons.item("anvil"), gx + 8, ay, gw - 16, 20, 1, () -> {
            var k = new dev.vexcontrol.config.ConfigStore.Kit(); k.name = localKit;
            for (var e : slots.entrySet()) k.slots.put(e.getKey(), GSON.fromJson(GSON.toJson(e.getValue()), SlotItem.class));
            dev.vexcontrol.config.ConfigStore.data.kits.put(localKit, k); dev.vexcontrol.config.ConfigStore.save();
            Toasts.push("Saved kit " + localKit + ". Open it in the Kit Builder to use it.", Toasts.OK);
        });
        else ui.button(c, f, confirmSave ? "Click again: overwrite on server" : "Save to server kit", Icons.item(confirmSave ? "tnt" : "anvil"), gx + 8, ay, gw - 16, 20, confirmSave ? 2 : 1, () -> {
            if (!confirmSave) { confirmSave = true; return; }
            confirmSave = false;
            List<String> cmds = KitData.applyCommands("@s", slots, true);
            cmds.add("vexbot updatekit " + kitName);
            VexLink.queue(cmds); Toasts.push("Writing " + kitName + " to your inventory, then updating the kit...", Toasts.INFO);
        });
        ui.button(c, f, "Re-read my inventory", Icons.item("hopper"), gx + 8, ay + 24, half, 18, 0, () -> { slots.clear(); slots.putAll(readInventory()); changed(); host.rebuild(); });
        ui.button(c, f, backup == null ? (localKit != null ? "Back to builder" : "Back") : "Restore my items", Icons.item(backup == null ? "barrier" : "chest"), gx + 12 + half, ay + 24, half, 18, 0, () -> {
            if (backup != null) { VexLink.queue(KitData.applyCommands("@s", backup, true)); Toasts.push("Putting your old inventory back.", Toasts.INFO); backup = null; }
            else if (localKit != null) { localKit = null; EquipmentPage.showBuilder(); host.rebuild(); }
            else { state = 0; host.rebuild(); }
        });
        Gfx.text(c, f, "Save as new:", gx + 10, y + h - 42, Theme.MUTED);
        int nb = y + h - 30;
        ui.button(c, f, "Create", null, gx + gw - 8 - 50, nb - 0, 50, 18, 0, () -> {
            if (newName.isBlank()) return;
            List<String> cmds = KitData.applyCommands("@s", slots, true);
            cmds.add("vexbot createkit " + newName.trim().replace(' ', '_'));
            VexLink.queue(cmds); Toasts.push("Creating kit " + newName.trim().replace(' ', '_'), Toasts.INFO);
        });

        // ---------- inspector
        drawInspector(c, f);
    }

    private void drawInspector(DrawContext c, TextRenderer f) {
        Gfx.rrB(c, ix, y + 4, iw, h - 4, 6, Theme.CARD, Theme.BORDER);
        SlotItem it = slots.get(sel); ItemDef d = it == null ? null : defOf(it);
        if (it == null || d == null) {
            Gfx.textS(c, f, "Empty slot (" + sel + ")", ix + 10, y + 10, Theme.TEXT);
            Gfx.fit(c, f, "Pick the Swap tab to put an item here.", ix + 10, y + 26, iw - 20, Theme.MUTED);
            tabs(c, f, true);
            if (tab == 2) swapList(c, f, null);
            return;
        }
        c.drawItem(stackOf(sel), ix + iw - 28, y + 8);
        Gfx.textS(c, f, f.trimToWidth(d.name(), iw - 50), ix + 10, y + 10, Theme.TEXT);
        Gfx.text(c, f, "Amount", ix + 10, y + 28, Theme.MUTED);
        ui.button(c, f, "-", null, ix + 58, y + 24, 18, 16, 0, () -> { it.count = Math.max(1, it.count - (it.count > 16 ? 16 : 1)); changed(); });
        Gfx.center(c, f, String.valueOf(it.count), ix + 90, y + 28, Theme.TEXT, true);
        ui.button(c, f, "+", null, ix + 104, y + 24, 18, 16, 0, () -> { it.count = Math.min(64, it.count + (it.count >= 16 ? 16 : 1)); changed(); });
        ui.button(c, f, "Remove", Icons.item("barrier"), ix + iw - 84, y + 44 - 0, 76, 16, 0, () -> { slots.remove(sel); changed(); host.rebuild(); });
        tabs(c, f, isArmor(it));
        if (tab == 0) enchants(c, f, it, d);
        else if (tab == 1) trims(c, f, it);
        else swapList(c, f, it);
    }

    private void tabs(DrawContext c, TextRenderer f, boolean armor) {
        String[] n = {"Enchants", "Trim", "Swap item"}; int tw = (iw - 16 - 8) / 3;
        for (int i = 0; i < 3; i++) { int ti = i; ui.button(c, f, n[i], null, ix + 8 + i * (tw + 4), y + 64 - 0, tw, 18, tab == i ? 2 : 0, () -> { tab = ti; host.rebuild(); }); }
    }

    private void enchants(DrawContext c, TextRenderer f, SlotItem it, ItemDef d) {
        List<Ench> en = KitData.enchantsFor(d);
        if (en.isEmpty()) {
            Gfx.fit(c, f, "No enchantments for this item.", ix + 10, y + 92, iw - 20, Theme.MUTED);
            if (!it.extra.isEmpty()) Gfx.fit(c, f, "Kept exactly: " + it.extra, ix + 10, y + 106, iw - 20, Theme.MUTED);
            return;
        }
        int bw3 = (iw - 24) / 3, ey = y + 88;
        ui.button(c, f, "Max all", Icons.item("enchanted_book"), ix + 8, ey, bw3, 18, 1, () -> { it.ench.clear(); for (Ench e : en) if (KitData.wanted(e, en)) it.ench.put(e.id(), e.max()); changed(); });
        ui.button(c, f, "PvP set", Icons.item("diamond_sword"), ix + 10 + bw3, ey, bw3, 18, 0, () -> { it.ench.clear(); for (Ench e : en) if (KitData.isPvp(e) && KitData.wanted(e, en)) it.ench.put(e.id(), e.max()); changed(); });
        ui.button(c, f, "Clear", null, ix + 12 + bw3 * 2, ey, bw3, 18, 0, () -> { it.ench.clear(); changed(); });
        int ly = ey + 22;
        KitData.Group g = KitData.groupFor(en);
        if (g != null) { ui.button(c, f, g.label() + ": " + KitData.nice(KitData.pref(g, en)) + " (click)", null, ix + 8, ly, iw - 16, 18, 0, () -> KitData.nextPref(g, en)); ly += 22; }
        enchLv.render(ui, c, ix + 6, ly, iw - 12, y + h - 8 - ly, en.size(), -1, (cc, i, x0, y0, w0, h0, sl, hv) -> {
            Ench e = en.get(i); int lvl = it.ench.getOrDefault(e.id(), 0);
            Gfx.fit(cc, f, e.name(), x0 + 6, y0 + 5, w0 - 134, lvl > 0 ? Theme.TEXT : Theme.MUTED);
            if (KitData.pvpEditable(e)) ui.button(cc, f, "PvP", null, x0 + w0 - 108, y0 + 1, 30, h0 - 2, KitData.isPvp(e) ? 2 : 0, () -> KitData.togglePvp(e));
            ui.button(cc, f, "-", null, x0 + w0 - 74, y0 + 1, 16, h0 - 2, 0, () -> { int v = it.ench.getOrDefault(e.id(), 0) - 1; if (v <= 0) it.ench.remove(e.id()); else it.ench.put(e.id(), v); changed(); });
            Gfx.center(cc, f, lvl + "/" + e.max(), x0 + w0 - 40, y0 + 5, lvl > 0 ? Theme.ACCENT_HI : Theme.MUTED, false);
            ui.button(cc, f, "+", null, x0 + w0 - 22, y0 + 1, 16, h0 - 2, 0, () -> { KitData.applyExclusive(it.ench, e.id()); it.ench.put(e.id(), Math.min(e.max(), it.ench.getOrDefault(e.id(), 0) + 1)); changed(); });
        }, i -> {});
    }

    private void trims(DrawContext c, TextRenderer f, SlotItem it) {
        if (!isArmor(it)) { Gfx.fit(c, f, "Only armor pieces can have a trim.", ix + 10, y + 92, iw - 20, Theme.MUTED); return; }
        String cp = trimOf(it, 0), cm = trimOf(it, 1);
        Gfx.text(c, f, "Pattern", ix + 10, y + 90, Theme.MUTED);
        int cols = 3, cw = (iw - 16 - (cols - 1) * 3) / cols, ch = 16, gy = y + 102;
        for (int i = 0; i < PATTERNS.length; i++) {
            String p = PATTERNS[i];
            ui.button(c, f, KitData.nice(p), null, ix + 8 + (i % cols) * (cw + 3), gy + (i / cols) * (ch + 2), cw, ch, p.equals(cp) ? 2 : 0, () -> { setTrim(it, p, cm.isEmpty() ? "gold" : cm); changed(); });
        }
        int my0 = gy + ((PATTERNS.length + cols - 1) / cols) * (ch + 2) + 6;
        Gfx.text(c, f, "Material", ix + 10, my0, Theme.MUTED);
        for (int i = 0; i < MATERIALS.length; i++) {
            String m = MATERIALS[i]; int bx = ix + 8 + (i % cols) * (cw + 3), by = my0 + 12 + (i / cols) * (ch + 2);
            ui.button(c, f, KitData.nice(m), null, bx, by, cw, ch, m.equals(cm) ? 2 : 0, () -> { setTrim(it, cp.isEmpty() ? "sentry" : cp, m); changed(); });
            Gfx.rr(c, bx + 3, by + 4, 8, 8, 2, MAT_COL[i]);
        }
        int ry = my0 + 12 + ((MATERIALS.length + cols - 1) / cols) * (ch + 2) + 4;
        if (ry + 18 < y + h) ui.button(c, f, "Remove trim", Icons.item("barrier"), ix + 8, ry, iw - 16, 18, 0, () -> { setTrim(it, "", ""); changed(); });
    }

    private void swapList(DrawContext c, TextRenderer f, SlotItem cur) {
        List<ItemDef> items = new ArrayList<>(); String q = swapQ.toLowerCase(Locale.ROOT);
        int want = sel.equals("armor.head") ? 0 : sel.equals("armor.chest") ? 1 : sel.equals("armor.legs") ? 2 : sel.equals("armor.feet") ? 3 : -1;
        for (ItemDef d : KitData.ITEMS) {
            int es = KitData.equipSlotFor(d);
            if (want >= 0 && es != want) continue;
            if (want < 0 && es >= 0 && !sel.startsWith("hotbar") && !sel.startsWith("inventory") && !sel.startsWith("weapon")) continue;
            if (!q.isEmpty() && !d.name().toLowerCase(Locale.ROOT).contains(q)) continue;
            items.add(d);
        }
        swapLv.render(ui, c, ix + 6, y + 110, iw - 12, h - 118, items.size(), -1, (cc, i, x0, y0, w0, h0, sl, hv) -> {
            ItemDef d = items.get(i);
            cc.drawItem(Icons.forDef(d.mcId(), d.comp()), x0 + 4, y0 + (h0 - 16) / 2);
            Gfx.fit(cc, f, d.name(), x0 + 26, y0 + (h0 - 8) / 2, w0 - 30, Theme.TEXT);
        }, i -> {
            ItemDef d = items.get(i);
            SlotItem n = new SlotItem(); n.key = d.key(); n.count = cur != null ? cur.count : 1;
            if (d.mcId().equals("arrow") || d.mcId().equals("cobblestone") || d.mcId().equals("obsidian")) n.count = 64;
            slots.put(sel, n); changed(); tab = 0; host.rebuild();
        });
    }

    // ------------------------------------------------------------------ start / confirm / loading screens
    private void drawGate(DrawContext c, TextRenderer f) {
        int cw = Math.min(w - 20, 420), cx = x + (w - cw) / 2, cy = y + 20;
        if (state == 0) {
            Gfx.card(c, f, cx, cy, cw, 110, "Kit Studio", "Edit any server kit with a live armor stand preview");
            Gfx.fit(c, f, "Open it from Server Kits with the Edit button next to a kit.", cx + 12, cy + 34, cw - 24, Theme.MUTED);
            ui.button(c, f, "Import what I'm holding now", Icons.item("hopper"), cx + 12, cy + 56, cw - 24, 22, 1, () -> { kitName = "my_kit"; newName = "my_kit"; slots.clear(); slots.putAll(readInventory()); changed(); state = 3; host.rebuild(); });
            return;
        }
        if (state == 1) {
            Gfx.card(c, f, cx, cy, cw, 190, "Edit kit: " + kitName, null);
            int ty = cy + 30;
            for (String l : Gfx.wrap(f, "To read a server kit, this gives it to you and reads your inventory. That replaces what you are carrying. A copy of your current items is kept so you can put them back with Restore.", cw - 24)) { Gfx.text(c, f, l, cx + 12, ty, Theme.TEXT); ty += 11; }
            ui.button(c, f, "Load kit into my inventory", Icons.item("chest"), cx + 12, cy + 100, cw - 24, 22, 1, () -> {
                backup = readInventory();
                String me = Mc.selfName();
                VexLink.queue(List.of("clear @s", "vexbot givekit " + kitName + " " + (me.isEmpty() ? "@s" : me)));
                readAt = System.currentTimeMillis() + 1800; state = 2; host.rebuild();
            });
            ui.button(c, f, "I already have it, read my inventory", Icons.item("hopper"), cx + 12, cy + 128, cw - 24, 20, 0, () -> { backup = null; slots.clear(); slots.putAll(readInventory()); changed(); state = 3; host.rebuild(); });
            ui.button(c, f, "Cancel", null, cx + 12, cy + 154, cw - 24, 20, 0, () -> { state = 0; EquipmentPage.showServerKits(); host.rebuild(); });
            return;
        }
        // loading
        Gfx.card(c, f, cx, cy, cw, 80, "Loading " + kitName + "...", null);
        float t = (System.currentTimeMillis() % 1200) / 1200f;
        Gfx.rr(c, cx + 12, cy + 44, cw - 24, 8, 4, Theme.INPUT);
        Gfx.rr(c, cx + 12 + (int) ((cw - 24 - 60) * Math.abs(2 * t - 1)), cy + 44, 60, 8, 4, Theme.ACCENT);
        if (System.currentTimeMillis() >= readAt && VexLink.queued() == 0) { slots.clear(); slots.putAll(readInventory()); changed(); state = 3; host.rebuild(); }
    }

    @Override public boolean scrolled(double a) {
        if (state != 3) return false;
        if (ui.mx >= ix) return tab == 0 ? enchLv.wheel(a, 40, h - 160) : tab == 2 ? swapLv.wheel(a, 120, h - 110) : false;
        if (ui.mx < px + pw) { tilt = Math.max(-40, Math.min(40, tilt + (float) a * 4)); return true; }
        return false;
    }
}
