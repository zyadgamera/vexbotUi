package dev.vexcontrol.vex;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Small in-memory activity log (newest first, capped). Nothing is written to disk and nothing runs in the background. */
public final class Activity {
    public record Entry(long t, String kind, String text) {}
    public static final String[] FILTERS = {"all", "cmd", "bots", "teams", "arena", "config", "warn", "error"};
    private static final ArrayDeque<Entry> LOG = new ArrayDeque<>();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private Activity() {}

    public static void add(String kind, String text) {
        LOG.addFirst(new Entry(System.currentTimeMillis(), kind, text));
        while (LOG.size() > 300) LOG.removeLast();
    }
    public static String kindOf(String cmd) {
        String c = cmd.toLowerCase(Locale.ROOT);
        if (c.startsWith("vexbot team")) return "teams";
        if (c.startsWith("vexbot spawn") || c.startsWith("vexbot mass_spawn") || c.startsWith("vexbot kill") || c.startsWith("vexbot hide")) return "bots";
        return "cmd";
    }
    public static List<Entry> view(String filter, String query) {
        String q = query.toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>();
        for (Entry e : LOG) {
            if (!filter.equals("all") && !e.kind().equals(filter)) continue;
            if (!q.isEmpty() && !e.text().toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(e);
        }
        return out;
    }
    public static int size() { return LOG.size(); }
    public static void clear() { LOG.clear(); }
    public static String time(Entry e) { return LocalTime.ofSecondOfDay((e.t() / 1000 + java.util.TimeZone.getDefault().getOffset(e.t()) / 1000) % 86400).format(FMT); }
}
