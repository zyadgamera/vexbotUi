package dev.vexcontrol.vex;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.Toasts;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.ItemStack;

import java.util.*;

/**
 * Watches the fishing rods this mod gives out (tagged with custom_data vexweapon:"null" / "storm" / "spawner")
 * and runs their effects through ordinary commands. Everything happens by sending commands as you, so you
 * need the permission to use them. Detection is client side: a rod counts as "cast" when its bobber appears
 * and as "broken" when it vanishes from the hand after its last durability point was used.
 */
public final class WeaponWatcher {
    private WeaponWatcher() {}

    private static final class PS { String held = ""; int dmg, max; long lastBobber = -999; boolean bobber; long cool = 0; }
    private static final Map<UUID, PS> STATE = new HashMap<>();
    private static final List<Storm> STORMS = new ArrayList<>();
    private static final List<Object[]> LATER = new ArrayList<>(); // {Long at, Runnable}
    private static long tick = 0;

    public static ConfigStore.Weapons cfg() { return ConfigStore.data.weapons; }

    /** The give command for one of the custom rods. */
    public static String giveCommand(String id, String player) {
        ConfigStore.Weapons w = cfg();
        String name, color; int dur;
        switch (id) {
            case "null" -> { name = "Call out null"; color = "dark_red"; dur = w.nullDur; }
            case "storm" -> { name = "Storm Rod"; color = "yellow"; dur = w.stormDur; }
            default -> { name = "Spawner Rod"; color = "aqua"; dur = w.spDur; }
        }
        return "give " + player + " fishing_rod[custom_name={text:\"" + name + "\",color:\"" + color + "\",italic:false},max_damage="
            + Math.max(1, dur) + ",enchantment_glint_override=true,custom_data={vexweapon:\"" + id + "\"}] 1";
    }

    private static String idOf(ItemStack s) {
        try {
            if (s == null || s.isEmpty()) return "";
            NbtComponent nc = s.get(DataComponentTypes.CUSTOM_DATA);
            if (nc == null) return "";
            String t = nc.copyNbt().toString();
            if (!t.contains("vexweapon")) return "";
            if (t.contains("\"null\"")) return "null";
            if (t.contains("\"storm\"")) return "storm";
            if (t.contains("\"spawner\"")) return "spawner";
        } catch (Throwable ignored) { }
        return "";
    }

    public static void tick() {
        ClientWorld world = Mc.client().world;
        if (world == null || Mc.client().player == null) { STATE.clear(); STORMS.clear(); LATER.clear(); return; }
        tick++;
        for (Iterator<Object[]> it = LATER.iterator(); it.hasNext(); ) {
            Object[] o = it.next();
            if (tick >= (Long) o[0]) { it.remove(); try { ((Runnable) o[1]).run(); } catch (Throwable ignored) { } }
        }
        for (Iterator<Storm> it = STORMS.iterator(); it.hasNext(); ) if (!it.next().step(world)) it.remove();

        Set<UUID> bobbers = new HashSet<>();
        for (Entity e : world.getEntities()) {
            if (e instanceof FishingBobberEntity b) { PlayerEntity o = b.getPlayerOwner(); if (o != null) bobbers.add(o.getUuid()); }
        }
        for (PlayerEntity p : world.getPlayers()) {
            PS s = STATE.computeIfAbsent(p.getUuid(), k -> new PS());
            ItemStack main = p.getMainHandStack(), off = p.getOffHandStack();
            String id = idOf(main); ItemStack held = main;
            if (id.isEmpty()) { id = idOf(off); held = off; }
            boolean now = bobbers.contains(p.getUuid());
            if (now) s.lastBobber = tick;
            if (now && !s.bobber) {
                String use = id.isEmpty() ? s.held : id;
                if (!use.isEmpty()) fire(p, use, false);
            }
            s.bobber = now;
            if (id.isEmpty() && !s.held.isEmpty() && s.dmg >= s.max - 1 && tick - s.lastBobber <= 80 && main.isEmpty()) {
                fire(p, s.held, true);
            }
            if (!id.isEmpty()) { s.held = id; s.dmg = held.getDamage(); s.max = held.getMaxDamage(); }
            else { s.held = ""; }
        }
    }

    private static void fire(PlayerEntity p, String id, boolean broke) {
        ConfigStore.Weapons w = cfg();
        PS s = STATE.get(p.getUuid());
        if (s != null && tick < s.cool) return;
        boolean mine = p.getName().getString().equalsIgnoreCase(Mc.selfName());
        String trig; boolean anyone;
        switch (id) {
            case "null" -> { trig = w.nullTrigger; anyone = w.nullAnyone; }
            case "storm" -> { trig = w.stormTrigger; anyone = w.stormAnyone; }
            default -> { trig = w.spTrigger; anyone = w.spAnyone; }
        }
        if (!mine && !anyone) return;
        if (broke != "break".equals(trig)) return;
        if (s != null) s.cool = tick + 30;
        switch (id) {
            case "null" -> nullBots(p);
            case "storm" -> startStorm(p);
            default -> spawnerBots(p);
        }
    }

    // ------------------------------------------------------------------ null rod
    public static void nullBots(PlayerEntity at) {
        ConfigStore.Weapons w = cfg();
        portals(w.nullPortals);
        List<String> cmds = new ArrayList<>();
        for (String part : w.nullCmd.split(";")) if (!part.isBlank()) cmds.add(part.trim());
        if (cmds.isEmpty()) { Toasts.push("Null rod: no spawn command set (Weapons > Null rod).", Toasts.WARN); return; }
        Toasts.push("Call out null!", Toasts.OK);
        adopt(cmds, w.nullTeam, w.nullTarget);
    }

    // ------------------------------------------------------------------ spawner rod
    public static void spawnerBots(PlayerEntity at) {
        ConfigStore.Weapons w = cfg();
        portals(w.spPortals);
        String pos = String.format(Locale.ROOT, "%.1f %.1f %.1f", at.getX(), at.getY(), at.getZ());
        List<String> cmds = new ArrayList<>();
        int base = (int) (System.nanoTime() % 900) + 100;
        for (int i = 0; i < Math.max(1, w.spCount); i++) {
            String c = "vexbot spawn " + (w.spPrefix.isBlank() ? "Spawn" : w.spPrefix.trim()) + base + "x" + i + " " + pos;
            if (!w.spKit.isBlank()) c += " " + w.spKit.trim() + (w.spTeam.isBlank() ? "" : " " + w.spTeam.trim());
            cmds.add(c);
        }
        Toasts.push("Spawner rod: " + w.spCount + " bot(s)", Toasts.OK);
        adopt(cmds, w.spTeam, w.spTarget);
    }

    private static void portals(String mode) {
        if (mode == null || mode.equals("leave")) return;
        String key = portalKey();
        if (key == null) { Toasts.push("No portal setting found on this server's /vexbot settings.", Toasts.WARN); return; }
        VexLink.runRaw("vexbot settings " + key + " " + (mode.equals("break") ? "true" : "false"));
    }

    /** The server's own setting name for portals, found by tab-completing /vexbot settings. */
    public static String portalKey() {
        for (String s : Suggest.get("vexbot settings ")) if (s.toLowerCase(Locale.ROOT).contains("portal")) return s;
        return null;
    }

    /**
     * Runs the spawn commands, then finds the bots that appeared, puts them in your team and
     * tells them to attack the target team. Bots are found by comparing the bot list before and after.
     */
    private static void adopt(List<String> cmds, String team, String targetTeam) {
        Set<String> before = new HashSet<>(VexState.bots);
        if (!targetTeam.isBlank()) ControlTeam.sync(targetTeam, "");
        VexLink.queue(cmds);
        Set<String> done = new HashSet<>();
        long[] checks = {40, 80, 130, 200};
        for (long d : checks) {
            LATER.add(new Object[]{tick + d, (Runnable) () -> {
                VexState.refresh();
                LATER.add(new Object[]{tick + 15, (Runnable) () -> handle(before, done, team, targetTeam)});
            }});
        }
    }

    private static void handle(Set<String> before, Set<String> done, String team, String targetTeam) {
        List<String> fresh = new ArrayList<>();
        for (String b : VexState.bots) if (!before.contains(b) && done.add(b)) fresh.add(b);
        if (fresh.isEmpty()) return;
        List<String> out = new ArrayList<>();
        if (!team.isBlank()) for (String b : fresh) out.add("vexbot team " + team + " members add " + b);
        if (!targetTeam.isBlank()) {
            List<String> foes = ControlTeam.members(targetTeam);
            if (!foes.isEmpty()) for (int i = 0; i < fresh.size(); i++) out.add("vexbot attack " + foes.get(i % foes.size()) + " " + fresh.get(i));
        }
        if (!out.isEmpty()) VexLink.queue(out);
    }

    // ------------------------------------------------------------------ storm rod
    public static void startStorm(PlayerEntity caster) {
        ConfigStore.Weapons w = cfg();
        PlayerEntity target = null;
        ClientWorld world = Mc.client().world;
        switch (w.stormTarget) {
            case "caster" -> target = caster;
            case "me" -> target = Mc.client().player;
            case "name" -> { for (PlayerEntity p : world.getPlayers()) if (p.getName().getString().equalsIgnoreCase(w.stormName.trim())) target = p; }
            default -> {
                double best = 80 * 80;
                for (PlayerEntity p : world.getPlayers()) {
                    if (p == caster) continue;
                    double d = p.squaredDistanceTo(caster);
                    if (d < best) { best = d; target = p; }
                }
            }
        }
        if (target == null) target = caster;
        STORMS.add(new Storm(target.getUuid(), target.getName().getString(), target.getX(), target.getZ(), tick));
        Toasts.push("Storm on " + target.getName().getString() + " for " + w.stormSecs + "s", Toasts.OK);
    }

    private static final class Storm {
        final UUID target; final String name; double bx, bz; final long start;
        Storm(UUID t, String n, double x, double z, long s) { target = t; name = n; bx = x + 6; bz = z + 6; start = s; }

        boolean step(ClientWorld world) {
            ConfigStore.Weapons w = cfg();
            long age = tick - start;
            if (age > w.stormSecs * 20L) return false;
            PlayerEntity t = null;
            for (PlayerEntity p : world.getPlayers()) if (p.getUuid().equals(target)) t = p;
            if (t == null) return age < 40;
            double dx = t.getX() - bx, dz = t.getZ() - bz, d = Math.hypot(dx, dz);
            double sp = Math.max(0.05, w.stormSpeed);
            if (d > 0.01) { double m = Math.min(sp, d); bx += dx / d * m; bz += dz / d * m; }
            double ty = t.getY();
            if (age % 4 == 0) {
                VexLink.runRaw(String.format(Locale.ROOT, "particle minecraft:dust{color:[1.0,0.85,0.0],scale:4.0} %.1f %.1f %.1f 0.4 20 0.4 0 90 force @a", bx, ty + 20, bz));
                VexLink.runRaw(String.format(Locale.ROOT, "particle minecraft:dust{color:[1.0,0.9,0.1],scale:5.0} %.1f %.1f %.1f 6 1.5 6 0 200 force @a", bx, ty + 45, bz));
            }
            if (age % 10 == 0 && !"off".equals(w.stormTrail)) {
                if ("tnt".equals(w.stormTrail)) VexLink.runRaw(String.format(Locale.ROOT, "summon tnt %.1f %.1f %.1f {fuse:1}", bx, ty, bz));
                else { int ix = (int) Math.floor(bx), iy = (int) Math.floor(ty), iz = (int) Math.floor(bz);
                    VexLink.runRaw("fill " + (ix - 1) + " " + (iy - 1) + " " + (iz - 1) + " " + (ix + 1) + " " + (iy + 2) + " " + (iz + 1) + " air destroy"); }
            }
            if (age % 20 == 0 && Math.hypot(t.getX() - bx, t.getZ() - bz) < 2.5 && w.stormDps > 0)
                VexLink.runRaw(String.format(Locale.ROOT, "damage %s %.1f minecraft:lightning_bolt", name, w.stormDps));
            return true;
        }
    }

    /** Test button: run the effect right now on the nearest player. */
    public static void testStorm() { if (Mc.client().player != null) startStorm(Mc.client().player); }
}
