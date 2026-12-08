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

/**
 * SMP profiles, rosters and the "skill rating -> VexBot difficulty preset" rule.
 * Built-in rosters are researched data (data/smps.json); the user can edit, remove and add members and every
 * change is stored in the config, never in the built-in data.
 */
public final class Smps {
    /** status: sourced | listed | unverified | user. key identifies built-in entries across edits. */
    public record Member(String key, String name, String mc, int tier, String note, String status, String src, ConfigStore.ExtraMember extra) {
        public boolean builtin() { return extra == null; }
        public boolean hasUsername() { return mc != null && mc.matches("[A-Za-z0-9_]{3,16}"); }
    }
    public record Mechanic(String text, String src, boolean verified) {}
    public record KitRef(String name, String note, boolean verified) {}
    public record Smp(String id, String name, String icon, String desc, String status, String botSupport,
                      List<String> sources, List<Mechanic> mechanics, List<KitRef> kits, List<Member> base) {}

    public static final String[] TIER_NAMES = {"", "Beginner", "Casual", "Skilled", "Expert", "Legend"};
    public static final String[] PRESETS = {"", "easy", "medium", "hard", "expert", "perfect"};
    public static final String[] DIFFS = {"Easy", "Normal", "Hard", "Max"};

    private static final List<Smp> SMPS = new ArrayList<>();
    private Smps() {}

    public static void load() {
        SMPS.clear();
        try (Reader r = new InputStreamReader(Objects.requireNonNull(Smps.class.getResourceAsStream("/data/smps.json")), StandardCharsets.UTF_8)) {
            JsonArray arr = new Gson().fromJson(r, JsonObject.class).getAsJsonArray("smps");
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                String id = o.get("id").getAsString();
                List<Member> ms = new ArrayList<>();
                for (JsonElement me : o.getAsJsonArray("members")) {
                    JsonObject m = me.getAsJsonObject();
                    String mc = m.get("mc").getAsString();
                    ms.add(new Member(mc, m.get("name").getAsString(), mc, m.get("tier").getAsInt(), str(m, "note"), str(m, "status"), str(m, "src"), null));
                }
                List<String> src = new ArrayList<>();
                for (JsonElement s : o.getAsJsonArray("sources")) src.add(s.getAsString());
                List<Mechanic> mech = new ArrayList<>();
                for (JsonElement s : o.getAsJsonArray("mechanics")) { JsonObject m = s.getAsJsonObject(); mech.add(new Mechanic(str(m, "text"), str(m, "src"), m.get("verified").getAsBoolean())); }
                List<KitRef> kits = new ArrayList<>();
                for (JsonElement s : o.getAsJsonArray("kits")) { JsonObject m = s.getAsJsonObject(); kits.add(new KitRef(str(m, "name"), str(m, "note"), m.get("verified").getAsBoolean())); }
                SMPS.add(new Smp(id, o.get("name").getAsString(), o.get("icon").getAsString(), o.get("desc").getAsString(),
                    str(o, "status"), str(o, "botSupport"), src, mech, kits, ms));
            }
        } catch (Exception ex) { dev.vexcontrol.VexControlClient.LOG.error("smps.json failed", ex); }
    }

    private static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : ""; }

    public static List<Smp> all() { return SMPS; }
    public static Smp byId(String id) { return SMPS.stream().filter(s -> s.id().equals(id)).findFirst().orElse(SMPS.isEmpty() ? null : SMPS.get(0)); }

    private static String editKey(Smp smp, Member m) { return smp.id() + "/" + m.key(); }

    /** Built-in members (minus removed, with edits applied) followed by members the user added. */
    public static List<Member> members(Smp smp) {
        List<Member> out = new ArrayList<>();
        for (Member b : smp.base()) {
            ConfigStore.MemberEdit ed = ConfigStore.data.memberEdit.get(smp.id() + "/" + b.key());
            int t = ConfigStore.data.tierOverride.getOrDefault(smp.id() + "/" + b.key(), b.tier());
            if (ed == null) { out.add(t == b.tier() ? b : new Member(b.key(), b.name(), b.mc(), t, b.note(), b.status(), b.src(), null)); continue; }
            if (ed.removed) continue;
            String mc = ed.mc.isBlank() ? b.mc() : ed.mc;
            out.add(new Member(b.key(), ed.name.isBlank() ? b.name() : ed.name, mc, t, ed.note.isBlank() ? b.note() : ed.note,
                mc.equals(b.mc()) ? b.status() : "user", b.src(), null));
        }
        for (ConfigStore.ExtraMember x : ConfigStore.data.extraMembers.getOrDefault(smp.id(), List.of()))
            out.add(new Member("x:" + x.name + "/" + x.mc, x.name, x.mc.isBlank() ? x.name : x.mc, x.tier, "Added by you.", "user", "", x));
        return out;
    }

    public static int tier(Smp smp, Member m) { return m.tier(); }

    public static void setTier(Smp smp, Member m, int t) {
        t = Math.max(1, Math.min(5, t));
        if (m.extra() != null) m.extra().tier = t; else ConfigStore.data.tierOverride.put(editKey(smp, m), t);
        ConfigStore.save();
    }

    public static boolean validName(String s) { return s != null && s.matches("[A-Za-z0-9_]{3,16}"); }

    public static void add(Smp smp, String name, String mc) {
        ConfigStore.ExtraMember x = new ConfigStore.ExtraMember();
        x.name = name.trim(); x.mc = mc.isBlank() ? name.trim() : mc.trim(); x.tier = 3;
        ConfigStore.data.extraMembers.computeIfAbsent(smp.id(), k -> new ArrayList<>()).add(x);
        ConfigStore.save();
    }

    public static void remove(Smp smp, Member m) {
        if (m.extra() != null) { List<ConfigStore.ExtraMember> l = ConfigStore.data.extraMembers.get(smp.id()); if (l != null) l.remove(m.extra()); }
        else { ConfigStore.MemberEdit ed = ConfigStore.data.memberEdit.computeIfAbsent(editKey(smp, m), k -> new ConfigStore.MemberEdit()); ed.removed = true; }
        ConfigStore.save();
    }

    public static void edit(Smp smp, Member m, String name, String mc, String note) {
        if (m.extra() != null) { m.extra().name = name.trim(); m.extra().mc = mc.trim(); }
        else {
            ConfigStore.MemberEdit ed = ConfigStore.data.memberEdit.computeIfAbsent(editKey(smp, m), k -> new ConfigStore.MemberEdit());
            ed.removed = false; ed.name = name.trim(); ed.mc = mc.trim(); ed.note = note.trim();
        }
        ConfigStore.save();
    }

    /** Brings back removed or edited built-in entries and clears rating overrides for this SMP. */
    public static void restoreDefaults(Smp smp) {
        String p = smp.id() + "/";
        ConfigStore.data.memberEdit.keySet().removeIf(k -> k.startsWith(p));
        ConfigStore.data.tierOverride.keySet().removeIf(k -> k.startsWith(p));
        ConfigStore.save();
    }

    /** Normal = exactly the member's rating. Easy = two steps lower, Hard = one step higher, Max = perfect. */
    public static int resolveTier(int tier, String diff) {
        return switch (diff) {
            case "Easy" -> Math.max(1, tier - 2);
            case "Hard" -> Math.min(5, tier + 1);
            case "Max" -> 5;
            default -> tier;
        };
    }
    public static String preset(int tier) { return PRESETS[Math.max(1, Math.min(5, tier))]; }
}
