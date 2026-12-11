package dev.vexcontrol;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.keys.KeybindManager;
import dev.vexcontrol.ui.ControlScreen;
import dev.vexcontrol.ui.Hud;
import dev.vexcontrol.ui.Toasts;
import dev.vexcontrol.fight.FightRunner;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Smps;
import dev.vexcontrol.vex.VexLink;
import dev.vexcontrol.vex.VexState;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VexControlClient implements ClientModInitializer {
    public static final String ID = "vexbotcontrol";
    private static boolean openWasDown;
    public static final Logger LOG = LoggerFactory.getLogger("VexBotControl");

    @Override
    public void onInitializeClient() {
        Catalog.load();
        Smps.load();
        dev.vexcontrol.arena.Locations.init();
        ConfigStore.load();
        Mc.registerOpenKey();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(c -> ControlScreen.restoreScale());
        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Identifier.of(ID, "overlay"), (ctx, tick) -> Hud.render(ctx));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean vanilla = Mc.openKeyConsumePress();
            int ck = ConfigStore.data.openKeyCode;
            boolean pressed = vanilla;
            if (ck >= 0) {
                boolean dn = client.currentScreen == null && Mc.isDown(ck);
                pressed = dn && !openWasDown; openWasDown = dn;
            }
            if (pressed && !dev.vexcontrol.ServerGate.allowed()) {
                if (ConfigStore.data.toastBlocked && client.player != null) dev.vexcontrol.ui.Toasts.push("VexBot Control is limited to your listed servers (/vexcontrol settings).", dev.vexcontrol.ui.Toasts.INFO);
                pressed = false;
            }
            if (pressed && client.currentScreen == null && client.player != null) {
                String why = dev.vexcontrol.vex.VexLink.menuBlockedReason();
                if (why == null) client.setScreen(new ControlScreen());
                else dev.vexcontrol.ui.Toasts.push(why, dev.vexcontrol.ui.Toasts.WARN);
            }
            KeybindManager.tick();
            FightRunner.tick();
            dev.vexcontrol.vex.ControlTeam.tick();
            dev.vexcontrol.vex.WeaponWatcher.tick();
            dev.vexcontrol.arena.CaveScanner.tick();
            dev.vexcontrol.arena.Locations.tick();
            dev.vexcontrol.vex.Sequence.tick();
            dev.vexcontrol.arena.DragonGuard.tick();
            dev.vexcontrol.kits.KitDetector.tick();
            ControlScreen.tickStatic();
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            String raw = message.getString();
            VexState.onMessage(raw);
            FightRunner.onMessage(raw);
            dev.vexcontrol.vex.ControlTeam.onMessage(raw);
            dev.vexcontrol.arena.Locations.onMessage(raw);
            boolean hide = VexState.swallow(raw);
            if (!hide && System.currentTimeMillis() < VexLink.expectReplyUntil) {
                String s = raw.replaceAll("§.", "").trim();
                String low = s.toLowerCase(java.util.Locale.ROOT);
                boolean bad = low.contains("unknown or incomplete") || low.contains("incorrect argument") || low.contains("error")
                    || low.contains("cannot") || low.contains("not found") || low.contains("no such") || low.contains("invalid")
                    || low.contains("failed") || low.contains("usage");
                if (s.startsWith("[VexBot]")) Toasts.push(s.substring(8).trim(), bad ? Toasts.BAD : Toasts.OK);
                else if (low.startsWith("unknown or incomplete") || low.contains("incorrect argument")) Toasts.push(s, Toasts.BAD);
            }
            return !hide;
        });
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, reg) ->
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("vexcontrol")
                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("settings").executes(ctx -> {
                    var mc = net.minecraft.client.MinecraftClient.getInstance();
                    mc.send(() -> mc.setScreen(new dev.vexcontrol.ui.ModSettingsScreen(null)));
                    return 1;
                }))));
        LOG.info("VexBot Control loaded. Press J in-game."); 
    }
}
