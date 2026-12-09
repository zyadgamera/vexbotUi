package dev.vexcontrol.ui;

import dev.vexcontrol.vex.Operation;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Minecraft-style icons = real vanilla item textures. */
public final class Icons {
    private static final Map<String, ItemStack> CACHE = new HashMap<>();
    private Icons() {}

    public static ItemStack item(String id) {
        return CACHE.computeIfAbsent(id, k -> new ItemStack(Registries.ITEM.get(Identifier.of("minecraft", k))));
    }

    private static final String[][] KEYS = {
        {"remove all", "tnt"}, {"remove", "barrier"}, {"delete", "barrier"}, {"clear", "barrier"}, {"stop", "barrier"}, {"cancel", "barrier"},
        {"mass spawn", "zombie_spawn_egg"}, {"spawn", "zombie_spawn_egg"}, {"unfollow", "shears"}, {"follow", "lead"},
        {"mine", "iron_pickaxe"}, {"attack", "iron_sword"}, {"difficulty", "diamond_sword"}, {"style", "bow"}, {"protect", "shield"},
        {"go to player", "ender_pearl"}, {"go to", "compass"}, {"goto", "compass"}, {"path", "filled_map"}, {"record", "ender_eye"}, {"pov", "ender_eye"},
        {"kit", "chest"}, {"gear", "iron_chestplate"}, {"armor", "iron_chestplate"}, {"effect", "potion"}, {"skin", "player_head"},
        {"nick", "name_tag"}, {"name", "name_tag"}, {"hide", "glass"}, {"freeze", "blue_ice"}, {"formation", "white_banner"},
        {"any command", "command_block"}, {"list", "book"}, {"teleport", "ender_pearl"}, {"ally", "golden_apple"}};

    public static ItemStack forOp(Operation o) {
        String l = o.label().toLowerCase();
        for (String[] k : KEYS) if (l.contains(k[0])) return item(k[1]);
        return switch (o.tab()) {
            case "bots" -> item("armor_stand"); case "teams" -> item("white_banner"); case "behaviour" -> item("redstone");
            case "movement" -> item("leather_boots"); case "appearance" -> item("leather_chestplate"); case "equipment" -> item("chest");
            case "extensions" -> item("piston"); default -> item("spyglass");
        };
    }
}
