package dev.vexcontrol.ui;

import dev.vexcontrol.vex.VexState;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Multi-select of bots shared by the Bots and Arena pages. */
public final class BotSelection {
    public static final Set<String> SEL = new LinkedHashSet<>();
    private BotSelection() {}

    public static void toggle(String bot) { if (!SEL.remove(bot)) SEL.add(bot); }
    public static boolean has(String bot) { return SEL.contains(bot); }
    public static void all() { SEL.clear(); SEL.addAll(VexState.bots); }
    public static void none() { SEL.clear(); }
    /** Selected bots that still exist. */
    public static List<String> current() { List<String> l = new ArrayList<>(); for (String b : SEL) if (VexState.bots.contains(b)) l.add(b); return l; }
}
