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
    public record Member(String key, String name, String mc, int tier, String note, String status, String src, ConfigStore.ExtraMember extra, boolean disabled) {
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
                    String key = mc.isBlank() ? "n:" + m.get("name").getAsString() : mc;
                    ms.add(new Member(key, m.get("name").getAsString(), mc, m.get("tier").getAsInt(), str(m, "note"), str(m, "status"), str(m, "src"), null, false));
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

    /** Built-in SMPs followed by SMPs the user created (kept separate: ids start with "c:"). */
    public static List<Smp> all() {
        List<ConfigStore.CustomSmp> cs = ConfigStore.data.customSmps;
        if (cs.isEmpty()) return SMPS;
        if (merged == null || mergedFor != cs.size() + SMPS.size() * 1000) {
            merged = new ArrayList<>(SMPS);
            for (ConfigStore.CustomSmp c : cs)
                merged.add(new Smp(c.id, c.name, "writable_book", "Your own SMP. Everything here was added by you.", "user", "Same as any SMP: bots fight the members you add.", List.of(), List.of(), List.of(), List.of()));
            mergedFor = cs.size() + SMPS.size() * 1000;
        }
        return merged;
    }
    private static List<Smp> merged; private static int mergedFor = -1;
    public static void invalidate() { merged = null; mergedFor = -1; }
    public static Smp byId(String id) { return all().stream().filter(s -> s.id().equals(id)).findFirst().orElse(all().isEmpty() ? null : all().get(0)); }

    public static Smp createCustom(String name) {
        ConfigStore.CustomSmp c = new ConfigStore.CustomSmp(); c.name = name.trim();
        ConfigStore.data.customSmps.add(c); invalidate(); ConfigStore.save();
        return byId(c.id);
    }
    public static void deleteCustom(Smp smp) {
        ConfigStore.data.customSmps.removeIf(c -> c.id.equals(smp.id()));
        ConfigStore.data.extraMembers.remove(smp.id()); invalidate(); ConfigStore.save();
    }

    private static boolean shown(String status) { return !ConfigStore.data.hideUnverified || status.equals("sourced") || status.equals("manual") || status.equals("user") || status.equals("verified") || status.equals("listed"); }

    /** An entry whose username was checked against Mojang becomes "verified" (account exists) or "missing" (no such account). */
    private static String eff(String mc, String st) {
        if (st.equals("manual") || st.equals("sourced")) return st;
        if (UserVerify.ok(mc)) return "verified";
        if (UserVerify.none(mc)) return "missing";
        return st;
    }

    /** Built-in members hidden because no source states their in-game name. */
    public static int hiddenCount(Smp smp) {
        if (!ConfigStore.data.hideUnverified) return 0;
        int n = 0;
        for (Member b : smp.base()) {
            ConfigStore.MemberEdit ed = ConfigStore.data.memberEdit.get(smp.id() + "/" + b.key());
            if (ed != null && ed.removed) continue;
            if (!shown(eff(ed != null && !ed.mc.isBlank() ? ed.mc : b.mc(), b.status())) && (ed == null || !ed.verified) && (ed == null || ed.mc.isBlank() || ed.mc.equals(b.mc()))) n++;
        }
        return n;
    }

    public static void setVerified(Smp smp, Member m, boolean v) {
        if (m.extra() != null) return;
        ConfigStore.data.memberEdit.computeIfAbsent(editKey(smp, m), k -> new ConfigStore.MemberEdit()).verified = v;
        ConfigStore.save();
    }
    public static void setDisabled(Smp smp, Member m, boolean v) {
        if (m.extra() != null) m.extra().disabled = v;
        else ConfigStore.data.memberEdit.computeIfAbsent(editKey(smp, m), k -> new ConfigStore.MemberEdit()).disabled = v;
        ConfigStore.save();
    }

    /** User-made changes for one SMP as JSON (added members, corrected usernames, verified marks). */
    public static String exportJson(Smp smp) {
        JsonObject o = new JsonObject();
        o.addProperty("smp", smp.id());
        JsonArray add = new JsonArray();
        for (ConfigStore.ExtraMember x : ConfigStore.data.extraMembers.getOrDefault(smp.id(), List.of())) {
            JsonObject j = new JsonObject(); j.addProperty("name", x.name); j.addProperty("mc", x.mc); j.addProperty("tier", x.tier); add.add(j);
        }
        o.add("members", add);
        return new Gson().toJson(o);
    }
    /** Adds members from exported JSON; invalid usernames are skipped. Returns the number added, or -1 if unreadable. */
    public static int importJson(Smp smp, String text) {
        try {
            JsonObject o = new Gson().fromJson(text, JsonObject.class);
            int n = 0;
            for (JsonElement e : o.getAsJsonArray("members")) {
                JsonObject j = e.getAsJsonObject();
                String name = j.get("name").getAsString(), mc = j.get("mc").getAsString();
                if (!validName(mc) || name.isBlank()) continue;
                boolean dup = ConfigStore.data.extraMembers.getOrDefault(smp.id(), List.of()).stream().anyMatch(x -> x.mc.equalsIgnoreCase(mc));
                if (dup) continue;
                add(smp, name, mc);
                List<ConfigStore.ExtraMember> l = ConfigStore.data.extraMembers.get(smp.id());
                if (j.has("tier")) l.get(l.size() - 1).tier = Math.max(1, Math.min(5, j.get("tier").getAsInt()));
                n++;
            }
            ConfigStore.save();
            return n;
        } catch (Exception ex) { return -1; }
    }

    private static String editKey(Smp smp, Member m) { return smp.id() + "/" + m.key(); }

    /** Built-in members (minus removed, with edits applied) followed by members the user added. */
    public static List<Member> members(Smp smp) {
        List<Member> out = new ArrayList<>();
        for (Member b : smp.base()) {
            ConfigStore.MemberEdit ed = ConfigStore.data.memberEdit.get(smp.id() + "/" + b.key());
            int t = ConfigStore.data.tierOverride.getOrDefault(smp.id() + "/" + b.key(), b.tier());
            if (ed == null) { String es = eff(b.mc(), b.status()); if (shown(es)) out.add(new Member(b.key(), b.name(), b.mc(), t, b.note(), es, b.src(), null, false)); continue; }
            if (ed.removed) continue;
            String mc = ed.mc.isBlank() ? b.mc() : ed.mc;
            String st = ed.verified ? "manual" : eff(mc, mc.equals(b.mc()) ? b.status() : "user");
            if (!shown(st)) continue;
            out.add(new Member(b.key(), ed.name.isBlank() ? b.name() : ed.name, mc, t, ed.note.isBlank() ? b.note() : ed.note, st, b.src(), null, ed.disabled));
        }
        for (ConfigStore.ExtraMember x : ConfigStore.data.extraMembers.getOrDefault(smp.id(), List.of()))
            out.add(new Member("x:" + x.name + "/" + x.mc, x.name, x.mc.isBlank() ? x.name : x.mc, x.tier, "Added by you.", eff(x.mc.isBlank() ? x.name : x.mc, "user"), "", x, x.disabled));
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
        Activity.add("config", "Added " + x.name + " (" + x.mc + ") to " + smp.name());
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

    /** Brings back built-in entries you removed. Username corrections, verified marks and ratings you made are kept. */
    public static void restoreDefaults(Smp smp) {
        String p = smp.id() + "/";
        for (var e : ConfigStore.data.memberEdit.entrySet()) if (e.getKey().startsWith(p)) e.getValue().removed = false;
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
