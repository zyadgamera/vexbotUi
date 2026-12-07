package dev.vexcontrol;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.keys.KeybindManager;
import dev.vexcontrol.ui.ControlScreen;
import dev.vexcontrol.fight.FightRunner;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Smps;
import dev.vexcontrol.vex.VexState;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VexControlClient implements ClientModInitializer {
    public static final String ID = "vexbotcontrol";
    public static final Logger LOG = LoggerFactory.getLogger("VexBotControl");

    @Override
    public void onInitializeClient() {
        Catalog.load();
        Smps.load();
        ConfigStore.load();
        Mc.registerOpenKey();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Mc.openKeyConsumePress() && client.currentScreen == null && client.player != null) {
                client.setScreen(new ControlScreen());
            }
            KeybindManager.tick();
            FightRunner.tick();
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            String raw = message.getString();
            VexState.onMessage(raw);
            FightRunner.onMessage(raw);
            return !VexState.swallow(raw);
        });
        LOG.info("VexBot Control loaded. Press J in-game.");
    }
}
