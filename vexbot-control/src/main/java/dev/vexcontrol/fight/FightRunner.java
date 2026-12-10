package dev.vexcontrol.fight;

import dev.vexcontrol.arena.Arena;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.vex.Smps;
import dev.vexcontrol.vex.VexLink;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs a battle with real commands only, one step at a time so nothing bursts:
 * move you to the arena -> create teams -> /vexbot spawn -> difficulty / playstyle / kit -> attack orders.
 * Only the 1v1 duel (you vs one bot) is the long-standing, known-good flow; the team modes reuse the same
 * commands but whether bots obey bot-vs-bot attack orders depends on your VexBot version (shown as experimental).
 */
public final class FightRunner {
    /** safeSurface = use /spreadplayers (End islands, unknown Y). locateEndCity = find an outer End island first. */
    public record Place(String dim, int x, int y, int z, String label, boolean safeSurface, boolean locateEndCity) {}
    public record Bot(String mc, String preset, String team) {}
    public record Plan(Place place, boolean tpPlayer, String mode, List<Bot> bots, String kit, String style, boolean playerFights) {}
    private record Step(String cmd, int delay) {}

    private static final ArrayDeque<Step> STEPS = new ArrayDeque<>();
    private static final List<String> SPAWNED = new ArrayList<>();
    private static final Pattern COORDS = Pattern.compile("\\[(-?\\d+), (~|-?\\d+), (-?\\d+)\\]");
    private static Plan plan;
    private static boolean locating;
    private static int wait, locateWait;
    public static String status = "Ready";

    private FightRunner() {}
    public static boolean busy() { return locating || !STEPS.isEmpty(); }
    public static List<String> spawned() { return SPAWNED; }

    public static void start(Plan p) {
        dev.vexcontrol.vex.Activity.add("arena", "Fight started");
        if (busy()) { status = "A battle is already being set up."; return; }
        String me = Mc.selfName();
        if (me.isEmpty()) { status = "Join a world first."; return; }
        if (p.bots().isEmpty()) { status = "Pick at least one bot."; return; }
        for (Bot b : p.bots()) if (!Smps.validName(b.mc())) { status = "'" + b.mc() + "' is not a valid Minecraft username. Edit the member first."; return; }
        if (p.place() != null && p.tpPlayer() && !p.place().locateEndCity()) {
            String err = Arena.validate(p.place().dim(), p.place().x(), p.place().y(), p.place().z());
            if (err != null) { status = err; return; }
        }
        plan = p; STEPS.clear(); SPAWNED.clear(); wait = 0;
        if (p.place() != null && p.tpPlayer()) {
            if (p.place().locateEndCity()) {
                locating = true; locateWait = 200;
                status = "Finding an outer End island...";
                VexLink.runRaw("execute in minecraft:the_end run locate structure minecraft:end_city");
                return;
            }
            queueTeleport(p.place());
        }
        queueBots(me);
        status = "Setting up " + p.mode() + " (" + STEPS.size() + " steps)...";
    }

    public static void stop() {
        for (String b : new ArrayList<>(SPAWNED)) VexLink.runRaw("vexbot kill " + b);
        SPAWNED.clear(); STEPS.clear(); locating = false;
        status = "Battle stopped.";
    }

    public static void onMessage(String raw) {
        if (!locating) return;
        Matcher m = COORDS.matcher(raw.replaceAll("§.", ""));
        if (!m.find() || !raw.contains("nearest")) return;
        locating = false;
        Place found = new Place("end", Integer.parseInt(m.group(1)), 0, Integer.parseInt(m.group(3)), "Outer End island", true, false);
        queueTeleport(found);
        queueBots(Mc.selfName());
        status = "Setting up " + plan.mode() + " (" + STEPS.size() + " steps)...";
    }

    private static void queueTeleport(Place p) {
        if (p.safeSurface()) {
            // Land softly first: the End has void gaps, and the located point is the city itself, so aim well beside it.
            STEPS.add(new Step("effect give @s minecraft:slow_falling 90 0 true", 2));
            STEPS.add(new Step("effect give @s minecraft:resistance 30 4 true", 2));
            STEPS.add(new Step(Arena.spread(p.dim(), p.x() + (p.dim().equals("end") ? 70 : 0), p.z(), 48, "@s"), 60));
        }
        else STEPS.add(new Step(Arena.tp(p.dim(), p.x(), p.y(), p.z(), "@s"), 40));
    }

    private static void queueBots(String me) {
        Set<String> teams = new LinkedHashSet<>();
        for (Bot b : plan.bots()) if (!b.team().isEmpty()) teams.add(b.team());
        for (String t : teams) STEPS.add(new Step("vexbot team create " + t, 4));
        int n = 0;
        for (Bot b : plan.bots()) {
            if (SPAWNED.contains(b.mc())) continue;
            int dz = ((n % 3) - 1) * 3, dx = 4 + (n / 3) * 2;
            n++;
            STEPS.add(new Step("vexbot spawn " + b.mc() + " ~" + dx + " ~ ~" + dz, 8));
            if (plan.place() != null && plan.place().safeSurface()) STEPS.add(new Step("effect give " + b.mc() + " minecraft:slow_falling 60 0 true", 1));
            SPAWNED.add(b.mc());
            if (!b.team().isEmpty()) STEPS.add(new Step("vexbot team " + b.team() + " members add " + b.mc(), 4));
            STEPS.add(new Step("vexbot difficulty player " + b.mc() + " preset " + b.preset(), 3));
            if (plan.style() != null && !plan.style().equals("default")) STEPS.add(new Step("vexbot playstyle " + plan.style() + " " + b.mc(), 3));
            if (plan.kit() != null && !plan.kit().isBlank()) STEPS.add(new Step("vexbot givekit " + plan.kit().trim() + " " + b.mc(), 3));
        }
        STEPS.add(new Step("", 30));   // let the last bot finish equipping
        // Attack orders use the proven shape "vexbot attack <target> <attackingBot>".
        List<Bot> bots = plan.bots();
        switch (plan.mode()) {
            case "1v1 Duel" -> {
                if (plan.playerFights()) STEPS.add(new Step("vexbot attack " + me + " " + bots.get(0).mc(), 2));
                else if (bots.size() > 1) {
                    STEPS.add(new Step("vexbot attack " + bots.get(0).mc() + " " + bots.get(1).mc(), 2));
                    STEPS.add(new Step("vexbot attack " + bots.get(1).mc() + " " + bots.get(0).mc(), 2));
                }
            }
            case "Survival Battle" -> { /* bots act on VexBot's own AI; no orders */ }
            case "Free For All" -> {
                for (int i = 0; i < bots.size(); i++) {
                    String target = (i == 0 && plan.playerFights()) ? me : bots.get((i + 1) % bots.size()).mc();
                    if (!target.equals(bots.get(i).mc())) STEPS.add(new Step("vexbot attack " + target + " " + bots.get(i).mc(), 2));
                }
            }
            default -> {   // team modes: bots on side B target side A (or you); bots on side A target side B
                List<String> a = new ArrayList<>(), b = new ArrayList<>();
                for (Bot x : bots) (x.team().equals("VC_A") ? a : b).add(x.mc());
                if (plan.playerFights()) STEPS.add(new Step("vexbot team join VC_A", 2));
                for (int i = 0; i < b.size(); i++) {
                    String tgt = !plan.playerFights() && !a.isEmpty() ? a.get(i % a.size()) : (i < a.size() ? a.get(i) : me);
                    STEPS.add(new Step("vexbot attack " + tgt + " " + b.get(i), 2));
                }
                for (int i = 0; i < a.size(); i++) if (!b.isEmpty()) STEPS.add(new Step("vexbot attack " + b.get(i % b.size()) + " " + a.get(i), 2));
            }
        }
    }

    public static void tick() {
        VexLink.pump();
        if (locating) {
            if (--locateWait <= 0) { locating = false; status = "Could not find an End city. Use Custom coordinates instead."; }
            return;
        }
        if (STEPS.isEmpty()) return;
        if (--wait > 0) return;
        Step s = STEPS.poll();
        if (!s.cmd().isEmpty()) VexLink.runRaw(s.cmd());
        wait = s.delay();
        status = STEPS.isEmpty() ? "Battle running: " + plan.mode() + " with " + plan.bots().size() + " bot(s)." : "Setting up... " + STEPS.size() + " steps left";
    }
}
