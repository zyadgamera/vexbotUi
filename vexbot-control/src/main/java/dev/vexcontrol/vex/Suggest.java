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
}
