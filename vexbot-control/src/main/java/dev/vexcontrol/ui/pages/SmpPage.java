package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Heads;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.fight.FightRunner;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Smps;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;

import java.util.*;

/**
 * SMP profiles: searchable roster with add / edit / remove, skill ratings, verification badges,
 * a quick fight setup, researched mechanics, and the kits each SMP is known for.
 */
public class SmpPage extends Page {
    private static String selSmp = "";
    private static String selKey = "";
    private static String tab = "fight";           // fight | info | kits
    private static String query = "";
    private static String inName = "", inMc = "", editing = null;
    private static int infoScroll = 0;
    private final ListView smpLv = new ListView(40), rosterLv = new ListView(32), onlineLv = new ListView(24);
    private int onlineH;
    private List<Smps.Member> rows = List.of();
    private Smps.Smp smp;
    private int c1, c2, c3, bodyY, bodyH, rosterH;
    private TextFieldWidget fName, fMc;
    private final Map<String, List<String>> wrapCache = new HashMap<>();

    @Override
    public int minHeight() { return 400; }
    @Override
    protected void init() {
        if (Smps.all().isEmpty()) return;
        dev.vexcontrol.vex.UserVerify.verifyAll();
        if (selSmp.isEmpty()) selSmp = ConfigStore.data.fightSmp.isEmpty() ? Smps.all().get(0).id() : ConfigStore.data.fightSmp;
        smp = Smps.byId(selSmp);
        selSmp = smp.id();
        c1 = Math.max(128, Math.min(168, w * 20 / 100));
        c2 = Math.max(250, w * 37 / 100);
        c3 = w - c1 - c2 - 16;
        bodyY = y + 30; bodyH = h - 30;
        rosterH = bodyH - 118;
        onlineH = smp.id().equals("my") ? Math.max(70, rosterH * 45 / 100) : 0;
        String q = query.toLowerCase(Locale.ROOT);
        List<Smps.Member> all = Smps.members(smp);
        rows = new ArrayList<>();
        for (Smps.Member m : all)
            if (q.isEmpty() || m.name().toLowerCase(Locale.ROOT).contains(q) || m.mc().toLowerCase(Locale.ROOT).contains(q)) rows.add(m);
        if (selKey.isEmpty() || all.stream().noneMatch(m -> m.key().equals(selKey))) selKey = all.isEmpty() ? "" : all.get(0).key();
        int x2 = x + c1 + 8;
        field(x2 + 80, y + 4, c2 - 80, 20, "Search roster...", query, v -> { query = v; rosterLv.scroll = 0; host.rebuild(); });
        int ay = bodyY + rosterH + 22;
        int half = (c2 - 8) / 2;
        fName = field(x2, ay + 14, half, 18, "Display name", inName, v -> inName = v);
        fMc = field(x2 + half + 8, ay + 14, c2 - half - 8, 18, "Minecraft username", inMc, v -> inMc = v);
    }

    private Smps.Member selected() { for (Smps.Member m : Smps.members(smp)) if (m.key().equals(selKey)) return m; return null; }

    private static int[] badge(String status) {
        return switch (status) {
            case "sourced", "verified" -> new int[]{Theme.OK};
            case "missing" -> new int[]{Theme.BAD};
            case "listed" -> new int[]{Theme.WARN};
            case "user", "manual" -> new int[]{Theme.INFO};
            default -> new int[]{0xFFFF9A5C};
        };
    }
    private static String badgeText(String s) { return switch (s) { case "sourced" -> "Sourced"; case "verified" -> "Verified account"; case "missing" -> "No such account"; case "listed" -> "Unconfirmed"; case "user" -> "Yours"; case "manual" -> "Verified by you"; default -> "Unconfirmed"; }; }

    @Override
    protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        Gfx.rr(c, x, y, 3, 22, 1, Theme.ACCENT);
        Gfx.textS(c, f, "SMP", x + 9, y + 2, Theme.TEXT);
        Gfx.fit(c, f, dev.vexcontrol.vex.UserVerify.running() ? "Checking names " + dev.vexcontrol.vex.UserVerify.done() + "/" + dev.vexcontrol.vex.UserVerify.total() : dev.vexcontrol.vex.UserVerify.failed() ? "Name check offline" : "Rosters", x + 9, y + 13, c1 - 14, Theme.MUTED);
        if (smp == null) { Gfx.text(c, f, "SMP data failed to load.", x, y + 40, Theme.BAD); return; }
        drawSmpList(c, f);
        drawRoster(c, f);
        drawRight(c, f);
    }

    // ------------------------------------------------------------------ column 1
    private void drawSmpList(DrawContext c, TextRenderer f) {
        List<Smps.Smp> all = Smps.all();
        int btnY = bodyY + bodyH - 22, hw = (c1 - 4) / 2;
        boolean custom = smp.id().startsWith("c:");
        ui.button(c, f, "+ New SMP", null, x, btnY, custom ? hw : c1, 20, 0, () -> {
            if (inName.isBlank()) { Toasts.push("Type a name in the Display name field first.", Toasts.WARN); return; }
            Smps.Smp ns = Smps.createCustom(inName); selSmp = ns.id(); inName = ""; inMc = ""; host.rebuild();
            Toasts.push("Created " + ns.name(), Toasts.OK);
        });
        if (custom) ui.button(c, f, "Delete", null, x + hw + 4, btnY, hw, 20, 0, () -> { Smps.deleteCustom(smp); selSmp = Smps.all().get(0).id(); host.rebuild(); });
        smpLv.render(ui, c, x, bodyY, c1, bodyH - 26, all.size(), all.indexOf(smp), (cc, i, rx, ry, rw, rh, sel, hov) -> {
            Smps.Smp s = all.get(i);
            cc.drawItem(Icons.item(s.icon()), rx + 6, ry + (rh - 16) / 2);
            Gfx.fit(cc, f, s.name(), rx + 28, ry + 7, rw - 32, Theme.TEXT);
            String sub = Smps.members(s).size() + " members";
            Gfx.fit(cc, f, sub, rx + 28, ry + 19, rw - 32, Theme.MUTED);
        }, i -> {
            selSmp = all.get(i).id(); ConfigStore.data.fightSmp = selSmp; ConfigStore.save();
            selKey = ""; query = ""; editing = null; inName = ""; inMc = ""; infoScroll = 0; rosterLv.scroll = 0;
            host.rebuild();
        });
    }

    // ------------------------------------------------------------------ column 2
    private void drawRoster(DrawContext c, TextRenderer f) {
        int x2 = x + c1 + 8;
        Gfx.textS(c, f, smp.name(), x2, y + 9, Theme.TEXT);
        if (onlineH > 0) drawOnline(c, f, x2);
        rosterLv.render(ui, c, x2, bodyY + onlineH, c2, rosterH - onlineH, rows.size(), -1, (cc, i, rx, ry, rw, rh, sel, hov) -> drawMemberRow(cc, f, rows.get(i), rx, ry, rw, rh), i -> {
            selKey = rows.get(i).key(); host.rebuild();
        });
        if (rows.isEmpty()) Gfx.fit(c, f, Smps.members(smp).isEmpty() && query.isEmpty() ? (Smps.hiddenCount(smp) > 0 ? "No source states these players' in-game names. Add verified names below, or show the unverified list." : "No members yet. Add members below.") : "No matches.", x2 + 8, bodyY + onlineH + 10, c2 - 16, Theme.MUTED);
        int hid = Smps.hiddenCount(smp);
        boolean su = !ConfigStore.data.hideUnverified;
        int ty = bodyY + rosterH + 3;
        Gfx.rrB(c, x2, ty, 14, 14, 4, su ? Theme.ACCENT : Theme.INPUT, Theme.BORDER);
        if (su) Gfx.center(c, f, "x", x2 + 7, ty + 3, 0xFFFFFFFF, false);
        Gfx.fit(c, f, su ? "Showing unconfirmed names too (tap to hide them)" : hid > 0 ? hid + " unconfirmed names hidden (tap to show)" : "All listed names are confirmed accounts", x2 + 20, ty + 3, c2 - 24, su ? Theme.MUTED : Theme.WARN);
        ui.hit(x2, ty - 1, c2, 16, () -> { ConfigStore.data.hideUnverified = !ConfigStore.data.hideUnverified; ConfigStore.save(); rosterLv.scroll = 0; host.rebuild(); });
        // highlight selected row
        for (int i = rosterLv.scroll; i < Math.min(rows.size(), rosterLv.scroll + rosterLv.visible(rosterH - onlineH)); i++)
            if (rows.get(i).key().equals(selKey)) {
                int ry = bodyY + onlineH + (i - rosterLv.scroll) * rosterLv.rowH;
                Gfx.outline(c, x2, ry, c2 - 10, rosterLv.rowH - 2, Theme.ACCENT);
            }
        // add / edit form
        int ay = bodyY + rosterH + 22;
        Gfx.textS(c, f, editing != null ? "Edit member" : "Add member", x2, ay + 2, Theme.TEXT);
        int by = ay + 36, bw = (c2 - 12) / 3;
        if (editing != null) {
            ui.button(c, f, "Save", null, x2, by, bw, 20, 1, this::saveEdit);
            ui.button(c, f, "Cancel", null, x2 + bw + 6, by, bw, 20, 0, () -> { editing = null; inName = ""; inMc = ""; host.rebuild(); });
        } else {
            int q = (c2 - 18) / 4;
            ui.button(c, f, "Add", null, x2, by, q, 20, 1, this::addMember);
            ui.button(c, f, "Restore", null, x2 + q + 6, by, q, 20, 0, () -> { Smps.restoreDefaults(smp); host.rebuild(); Toasts.push("Removed entries restored. Your edits were kept.", Toasts.INFO); });
            ui.button(c, f, "Export", null, x2 + 2 * (q + 6), by, q, 20, 0, () -> { dev.vexcontrol.compat.Mc.copy(Smps.exportJson(smp)); Toasts.push("Copied your changes for " + smp.name(), Toasts.OK); });
            ui.button(c, f, "Import", null, x2 + 3 * (q + 6), by, q, 20, 0, () -> {
                int n = Smps.importJson(smp, dev.vexcontrol.compat.Mc.client().keyboard.getClipboard());
                Toasts.push(n < 0 ? "Clipboard does not hold exported SMP data." : "Imported " + n + " member(s).", n < 0 ? Toasts.BAD : Toasts.OK);
                host.rebuild();
            });
        }
    }

    /** My SMP: the players who are on the server you are connected to right now. */
    private void drawOnline(DrawContext c, TextRenderer f, int x2) {
        List<String> names = dev.vexcontrol.compat.Mc.onlinePlayerNames();
        Gfx.fit(c, f, "Online now (" + names.size() + ")" + (names.isEmpty() ? " - join a server to see players" : ""), x2, bodyY + 2, c2, Theme.TEXT);
        List<Smps.Member> mine = Smps.members(smp);
        onlineLv.render(ui, c, x2, bodyY + 14, c2, onlineH - 18, names.size(), -1, (cc, i, rx, ry, rw, rh, sel, hov) -> {
            String n = names.get(i);
            Heads.draw(cc, f, n, rx + 4, ry + 3, 16);
            Gfx.fit(cc, f, n, rx + 26, ry + 7, rw - 90, Theme.TEXT);
            boolean in = mine.stream().anyMatch(m -> m.mc().equalsIgnoreCase(n));
            if (in) Gfx.fit(cc, f, "In My SMP", rx + rw - 62, ry + 7, 58, Theme.MUTED);
            else ui.button(cc, f, "+ Add", null, rx + rw - 48, ry + 2, 44, 18, 0, () -> { Smps.add(smp, n, n); host.rebuild(); Toasts.push("Added " + n + " to My SMP", Toasts.OK); });
        }, i -> {});
    }

    private void drawMemberRow(DrawContext c, TextRenderer f, Smps.Member m, int rx, int ry, int rw, int rh) {
        Heads.draw(c, f, m.mc(), rx + 5, ry + 5, 20);
        if (m.disabled()) Gfx.rr(c, rx + 2, ry + 2, rw - 4, rh - 4, 4, 0x88000000);
        String nm = m.name().equals(m.mc()) ? m.name() : m.name() + "  (" + m.mc() + ")";
        Gfx.fit(c, f, nm, rx + 31, ry + 5, rw - 31 - 58, Theme.TEXT);
        for (int i = 0; i < 5; i++) Gfx.rr(c, rx + rw - 48 + i * 8, ry + 19, 6, 6, 2, i < m.tier() ? Theme.ACCENT_HI : Theme.CARD2);
        int col = badge(m.status())[0];
        Gfx.dot(c, rx + 33, ry + 20, 5, col);
        Gfx.fit(c, f, badgeText(m.status()), rx + 41, ry + 17, Math.max(30, rw - 41 - 54), col);
        int bx = rx + rw - 18;
        small(c, f, "x", bx, ry + 5, 14, () -> { Smps.remove(smp, m); host.rebuild(); }, Theme.BAD);
        small(c, f, "e", bx - 17, ry + 5, 14, () -> { editing = m.key(); selKey = m.key(); inName = m.name(); inMc = m.mc(); host.rebuild(); }, Theme.TEXT);
        small(c, f, "+", bx - 34, ry + 5, 14, () -> { Smps.setTier(smp, m, m.tier() + 1); host.rebuild(); }, Theme.TEXT);
        small(c, f, "-", bx - 51, ry + 5, 14, () -> { Smps.setTier(smp, m, m.tier() - 1); host.rebuild(); }, Theme.TEXT);
    }

    private void small(DrawContext c, TextRenderer f, String label, int bx, int by, int s, Runnable r, int col) {
        boolean on = ui.over(bx, by, s, s + 2);
        Gfx.rrB(c, bx, by, s, s + 2, 4, on ? 0xFF3A3A3A : Theme.CARD2, Theme.BORDER);
        Gfx.center(c, f, label, bx + s / 2, by + 5, col, false);
        ui.hit(bx, by, s, s + 2, r);
    }

    private void addMember() {
        String name = inName.trim(), mc = inMc.trim().isEmpty() ? name : inMc.trim();
        if (name.isEmpty()) { Toasts.push("Enter a display name.", Toasts.WARN); return; }
        if (!Smps.validName(mc)) { Toasts.push("Usernames are 3-16 letters, digits or _ . Fix the username.", Toasts.WARN); return; }
        Smps.add(smp, name, mc);
        inName = ""; inMc = ""; host.rebuild();
        Toasts.push("Added " + name, Toasts.OK);
    }

    private void saveEdit() {
        Smps.Member m = selected();
        if (m == null) { editing = null; host.rebuild(); return; }
        String name = inName.trim().isEmpty() ? m.name() : inName.trim(), mc = inMc.trim().isEmpty() ? m.mc() : inMc.trim();
        if (!Smps.validName(mc)) { Toasts.push("Usernames are 3-16 letters, digits or _ .", Toasts.WARN); return; }
        Smps.edit(smp, m, name, mc, m.note());
        editing = null; inName = ""; inMc = ""; host.rebuild();
        Toasts.push("Saved " + name, Toasts.OK);
    }

    // ------------------------------------------------------------------ column 3
    private void drawRight(DrawContext c, TextRenderer f) {
        int x3 = x + c1 + c2 + 16;
        int tw = (c3 - 8) / 3;
        String[] ids = {"fight", "info", "kits"}, labels = {"Fight", "Info", "Kits"};
        for (int i = 0; i < 3; i++) {
            int idx = i;
            ui.button(c, f, labels[i], null, x3 + i * (tw + 4), y + 2, tw, 22, tab.equals(ids[i]) ? 2 : 0, () -> { tab = ids[idx]; infoScroll = 0; host.rebuild(); });
        }
        Gfx.rrB(c, x3, bodyY, c3, bodyH, 6, Theme.PANEL, Theme.BORDER);
        switch (tab) {
            case "info" -> drawInfo(c, f, x3 + 10, bodyY + 8, c3 - 20, bodyH - 16);
            case "kits" -> drawKits(c, f, x3 + 10, bodyY + 8, c3 - 20);
            default -> drawFight(c, f, x3 + 10, bodyY + 8, c3 - 20);
        }
    }

    private void drawFight(DrawContext c, TextRenderer f, int fx, int fy, int fw) {
        Smps.Member m = selected();
        if (m == null) { Gfx.text(c, f, "Select a member to fight.", fx, fy, Theme.MUTED); return; }
        Heads.draw(c, f, m.mc(), fx, fy, 32);
        Gfx.textS(c, f, m.name(), fx + 40, fy + 2, Theme.TEXT);
        Gfx.fit(c, f, "Skill: " + Smps.TIER_NAMES[m.tier()] + " (" + m.tier() + "/5)", fx + 40, fy + 14, fw - 40, Theme.MUTED);
        int col = badge(m.status())[0];
        Gfx.dot(c, fx + 40, fy + 27, 5, col);
        Gfx.fit(c, f, "Username: " + m.mc() + " - " + badgeText(m.status()), fx + 48, fy + 25, fw - 48, col);
        int y2 = fy + 44;
        if (!m.hasUsername()) { Gfx.fit(c, f, "Set a valid username (Edit) before fighting.", fx, y2, fw, Theme.BAD); y2 += 12; }
        else if (!m.status().equals("sourced") && !m.status().equals("user") && !m.status().equals("manual")) { for (String ln : Gfx.wrap(f, "Username unconfirmed: the bot may get a wrong skin.", fw)) { Gfx.text(c, f, ln, fx, y2, Theme.WARN); y2 += 10; } y2 += 2; }
        if (m.disabled()) { Gfx.text(c, f, "Disabled: this member will not be fought.", fx, y2, Theme.WARN); y2 += 12; }
        int hb = (fw - 4) / 2;
        if (m.builtin()) ui.button(c, f, m.status().equals("manual") ? "Unmark verified" : "Mark verified", null, fx, y2, hb, 18, 0, () -> { Smps.setVerified(smp, m, !m.status().equals("manual")); host.rebuild(); });
        ui.button(c, f, m.disabled() ? "Enable" : "Disable", null, fx + hb + 4, y2, m.builtin() ? hb : fw, 18, 0, () -> { Smps.setDisabled(smp, m, !m.disabled()); host.rebuild(); });
        y2 += 26;
        Gfx.text(c, f, "Difficulty", fx, y2, Theme.MUTED);
        int bw = (fw - 3 * 4) / 4;
        for (int i = 0; i < Smps.DIFFS.length; i++) {
            String d = Smps.DIFFS[i];
            ui.button(c, f, d, null, fx + i * (bw + 4), y2 + 11, bw, 20, ConfigStore.data.fightDifficulty.equals(d) ? 2 : 0, () -> { ConfigStore.data.fightDifficulty = d; ConfigStore.save(); });
        }
        int tier = Smps.resolveTier(m.tier(), ConfigStore.data.fightDifficulty);
        Gfx.fit(c, f, "Bot skill: " + Smps.TIER_NAMES[tier] + "  (preset " + Smps.preset(tier) + ")", fx, y2 + 35, fw, Theme.TEXT);
        y2 += 52;
        Gfx.text(c, f, "Kit (VexBot kit name, optional)", fx, y2, Theme.MUTED);
        List<String> kits = new ArrayList<>(ConfigStore.data.kits.keySet());
        String kit = ConfigStore.data.fightKit;
        ui.button(c, f, kit.isBlank() ? "Pick a server kit..." : kit, Icons.item("chest"), fx, y2 + 11, fw - 54 - 62, 20, 0, () -> {
            EquipmentPage.openPicker(k -> { ConfigStore.data.fightKit = k; ConfigStore.save(); }, "SMP");
            host.openTab("Equipment");
        });
        ui.button(c, f, "Build", Icons.item("anvil"), fx + fw - 54 - 58, y2 + 11, 58, 20, 0, () -> host.openTab("Equipment"));
        ui.button(c, f, "Clear", null, fx + fw - 50, y2 + 11, 50, 20, 0, () -> { ConfigStore.data.fightKit = ""; ConfigStore.save(); });
        y2 += 38;
        Gfx.text(c, f, "Arena", fx, y2, Theme.MUTED);
        Gfx.fit(c, f, ArenaPage.arenaSummary(), fx, y2 + 11, fw - 74, Theme.TEXT);
        ui.button(c, f, "Change", null, fx + fw - 70, y2 + 6, 70, 20, 0, () -> host.openTab("Arena"));
        y2 += 32;
        boolean busy = FightRunner.busy();
        ui.button(c, f, busy ? "Setting up..." : "Fight " + m.name(), null, fx, y2, fw - 74, 24, 1, () -> {
            if (busy) return;
            if (m.disabled()) { Toasts.push(m.name() + " is disabled. Enable them first.", Toasts.WARN); return; }
            if (!m.hasUsername()) { Toasts.push("Set a valid username first (Edit).", Toasts.WARN); return; }
            FightRunner.start(ArenaPage.planFor(List.of(m), "1v1 Duel", true));
        });
        ui.button(c, f, "Stop", null, fx + fw - 70, y2, 70, 24, 0, FightRunner::stop);
        Gfx.fit(c, f, FightRunner.status, fx, y2 + 30, fw, Theme.MUTED);
    }

    private List<String> lines(String text, int width) {
        String k = width + "|" + text;
        return wrapCache.computeIfAbsent(k, kk -> Gfx.wrap(host.font(), text, width));
    }

    private void drawInfo(DrawContext c, TextRenderer f, int ix, int iy, int iw, int ih) {
        List<String[]> out = new ArrayList<>();   // {text, colorName}
        for (String l : lines(smp.desc(), iw)) out.add(new String[]{l, "t"});
        out.add(new String[]{"", "t"});
        out.add(new String[]{"With VexBot bots:", "h"});
        for (String l : lines(smp.botSupport(), iw)) out.add(new String[]{l, "m"});
        out.add(new String[]{"", "t"});
        out.add(new String[]{"Mechanics (sources opened during research):", "h"});
        if (smp.mechanics().isEmpty()) out.add(new String[]{"None recorded.", "m"});
        for (Smps.Mechanic m : smp.mechanics()) {
            List<String> ls = lines((m.verified() ? "[OK] " : "[?] ") + m.text(), iw);
            for (int i = 0; i < ls.size(); i++) out.add(new String[]{ls.get(i), m.verified() ? "t" : "w"});
            out.add(new String[]{"", "t"});
        }
        out.add(new String[]{"Sources:", "h"});
        for (String s : smp.sources()) out.add(new String[]{f.trimToWidth(s, iw), "m"});
        out.add(new String[]{"", "t"});
        out.add(new String[]{"[OK] = a source states it   [?] = unverified", "m"});
        int vis = ih / 11;
        infoScroll = Math.max(0, Math.min(infoScroll, Math.max(0, out.size() - vis)));
        for (int i = 0; i < vis && i + infoScroll < out.size(); i++) {
            String[] l = out.get(i + infoScroll);
            int col = switch (l[1]) { case "h" -> Theme.ACCENT_HI; case "m" -> Theme.MUTED; case "w" -> Theme.WARN; default -> Theme.TEXT; };
            c.drawText(f, l[0], ix, iy + i * 11, col, false);
        }
        if (out.size() > vis) Gfx.fit(c, f, "scroll for more", ix + iw - 70, iy + ih - 10, 70, Theme.MUTED);
    }

    private void drawKits(DrawContext c, TextRenderer f, int kx, int ky, int kw) {
        Gfx.text(c, f, "Kits known for " + smp.name(), kx, ky, Theme.TEXT);
        if (smp.kits().isEmpty()) {
            int yy = ky + 16;
            for (String l : lines("No verified kit for this SMP. Nothing is invented here: build your own in the Equipment page and pick it as the fight kit.", kw)) { Gfx.text(c, f, l, kx, yy, Theme.MUTED); yy += 11; }
            return;
        }
        int yy = ky + 16;
        for (Smps.KitRef k : smp.kits()) {
            Gfx.rrB(c, kx, yy, kw, 40, 5, Theme.CARD, Theme.BORDER);
            Gfx.textS(c, f, k.name(), kx + 8, yy + 5, Theme.TEXT);
            Gfx.fit(c, f, k.note(), kx + 8, yy + 17, kw - 100, k.verified() ? Theme.MUTED : Theme.WARN);
            String draftName = smp.name().replace(" SMP", "").replace(" ", "") + "_" + k.name().replace(" ", "");
            ui.button(c, f, "Draft", null, kx + kw - 86, yy + 5, 38, 18, 0, () -> { KitPage.startDraft(draftName); ConfigStore.data.fightKit = draftName; ConfigStore.save(); host.openTab("Equipment"); Toasts.push("Draft '" + draftName + "' started. Fill it in and save it.", Toasts.INFO); });
            ui.button(c, f, "Use", null, kx + kw - 44, yy + 5, 38, 18, 0, () -> { ConfigStore.data.fightKit = draftName; ConfigStore.save(); Toasts.push("Fight kit set to " + draftName + (ConfigStore.data.kits.containsKey(draftName) ? "" : " (not saved yet)"), Toasts.INFO); });
            yy += 46;
        }
        for (String l : lines("Kit names come from the wiki. Contents were not retrievable, so drafts start empty.", kw)) { Gfx.text(c, f, l, kx, yy + 2, Theme.MUTED); yy += 11; }
    }

    @Override
    public boolean scrolled(double amount) {
        if (ui.mx > x + c1 + c2 + 16) { infoScroll = Math.max(0, infoScroll - (int) Math.signum(amount) * 3); return true; }
        if (ui.mx < x + c1 + 8) return smpLv.wheel(amount, Smps.all().size(), bodyH);
        return rosterLv.wheel(amount, rows.size(), rosterH);
    }
}
