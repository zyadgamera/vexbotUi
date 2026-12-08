package dev.vexcontrol.ui.pages;

import dev.vexcontrol.ui.*;
import net.minecraft.client.gui.DrawContext;

/** Equipment = Kit Editor (build kits visually) + the VexBot kit commands. */
public class EquipmentPage extends Page {
    private static int mode = 0; // 0 editor, 1 commands, 2 server kits
    private final ListView serverList = new ListView(24);
    private final KitPage kit = new KitPage();
    private final OpsPage cmds = new OpsPage("equipment", "Kit Commands", "VexBot kits, random gear, restocking");

    @Override protected void init() {
        if (mode == 2) return;
        Page p = mode == 0 ? kit : cmds;
        p.layout(host, ui, x, y + 26, w, h - 26);
        p.initPage();
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        var f = host.font();
        title(c, "Equipment", "Build kits visually, then give them to bots");
        ui.button(c, f, "Server Kits", Icons.item("ender_chest"), x + w - 376, y, 120, 20, mode == 2 ? 2 : 0, () -> { mode = 2; dev.vexcontrol.kits.KitDetector.scan(); host.rebuild(); });
        ui.button(c, f, "Kit Editor", Icons.item("anvil"), x + w - 250, y, 120, 20, mode == 0 ? 2 : 0, () -> { mode = 0; host.rebuild(); });
        ui.button(c, f, "Kit Commands", Icons.item("chest"), x + w - 126, y, 120, 20, mode == 1 ? 2 : 0, () -> { mode = 1; host.rebuild(); });
        if (mode == 2) { drawServer(c, f); return; }
        (mode == 0 ? kit : cmds).renderPage(c, mx, my);
    }

    @Override public boolean scrolled(double a) { if (mode == 2) return serverList.wheel(a, dev.vexcontrol.kits.KitDetector.KITS.size(), 100);
        return (mode == 0 ? kit : cmds).scrolled(a); }

    private void drawServer(DrawContext c, net.minecraft.client.font.TextRenderer f) {
        int top = y + 30;
        Gfx.card(c, f, x, top, w, 52, "Server kit detection", null);
        Gfx.fit(c, f, dev.vexcontrol.kits.KitDetector.status, x + 12, top + 24, w - 130, Theme.MUTED);
        ui.button(c, f, "Rescan", Icons.item("clock"), x + w - 80, top + 6, 72, 16, 1, dev.vexcontrol.kits.KitDetector::scan);
        Gfx.fit(c, f, "Give-to-bots: " + dev.vexcontrol.kits.KitDetector.botGiveSupport(), x + 12, top + 37, w - 24, Theme.MUTED);
        var list = dev.vexcontrol.kits.KitDetector.KITS;
        synchronized (list) {
            serverList.render(ui, c, x, top + 58, w, h - 90, list.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
                var k = list.get(i);
                cc.drawItem(Icons.item("chest"), rx + 4, ry + 3);
                Gfx.textS(cc, f, k.name(), rx + 26, ry + 3, Theme.TEXT);
                Gfx.fit(cc, f, "/" + k.command() + "  -  " + k.status(), rx + 26, ry + 13, rw - 130, Theme.MUTED);
                ui.button(cc, f, "Run", null, rx + rw - 100, ry + 3, 46, rh - 6, 1, () -> dev.vexcontrol.vex.VexLink.runUi(k.command()));
                ui.button(cc, f, "Copy", null, rx + rw - 50, ry + 3, 46, rh - 6, 0, () -> dev.vexcontrol.compat.Mc.copy("/" + k.command()));
            }, i -> {});
        }
        if (list.isEmpty()) Gfx.fit(c, f, "No kits listed. Local VexBot kits are in the Kit Editor tab.", x + 12, top + 70, w - 24, Theme.MUTED);
    }
}
