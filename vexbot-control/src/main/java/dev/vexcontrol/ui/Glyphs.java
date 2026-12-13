package dev.vexcontrol.ui;

import net.minecraft.client.gui.DrawContext;
import java.util.HashMap;
import java.util.Map;

/**
 * Sidebar icons in the Minecraft item style: 16x16 coloured pixel art with a black outline and light shading
 * (like the hardcore hearts). Each tab has its own sprite. Idle tabs are slightly dimmed, hover brightens,
 * the selected tab is full colour with a gold underline.
 */
public final class Glyphs {
    private static final Map<String, String[]> G = new HashMap<>();
    private static final String KEYS = "kwgGdrRoyYbBclLpPnNsSm";
    private static final int[] COL = {0x000000, 0xFFFFFF, 0xC6C6C6, 0x8B8B8B, 0x555555, 0xDE3030, 0x8C1414, 0xF08C28, 0xFFE146, 0xD6A01E,
        0x4678E6, 0x1E328C, 0x5AE1EB, 0x82E13C, 0x3C8C28, 0xAA5ADC, 0x642896, 0x966437, 0x5A3A1E, 0xF0BE96, 0xC88C64, 0xFF78AA};
    static {
        G.put("Home", new String[]{"................", ".......kk.k.....", "......krrkgk....", ".....krrrrGGk...", "....krrrrrGGk...", "...krrrrrrrrk...", "..krrrrrrrrrrk..", ".krrrrrrrrrrrrk.", ".kRRRRRRRRRRRRk.", "..kSSSSSSSSSSk..", "..knccnNNNncck..", "..knccnNNNncck..", "..knnnnNNynnnk..", "..knnnnNNNnnnk..", "...kkkkkkkkkk...", "................"});
        G.put("Bots", new String[]{".......kk.......", "......krgk......", "..kkkkkggkkkkk..", ".kwwwwwwwwwwwGk.", ".kgggggggggggGk.", ".kgggggggggggGk.", "kGggwccggwccgGGk", "kGggcccggcccgGGk", "kGggcccggcccgGGk", "kGgggggggggggGGk", ".kgggddddddggGk.", ".kgggggggggggGk.", ".kGGGGGGGGGGGGk.", "..kkkkkkkkkkkk..", "................", "................"});
        G.put("Control", new String[]{"................", ".kkkkkkkkkkkkkk.", "kyyyyyyyyyyyyyYk", "kyyyyyyyyyyyyyYk", "kyooooooooooooYk", "kyooowooooooooYk", "kyooowwwwoooooYk", "kyooooowwwooooYk", "kyooowwwwoooooYk", "kyooowooooooooYk", "kyooooooowwwwoYk", "kyooooooooooooYk", "kyYYYYYYYYYYYYYk", "kyYYYYYYYYYYYYYk", ".kkkkkkkkkkkkkk.", "................"});
        G.put("Teams", new String[]{"................", ".kkkkkk..kkkkkk.", "kRRRRRRkkBBBBBBk", "kRRRRRRkkBBBBBBk", "ksssssskkssssssk", "ksksskskkskssksk", "ksssssskkssssssk", "krrrrrrkkbbbbbbk", "krrrrrrkkbbbbbbk", "krrrrrrkkbbbbbbk", "krrrrrrkkbbbbbbk", "krrrrrrkkbbbbbbk", "krrrrrrkkbbbbbbk", "krrrrrrkkbbbbbbk", ".kkkkkk..kkkkkk.", "................"});
        G.put("SMP", new String[]{"................", "................", ".kkkkkkkkkkkkkk.", "klwwwwwwwwwwwwwk", "kllllllllllllllk", "kllllllllllllllk", "kllNllllllNllllk", "klLLLLNLLLLLLNLk", "klnnnnnnnnnnnnNk", "klnnnnnnnnnnNnNk", "klnnNnnnnnnnnnNk", "klnnnnnnNnnnnnNk", "klnnnnnnnnnnnnNk", "klnnnnnnnnnnnnNk", ".kkkkkkkkkkkkkk.", "................"});
        G.put("Arena", new String[]{"..kk........kk..", ".kgwk......kwgk.", "kGkgwk....kwgkGk", ".kGkgwk..kwgkGk.", "..kGkgwkkwgkGk..", "...kGkgwwgkGk...", "....kGkgwkGk....", ".....kGggwk.....", "....kwgGGgwk....", "...kwgkGGkgwk...", "..kYYNGkkGNYYk..", "...kNYkkkkYNk...", ".kkNkkYYYYkkNkk.", "kYYk..kkkk..kYYk", "kYYk........kYYk", ".kk..........kk."});
        G.put("Behaviour", new String[]{"................", "................", "...kkkkkkkkkk...", "..kRRRRRRRRRRk..", "..kRrrrrrrrrRk..", "..kRroorrrrrRk..", "..kRrrrroorrRk..", ".krrrrrrwrrrrrk.", ".krrrorrrrrrrrk.", "..kRrroorrorRk..", "..kRrwrrrorrRk..", "..kRrrrrrrrrRk..", "..kRRRRRRRRRRk..", "...kkkkkkkkkk...", "................", "................"});
        G.put("Movement", new String[]{"................", "...kkkkk........", "..kSSSSSk.......", "..kSSSSSk.......", "..kwwwwwk.......", "..knnnnnk.......", "..knnnnNk.......", "..knnnnNk.......", "..knnnnNkkkkkk..", "..kSSSSNSSSSSSk.", "..knnnnnnnnnnnk.", "..knnnnnnnnnnnk.", "..knnnnnnnnnnnk.", "..kNNNNNNNNNNNk.", "...kkkkkkkkkkk..", "................"});
        G.put("Appearance", new String[]{"................", "..kkkkkkkkkkkk..", ".kNNNNNNNNNNNNk.", ".kNNNNNNNNNNNNk.", ".kNNNNNNNNNNNNk.", ".kNNssssssssNNk.", ".kNNssssssssNNk.", ".ksswBBssBBwssk.", ".ksswBBssBBwssk.", ".kssssssssssssk.", ".ksssssSSsssssk.", ".kssssSSSSssssk.", ".kssssssssssssk.", ".kssssssssssssk.", "..kkkkkkkkkkkk..", "................"});
        G.put("Equipment", new String[]{"................", "................", ".kkkkkkkkkkkkkk.", "kSSSSSSSSSSSSSSk", "kSSSSSSSSSSSSSSk", "kSSSSSSSSSSSSSSk", "kSNNNNNNNNNNNNnk", "kSnnnnnggnnnnnnk", "kSNNNNNddNNNNNNk", "kSnnnnnddnnnnnnk", "kSnnnnnggnnnnnnk", "kSnnnnnnnnnnnnnk", "kSnnnnnnnnnnnnnk", "kSNNNNNNNNNNNNNk", ".kkkkkkkkkkkkkk.", "................"});
        G.put("Keybinds", new String[]{"................", ".kkkkkkkkkkkkkk.", "kwwwwwwwwwwwwwwk", "kwwwwwwwwwwwwwGk", "kwggGGGGGGGGggGk", "kwggGwwwwwwGggGk", "kwggGwddddwGggGk", "kwggGwdwwwwGggGk", "kwggGwdddwwGggGk", "kwggGwddddwGggGk", "kwggGwwwwwwGggGk", "kwggGGGGGGGGggGk", "kwggggggggggggGk", "kGGGGGGGGGGGGGGk", ".kddddddddddddk.", "..kkkkkkkkkkkk.."});
        G.put("Presets", new String[]{"................", ".kkkkkkkkkkkkkk.", "kSSSSSSSSSSSSSSk", "knrnbnynlnpnrnnk", "knrnbnynlnpnrnnk", "knrnbnynlnpnrnnk", "knrnbnynlnpnrnnk", "kNNNNNNNNNNNNNNk", "knbnrnpnynlnbnnk", "knbnrnpnynlnbnnk", "knbnrnpnynlnbnnk", "knbnrnpnynlnbnnk", "knbnrnpnynlnbnnk", "kNNNNNNNNNNNNNNk", ".kkkkkkkkkkkkkk.", "................"});
        G.put("Settings", new String[]{"......kkkk......", "..kk.kggggk.kk..", ".kggkkggggkkggk.", ".kggkkwwgkkkggk.", "..kkwwgggggkkk..", ".kkkggggggggkkk.", "kggwgggddgggkggk", "kggwggddddgggggk", "kgggggddddgggggk", "kggkgggddgggkggk", ".kkkggggggggkkk.", "..kkkggggggkkk..", ".kggkkkggkkkggk.", ".kggkkggggkkggk.", "..kk.kggggk.kk..", "......kkkk......"});
        G.put("Command Reference", new String[]{"..kkkkkkkkkkk...", ".kNNNNNNNNNNNk..", ".kNSSSSSSSSSSSk.", ".kNngwwwwwwwwnk.", ".kNngwwwwwwwwnk.", ".kNngwGGGGGGwnk.", ".kNngwwwwwwwwnk.", ".kNngwGGGGGGwnk.", ".kNngwwwwwwwwnk.", ".kNngwGGGGGGwnyk", ".kNngwwwwddddyk.", ".kNngwwwwdddydk.", ".kNngwwwwwwywnk.", ".kNnnnnnnnynnnk.", ".kNNNNNNNNNNNk..", "..kkkkkkkkkkk..."});
        G.put("Tactics", new String[]{"................", ".kkkkkkkkkkkkkk.", "kwwwwYwwwwYwwwwk", "kyyyyYyyyyYyyyyk", "kyyyyYyyyyYBByyk", "kyyyyYyyyyYBByyk", "kyyryYyrByYyyyyk", "kyyyrYrryBYyyyyk", "kyyyyrryyyByyyyk", "kyyyrrryyyYByyyk", "kyyrrYyryyYyByyk", "kyyyyYyyyyYyyyyk", "kyyyyYyyyyYyyyyk", "kYYYYYYYYYYYYYYk", ".kkkkkkkkkkkkkk.", "................"});
        G.put("Null", new String[]{"..kkkkkkkkkkkk..", ".kddddddddddddk.", ".kddddddddddddk.", ".kddppppppppddk.", ".kddpkkkkkkpddk.", ".kddpkkkkkkpddk.", ".kddpkwwkwwpddk.", ".kddpkwpkwppddk.", ".kddpkkkkkkpddk.", ".kddpkkPPPkpddk.", ".kddpkkkkkkpddk.", ".kddpkkkkkkpddk.", ".kddppppppppddk.", ".kddddddddddddk.", ".kddddddddddddk.", "..kkkkkkkkkkkk.."});
        G.put("More", new String[]{"................", "................", ".kkkkkkkkkkkkkk.", "kGGGGGGGGGGGGGGk", "kddddddddddddddk", "kddddddddddddddk", "kddddddddddddddk", "kdddwwdwwdwwdddk", "kdddwwdwwdwwdddk", "kdddwwdwwdwwdddk", "kddddddddddddddk", "kddddddddddddddk", "kddddddddddddddk", ".kkkkkkkkkkkkkk.", "................", "................"});
    }

    public static boolean has(String tab) { return G.containsKey(tab); }

    /** Each sprite is merged once into a few solid rectangles {x,y,w,h,colourIndex}: a 16x16 icon becomes ~30 fills instead of ~200. */
    private static final Map<String, int[][]> RECTS = new HashMap<>();

    private static int[][] rects(String tab) {
        int[][] r = RECTS.get(tab);
        if (r != null) return r;
        String[] g = G.get(tab);
        java.util.List<int[]> out = new java.util.ArrayList<>();
        boolean[][] used = new boolean[16][16];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            char ch = g[y].charAt(x);
            if (ch == '.' || used[y][x] || KEYS.indexOf(ch) < 0) continue;
            int w = 1;
            while (x + w < 16 && g[y].charAt(x + w) == ch && !used[y][x + w]) w++;
            int hh = 1;
            outer:
            while (y + hh < 16) {
                for (int q = 0; q < w; q++) if (g[y + hh].charAt(x + q) != ch || used[y + hh][x + q]) break outer;
                hh++;
            }
            for (int yy = 0; yy < hh; yy++) for (int q = 0; q < w; q++) used[y + yy][x + q] = true;
            out.add(new int[]{x, y, w, hh, KEYS.indexOf(ch)});
        }
        r = out.toArray(new int[0][]);
        RECTS.put(tab, r);
        return r;
    }

    /** Draws a tab sprite (16x16). */
    public static void draw(DrawContext c, String tab, int x, int y, boolean selected, float hover) {
        if (!G.containsKey(tab)) return;
        float k = selected ? 1f : 0.72f + 0.28f * hover;
        for (int[] q : rects(tab)) {
            int rgb = COL[q[4]];
            float m = q[4] == 0 ? 1f : k;
            int col = 0xFF000000 | ((int) (((rgb >> 16) & 255) * m) << 16) | ((int) (((rgb >> 8) & 255) * m) << 8) | (int) ((rgb & 255) * m);
            c.fill(x + q[0], y + q[1], x + q[0] + q[2], y + q[1] + q[3], col);
        }
        if (selected) c.fill(x + 1, y + 17, x + 15, y + 18, 0xFFF0A93A);
    }
}
