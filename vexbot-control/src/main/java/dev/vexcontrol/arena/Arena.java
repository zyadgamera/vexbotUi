package dev.vexcontrol.arena;

import dev.vexcontrol.compat.Mc;

/** Dimension names, coordinate validation and the vanilla commands used to move things to an arena. */
public final class Arena {
    public static final String[] DIMS = {"overworld", "nether", "end"};
    private Arena() {}

    public static String dimId(String d) {
        return switch (d) { case "nether" -> "minecraft:the_nether"; case "end" -> "minecraft:the_end"; default -> "minecraft:overworld"; };
    }
    public static String label(String d) { return switch (d) { case "nether" -> "Nether"; case "end" -> "The End"; default -> "Overworld"; }; }
    public static int minY(String d) { return "overworld".equals(d) ? -64 : 0; }
    public static int maxY(String d) { return switch (d) { case "nether" -> 127; case "end" -> 255; default -> 319; }; }

    /** Returns null when the destination is plausible, otherwise a message for the user. */
    public static String validate(String dim, int x, int y, int z) {
        boolean known = false;
        for (String d : DIMS) if (d.equals(dim)) known = true;
        if (!known) return "Unknown dimension '" + dim + "'.";
        if (Math.abs(x) > 29_999_000 || Math.abs(z) > 29_999_000) return "X/Z are beyond the world limit (about 30,000,000).";
        if (y < minY(dim) || y > maxY(dim)) return label(dim) + " height must be between " + minY(dim) + " and " + maxY(dim) + ".";
        if ("nether".equals(dim) && y >= 120) return "Nether Y " + y + " is at the bedrock roof. Use 1 to 119.";
        if (dim.equals(Mc.currentDimension()) && !Mc.insideWorldBorder(x, z)) return "That point is outside this world's border.";
        return null;
    }

    public static String tp(String dim, int x, int y, int z, String who) {
        return "execute in " + dimId(dim) + " run tp " + who + " " + x + " " + y + " " + z;
    }

    /** Teleports and also restores where the camera was looking. */
    public static String tpFacing(String dim, int x, int y, int z, float yaw, float pitch, String who) {
        return "execute in " + dimId(dim) + " run tp " + who + " " + x + ".5 " + y + " " + z + ".5 " + Math.round(yaw * 10) / 10f + " " + Math.round(pitch * 10) / 10f;
    }

    /** Panic button: puts you on solid ground near where you are (and cushions the fall). */
    public static java.util.List<String> rescue() {
        var p = dev.vexcontrol.compat.Mc.client().player;
        if (p == null) return java.util.List.of();
        String dim = dev.vexcontrol.compat.Mc.currentDimension();
        return java.util.List.of("effect give @s minecraft:slow_falling 60 0 true", "effect give @s minecraft:resistance 20 4 true",
            "execute in " + dimId(dim) + " run spreadplayers " + (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getZ()) + " 2 40 false @s");
    }

    /** Moves the target onto the highest safe block near x,z (used for the End islands, where Y is unknown). */
    public static String spread(String dim, int x, int z, int range, String who) {
        return "execute in " + dimId(dim) + " run spreadplayers " + x + " " + z + " 0 " + range + " false " + who;
    }
}
