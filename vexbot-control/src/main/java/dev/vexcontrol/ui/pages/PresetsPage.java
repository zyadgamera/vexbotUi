package dev.vexcontrol.ui.pages;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/** Presets = your own named lists of commands (steps) that run one after another with one click. */
public class PresetsPage extends Page {
    private static String selName = "", newName = "", stepText = "";
    private static boolean confirmDelete;
    private final ListView lv = new ListView(28), steps = new ListView(22);
    private int listW;

    @Override protected void init() {
        listW = Math.max(180, w * 34 / 100);
        int dx = x + listW + 8, dw = w - listW - 8;
        field(x + 6, y + h - 52, listW - 12, 18, "Name for a new preset", newName, v -> newName = v);
        if (!selName.isEmpty()) field(dx + 10, y + h - 52, dw - 20 - 70, 18, "Type a command, e.g. vexbot spawn Alice", stepText, v -> stepText = v);
    }

    private List<String> cur() { return ConfigStore.data.macros.get(selName); }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Presets", "A preset is a list of commands that run in order. Make one, add steps, press Run.");
        List<String> names = new ArrayList<>(ConfigStore.data.macros.keySet());
        Gfx.card(c, f, x, y + 28, listW, h - 28, "Your presets (" + names.size() + ")", null);
        lv.render(ui, c, x + 6, y + 50, listW - 12, h - 28 - 22 - 70, names.size(), names.indexOf(selName), (cc, i, rx, ry, rw, rh, s, hv) -> {
            cc.drawItem(Icons.item("bookshelf"), rx + 6, ry + 5);
            Gfx.textS(cc, f, names.get(i), rx + 28, ry + 4, Theme.TEXT);
            Gfx.text(cc, f, ConfigStore.data.macros.get(names.get(i)).size() + " steps", rx + 28, ry + 15, Theme.MUTED);
        }, i -> { selName = names.get(i); confirmDelete = false; host.rebuild(); });
        if (names.isEmpty()) Gfx.fit(c, f, "Nothing yet. Name one below and press Create.", x + 12, y + 56, listW - 20, Theme.MUTED);
        ui.button(c, f, "Create preset", Icons.item("writable_book"), x + 6, y + h - 30, listW - 12, 22, 1, () -> {
            String n = newName.trim();
            if (n.isEmpty()) { Toasts.push("Type a name first.", Toasts.WARN); return; }
            ConfigStore.data.macros.putIfAbsent(n, new ArrayList<>()); selName = n; newName = ""; ConfigStore.save(); host.rebuild();
        });

        int dx = x + listW + 8, dw = w - listW - 8;
        Gfx.card(c, f, dx, y + 28, dw, h - 28, selName.isEmpty() ? "Steps" : "Steps in \"" + selName + "\"", null);
        List<String> l = cur();
        if (selName.isEmpty() || l == null) {
            Gfx.fit(c, f, "Pick a preset on the left, or create one.", dx + 12, y + 56, dw - 24, Theme.MUTED);
            return;
        }
        steps.render(ui, c, dx + 6, y + 50, dw - 12, h - 28 - 22 - 108, l.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            Gfx.text(cc, f, String.valueOf(i + 1), rx + 6, ry + (rh - 8) / 2, Theme.ACCENT_HI);
            Gfx.fit(cc, f, "/" + l.get(i), rx + 22, ry + (rh - 8) / 2, rw - 22 - 80, Theme.TEXT);
            ui.button(cc, f, "^", null, rx + rw - 76, ry + 1, 22, rh - 2, 0, () -> { if (i > 0) { Collections.swap(l, i, i - 1); ConfigStore.save(); } });
            ui.button(cc, f, "v", null, rx + rw - 52, ry + 1, 22, rh - 2, 0, () -> { if (i < l.size() - 1) { Collections.swap(l, i, i + 1); ConfigStore.save(); } });
            ui.button(cc, f, "x", null, rx + rw - 28, ry + 1, 22, rh - 2, 0, () -> { l.remove(i); ConfigStore.save(); });
        }, i -> {});
        if (l.isEmpty()) Gfx.fit(c, f, "No steps yet. Type a command below and press Add step.", dx + 12, y + 56, dw - 24, Theme.MUTED);
        Gfx.text(c, f, "New step", dx + 12, y + h - 64, Theme.MUTED);
        ui.button(c, f, "Add step", null, dx + dw - 10 - 66, y + h - 52, 66, 18, 1, () -> {
            String t = stepText.trim().replaceFirst("^/", "");
            if (t.isEmpty()) return;
            l.add(t); stepText = ""; ConfigStore.save(); host.rebuild();
        });
        int by = y + h - 28, bw = (dw - 36) / 3;
        ui.button(c, f, "Run preset", Icons.item("lime_dye"), dx + 12, by, bw, 22, 1, () -> { if (l.isEmpty()) { Toasts.push("This preset has no steps.", Toasts.WARN); return; } VexLink.queue(new ArrayList<>(l)); Toasts.push("Running " + l.size() + " steps...", Toasts.INFO); });
        ui.button(c, f, "Copy steps", Icons.item("paper"), dx + 16 + bw, by, bw, 22, 0, () -> dev.vexcontrol.compat.Mc.copy(String.join("; ", l)));
        ui.button(c, f, confirmDelete ? "Click again to delete" : "Delete preset", Icons.item("barrier"), dx + 20 + bw * 2, by, bw, 22, confirmDelete ? 2 : 0, () -> {
            if (!confirmDelete) { confirmDelete = true; return; }
            ConfigStore.data.macros.remove(selName); selName = ""; confirmDelete = false; ConfigStore.save(); host.rebuild();
        });
    }

    @Override public boolean scrolled(double a) {
        if (ui.mx < x + listW) return lv.wheel(a, ConfigStore.data.macros.size(), h - 100);
        List<String> l = cur();
        return steps.wheel(a, l == null ? 0 : l.size(), h - 140);
    }
}
