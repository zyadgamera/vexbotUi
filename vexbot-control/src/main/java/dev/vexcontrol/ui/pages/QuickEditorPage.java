package dev.vexcontrol.ui.pages;

import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.keys.Binding;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Operation;
import dev.vexcontrol.vex.QuickActions;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/** Editor for the Home quick actions: add, remove, reorder, rename, icon, parameters, keybind, saved layouts. */
public class QuickEditorPage extends Page {
    private record Entry(String label, String kind, String ref, String icon) {}
    private final Runnable onDone;
    private final ListView mine = new ListView(24), cat = new ListView(20);
    private int sel = 0, layoutIdx = 0;
    private String search = "", layoutName = "", anyCmd = "";
    private List<Entry> entries = new ArrayList<>();

    public QuickEditorPage(Runnable onDone) { this.onDone = onDone; }
    @Override public int minHeight() { return 380; }

    private int c1, c2, c3;
    @Override protected void init() {
        List<ConfigStore.QA> l = QuickActions.list();
        sel = Math.max(0, Math.min(sel, l.size() - 1));
        c1 = (w - 12) * 38 / 100; c2 = (w - 12) * 34 / 100; c3 = w - c1 - c2 - 12;
        entries = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT);
        for (String[] n : QuickActions.NAV) if (q.isEmpty() || n[0].toLowerCase(Locale.ROOT).contains(q)) entries.add(new Entry(n[0], "nav", n[1], n[2]));
        for (Operation o : Catalog.ops())
            if (q.isEmpty() || o.label().toLowerCase(Locale.ROOT).contains(q) || o.desc().toLowerCase(Locale.ROOT).contains(q)) entries.add(new Entry(o.label(), "op", o.id(), "paper"));
        int x3 = x + c1 + c2 + 12;
        field(x3 + 6, y + 56, c3 - 12, 18, "Search commands...", search, v -> { search = v; cat.scroll = 0; host.rebuild(); });
        field(x3 + 6, y + 78, c3 - 12 - 52, 18, "Any command, e.g. give @s diamond 1", anyCmd, v -> anyCmd = v);
        if (l.isEmpty()) return;
        ConfigStore.QA qa = l.get(sel);
        int x2 = x + c1 + 6;
        field(x2 + 8, y + 56, c2 - 16, 18, "Label", qa.label, v -> { qa.label = v; ConfigStore.save(); });
        if (qa.kind.equals("op")) {
            Operation op = Catalog.byId(qa.ref).orElse(null);
            if (op != null) {
                int py = y + 118;
                for (Operation.Param p : op.params()) {
                    if (py > y + h - 120) break;
                    final String name = p.name();
                    field(x2 + 8, py, c2 - 16, 18, name + " (" + p.type() + ")", qa.args.getOrDefault(name, p.defaultValue()), v -> { qa.args.put(name, v); ConfigStore.save(); });
                    py += 34;
                }
            }
        }
        field(x2 + 8, y + h - 52, c2 - 16 - 110, 18, "Layout name", layoutName, v -> layoutName = v);
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Edit Quick Actions", "Choose what appears on Home. Every action is a real VexBot command.");
        ui.button(c, f, "Done", null, x + w - 70, y, 66, 20, 1, onDone);
        ui.button(c, f, "Restore defaults", null, x + w - 190, y, 116, 20, 0, () -> { QuickActions.restoreDefaults(); sel = 0; host.rebuild(); });
        List<ConfigStore.QA> l = QuickActions.list();
        int top = y + 28, bh = h - 28;
        // ---- left: current actions
        Gfx.card(c, f, x, top, c1, bh, "Your actions (" + l.size() + ")", null);
        mine.render(ui, c, x + 6, top + 26, c1 - 12, bh - 58, l.size(), sel, (cc, i, rx, ry, rw, rh, s, hv) -> {
            ConfigStore.QA q = l.get(i);
            cc.drawItem(QuickActions.icon(q), rx + 4, ry + 2);
            Gfx.fit(cc, f, q.label.isBlank() ? "(no label)" : q.label, rx + 26, ry + 2, rw - 30, Theme.TEXT);
            Gfx.fit(cc, f, QuickActions.summary(q), rx + 26, ry + 12, rw - 30, Theme.MUTED);
        }, i -> { sel = i; host.rebuild(); });
        int by = top + bh - 26, bw = (c1 - 12 - 12) / 4;
        ui.button(c, f, "Up", null, x + 6, by, bw, 20, 0, () -> move(l, -1));
        ui.button(c, f, "Down", null, x + 10 + bw, by, bw, 20, 0, () -> move(l, 1));
        ui.button(c, f, "Remove", null, x + 14 + bw * 2, by, bw, 20, 0, () -> { if (!l.isEmpty()) { l.remove(sel); ConfigStore.save(); sel = Math.max(0, sel - 1); host.rebuild(); } });
        ui.button(c, f, "Run", null, x + 18 + bw * 3, by, bw, 20, 1, () -> { if (!l.isEmpty()) QuickActions.run(l.get(sel), host); });
        // ---- middle: selected action
        int x2 = x + c1 + 6;
        Gfx.card(c, f, x2, top, c2, bh, "Selected action", null);
        if (l.isEmpty()) Gfx.fit(c, f, "No actions. Add one from the list on the right.", x2 + 10, top + 30, c2 - 20, Theme.MUTED);
        else {
            ConfigStore.QA qa = l.get(sel);
            Gfx.text(c, f, "Label", x2 + 8, top + 18, Theme.MUTED);
            int iy = top + 56;
            c.drawItem(QuickActions.icon(qa), x2 + 10, iy);
            ui.button(c, f, "Change icon", null, x2 + 34, iy - 2, c2 - 44, 20, 0, () -> {
                int i = Arrays.asList(QuickActions.ICONS).indexOf(qa.icon);
                qa.icon = i + 1 >= QuickActions.ICONS.length ? "" : QuickActions.ICONS[i + 1]; ConfigStore.save();
            });
            if (qa.kind.equals("op")) {
                Operation op = Catalog.byId(qa.ref).orElse(null);
                Gfx.fit(c, f, op == null ? "Command unavailable" : op.label(), x2 + 8, top + 84, c2 - 16, Theme.ACCENT_HI);
                if (op != null && op.params().isEmpty()) Gfx.fit(c, f, "No parameters.", x2 + 8, top + 96, c2 - 16, Theme.MUTED);
                if (op != null && !op.params().isEmpty()) Gfx.fit(c, f, "Parameters (leave out = asks nothing, warns)", x2 + 8, top + 96, c2 - 16, Theme.MUTED);
                if (op != null) {
                    int py = y + 118;
                    for (Operation.Param p : op.params()) { if (py > y + h - 120) break; Gfx.text(c, f, p.name(), x2 + 8, py - 9, Theme.MUTED); py += 34; }
                }
            } else Gfx.fit(c, f, "Opens the " + qa.ref + " tab", x2 + 8, top + 84, c2 - 16, Theme.ACCENT_HI);
            int ky = top + bh - 96;
            ui.button(c, f, "Bind key (opens Keybinds)", Icons.item("lever"), x2 + 8, ky, c2 - 16, 20, 0, () -> {
                if (!qa.kind.equals("op")) { Toasts.push("Only command actions can be bound to a key.", Toasts.WARN); return; }
                Binding b = new Binding(); b.actionId = qa.ref; b.args = new HashMap<>(qa.args); ConfigStore.bindings().add(b); ConfigStore.save();
                Toasts.push("Binding added. Pick its key in Keybinds.", Toasts.OK); host.openTab("Keybinds");
            });
            Gfx.text(c, f, "Saved layouts", x2 + 8, ky + 26, Theme.MUTED);
            List<String> names = new ArrayList<>(ConfigStore.data.qaLayouts.keySet());
            ui.button(c, f, "Save", null, x2 + c2 - 8 - 106, top + bh - 28 - 0, 50, 20, 0, () -> {
                String n = layoutName.trim(); if (n.isEmpty()) { Toasts.push("Type a layout name first.", Toasts.WARN); return; }
                List<ConfigStore.QA> copy = new ArrayList<>();
                for (ConfigStore.QA q : l) { ConfigStore.QA k = new ConfigStore.QA(); k.label = q.label; k.icon = q.icon; k.kind = q.kind; k.ref = q.ref; k.args = new HashMap<>(q.args); copy.add(k); }
                ConfigStore.data.qaLayouts.put(n, copy); ConfigStore.save(); Toasts.push("Saved layout " + n, Toasts.OK); host.rebuild();
            });
            ui.button(c, f, names.isEmpty() ? "Load" : "Load " + names.get(layoutIdx % names.size()), null, x2 + c2 - 8 - 52, top + bh - 28, 52, 20, 0, () -> {
                if (names.isEmpty()) { Toasts.push("No saved layouts yet.", Toasts.INFO); return; }
                String n = names.get(layoutIdx % names.size()); layoutIdx++;
                List<ConfigStore.QA> src = ConfigStore.data.qaLayouts.get(n), copy = new ArrayList<>();
                for (ConfigStore.QA q : src) { ConfigStore.QA k = new ConfigStore.QA(); k.label = q.label; k.icon = q.icon; k.kind = q.kind; k.ref = q.ref; k.args = new HashMap<>(q.args); copy.add(k); }
                ConfigStore.data.quickActions = copy; ConfigStore.save(); sel = 0; Toasts.push("Loaded layout " + n + " (click Load again for the next)", Toasts.OK); host.rebuild();
            });
        }
        // ---- right: catalog
        int x3 = x + c1 + c2 + 12;
        Gfx.card(c, f, x3, top, c3, bh, "Add action", null);
        ui.button(c, f, "Add", Icons.item("command_block"), x3 + c3 - 6 - 48, top + 72, 48, 18, 1, () -> {
            String t = anyCmd.trim(); if (t.startsWith("/")) t = t.substring(1);
            if (t.isEmpty()) { Toasts.push("Type a command first.", Toasts.WARN); return; }
            ConfigStore.QA q = QuickActions.op(t.length() > 22 ? t.substring(0, 22) + "..." : t, "command_block", "tools:Any command", "command", t);
            QuickActions.list().add(q); ConfigStore.save(); sel = QuickActions.list().size() - 1; anyCmd = ""; host.rebuild();
            Toasts.push("Added /" + t + " to Quick Actions", Toasts.OK);
        });
        cat.render(ui, c, x3 + 6, top + 96, c3 - 12, bh - 102, entries.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            Entry e = entries.get(i);
            Operation op = e.kind().equals("op") ? Catalog.byId(e.ref()).orElse(null) : null;
            cc.drawItem(op != null ? Icons.forOp(op) : Icons.item(e.icon()), rx + 3, ry + 1);
            Gfx.fit(cc, f, e.label(), rx + 24, ry + 5, rw - 28, Theme.TEXT);
        }, i -> {
            Entry e = entries.get(i);
            ConfigStore.QA q = new ConfigStore.QA(); q.label = e.label(); q.kind = e.kind(); q.ref = e.ref(); q.icon = e.icon();
            if (e.kind().equals("op")) Catalog.byId(e.ref()).ifPresent(o -> { q.icon = ""; for (Operation.Param p : o.params()) q.args.put(p.name(), p.defaultValue()); });
            QuickActions.list().add(q); ConfigStore.save(); sel = QuickActions.list().size() - 1; host.rebuild();
            Toasts.push("Added " + q.label, Toasts.OK);
        });
    }

    private void move(List<ConfigStore.QA> l, int d) {
        int n = sel + d;
        if (l.isEmpty() || n < 0 || n >= l.size()) return;
        Collections.swap(l, sel, n); sel = n; ConfigStore.save(); host.rebuild();
    }

    @Override public boolean scrolled(double a) {
        if (ui.mx > x + c1 + c2 + 12) return cat.wheel(a, entries.size(), 100);
        if (ui.mx < x + c1) return mine.wheel(a, QuickActions.list().size(), 100);
        return false;
    }
}
