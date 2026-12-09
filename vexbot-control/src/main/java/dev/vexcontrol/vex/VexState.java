package dev.vexcontrol.vex;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Live bot/team lists, learned by reading VexBot's own "/vexbot list" and "/vexbot team list" replies. */
public final class VexState {
    public static final List<String> bots = new ArrayList<>();
    public static final Map<String, String> teams = new LinkedHashMap<>();
    public static long lastRefresh = 0;
    private static long silentUntil = 0;
    private static final Pattern TEAM = Pattern.compile("^\\s*(\\S+)\\s*\u2014\\s*(\\d+) bot\\(s\\),\\s*(\\d+) player\\(s\\)");
    private VexState() {}

    public static void refresh() {
        long now = System.currentTimeMillis();
        silentUntil = now + 1500;
        lastRefresh = now;
        VexLink.runQuiet("vexbot list");
        VexLink.runQuiet("vexbot team list");
    }

    public static void refreshIfStale() { if (System.currentTimeMillis() - lastRefresh > Math.max(2, dev.vexcontrol.config.ConfigStore.data.refreshSecs) * 1000L) refresh(); }

    /** True = hide this chat line (it was a background refresh). */
    public static boolean swallow(String raw) { return System.currentTimeMillis() < silentUntil && raw.startsWith("[VexBot]"); }

    public static void onMessage(String raw) {
        String s = raw.replaceAll("\u00a7.", "");
        if (s.startsWith("[VexBot] Active:")) {
            bots.clear();
            for (String n : s.substring("[VexBot] Active:".length()).split(",")) if (!n.isBlank()) bots.add(n.trim());
        } else if (s.startsWith("[VexBot] No bots active")) {
            bots.clear();
        } else if (s.startsWith("[VexBot] Teams (")) {
            teams.clear();
            for (String line : s.split("\n")) {
                Matcher m = TEAM.matcher(line);
                if (m.find()) teams.put(m.group(1), m.group(2) + " bots, " + m.group(3) + " players");
            }
        } else if (s.startsWith("[VexBot] No teams")) {
            teams.clear();
        }
    }
}
