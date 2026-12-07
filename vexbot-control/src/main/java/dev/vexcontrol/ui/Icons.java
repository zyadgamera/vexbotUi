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

    public static ItemStack forOp(Operation o) {
        String l = o.label().toLowerCase();
        if (l.contains("remove") || l.contains("delete") || l.contains("clear")) return item("barrier");
        if (l.contains("spawn")) return item("zombie_spawn_egg");
        if (l.contains("follow")) return item("lead");
        if (l.contains("path")) return item("filled_map");
        if (l.contains("record") || l.contains("pov")) return item("ender_eye");
        if (l.contains("kit") || l.contains("gear")) return item("chest");
        if (l.contains("skin")) return item("player_head");
        if (l.contains("nick") || l.contains("name")) return item("name_tag");
        if (l.contains("difficulty") || l.contains("style")) return item("diamond_sword");
        if (l.contains("hide")) return item("glass");
        if (l.contains("freeze")) return item("blue_ice");
        return switch (o.tab()) {
            case "bots" -> item("armor_stand"); case "teams" -> item("white_banner"); case "behaviour" -> item("redstone");
            case "movement" -> item("leather_boots"); case "appearance" -> item("leather_chestplate"); case "equipment" -> item("chest");
            case "extensions" -> item("piston"); default -> item("spyglass");
        };
    }
}
