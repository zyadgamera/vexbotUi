package dev.vexcontrol.ui;

public final class Theme {
    public static final int SCRIM = 0xC0000000;
    public static int WINDOW = 0xFF101015, PANEL = 0xFF17171E, CARD = 0xFF1E1E28, CARD2 = 0xFF2A2A37, INPUT = 0xFF13131A;
    public static int BORDER = 0xFF343446;
    public static final String[] SURFACES = {"Charcoal", "Midnight", "Black", "Slate", "Plum"};
    private static final int[][] SURF = {
        {0x101015, 0x17171E, 0x1E1E28, 0x2A2A37, 0x13131A, 0x343446},
        {0x0B0E16, 0x111622, 0x171D2D, 0x222A40, 0x0D111B, 0x2B3550},
        {0x000000, 0x0A0A0A, 0x121212, 0x1E1E1E, 0x080808, 0x2A2A2A},
        {0x14181C, 0x1B2025, 0x232A31, 0x2F3842, 0x101418, 0x3A444F},
        {0x120E18, 0x1A1424, 0x231A30, 0x31243F, 0x0F0B14, 0x4A3560}};
    public static void setSurface(String name) {
        int i = 0; for (int k = 0; k < SURFACES.length; k++) if (SURFACES[k].equals(name)) i = k;
        int[] s = SURF[i];
        WINDOW = 0xFF000000 | s[0]; PANEL = 0xFF000000 | s[1]; CARD = 0xFF000000 | s[2]; CARD2 = 0xFF000000 | s[3]; INPUT = 0xFF000000 | s[4]; BORDER = 0xFF000000 | s[5];
    }
    public static final int TEXT = 0xFFF1F1F7, MUTED = 0xFF9C9CB0, OK = 0xFF55E07A, WARN = 0xFFFFC857, BAD = 0xFFFF5C5C, INFO = 0xFF5CA8FF;
    /** Accent colours are derived from one RGB value so the accent setting recolours the whole UI. */
    public static int ACCENT = 0xFF8A4DFF, ACCENT_HI = 0xFFA877FF, ACCENT_DK = 0xFF4B2A8F, BORDER_HI = 0xFF5B3AA8;
    private Theme() {}

    public static void setAccent(int rgb) {
        int c = 0xFF000000 | (rgb & 0xFFFFFF);
        ACCENT = c;
        ACCENT_HI = Gfx.lerp(c, 0xFFFFFFFF, 0.25f);
        ACCENT_DK = Gfx.lerp(c, 0xFF000000, 0.45f);
        BORDER_HI = Gfx.lerp(c, 0xFF000000, 0.30f);
    }
}
