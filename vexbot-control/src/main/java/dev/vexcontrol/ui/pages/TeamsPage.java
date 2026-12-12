package dev.vexcontrol.ui.pages;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Activity;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;

import java.util.*;

/**
 * Team management on top of the real /vexbot team commands. VexBot only reports member COUNTS, so member lists are
 * requested with "Show members" (the answer appears in chat). Colour and icon are local decoration. The behaviour
 * section stores what you want per team; "Apply" sends only the values you set.
 */
public class TeamsPage extends Page {
    private static final int[] COLORS = {0x8A4DFF, 0xFF4D6A, 0x4D8AFF, 0x35C46B, 0xFF9A3D, 0xE05CC8, 0xF0E050, 0xDDDDDD};
    private static final String[] ICONS = {"white_banner", "red_banner", "blue_banner", "green_banner", "yellow_banner", "purple_banner", "black_banner", "shield", "iron_sword", "bow"};
    private static final String[] STYLES = {"", "default", "safe", "defensive", "balanced", "aggressive", "adaptive"};
    private static final String[] LEVELS = {"", "easy", "medium", "hard", "expert", "perfect"};
    private static final String[] TRI = {"", "on", "off"};

    private final ListView teams = new ListView(28);
    private String mineOpts = "";
    private String sel = "", newName = "", follow = "", spawnName = "", presetName = "", spawnAmt = "4";
    private boolean confirmDelete;
    private int presetIdx;
    private int c1, c2, c3;
    private static int rightTab = 0, qPage = 0;
    /** One-click team commands. {t} = the selected team, {me} = you, {pos} = where you stand. Several commands are separated by ';'. */
    private static final String[][] QUICK = {
        {"Spawn 1 bot", "zombie_spawn_egg", "vexbot team {t} spawn"}, {"Spawn 5 bots", "zombie_spawn_egg", "vexbot team {t} spawn;vexbot team {t} spawn;vexbot team {t} spawn;vexbot team {t} spawn;vexbot team {t} spawn"},
        {"Add all bots", "name_tag", "vexbot team {t} members addall"}, {"Clear members", "barrier", "vexbot team {t} members clear"},
        {"List members", "book", "vexbot team {t} members list"}, {"Random gear", "chest", "vexbot teamrandomgear {t}"},
        {"Follow me", "lead", "vexbot team {t} follow {me}"}, {"Stop following", "oak_door", "vexbot team {t} follow stop"},
        {"Teleport to me", "ender_pearl", "vexbot teamtp {t} {pos}"}, {"Walk to me", "compass", "vexbot teamgoto {t} {pos}"},
        {"Stop walking", "barrier", "vexbot teamgoto {t} stop"}, {"Hide team", "glass", "vexbot team {t} hide"},
        {"Unhide team", "ender_eye", "vexbot team {t} hide stop"}, {"Aggressive", "iron_sword", "vexbot teamplaystyle {t} aggressive"},
        {"Defensive", "shield", "vexbot teamplaystyle {t} defensive"}, {"Balanced", "golden_apple", "vexbot teamplaystyle {t} balanced"},
        {"Safe", "oak_boat", "vexbot teamplaystyle {t} safe"}, {"Adaptive", "clock", "vexbot teamplaystyle {t} adaptive"},
        {"Skill: easy", "wooden_sword", "vexbot teamdifficulty {t} preset easy"}, {"Skill: hard", "iron_sword", "vexbot teamdifficulty {t} preset hard"},
        {"Skill: perfect", "netherite_sword", "vexbot teamdifficulty {t} preset perfect"}, {"Surround me", "target", "vexbot teamsurround {t} {me}"},
        {"Stop surround", "barrier", "vexbot teamsurround {t} stop"}, {"Guard me", "shield", "vexbot teambodyguard {t} {me}"},
        {"Stop guarding", "barrier", "vexbot teambodyguard {t} stop"}, {"Wander 20", "lead", "vexbot teamwander {t} 20"},
        {"Stop wandering", "saddle", "vexbot teamwander {t} stop"}, {"Revenge on", "iron_axe", "vexbot teamtargets {t} revenge true"},
        {"Clear targets", "barrier", "vexbot teamtargets {t} clear"}, {"Show targets", "book", "vexbot teamtargets {t} list"},
        {"Mine status", "iron_pickaxe", "vexbot teammine {t} status"}, {"Stop mining", "barrier", "vexbot teammine {t} stop"}};
    private String formation = "", radius = "20", allyTeam = "", effect = "", skin = "", namesPool = "";

    @Override public int minHeight() { return 440; }

    @Override protected void init() {
        VexState.refreshIfStale();
        c1 = Math.max(150, w * 26 / 100); c2 = Math.max(190, w * 33 / 100); c3 = w - c1 - c2 - 12;
        if (sel.isEmpty() || !teamNames().contains(sel)) sel = teamNames().isEmpty() ? "" : teamNames().get(0);
        field(x, y + h - 52, c1 - 6, 18, "New team name", newName, v -> newName = v);
        int x2 = x + c1 + 6, x3 = x2 + c2 + 6;
        field(x2 + 8, y + 186, c2 - 16 - 64, 18, "Bot name (optional)", spawnName, v -> spawnName = v);
        field(x2 + c2 - 8 - 56, y + 186, 56, 18, "Amount", spawnAmt, v -> spawnAmt = v);
        if (rightTab == 0) field(x3 + 8, y + 182, c3 - 16, 18, "Player to follow", follow, v -> follow = v);
        else if (rightTab == 1) {
            int fw = c3 - 16 - 66;
            field(x3 + 8, y + 128, fw, 18, "Formation shape (e.g. line, circle)", formation, v -> formation = v);
            field(x3 + 8, y + 152, fw, 18, "Radius", radius, v -> radius = v);
            field(x3 + 8, y + 176, fw, 18, "Other team", allyTeam, v -> allyTeam = v);
            field(x3 + 8, y + 200, fw, 18, "Effect and seconds, e.g. speed 60", effect, v -> effect = v);
            field(x3 + 8, y + 224, fw, 18, "Skin name", skin, v -> skin = v);
            field(x3 + 8, y + 248, fw, 18, "Name pool", namesPool, v -> namesPool = v);
            field(x3 + 8, y + 342, c3 - 16, 18, "Mine options (as the usage above)", mineOpts, v -> mineOpts = v);
        }
    }

    private List<String> teamNames() {
        LinkedHashSet<String> s = new LinkedHashSet<>(VexState.teams.keySet());
        return new ArrayList<>(s);
    }
    private ConfigStore.TeamCfg cfg() { return sel.isEmpty() ? new ConfigStore.TeamCfg() : ConfigStore.data.teamCfg.computeIfAbsent(sel, k -> new ConfigStore.TeamCfg()); }
    private static String next(String[] arr, String cur) { int i = Arrays.asList(arr).indexOf(cur); return arr[(i + 1) % arr.length]; }
    private void cmd(String c) { VexLink.runUi(c); VexState.refresh(); }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Teams", "Create teams, manage members, set team behaviour");
        List<String> names = teamNames();
        int top = y + 28, bh = h - 28;
        // ---------------- left: team list
        Gfx.card(c, f, x, top, c1, bh, "Teams (" + names.size() + ")", null);
        ui.button(c, f, "Refresh", null, x + c1 - 62, top + 6, 56, 14, 0, VexState::refresh);
        teams.rowH = 28;
        teams.render(ui, c, x + 6, top + 26, c1 - 12, bh - 26 - 62, names.size(), names.indexOf(sel), (cc, i, rx, ry, rw, rh, s, hv) -> {
            String n = names.get(i); ConfigStore.TeamCfg tc = ConfigStore.data.teamCfg.get(n);
            cc.drawItem(Icons.item(tc == null ? "white_banner" : tc.icon), rx + 4, ry + 4);
            Gfx.rr(cc, rx + 24, ry + 5, 3, rh - 10, 1, 0xFF000000 | (tc == null ? Theme.ACCENT & 0xFFFFFF : tc.color));
            Gfx.textS(cc, f, n, rx + 32, ry + 3, Theme.TEXT);
            Gfx.fit(cc, f, VexState.teams.getOrDefault(n, ""), rx + 32, ry + 14, rw - 36, Theme.MUTED);
        }, i -> { sel = names.get(i); confirmDelete = false; host.rebuild(); });
        if (names.isEmpty()) Gfx.fit(c, f, "No teams. Create one below.", x + 12, top + 34, c1 - 20, Theme.MUTED);
        int by = top + bh - 52 + 0;
        ui.button(c, f, "Create team", Icons.item("white_banner"), x + 0, top + bh - 30, (c1 - 6) / 2 + 12, 22, 1, () -> {
            String n = newName.trim();
            if (!n.matches("[A-Za-z0-9_]{1,16}")) { Toasts.push("Team names: 1-16 letters, digits or _ .", Toasts.WARN); return; }
            cmd("vexbot teamcreate " + n); sel = n; newName = "";
            if (ConfigStore.data.applyTeamDefault) ConfigStore.data.teamCfg.put(n, copy(ConfigStore.data.teamDefault));
            host.rebuild();
        });
        ui.button(c, f, confirmDelete ? "Really delete?" : "Delete", Icons.item("barrier"), x + (c1 - 6) / 2 + 16, top + bh - 30, c1 - 6 - ((c1 - 6) / 2 + 16) + 6, 22, 0, () -> {
            if (sel.isEmpty()) return;
            if (!confirmDelete) { confirmDelete = true; Toasts.push("Click again to delete team " + sel, Toasts.WARN); return; }
            cmd("vexbot teamdelete " + sel + " confirm"); Activity.add("teams", "Deleted team " + sel); confirmDelete = false; sel = "";
        });
        // ---------------- middle: members
        int x2 = x + c1 + 6;
        Gfx.card(c, f, x2, top, c2, bh, sel.isEmpty() ? "Members" : "Members - " + sel, VexState.teams.getOrDefault(sel, null));
        if (sel.isEmpty()) { Gfx.fit(c, f, "Select a team.", x2 + 10, top + 34, c2 - 20, Theme.MUTED); }
        else {
            List<String> chosen = BotSelection.current();
            int bw = c2 - 16, yy = top + 32;
            Gfx.fit(c, f, "Selected bots: " + chosen.size() + (chosen.isEmpty() ? "  (pick them on the Bots tab)" : ""), x2 + 8, yy, bw, Theme.MUTED); yy += 14;
            ui.button(c, f, "Add selected bots", Icons.item("armor_stand"), x2 + 8, yy, bw, 20, 1, () -> {
                if (chosen.isEmpty()) { Toasts.push("Select bots on the Bots tab first.", Toasts.WARN); return; }
                cmd("vexbot team " + sel + " members add " + String.join(" ", chosen));
            }); yy += 24;
            ui.button(c, f, "Remove selected bots", null, x2 + 8, yy, bw, 20, 0, () -> {
                if (chosen.isEmpty()) { Toasts.push("Select bots on the Bots tab first.", Toasts.WARN); return; }
                cmd("vexbot team " + sel + " members remove " + String.join(" ", chosen));
            }); yy += 24;
            int hw = (bw - 4) / 2;
            ui.button(c, f, "Add all bots", null, x2 + 8, yy, hw, 20, 0, () -> cmd("vexbot team " + sel + " members addall"));
            ui.button(c, f, "Clear members", null, x2 + 12 + hw, yy, hw, 20, 0, () -> cmd("vexbot team " + sel + " members clear")); yy += 24;
            ui.button(c, f, "List members in chat", null, x2 + 8, yy, bw, 20, 0, () -> VexLink.runUi("vexbot team " + sel + " members list")); yy += 26;
            Gfx.text(c, f, "Spawn new bots into this team", x2 + 8, yy, Theme.MUTED);
            // fields sit at y+176 (init); buttons below them
            int sy = y + 208;
            ui.button(c, f, "Spawn bot", null, x2 + 8, sy, hw, 20, 0, () -> cmd("vexbot team " + sel + " spawn" + (spawnName.isBlank() ? "" : " " + spawnName.trim())));
            ui.button(c, f, "Mass spawn", null, x2 + 12 + hw, sy, hw, 20, 0, () -> {
                String a = spawnAmt.trim();
                if (!a.matches("\\d{1,3}") || Integer.parseInt(a) < 1) { Toasts.push("Amount must be a number.", Toasts.WARN); return; }
                { int n = Math.min(50, Integer.parseInt(a)); java.util.List<String> q = new ArrayList<>(); for (int i = 0; i < n; i++) q.add("vexbot team " + sel + " spawn"); VexLink.queue(q); Toasts.push("Spawning " + n + " bots into " + sel, Toasts.INFO); }
            });
            // look: colour + icon (local)
            ConfigStore.TeamCfg tc = cfg();
            int ly = sy + 32;
            Gfx.text(c, f, "Colour and icon (only shown in this mod)", x2 + 8, ly, Theme.MUTED); ly += 12;
            for (int i = 0; i < COLORS.length; i++) {
                int col = COLORS[i], sx = x2 + 8 + i * 22;
                Gfx.rrB(c, sx, ly, 18, 16, 4, 0xFF000000 | col, tc.color == col ? 0xFFFFFFFF : Theme.BORDER);
                ui.hit(sx, ly, 18, 16, () -> { tc.color = col; ConfigStore.save(); });
            }
            ly += 22;
            c.drawItem(Icons.item(tc.icon), x2 + 10, ly);
            ui.button(c, f, "Change icon", null, x2 + 34, ly - 2, bw - 26, 20, 0, () -> { tc.icon = next(ICONS, tc.icon); ConfigStore.save(); });
        }
        // ---------------- right: behaviour
        int x3 = x2 + c2 + 6;
        Gfx.card(c, f, x3, top, c3, bh, rightTab == 0 ? "Team behaviour" : rightTab == 1 ? "Leader & actions" : rightTab == 2 ? "All-bot behaviour" : "Quick actions", null);
        ui.button(c, f, rightTab == 0 ? "Leader & actions >" : rightTab == 1 ? "All-bot toggles >" : rightTab == 2 ? "Quick actions >" : "< Team behaviour", null, x3 + c3 - 112, top + 4, 106, 16, 2, () -> { rightTab = (rightTab + 1) % 4; qPage = 0; host.rebuild(); });
        if (sel.isEmpty()) { Gfx.fit(c, f, "Select a team.", x3 + 10, top + 34, c3 - 20, Theme.MUTED); return; }
        ConfigStore.TeamCfg tc = cfg();
        int bw = c3 - 16, yy = top + 32, hw = (bw - 4) / 2;
        if (rightTab == 1) { drawActions(c, f, x3, top, bw, hw); return; }
        if (rightTab == 2) { drawGlobal(c, f, x3, top, bw); return; }
        if (rightTab == 3) { drawQuick(c, f, x3, top, bw, hw); return; }
        ui.button(c, f, "Play style: " + (tc.playstyle.isEmpty() ? "unchanged" : tc.playstyle), null, x3 + 8, yy, bw, 18, 0, () -> { tc.playstyle = next(STYLES, tc.playstyle); ConfigStore.save(); }); yy += 22;
        ui.button(c, f, "Difficulty: " + (tc.level.isEmpty() ? "unchanged" : tc.level), null, x3 + 8, yy, bw, 18, 0, () -> { tc.level = next(LEVELS, tc.level); ConfigStore.save(); }); yy += 22;
        ui.button(c, f, "Guard leader: " + lbl(tc.protectboss), null, x3 + 8, yy, hw, 18, 0, () -> { tc.protectboss = next(TRI, tc.protectboss); ConfigStore.save(); });
        ui.button(c, f, "Stick to leader: " + lbl(tc.followboss), null, x3 + 12 + hw, yy, hw, 18, 0, () -> { tc.followboss = next(TRI, tc.followboss); ConfigStore.save(); }); yy += 22;
        ui.button(c, f, "Keep formation: " + lbl(tc.maintainformation), null, x3 + 8, yy, hw, 18, 0, () -> { tc.maintainformation = next(TRI, tc.maintainformation); ConfigStore.save(); });
        ui.button(c, f, "Retreat if hurt: " + lbl(tc.retreatwhenlow), null, x3 + 12 + hw, yy, hw, 18, 0, () -> { tc.retreatwhenlow = next(TRI, tc.retreatwhenlow); ConfigStore.save(); }); yy += 22;
        List<String> kits = new ArrayList<>(ConfigStore.data.kits.keySet());
        ui.button(c, f, tc.kit.isEmpty() ? "Pick a kit..." : "Kit: " + tc.kit + " (click to clear)", null, x3 + 8, yy, bw, 18, 0, () -> {
            if (tc.kit.isEmpty()) { EquipmentPage.openPicker(k -> { tc.kit = k; ConfigStore.save(); }, "Teams"); host.openTab("Equipment"); }
            else { tc.kit = ""; ConfigStore.save(); }
        }); yy += 22;
        Gfx.text(c, f, "Make the team follow a player", x3 + 8, y + 171, Theme.MUTED);
        // follow field is at y+160; buttons under it
        int fy = y + 204;
        ui.button(c, f, "Follow", null, x3 + 8, fy, hw, 18, 1, () -> {
            if (follow.isBlank()) { Toasts.push("Type a player name to follow.", Toasts.WARN); return; }
            String p = follow.trim().equalsIgnoreCase("me") ? dev.vexcontrol.compat.dev.vexcontrol.compat.Mc.selfName() : follow.trim();
            cmd("vexbot team " + sel + " follow " + p);
        });
        ui.button(c, f, "Stop follow", null, x3 + 12 + hw, fy, hw, 18, 0, () -> cmd("vexbot team " + sel + " follow stop")); fy += 22;
        ui.button(c, f, "Hide team", null, x3 + 8, fy, hw, 18, 0, () -> cmd("vexbot team " + sel + " hide"));
        ui.button(c, f, "Unhide", null, x3 + 12 + hw, fy, hw, 18, 0, () -> cmd("vexbot team " + sel + " hide stop")); fy += 22;
        ui.button(c, f, "Give random gear", null, x3 + 8, fy, bw, 18, 0, () -> cmd("vexbot team " + sel + " randomgear")); fy += 26;
        ui.button(c, f, "Apply the settings above to the team", Icons.item("redstone"), x3 + 8, fy, bw, 22, 1, () -> apply(tc)); fy += 26;
        // presets
        List<String> pn = new ArrayList<>(ConfigStore.data.teamPresets.keySet());
        int pw = (bw - 4) / 2;
        ui.button(c, f, "Save as preset", null, x3 + 8, fy, pw, 18, 0, () -> {
            String n = sel + " preset " + (ConfigStore.data.teamPresets.size() + 1);
            ConfigStore.data.teamPresets.put(n, copy(tc)); ConfigStore.save(); Toasts.push("Saved \"" + n + "\"", Toasts.OK);
        });
        ui.button(c, f, pn.isEmpty() ? "Load preset" : "Load: " + pn.get(presetIdx % pn.size()), null, x3 + 12 + pw, fy, pw, 18, 0, () -> {
            if (pn.isEmpty()) { Toasts.push("No presets saved yet.", Toasts.INFO); return; }
            String n = pn.get(presetIdx % pn.size()); presetIdx++;
            ConfigStore.data.teamCfg.put(sel, copy(ConfigStore.data.teamPresets.get(n))); ConfigStore.save(); Toasts.push("Loaded \"" + n + "\" into " + sel, Toasts.OK);
        });
    }

    private static final String[][] GLOBAL = {
        {"retreat", "Retreat to heal when low"}, {"usepotions", "Use potions"}, {"revengemode", "Hit back when hit"}, {"autotarget", "Hunt on their own"},
        {"targetplayers", "Target real players"}, {"targetmobs", "Target hostile mobs"}, {"targetbots", "Target other bots"}, {"ignorecreative", "Ignore creative players"},
        {"enderpearl", "Pearl away when low"}, {"pearlchasing", "Pearl toward target"}, {"usebows", "Use bows at range"}, {"usecobwebs", "Place cobwebs"},
        {"equiparmor", "Auto-equip better armour"}, {"pickuploot", "Pick up loot"}, {"wander", "Wander when idle"}, {"strafeincombo", "Strafe while comboing"},
        {"backstab", "Backstab shields"}, {"stunslam", "Axe-stun then slam"}, {"shieldmacedive", "Shield vs mace dives"}, {"elytramace", "Elytra mace combo"},
        {"riptidechase", "Riptide chase"}, {"waterbucketclutch", "Water-bucket clutch"}, {"chorusescape", "Chorus escape"}, {"fireescape", "Fire escape (water)"}};
    private final ListView glob = new ListView(22);
    private void drawGlobal(DrawContext c, TextRenderer f, int x3, int top, int bw) {
        Gfx.fit(c, f, "VexBot has these per bot, not per team: they change ALL bots.", x3 + 8, y + 60, bw, Theme.MUTED);
        glob.render(ui, c, x3 + 6, y + 74, c3 - 12, h - 100 - 0, GLOBAL.length, -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            String[] g = GLOBAL[i];
            Gfx.fit(cc, f, g[1], rx + 6, ry + (rh - 8) / 2, rw - 90, Theme.TEXT);
            ui.button(cc, f, "On", null, rx + rw - 82, ry + 1, 38, rh - 2, 1, () -> cmd("vexbot settings " + g[0] + " true"));
            ui.button(cc, f, "Off", null, rx + rw - 42, ry + 1, 38, rh - 2, 0, () -> cmd("vexbot settings " + g[0] + " false"));
        }, i -> {});
    }

    private void drawActions(DrawContext c, TextRenderer f, int x3, int top, int bw, int hw) {
        String me = dev.vexcontrol.compat.dev.vexcontrol.compat.Mc.selfName();
        List<String> who = new ArrayList<>(); if (!me.isEmpty()) who.add(me); for (String n : dev.vexcontrol.compat.Mc.onlinePlayerNames()) if (!who.contains(n)) who.add(n);
        Gfx.text(c, f, "Leader = the player the team follows and guards", x3 + 8, y + 62, Theme.MUTED);
        ui.button(c, f, "Leader: " + (follow.isBlank() ? "nobody (click)" : follow), Icons.item("player_head"), x3 + 8, y + 74, bw, 18, 0, () -> { if (who.isEmpty()) return; int i = who.indexOf(follow); follow = who.get((i + 1) % who.size()); });
        ui.button(c, f, "Make leader + follow", null, x3 + 8, y + 96, hw, 18, 1, () -> { if (follow.isBlank()) { Toasts.push("Pick a leader first.", Toasts.WARN); return; } cmd("vexbot team " + sel + " follow " + follow.trim() + (formation.isBlank() ? "" : " " + formation.trim())); });
        ui.button(c, f, "Stop following", null, x3 + 12 + hw, y + 96, hw, 18, 0, () -> cmd("vexbot team " + sel + " follow stop"));
        int bx = x3 + c3 - 8 - 62, bwid = 62;
        Gfx.text(c, f, "Formation", x3 + 8, y + 117, Theme.MUTED);
        ui.button(c, f, "Shapes >", null, bx - 30, y + 112, 92, 14, 0, () -> {
            List<String> sh = dev.vexcontrol.vex.Suggest.get("vexbot team " + sel + " settings formation ");
            if (sh.isEmpty()) { Toasts.push("The server listed no shapes. Type one in the box.", Toasts.INFO); return; }
            int i = sh.indexOf(formation.trim()); formation = sh.get((i + 1) % sh.size()); host.rebuild(); });
        ui.button(c, f, "Set", null, bx, y + 128, bwid, 18, 0, () -> { if (!formation.isBlank()) cmd("vexbot team " + sel + " settings formation " + formation.trim()); });
        ui.button(c, f, "Add near", null, bx, y + 152, bwid, 18, 0, () -> { if (radius.trim().matches("\\d{1,3}")) cmd("vexbot team " + sel + " members addnear " + radius.trim()); else Toasts.push("Radius must be a number.", Toasts.WARN); });
        ui.button(c, f, "Ally +", null, bx, y + 176, 30, 18, 0, () -> { if (!allyTeam.isBlank()) cmd("vexbot team " + sel + " alliance add " + allyTeam.trim()); });
        ui.button(c, f, "Ally -", null, bx + 32, y + 176, 30, 18, 0, () -> { if (!allyTeam.isBlank()) cmd("vexbot team " + sel + " alliance remove " + allyTeam.trim()); });
        ui.button(c, f, "Effect", null, bx, y + 200, bwid, 18, 0, () -> { if (!effect.isBlank()) cmd("vexbot team " + sel + " effect " + effect.trim()); });
        ui.button(c, f, "Skin", null, bx, y + 224, 30, 18, 0, () -> { if (!skin.isBlank()) cmd("vexbot team " + sel + " skin " + skin.trim()); });
        ui.button(c, f, "Clear", null, bx + 32, y + 224, 30, 18, 0, () -> cmd("vexbot team " + sel + " skin clear"));
        ui.button(c, f, "Names", null, bx, y + 248, bwid, 18, 0, () -> { if (!namesPool.isBlank()) cmd("vexbot team " + sel + " namepool " + namesPool.trim()); });
        var pl = dev.vexcontrol.compat.dev.vexcontrol.compat.Mc.client().player;
        ui.button(c, f, "Teleport team to me", Icons.item("ender_pearl"), x3 + 8, y + 272, hw, 18, 0, () -> { if (pl != null) cmd("vexbot team " + sel + " tp " + (int) Math.floor(pl.getX()) + " " + (int) Math.floor(pl.getY()) + " " + (int) Math.floor(pl.getZ())); });
        ui.button(c, f, "Walk team to me", Icons.item("compass"), x3 + 12 + hw, y + 272, hw, 18, 0, () -> { if (pl != null) cmd("vexbot team " + sel + " goto " + (int) Math.floor(pl.getX()) + " " + (int) Math.floor(pl.getY()) + " " + (int) Math.floor(pl.getZ())); });
        ui.button(c, f, "Stop walking", null, x3 + 8, y + 294, bw, 18, 0, () -> cmd("vexbot team " + sel + " goto stop"));
        drawMine(c, f, x3, bw, hw);
    }

    private void drawMine(DrawContext c, TextRenderer f, int x3, int bw, int hw) {
        java.util.List<String> us = dev.vexcontrol.vex.CommandTree.usagesContaining("mine");
        Gfx.text(c, f, "Mining (usage read from your server)", x3 + 8, y + 322, Theme.MUTED);
        if (us.isEmpty()) Gfx.fit(c, f, "No mine command visible to you on this server.", x3 + 8, y + 332, bw, Theme.WARN);
        else Gfx.fit(c, f, us.get(0), x3 + 8, y + 332, bw, Theme.ACCENT_HI);
        boolean stop = false;
        for (String u : us) if (java.util.Arrays.asList(u.split(" ")).contains("stop")) stop = true;
        final boolean hasStop = stop;
        ui.button(c, f, "Mine", Icons.item("iron_pickaxe"), x3 + 8, y + 364, hw, 20, 1, () -> {
            if (us.isEmpty()) { Toasts.push("The server does not expose a mine command to you.", Toasts.WARN); return; }
            cmd("vexbot team " + sel + " mine" + (mineOpts.isBlank() ? "" : " " + mineOpts.trim()));
        });
        ui.button(c, f, "Stop mining", null, x3 + 12 + hw, y + 364, hw, 20, 0, () -> {
            if (!hasStop) { Toasts.push("No 'stop' option in the usage. Use Mine options or Command Reference.", Toasts.WARN); return; }
            cmd("vexbot team " + sel + " mine stop");
        });
    }

    private static String lbl(String v) { return v.isEmpty() ? "unchanged" : v; }
    private static ConfigStore.TeamCfg copy(ConfigStore.TeamCfg s) {
        ConfigStore.TeamCfg t = new ConfigStore.TeamCfg();
        t.color = s.color; t.icon = s.icon; t.playstyle = s.playstyle; t.level = s.level; t.protectboss = s.protectboss; t.followboss = s.followboss;
        t.maintainformation = s.maintainformation; t.retreatwhenlow = s.retreatwhenlow; t.formation = s.formation; t.kit = s.kit; return t;
    }

    /** Sends only what is set, spread over ticks so a long list never bursts. */
    private void apply(ConfigStore.TeamCfg t) {
        List<String> out = new ArrayList<>();
        String p = "vexbot team " + sel + " ";
        if (!t.playstyle.isEmpty()) out.add(p + "playstyle " + t.playstyle);
        if (!t.level.isEmpty()) out.add("vexbot teamdifficulty " + sel + " preset " + t.level);
        if (!t.protectboss.isEmpty()) out.add(p + "settings protectboss " + t.protectboss);
        if (!t.followboss.isEmpty()) out.add(p + "settings followboss " + t.followboss);
        if (!t.maintainformation.isEmpty()) out.add(p + "settings maintainformation " + t.maintainformation);
        if (!t.retreatwhenlow.isEmpty()) out.add(p + "settings retreatwhenlow " + t.retreatwhenlow);
        if (!t.kit.isEmpty()) out.add(p + "kit " + t.kit);
        if (out.isEmpty()) { Toasts.push("Nothing set. Choose at least one behaviour value.", Toasts.WARN); return; }
        for (String c : out) { Activity.add("teams", "/" + c); }
        VexLink.queue(out);
        Toasts.push("Applying " + out.size() + " setting(s) to " + sel, Toasts.OK);
        dev.vexcontrol.ui.ControlScreen.afterCommand();
    }

    private void drawQuick(DrawContext c, TextRenderer f, int x3, int top, int bw, int hw) {
        int per = 14, pages = (QUICK.length + per - 1) / per; qPage = Math.max(0, Math.min(pages - 1, qPage));
        Gfx.fit(c, f, "Runs on team " + sel + ". Page " + (qPage + 1) + "/" + pages, x3 + 10, top + 24, bw - 60, Theme.MUTED);
        ui.button(c, f, "<", null, x3 + c3 - 52, top + 22, 20, 14, 0, () -> { qPage = (qPage + pages - 1) % pages; });
        ui.button(c, f, ">", null, x3 + c3 - 28, top + 22, 20, 14, 0, () -> { qPage = (qPage + 1) % pages; });
        var pl = dev.vexcontrol.compat.Mc.client().player;
        for (int i = 0; i < per; i++) {
            int k = qPage * per + i; if (k >= QUICK.length) break;
            String[] q = QUICK[k]; int col = i % 2, row = i / 2;
            ui.button(c, f, q[0], Icons.item(q[1]), x3 + 8 + col * (hw + 4), top + 42 + row * 24, hw, 20, 0, () -> {
                String pos = pl == null ? "~ ~ ~" : (int) Math.floor(pl.getX()) + " " + (int) Math.floor(pl.getY()) + " " + (int) Math.floor(pl.getZ());
                List<String> cmds = new ArrayList<>();
                for (String part : q[2].split(";")) cmds.add(part.replace("{t}", sel).replace("{me}", dev.vexcontrol.compat.Mc.selfName()).replace("{pos}", pos));
                if (cmds.size() == 1) { cmd(cmds.get(0)); } else { VexLink.queue(cmds); Toasts.push(q[0] + " on " + sel, Toasts.OK); }
            });
        }
    }

    @Override public boolean scrolled(double a) { if (rightTab == 2 && ui.mx > x + c1 + c2 + 12) return glob.wheel(a, GLOBAL.length, h - 100); return teams.wheel(a, teamNames().size(), 100); }
}
