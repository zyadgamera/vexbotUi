package dev.vexcontrol.vex;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.Toasts;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sends a /vexbot control action to every member of a team. VexBot does not return member lists in a fixed format, so
 * the chat reply to "team <t> members list" is read for names that are known active bots.
 */
public final class ControlTeam {
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static String pendingTeam = "", pendingAction = "";
    private static long until, finishAt;
    private static final LinkedHashSet<String> collected = new LinkedHashSet<>();
    private ControlTeam() {}

    public static List<String> members(String team) {
        var m = ConfigStore.data.teamMembers.get(team);
        return m == null ? List.of() : m;
    }

    public static void sync(String team, String thenAction) {
        VexLink.runQuiet("vexbot list");
        pendingTeam = team; pendingAction = thenAction == null ? "" : thenAction; collected.clear();
        until = System.currentTimeMillis() + 3000; finishAt = System.currentTimeMillis() + 1600;
        VexLink.runRaw("vexbot team " + team + " members list");
    }

    public static void onMessage(String raw) {
        if (pendingTeam.isEmpty() || System.currentTimeMillis() > until) return;
        String s = raw.replaceAll("§.", "");
        if (s.startsWith("[VexBot] Active:")) return;
        Matcher m = NAME.matcher(s);
        while (m.find()) for (String b : VexState.bots) if (b.equalsIgnoreCase(m.group())) collected.add(b);
    }

    public static void tick() {
        if (pendingTeam.isEmpty() || System.currentTimeMillis() < finishAt) return;
        String team = pendingTeam, act = pendingAction; pendingTeam = ""; pendingAction = "";
        ConfigStore.data.teamMembers.put(team, new ArrayList<>(collected)); ConfigStore.save();
        Toasts.push(collected.isEmpty() ? "No members of " + team + " found (is anyone in it?)" : team + ": " + collected.size() + " members", collected.isEmpty() ? Toasts.WARN : Toasts.OK);
        if (!act.isEmpty() && !collected.isEmpty()) send(team, act);
    }

    /** Sends the action to the remembered members; refreshes the member list first when none are known. */
    public static void run(String team, String action) {
        if (team.isBlank() || action.isBlank()) { Toasts.push("Pick a team and an action first.", Toasts.WARN); return; }
        if (members(team).isEmpty()) { sync(team, action); return; }
        send(team, action);
    }

    private static void send(String team, String action) {
        List<String> cmds = new ArrayList<>();
        for (String b : members(team)) cmds.add("vexbot control " + b + " " + action.trim());
        VexLink.queue(cmds);
        Toasts.push("Control " + action.trim() + " -> " + cmds.size() + " bots in " + team, Toasts.INFO);
    }
}
