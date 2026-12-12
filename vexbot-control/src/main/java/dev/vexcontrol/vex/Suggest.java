package dev.vexcontrol.vex;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import dev.vexcontrol.compat.Mc;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Asks the server's own command tree what can come next (tab-completion), cached. Nothing is invented. */
public final class Suggest {
    private static final Map<String, List<String>> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Long> ASKED = new ConcurrentHashMap<>();
    private Suggest() {}

    /** Returns what is known for this command prefix (ending in a space) and asks again when stale. */
    public static List<String> get(String prefix) {
        long now = System.currentTimeMillis();
        Long at = ASKED.get(prefix);
        if (at == null || now - at > 20000) { ASKED.put(prefix, now); ask(prefix); }
        return CACHE.getOrDefault(prefix, List.of());
    }

    private static void ask(String prefix) {
        try {
            var h = Mc.client().getNetworkHandler();
            if (h == null) return;
            CommandDispatcher<net.minecraft.client.network.ClientCommandSource> d = h.getCommandDispatcher();
            ParseResults<net.minecraft.client.network.ClientCommandSource> p = d.parse(prefix, h.getCommandSource());
            d.getCompletionSuggestions(p).thenAccept(s -> {
                List<String> out = new ArrayList<>();
                for (var sg : s.getList()) if (!sg.getText().isEmpty()) out.add(sg.getText());
                CACHE.put(prefix, out);
            });
        } catch (Throwable ignored) { }
    }

    /**
     * Asks the server's own command tree whether this command is complete. Returns null when it is fine (or when
     * this can't be judged, e.g. VexBot isn't on the server), otherwise a short explanation of what is missing.
     */
    public static String check(String cmd) {
        try {
            if (cmd.startsWith("/")) cmd = cmd.substring(1);
            var h = Mc.client().getNetworkHandler();
            if (h == null || cmd.isBlank()) return null;
            CommandDispatcher<net.minecraft.client.network.ClientCommandSource> d = h.getCommandDispatcher();
            String root = cmd.split(" ")[0];
            if (d.getRoot().getChild(root) == null) return null;
            var src = h.getCommandSource();
            ParseResults<net.minecraft.client.network.ClientCommandSource> p = d.parse(cmd, src);
            if (p.getReader().canRead()) {
                String rest = p.getReader().getRemaining();
                String near = cmd.substring(0, cmd.length() - rest.length()).trim();
                var ctx = p.getContext().getNodes();
                String need = "";
                if (!ctx.isEmpty()) {
                    var last = ctx.get(ctx.size() - 1).getNode();
                    need = usage(d, last, src);
                }
                return "The server does not accept \"" + shorten(rest) + "\" after /" + shorten(near) + (need.isEmpty() ? "." : ". Expected: " + need);
            }
            if (p.getContext().getCommand() == null) {
                var ctx = p.getContext().getNodes();
                if (ctx.isEmpty()) return null;
                String need = usage(d, ctx.get(ctx.size() - 1).getNode(), src);
                return "Incomplete command. Still needed: " + (need.isEmpty() ? "more arguments" : need);
            }
        } catch (Throwable ignored) { }
        return null;
    }

    private static String shorten(String s) { return s.length() > 40 ? s.substring(0, 38) + ".." : s; }

    private static String usage(CommandDispatcher<net.minecraft.client.network.ClientCommandSource> d, com.mojang.brigadier.tree.CommandNode<net.minecraft.client.network.ClientCommandSource> n, net.minecraft.client.network.ClientCommandSource src) {
        List<String> u = new ArrayList<>(d.getSmartUsage(n, src).values());
        if (u.size() > 4) u = u.subList(0, 4);
        return String.join(" | ", u);
    }
}
