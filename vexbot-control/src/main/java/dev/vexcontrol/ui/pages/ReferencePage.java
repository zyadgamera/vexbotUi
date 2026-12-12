package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Operation;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

public class ReferencePage extends Page {
    private String query = ""; private int sel = 0; private final ListView lv = new ListView(30);
    private List<Operation> shown = new ArrayList<>(); private int listW;

    @Override protected void init() {
        String q = query.toLowerCase(Locale.ROOT);
        shown = Catalog.ops().stream().filter(o -> q.isEmpty() || (o.template() + o.label() + o.desc() + o.tab()).toLowerCase(Locale.ROOT).contains(q)).toList();
        listW = Math.max(220, w * 52 / 100);
        var s = field(x, y + 28, listW - 6, 18, "Search commands...", query, v -> { query = v; sel = 0; lv.scroll = 0; host.rebuild(); });
        if (!query.isEmpty()) host.setFocused(s);
        if (!shown.isEmpty()) {
            Operation o = shown.get(Math.min(sel, shown.size() - 1));
            int n = Math.min(6, o.params().size()), dx = x + listW + 8, dw = w - listW - 8;
            for (int i = 0; i < n; i++) {
                Operation.Param p = o.params().get(i); String key = o.id() + "/" + p.name();
                if (!vals.containsKey(key)) vals.put(key, defaultFor(p));
                field(dx + 12 + 90, y + h - 36 - (n - i) * 22, dw - 24 - 90, 18, p.name(), vals.get(key), v -> vals.put(key, v));
            }
        }
    }

    private static final Map<String, String> vals = new HashMap<>();
    private static String defaultFor(Operation.Param p) {
        String n = p.name().toLowerCase(Locale.ROOT);
        if (n.contains("player") || n.equals("name") || n.equals("target") || n.equals("username")) return Mc.selfName();
        if (n.equals("amount") || n.equals("count")) return p.def() != null && !p.def().isEmpty() ? p.def() : "1";
        return p.def() == null ? "" : p.def();
    }
    /** A complete sample command for an operation, used to test it against the server's command tree. */
    private static String sample(Operation o) {
        String t = o.template();
        String me = Mc.selfName();
        for (Operation.Param p : o.params()) {
            String v = p.defaultValue();
            if (v.isEmpty()) switch (p.type()) {
                case "team" -> v = VexState.teams.isEmpty() ? "red" : VexState.teams.keySet().iterator().next();
                case "bot" -> v = VexState.bots.isEmpty() ? "Bot" : VexState.bots.iterator().next();
                case "player" -> v = me.isEmpty() ? "Steve" : me;
                case "pos" -> v = "~ ~ ~";
                case "int", "number" -> v = "1";
                case "choice" -> v = p.choices() == null || p.choices().isEmpty() ? "x" : p.choices().get(0);
                default -> v = "x";
            }
            t = t.replace("{" + p.name() + "}", v);
        }
        return t.trim();
    }

    /** Tests every command form against the server and lists the ones it says are incomplete or unknown. */
    private static void checkAll() {
        int ok = 0, bad = 0, skipped = 0;
        for (Operation o : Catalog.ops()) {
            String cmd = sample(o);
            if (cmd.contains("{")) { skipped++; continue; }
            String why = dev.vexcontrol.vex.Suggest.check(cmd);
            if (why == null) ok++; else { bad++; if (bad <= 40) Mc.chat("[Control Center] " + o.label() + " (/" + cmd + "): " + why); }
        }
        Toasts.push("Checked: " + ok + " fine, " + bad + " problems" + (bad > 0 ? " (listed in chat)" : "") + ", " + skipped + " skipped.", bad > 0 ? Toasts.WARN : Toasts.OK);
    }

    private static String build(Operation o) {
        String t = o.template();
        for (Operation.Param p : o.params()) { String v = vals.getOrDefault(o.id() + "/" + p.name(), "").trim(); t = t.replace("{" + p.name() + "}", v); }
        return t.trim();
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        ui.button(c, f, "Check all commands on this server", Icons.item("command_block"), x + w - 240, y + 4, 236, 18, 0, ReferencePage::checkAll);
        title(c, "Command Reference", Catalog.ops().size() + " command forms and " + Catalog.settings().size() + " settings known for VexBot 3.3.0");
        lv.render(ui, c, x, y + 52, listW, h - 52, shown.size(), sel, (cc, i, rx, ry, rw, rh, s, hv) -> {
            Operation o = shown.get(i);
            cc.drawItem(Icons.forOp(o), rx + 8, ry + (rh - 16) / 2);
            Gfx.fit(cc, f, "/" + o.template().replace("{", "<").replace("}", ">"), rx + 30, ry + 5, rw - 36, Theme.ACCENT_HI);
            Gfx.fit(cc, f, o.label() + "  -  " + o.desc(), rx + 30, ry + 17, rw - 36, Theme.MUTED);
        }, i -> { sel = i; host.rebuild(); });
        int dx = x + listW + 8, dw = w - listW - 8;
        Gfx.rrB(c, dx, y + 28, dw, h - 28, 6, Theme.CARD, Theme.BORDER);
        if (shown.isEmpty()) return;
        Operation o = shown.get(Math.min(sel, shown.size() - 1));
        Gfx.textS(c, f, o.label(), dx + 12, y + 38, Theme.TEXT);
        int ty = y + 52;
        for (String l : Gfx.wrap(f, o.desc(), dw - 24)) { Gfx.text(c, f, l, dx + 12, ty, Theme.MUTED); ty += 10; }
        ty += 6;
        for (String l : Gfx.wrap(f, "/" + o.template().replace("{", "<").replace("}", ">"), dw - 24)) { Gfx.text(c, f, l, dx + 12, ty, Theme.ACCENT_HI); ty += 10; }
        ty += 6;
        Gfx.text(c, f, "Page: " + o.tab() + (o.advanced() ? "  (Advanced)" : ""), dx + 12, ty, Theme.MUTED); ty += 12;
        int n = Math.min(6, o.params().size());
        for (int i = 0; i < n; i++) { Operation.Param p = o.params().get(i); Gfx.fit(c, f, p.name(), dx + 12, y + h - 36 - (n - i) * 22 + 5, 82, Theme.TEXT); }
        String full = build(o);
        Gfx.fit(c, f, "Will run: /" + full, dx + 12, y + h - 62 - n * 22 + 22 - 22, dw - 24, Theme.ACCENT_HI);
        int bw = Math.min(150, (dw - 30) / 2);
        ui.button(c, f, "Run", Icons.item("command_block"), dx + 12, y + h - 30, bw, 22, 1, () -> { String cmd = build(o); if (cmd.contains("{")) { Toasts.push("Fill in every field first.", Toasts.WARN); return; } dev.vexcontrol.vex.VexLink.runUi(cmd); });
        ui.button(c, f, "Copy", Icons.item("paper"), dx + 18 + bw, y + h - 30, bw, 22, 0, () -> Mc.copy("/" + build(o)));
    }

    @Override public boolean scrolled(double a) { return lv.wheel(a, shown.size(), h - 52); }
}
