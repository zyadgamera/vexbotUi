package dev.vexcontrol.ui.pages;

import dev.vexcontrol.ui.*;
import net.minecraft.client.gui.DrawContext;

/** Teams tab: manage teams, or set up a team-versus-team fight. */
public class TeamsHubPage extends Page {
    private static int mode = 0;
    private final TeamsPage teams = new TeamsPage();

    private Page cur() { return teams; }
    @Override public int minHeight() { return 26 + teams.minHeight(); }

    @Override protected void init() { cur().layout(host, ui, x, y + 26, w, h - 26); cur().initPage(); }

    @Override protected void draw(DrawContext c, int mx, int my) {
        var f = host.font();
        ui.button(c, f, "Team fight (in Arena)", Icons.item("iron_sword"), x + w - 150, y, 150, 20, 0, () -> { ArenaHubPage.showTeamFight(); host.openTab("Arena"); });
        cur().renderPage(c, mx, my);
    }

    @Override public boolean scrolled(double a) { return cur().scrolled(a); }
}
