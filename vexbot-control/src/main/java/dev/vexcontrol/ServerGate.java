package dev.vexcontrol;

import dev.vexcontrol.config.ConfigStore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

/** Limits the mod's keys to the servers the player typed in the mod settings (empty list = every server). */
public final class ServerGate {
    private ServerGate() {}

    public static String current() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ServerInfo si = mc.getCurrentServerEntry();
        if (si != null && si.address != null) return si.address;
        return mc.isInSingleplayer() ? "singleplayer" : "";
    }

    private static String norm(String s) { return s == null ? "" : s.trim().toLowerCase(java.util.Locale.ROOT).replaceAll(":\\d+$", ""); }

    public static boolean listed(String ip) {
        String a = norm(current()), b = norm(ip);
        return !b.isEmpty() && !a.isEmpty() && (a.equals(b) || a.endsWith("." + b));
    }

    public static boolean limited() { var l = ConfigStore.data.serverIps; return l != null && !l.isEmpty(); }

    /** True when the menu key may work here. */
    public static boolean allowed() {
        if (!limited()) return true;
        for (String ip : ConfigStore.data.serverIps) if (listed(ip)) return true;
        return false;
    }

    /** True when action keybinds may work here. */
    public static boolean allowedForBinds() { return !ConfigStore.data.gateAllKeys || allowed(); }
}
