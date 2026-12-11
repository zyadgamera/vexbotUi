package dev.vexcontrol.ui.pages;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.*;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Settings for this window, grouped like a normal settings screen: category list on the left, options on the right. */
public class AppSettingsPage extends Page {
    private static final String[] CATS = {"General", "Appearance", "Controls", "Bots", "Teams", "Arena", "Performance", "Advanced", "Layout"};
    private static final String[] CAT_ICON = {"repeater", "leather_chestplate", "lever", "armor_stand", "white_banner", "iron_sword", "clock", "command_block", "item_frame"};
    private static int cat = 1;
    private static final int[] ACCENTS = {0x6E6E6E, 0xE6E6E6, 0x4D8AFF, 0x35C46B, 0xFF9A3D, 0xFF4D6A, 0xF0C040, 0x2EC4C4, 0x8A4DFF};
    private static final float[] SPEEDS = {0.5f, 1f, 1.5f, 2f};
    private static final int[] SIDEBAR = {0, 38, 90, 120, 150, 180, 200};
    private static final int[] REFRESH = {4, 8, 15, 30};
    private static final String[] HOME_PANELS = {"Overview", "Quick Actions", "Active Teams", "Bot List", "Keybinds", "Settings", "Activity"};
    private int navW;

    @Override public int minHeight() { return cat == 1 ? 400 : cat == 8 ? 390 : 300; }

    @Override protected void init() {
        navW = Math.max(96, Math.min(132, w * 18 / 100));
        if (cat == 1) {
            int cx = x + navW + 8, cw = (w - navW - 8 - 8) / 2;
            String hex = String.format("#%06X", ConfigStore.data.accent & 0xFFFFFF);
            field(cx + 10 + 8 * 24 + 6, y + 56, cw - 20 - 8 * 24 - 6 > 70 ? cw - 20 - 8 * 24 - 6 : 70, 18, "#RRGGBB", hex, v -> {
                String t = v.startsWith("#") ? v.substring(1) : v;
                if (t.matches("[0-9A-Fa-f]{6}")) { int rgb = Integer.parseInt(t, 16); ConfigStore.data.accent = rgb; Theme.setAccent(rgb); ConfigStore.save(); }
            });
        }
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        ConfigStore.Data d = ConfigStore.data;
        // ---- category list
        Gfx.rrB(c, x, y, navW, h, 6, Theme.PANEL, Theme.BORDER);
        int rowH = Math.min(26, (h - 8) / CATS.length);
        for (int i = 0; i < CATS.length; i++) {
            int ry = y + 4 + i * rowH, idx = i;
            boolean sel = cat == i;
            if (sel) Gfx.rr(c, x + 4, ry, navW - 8, rowH - 2, 5, Theme.ACCENT);
            else if (ui.over(x + 4, ry, navW - 8, rowH - 2)) Gfx.rr(c, x + 4, ry, navW - 8, rowH - 2, 5, Theme.CARD2);
            c.drawItem(Icons.item(CAT_ICON[i]), x + 8, ry + (rowH - 2 - 16) / 2);
            Gfx.fit(c, f, CATS[i], x + 28, ry + (rowH - 10) / 2, navW - 32, sel ? 0xFFFFFFFF : Theme.TEXT);
            ui.hit(x + 4, ry, navW - 8, rowH - 2, () -> { cat = idx; host.rebuild(); });
        }
        int cx = x + navW + 8, cw = (w - navW - 8 - 8) / 2, rx = cx + cw + 8;
        switch (cat) {
            case 0 -> general(c, f, d, cx, cw, rx);
            case 1 -> appearance(c, f, d, cx, cw, rx);
            case 2 -> controls(c, f, d, cx, cw, rx);
            case 3 -> bots(c, f, d, cx, cw, rx);
            case 4 -> teams(c, f, d, cx, cw, rx);
            case 5 -> arena(c, f, d, cx, cw, rx);
            case 6 -> performance(c, f, d, cx, cw, rx);
            case 8 -> layout(c, f, d, cx, cw, rx);
            default -> advanced(c, f, d, cx, cw, rx);
        }
    }

    // ------------------------------------------------------------------ categories
    private void general(DrawContext c, TextRenderer f, ConfigStore.Data d, int cx, int cw, int rx) {
        int y0 = y;
        card(c, f, cx, y0, cw, "Window", 100);
        Gfx.fit(c, f, "Position and size are remembered. Drag the title bar to move,", cx + 10, y0 + 22, cw - 20, Theme.MUTED);
        Gfx.fit(c, f, "drag any edge or corner to resize.", cx + 10, y0 + 33, cw - 20, Theme.MUTED);
        ui.button(c, f, "Reset window size and position", null, cx + 10, y0 + 50, cw - 20, 20, 0, () -> { d.winX = -1; d.winY = -1; d.winW = 0; d.winH = 0; d.winMax = false; ConfigStore.save(); Toasts.push("Window reset. Reopen it to apply.", Toasts.INFO); });
        toggle(c, f, cx + 10, y0 + 78, cw - 20, "Remember last opened tab", d.rememberTab, () -> d.rememberTab = !d.rememberTab);
        card(c, f, rx, y0, cw, "After a command runs", 100);
        String[] ids = {"KEEP", "MINIMIZE", "CLOSE"}, labels = {"Keep open", "Minimize", "Close"};
        int bw = (cw - 20 - 8) / 3;
        for (int i = 0; i < 3; i++) { String id = ids[i]; ui.button(c, f, labels[i], null, rx + 10 + i * (bw + 4), y0 + 24, bw, 22, d.afterCommand.equals(id) ? 2 : 0, () -> { d.afterCommand = id; ConfigStore.save(); }); }
        Gfx.fit(c, f, "Minimizing keeps bots and queued commands running.", rx + 10, y0 + 54, cw - 20, Theme.MUTED);
        Gfx.fit(c, f, "Restore the window with J.", rx + 10, y0 + 65, cw - 20, Theme.MUTED);
    }

    private void appearance(DrawContext c, TextRenderer f, ConfigStore.Data d, int cx, int cw, int rx) {
        int y0 = y;
        // theme
        card(c, f, cx, y0, cw, "Theme", 124);
        Gfx.text(c, f, "Accent colour (optional - grey is the default)", cx + 10, y0 + 22, Theme.MUTED);
        for (int i = 0; i < ACCENTS.length; i++) {
            int rgb = ACCENTS[i], sx = cx + 10 + i * 24;
            boolean sel = (d.accent & 0xFFFFFF) == rgb;
            Gfx.rrB(c, sx, y0 + 33, 20, 18, 4, 0xFF000000 | rgb, sel ? 0xFFFFFFFF : Theme.BORDER);
            ui.hit(sx, y0 + 33, 20, 18, () -> { d.accent = rgb; Theme.setAccent(rgb); ConfigStore.save(); host.rebuild(); });
        }
        Gfx.text(c, f, "Custom hex (type #RRGGBB)", cx + 10, y0 + 78 - 14, Theme.MUTED);
        Gfx.text(c, f, "Surface", cx + 10, y0 + 80, Theme.MUTED);
        int sw = (cw - 20 - 4 * 3) / 5;
        for (int i = 0; i < Theme.SURFACES.length; i++) {
            String n = Theme.SURFACES[i];
            ui.button(c, f, n, null, cx + 10 + i * (sw + 3), y0 + 92, sw, 20, d.surface.equals(n) ? 2 : 0, () -> { d.surface = n; ConfigStore.applyAppearance(); ConfigStore.save(); });
        }
        // transparency
        int t0 = y0 + 132;
        card(c, f, cx, t0, cw, "Transparency", 94);
        slider(c, f, cx + 10, t0 + 22, cw - 20, "Panels", (d.uiOpacity - 0.3f) / 0.7f, v -> { d.uiOpacity = 0.3f + 0.7f * v; ConfigStore.applyAppearance(); }, Math.round(d.uiOpacity * 100) + "%");
        slider(c, f, cx + 10, t0 + 44, cw - 20, "Window", (d.bgOpacity - 0.2f) / 0.8f, v -> { d.bgOpacity = 0.2f + 0.8f * v; ConfigStore.applyAppearance(); }, Math.round(d.bgOpacity * 100) + "%");
        toggle(c, f, cx + 10, t0 + 68, cw - 20, "Transparent mode (45%)", d.uiOpacity < 0.5f, () -> { d.uiOpacity = d.uiOpacity < 0.5f ? 1f : 0.45f; d.bgOpacity = d.uiOpacity < 0.5f ? 0.6f : 1f; ConfigStore.applyAppearance(); });
        // layout
        int l0 = t0 + 102;
        card(c, f, cx, l0, cw, "Layout", 140);
        slider(c, f, cx + 10, l0 + 114, cw - 20, "Spacing", (spacing(d) - 2f) / 14f, v -> { d.panelGap = Math.round(2 + 14 * v); }, spacing(d) + " px");
        toggle(c, f, cx + 10, l0 + 22, cw - 20, "Compact layout", d.compactLayout, () -> { d.compactLayout = !d.compactLayout; host.rebuild(); });
        toggle(c, f, cx + 10, l0 + 42, cw - 20, "Panel borders", d.borders, () -> { d.borders = !d.borders; ConfigStore.applyAppearance(); });
        int si = 0; for (int i = 0; i < SIDEBAR.length; i++) if (SIDEBAR[i] == d.sidebarW) si = i;
        final int sIdx = si;
        Gfx.text(c, f, "Sidebar width", cx + 10, l0 + 66, Theme.TEXT);
        int bxs = cx + 10 + Math.max(110, f.getWidth("Sidebar width") + 10);
        ui.button(c, f, "-", null, bxs, l0 + 61, 20, 18, 0, () -> { d.sidebarW = SIDEBAR[Math.max(0, sIdx - 1)]; ConfigStore.save(); host.rebuild(); });
        Gfx.center(c, f, d.sidebarW == 0 ? "Auto" : "" + d.sidebarW, bxs + 36, l0 + 66, Theme.TEXT, false);
        ui.button(c, f, "+", null, bxs + 52, l0 + 61, 20, 18, 0, () -> { d.sidebarW = SIDEBAR[Math.min(SIDEBAR.length - 1, sIdx + 1)]; ConfigStore.save(); host.rebuild(); });
        stepper(c, f, cx + 10, l0 + 88, "Corner radius", d.cornerRadius, 0, 10, v -> { d.cornerRadius = v; ConfigStore.applyAppearance(); });
        // right: scale + preview
        card(c, f, rx, y0, cw, "Window size", 104);
        slider(c, f, rx + 10, y0 + 24, cw - 20, "Scale", (Math.max(0.5f, Math.min(3f, d.uiScale)) - 0.5f) / 2.5f,
            v -> { d.uiScale = Math.round((0.5f + 2.5f * v) * 20f) / 20f; }, Math.round(d.uiScale * 100) + "%", () -> { ConfigStore.save(); ControlScreen.reflow(); });
        float[] presets = {0.75f, 1f, 1.25f, 1.5f, 2f};
        int pb = (cw - 20 - 4 * 4) / 5;
        for (int i = 0; i < presets.length; i++) { float pv = presets[i]; ui.button(c, f, Math.round(pv * 100) + "%", null, rx + 10 + i * (pb + 4), y0 + 50, pb, 18, Math.abs(d.uiScale - pv) < 0.01f ? 2 : 0, () -> { d.uiScale = pv; ConfigStore.save(); ControlScreen.reflow(); }); }
        ui.button(c, f, "Fit to this screen", null, rx + 10, y0 + 72, cw - 20, 18, 0, () -> {
            var win = Mc.client().getWindow();
            d.uiScale = Math.max(0.5f, Math.min(1f, Math.round(Math.min(win.getScaledWidth() / 760f, win.getScaledHeight() / 460f) * 20f) / 20f));
            ConfigStore.save(); ControlScreen.reflow();
        });
        // live preview
        int p0 = y0 + 112;
        card(c, f, rx, p0, cw, "Live preview", 150);
        int px = rx + 10, pw = cw - 20, py = p0 + 22;
        Gfx.rrB(c, px, py, pw, 28, 6, Theme.PANEL, Theme.BORDER);
        Logo.draw(c, px + 4, py + 2, 24);
        Gfx.textS(c, f, "VexBot Control", px + 34, py + 6, Theme.TEXT);
        Gfx.text(c, f, "Control Center 2.2", px + 34, py + 16, Theme.MUTED);
        py += 34;
        Gfx.rrB(c, px, py, pw, 22, 5, Theme.ACCENT_DK, Theme.ACCENT_HI);
        Gfx.center(c, f, "Primary button", px + pw / 2, py + 7, Theme.TEXT, false);
        py += 26;
        Gfx.rrB(c, px, py, pw, 22, 5, Theme.CARD2, Theme.BORDER);
        Gfx.center(c, f, "Normal button", px + pw / 2, py + 7, Theme.TEXT, false);
        py += 26;
        Gfx.rrB(c, px, py, 14, 14, 4, Theme.ACCENT, Theme.BORDER); Gfx.center(c, f, "x", px + 7, py + 3, 0xFFFFFFFF, false);
        Gfx.text(c, f, "Option enabled", px + 20, py + 3, Theme.TEXT);
        Gfx.text(c, f, "Muted text", px + pw - f.getWidth("Muted text"), py + 3, Theme.MUTED);
    }

    private void layout(DrawContext c, TextRenderer f, ConfigStore.Data d, int cx, int cw, int rx) {
        java.util.List<String> all = ControlScreen.orderedTabs();
        card(c, f, cx, y, cw + 0, "Sidebar tabs", 30 + all.size() * 20 + 8);
        for (int i = 0; i < all.size(); i++) {
            String n = all.get(i); int ry = y + 28 + i * 20, idx = i;
            boolean hid = d.tabHidden.contains(n), fixed = n.equals("Home") || n.equals("Settings");
            c.drawItem(Icons.item(ControlScreen.tabIcon(n)), cx + 8, ry);
            Gfx.fit(c, f, n, cx + 28, ry + 4, cw - 130, hid ? Theme.MUTED : Theme.TEXT);
            ui.button(c, f, "Up", null, cx + cw - 96, ry, 28, 17, 0, () -> { d.tabOrder = new java.util.ArrayList<>(all); if (idx > 0) java.util.Collections.swap(d.tabOrder, idx, idx - 1); ConfigStore.save(); host.rebuild(); });
            ui.button(c, f, "Dn", null, cx + cw - 66, ry, 28, 17, 0, () -> { d.tabOrder = new java.util.ArrayList<>(all); if (idx < all.size() - 1) java.util.Collections.swap(d.tabOrder, idx, idx + 1); ConfigStore.save(); host.rebuild(); });
            if (!fixed) ui.button(c, f, hid ? "Show" : "Hide", null, cx + cw - 36, ry, 32, 17, hid ? 1 : 0, () -> { if (!d.tabHidden.remove(n)) d.tabHidden.add(n); ConfigStore.save(); host.rebuild(); });
        }
        card(c, f, rx, y, cw, "Make it yours", 144);
        Gfx.fit(c, f, "Reorder the sidebar, hide tabs you never use.", rx + 10, y + 24, cw - 20, Theme.MUTED);
        Gfx.fit(c, f, "Home and Settings always stay.", rx + 10, y + 35, cw - 20, Theme.MUTED);
        ui.button(c, f, "Reset sidebar", null, rx + 10, y + 52, cw - 20, 18, 0, () -> { d.tabOrder = new java.util.ArrayList<>(); d.tabHidden = new java.util.ArrayList<>(); ConfigStore.save(); host.rebuild(); });
        ui.button(c, f, "Edit Home buttons", Icons.item("compass"), rx + 10, y + 72, cw - 20, 18, 1, () -> host.openTab("Home"));
        ui.button(c, f, "Mod settings: menu key + servers", Icons.item("comparator"), rx + 10, y + 116, cw - 20, 18, 1, () -> Mc.client().setScreen(new ModSettingsScreen(Mc.client().currentScreen)));
        ui.button(c, f, d.pixelIcons ? "Sidebar icons: pixel art" : "Sidebar icons: Minecraft items", null, rx + 10, y + 94, cw - 20, 18, 0, () -> { d.pixelIcons = !d.pixelIcons; ConfigStore.save(); });
    }

    private void controls(DrawContext c, TextRenderer f, ConfigStore.Data d, int cx, int cw, int rx) {
        int y0 = y;
        card(c, f, cx, y0, cw, "Input", 116);
        toggle(c, f, cx + 10, y0 + 22, cw - 20, "Touch mode (bigger window controls)", d.touchMode, () -> { d.touchMode = !d.touchMode; host.rebuild(); });
        toggle(c, f, cx + 10, y0 + 44, cw - 20, "UI click sounds", d.uiSounds, () -> d.uiSounds = !d.uiSounds);
        toggle(c, f, cx + 10, y0 + 66, cw - 20, "Only open on VexBot servers (needs op)", d.onlyVexbotServers, () -> { d.onlyVexbotServers = !d.onlyVexbotServers; ConfigStore.save(); });
        Gfx.fit(c, f, "Touch mode widens resize edges and scrollbars.", cx + 10, y0 + 92, cw - 20, Theme.MUTED);
        card(c, f, rx, y0, cw, "Keybinds", 96);
        Gfx.fit(c, f, "Key bindings for bots, teams and Quick Actions", rx + 10, y0 + 24, cw - 20, Theme.MUTED);
        Gfx.fit(c, f, "are managed in the Keybinds tab.", rx + 10, y0 + 35, cw - 20, Theme.MUTED);
        ui.button(c, f, "Open Keybinds", Icons.item("lever"), rx + 10, y0 + 56, cw - 20, 22, 0, () -> host.openTab("Keybinds"));
    }

    private void bots(DrawContext c, TextRenderer f, ConfigStore.Data d, int cx, int cw, int rx) {
        int y0 = y;
        card(c, f, cx, y0, cw, "Bot list", 96);
        Gfx.text(c, f, "Refresh every", cx + 10, y0 + 28, Theme.TEXT);
        int bw = (cw - 20 - 90) / 4;
        for (int i = 0; i < REFRESH.length; i++) { int s = REFRESH[i]; ui.button(c, f, s + "s", null, cx + 90 + i * (bw + 2), y0 + 24, bw, 18, d.refreshSecs == s ? 2 : 0, () -> { d.refreshSecs = s; ConfigStore.save(); }); }
        toggle(c, f, cx + 10, y0 + 52, cw - 20, "Show player heads", d.showHeads, () -> d.showHeads = !d.showHeads);
        Gfx.fit(c, f, "Lower refresh means more background commands.", cx + 10, y0 + 76, cw - 20, Theme.MUTED);
        card(c, f, rx, y0, cw, "VexBot settings", 76);
        Gfx.fit(c, f, "Bot behaviour settings live in Settings > VexBot", rx + 10, y0 + 24, cw - 20, Theme.MUTED);
        ui.button(c, f, "Open VexBot settings", Icons.item("repeater"), rx + 10, y0 + 44, cw - 20, 20, 0, () -> { SettingsPage.showVexBot(); host.rebuild(); });
    }

    private void teams(DrawContext c, TextRenderer f, ConfigStore.Data d, int cx, int cw, int rx) {
        int y0 = y;
        card(c, f, cx, y0, cw, "New teams", 96);
        toggle(c, f, cx + 10, y0 + 22, cw - 20, "Start new teams with the default behaviour", d.applyTeamDefault, () -> d.applyTeamDefault = !d.applyTeamDefault);
        Gfx.fit(c, f, "Copied into the team's settings; use Apply on the", cx + 10, y0 + 46, cw - 20, Theme.MUTED);
        Gfx.fit(c, f, "Teams tab to send them. Nothing is sent automatically.", cx + 10, y0 + 57, cw - 20, Theme.MUTED);
        String[] st = {"", "default", "safe", "defensive", "balanced", "aggressive", "adaptive"}, lv = {"", "easy", "medium", "hard", "expert", "perfect"};
        card(c, f, rx, y0, cw, "Default behaviour", 96);
        ui.button(c, f, "Play style: " + (d.teamDefault.playstyle.isEmpty() ? "not set" : d.teamDefault.playstyle), null, rx + 10, y0 + 24, cw - 20, 20, 0, () -> { d.teamDefault.playstyle = st[(java.util.Arrays.asList(st).indexOf(d.teamDefault.playstyle) + 1) % st.length]; ConfigStore.save(); });
        ui.button(c, f, "Difficulty: " + (d.teamDefault.level.isEmpty() ? "not set" : d.teamDefault.level), null, rx + 10, y0 + 48, cw - 20, 20, 0, () -> { d.teamDefault.level = lv[(java.util.Arrays.asList(lv).indexOf(d.teamDefault.level) + 1) % lv.length]; ConfigStore.save(); });
    }

    private void arena(DrawContext c, TextRenderer f, ConfigStore.Data d, int cx, int cw, int rx) {
        int y0 = y;
        card(c, f, cx, y0, cw, "Default arena", 70);
        String[] ak = {"end", "custom", "cave"}, al = {"The End", "Coordinates", "Cave"};
        int bw = (cw - 20 - 8) / 3;
        for (int i = 0; i < 3; i++) { String id = ak[i]; ui.button(c, f, al[i], null, cx + 10 + i * (bw + 4), y0 + 24, bw, 22, d.arenaKind.equals(id) ? 2 : 0, () -> { d.arenaKind = id; ConfigStore.save(); }); }
        Gfx.fit(c, f, "Used when you start a fight from the SMP page.", cx + 10, y0 + 50, cw - 20, Theme.MUTED);
        card(c, f, cx, y0 + 78, cw, "Safety", 70);
        Gfx.fit(c, f, "Ender Dragon guard: always on (cannot be disabled).", cx + 10, y0 + 78 + 24, cw - 20, Theme.OK);
        toggle(c, f, cx + 10, y0 + 78 + 44, cw - 20, "Teleport me with the bots", d.teleportPlayer, () -> d.teleportPlayer = !d.teleportPlayer);
        card(c, f, rx, y0, cw, "Cave scan limits", 76);
        stepper(c, f, rx + 10, y0 + 24, "Radius (chunks)", d.caveRadius, 2, 16, v -> d.caveRadius = v);
        stepper(c, f, rx + 10, y0 + 48, "Budget (ms per tick)", d.caveBudgetMs, 1, 12, v -> d.caveBudgetMs = v);
        card(c, f, rx, y0 + 84, cw, "Location screenshots", 70);
        toggle(c, f, rx + 10, y0 + 84 + 24, cw - 20, "Save a screenshot with each location", !d.shotsOff, () -> { d.shotsOff = !d.shotsOff; d.shotsAutoOff = false; ConfigStore.save(); });
        Gfx.fit(c, f, d.shotsAutoOff ? "Turned off automatically after a failed capture." : "Hides the HUD and hand for a moment.", rx + 10, y0 + 84 + 48, cw - 20, d.shotsAutoOff ? Theme.WARN : Theme.MUTED);
    }

    private void performance(DrawContext c, TextRenderer f, ConfigStore.Data d, int cx, int cw, int rx) {
        int y0 = y;
        card(c, f, cx, y0, cw, "Animation", 90);
        toggle(c, f, cx + 10, y0 + 22, cw - 20, "Animations", d.animations, () -> d.animations = !d.animations);
        Gfx.text(c, f, "Speed", cx + 10, y0 + 50, Theme.MUTED);
        int sw = (cw - 70) / 4;
        for (int i = 0; i < 4; i++) { float s = SPEEDS[i]; ui.button(c, f, s + "x", null, cx + 56 + i * (sw + 2), y0 + 46, sw, 18, Math.abs(d.animSpeed - s) < 0.01f ? 2 : 0, () -> { d.animSpeed = s; ConfigStore.save(); }); }
        card(c, f, rx, y0, cw, "Drawing cost", 90);
        toggle(c, f, rx + 10, y0 + 22, cw - 20, "Show player heads", d.showHeads, () -> d.showHeads = !d.showHeads);
        toggle(c, f, rx + 10, y0 + 42, cw - 20, "Dim the game behind the window", d.dimBackground, () -> d.dimBackground = !d.dimBackground);
        Gfx.fit(c, f, "Lowest cost: animations off, heads off, no transparency.", rx + 10, y0 + 66, cw - 20, Theme.MUTED);
    }

    private void advanced(DrawContext c, TextRenderer f, ConfigStore.Data d, int cx, int cw, int rx) {
        int y0 = y;
        card(c, f, cx, y0, cw, "Appearance backup", 100);
        ui.button(c, f, "Copy appearance to clipboard", null, cx + 10, y0 + 24, cw - 20, 20, 0, () -> { Mc.copy(exportAppearance(d)); Toasts.push("Appearance copied.", Toasts.OK); });
        ui.button(c, f, "Paste appearance from clipboard", null, cx + 10, y0 + 48, cw - 20, 20, 0, () -> {
            boolean ok = importAppearance(d, Mc.client().keyboard.getClipboard());
            Toasts.push(ok ? "Appearance imported." : "Clipboard does not hold appearance data.", ok ? Toasts.OK : Toasts.BAD);
            if (ok) ControlScreen.rescale();
        });
        Gfx.fit(c, f, "Share your look with another PC.", cx + 10, y0 + 76, cw - 20, Theme.MUTED);
        card(c, f, rx, y0, cw, "Home panels", 12 + 8 * 18 / 2 + 36);
        int pw = (cw - 24) / 2;
        for (int i = 0; i < HOME_PANELS.length; i++) {
            String n = HOME_PANELS[i];
            toggle(c, f, rx + 10 + (i % 2) * (pw + 4), y0 + 24 + (i / 2) * 20, pw, n, !d.homeHide.contains(n), () -> { if (!d.homeHide.remove(n)) d.homeHide.add(n); });
        }
        card(c, f, cx, y0 + 108, cw, "Reset", 76);
        ui.button(c, f, "Reset appearance to defaults", null, cx + 10, y0 + 108 + 24, cw - 20, 20, 0, () -> {
            d.uiOpacity = 1f; d.bgOpacity = 1f; d.panelGap = 0; d.compactLayout = false; d.sidebarW = 0; d.cornerRadius = 8; d.guiScale = 0; d.accent = 0x6E6E6E; d.surface = "Black"; d.borders = true;
            Theme.setAccent(d.accent); ConfigStore.applyAppearance(); ConfigStore.save(); ControlScreen.rescale();
        });
        Gfx.fit(c, f, "Bots, SMPs, teams and keybinds are untouched.", cx + 10, y0 + 108 + 50, cw - 20, Theme.MUTED);
    }

    private static String exportAppearance(ConfigStore.Data d) {
        JsonObject o = new JsonObject();
        o.addProperty("vexbotAppearance", 1);
        o.addProperty("accent", d.accent); o.addProperty("surface", d.surface); o.addProperty("uiOpacity", d.uiOpacity);
        o.addProperty("compactLayout", d.compactLayout); o.addProperty("sidebarW", d.sidebarW); o.addProperty("cornerRadius", d.cornerRadius);
        o.addProperty("borders", d.borders); o.addProperty("guiScale", d.guiScale);
        return new Gson().toJson(o);
    }
    private static boolean importAppearance(ConfigStore.Data d, String text) {
        try {
            JsonObject o = new Gson().fromJson(text, JsonObject.class);
            if (o == null || !o.has("vexbotAppearance")) return false;
            d.accent = o.get("accent").getAsInt(); d.surface = o.get("surface").getAsString(); d.uiOpacity = Math.max(0.3f, Math.min(1f, o.get("uiOpacity").getAsFloat()));
            d.compactLayout = o.get("compactLayout").getAsBoolean(); d.sidebarW = Math.max(0, Math.min(200, o.get("sidebarW").getAsInt()));
            d.cornerRadius = Math.max(0, Math.min(10, o.get("cornerRadius").getAsInt())); d.borders = o.get("borders").getAsBoolean();
            d.guiScale = Math.max(-1, Math.min(6, o.get("guiScale").getAsInt()));
            Theme.setAccent(d.accent); ConfigStore.applyAppearance(); ConfigStore.save();
            return true;
        } catch (Exception e) { return false; }
    }

    // ------------------------------------------------------------------ widgets
    private int card(DrawContext c, TextRenderer f, int cx, int cy, int cw, String title, int ch) {
        Gfx.rrB(c, cx, cy, cw, ch, 6, Theme.CARD, Theme.BORDER);
        Gfx.rr(c, cx + 8, cy + 7, 3, 10, 1, Theme.ACCENT);
        Gfx.textS(c, f, title, cx + 16, cy + 7, Theme.TEXT);
        return cy + ch;
    }

    private void toggle(DrawContext c, TextRenderer f, int tx, int ty, int tw, String label, boolean on, Runnable flip) {
        Gfx.rrB(c, tx, ty, 14, 14, 4, on ? Theme.ACCENT : Theme.INPUT, Theme.BORDER);
        if (on) Gfx.center(c, f, "x", tx + 7, ty + 3, 0xFFFFFFFF, false);
        Gfx.fit(c, f, label, tx + 20, ty + 3, tw - 20, Theme.TEXT);
        ui.hit(tx, ty - 2, tw, 18, () -> { flip.run(); ConfigStore.save(); });
    }

    private void stepper(DrawContext c, TextRenderer f, int sx, int sy, String label, int v, int lo, int hi, java.util.function.IntConsumer set) {
        Gfx.text(c, f, label, sx, sy + 5, Theme.TEXT);
        int bx = sx + Math.max(110, f.getWidth(label) + 10);
        ui.button(c, f, "-", null, bx, sy, 20, 18, 0, () -> { set.accept(Math.max(lo, v - 1)); ConfigStore.save(); });
        Gfx.center(c, f, "" + v, bx + 36, sy + 5, Theme.TEXT, false);
        ui.button(c, f, "+", null, bx + 52, sy, 20, 18, 0, () -> { set.accept(Math.min(hi, v + 1)); ConfigStore.save(); });
    }

    private static int spacing(ConfigStore.Data d) { return d.panelGap > 0 ? d.panelGap : d.compactLayout ? 4 : 8; }

    private void slider(DrawContext c, TextRenderer f, int sx, int sy, int sw, String label, float v01, java.util.function.Consumer<Float> set, String shown) {
        slider(c, f, sx, sy, sw, label, v01, set, shown, ConfigStore::save);
    }

    private void slider(DrawContext c, TextRenderer f, int sx, int sy, int sw, String label, float v01, java.util.function.Consumer<Float> set, String shown, Runnable end) {
        Gfx.text(c, f, label, sx, sy + 4, Theme.TEXT);
        int tx = sx + 80, tw = sw - 80 - 40;
        Gfx.rr(c, tx, sy + 7, tw, 4, 2, Theme.INPUT);
        int kx = tx + Math.round(Math.max(0f, Math.min(1f, v01)) * tw);
        Gfx.rr(c, tx, sy + 7, kx - tx, 4, 2, Theme.ACCENT);
        Gfx.rrB(c, kx - 4, sy + 2, 8, 14, 3, Theme.ACCENT_HI, Theme.BORDER);
        Gfx.text(c, f, shown, tx + tw + 8, sy + 4, Theme.MUTED);
        ui.hit(tx - 4, sy, tw + 8, 18, () -> ui.startDragX(px -> set.accept(Math.max(0f, Math.min(1f, (px - tx) / (float) tw))), end));
    }
}
