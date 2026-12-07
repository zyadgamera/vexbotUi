package dev.vexcontrol.fight;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.vex.Smps;
import dev.vexcontrol.vex.VexLink;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Starts an SMP-member fight using real commands only:
 * locate -> spreadplayers (move you) -> /vexbot spawn -> difficulty/playstyle/kit -> /vexbot attack.
 */
public final class FightRunner {
    private enum Phase { IDLE, LOCATING, MOVING, SPAWNED, CONFIGURED }
    private static Phase phase = Phase.IDLE;
    private static int wait = 0;
    private static String bot = "", me = "", presetName = "", kit = "", style = "";
    public static String status = "Ready";
    private static final Pattern COORDS = Pattern.compile("\\[(-?\\d+), (~|-?\\d+), (-?\\d+)\\]");

    private FightRunner() {}
    public static boolean busy() { return phase != Phase.IDLE; }

    public static void start(String mcName, Smps.Location loc, String preset, String kitName, String playstyle) {
        if (busy()) { status = "A fight is already being set up."; return; }
        if (!mcName.matches("[A-Za-z0-9_]{3,16}")) { status = "'" + mcName + "' is not a valid Minecraft username."; return; }
        me = Mc.selfName();
        if (me.isEmpty()) { status = "Join a world first."; return; }
        bot = mcName; presetName = preset; kit = kitName == null ? "" : kitName.trim(); style = playstyle == null ? "default" : playstyle;
        if (loc.locate() == null) { spawn(); return; }
        status = "Finding " + loc.label() + "...";
        phase = Phase.LOCATING; wait = 160;
        VexLink.runRaw(loc.locate());
    }

    public static void stop() {
        if (!bot.isEmpty()) VexLink.runRaw("vexbot kill " + bot);
        phase = Phase.IDLE; status = "Fight stopped.";
    }

    public static void onMessage(String raw) {
        if (phase != Phase.LOCATING) return;
        Matcher m = COORDS.matcher(raw.replaceAll("\u00a7.", ""));
        if (!m.find() || !raw.contains("nearest")) return;
        status = "Moving you there...";
        VexLink.runRaw("spreadplayers " + m.group(1) + " " + m.group(3) + " 0 2 false @s");
        phase = Phase.MOVING; wait = 70;
    }

    private static void spawn() {
        status = "Spawning " + bot + "...";
        VexLink.runRaw("vexbot spawn " + bot + " ~5 ~ ~");
        phase = Phase.SPAWNED; wait = 30;
    }

    public static void tick() {
        VexLink.pump();
        if (phase == Phase.IDLE) return;
        if (--wait > 0) return;
        switch (phase) {
            case LOCATING -> { status = "Could not find that location (try another, or 'Right here')."; phase = Phase.IDLE; }
            case MOVING -> spawn();
            case SPAWNED -> {
                status = "Applying difficulty...";
                List<String> c = new ArrayList<>();
                c.add("vexbot difficulty player " + bot + " preset " + presetName);
                if (!style.equals("default")) c.add("vexbot playstyle " + style + " " + bot);
                if (!kit.isEmpty()) c.add("vexbot givekit " + kit + " " + bot);
                VexLink.queue(c);
                phase = Phase.CONFIGURED; wait = 30;
            }
            case CONFIGURED -> {
                VexLink.runRaw("vexbot attack " + me + " " + bot);
                status = "Fight started vs " + bot + " (" + presetName + ").";
                phase = Phase.IDLE;
            }
            default -> phase = Phase.IDLE;
        }
    }
}
