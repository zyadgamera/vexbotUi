package dev.vexcontrol.ui.pages;

import dev.vexcontrol.ui.*;
import net.minecraft.client.gui.DrawContext;

/** Equipment = Kit Editor (build kits visually) + the VexBot kit commands. */
public class EquipmentPage extends Page {
    private static boolean editor = true;
    private final KitPage kit = new KitPage();
    private final OpsPage cmds = new OpsPage("equipment", "Kit Commands", "VexBot kits, random gear, restocking");

    @Override protected void init() {
        Page p = editor ? kit : cmds;
        p.layout(host, ui, x, y + 26, w, h - 26);
        p.initPage();
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        var f = host.font();
        title(c, "Equipment", "Build kits visually, then give them to bots");
        ui.button(c, f, "Kit Editor", Icons.item("anvil"), x + w - 250, y, 120, 20, editor ? 2 : 0, () -> { editor = true; host.rebuild(); });
        ui.button(c, f, "Kit Commands", Icons.item("chest"), x + w - 126, y, 120, 20, editor ? 0 : 2, () -> { editor = false; host.rebuild(); });
        (editor ? kit : cmds).renderPage(c, mx, my);
    }

    @Override public boolean scrolled(double a) { return (editor ? kit : cmds).scrolled(a); }
}
