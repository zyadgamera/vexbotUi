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
        public Map<String, List<ExtraMember>> extraMembers = new HashMap<>(); // smpId -> members added by the user
        public Map<String, MemberEdit> memberEdit = new HashMap<>();          // "smpId/builtInKey" -> edit or removal
        public String fightSmp = "strength", fightMember = "", fightLocation = "here", fightDifficulty = "Normal", fightKit = "", fightStyle = "default";

        // ---- window / interface settings
        public int winX = -1, winY = -1, winW = 0, winH = 0;
        public boolean winMax = false, minimized = false;
        public boolean animations = true, uiSounds = true, touchMode = false, dimBackground = true;
        public float animSpeed = 1f;
        public java.util.List<String> tabOrder = new java.util.ArrayList<>(), tabHidden = new java.util.ArrayList<>(); public java.util.concurrent.ConcurrentHashMap<String, String> nameCheck = new java.util.concurrent.ConcurrentHashMap<>(); public boolean onlyVexbotServers = true; public String pickedKit = ""; public java.util.Set<String> pvpOn = new java.util.HashSet<>(), pvpOff = new java.util.HashSet<>();
    public boolean pixelIcons = true, gateAllKeys = true, toastBlocked = false;
        public int openKeyCode = -1;
        public Map<String, List<String>> teamMembers = new LinkedHashMap<>();
        public List<String> controlFavs = new ArrayList<>();
        public Weapons weapons = new Weapons();
        public List<String> serverIps = new ArrayList<>();
    public float uiScale = 1f, winScale = 1f; public boolean shotsOff, shotsAutoOff; public float bgOpacity = 1f; public int panelGap = 0; public int accent = 0x6E6E6E; public int themeVer;
        public String afterCommand = "KEEP";   // KEEP | MINIMIZE | CLOSE
        public float uiOpacity = 1f;               // 0.3 .. 1
        public boolean compactLayout = false, rememberTab = true;
        public int sidebarW = 0;                   // 0 = automatic
        public int cornerRadius = 8;               // 0 = square
        public int guiScale = 0;                   // -1 = never touch GUI scale, 0 = auto-fit, 1..6 fixed
        public String lastTab = "Home";
        public boolean showUnverified = false, hideUnverified = false;
        public String surface = "Black";
        public Map<String, BotCfg> botCfg = new LinkedHashMap<>();
        public Map<String, BotCfg> botProfiles = new LinkedHashMap<>();
        public boolean borders = true, showHeads = true, applyTeamDefault = false;
        public int refreshSecs = 8;
        public TeamCfg teamDefault = new TeamCfg();
        public List<String> homeHide = new ArrayList<>();
        public Map<String, PageBar> pageBars = new LinkedHashMap<>();
        public String homeNote = ""; public int[] homeRows = {30, 40, 30};
        public List<QA> quickActions = null;                                  // null = defaults
        public Map<String, List<QA>> qaLayouts = new LinkedHashMap<>();
        public Map<String, TeamCfg> teamCfg = new LinkedHashMap<>();
        public Map<String, TeamCfg> teamPresets = new LinkedHashMap<>();
        public List<CustomSmp> customSmps = new ArrayList<>();

        // ---- arena
        public List<Place> places = new ArrayList<>();
        public String arenaKind = "end";           // end | custom | cave
        public String endZone = "main";            // main | outer | custom
        public String arenaPlaceId = "";
        public int customX = 0, customY = 64, customZ = 0;
        public String customDim = "overworld";
        public boolean dragonGuard = true;
        public boolean teleportPlayer = true;
        public int caveRadius = 8, caveBudgetMs = 3;
        public List<CaveRec> caves = new ArrayList<>();

        // ---- battle
        public String battleMode = "1v1";
        public int battleBotsA = 1, battleBotsB = 1;
        public boolean playerFights = true;
    }
    public static class ExtraMember { public String name = "", mc = ""; public int tier = 2; public boolean disabled = false; }
    /** A Quick Action: either a catalog operation with filled arguments (kind "op") or a jump to a tab (kind "nav"). */
    /** Everything the Weapons tab remembers. Empty text = not set. */
    public static class Weapons {
        public String giveTo = "me", orbPrefix = "orbital ", orbCmd = "";
        public List<String> orbFavs = new ArrayList<>();
        // Call out null rod
        public String nullCmd = "vexbot null spawn cluster", nullTeam = "", nullTarget = "", nullTrigger = "break", nullPortals = "leave";
        public int nullDur = 2; public boolean nullAnyone = false;
        // Storm rod
        public String stormTrigger = "break", stormTrail = "tnt", stormTarget = "nearest", stormName = "";
        public int stormDur = 2, stormSecs = 10; public float stormDps = 2f, stormSpeed = 0.25f; public boolean stormAnyone = true;
        // Spawner rod
        public String spTrigger = "cast", spKit = "", spTeam = "", spTarget = "", spPrefix = "Spawn", spPortals = "leave";
        public int spCount = 5, spDur = 5; public boolean spAnyone = false;
    }
    public static class QA { public String label = "", icon = "paper", kind = "op", ref = ""; public Map<String, String> args = new HashMap<>(); }
    /** Per-team behaviour kept by this window. "" = not set (nothing is sent for it). Colour/icon are local decoration only. */
    public static class TeamCfg {
        public int color = 0x8A4DFF; public String icon = "white_banner";
        public String playstyle = "", level = "", protectboss = "", followboss = "", maintainformation = "", retreatwhenlow = "", formation = "", kit = "";
    }
    /** What you want a bot to do. "" = not set (nothing is sent). Saved per bot and as named profiles. */
    public static class BotCfg { public String playstyle = "", level = "", kit = "", follow = ""; }
    public static class CustomSmp { public String id = "c:" + Long.toString(System.nanoTime(), 36), name = ""; }
    /** Edit or removal of a built-in roster entry. removed=true hides it; non-empty fields override. */
    public static class MemberEdit { public boolean removed = false, verified = false, disabled = false; public String name = "", mc = "", note = ""; }
    /** A saved place. dim = overworld | nether | end. */
    public static class Place {
        public String id = Long.toString(System.nanoTime(), 36);
        public String name = "";
        public String dim = "overworld";
        public int x, y, z;
        public boolean fav;
        public float yaw, pitch;
        public String biome = "", note = "", shot = "";
        public boolean surface;   // true = Y unknown: teleport onto the surface at x,z
    }
    /** A discovered cave kept in the cache. */
    public static class CaveRec {
        public String id = Long.toString(System.nanoTime(), 36);
        public String dim = "overworld";
        public int x, y, z, volume, clearance, width, hazard;
        public String rank = "C";
        public boolean saved = false;
        public String name = "";
        public transient byte[] preview;   // 0..255 openness per cell of a top-down map, session only
        public transient int pw, ph;
    }
    public static class SlotItem { public String key = ""; public int count = 1; public Map<String, Integer> ench = new LinkedHashMap<>(); /** Items outside the catalogue (imported from a server kit): the item id and any other components, kept as-is. */ public String id = "", extra = ""; }
    /** A strip a user can add above any page: a coloured note plus their own one-click buttons. */
    public static class PageBar { public String note = ""; public int color = 0x6E6E6E; public int size = 0; public List<QA> buttons = new ArrayList<>(); }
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
        if (data.places == null) data.places = new ArrayList<>();
        if (data.caves == null) data.caves = new ArrayList<>();
        if (data.memberEdit == null) data.memberEdit = new HashMap<>();
        if (data.customSmps == null) data.customSmps = new ArrayList<>();
        if (data.botCfg == null) data.botCfg = new LinkedHashMap<>();
        if (data.botProfiles == null) data.botProfiles = new LinkedHashMap<>();
        if (data.teamDefault == null) data.teamDefault = new TeamCfg();
        if (data.homeHide == null) data.homeHide = new ArrayList<>();
        if (data.surface == null) data.surface = "Black";
        if (data.themeVer < 3) { data.themeVer = 3; data.accent = 0x6E6E6E; data.surface = "Black"; }
        if (data.themeVer < 4) { data.themeVer = 4; data.hideUnverified = true; }
        if (data.themeVer < 5) {
            data.themeVer = 5;
            if (data.quickActions != null) {
                data.quickActions.add(dev.vexcontrol.vex.QuickActions.op("Stop Wandering", "lead", "tools:Any command", "command", "vexbot settings wander false"));
                data.quickActions.add(dev.vexcontrol.vex.QuickActions.op("Allow Wandering", "oak_boat", "tools:Any command", "command", "vexbot settings wander true"));
            }
        }
        if (data.themeVer < 6) { data.themeVer = 6; data.afterCommand = "KEEP"; data.guiScale = -1; data.uiScale = 1f; }
        if (data.tabOrder == null) data.tabOrder = new java.util.ArrayList<>();
        if (data.tabHidden == null) data.tabHidden = new java.util.ArrayList<>();
        if (data.qaLayouts == null) data.qaLayouts = new LinkedHashMap<>();
        if (data.teamCfg == null) data.teamCfg = new LinkedHashMap<>();
        if (data.teamPresets == null) data.teamPresets = new LinkedHashMap<>();
        if (data.extraMembers == null) data.extraMembers = new HashMap<>();
        data.minimized = false;   // a fresh launch never starts minimized
        dev.vexcontrol.ui.Theme.setAccent(data.accent);
        applyAppearance();
    }

    public static void applyAppearance() {
        dev.vexcontrol.ui.Gfx.opacity = Math.max(0.3f, Math.min(1f, data.uiOpacity));
        dev.vexcontrol.ui.Gfx.bgOpacity = Math.max(0.2f, Math.min(1f, data.bgOpacity <= 0 ? 1f : data.bgOpacity));
        dev.vexcontrol.ui.Gfx.maxRadius = Math.max(0, Math.min(10, data.cornerRadius));
        dev.vexcontrol.ui.Gfx.borders = data.borders;
        dev.vexcontrol.ui.Theme.setSurface(data.surface);
    }

    public static void save() {
        try { Files.writeString(file(), GSON.toJson(data)); }
        catch (Exception e) { VexControlClient.LOG.error("config save failed", e); }
    }

    public static List<Binding> bindings() { return data.profiles.get(data.activeProfile); }
}
