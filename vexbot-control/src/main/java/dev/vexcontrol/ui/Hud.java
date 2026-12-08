package dev.vexcontrol.ui;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.fight.FightRunner;
import dev.vexcontrol.vex.VexState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** In-game overlay: the minimized-window pill and toasts. Does nothing while the window itself is open. */
public final class Hud {
    public static final int K_PILL = 0x0A220001;
    private Hud() {}

    public static void render(DrawContext c) {
        MinecraftClient mc = Mc.client();
        if (mc.player == null || mc.currentScreen instanceof ControlScreen) return;
        TextRenderer f = mc.textRenderer;
        int sw = mc.getWindow().getScaledWidth();
        int y = 6;
        if (ConfigStore.data.minimized) {
            String txt = "VexBot  -  " + VexState.bots.size() + " bots" + (FightRunner.busy() ? "  -  " + FightRunner.status : "");
            int w = Math.min(sw - 20, f.getWidth(txt) + 56), h = 22;
            float t = Anim.to(K_PILL, 1f, 260f);
            int x = sw - w - 6 + (int) ((1f - Anim.easeOutBack(Math.min(1f, t))) * (w + 12));
            Gfx.rrB(c, x, y, w, h, 6, Theme.WINDOW, Theme.BORDER_HI);
            Gfx.rr(c, x + 4, y + 4, 14, 14, 4, Theme.ACCENT);
            Gfx.center(c, f, "V", x + 11, y + 7, 0xFFFFFFFF, true);
            c.drawText(f, f.trimToWidth(txt, w - 52), x + 24, y + 7, Theme.TEXT, false);
            Gfx.fit(c, f, "J", x + w - 14, y + 7, 10, Theme.MUTED);
            y += h + 4;
        }
        Toasts.render(c, f, sw - 6, y);
    }
}
