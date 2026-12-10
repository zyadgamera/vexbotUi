package dev.vexcontrol.arena;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.ControlScreen;
import dev.vexcontrol.ui.Toasts;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Saved locations: remembers what the player is looking at (position, camera, dimension, biome, small screenshot). */
public final class Locations {
    private static final Pattern COORDS = Pattern.compile("\\[(-?\\d+), (~|-?\\d+), (-?\\d+)\\]");
    private static final int TW = 256, TH = 144;
    private static final Map<String, Identifier> THUMBS = new HashMap<>();
    private static final Set<String> FAILED = new HashSet<>();
    private static int countdown = -1;
    private static ConfigStore.Place pending;
    private static String biomeWait, waitKind = "Biome";
    private static long biomeUntil;
    private Locations() {}

    public static Path shotDir() { return Mc.configDir().resolve("vexbotcontrol").resolve("shots"); }

    public static String biomeHere() {
        var cl = Mc.client();
        if (cl.world == null || cl.player == null) return "";
        try { return cl.world.getBiome(cl.player.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse(""); }
        catch (Exception e) { return ""; }
    }

    /** Snapshot of where the player is and where the camera points. Not added to the list yet. */
    public static ConfigStore.Place here(String name) {
        var p = Mc.client().player;
        ConfigStore.Place pl = new ConfigStore.Place();
        pl.name = name;
        String d = Mc.currentDimension();
        pl.dim = d.equals("nether") || d.equals("end") ? d : "overworld";
        pl.x = (int) Math.floor(p.getX()); pl.y = (int) Math.floor(p.getY()); pl.z = (int) Math.floor(p.getZ());
        pl.yaw = p.getYaw(); pl.pitch = p.getPitch();
        pl.biome = biomeHere();
        return pl;
    }

    public static boolean inWorld() { return Mc.client().player != null && Mc.client().world != null; }

    /** Saves the current view. Closes the window for a moment so the screenshot shows the world only, then reopens it. */
    public static void saveView(String name) {
        if (!inWorld()) { Toasts.push("Join a world first.", Toasts.WARN); return; }
        String n = name == null || name.isBlank() ? (biomeHere().isEmpty() ? "Saved view" : pretty(biomeHere())) : name.trim();
        ConfigStore.Place pl = here(n);
        ConfigStore.data.places.add(pl);
        ConfigStore.save();
        pending = pl; countdown = 4;
        Mc.client().setScreen(null);
    }

    /** Re-reads position and camera into an existing location (and takes a new screenshot). */
    public static void updateFromView(ConfigStore.Place pl) {
        if (!inWorld()) { Toasts.push("Join a world first.", Toasts.WARN); return; }
        ConfigStore.Place h = here(pl.name);
        pl.dim = h.dim; pl.x = h.x; pl.y = h.y; pl.z = h.z; pl.yaw = h.yaw; pl.pitch = h.pitch; pl.biome = h.biome; pl.surface = false;
        ConfigStore.save();
        pending = pl; countdown = 4;
        Mc.client().setScreen(null);
    }

    public static void tick() {
        if (countdown < 0) return;
        if (--countdown > 0) return;
        countdown = -1;
        ConfigStore.Place pl = pending; pending = null;
        var cl = Mc.client();
        if (pl == null) return;
        try {
            net.minecraft.client.util.ScreenshotRecorder.takeScreenshot(cl.getFramebuffer(), img -> {
                try {
                    NativeImage small = new NativeImage(TW, TH, false);
                    for (int yy = 0; yy < TH; yy++) for (int xx = 0; xx < TW; xx++)
                        small.setColorArgb(xx, yy, img.getColorArgb(xx * img.getWidth() / TW, yy * img.getHeight() / TH) | 0xFF000000);
                    img.close();
                    Files.createDirectories(shotDir());
                    small.writeTo(shotDir().resolve(pl.id + ".png"));
                    small.close();
                    pl.shot = pl.id + ".png"; THUMBS.remove(pl.id); FAILED.remove(pl.id);
                    ConfigStore.save();
                } catch (Exception e) { dev.vexcontrol.VexControlClient.LOG.warn("screenshot save failed", e); }
                cl.execute(Locations::reopen);
            });
        } catch (Throwable t) {
            dev.vexcontrol.VexControlClient.LOG.warn("screenshot unavailable", t);
            reopen();
        }
    }

    private static void reopen() {
        ControlScreen.currentTab = "Arena"; dev.vexcontrol.ui.pages.ArenaHubPage.showPlaces();
        Mc.client().setScreen(new ControlScreen());
        Toasts.push("Location saved", Toasts.OK);
    }

    public static Identifier thumb(ConfigStore.Place pl) {
        if (pl.shot == null || pl.shot.isEmpty() || FAILED.contains(pl.id)) return null;
        Identifier id = THUMBS.get(pl.id);
        if (id != null) return id;
        Path f = shotDir().resolve(pl.shot);
        if (!Files.exists(f)) { FAILED.add(pl.id); return null; }
        try (InputStream in = Files.newInputStream(f)) {
            NativeImage img = NativeImage.read(in);
            if (img.getWidth() != TW || img.getHeight() != TH) { img.close(); FAILED.add(pl.id); return null; }
            id = Mc.registerTexture("loc_" + pl.id.toLowerCase().replaceAll("[^a-z0-9_]", "_"), img);
            THUMBS.put(pl.id, id);
            return id;
        } catch (Throwable t) { FAILED.add(pl.id); return null; }
    }

    public static void drawThumb(net.minecraft.client.gui.DrawContext c, Identifier id, int x, int y, int w, int h) {
        c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, TW, TH, TW, TH);
    }

    public static void delete(ConfigStore.Place pl) {
        ConfigStore.data.places.remove(pl);
        if (pl.id.equals(ConfigStore.data.arenaPlaceId)) ConfigStore.data.arenaPlaceId = "";
        THUMBS.remove(pl.id);
        try { if (pl.shot != null && !pl.shot.isEmpty()) Files.deleteIfExists(shotDir().resolve(pl.shot)); } catch (Exception ignored) {}
        ConfigStore.save();
    }

    public static void go(ConfigStore.Place pl) {
        String err = Arena.validate(pl.dim, pl.x, pl.y, pl.z);
        if (err != null && !pl.surface) { Toasts.push(err, Toasts.BAD); return; }
        VexLink.runUi(pl.surface ? Arena.spread(pl.dim, pl.x, pl.z, 24, "@s") : Arena.tpFacing(pl.dim, pl.x, pl.y, pl.z, pl.yaw, pl.pitch, "@s"));
    }

    public static void useAsArena(ConfigStore.Place pl) {
        ConfigStore.data.arenaKind = "custom"; ConfigStore.data.arenaPlaceId = pl.id; ConfigStore.save();
        Toasts.push("Arena set to " + pl.name, Toasts.OK);
    }

    // ---- biome finder (uses the vanilla /locate command, needs permission) ----
    public static void findBiome(String biome) {
        String b = biome.trim().toLowerCase().replace(' ', '_');
        if (b.isEmpty()) { Toasts.push("Pick or type a biome.", Toasts.WARN); return; }
        if (!b.contains(":")) b = "minecraft:" + b;
        biomeWait = b; waitKind = "Biome"; biomeUntil = System.currentTimeMillis() + 15000;
        Toasts.push("Searching for " + pretty(b) + "...", Toasts.INFO);
        VexLink.runRaw("locate biome " + b);
    }

    /** Finds the nearest structure (village, ancient_city, ...). A leading # means a structure tag such as #village. */
    public static void findStructure(String id) {
        String b = id.trim().toLowerCase().replace(' ', '_');
        if (b.isEmpty()) { Toasts.push("Pick or type a structure.", Toasts.WARN); return; }
        boolean tag = b.startsWith("#"); if (tag) b = b.substring(1);
        if (!b.contains(":")) b = "minecraft:" + b;
        biomeWait = b; waitKind = "Structure"; biomeUntil = System.currentTimeMillis() + 15000;
        Toasts.push("Searching for " + pretty(b) + "...", Toasts.INFO);
        VexLink.runRaw("locate structure " + (tag ? "#" : "") + b);
    }

    public static boolean searching() { return biomeWait != null && System.currentTimeMillis() < biomeUntil; }

    public static void onMessage(String raw) {
        if (!searching()) { biomeWait = null; return; }
        String s = raw.replaceAll("§.", "");
        if (!s.contains("nearest")) return;
        Matcher m = COORDS.matcher(s);
        if (!m.find()) return;
        ConfigStore.Place pl = new ConfigStore.Place();
        pl.name = waitKind + ": " + pretty(biomeWait); pl.biome = waitKind.equals("Biome") ? biomeWait.substring(biomeWait.indexOf(':') + 1) : "";
        String d = Mc.currentDimension();
        pl.dim = d.equals("nether") || d.equals("end") ? d : "overworld";
        pl.x = Integer.parseInt(m.group(1)); pl.z = Integer.parseInt(m.group(3));
        pl.y = m.group(2).equals("~") ? 0 : Integer.parseInt(m.group(2));
        pl.surface = m.group(2).equals("~");
        pl.note = "Found with /locate " + waitKind.toLowerCase();
        ConfigStore.data.places.add(pl); ConfigStore.save();
        biomeWait = null;
        Toasts.push("Found " + pl.name + " at " + pl.x + ", " + pl.z, Toasts.OK);
    }

    public static String pretty(String id) {
        String s = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        StringBuilder b = new StringBuilder();
        for (String w : s.split("_")) if (!w.isEmpty()) b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
        return b.toString().trim();
    }
}
