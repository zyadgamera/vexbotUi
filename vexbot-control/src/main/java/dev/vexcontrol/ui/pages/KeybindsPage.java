package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.keys.Binding;
import dev.vexcontrol.keys.KeybindManager;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Operation;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/** Universal keybind editor: any action, any target, any key, any mode. Nothing hardcoded. */
public class KeybindsPage extends Page {
    private static int selected = -1;
    private static boolean capturing = false;
    private String query = "", filter = "All", actionFilter = "";
    private final ListView lv = new ListView(26);
    private int listW;
    private final List<Object[]> hooks = new ArrayList<>();

    public static void select(int i) { selected = i; capturing = false; }
    private Binding sel() { var l = ConfigStore.bindings(); return selected >= 0 && selected < l.size() ? l.get(selected) : null; }
    private List<Integer> shownIdx() {
        List<Integer> out = new ArrayList<>(); var l = ConfigStore.bindings(); String q = query.toLowerCase(Locale.ROOT);
        for (int i = 0; i < l.size(); i++) {
            Binding b = l.get(i); Operation op = Catalog.byId(b.actionId).orElse(null);
            String label = op == null ? "" : op.label() + KeybindManager.describeTarget(b);
            if (!q.isEmpty() && !label.toLowerCase(Locale.ROOT).contains(q)) continue;
            if (filter.equals("Unassigned") && b.key >= 0) continue;
            if (filter.equals("Conflicts") && !KeybindManager.hasConflict(b)) continue;
            out.add(i);
        }
        return out;
    }

    @Override protected void init() {
        hooks.clear();
        listW = Math.max(240, w * 56 / 100);
        var s = field(x, y + 54, listW - 6, 18, "Search keybinds...", query, v -> { query = v; lv.scroll = 0; host.rebuild(); });
        if (!query.isEmpty()) host.setFocused(s);
        Binding b = sel(); if (b == null || etab != 1) return;
        Operation op = Catalog.byId(b.actionId).orElse(null);
        int dx = x + listW + 8, dw = w - listW - 8;
        field(dx + 10, y + 28 + 58, dw - 20, 18, "Filter actions (type a word)...", actionFilter, v -> { actionFilter = v; actionLv.scroll = 0; host.rebuild(); });
        if (op != null) {
            int np = Math.min(3, op.params().size()), fy = y + h - np * 34 - 6;
            for (int i = 0; i < np; i++) {
                Operation.Param p = op.params().get(i);
                List<String> sug = ParamRow.suggestions(p);
                int fw = dw - 20 - (sug.isEmpty() ? 0 : 22);
                var tf = field(dx + 10, fy + 10, fw, 18, p.name(), b.args.getOrDefault(p.name(), ""), v -> { b.args.put(p.name(), v); ConfigStore.save(); });
                hooks.add(new Object[]{tf, p, dx + 10 + fw + 4, fy + 10});
                fy += 34;
            }
        }
    }

    private static int etab = 0;
    private final ListView actionLv = new ListView(22);
    private List<Operation> pool() {
        String q = actionFilter.toLowerCase(Locale.ROOT);
        return Catalog.ops().stream().filter(o -> q.isBlank() || (o.label() + " " + o.template()).toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Keybinds", "Pick a row, then set its key (1) and what it runs (2). Red = key used twice.");
        int cx = x + listW - 6;
        String[] chips = {"All", "Unassigned", "Conflicts"}; int cw = 70;
        for (int i = 2; i >= 0; i--) { String n = chips[i]; cx -= cw + 4; ui.button(c, f, n, null, cx, y + 2, cw, 18, n.equals(filter) ? 2 : 0, () -> { filter = n; lv.scroll = 0; host.rebuild(); }); }
        int bx = x; int[] ws = {108, 40, 52, 76, 64};
        String[] labels = {"Profile: " + ConfigStore.data.activeProfile, "New", "Delete", "+ New key", "Clear all"};
        Runnable[] acts = {
            () -> { List<String> k = new ArrayList<>(ConfigStore.data.profiles.keySet()); ConfigStore.data.activeProfile = k.get((k.indexOf(ConfigStore.data.activeProfile) + 1) % k.size()); selected = -1; ConfigStore.save(); host.rebuild(); },
            () -> { String n = "Profile " + (ConfigStore.data.profiles.size() + 1); ConfigStore.data.profiles.put(n, new ArrayList<>()); ConfigStore.data.activeProfile = n; selected = -1; ConfigStore.save(); host.rebuild(); },
            () -> { if (ConfigStore.data.profiles.size() > 1) { ConfigStore.data.profiles.remove(ConfigStore.data.activeProfile); ConfigStore.data.activeProfile = ConfigStore.data.profiles.keySet().iterator().next(); selected = -1; ConfigStore.save(); host.rebuild(); } },
            () -> { Binding nb = new Binding(); nb.actionId = Catalog.ops().get(0).id(); ConfigStore.bindings().add(nb); selected = ConfigStore.bindings().size() - 1; ConfigStore.save(); host.rebuild(); },
            () -> { ConfigStore.bindings().clear(); selected = -1; ConfigStore.save(); host.rebuild(); }};
        for (int i = 0; i < ws.length; i++) { ui.button(c, f, labels[i], i == 3 ? Icons.item("lever") : null, bx, y + 26, ws[i], 20, i == 3 ? 1 : 0, acts[i]); bx += ws[i] + 4; }
        // table header
        Gfx.text(c, f, "Action", x + 32, y + 78, Theme.MUTED); Gfx.text(c, f, "Key", x + listW - 150, y + 78, Theme.MUTED);
        Gfx.text(c, f, "Mode", x + listW - 106, y + 78, Theme.MUTED); Gfx.text(c, f, "Status", x + listW - 58, y + 78, Theme.MUTED);
        List<Integer> idx = shownIdx();
        lv.render(ui, c, x, y + 90, listW, h - 90, idx.size(), idx.indexOf(selected), (cc, i, rx, ry, rw, rh, s, hv) -> {
            Binding b = ConfigStore.bindings().get(idx.get(i)); Operation op = Catalog.byId(b.actionId).orElse(null);
            if (op != null) cc.drawItem(Icons.forOp(op), rx + 6, ry + (rh - 16) / 2);
            Gfx.fit(cc, f, op == null ? "(unknown)" : op.label() + KeybindManager.describeTarget(b), rx + 28, ry + 8, rw - 190, Theme.TEXT);
            Gfx.rrB(cc, rx + rw - 150, ry + 4, 34, rh - 8, 4, Theme.INPUT, Theme.BORDER);
            Gfx.center(cc, f, b.key < 0 ? "-" : Mc.keyName(b.key), rx + rw - 133, ry + 8, Theme.TEXT, false);
            Gfx.text(cc, f, b.mode.name().charAt(0) + b.mode.name().substring(1).toLowerCase(), rx + rw - 106, ry + 8, Theme.MUTED);
            boolean cf = KeybindManager.hasConflict(b);
            Gfx.dot(cc, rx + rw - 58, ry + 9, 6, !b.enabled ? Theme.MUTED : cf ? Theme.BAD : Theme.OK);
            Gfx.text(cc, f, !b.enabled ? "Off" : cf ? "Conflict" : "On", rx + rw - 48, ry + 8, !b.enabled ? Theme.MUTED : cf ? Theme.BAD : Theme.OK);
        }, i -> { selected = idx.get(i); capturing = false; host.rebuild(); });
        // editor
        int dx = x + listW + 8, dw = w - listW - 8;
        Gfx.rrB(c, dx, y + 28, dw, h - 28, 6, Theme.CARD, Theme.BORDER);
        Binding b = sel();
        if (b == null) { Gfx.fit(c, f, "Select a keybind, or press + Add.", dx + 12, y + 44, dw - 24, Theme.MUTED); return; }
        Operation op = Catalog.byId(b.actionId).orElse(null);
        if (op != null) { c.drawItem(Icons.forOp(op), dx + 10, y + 34); Gfx.textS(c, f, f.trimToWidth(op.label(), dw - 50), dx + 32, y + 38, Theme.TEXT); }
        int tw = (dw - 24) / 2;
        ui.button(c, f, "1  Key & mode", Icons.item("lever"), dx + 8, y + 28 + 24, tw, 20, etab == 0 ? 2 : 0, () -> { etab = 0; host.rebuild(); });
        ui.button(c, f, "2  Action & target", Icons.item("compass"), dx + 12 + tw, y + 28 + 24, tw, 20, etab == 1 ? 2 : 0, () -> { etab = 1; host.rebuild(); });
        if (etab == 1) {
            Gfx.text(c, f, "Click the action this key should run:", dx + 12, y + 28 + 52 - 0 - 0, Theme.MUTED);
            List<Operation> pool = pool();
            int np = op == null ? 0 : Math.min(3, op.params().size());
            int ltop = y + 28 + 82, lh = y + h - np * 34 - 10 - ltop;
            actionLv.render(ui, c, dx + 6, ltop, dw - 12, Math.max(40, lh), pool.size(), -1, (cc, i, rx, ry, rw, rh, sl, hv) -> {
                Operation o = pool.get(i); boolean cur = o.id().equals(b.actionId);
                cc.drawItem(Icons.forOp(o), rx + 3, ry + (rh - 16) / 2);
                Gfx.fit(cc, f, o.label(), rx + 24, ry + (rh - 8) / 2, rw - 30, cur ? Theme.ACCENT_HI : Theme.TEXT);
            }, i -> {
                Operation nx = pool.get(i);
                b.actionId = nx.id(); b.args = new HashMap<>(); b.active = false;
                if (!KeybindManager.supportsToggleOrHold(nx)) b.mode = Binding.Mode.PRESS;
                ConfigStore.save(); host.rebuild();
            });
            if (op != null) { int fy = y + h - np * 34 - 6; for (int i = 0; i < np; i++) { Gfx.text(c, f, "Target: " + op.params().get(i).name(), dx + 12, fy, Theme.MUTED); fy += 34; } }
            for (Object[] hk : hooks) {
                var tf = (TextFieldWidget) hk[0]; Operation.Param p = (Operation.Param) hk[1]; int hx = (int) hk[2], hy = (int) hk[3];
                if (op == null || !op.params().contains(p) || ParamRow.suggestions(p).isEmpty()) continue;
                ui.button(c, f, "v", null, hx, hy, 18, 18, 0, () -> { List<String> now = ParamRow.suggestions(p); if (now.isEmpty()) return; int i = now.indexOf(tf.getText()); tf.setText(now.get((i + 1) % now.size())); });
            }
            return;
        }
        int by = y + 28 + 56, bw = dw - 24;
        String keyLabel = capturing ? "Now press any key...   (Esc cancels)" : "Key: " + (b.key < 0 ? "none yet" : Mc.keyName(b.key)) + "   - click, then press a key";
        ui.button(c, f, keyLabel, Icons.item("lever"), dx + 12, by, bw, 24, capturing ? 1 : 0, () -> capturing = true);
        boolean modes = op != null && KeybindManager.supportsToggleOrHold(op);
        String mname = switch (b.mode) { case PRESS -> "Press: runs once when you press the key"; case TOGGLE -> "Toggle: press to start, press again to stop"; default -> "Hold: runs while the key is held"; };
        ui.button(c, f, modes ? mname : "Press: runs once (this action has no stop)", Icons.item("comparator"), dx + 12, by + 30, bw, 22, 0, () -> {
            if (!modes) return; Binding.Mode[] m = Binding.Mode.values(); b.mode = m[(b.mode.ordinal() + 1) % m.length]; b.active = false; ConfigStore.save();
        });
        int hw = (bw - 4) / 2;
        ui.button(c, f, b.enabled ? "Enabled (click to turn off)" : "Disabled (click to turn on)", Icons.item(b.enabled ? "lime_dye" : "gray_dye"), dx + 12, by + 58, bw, 20, 0, () -> { b.enabled = !b.enabled; ConfigStore.save(); });
        ui.button(c, f, "Clear key", null, dx + 12, by + 82, hw, 20, 0, () -> { b.key = -1; b.active = false; ConfigStore.save(); });
        ui.button(c, f, "Delete keybind", Icons.item("barrier"), dx + 16 + hw, by + 82, hw, 20, 0, () -> { ConfigStore.bindings().remove(b); selected = -1; ConfigStore.save(); host.rebuild(); });
        List<String> conf = KeybindManager.conflictsFor(b);
        int cy = by + 112;
        if (!conf.isEmpty()) { Gfx.textS(c, f, "Same key is also used by:", dx + 12, cy, Theme.BAD); for (String s2 : conf) { cy += 11; Gfx.fit(c, f, s2, dx + 12, cy, dw - 24, Theme.WARN); } }
        else if (b.key >= 0) Gfx.text(c, f, "No conflicts.", dx + 12, cy, Theme.OK);
        if (op != null) Gfx.fit(c, f, "Runs: " + op.template(), dx + 12, y + h - 14, dw - 24, Theme.MUTED);
    }

    @Override public boolean keyPressed(int key) {
        Binding b = sel();
        if (capturing && b != null) {
            capturing = false;
            if (key != GLFW.GLFW_KEY_ESCAPE) { b.key = key; b.active = false; ConfigStore.save(); }
            return true;
        }
        return false;
    }

    @Override public boolean scrolled(double a) { if (etab == 1 && ui.mx > x + listW) return actionLv.wheel(a, pool().size(), 160); return lv.wheel(a, shownIdx().size(), h - 90); }
}
