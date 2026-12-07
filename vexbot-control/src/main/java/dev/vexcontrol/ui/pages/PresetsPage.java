package dev.vexcontrol.ui.pages;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/** Presets = your own named command sequences (e.g. spawn 4 bots, make a team, give a kit). */
public class PresetsPage extends Page {
    private String selName = "", editName = "", editCmds = "";
    private final ListView lv = new ListView(28); private int listW;

    @Override protected void init() {
        listW = Math.max(180, w * 36 / 100);
        int dx = x + listW + 8, dw = w - listW - 8;
        field(dx + 10, y + 28 + 30, dw - 20, 18, "Preset name", editName, v -> editName = v);
        field(dx + 10, y + 28 + 74, dw - 20, 18, "Commands separated by ;   e.g. vexbot spawn Alice; vexbot team create Alpha", editCmds, v -> editCmds = v);
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Presets", "Save command sequences and run them with one click");
        List<String> names = new ArrayList<>(ConfigStore.data.macros.keySet());
        lv.render(ui, c, x, y + 28, listW, h - 28, names.size(), names.indexOf(selName), (cc, i, rx, ry, rw, rh, s, hv) -> {
            cc.drawItem(Icons.item("bookshelf"), rx + 8, ry + 5);
            Gfx.textS(cc, f, names.get(i), rx + 30, ry + 4, Theme.TEXT);
            Gfx.text(cc, f, ConfigStore.data.macros.get(names.get(i)).size() + " commands", rx + 30, ry + 15, Theme.MUTED);
        }, i -> { selName = names.get(i); editName = selName; editCmds = String.join("; ", ConfigStore.data.macros.get(selName)); host.rebuild(); });
        int dx = x + listW + 8, dw = w - listW - 8;
        Gfx.rrB(c, dx, y + 28, dw, h - 28, 6, Theme.CARD, Theme.BORDER);
        Gfx.text(c, f, "Name", dx + 12, y + 28 + 18, Theme.MUTED);
        Gfx.text(c, f, "Commands", dx + 12, y + 28 + 62, Theme.MUTED);
        int by = y + 28 + 104, bw = (dw - 36) / 3;
        ui.button(c, f, "Save", Icons.item("writable_book"), dx + 12, by, bw, 22, 1, () -> {
            if (editName.isBlank() || editCmds.isBlank()) return;
            List<String> l = new ArrayList<>();
            for (String s : editCmds.split(";")) if (!s.isBlank()) l.add(s.trim().replaceFirst("^/", ""));
            ConfigStore.data.macros.put(editName.trim(), l); selName = editName.trim(); ConfigStore.save(); host.rebuild();
        });
        ui.button(c, f, "Run", Icons.item("lime_dye"), dx + 16 + bw, by, bw, 22, 0, () -> { List<String> l = ConfigStore.data.macros.get(selName); if (l != null) VexLink.queue(new ArrayList<>(l)); });
        ui.button(c, f, "Delete", Icons.item("barrier"), dx + 20 + bw * 2, by, bw, 22, 0, () -> { ConfigStore.data.macros.remove(selName); selName = ""; editName = ""; editCmds = ""; ConfigStore.save(); host.rebuild(); });
    }
    @Override public boolean scrolled(double a) { return lv.wheel(a, ConfigStore.data.macros.size(), h - 28); }
}
