package dev.vexcontrol.ui.pages;

import dev.vexcontrol.ui.*;
import net.minecraft.client.gui.DrawContext;

/** Teams tab: manage teams, or set up a team-versus-team fight. */
public class TeamsHubPage extends Page {
    private static int mode = 0;
    private final TeamsPage teams = new TeamsPage();
    private final TeamFightPage fight = new TeamFightPage();

    private Page cur() { return mode == 0 ? teams : fight; }
    @Override public int minHeight() { return 26 + Math.max(teams.minHeight(), fight.minHeight()); }

    @Override protected void init() { cur().layout(host, ui, x, y + 26, w, h - 26); cur().initPage(); }

    @Override protected void draw(DrawContext c, int mx, int my) {
        var f = host.font();
        int bw = Math.max(110, Math.min(150, w / 4));
        ui.button(c, f, "Manage teams", Icons.item("white_banner"), x, y, bw, 20, mode == 0 ? 2 : 0, () -> { mode = 0; host.rebuild(); });
        ui.button(c, f, "Team fight", Icons.item("iron_sword"), x + bw + 6, y, bw, 20, mode == 1 ? 2 : 0, () -> { mode = 1; host.rebuild(); });
        cur().renderPage(c, mx, my);
    }

    @Override public boolean scrolled(double a) { return cur().scrolled(a); }
}
