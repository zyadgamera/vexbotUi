package dev.vexcontrol.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.vexcontrol.VexControlClient;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.keys.Binding;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Persists everything to config/vexbotcontrol.json. Loaded at startup, saved on every change. */
public final class ConfigStore {
    public static class Data {
        public boolean advanced = false;
        public String activeProfile = "Default";
        public Map<String, List<Binding>> profiles = new LinkedHashMap<>();
        public Map<String, SmpProfile> smp = new LinkedHashMap<>();
        public String activeSmp = "";
        public Map<String, List<String>> macros = new LinkedHashMap<>();
        public Set<String> knownTeams = new LinkedHashSet<>();
        public Map<String, String> lastArgs = new HashMap<>();
        public Map<String, Kit> kits = new LinkedHashMap<>();
        public Map<String, Integer> tierOverride = new HashMap<>();          // "smpId/mcName" -> 1..5
        public Map<String, List<ExtraMember>> extraMembers = new HashMap<>(); // smpId -> added members
        public String fightSmp = "lifesteal", fightMember = "", fightLocation = "here", fightDifficulty = "Normal", fightKit = "", fightStyle = "default";
    }
    public static class ExtraMember { public String name = "", mc = ""; public int tier = 2; }
    public static class SlotItem { public String key = ""; public int count = 1; public Map<String, Integer> ench = new LinkedHashMap<>(); }
    public static class Kit { public String name = ""; public Map<String, SlotItem> slots = new LinkedHashMap<>(); }
    public static class SmpProfile {
        public String name = "";
        public List<String> roster = new ArrayList<>();
        public Map<String, String> teamOf = new LinkedHashMap<>(); // player -> team
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static Data data = new Data();
    public static final java.util.function.Supplier<Kit> NEW_KIT = Kit::new;
    private static Path file() { return Mc.configDir().resolve("vexbotcontrol.json"); }

    public static void load() {
        try {
            if (Files.exists(file())) data = GSON.fromJson(Files.readString(file()), Data.class);
            if (data == null) data = new Data();
        } catch (Exception e) { VexControlClient.LOG.error("config load failed, using defaults", e); data = new Data(); }
        data.profiles.computeIfAbsent("Default", k -> new ArrayList<>());
        if (!data.profiles.containsKey(data.activeProfile)) data.activeProfile = "Default";
    }

    public static void save() {
        try { Files.writeString(file(), GSON.toJson(data)); }
        catch (Exception e) { VexControlClient.LOG.error("config save failed", e); }
    }

    public static List<Binding> bindings() { return data.profiles.get(data.activeProfile); }
}
