package dev.vexcontrol.keys;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.vex.Catalog;
import dev.vexcontrol.vex.Operation;
import dev.vexcontrol.vex.VexLink;

import java.util.*;

public final class KeybindManager {
    private KeybindManager() {}

    /** Called every client tick. Custom keys only fire in-game (no screen open). */
    public static void tick() {
        if (!dev.vexcontrol.ServerGate.allowedForBinds()) return;
        var mc = Mc.client();
        boolean inGame = mc.player != null && mc.currentScreen == null;
        for (Binding b : ConfigStore.bindings()) {
            if (!b.enabled || b.key < 0) { b.wasDown = false; continue; }
            boolean down = inGame && Mc.isDown(b.key);
            Optional<Operation> op = Catalog.byId(b.actionId);
            if (op.isEmpty()) { b.wasDown = down; continue; }
            if (down && !b.wasDown) onPress(b, op.get());
            if (!down && b.wasDown && b.mode == Binding.Mode.HOLD) onRelease(b, op.get());
            b.wasDown = down;
        }
    }

    private static void onPress(Binding b, Operation start) {
        switch (b.mode) {
            case PRESS, HOLD -> VexLink.run(start, b.args);
            case TOGGLE -> {
                Optional<Operation> stop = stopOf(start);
                if (!b.active || stop.isEmpty()) { VexLink.run(start, b.args); b.active = true; }
                else { VexLink.run(stop.get(), stopArgs(start, stop.get(), b.args)); b.active = false; }
            }
        }
    }

    private static void onRelease(Binding b, Operation start) {
        stopOf(start).ifPresent(stop -> VexLink.run(stop, stopArgs(start, stop, b.args)));
    }

    public static Optional<Operation> stopOf(Operation start) {
        return start.hasStop() ? Catalog.byLabel(start.stopLabel()) : Optional.empty();
    }

    /** The stop operation reuses whichever parameters share a name with the start operation. */
    private static Map<String, String> stopArgs(Operation start, Operation stop, Map<String, String> args) {
        Map<String, String> out = new HashMap<>();
        for (Operation.Param p : stop.params()) if (args.containsKey(p.name())) out.put(p.name(), args.get(p.name()));
        return out;
    }

    public static boolean supportsToggleOrHold(Operation op) { return op.hasStop(); }

    /** Every enabled binding sharing this key (including with vanilla/other mods). Empty = no conflict. */
    public static List<String> conflictsFor(Binding self) {
        List<String> out = new ArrayList<>();
        if (self.key < 0) return out;
        for (Binding o : ConfigStore.bindings()) {
            if (o != self && o.enabled && o.key == self.key)
                out.add(Catalog.byId(o.actionId).map(Operation::label).orElse("?") + describeTarget(o));
        }
        String v = Mc.vanillaConflict(self.key);
        if (v != null) out.add(v + " (Minecraft/mod keybind)");
        return out;
    }

    public static String describeTarget(Binding b) {
        StringBuilder sb = new StringBuilder();
        for (var e : b.args.entrySet()) if (!e.getValue().isBlank()) sb.append(sb.length() == 0 ? " [" : ", ").append(e.getValue());
        return sb.length() == 0 ? "" : sb.append("]").toString();
    }

    public static boolean hasConflict(Binding b) { return !conflictsFor(b).isEmpty(); }
}
