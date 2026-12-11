package dev.vexcontrol.ui;

import net.minecraft.client.gui.DrawContext;
import java.util.HashMap;
import java.util.Map;

/** Pixel-art 8x8 glyphs (drawn at 2x) for the sidebar: a flat Minecraft-style icon set that follows the theme colours. */
public final class Glyphs {
    private static final Map<String, String[]> G = new HashMap<>();
    static {
        G.put("Home", new String[]{"...XX...", "..XXXX..", ".XXXXXX.", "XXXXXXXX", ".XX..XX.", ".XX..XX.", ".XX..XX.", ".XXXXXX."});
        G.put("Bots", new String[]{"...XX...", "XXXXXXXX", "X.XXXX.X", "X.XXXX.X", "XXXXXXXX", "X..XX..X", "XXXXXXXX", ".X....X."});
        G.put("Control", new String[]{"..XXXX..", ".XXXXXX.", "XXX..XXX", "X.X..X.X", "XXXXXXXX", "XX.XX.XX", ".XXXXXX.", "..XXXX.."});
        G.put("Teams", new String[]{".XX..XX.", ".XX..XX.", "XXXXXXXX", "XXXXXXXX", "X.XXXX.X", "..X..X..", "..X..X..", ".XX..XX."});
        G.put("SMP", new String[]{"..XXXX..", ".X.XX.X.", "X.XXXX.X", "XXXXXXXX", "XXXXXXXX", "X.XXXX.X", ".X.XX.X.", "..XXXX.."});
        G.put("Arena", new String[]{"X......X", ".X....X.", "..X..X..", "...XX...", "..XXXX..", ".XX..XX.", "XX....XX", "X......X"});
        G.put("Behaviour", new String[]{"...XX...", ".X.XX.X.", "..XXXX..", "XXX..XXX", "XXX..XXX", "..XXXX..", ".X.XX.X.", "...XX..."});
        G.put("Movement", new String[]{"...XX...", "..XXXX..", ".XXXXXX.", "...XX...", "...XX...", "XXXXXX..", "XXXXXXXX", "........"});
        G.put("Appearance", new String[]{"XX.XX.XX", "XXXXXXXX", ".XXXXXX.", "..XXXX..", "..XXXX..", "..XXXX..", "..XXXX..", "..XXXX.."});
        G.put("Equipment", new String[]{"........", ".XXXXXX.", "XXXXXXXX", "X......X", "XXXXXXXX", "X..XX..X", "X..XX..X", "XXXXXXXX"});
        G.put("Keybinds", new String[]{"XXXXXXXX", "X......X", "X.XXXX.X", "X.X..X.X", "X.XXXX.X", "X......X", "XXXXXXXX", "........"});
        G.put("Presets", new String[]{"X.XXXXXX", "........", "X.XXXXXX", "........", "X.XXXX..", "........", "X.XXXXXX", "........"});
        G.put("Settings", new String[]{"..X..X..", "..X..X..", "XXXXXXXX", "..X..X..", "XXXXXXXX", "..X..X..", "..X..X..", "..X..X.."});
        G.put("Extensions", new String[]{"...XX...", "...XX...", "XXXXXXXX", "XXXXXXXX", "...XX...", "...XX...", ".XXXXXX.", ".XXXXXX."});
        G.put("Command Reference", new String[]{".XXXXXX.", "XX.....X", "X.XXXX.X", "X......X", "X.XXXX.X", "X......X", "XXXXXXXX", ".XXXXXX."});
        G.put("Recording & Tools", new String[]{"...XXXXX", "..XXXXXX", "..XXXX..", "..XXX...", ".XXX....", "XXX.....", "XX......", "X......."});
    }

    public static boolean has(String tab) { return G.containsKey(tab); }

    /** Draws the glyph for a tab at (x,y), 16x16 px. */
    public static void draw(DrawContext c, String tab, int x, int y, int color) {
        String[] g = G.get(tab);
        if (g == null) return;
        int shadow = 0x66000000;
        for (int pass = 0; pass < 2; pass++)
            for (int r = 0; r < 8; r++) for (int q = 0; q < 8; q++)
                if (g[r].charAt(q) == 'X') {
                    int px = x + q * 2 + (pass == 0 ? 1 : 0), py = y + r * 2 + (pass == 0 ? 1 : 0);
                    c.fill(px, py, px + 2, py + 2, pass == 0 ? shadow : color);
                }
    }
}
