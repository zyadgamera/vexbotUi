package dev.vexcontrol.compat;

import dev.vexcontrol.ui.Gfx;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Player skin heads by username (downloaded once from minotar.net, cached in memory). Falls back to a letter avatar. */
public final class Heads {
    private static final Map<String, Identifier> READY = new ConcurrentHashMap<>();
    private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final java.util.regex.Pattern VALID = java.util.regex.Pattern.compile("[A-Za-z0-9_]{1,16}");
    /** Cached avatar colour per name so the fallback letter avatar allocates nothing per frame. */
    private Heads() {}

    public static void draw(DrawContext c, TextRenderer f, String name, int x, int y, int size) {
        if (name == null || name.isBlank() || !dev.vexcontrol.config.ConfigStore.data.showHeads) { dev.vexcontrol.ui.Gfx.rr(c, x, y, size, size, 3, dev.vexcontrol.ui.Theme.CARD2); return; }
        String k = name.toLowerCase(Locale.ROOT);
        Identifier id = READY.get(k);
        if (id != null) { Mc.drawTexture(c, id, x, y, size); return; }
        request(name);
        int col = 0xFF000000 | (0x303030 + (k.hashCode() & 0x2F2F2F));
        Gfx.rr(c, x, y, size, size, 3, col);
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
        c.drawText(f, letter, x + (size - f.getWidth(letter)) / 2, y + (size - 8) / 2, 0xFFFFFFFF, true);
    }

    private static void request(String name) {
        String k = name.toLowerCase(Locale.ROOT);
        if (LOADING.contains(k)) return;   // cheap check first: this runs every frame for rows whose head is still loading
        if (!VALID.matcher(name).matches() || !LOADING.add(k)) return;
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://minotar.net/helm/" + name + "/32.png")).header("User-Agent", "VexBotControl").build();
        HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofByteArray()).thenAccept(r -> {
            if (r.statusCode() != 200) return;
            try {
                var img = net.minecraft.client.texture.NativeImage.read(new ByteArrayInputStream(r.body()));
                Mc.client().execute(() -> { try { READY.put(k, Mc.registerTexture(k.replaceAll("[^a-z0-9_]", "_"), img)); } catch (Exception ignored) {} });
            } catch (Exception ignored) {}
        });
    }
}
