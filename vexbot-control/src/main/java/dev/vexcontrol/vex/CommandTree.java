package dev.vexcontrol.vex;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import dev.vexcontrol.compat.Mc;
import net.minecraft.client.network.ClientCommandSource;
import net.minecraft.client.network.ClientPlayNetworkHandler;

import java.util.*;

/** Reads the command tree the server sent to this client, so syntax shown in the UI is what the server really accepts. */
public final class CommandTree {
    private static long at;
    private static List<String> cache = List.of();
    private CommandTree() {}

    /** Usages under /vexbot that contain the given word (for example "mine"), e.g. "team <team> mine <x>". Cached for 10 s. */
    public static List<String> usagesContaining(String word) {
        if (System.currentTimeMillis() - at < 10000 && !cache.isEmpty()) return filter(word);
        at = System.currentTimeMillis();
        List<String> all = new ArrayList<>();
        try {
            ClientPlayNetworkHandler h = Mc.client().getNetworkHandler();
            if (h != null) {
                CommandDispatcher<ClientCommandSource> d = h.getCommandDispatcher();
                CommandNode<ClientCommandSource> node = d.getRoot().getChild("vexbot");
                if (node != null) all.addAll(Arrays.asList(d.getAllUsage(node, h.getCommandSource(), false)));
            }
        } catch (Throwable ignored) {}
        cache = all;
        return filter(word);
    }

    /** True when the server sent a /vexbot command to this client (so VexBot is installed there and you may use it). */
    public static boolean hasRoot(String root) {
        try {
            ClientPlayNetworkHandler h = Mc.client().getNetworkHandler();
            return h != null && h.getCommandDispatcher().getRoot().getChild(root) != null;
        } catch (Throwable t) { return false; }
    }

    private static List<String> filter(String word) {
        List<String> out = new ArrayList<>();
        for (String u : cache) if (Arrays.asList(u.split(" ")).contains(word)) out.add("vexbot " + u);
        return out;
    }
}
