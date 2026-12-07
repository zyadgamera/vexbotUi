package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Heads;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.config.ConfigStore.ExtraMember;
import dev.vexcontrol.config.ConfigStore.SmpProfile;
import dev.vexcontrol.fight.FightRunner;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Smps;
import dev.vexcontrol.vex.Smps.Member;
import dev.vexcontrol.vex.Smps.Smp;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/** SMP Arena: pick an SMP, pick a member, pick where and how hard, start the fight. Plus saved rosters. */
public class SmpPage extends Page {
    private static final String[] STYLES = {"default", "safe", "defensive", "balanced", "aggressive", "adaptive"};
    private static boolean arena = true;
    private static String newName = "", rosterProfile = "", rosterPlayer = "", rosterTeam = "", newProfile = "";
    private final ListView members = new ListView(30), roster = new ListView(22);
    private int c1, c2, c3;

    /** Must match the layout in drawArena(): top + 62 + location rows + difficulty block. */
    private int kitFieldY() {
        int rows = (Smps.LOCATIONS.size() + 2) / 3;
        return y + 26 + 62 + rows * 20 + 6 + 48 + 10;
    }

    private Smp smp() { return Smps.byId(ConfigStore.data.fightSmp); }
    private Member member() {
        List<Member> ms = Smps.members(smp());
        for (Member m : ms) if (m.mc().equals(ConfigStore.data.fightMember)) return m;
        return ms.isEmpty() ? null : ms.get(0);
    }

    @Override protected void init() {
        c1 = Math.max(130, w * 21 / 100); c2 = Math.max(190, w * 37 / 100); c3 = w - c1 - c2 - 12;
        if (arena) {
            field(x + c1 + 6 + 8, y + h - 26, c2 - 16 - 60, 18, "Add member (Minecraft username)", newName, v -> newName = v);
            field(x + c1 + c2 + 12 + 10, kitFieldY(), c3 - 20 - 22, 18, "VexBot kit name (optional)", ConfigStore.data.fightKit, v -> { ConfigStore.data.fightKit = v; });
        } else {
            int dx = x + 200 + 8;
            field(x + 8, y + h - 56, 130, 18, "New profile name", newProfile, v -> newProfile = v);
            field(dx + 10, y + 34, 130, 18, "Player", rosterPlayer, v -> rosterPlayer = v);
            field(dx + 146, y + 34, 110, 18, "Team", rosterTeam, v -> rosterTeam = v);
        }
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "SMP", arena ? "Fight a member of a popular SMP at their skill level" : "Save rosters and team assignments, apply them in one click");
        ui.button(c, f, "Arena", Icons.item("diamond_sword"), x + w - 250, y, 120, 20, arena ? 2 : 0, () -> { arena = true; host.rebuild(); });
        ui.button(c, f, "Rosters", Icons.item("writable_book"), x + w - 126, y, 120, 20, arena ? 0 : 2, () -> { arena = false; host.rebuild(); });
        if (arena) drawArena(c, f); else drawRosters(c, f);
    }

    private void drawArena(DrawContext c, TextRenderer f) {
        int top = y + 26, ph = h - 26, g = 6;
        // ---- column 1: SMPs
        int ay = top;
        for (Smp s : Smps.all()) {
            boolean sel = s.id().equals(ConfigStore.data.fightSmp), hov = ui.over(x, ay, c1, 46);
            Gfx.rrB(c, x, ay, c1, 46, 6, sel ? Theme.ACCENT_DK : hov ? Theme.CARD2 : Theme.CARD, sel ? Theme.ACCENT : Theme.BORDER);
            c.drawItem(Icons.item(s.icon()), x + 8, ay + 6);
            Gfx.textS(c, f, s.name(), x + 30, ay + 6, Theme.TEXT);
            Gfx.fit(c, f, Smps.members(s).size() + " members", x + 30, ay + 18, c1 - 36, Theme.MUTED);
            Gfx.fit(c, f, s.desc(), x + 8, ay + 31, c1 - 14, Theme.MUTED);
            ui.hit(x, ay, c1, 46, () -> { ConfigStore.data.fightSmp = s.id(); ConfigStore.data.fightMember = ""; members.scroll = 0; ConfigStore.save(); });
            ay += 50;
        }
        // ---- column 2: members
        int mx0 = x + c1 + g;
        Gfx.rrB(c, mx0, top, c2, ph, 6, Theme.CARD, Theme.BORDER);
        Smp smp = smp(); List<Member> ms = Smps.members(smp); Member cur = member();
        Gfx.textS(c, f, smp.name() + " members", mx0 + 10, top + 8, Theme.TEXT);
        members.render(ui, c, mx0 + 6, top + 24, c2 - 12, ph - 56, ms.size(), cur == null ? -1 : ms.indexOf(cur), (cc, i, rx, ry, rw, rh, s, hv) -> {
            Member m = ms.get(i); int t = Smps.tier(smp, m);
            Heads.draw(cc, f, m.mc(), rx + 5, ry + 3, 22);
            Gfx.textS(cc, f, m.name(), rx + 34, ry + 4, Theme.TEXT);
            for (int k = 0; k < 5; k++) Gfx.rr(cc, rx + 34 + k * 8, ry + 17, 6, 6, 2, k < t ? Theme.ACCENT_HI : Theme.BORDER);
            Gfx.text(cc, f, Smps.TIER_NAMES[t], rx + 78, ry + 16, Theme.MUTED);
            ui.button(cc, f, "-", null, rx + rw - 40, ry + 6, 16, 16, 0, () -> Smps.setTier(smp, m, t - 1));
            ui.button(cc, f, "+", null, rx + rw - 22, ry + 6, 16, 16, 0, () -> Smps.setTier(smp, m, t + 1));
        }, i -> { ConfigStore.data.fightMember = ms.get(i).mc(); ConfigStore.save(); });
        ui.button(c, f, "Add", Icons.item("player_head"), mx0 + c2 - 54, top + ph - 26, 48, 18, 0, () -> {
            if (!newName.matches("[A-Za-z0-9_]{3,16}")) { Mc.chat("That is not a valid Minecraft username."); return; }
            ExtraMember em = new ExtraMember(); em.name = newName; em.mc = newName; em.tier = 3;
            ConfigStore.data.extraMembers.computeIfAbsent(smp.id(), k -> new ArrayList<>()).add(em); ConfigStore.save(); newName = ""; host.rebuild();
        });
        Gfx.fit(c, f, "Ratings are estimates - use - / + to match how good you think they are.", mx0 + 10, top + ph - 40, c2 - 20, Theme.MUTED);
        // ---- column 3: fight setup
        int fx = mx0 + c2 + g;
        Gfx.rrB(c, fx, top, c3, ph, 6, Theme.CARD, Theme.BORDER);
        if (cur == null) { Gfx.text(c, f, "Pick a member.", fx + 12, top + 12, Theme.MUTED); return; }
        int tier = Smps.tier(smp, cur);
        Heads.draw(c, f, cur.mc(), fx + 10, top + 8, 32);
        Gfx.textS(c, f, cur.name(), fx + 50, top + 10, Theme.TEXT);
        Gfx.fit(c, f, Smps.TIER_NAMES[tier] + " level", fx + 50, top + 22, c3 - 60, Theme.ACCENT_HI);
        if (!cur.note().isEmpty()) Gfx.fit(c, f, cur.note(), fx + 50, top + 33, c3 - 60, Theme.MUTED);
        Gfx.text(c, f, "Location", fx + 10, top + 50, Theme.MUTED);
        int cols = 3, lw = (c3 - 20) / cols, ly = top + 62;
        for (int i = 0; i < Smps.LOCATIONS.size(); i++) {
            Smps.Location l = Smps.LOCATIONS.get(i);
            ui.button(c, f, l.label(), Icons.item(l.icon()), fx + 10 + (i % cols) * lw, ly + (i / cols) * 20, lw - 3, 18, l.id().equals(ConfigStore.data.fightLocation) ? 2 : 0, () -> { ConfigStore.data.fightLocation = l.id(); ConfigStore.save(); });
        }
        int dy = ly + ((Smps.LOCATIONS.size() + cols - 1) / cols) * 20 + 6;
        Gfx.text(c, f, "Difficulty", fx + 10, dy, Theme.MUTED);
        int dw = (c3 - 20) / 4;
        for (int i = 0; i < 4; i++) { String d = Smps.DIFFS[i]; ui.button(c, f, d, null, fx + 10 + i * dw, dy + 11, dw - 3, 18, d.equals(ConfigStore.data.fightDifficulty) ? 2 : 0, () -> { ConfigStore.data.fightDifficulty = d; ConfigStore.save(); }); }
        int rt = Smps.resolveTier(tier, ConfigStore.data.fightDifficulty);
        Gfx.fit(c, f, ConfigStore.data.fightDifficulty + " = bot plays at " + Smps.TIER_NAMES[rt] + " level (VexBot '" + Smps.preset(rt) + "')", fx + 10, dy + 33, c3 - 20, Theme.OK);
        int ky = dy + 48;   // kit field is created at y+28+178 in init(); keep the layout in sync
        Gfx.text(c, f, "Kit (optional)", fx + 10, ky, Theme.MUTED);
        ui.button(c, f, "v", null, fx + c3 - 32, ky + 10, 18, 18, 0, () -> {
            List<String> k = new ArrayList<>(); for (String n : ConfigStore.data.kits.keySet()) k.add(n.replace(' ', '_'));
            if (k.isEmpty()) return; int i = k.indexOf(ConfigStore.data.fightKit); ConfigStore.data.fightKit = k.get((i + 1) % k.size()); ConfigStore.save(); host.rebuild();
        });
        int sy = ky + 34;
        ui.button(c, f, "Play style: " + ConfigStore.data.fightStyle, Icons.item("compass"), fx + 10, sy, c3 - 20, 18, 0, () -> {
            int i = Arrays.asList(STYLES).indexOf(ConfigStore.data.fightStyle); ConfigStore.data.fightStyle = STYLES[(i + 1) % STYLES.length]; ConfigStore.save();
        });
        int bw = (c3 - 26) * 70 / 100;
        ui.button(c, f, "Start Fight", Icons.item("diamond_sword"), fx + 10, sy + 24, bw, 24, 1, () -> {
            FightRunner.start(cur.mc(), Smps.location(ConfigStore.data.fightLocation), Smps.preset(rt), ConfigStore.data.fightKit, ConfigStore.data.fightStyle);
        });
        ui.button(c, f, "Stop", Icons.item("barrier"), fx + 14 + bw, sy + 24, c3 - 24 - bw, 24, 0, FightRunner::stop);
        Gfx.fit(c, f, FightRunner.status, fx + 10, sy + 54, c3 - 20, FightRunner.busy() ? Theme.WARN : Theme.MUTED);
    }

    private void drawRosters(DrawContext c, TextRenderer f) {
        int top = y + 26, ph = h - 26;
        Gfx.rrB(c, x, top, 200, ph, 6, Theme.CARD, Theme.BORDER);
        Gfx.textS(c, f, "Profiles", x + 10, top + 8, Theme.TEXT);
        int py = top + 24;
        for (String n : ConfigStore.data.smp.keySet()) {
            if (py + 22 > top + ph - 70) break;
            boolean sel = n.equals(ConfigStore.data.activeSmp);
            ui.button(c, f, n, Icons.item("book"), x + 8, py, 184, 20, sel ? 2 : 0, () -> { ConfigStore.data.activeSmp = n; ConfigStore.save(); });
            py += 22;
        }
        ui.button(c, f, "Create", Icons.item("writable_book"), x + 144, y + h - 56, 50, 18, 1, () -> {
            if (newProfile.isBlank()) return; SmpProfile p = new SmpProfile(); p.name = newProfile.trim(); ConfigStore.data.smp.put(p.name, p); ConfigStore.data.activeSmp = p.name; ConfigStore.save(); newProfile = ""; host.rebuild();
        });
        ui.button(c, f, "Delete profile", Icons.item("barrier"), x + 8, y + h - 30, 184, 20, 0, () -> { ConfigStore.data.smp.remove(ConfigStore.data.activeSmp); ConfigStore.data.activeSmp = ""; ConfigStore.save(); host.rebuild(); });
        int dx = x + 206, dw = w - 206;
        Gfx.rrB(c, dx, top, dw, ph, 6, Theme.CARD, Theme.BORDER);
        SmpProfile cur = ConfigStore.data.smp.get(ConfigStore.data.activeSmp);
        if (cur == null) { Gfx.fit(c, f, "Create or select a profile.", dx + 12, top + 12, dw - 24, Theme.MUTED); return; }
        Gfx.textS(c, f, cur.name + " roster", dx + 10, top + 8, Theme.TEXT);
        ui.button(c, f, "Add / assign", Icons.item("player_head"), dx + 262, top + 8, 96, 18, 1, () -> {
            if (rosterPlayer.isBlank()) return; if (!cur.roster.contains(rosterPlayer)) cur.roster.add(rosterPlayer);
            if (!rosterTeam.isBlank()) { cur.teamOf.put(rosterPlayer, rosterTeam); ConfigStore.data.knownTeams.add(rosterTeam); }
            ConfigStore.save(); host.rebuild();
        });
        ui.button(c, f, "Import online", Icons.item("compass"), dx + 362, top + 8, 100, 18, 0, () -> { for (String s : Mc.onlinePlayerNames()) if (!cur.roster.contains(s)) cur.roster.add(s); ConfigStore.save(); });
        ui.button(c, f, "Apply profile", Icons.item("lime_dye"), dx + 10, top + ph - 28, 130, 20, 1, () -> {
            List<String> cmds = new ArrayList<>(); for (String t : new LinkedHashSet<>(cur.teamOf.values())) cmds.add("vexbot team create " + t);
            cur.teamOf.forEach((pl, t) -> cmds.add("vexbot team " + t + " members add " + pl)); VexLink.queue(cmds);
        });
        roster.render(ui, c, dx + 8, top + 56, dw - 16, ph - 90, cur.roster.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            String p = cur.roster.get(i);
            Heads.draw(cc, f, p, rx + 4, ry + 2, 16);
            Gfx.textS(cc, f, p, rx + 26, ry + 6, Theme.TEXT);
            Gfx.fit(cc, f, cur.teamOf.getOrDefault(p, "(no team)"), rx + 160, ry + 6, rw - 230, Theme.MUTED);
            ui.button(cc, f, "x", null, rx + rw - 22, ry + 2, 18, rh - 4, 0, () -> { cur.roster.remove(p); cur.teamOf.remove(p); ConfigStore.save(); });
        }, i -> {});
    }

    @Override public boolean scrolled(double a) {
        if (arena) return members.wheel(a, Smps.members(smp()).size(), h - 26 - 56);
        return roster.wheel(a, 99, h - 26 - 90);
    }
}
