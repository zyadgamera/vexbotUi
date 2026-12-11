package dev.vexcontrol.ui;

import dev.vexcontrol.ServerGate;
import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.ArrayList;

/** Settings of the MOD itself (not the control center window): open key and which servers it works on. */
public class ModSettingsScreen extends Screen {
    private final Screen parent;
    private boolean capturing;
    private TextFieldWidget ipField;
    private String ipText = "";

    public ModSettingsScreen(Screen parent) { super(Text.literal("VexBot Control - mod settings")); this.parent = parent; }

    private void btn(String label, int x, int y, int w, Runnable r) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> r.run()).dimensions(x, y, w, 20).build());
    }

    @Override protected void init() {
        ConfigStore.Data d = ConfigStore.data;
        if (d.serverIps == null) d.serverIps = new ArrayList<>();
        int cx = width / 2, w = Math.min(320, width - 20), x = cx - w / 2, y = 44;
        String key = d.openKeyCode >= 0 ? Mc.keyName(d.openKeyCode) : "default (see Controls)";
        btn(capturing ? "Press a key now...  (Esc cancels)" : "Menu key: " + key + "   (click to change)", x, y, w, () -> { capturing = true; clearAndInit(); });
        btn("Reset menu key to default (J)", x, y + 24, w, () -> { d.openKeyCode = -1; ConfigStore.save(); clearAndInit(); });
        y += 62;
        ipField = new TextFieldWidget(textRenderer, x, y, w - 64, 20, Text.literal("Server IP"));
        ipField.setPlaceholder(Text.literal("Type a server IP, e.g. play.myserver.net"));
        ipField.setMaxLength(80); ipField.setText(ipText);
        ipField.setChangedListener(v -> ipText = v);
        addDrawableChild(ipField);
        btn("Add", x + w - 60, y, 60, () -> { String v = ipText.trim(); if (!v.isEmpty() && !d.serverIps.contains(v)) { d.serverIps.add(v); ConfigStore.save(); } ipText = ""; clearAndInit(); });
        String cur = ServerGate.current();
        if (!cur.isEmpty() && !d.serverIps.contains(cur)) btn("Add the server I'm on now: " + cur, x, y + 24, w, () -> { d.serverIps.add(cur); ConfigStore.save(); clearAndInit(); });
        int ly = y + 52;
        for (int i = 0; i < d.serverIps.size() && i < 6; i++) { int k = i; btn("Remove  " + d.serverIps.get(i), x, ly + i * 22, w, () -> { d.serverIps.remove(k); ConfigStore.save(); clearAndInit(); }); }
        ly += Math.min(6, d.serverIps.size()) * 22 + 8;
        btn("Limit action keybinds to these servers too: " + (d.gateAllKeys ? "ON" : "OFF"), x, ly, w, () -> { d.gateAllKeys = !d.gateAllKeys; ConfigStore.save(); clearAndInit(); });
        btn("Tell me when a key is blocked on this server: " + (d.toastBlocked ? "ON" : "OFF"), x, ly + 24, w, () -> { d.toastBlocked = !d.toastBlocked; ConfigStore.save(); clearAndInit(); });
        btn("Done", x, ly + 54, w, this::close);
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        int cx = width / 2;
        c.drawCenteredTextWithShadow(textRenderer, "VexBot Control - mod settings", cx, 14, 0xFFFFFFFF);
        c.drawCenteredTextWithShadow(textRenderer, ConfigStore.data.serverIps == null || ConfigStore.data.serverIps.isEmpty()
            ? "No servers listed: the menu key works everywhere." : "The menu key only works on the servers below.", cx, 28, 0xFFAAAAAA);
        c.drawCenteredTextWithShadow(textRenderer, "You are on: " + (ServerGate.current().isEmpty() ? "(not in a world)" : ServerGate.current()), cx, 106 + 0, 0xFF8888FF);
    }

    @Override public boolean keyPressed(KeyInput input) {
        if (capturing) {
            capturing = false;
            if (input.key() != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) { ConfigStore.data.openKeyCode = input.key(); ConfigStore.save(); }
            clearAndInit();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public void close() { ConfigStore.save(); client.setScreen(parent); }
}
