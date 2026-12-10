package dev.vexcontrol.vex;

import java.util.ArrayList;
import java.util.List;

/** Runs commands after a delay (in ticks), so "spawn, then give kits, then teleport, then fight" happens in order. */
public final class Sequence {
    private record Step(int at, String cmd) {}
    private static final List<Step> STEPS = new ArrayList<>();
    private static int now;
    private Sequence() {}

    /** Adds commands to run {@code delayTicks} from the moment the sequence started. Call start() first. */
    public static void start() { STEPS.clear(); now = 0; }
    public static void add(int delayTicks, List<String> cmds) { for (String c : cmds) STEPS.add(new Step(delayTicks, c)); }
    public static boolean running() { return !STEPS.isEmpty(); }
    public static void cancel() { STEPS.clear(); }

    public static void tick() {
        if (STEPS.isEmpty()) return;
        now++;
        int sent = 0;
        for (int i = 0; i < STEPS.size() && sent < 2; ) {
            Step s = STEPS.get(i);
            if (s.at() <= now) { VexLink.runRaw(s.cmd()); STEPS.remove(i); sent++; } else i++;
        }
    }
}
