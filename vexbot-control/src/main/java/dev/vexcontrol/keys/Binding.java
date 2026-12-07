package dev.vexcontrol.keys;

import java.util.HashMap;
import java.util.Map;

/** A user-created keybind. Nothing here is hardcoded: actionId points at an Operation from the catalog. */
public class Binding {
    public enum Mode { PRESS, TOGGLE, HOLD }
    public String actionId = "";
    public Map<String, String> args = new HashMap<>(); // target team/bot/player + any other params
    public int key = -1;                                // GLFW key code, -1 = unassigned
    public Mode mode = Mode.PRESS;
    public boolean enabled = true;
    public transient boolean active;                    // toggle state
    public transient boolean wasDown;
}
