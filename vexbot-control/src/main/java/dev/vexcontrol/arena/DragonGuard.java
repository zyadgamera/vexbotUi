package dev.vexcontrol.arena;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.ui.Toasts;
import dev.vexcontrol.vex.VexLink;

/**
 * Keeps End fights a plain PvP arena. This mod never summons a dragon and blocks commands that would
 * (see VexLink.blocked). A client mod cannot stop the SERVER from creating the vanilla dragon fight, so while
 * the player is in the End this checks once a second and removes any dragon it can see with
 * /kill @e[type=minecraft:ender_dragon] (needs operator permission). Always on; there is no setting to disable it.
 */
public final class DragonGuard {
    private static int cooldown = 0, attempts = 0;
    private static boolean wasPresent = false, warnedPerm = false;
    public static String status = "Idle (not in the End)";
    private DragonGuard() {}

    public static void tick() {
        if (--cooldown > 0) return;
        cooldown = 20;
        if (Mc.client().world == null || Mc.client().player == null) return;
        if (!"end".equals(Mc.currentDimension())) { status = "Idle (not in the End)"; wasPresent = false; attempts = 0; return; }
        if (!Mc.dragonPresent()) {
            status = "Watching: no Ender Dragon present"; wasPresent = false; attempts = 0;
            try { Mc.client().inGameHud.getBossBarHud().clear(); } catch (Throwable ignored) { }   // a leftover dragon bar with no dragon
            return;
        }
        status = "Ender Dragon detected - removing";
        if (!wasPresent) { wasPresent = true; Toasts.push("Ender Dragon detected - removing it", Toasts.WARN); }
        attempts++;
        VexLink.runQuiet("kill @e[type=minecraft:ender_dragon]");
        if (attempts >= 4 && !warnedPerm) { warnedPerm = true; Toasts.push("Dragon still present: removing it needs operator permission.", Toasts.BAD); }
    }
}
