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
        for (String m : new String[]{"netherite", "diamond", "iron"}) {
            item(m + "_helmet", "Armor", ""); item(m + "_chestplate", "Armor", ""); item(m + "_leggings", "Armor", ""); item(m + "_boots", "Armor", "");
        }
        item("elytra", "Armor", "");
        for (String m : new String[]{"netherite", "diamond", "iron", "stone"}) item(m + "_sword", "Weapons", "");
        for (String m : new String[]{"netherite", "diamond", "iron"}) item(m + "_axe", "Weapons", "");
        item("mace", "Weapons", ""); item("shield", "Weapons", ""); item("netherite_pickaxe", "Weapons", "");
        item("bow", "Ranged", ""); item("crossbow", "Ranged", ""); item("trident", "Ranged", ""); item("arrow", "Ranged", ""); item("spectral_arrow", "Ranged", ""); item("wind_charge", "Ranged", "");
        for (String s : new String[]{"totem_of_undying", "ender_pearl", "end_crystal", "respawn_anchor", "glowstone", "obsidian", "cobweb", "tnt", "firework_rocket", "water_bucket", "lava_bucket", "flint_and_steel", "tnt_minecart", "cobblestone"}) item(s, "Combat", "");
        pot("splash_healing", "splash_potion", "strong_healing", "Splash Healing II");
        pot("splash_swiftness", "splash_potion", "strong_swiftness", "Splash Speed II");
        pot("splash_strength", "splash_potion", "strong_strength", "Splash Strength II");
        pot("splash_fire_res", "splash_potion", "fire_resistance", "Splash Fire Resistance");
        pot("drink_healing", "potion", "strong_healing", "Healing II");
        pot("drink_swiftness", "potion", "strong_swiftness", "Speed II");
        pot("drink_strength", "potion", "strong_strength", "Strength II");
        pot("drink_fire_res", "potion", "fire_resistance", "Fire Resistance");
        for (String s : new String[]{"golden_apple", "enchanted_golden_apple", "cooked_beef", "golden_carrot", "cooked_porkchop"}) item(s, "Food", "");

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
        ItemDef d = def(it.key);
        if (d == null) return null;
        List<String> comps = new ArrayList<>();
        if (!d.comp().isEmpty()) comps.add(d.comp());
        if (!it.ench.isEmpty()) {
            StringBuilder sb = new StringBuilder("enchantments={");
            boolean first = true;
            for (var en : it.ench.entrySet()) { if (en.getValue() <= 0) continue; if (!first) sb.append(','); first = false; sb.append("\"minecraft:").append(en.getKey()).append("\":").append(en.getValue()); }
            sb.append('}');
            if (!first) comps.add(sb.toString());
        }
        String item = "minecraft:" + d.mcId() + (comps.isEmpty() ? "" : "[" + String.join(",", comps) + "]");
        return "item replace entity " + target + " " + slot + " with " + item + (it.count > 1 ? " " + it.count : "");
    }

    public static List<String> applyCommands(String target, Map<String, SlotItem> slots, boolean clearFirst) {
        List<String> out = new ArrayList<>();
        if (clearFirst) out.add("clear " + target);
        for (var e : slots.entrySet()) { String c = slotCommand(target, e.getKey(), e.getValue()); if (c != null) out.add(c); }
        return out;
    }
}
