package dev.vexcontrol.vex;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.ControlScreen;
import dev.vexcontrol.ui.Icons;
import net.minecraft.item.ItemStack;

import java.util.*;

/** The Quick Actions shown on Home. They reference real catalog operations, so they can never be unsupported commands. */
public final class QuickActions {
    public static final String[] ICONS = {"zombie_spawn_egg", "barrier", "white_banner", "repeater", "iron_sword", "diamond_sword", "shield", "bow", "compass",
        "clock", "chest", "ender_pearl", "tnt", "redstone", "lever", "golden_apple", "totem_of_undying", "map", "bell", "name_tag", "lead", "saddle", "paper"};
    public static final String[][] NAV = {{"Open Bots", "Bots", "armor_stand"}, {"Open Teams", "Teams", "white_banner"}, {"Open SMP", "SMP", "grass_block"},
        {"Open Arena", "Arena", "iron_sword"}, {"Open Equipment", "Equipment", "chest"}, {"Open Settings", "Settings", "repeater"}};
    private QuickActions() {}

    public static ConfigStore.QA op(String label, String icon, String opId, String... kv) {
        ConfigStore.QA q = new ConfigStore.QA(); q.label = label; q.icon = icon; q.kind = "op"; q.ref = opId;
        for (int i = 0; i + 1 < kv.length; i += 2) q.args.put(kv[i], kv[i + 1]);
        return q;
    }
    public static ConfigStore.QA nav(String label, String icon, String tab) {
        ConfigStore.QA q = new ConfigStore.QA(); q.label = label; q.icon = icon; q.kind = "nav"; q.ref = tab; return q;
    }
    public static List<ConfigStore.QA> defaults() {
        List<ConfigStore.QA> l = new ArrayList<>();
        l.add(op("Spawn Bot", "zombie_spawn_egg", "bots:Spawn bot"));
        l.add(op("Spawn 5 Bots", "zombie_spawn_egg", "bots:Mass spawn", "count", "5"));
        l.add(op("Remove All Bots", "barrier", "bots:Remove all bots"));
        l.add(op("Freeze Movement", "lead", "movement:Freeze movement"));
        l.add(op("Unfreeze Movement", "saddle", "movement:Unfreeze movement"));
        l.add(op("Random Play Style", "bow", "behaviour:Random play style"));
        l.add(op("Stop Wandering", "lead", "tools:Any command", "command", "vexbot settings wander false"));
        l.add(op("Allow Wandering", "oak_boat", "tools:Any command", "command", "vexbot settings wander true"));
        l.add(nav("Open Teams", "white_banner", "Teams"));
        l.add(nav("Open Settings", "repeater", "Settings"));
        return l;
    }
    /** Ready-made one-click buttons the Home editor can add. */
    public static final String[][] PRESETS = {
        {"Retreat when low: on", "golden_apple", "vexbot settings retreat true"}, {"Retreat when low: off", "rotten_flesh", "vexbot settings retreat false"},
        {"Use potions: on", "splash_potion", "vexbot settings usepotions true"}, {"Revenge mode: on", "iron_sword", "vexbot settings revengemode true"},
        {"Revenge mode: off", "wooden_sword", "vexbot settings revengemode false"}, {"Auto-target: on", "bow", "vexbot settings autotarget true"},
        {"Auto-target: off", "barrier", "vexbot settings autotarget false"}, {"Bunnyhop: smart", "rabbit_foot", "vexbot settings bunnyhop smart"},
        {"Pick up loot: on", "hopper", "vexbot settings pickuploot true"}, {"Use cobwebs: on", "cobweb", "vexbot settings usecobwebs true"},
        {"Elytra mace combo: on", "mace", "vexbot settings elytramace true"}, {"Silent messages: on", "bell", "vexbot settings silent true"},
        {"Bots ignore creative", "command_block", "vexbot settings ignorecreative true"}, {"List teams", "white_banner", "vexbot team list"},
        {"Leave my team", "oak_door", "vexbot team leave"}, {"Wander: off", "lead", "vexbot settings wander false"},
        {"Null x20 cluster here", "ender_eye", "vexbot null portalspawn ~ ~ ~ 20 3 cluster"}, {"Null x10 square here", "ender_eye", "vexbot null portalspawn ~ ~ ~ 10 3 square"},
        {"Null: join my team", "name_tag", "vexbot null config jointeam true"}, {"Null: break portals", "obsidian", "vexbot null config breakportal true"},
        {"Null: keep portals", "crying_obsidian", "vexbot null config breakportal false"}, {"Totem of Null", "totem_of_undying", "vexbot null totemofnull"},
        {"Null grief 30s", "tnt", "vexbot null grief 30 5 false"}, {"Stop Null grief", "barrier", "vexbot null grief stop"},
        {"List bots", "book", "vexbot list"}, {"Kill all bots", "wither_skeleton_skull", "vexbot kill"}, {"Freeze bots", "blue_ice", "vexbot movement freeze"},
        {"Unfreeze bots", "magma_block", "vexbot movement unfreeze"}, {"Random gear (all)", "chest", "vexbot randomgear"}, {"Show settings", "writable_book", "vexbot settings list"},
        {"Playstyle: aggressive", "iron_sword", "vexbot playstyle aggressive"}, {"Playstyle: defensive", "shield", "vexbot playstyle defensive"},
        {"Elytra mace: off", "elytra", "vexbot settings elytramace false"}, {"Use potions: off", "glass_bottle", "vexbot settings usepotions false"},
        {"Mace + totem: on", "mace", "vexbot settings macetotem true"}, {"Pearls: on", "ender_pearl", "vexbot settings enderpearl true"},
        {"Shoot ghasts: on", "ghast_tear", "vexbot settings shootghasts true"}, {"Free-for-all: start", "diamond_sword", "vexbot ffa start"},
        {"Free-for-all: stop", "barrier", "vexbot ffa stop"}, {"Event triggers: list", "bell", "vexbot when list"}, {"Stop all attacks", "barrier", "vexbot attack stop"},
        {"Version / info", "paper", "vexbot version"}};
    public static void addPreset(String[] p) { list().add(op(p[0], p[1], "tools:Any command", "command", p[2])); ConfigStore.save(); }
    public static List<ConfigStore.QA> list() {
        if (ConfigStore.data.quickActions == null) ConfigStore.data.quickActions = defaults();
        return ConfigStore.data.quickActions;
    }
    public static void restoreDefaults() { ConfigStore.data.quickActions = defaults(); ConfigStore.save(); }
    public static ItemStack icon(ConfigStore.QA q) {
        if ((q.icon == null || q.icon.isEmpty()) && "op".equals(q.kind)) {
            java.util.Optional<dev.vexcontrol.vex.Operation> o = Catalog.byId(q.ref);
            if (o.isPresent()) return Icons.forOp(o.get());
        }
        return Icons.item(q.icon == null || q.icon.isEmpty() ? "paper" : q.icon);
    }

    public static void run(ConfigStore.QA q, ControlScreen host) {
        if (q.kind.equals("nav")) { host.openTab(q.ref); return; }
        Optional<Operation> op = Catalog.byId(q.ref);
        if (op.isEmpty()) { dev.vexcontrol.ui.Toasts.push("Action no longer exists: " + q.label, dev.vexcontrol.ui.Toasts.BAD); return; }
        VexLink.run(op.get(), q.args);
    }
    public static String summary(ConfigStore.QA q) {
        if (q.kind.equals("nav")) return "Opens the " + q.ref + " tab";
        Optional<Operation> op = Catalog.byId(q.ref);
        if (op.isEmpty()) return "Unavailable";
        String b = VexLink.build(op.get(), q.args);
        return b == null ? "Needs a value (fill the fields)" : "/" + b;
    }
}
