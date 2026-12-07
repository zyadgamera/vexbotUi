package dev.vexcontrol.ui;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.vex.Operation;
import dev.vexcontrol.vex.VexState;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Suggestion lists for command parameters (the little "v" cycler next to a field). */
public final class ParamRow {
    private ParamRow() {}

    public static List<String> suggestions(Operation.Param p) {
        Set<String> s = new LinkedHashSet<>();
        switch (p.type()) {
            case "bot" -> { s.addAll(VexState.bots); s.addAll(Mc.onlinePlayerNames()); }
            case "player" -> { s.add("me"); s.addAll(Mc.onlinePlayerNames()); }
            case "team" -> { s.addAll(VexState.teams.keySet()); s.addAll(ConfigStore.data.knownTeams); }
            case "choice" -> s.addAll(p.choices());
            default -> {}
        }
        return new ArrayList<>(s);
    }
}
