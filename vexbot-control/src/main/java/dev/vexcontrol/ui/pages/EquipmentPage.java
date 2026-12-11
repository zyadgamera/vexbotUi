package dev.vexcontrol.ui.pages;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.kits.KitDetector;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Equipment = Kit Editor (build kits visually) + the VexBot kit commands + the kits that exist on the server. */
public class EquipmentPage extends Page {
    private static int mode = 2; // 0 editor, 1 commands, 2 server kits, 3 kit studio
    private static String q = "", returnTab = "";
    private static Consumer<String> pick;
    private final ListView serverList = new ListView(26);
    private final KitPage kit = new KitPage();
    private final KitStudioPage studio = new KitStudioPage();
    public static void showServerKits() { mode = 2; }
    public static void showStudio() { mode = 3; }
    public static void showBuilder() { mode = 0; }
    private final OpsPage cmds = new OpsPage("equipment", "Kit Commands", "VexBot kits, random gear, restocking");

    /** Opens the server kit list; choosing a kit calls back and returns to the tab you came from. */
    public static void openPicker(Consumer<String> onPick, String fromTab) { pick = onPick; returnTab = fromTab; mode = 2; }

    @Override protected void init() {
        if (mode == 2) {
            if (System.currentTimeMillis() - KitDetector.lastScan > 30000) KitDetector.scan();
            field(x + 8, y + 30 + 34, w - 16 - 80, 18, "Search " + KitDetector.KITS.size() + " kits...", q, v -> { q = v; serverList.scroll = 0; });
            return;
        }
        Page p = mode == 0 ? kit : mode == 3 ? studio : cmds;
        p.layout(host, ui, x, y + 26, w, h - 26);
        p.initPage();
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        var f = host.font();
        title(c, "Equipment", pick != null ? "Choose a kit" : "Kits on the server, your own kit builder, kit commands");
        int bw = Math.max(90, Math.min(124, (w - 190) / 3));
        ui.button(c, f, "Server Kits", Icons.item("ender_chest"), x + w - bw * 3 - 8, y, bw, 20, mode == 2 ? 2 : 0, () -> { mode = 2; host.rebuild(); });
        ui.button(c, f, "Kit Builder", Icons.item("anvil"), x + w - bw * 2 - 4, y, bw, 20, mode == 0 ? 2 : 0, () -> { mode = 0; pick = null; host.rebuild(); });
        ui.button(c, f, "Commands", Icons.item("chest"), x + w - bw, y, bw, 20, mode == 1 ? 2 : 0, () -> { mode = 1; pick = null; host.rebuild(); });
        if (mode == 2) { drawServer(c, f); return; }
        (mode == 0 ? kit : mode == 3 ? studio : cmds).renderPage(c, mx, my);
    }

    @Override public boolean scrolled(double a) {
        if (mode == 2) return serverList.wheel(a, filtered().size(), h - 100);
        return (mode == 0 ? kit : mode == 3 ? studio : cmds).scrolled(a);
    }

    private List<KitDetector.Kit> filtered() {
        List<KitDetector.Kit> out = new ArrayList<>();
        String s = q.toLowerCase(Locale.ROOT).trim();
        synchronized (KitDetector.KITS) { for (var k : KitDetector.KITS) if (s.isEmpty() || k.name().toLowerCase(Locale.ROOT).contains(s)) out.add(k); }
        return out;
    }

    private void drawServer(DrawContext c, net.minecraft.client.font.TextRenderer f) {
        int top = y + 30;
        Gfx.card(c, f, x, top, w, 58, "Server kits", null);
        Gfx.fit(c, f, KitDetector.status, x + 76, top + 9, w - 170, Theme.MUTED);
        ui.button(c, f, "Refresh", Icons.item("clock"), x + w - 80, top + 6, 72, 20, 1, KitDetector::scan);
        if (pick != null) ui.button(c, f, "Cancel", null, x + w - 80, top + 34, 72, 18, 0, () -> { pick = null; host.openTab(returnTab); });
        List<KitDetector.Kit> list = filtered();
        int ly = top + 64, lh = h - 30 - 64;
        if (list.isEmpty()) {
            Gfx.fit(c, f, KitDetector.KITS.isEmpty() ? "No kits found yet. Press Refresh. Names come from the server's own /vexbot givekit list." : "No kit matches your search.", x + 8, ly + 6, w - 16, Theme.MUTED);
            return;
        }
        String chosen = ConfigStore.data.pickedKit;
        String me = dev.vexcontrol.compat.Mc.client().player == null ? "@s" : dev.vexcontrol.compat.Mc.client().player.getName().getString();
        serverList.render(ui, c, x, ly, w, lh, list.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            var k = list.get(i);
            cc.drawItem(Icons.item(k.name().equals(chosen) ? "enchanted_book" : "chest"), rx + 5, ry + 4);
            Gfx.fit(cc, f, k.name(), rx + 28, ry + 9, rw - (pick != null ? 110 : 250), k.name().equals(chosen) ? Theme.ACCENT_HI : Theme.TEXT);
            if (pick != null) ui.button(cc, f, "Use this kit", null, rx + rw - 100, ry + 3, 94, rh - 6, 1, () -> { ConfigStore.data.pickedKit = k.name(); ConfigStore.save(); Consumer<String> cb = pick; pick = null; cb.accept(k.name()); host.openTab(returnTab); });
            else {
                ui.button(cc, f, "Edit", Icons.item("anvil"), rx + rw - 212, ry + 3, 48, rh - 6, 2, () -> { KitStudioPage.begin(k.name()); mode = 3; host.rebuild(); });
                ui.button(cc, f, "Give me", null, rx + rw - 160, ry + 3, 52, rh - 6, 1, () -> VexLink.runUi("vexbot givekit " + k.name() + " " + me));
                ui.button(cc, f, "All bots", null, rx + rw - 104, ry + 3, 52, rh - 6, 0, () -> VexLink.runUi("vexbot givekitall " + k.name()));
                ui.button(cc, f, "Copy", null, rx + rw - 48, ry + 3, 44, rh - 6, 0, () -> dev.vexcontrol.compat.Mc.copy("/vexbot givekit " + k.name() + " " + me));
            }
        }, i -> { ConfigStore.data.pickedKit = list.get(i).name(); ConfigStore.save(); });
    }
}
