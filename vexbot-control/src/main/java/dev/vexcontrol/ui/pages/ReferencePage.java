package dev.vexcontrol.ui.pages;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Operation;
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
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Command Reference", Catalog.ops().size() + " command forms and " + Catalog.settings().size() + " settings known for VexBot 3.2.34");
        lv.render(ui, c, x, y + 52, listW, h - 52, shown.size(), sel, (cc, i, rx, ry, rw, rh, s, hv) -> {
            Operation o = shown.get(i);
            cc.drawItem(Icons.forOp(o), rx + 8, ry + (rh - 16) / 2);
            Gfx.fit(cc, f, "/" + o.template().replace("{", "<").replace("}", ">"), rx + 30, ry + 5, rw - 36, Theme.ACCENT_HI);
            Gfx.fit(cc, f, o.label() + "  -  " + o.desc(), rx + 30, ry + 17, rw - 36, Theme.MUTED);
        }, i -> sel = i);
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
        for (Operation.Param p : o.params()) { Gfx.text(c, f, "<" + p.name() + "> : " + p.type(), dx + 12, ty, Theme.TEXT); ty += 10; }
        ui.button(c, f, "Copy command", Icons.item("paper"), dx + 12, y + h - 30, Math.min(150, dw - 24), 22, 1, () -> Mc.copy("/" + o.template().replace("{", "<").replace("}", ">")));
    }

    @Override public boolean scrolled(double a) { return lv.wheel(a, shown.size(), h - 52); }
}
