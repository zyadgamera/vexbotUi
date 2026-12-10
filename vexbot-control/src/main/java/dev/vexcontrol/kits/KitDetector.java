package dev.vexcontrol.kits;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.tree.CommandNode;
import dev.vexcontrol.compat.Mc;
import net.minecraft.client.network.ClientPlayNetworkHandler;

import java.util.*;

/**
 * Detects server kit commands from the command tree the server sent to this client.
 * A command present in that tree is evidence the player may run it; kit NAMES are only
 * what the server offers as tab-completion. Nothing is invented: anything not seen is "Unknown".
 */
public final class KitDetector {
    public record Kit(String name, String command, String status) {}

    private static final String[] ROOTS = {"kit", "kits", "ekit", "essentials:kit", "essentials:ekit", "cmi:kit", "kitpvp", "pkits"};
    public static final List<Kit> KITS = new ArrayList<>();
    public static final List<String> COMMANDS = new ArrayList<>();
    public static String status = "Not scanned";
    public static long lastScan;
    private static boolean pending;
    private static long deadline;

    private static CommandDispatcher<net.minecraft.client.network.ClientCommandSource> dispatcher() {
        ClientPlayNetworkHandler h = Mc.client().getNetworkHandler();
        return h == null ? null : h.getCommandDispatcher();
    }

    public static void scan() {
        KITS.clear(); COMMANDS.clear(); lastScan = System.currentTimeMillis();
        CommandDispatcher<net.minecraft.client.network.ClientCommandSource> d = dispatcher();
        if (d == null) { status = "Not connected to a server"; return; }
        Set<String> seen = new LinkedHashSet<>();
        for (CommandNode<net.minecraft.client.network.ClientCommandSource> n : d.getRoot().getChildren()) {
            String nm = n.getName();
            for (String r : ROOTS) if (nm.equalsIgnoreCase(r)) seen.add(nm);
        }
        boolean vex = dev.vexcontrol.vex.CommandTree.hasRoot("vexbot");
        COMMANDS.addAll(seen);
        if (seen.isEmpty() && !vex) { status = "No kit command visible to you on this server"; return; }
        status = "Asking the server for kit names...";
        pending = true; deadline = System.currentTimeMillis() + 6000;
        if (vex) {
            try {
                ParseResults<net.minecraft.client.network.ClientCommandSource> p = d.parse("vexbot givekit ", Mc.client().getNetworkHandler().getCommandSource());
                d.getCompletionSuggestions(p).thenAccept(s -> {
                    synchronized (KITS) {
                        Set<String> have = new HashSet<>(); for (Kit k : KITS) have.add(k.name.toLowerCase());
                        for (var sg : s.getList()) {
                            String name = sg.getText();
                            if (name.isEmpty() || name.equalsIgnoreCase("list") || !have.add(name.toLowerCase())) continue;
                            KITS.add(new Kit(name, "vexbot givekit " + name, "VexBot kit"));
                        }
                    }
                });
            } catch (Throwable t) { status = "Scan error: " + t.getClass().getSimpleName(); }
        }
        for (String root : seen) {
            try {
                ParseResults<net.minecraft.client.network.ClientCommandSource> p = d.parse(root + " ", Mc.client().getNetworkHandler().getCommandSource());
                d.getCompletionSuggestions(p).thenAccept(s -> {
                    synchronized (KITS) {
                        for (var sg : s.getList()) {
                            String name = sg.getText();
                            if (name.isEmpty() || KITS.stream().anyMatch(k -> k.name.equalsIgnoreCase(name))) continue;
                            KITS.add(new Kit(name, root + " " + name, "Listed by server (contents/permission unverified)"));
                        }
                    }
                });
            } catch (Throwable t) { status = "Scan error: " + t.getClass().getSimpleName(); }
        }
    }

    public static void tick() {
        if (!pending) return;
        if (System.currentTimeMillis() < deadline) return;
        pending = false;
        synchronized (KITS) {
            status = KITS.isEmpty()
                ? "Kit command exists (/" + String.join(", /", COMMANDS) + ") but the server did not list kit names"
                : KITS.size() + " kits found on the server";
        }
    }

    /** Whether the kit command syntax can target other players. Cannot be verified from the client. */
    public static String botGiveSupport() { return "Unknown - depends on server plugin; VexBot's own givekit is verified-by-design only"; }
}
