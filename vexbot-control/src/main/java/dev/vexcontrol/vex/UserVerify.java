package dev.vexcontrol.vex;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.vexcontrol.config.ConfigStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * Checks Minecraft usernames against Mojang's public profile API from your own game.
 * "Verified" means the account exists (UUID found). It does NOT prove the player belongs to a given SMP;
 * that still comes from the roster. Stops after repeated network errors, never retries in a loop.
 */
public final class UserVerify {
    private static volatile boolean running;
    private static volatile int done, total, errors;
    private static volatile long retryAt;
    private UserVerify() {}

    private static String k(String mc) { return mc == null ? "" : mc.toLowerCase(Locale.ROOT); }
    public static boolean ok(String mc) { String v = ConfigStore.data.nameCheck.get(k(mc)); return v != null && !v.equals("none"); }
    public static boolean none(String mc) { return "none".equals(ConfigStore.data.nameCheck.get(k(mc))); }
    public static String uuid(String mc) { String v = ConfigStore.data.nameCheck.get(k(mc)); return v == null || v.equals("none") ? "" : v; }
    public static boolean running() { return running; }
    public static int done() { return done; }
    public static int total() { return total; }
    public static boolean failed() { return errors >= 3; }
    private static void giveUp() { errors = 3; retryAt = System.currentTimeMillis() + 90_000; }

    /** Checks every name that has not been checked yet, in the background. */
    public static void verifyAll() {
        if (running) return;
        Set<String> todo = new LinkedHashSet<>();
        for (Smps.Smp s : Smps.all()) {
            for (Smps.Member m : s.base()) if (m.hasUsername() && !ConfigStore.data.nameCheck.containsKey(k(m.mc()))) todo.add(m.mc());
            for (ConfigStore.ExtraMember x : ConfigStore.data.extraMembers.getOrDefault(s.id(), List.of()))
                if (x.mc != null && x.mc.matches("[A-Za-z0-9_]{3,16}") && !ConfigStore.data.nameCheck.containsKey(k(x.mc))) todo.add(x.mc);
        }
        if (errors >= 3 && System.currentTimeMillis() >= retryAt) errors = 0;
        if (todo.isEmpty() || errors >= 3) return;
        running = true; done = 0; total = todo.size();
        Thread t = new Thread(() -> {
            HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
            try {
                for (String n : todo) {
                    try {
                        HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create("https://api.mojang.com/users/profiles/minecraft/" + n))
                            .timeout(Duration.ofSeconds(8)).header("User-Agent", "VexBotControl").build(), HttpResponse.BodyHandlers.ofString());
                        if (r.statusCode() == 200) {
                            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
                            ConfigStore.data.nameCheck.put(k(n), o.get("id").getAsString());
                        } else if (r.statusCode() == 204 || r.statusCode() == 404) ConfigStore.data.nameCheck.put(k(n), "none");
                        else if (r.statusCode() == 429) { giveUp(); break; }
                        else if (++errors >= 3) { giveUp(); break; }
                    } catch (Exception e) { if (++errors >= 3) { giveUp(); break; } }
                    done++;
                    Smps.invalidate();
                    try { Thread.sleep(220); } catch (InterruptedException ie) { break; }
                }
            } finally { running = false; ConfigStore.save(); Smps.invalidate(); }
        }, "vexbot-name-check");
        t.setDaemon(true);
        t.start();
    }
}
