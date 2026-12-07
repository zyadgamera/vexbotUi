package dev.vexcontrol.vex;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.vexcontrol.VexControlClient;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class Catalog {
    private static final List<Operation> OPS = new ArrayList<>();
    private static final List<SettingDef> SETTINGS = new ArrayList<>();
    private Catalog() {}

    public static void load() {
        OPS.clear(); SETTINGS.clear();
        try (Reader r = open("/data/operations.json")) {
            JsonArray arr = new Gson().fromJson(r, JsonArray.class);
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                List<Operation.Param> ps = new ArrayList<>();
                for (JsonElement pe : o.getAsJsonArray("params")) {
                    JsonObject p = pe.getAsJsonObject();
                    List<String> ch = new ArrayList<>();
                    if (p.has("choices")) for (JsonElement c : p.getAsJsonArray("choices")) ch.add(c.getAsString());
                    ps.add(new Operation.Param(p.get("name").getAsString(), p.get("type").getAsString(),
                        p.has("default") ? p.get("default").getAsString() : "", ch));
                }
                OPS.add(new Operation(o.get("id").getAsString(), o.get("tab").getAsString(), o.get("label").getAsString(),
                    o.get("desc").getAsString(), o.get("template").getAsString(), ps,
                    o.get("advanced").getAsBoolean(), o.has("stopLabel") ? o.get("stopLabel").getAsString() : ""));
            }
        } catch (Exception ex) { VexControlClient.LOG.error("operations.json failed to load", ex); }
        try (Reader r = open("/data/settings.json")) {
            JsonArray arr = new Gson().fromJson(r, JsonArray.class);
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                SETTINGS.add(new SettingDef(o.get("key").getAsString(), o.get("kind").getAsString(), o.get("desc").getAsString()));
            }
        } catch (Exception ex) { VexControlClient.LOG.error("settings.json failed to load", ex); }
        VexControlClient.LOG.info("Catalog: {} operations, {} settings", OPS.size(), SETTINGS.size());
    }

    private static Reader open(String path) {
        return new InputStreamReader(Objects.requireNonNull(Catalog.class.getResourceAsStream(path)), StandardCharsets.UTF_8);
    }

    public static List<Operation> ops() { return OPS; }
    public static List<SettingDef> settings() { return SETTINGS; }
    public static List<Operation> opsFor(String tab) { return OPS.stream().filter(o -> o.tab().equals(tab)).toList(); }
    public static Optional<Operation> byId(String id) { return OPS.stream().filter(o -> o.id().equals(id)).findFirst(); }
    public static Optional<Operation> byLabel(String label) { return OPS.stream().filter(o -> o.label().equals(label)).findFirst(); }
}
