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
        G.put("Extensions", new String[]{"................", "..kkkkkkkkkkkk..", ".kSSSSSSSSSSSSk.", ".knnnnnnnnnnnnk.", ".knnnnnnnnnnnnk.", ".knnnnnnnnnnnnk.", ".kggggggggggggk.", ".kGGGGGGGGGGGGk.", ".kGGGGddddGGGGk.", ".kGGGGdrrdGGGGk.", ".kGGGGdrrdGGGGk.", ".kGGGGddddGGGGk.", ".kGGGGGGGGGGGGk.", ".kddddddddddddk.", "..kkkkkkkkkkkk..", "................"});
        G.put("Command Reference", new String[]{"..kkkkkkkkkkk...", ".kNNNNNNNNNNNk..", ".kNSSSSSSSSSSSk.", ".kNngwwwwwwwwnk.", ".kNngwwwwwwwwnk.", ".kNngwGGGGGGwnk.", ".kNngwwwwwwwwnk.", ".kNngwGGGGGGwnk.", ".kNngwwwwwwwwnk.", ".kNngwGGGGGGwnyk", ".kNngwwwwddddyk.", ".kNngwwwwdddydk.", ".kNngwwwwwwywnk.", ".kNnnnnnnnynnnk.", ".kNNNNNNNNNNNk..", "..kkkkkkkkkkk..."});
        G.put("Recording & Tools", new String[]{"................", "......kkkk......", "....kkLLLLkk....", "...kLwllllLLk...", "..kLwlllllllLk..", "..kLllllllllLk..", ".kLlllwckklllLk.", ".kLlllcckklllLk.", ".kLlllkkkklllLk.", ".kLlllkkkklllLk.", "..kLllllllllLk..", "..kLllllllllLk..", "...kLLllllLLk...", "....kkLLLLkk....", "......kkkk......", "................"});
        G.put("Weapons", new String[]{".............k..", "............kwk.", "...........knwk.", "..........knNwk.", ".........knNkwk.", "........knNkkwk.", ".......knNk.kwk.", "......knNk..kwk.", ".....knNk...kwk.", "....knNk...kwwk.", "...knNk...krrrk.", "..knNk....kwwwk.", ".kYYYk....krrrk.", ".kYYYk....kRRk..", ".kYYYk.....kk...", "..kkk..........."});
    }

    public static boolean has(String tab) { return G.containsKey(tab); }

    /** Draws a tab sprite (16x16), batching adjacent pixels into horizontal spans. */
    public static void draw(DrawContext c, String tab, int x, int y, boolean selected, float hover) {
        String[] g = G.get(tab);
        if (g == null) return;
        float shade = selected ? 1f : 0.72f + 0.28f * hover;
        for (int r = 0; r < 16; r++) {
            String row = g[r];
            int q = 0;
            while (q < 16) {
                char ch = row.charAt(q);
                if (ch == '.') { q++; continue; }
                int end = q + 1;
                while (end < 16 && row.charAt(end) == ch) end++;
                int i = KEYS.indexOf(ch);
                if (i >= 0) {
                    int rgb = COL[i];
                    float factor = ch == 'k' ? 1f : shade;
                    int rr = (int) (((rgb >> 16) & 255) * factor);
                    int gg = (int) (((rgb >> 8) & 255) * factor);
                    int bb = (int) ((rgb & 255) * factor);
                    c.fill(x + q, y + r, x + end, y + r + 1, 0xFF000000 | (rr << 16) | (gg << 8) | bb);
                }
                q = end;
            }
        }
        if (selected) c.fill(x + 1, y + 17, x + 15, y + 18, 0xFFF0A93A);
    }
}
