package dev.vexcontrol.ui;

public final class Theme {
    public static final int SCRIM = 0xC0000000;
    public static final int WINDOW = 0xFF101015, PANEL = 0xFF17171E, CARD = 0xFF1E1E28, CARD2 = 0xFF2A2A37, INPUT = 0xFF13131A;
    public static final int BORDER = 0xFF343446;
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
