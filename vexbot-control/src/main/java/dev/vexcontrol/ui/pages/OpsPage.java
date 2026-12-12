package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.keys.Binding;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Operation;
import dev.vexcontrol.vex.VexLink;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;

import java.util.*;

/** List of VexBot actions on the left, run/configure panel on the right. */
public class OpsPage extends Page {
    private final String tab, name, sub;
    private String query = "", selId = "";
    private final ListView lv = new ListView(32);
    private List<Operation> shown = new ArrayList<>();
    private final Map<String, String> cur = new HashMap<>();
    private int listW;

    public OpsPage(String tab, String name, String sub) { this.tab = tab; this.name = name; this.sub = sub; }
    public void select(String id) { selId = id; }

    private Operation sel() { for (Operation o : shown) if (o.id().equals(selId)) return o; return shown.isEmpty() ? null : shown.get(0); }

    @Override protected void init() {
        fieldHooks.clear();
        String q = query.toLowerCase(Locale.ROOT);
        shown = new ArrayList<>();
        List<Operation> all = new ArrayList<>(); for (String tb : tab.split(",")) all.addAll(Catalog.opsFor(tb));
        for (Operation o : all) {
            if (o.advanced() && !ConfigStore.data.advanced) continue;
            if (!q.isEmpty() && !(o.label() + " " + o.desc()).toLowerCase(Locale.ROOT).contains(q)) continue;
            shown.add(o);
        }
        listW = Math.max(200, w * 42 / 100);
        TextFieldWidget s = field(x, y + 28, listW - 6, 18, "Search " + name.toLowerCase() + "...", query, v -> { query = v; lv.scroll = 0; host.rebuild(); });
        if (!query.isEmpty()) host.setFocused(s);
        Operation op = sel();
        cur.clear();
        if (op == null) return;
        int dx = x + listW + 8, dw = w - listW - 8, fy = y + 28 + 76;
        for (Operation.Param p : op.params()) {
            String key = op.id() + "/" + p.name();
            String init = ConfigStore.data.lastArgs.getOrDefault(key, p.defaultValue());
            cur.put(p.name(), init);
            List<String> sug = ParamRow.suggestions(p);
            int fw = dw - 20 - (sug.isEmpty() ? 0 : 22);
            TextFieldWidget tf = field(dx + 10, fy + 10, fw, 18, p.name(), init, v -> { cur.put(p.name(), v); ConfigStore.data.lastArgs.put(key, v); });
            fieldHooks.add(new Object[]{tf, p, dx + 10 + fw + 4, fy + 10});
            fy += 36;
        }
    }

    private final List<Object[]> fieldHooks = new ArrayList<>();

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, name, sub + (ConfigStore.data.advanced ? "  -  Advanced mode" : "  -  Basic mode (switch to Advanced in Settings for more)"));
        Operation op = sel();
        int visH = h - 52;
        lv.render(ui, c, x, y + 52, listW, visH, shown.size(), op == null ? -1 : shown.indexOf(op), (cc, i, rx, ry, rw, rh, selRow, hov) -> {
            Operation o = shown.get(i);
            cc.drawItem(Icons.forOp(o), rx + 8, ry + (rh - 16) / 2);
            Gfx.textS(cc, f, o.label(), rx + 30, ry + 5, Theme.TEXT);
            Gfx.fit(cc, f, o.desc(), rx + 30, ry + 17, rw - 36, Theme.MUTED);
            if (o.advanced()) Gfx.fit(cc, f, "ADV", rx + rw - 26, ry + 5, 24, Theme.WARN);
        }, i -> { selId = shown.get(i).id(); host.rebuild(); });
        int dx = x + listW + 8, dw = w - listW - 8;
        Gfx.rrB(c, dx, y + 28, dw, h - 28, 6, Theme.CARD, Theme.BORDER);
        if (op == null) { Gfx.text(c, f, "Nothing matches. Clear the search or enable Advanced mode.", dx + 12, y + 44, Theme.MUTED); return; }
        c.drawItem(Icons.forOp(op), dx + 10, y + 36);
        Gfx.textS(c, f, op.label(), dx + 32, y + 36, Theme.TEXT);
        int ty = y + 48;
        for (String line : Gfx.wrap(f, op.desc(), dw - 24)) { Gfx.text(c, f, line, dx + 12, ty, Theme.MUTED); ty += 10; }
        Gfx.fit(c, f, "/" + op.template().replace("{", "<").replace("}", ">"), dx + 12, y + 28 + 64, dw - 24, Theme.ACCENT_HI);
        int fy = y + 28 + 76;
        for (Operation.Param p : op.params()) { Gfx.text(c, f, p.name() + (p.type().equals("player") ? "  (type 'me' for yourself)" : ""), dx + 12, fy, Theme.MUTED); fy += 36; }
        for (Object[] hook : fieldHooks) {
            TextFieldWidget tf = (TextFieldWidget) hook[0]; Operation.Param p = (Operation.Param) hook[1];
            int bx = (int) hook[2], by = (int) hook[3];
            if (!op.params().contains(p)) continue;
            List<String> sug = ParamRow.suggestions(p);
            if (!sug.isEmpty()) {
                int[] idx = {-1};
                ui.button(c, f, "v", null, bx, by, 18, 18, 0, () -> { List<String> now = ParamRow.suggestions(p); if (now.isEmpty()) return; int i = Math.max(-1, now.indexOf(tf.getText())); tf.setText(now.get((i + 1) % now.size())); });
            }
        }
        String built = VexLink.build(op, cur);
        int by = Math.min(y + h - 62, fy + 6);
        Gfx.fit(c, f, built == null ? "Fill in every field to run this." : "Will send: /" + built, dx + 12, by, dw - 24, built == null ? Theme.WARN : Theme.OK);
        int bw = (dw - 44) / 4;
        ui.button(c, f, "Run", Icons.item("lime_dye"), dx + 12, by + 14, bw, 22, 1, () -> VexLink.run(op, cur));
        ui.button(c, f, "Bind key", Icons.item("lever"), dx + 16 + bw, by + 14, bw, 22, 0, () -> {
            Binding b = new Binding(); b.actionId = op.id(); b.args = new HashMap<>(cur);
            ConfigStore.bindings().add(b); ConfigStore.save(); KeybindsPage.select(ConfigStore.bindings().size() - 1); host.openTab("Keybinds");
        });
        ui.button(c, f, "Quick action", Icons.item("nether_star"), dx + 20 + bw * 2, by + 14, bw, 22, 0, () -> {
            if (built == null) { Toasts.push("Fill in every field first.", Toasts.WARN); return; }
            ConfigStore.QA q = new ConfigStore.QA(); q.label = op.label(); q.kind = "op"; q.ref = op.id(); q.icon = ""; q.args = new HashMap<>(cur);
            dev.vexcontrol.vex.QuickActions.list().add(q); ConfigStore.save(); Toasts.push("Added to Quick Actions on Home.", Toasts.OK);
        });
        ui.button(c, f, "Copy", Icons.item("paper"), dx + 24 + bw * 3, by + 14, bw, 22, 0, () -> { if (built != null) Mc.copy("/" + built); });
    }

    @Override public boolean scrolled(double a) { return lv.wheel(a, shown.size(), h - 52); }
}
