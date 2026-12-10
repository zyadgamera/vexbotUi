package dev.vexcontrol.kit;

import dev.vexcontrol.config.ConfigStore.SlotItem;

import java.util.*;

/** Item + enchantment tables for the kit editor, and the vanilla commands that apply a kit. */
public final class KitData {
    public record ItemDef(String key, String mcId, String name, String cat, String comp) {}
    public record Ench(String id, String name, int max, boolean pvp) {}

    public static final List<ItemDef> ITEMS = new ArrayList<>();
    private static final Map<String, List<Ench>> ENCH = new HashMap<>();
    public static final String[] CATS = {"All", "Armor", "Weapons", "Ranged", "Combat", "Potions", "Food"};
    public static final String[] SLOTS_EQUIP = {"armor.head", "armor.chest", "armor.legs", "armor.feet", "weapon.offhand"};
    public static final String[] EQUIP_NAMES = {"Helmet", "Chestplate", "Leggings", "Boots", "Offhand"};

    private static void item(String id, String cat, String ench) { ITEMS.add(new ItemDef(id, id, nice(id), cat, "")); }
    private static void pot(String key, String mc, String pot, String name) { ITEMS.add(new ItemDef(key, mc, name, "Potions", "potion_contents={potion:\"minecraft:" + pot + "\"}")); }
    public static String nice(String id) {
        StringBuilder sb = new StringBuilder();
        for (String p : id.split("_")) { if (p.isEmpty()) continue; if (sb.length() > 0) sb.append(' '); sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)); }
        return sb.toString();
    }

    static {
        for (String m : new String[]{"netherite", "diamond", "iron", "golden", "chainmail", "leather"}) {
            item(m + "_helmet", "Armor", ""); item(m + "_chestplate", "Armor", ""); item(m + "_leggings", "Armor", ""); item(m + "_boots", "Armor", "");
        }
        item("elytra", "Armor", ""); item("turtle_helmet", "Armor", "");
        for (String m : new String[]{"netherite", "diamond", "iron", "golden", "stone", "wooden"}) item(m + "_sword", "Weapons", "");
        for (String m : new String[]{"netherite", "diamond", "iron"}) item(m + "_axe", "Weapons", "");
        item("mace", "Weapons", ""); item("shield", "Weapons", ""); item("netherite_pickaxe", "Weapons", "");
        item("bow", "Ranged", ""); item("crossbow", "Ranged", ""); item("trident", "Ranged", ""); item("arrow", "Ranged", ""); item("spectral_arrow", "Ranged", ""); item("wind_charge", "Ranged", "");
        for (String s : new String[]{"totem_of_undying", "ender_pearl", "end_crystal", "respawn_anchor", "glowstone", "obsidian", "cobweb", "tnt", "firework_rocket", "water_bucket", "lava_bucket", "flint_and_steel", "tnt_minecart", "cobblestone"}) item(s, "Combat", "");
        String[][] pots = {
            {"healing", "strong_healing", "Healing II"}, {"swiftness", "strong_swiftness", "Speed II"}, {"strength", "strong_strength", "Strength II"},
            {"fire_res", "long_fire_resistance", "Fire Resistance (long)"}, {"regeneration", "strong_regeneration", "Regeneration II"},
            {"resistance", "strong_turtle_master", "Turtle Master II"}, {"slow_falling", "long_slow_falling", "Slow Falling (long)"},
            {"leaping", "strong_leaping", "Leaping II"}, {"invisibility", "long_invisibility", "Invisibility (long)"}, {"night_vision", "long_night_vision", "Night Vision (long)"},
            {"water_breathing", "long_water_breathing", "Water Breathing (long)"}, {"harming", "strong_harming", "Harming II"}, {"poison", "strong_poison", "Poison II"},
            {"weakness", "long_weakness", "Weakness (long)"}, {"slowness", "strong_slowness", "Slowness IV"}};
        for (String[] pt : pots) pot("splash_" + pt[0], "splash_potion", pt[1], "Splash " + pt[2]);
        for (String[] pt : pots) pot("drink_" + pt[0], "potion", pt[1], pt[2]);
        for (String s : new String[]{"experience_bottle", "ender_chest", "shulker_box", "anvil", "powder_snow_bucket", "scaffolding", "ladder", "slime_block", "piston", "sticky_piston", "bone_meal", "fishing_rod", "shears"}) item(s, "Combat", "");
        for (String s : new String[]{"golden_apple", "enchanted_golden_apple", "cooked_beef", "golden_carrot", "cooked_porkchop", "cooked_chicken", "cooked_mutton", "baked_potato", "cooked_salmon", "bread", "suspicious_stew"}) item(s, "Food", "");

        // enchant tables: id:max, '*' = recommended for PvP
        String prot = "protection:4*,blast_protection:4,fire_protection:4,projectile_protection:4,thorns:3,unbreaking:3*,mending:1*";
        e("helmet", prot + ",respiration:3,aqua_affinity:1");
        e("chestplate", prot); e("leggings", prot + ",swift_sneaking:3");
        e("boots", prot + ",feather_falling:4*,depth_strider:3,soul_speed:3");
        e("sword", "sharpness:5*,smite:5,bane_of_arthropods:5,knockback:2,fire_aspect:2,looting:3,sweeping_edge:3*,unbreaking:3*,mending:1*");
        e("axe", "sharpness:5*,smite:5,bane_of_arthropods:5,efficiency:5*,unbreaking:3*,mending:1*");
        e("mace", "density:5*,breach:4,wind_burst:3,smite:5,bane_of_arthropods:5,fire_aspect:2,unbreaking:3*,mending:1*");
        e("bow", "power:5*,punch:2,flame:1,infinity:1,unbreaking:3*,mending:1*");
        e("crossbow", "quick_charge:3*,multishot:1,piercing:4,unbreaking:3*,mending:1*");
        e("trident", "impaling:5*,loyalty:3,riptide:3,channeling:1,unbreaking:3*,mending:1*");
        e("shield", "unbreaking:3*,mending:1*"); e("elytra", "unbreaking:3*,mending:1*");
        e("pickaxe", "efficiency:5*,unbreaking:3*,mending:1*,fortune:3");
    }

    private static void e(String cat, String spec) {
        List<Ench> l = new ArrayList<>();
        for (String s : spec.split(",")) { boolean pvp = s.endsWith("*"); s = s.replace("*", ""); String[] p = s.split(":"); l.add(new Ench(p[0], nice(p[0]), Integer.parseInt(p[1]), pvp)); }
        ENCH.put(cat, l);
    }

    // ---- enchantment choices (so you decide which protection / damage type you want) ----
    public record Group(String label, String[] ids) {}
    public static final Group[] PREF_GROUPS = {
        new Group("Protection type", new String[]{"protection", "blast_protection", "fire_protection", "projectile_protection"}),
        new Group("Damage type", new String[]{"sharpness", "smite", "bane_of_arthropods"}),
        new Group("Mace damage", new String[]{"density", "breach", "smite", "bane_of_arthropods"}),
        new Group("Bow", new String[]{"infinity", "mending"}),
        new Group("Crossbow", new String[]{"multishot", "piercing"})};
    private static final String[][] EXCL_EXTRA = {{"riptide", "loyalty"}, {"riptide", "channeling"}};
    private static final Map<String, String> PREF = new HashMap<>();

    private static boolean has(List<Ench> en, String id) { for (Ench e : en) if (e.id().equals(id)) return true; return false; }
    /** The choice group that applies to this item (its first id must be on the item), or null. */
    public static Group groupFor(List<Ench> en) {
        for (Group g : PREF_GROUPS) if (has(en, g.ids()[0])) { int n = 0; for (String id : g.ids()) if (has(en, id)) n++; if (n >= 2) return g; }
        return null;
    }
    public static String pref(Group g, List<Ench> en) {
        String v = PREF.get(g.label());
        if (v != null && has(en, v)) return v;
        for (String id : g.ids()) if (has(en, id)) return id;
        return g.ids()[0];
    }
    public static void nextPref(Group g, List<Ench> en) {
        List<String> opts = new ArrayList<>(); for (String id : g.ids()) if (has(en, id)) opts.add(id);
        int i = opts.indexOf(pref(g, en)); PREF.put(g.label(), opts.get((i + 1) % opts.size()));
    }
    /** Should "Max all" / "PvP set" include this enchantment? Conflicting types are limited to the one you picked. */
    public static boolean wanted(Ench e, List<Ench> en) {
        if (e.id().equals("riptide") && (has(en, "loyalty") || has(en, "channeling"))) return false;
        Group g = groupFor(en);
        if (g != null && Arrays.asList(g.ids()).contains(e.id())) return e.id().equals(pref(g, en));
        return true;
    }
    /** Adding this enchantment removes the ones it cannot coexist with. */
    public static void applyExclusive(Map<String, Integer> ench, String id) {
        for (Group g : PREF_GROUPS) if (Arrays.asList(g.ids()).contains(id)) for (String o : g.ids()) if (!o.equals(id)) ench.remove(o);
        for (String[] g : EXCL_EXTRA) if (Arrays.asList(g).contains(id)) for (String o : g) if (!o.equals(id)) ench.remove(o);
    }

    /** Enchants whose PvP-set membership the user may switch (the protection types and thorns follow the choice group instead). */
    public static boolean pvpEditable(Ench e) { return !(e.id().equals("thorns") || e.id().endsWith("_protection") && !e.id().equals("protection")); }
    public static boolean isPvp(Ench e) {
        var d = dev.vexcontrol.config.ConfigStore.data;
        if (d.pvpOff.contains(e.id())) return false;
        if (d.pvpOn.contains(e.id())) return true;
        return e.pvp();
    }
    public static void togglePvp(Ench e) {
        var d = dev.vexcontrol.config.ConfigStore.data; boolean now = !isPvp(e);
        d.pvpOn.remove(e.id()); d.pvpOff.remove(e.id());
        if (now != e.pvp()) (now ? d.pvpOn : d.pvpOff).add(e.id());
        dev.vexcontrol.config.ConfigStore.save();
    }
    public static ItemDef def(String key) { for (ItemDef d : ITEMS) if (d.key().equals(key)) return d; return null; }

    private static String enchCat(ItemDef d) {
        String id = d.mcId();
        for (String s : new String[]{"helmet", "chestplate", "leggings", "boots", "sword", "axe", "mace", "bow", "crossbow", "trident", "shield", "elytra", "pickaxe"})
            if (id.endsWith("_" + s) || id.equals(s)) return s;
        return null;
    }

    public static List<Ench> enchantsFor(ItemDef d) { String c = d == null ? null : enchCat(d); return c == null ? List.of() : ENCH.get(c); }

    /** Where does this item sensibly go? -1 = any slot. */
    public static int equipSlotFor(ItemDef d) {
        String id = d.mcId();
        if (id.endsWith("_helmet")) return 0; if (id.endsWith("_chestplate") || id.equals("elytra")) return 1;
        if (id.endsWith("_leggings")) return 2; if (id.endsWith("_boots")) return 3; return -1;
    }

    public static List<String> allSlots() {
        List<String> s = new ArrayList<>(Arrays.asList(SLOTS_EQUIP));
        for (int i = 0; i < 9; i++) s.add("hotbar." + i);
        for (int i = 0; i < 27; i++) s.add("inventory." + i);
        return s;
    }

    public static String slotCommand(String target, String slot, SlotItem it) {
        String mc = itemId(it);
        if (mc.isEmpty()) return null;
        ItemDef d = def(it.key);
        List<String> comps = new ArrayList<>();
        if (d != null && !d.comp().isEmpty()) comps.add(d.comp());
        if (it.extra != null && !it.extra.isEmpty()) comps.add(it.extra);
        if (!it.ench.isEmpty()) {
            StringBuilder sb = new StringBuilder("enchantments={");
            boolean first = true;
            for (var en : it.ench.entrySet()) { if (en.getValue() <= 0) continue; if (!first) sb.append(','); first = false; sb.append("\"minecraft:").append(en.getKey()).append("\":").append(en.getValue()); }
            sb.append('}');
            if (!first) comps.add(sb.toString());
        }
        String item = "minecraft:" + mc + (comps.isEmpty() ? "" : "[" + String.join(",", comps) + "]");
        return "item replace entity " + target + " " + slot + " with " + item + (it.count > 1 ? " " + it.count : "");
    }

    /** The plain item id (no namespace) of a slot item, catalogue or imported. */
    public static String itemId(SlotItem it) { ItemDef d = def(it.key); return d != null ? d.mcId() : (it.id == null ? "" : it.id); }
    /** Item as a give-style string, e.g. minecraft:iron_helmet[trim={...}]. */
    public static String itemString(SlotItem it) {
        String c = slotCommand("@s", "x", it);
        if (c == null) return null;
        int i = c.indexOf(" with "); String r = c.substring(i + 6);
        return it.count > 1 && r.endsWith(" " + it.count) ? r.substring(0, r.length() - (" " + it.count).length()) : r;
    }
    public static List<String> applyCommands(String target, Map<String, SlotItem> slots, boolean clearFirst) {
        List<String> out = new ArrayList<>();
        if (clearFirst) out.add("clear " + target);
        for (var e : slots.entrySet()) { String c = slotCommand(target, e.getKey(), e.getValue()); if (c != null) out.add(c); }
        return out;
    }
}
