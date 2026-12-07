package dev.vexcontrol.vex;

import dev.vexcontrol.compat.Mc;

import java.util.Map;

/** The ONLY place that talks to VexBot: it sends the documented /vexbot commands. No VexBot internals are touched. */
public final class VexLink {
    public static final java.util.ArrayDeque<String> RECENT = new java.util.ArrayDeque<>();
    private VexLink() {}

    public static boolean installedLocally() { return Mc.modLoaded("vexbot"); }
    public static String version() { return Mc.modVersion("vexbot"); }

    /** True if the installed VexBot is a build this mod's command catalog was written for (3.2.x on MC 1.21.11). */
    public static boolean compatible() {
        String v = version();
        return v != null && v.startsWith("3.2") && v.contains("1.21.11");
    }

    public static String statusLine() {
        if (!installedLocally()) return "VexBot not found on client (OK on servers/LAN; commands still work if the server has it)";
        return compatible() ? "VexBot " + version() + " - compatible" : "VexBot " + version() + " - untested (catalog is for 3.2.34)";
    }

    /** Fills {placeholders}; returns null when a required value is blank. */
    public static String build(Operation op, Map<String, String> args) {
        String cmd = op.template();
        for (Operation.Param p : op.params()) {
            String v = args.getOrDefault(p.name(), p.defaultValue()).trim();
            if ("player".equals(p.type()) && v.equalsIgnoreCase("me")) v = Mc.selfName();
            if (v.isEmpty()) return null;
            cmd = cmd.replace("{" + p.name() + "}", v);
        }
        return cmd;
    }

    public static boolean run(Operation op, Map<String, String> args) {
        String cmd = build(op, args);
        if (cmd == null) { Mc.chat("Missing value for: " + op.label()); return false; }
        return runRaw(cmd);
    }

    /** Sends without logging to Recent activity (background refreshes). */
    public static boolean runQuiet(String cmd) {
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        return Mc.sendCommand(cmd);
    }

    private static final java.util.ArrayDeque<String> QUEUE = new java.util.ArrayDeque<>();
    /** Sends many commands spread over ticks (2 per tick) so long kit/fight sequences never burst. */
    public static void queue(java.util.List<String> cmds) { QUEUE.addAll(cmds); }
    public static void pump() { for (int i = 0; i < 2 && !QUEUE.isEmpty(); i++) runRaw(QUEUE.poll()); }
    public static int queued() { return QUEUE.size(); }

    public static boolean runRaw(String cmd) {
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        if (!Mc.sendCommand(cmd)) { Mc.chat("Not connected to a world."); return false; }
        RECENT.addFirst(cmd);
        while (RECENT.size() > 8) RECENT.removeLast();
        return true;
    }

    public static boolean setSetting(String scopeTeam, String key, String value) {
        String cmd = (scopeTeam == null || scopeTeam.isBlank())
            ? "vexbot settings " + key + " " + value
            : "vexbot team " + scopeTeam + " settings " + key + " " + value;
        return runRaw(cmd);
    }
}
