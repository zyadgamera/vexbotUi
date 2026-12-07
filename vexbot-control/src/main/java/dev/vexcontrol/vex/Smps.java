package dev.vexcontrol.vex;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.vexcontrol.config.ConfigStore;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** SMP list, members and the "skill tier -> VexBot difficulty preset" rule. */
public final class Smps {
    public record Member(String name, String mc, int tier, String note) {}
    public record Smp(String id, String name, String icon, String desc, List<Member> members) {}
    public record Location(String id, String label, String icon, String locate) {}

    public static final String[] TIER_NAMES = {"", "Beginner", "Casual", "Skilled", "Expert", "Legend"};
    public static final String[] PRESETS = {"", "easy", "medium", "hard", "expert", "perfect"};
    public static final String[] DIFFS = {"Easy", "Normal", "Hard", "Max"};

    public static final List<Location> LOCATIONS = List.of(
        new Location("here", "Right here", "grass_block", null),
        new Location("plains", "Plains", "short_grass", "locate biome minecraft:plains"),
        new Location("village", "Village", "emerald", "locate structure #minecraft:village"),
        new Location("forest", "Forest", "oak_log", "locate biome minecraft:forest"),
        new Location("desert", "Desert", "sand", "locate biome minecraft:desert"),
        new Location("snow", "Snowy", "snowball", "locate biome minecraft:snowy_plains"),
        new Location("savanna", "Savanna", "acacia_log", "locate biome minecraft:savanna"),
        new Location("jungle", "Jungle", "jungle_log", "locate biome minecraft:jungle"),
        new Location("badlands", "Badlands", "terracotta", "locate biome minecraft:badlands"),
        new Location("swamp", "Swamp", "lily_pad", "locate biome minecraft:swamp"));

    private static final List<Smp> SMPS = new ArrayList<>();
    private Smps() {}

    public static void load() {
        SMPS.clear();
        try (Reader r = new InputStreamReader(Objects.requireNonNull(Smps.class.getResourceAsStream("/data/smps.json")), StandardCharsets.UTF_8)) {
            JsonArray arr = new Gson().fromJson(r, JsonObject.class).getAsJsonArray("smps");
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                List<Member> ms = new ArrayList<>();
                for (JsonElement me : o.getAsJsonArray("members")) {
                    JsonObject m = me.getAsJsonObject();
                    ms.add(new Member(m.get("name").getAsString(), m.get("mc").getAsString(), m.get("tier").getAsInt(), m.has("note") ? m.get("note").getAsString() : ""));
                }
                SMPS.add(new Smp(o.get("id").getAsString(), o.get("name").getAsString(), o.get("icon").getAsString(), o.get("desc").getAsString(), ms));
            }
        } catch (Exception ex) { dev.vexcontrol.VexControlClient.LOG.error("smps.json failed", ex); }
    }

    public static List<Smp> all() { return SMPS; }
    public static Smp byId(String id) { return SMPS.stream().filter(s -> s.id().equals(id)).findFirst().orElse(SMPS.isEmpty() ? null : SMPS.get(0)); }

    /** Built-in members plus members the user added in-game. */
    public static List<Member> members(Smp smp) {
        List<Member> out = new ArrayList<>(smp.members());
        for (ConfigStore.ExtraMember x : ConfigStore.data.extraMembers.getOrDefault(smp.id(), List.of()))
            out.add(new Member(x.name, x.mc.isBlank() ? x.name : x.mc, x.tier, "Added by you"));
        return out;
    }

    public static int tier(Smp smp, Member m) {
        return ConfigStore.data.tierOverride.getOrDefault(smp.id() + "/" + m.mc(), m.tier());
    }

    public static void setTier(Smp smp, Member m, int t) {
        ConfigStore.data.tierOverride.put(smp.id() + "/" + m.mc(), Math.max(1, Math.min(5, t)));
        ConfigStore.save();
    }

    /** Normal = exactly the member's rated skill. Easy = two steps lower, Hard = one step higher, Max = perfect. */
    public static int resolveTier(int tier, String diff) {
        return switch (diff) {
            case "Easy" -> Math.max(1, tier - 2);
            case "Hard" -> Math.min(5, tier + 1);
            case "Max" -> 5;
            default -> tier;
        };
    }
    public static String preset(int tier) { return PRESETS[Math.max(1, Math.min(5, tier))]; }
    public static Location location(String id) { return LOCATIONS.stream().filter(l -> l.id().equals(id)).findFirst().orElse(LOCATIONS.get(0)); }
}
