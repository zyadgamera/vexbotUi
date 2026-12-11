package dev.vexcontrol.ui;

import net.minecraft.client.gui.DrawContext;
import java.util.HashMap;
import java.util.Map;

/**
 * Unified sidebar icon set: 8x8 outline pixel art drawn at 2x (16 px), one line weight for every tab.
 * X = line, A = accent (gold when the tab is selected, plain neutral otherwise).
 */
public final class Glyphs {
    private static final Map<String, String[]> G = new HashMap<>();
    static {
        G.put("Home", new String[]{"...XX...", "..X..X..", ".X....X.", "XXXXXXXX", ".X....X.", ".X.AA.X.", ".X.AA.X.", ".XXXXXX."});
        G.put("Bots", new String[]{"...A....", "...X....", ".XXXXXX.", "X.A..A.X", "X......X", "X.XXXX.X", ".XXXXXX.", "........"});
        G.put("Weapons", new String[]{".....XXX", "....X..X", "...X..XX", "..X...XX", ".X....X.", "XA..XX..", "XA.X....", "XX......"});
        G.put("Control", new String[]{"........", ".XXXXXX.", "X.A....X", "XAAA.X.X", "X.A.X.XX", "X.....XX", ".XXXXXX.", "........"});
        G.put("Teams", new String[]{".XX..XX.", "X..XX..X", ".XX..XX.", "........", "XXXXXXXX", "X..AA..X", "X..AA..X", "XXXXXXXX"});
        G.put("SMP", new String[]{".XXXXXX.", "X..XX..X", "XXXXXXXX", "X..AA..X", "X..AA..X", "XXXXXXXX", "X..XX..X", ".XXXXXX."});
        G.put("Arena", new String[]{"X......X", ".X....X.", "..X..X..", "...AA...", "...AA...", "..X..X..", ".X....X.", "X......X"});
        G.put("Behaviour", new String[]{"..X..X..", ".XXXXXX.", "XXX..XXX", ".X.AA.X.", ".X.AA.X.", "XXX..XXX", ".XXXXXX.", "..X..X.."});
        G.put("Movement", new String[]{"...A....", "..AAA...", ".A.A.A..", "...X....", "...X....", "...X....", "........", "XXXXXXXX"});
        G.put("Appearance", new String[]{"XXX..XXX", "X..XX..X", "XX.XX.XX", ".X.AA.X.", ".X.AA.X.", ".X....X.", ".X....X.", ".XXXXXX."});
        G.put("Equipment", new String[]{".XXXXXX.", "X......X", "XXXXXXXX", "X..AA..X", "X..AA..X", "X......X", "X......X", "XXXXXXXX"});
        G.put("Keybinds", new String[]{"..XXX...", ".X...X..", ".X...X..", "..XXX...", "...X....", "...XA...", "...X....", "...XA..."});
        G.put("Presets", new String[]{"........", "A.XXXXXX", "........", "A.XXXXXX", "........", "A.XXXX..", "........", "A.XXXXXX"});
        G.put("Settings", new String[]{"..X..X..", "..X..X..", "XXXXXXXX", "..A..A..", "XXXXXXXX", "..X..X..", "..X..X..", "..X..X.."});
        G.put("Extensions", new String[]{".XXXXXX.", "X......X", "X..A...X", "X.AAA..X", "X..A...X", "X......X", ".XXXXXX.", "........"});
        G.put("Command Reference", new String[]{".XXXXXX.", "X.A....X", "X.XXXX.X", "X......X", "X.XXXX.X", "X......X", "XXXXXXXX", "........"});
        G.put("Recording & Tools", new String[]{"..XXX...", "XXXXXXXX", "X......X", "X..XX..X", "X.XAAX.X", "X..XX..X", "XXXXXXXX", "........"});
    }

    public static boolean has(String tab) { return G.containsKey(tab); }

    /** Draws a tab glyph (16x16). selected = gold accent + bright line, otherwise neutral grey; hover brightens. */
    public static void draw(DrawContext c, String tab, int x, int y, boolean selected, float hover) {
        String[] g = G.get(tab);
        if (g == null) return;
        int line = selected ? 0xFFFFFFFF : Gfx.lerp(0xFF9A9A9A, 0xFFE0E0E0, hover);
        int accent = selected ? 0xFFF0A93A : Gfx.lerp(0xFF7C7C7C, 0xFFC8C8C8, hover);
        for (int pass = 0; pass < 2; pass++)
            for (int r = 0; r < 8; r++) for (int q = 0; q < 8; q++) {
                char ch = g[r].charAt(q);
                if (ch == '.') continue;
                int px = x + q * 2 + (pass == 0 ? 1 : 0), py = y + r * 2 + (pass == 0 ? 1 : 0);
                c.fill(px, py, px + 2, py + 2, pass == 0 ? 0x66000000 : (ch == 'A' ? accent : line));
            }
    }
}
