package dev.vexcontrol.ui.pages;

import dev.vexcontrol.ui.*;
import net.minecraft.client.gui.DrawContext;

/** One Arena tab: fight someone, or manage the places (saved views, biomes, structures, caves) to fight in. */
public class ArenaHubPage extends Page {
    private static int mode = 0;
    private final ArenaPage fight = new ArenaPage();
    private final LocationsPage places = new LocationsPage();

    public static void showPlaces() { mode = 1; }
    private Page cur() { return mode == 0 ? fight : places; }
    @Override public int minHeight() { return 26 + Math.max(fight.minHeight(), places.minHeight()); }

    @Override protected void init() { cur().layout(host, ui, x, y + 26, w, h - 26); cur().initPage(); }

    @Override protected void draw(DrawContext c, int mx, int my) {
        var f = host.font();
        int bw = Math.max(110, Math.min(150, w / 4));
        ui.button(c, f, "Fight", Icons.item("iron_sword"), x, y, bw, 20, mode == 0 ? 2 : 0, () -> { mode = 0; host.rebuild(); });
        ui.button(c, f, "Places & biomes", Icons.item("filled_map"), x + bw + 6, y, bw + 20, 20, mode == 1 ? 2 : 0, () -> { mode = 1; host.rebuild(); });
        cur().renderPage(c, mx, my);
    }

    @Override public boolean scrolled(double a) { return cur().scrolled(a); }
    @Override public boolean keyPressed(int key) { return cur().keyPressed(key); }
}
