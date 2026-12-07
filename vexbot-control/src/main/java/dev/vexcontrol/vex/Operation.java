package dev.vexcontrol.vex;

import java.util.List;

/** One VexBot command template, loaded from data/operations.json (derived from the VexBot 3.2.34 command tree). */
public record Operation(String id, String tab, String label, String desc, String template,
                        List<Param> params, boolean advanced, String stopLabel) {
    public record Param(String name, String type, String def, List<String> choices) {
        public String defaultValue() { return def == null ? "" : def; }
    }
    public boolean hasStop() { return stopLabel != null && !stopLabel.isEmpty(); }
}
