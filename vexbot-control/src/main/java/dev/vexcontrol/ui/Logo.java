package dev.vexcontrol.ui;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** The orange VEX BOT logo (assets/vexbotcontrol/textures/gui/logo.png, taken from the mod icon). */
public final class Logo {
    private static final Identifier ID = Identifier.of("vexbotcontrol", "textures/gui/logo.png");
    private Logo() {}
    public static void draw(DrawContext c, int x, int y, int size) {
        c.drawTexture(RenderPipelines.GUI_TEXTURED, ID, x, y, 0f, 0f, size, size, 64, 64, 64, 64);
    }
}
