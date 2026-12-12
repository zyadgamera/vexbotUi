package dev.vexcontrol.vex;

import dev.vexcontrol.compat.Mc;

import java.util.Map;

/** The ONLY place that talks to VexBot: it sends the documented /vexbot commands. No VexBot internals are touched. */
public final class VexLink {
    public static final java.util.ArrayDeque<String> RECENT = new java.util.ArrayDeque<>();
    private VexLink() {}

    private static Boolean installed; private static String ver; private static boolean verInit;
    public static long expectReplyUntil = 0;
    /** Null when the menu may open, otherwise the reason it may not. */
    public static String menuBlockedReason() {
        if (!dev.vexcontrol.config.ConfigStore.data.onlyVexbotServers) return null;
        if (!CommandTree.hasRoot("vexbot")) return "VexBot Control only opens on servers that run VexBot, and only for operators.";
        try {
            var p = Mc.client().player;
            java.lang.reflect.Method m = p.getClass().getMethod("hasPermissionLevel", int.class);
            if (!(Boolean) m.invoke(p, 2)) return "You need operator permission to open VexBot Control.";
        } catch (Throwable ignored) { /* permission check unavailable: the command tree check above still applies */ }
        return null;
    }

    public static boolean installedLocally() { if (installed == null) installed = Mc.modLoaded("vexbot"); return installed; }
    public static String version() { if (!verInit) { ver = Mc.modVersion("vexbot"); verInit = true; } return ver; }

    /** True if the installed VexBot is a build this mod's command catalog was written for (3.2.x on MC 1.21.11). */
    public static boolean compatible() {
        String v = version();
        return v != null && (v.startsWith("3.2") || v.startsWith("3.3")) && v.contains("1.21.11");
    }

    public static String statusLine() {
        if (!installedLocally()) return "VexBot not found on client (OK on servers/LAN; commands still work if the server has it)";
        return compatible() ? "VexBot " + version() + " - compatible" : "VexBot " + version() + " - untested (catalog is for 3.3.0)";
    }

    /** Fills {placeholders}; returns null when a required value is blank. */
    public static String build(Operation op, Map<String, String> args) {
        if (op.id().equals("bots:Control every bot in a team")) { String t = args.getOrDefault("team", "").trim(), a = args.getOrDefault("action", "").trim(); return t.isEmpty() || a.isEmpty() ? null : "vexbot control <each bot in " + t + "> " + a; }
        String cmd = op.template();
        for (Operation.Param p : op.params()) {
            String v = args.getOrDefault(p.name(), p.defaultValue()).trim();
            if ("player".equals(p.type()) && v.equalsIgnoreCase("me")) v = Mc.selfName();
            if (v.isEmpty()) return null;
            cmd = cmd.replace("{" + p.name() + "}", v);
        }
        return cmd.startsWith("/") ? cmd.substring(1) : cmd;
    }

    public static boolean run(Operation op, Map<String, String> args) {
        if (op.id().equals("bots:Control every bot in a team")) { ControlTeam.run(args.getOrDefault("team", "").trim(), args.getOrDefault("action", "")); return true; }
        String cmd = build(op, args);
        if (cmd == null) { dev.vexcontrol.ui.Toasts.push("Missing value for: " + op.label(), dev.vexcontrol.ui.Toasts.WARN); return false; }
        return runUi(cmd);
    }

    /** A command the user triggered from the window: toast, expect a reply, then apply the post-command window behaviour. */
    public static boolean runUi(String cmd) {
        String why = Suggest.check(cmd);
        if (why != null) { dev.vexcontrol.ui.Toasts.push(why, dev.vexcontrol.ui.Toasts.WARN); Mc.chat("[Control Center] /" + (cmd.startsWith("/") ? cmd.substring(1) : cmd) + "  ->  " + why); return false; }
        if (!runRaw(cmd)) { dev.vexcontrol.ui.Toasts.push("Not connected to a world.", dev.vexcontrol.ui.Toasts.BAD); return false; }
        expectReplyUntil = System.currentTimeMillis() + 2500;
        dev.vexcontrol.ui.Toasts.push("Sent /" + (cmd.startsWith("/") ? cmd.substring(1) : cmd), dev.vexcontrol.ui.Toasts.INFO);
        dev.vexcontrol.ui.ControlScreen.afterCommand();
        return true;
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

    /**
     * Commands this mod must never send: anything that summons or alters an Ender Dragon, and summoning
     * End crystals while in the End (placing them on the exit portal is what restarts a dragon fight).
     */
    public static boolean blocked(String cmd) {
        String c = cmd.toLowerCase(java.util.Locale.ROOT);
        if (c.contains("ender_dragon") || c.contains("enderdragon")) {
            if (c.contains("summon") || c.contains("data ") || c.contains("spawn_egg") || c.contains("give ") || c.contains("setblock")) return true;
        }
        return c.contains("summon") && c.contains("end_crystal") && "end".equals(Mc.currentDimension());
    }

    public static boolean runRaw(String cmd) {
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        if (blocked(cmd)) { dev.vexcontrol.ui.Toasts.push("Blocked: this mod never spawns the Ender Dragon.", dev.vexcontrol.ui.Toasts.BAD); return false; }
        if (!Mc.sendCommand(cmd)) { Mc.chat("Not connected to a world."); return false; }
        RECENT.addFirst(cmd);
        dev.vexcontrol.vex.Activity.add(dev.vexcontrol.vex.Activity.kindOf(cmd), "/" + cmd);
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
