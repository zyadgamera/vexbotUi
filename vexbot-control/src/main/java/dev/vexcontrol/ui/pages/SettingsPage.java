package dev.vexcontrol.ui.pages;

import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.SettingDef;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.config.ConfigStore;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;

import java.util.*;

/** All VexBot gameplay settings: global, or scoped to one team. */
public class SettingsPage extends Page {
    private String query = "", scope = "", value = ""; private int sel = 0; private final ListView lv = new ListView(32);
    private List<SettingDef> shown = new ArrayList<>(); private int listW;

    private static boolean appMode = false;
    private final AppSettingsPage app = new AppSettingsPage();
    public void focus(String key) { appMode = false; query = key; sel = 0; }
    public static void showVexBot() { appMode = false; }
    @Override public int minHeight() { return appMode ? 380 : 330; }

    @Override protected void init() {
        if (appMode) { app.layout(host, ui, x, y + 26, w, h - 26); app.initPage(); return; }
        String q = query.toLowerCase(Locale.ROOT);
        shown = Catalog.settings().stream().filter(s -> q.isEmpty() || (s.key() + " " + s.desc()).toLowerCase(Locale.ROOT).contains(q)).toList();
        listW = Math.max(200, w * 40 / 100);
        TextFieldWidget s = field(x, y + 28, listW - 6, 18, "Search " + Catalog.settings().size() + " settings...", query, v -> { query = v; sel = 0; lv.scroll = 0; host.rebuild(); });
        if (!query.isEmpty()) host.setFocused(s);
        int dx = x + listW + 8, dw = w - listW - 8;
        field(dx + 10, y + 28 + 70, dw - 20, 18, "Team name (blank = global)", scope, v -> scope = v);
        if (!shown.isEmpty() && !shown.get(Math.min(sel, shown.size() - 1)).kind().equals("bool"))
            field(dx + 10, y + 28 + 112, dw - 20, 18, "New value", value, v -> value = v);
    }

    private void apply(SettingDef s, String v) { if (!v.isBlank()) VexLink.setSetting(scope, s.key(), v); }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        int tw = 120;
        ui.button(c, f, "VexBot", null, x + w - 2 * tw - 4, y, tw, 20, appMode ? 0 : 2, () -> { appMode = false; host.rebuild(); });
        ui.button(c, f, "Control Center", null, x + w - tw, y, tw, 20, appMode ? 2 : 0, () -> { appMode = true; host.rebuild(); });
        if (appMode) { title(c, "Settings", "This window: layout, animation, theme and behaviour"); app.renderPage(c, mx, my); return; }
        title(c, "Settings", Catalog.settings().size() + " VexBot gameplay settings - " + (scope.isBlank() ? "applies globally" : "applies to team " + scope));
        lv.render(ui, c, x, y + 52, listW, h - 52, shown.size(), sel, (cc, i, rx, ry, rw, rh, s, hv) -> {
            SettingDef d = shown.get(i);
            cc.drawItem(Icons.item(d.kind().equals("bool") ? "lever" : "repeater"), rx + 8, ry + (rh - 16) / 2);
            Gfx.textS(cc, f, d.key(), rx + 30, ry + 5, Theme.TEXT);
            Gfx.fit(cc, f, d.desc(), rx + 30, ry + 17, rw - 36, Theme.MUTED);
        }, i -> { sel = i; value = ""; host.rebuild(); });
        int dx = x + listW + 8, dw = w - listW - 8;
        Gfx.rrB(c, dx, y + 28, dw, h - 28, 6, Theme.CARD, Theme.BORDER);
        if (shown.isEmpty()) return;
        SettingDef d = shown.get(Math.min(sel, shown.size() - 1));
        Gfx.textS(c, f, d.key(), dx + 12, y + 36, Theme.TEXT);
        int ty = y + 48;
        for (String l : Gfx.wrap(f, d.desc(), dw - 24)) { Gfx.text(c, f, l, dx + 12, ty, Theme.MUTED); ty += 10; if (ty > y + 28 + 56) break; }
        Gfx.text(c, f, "Scope", dx + 12, y + 28 + 60, Theme.MUTED);
        int by = y + 28 + 112;
        if (d.kind().equals("bool")) {
            Gfx.text(c, f, "Value", dx + 12, by - 10, Theme.MUTED);
            int bw = (dw - 32) / 3;
            ui.button(c, f, "On", Icons.item("lime_dye"), dx + 12, by, bw, 22, 1, () -> apply(d, "on"));
            ui.button(c, f, "Off", Icons.item("gray_dye"), dx + 16 + bw, by, bw, 22, 0, () -> apply(d, "off"));
            ui.button(c, f, "Show", Icons.item("spyglass"), dx + 20 + bw * 2, by, bw, 22, 0, () -> VexLink.runRaw(scope.isBlank() ? "vexbot settings " + d.key() : "vexbot team " + scope + " settings " + d.key()));
        } else {
            Gfx.text(c, f, d.kind().equals("percent") ? "New value (0-100)" : "New value", dx + 12, by - 10, Theme.MUTED);
            int bw = (dw - 28) / 2;
            ui.button(c, f, "Apply", Icons.item("lime_dye"), dx + 12, by + 24, bw, 22, 1, () -> apply(d, value));
            ui.button(c, f, "Show current", Icons.item("spyglass"), dx + 16 + bw, by + 24, bw, 22, 0, () -> VexLink.runRaw(scope.isBlank() ? "vexbot settings " + d.key() : "vexbot team " + scope + " settings " + d.key()));
        }
        Gfx.text(c, f, "'Show' prints the current value in chat. VexBot exposes no default values.", dx + 12, y + h - 14, Theme.MUTED);
        // mode switch
        ui.button(c, f, ConfigStore.data.advanced ? "Mode: Advanced" : "Mode: Basic", Icons.item("comparator"), dx + dw - 126, y + 28 + 4, 120, 18, 0, () -> { ConfigStore.data.advanced = !ConfigStore.data.advanced; ConfigStore.save(); host.rebuild(); });
    }

    @Override public boolean scrolled(double a) { if (appMode) return false; return lv.wheel(a, shown.size(), h - 52); }
}
