package dev.vexcontrol.ui;

public final class Theme {
    public static final int SCRIM = 0xC0000000;
    public static int WINDOW = 0xFF000000, PANEL = 0xFF0A0A0A, CARD = 0xFF121212, CARD2 = 0xFF1E1E1E, INPUT = 0xFF080808;
    public static int BORDER = 0xFF2A2A2A;
    public static final String[] SURFACES = {"Black", "Charcoal", "Graphite", "Slate", "Midnight"};
    private static final int[][] SURF = {
        {0x000000, 0x0A0A0A, 0x121212, 0x1E1E1E, 0x080808, 0x2A2A2A},
        {0x111111, 0x181818, 0x202020, 0x2D2D2D, 0x141414, 0x363636},
        {0x1C1C1C, 0x242424, 0x2C2C2C, 0x3A3A3A, 0x1A1A1A, 0x474747},
        {0x14181C, 0x1B2025, 0x232A31, 0x2F3842, 0x101418, 0x3A444F},
        {0x0B0E16, 0x111622, 0x171D2D, 0x222A40, 0x0D111B, 0x2B3550}};
    public static void setSurface(String name) {
        int i = 0; for (int k = 0; k < SURFACES.length; k++) if (SURFACES[k].equals(name)) i = k;
        int[] s = SURF[i];
        WINDOW = 0xFF000000 | s[0]; PANEL = 0xFF000000 | s[1]; CARD = 0xFF000000 | s[2]; CARD2 = 0xFF000000 | s[3]; INPUT = 0xFF000000 | s[4]; BORDER = 0xFF000000 | s[5];
    }
    public static final int TEXT = 0xFFF2F2F2, MUTED = 0xFFA0A0A0, OK = 0xFF55E07A, WARN = 0xFFFFC857, BAD = 0xFFFF5C5C, INFO = 0xFF5CA8FF;
    /** Accent colours are derived from one RGB value so the accent setting recolours the whole UI. */
    public static int ACCENT = 0xFF6E6E6E, ACCENT_HI = 0xFF8B8B8B, ACCENT_DK = 0xFF3C3C3C, BORDER_HI = 0xFF4D4D4D;
    private Theme() {}

    public static void setAccent(int rgb) {
        int c = 0xFF000000 | (rgb & 0xFFFFFF);
        ACCENT = c;
        ACCENT_HI = Gfx.lerp(c, 0xFFFFFFFF, 0.25f);
        ACCENT_DK = Gfx.lerp(c, 0xFF000000, 0.45f);
        BORDER_HI = Gfx.lerp(c, 0xFF000000, 0.30f);
    }
}
