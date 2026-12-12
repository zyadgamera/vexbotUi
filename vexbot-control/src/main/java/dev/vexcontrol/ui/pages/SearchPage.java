package dev.vexcontrol.ui.pages;

import dev.vexcontrol.ui.*;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Operation;
import dev.vexcontrol.vex.SettingDef;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

/** Header search: matches every action and setting. */
public class SearchPage extends Page {
    private final String q; private final List<Object> results = new ArrayList<>(); private final ListView lv = new ListView(30);
    public SearchPage(String q) { this.q = q; }

    @Override protected void init() {
        String s = q.toLowerCase(Locale.ROOT);
        for (Operation o : Catalog.ops()) if ((o.label() + " " + o.desc() + " " + o.template()).toLowerCase(Locale.ROOT).contains(s)) results.add(o);
        for (SettingDef d : Catalog.settings()) if ((d.key() + " " + d.desc()).toLowerCase(Locale.ROOT).contains(s)) results.add(d);
    }

    @Override protected void draw(DrawContext c, int mx, int my) {
        TextRenderer f = host.font();
        title(c, "Search", results.size() + " results for \"" + q + "\"");
        lv.render(ui, c, x, y + 28, w, h - 28, results.size(), -1, (cc, i, rx, ry, rw, rh, s, hv) -> {
            Object r = results.get(i);
            if (r instanceof Operation o) {
                cc.drawItem(Icons.forOp(o), rx + 8, ry + (rh - 16) / 2);
                Gfx.textS(cc, f, o.label(), rx + 30, ry + 5, Theme.TEXT);
                Gfx.fit(cc, f, "Action in " + o.tab() + " - " + o.desc(), rx + 30, ry + 17, rw - 36, Theme.MUTED);
            } else if (r instanceof SettingDef d) {
                cc.drawItem(Icons.item("repeater"), rx + 8, ry + (rh - 16) / 2);
                Gfx.textS(cc, f, d.key(), rx + 30, ry + 5, Theme.TEXT);
                Gfx.fit(cc, f, "Setting - " + d.desc(), rx + 30, ry + 17, rw - 36, Theme.MUTED);
            }
        }, i -> {
            Object r = results.get(i);
            if (r instanceof Operation o) {
                String tab = switch (o.tab()) { case "bots" -> "Bots"; case "teams" -> "Teams"; case "behaviour" -> "Behaviour"; case "movement" -> "Movement";
                    case "appearance" -> "Appearance"; case "equipment" -> "Equipment"; case "tactics" -> "Tactics"; case "null" -> "Null"; default -> "More"; };
                host.openTab(tab);
            } else if (r instanceof SettingDef d) { host.openTab("Settings"); }
        });
    }
    @Override public boolean scrolled(double a) { return lv.wheel(a, results.size(), h - 28); }
}
