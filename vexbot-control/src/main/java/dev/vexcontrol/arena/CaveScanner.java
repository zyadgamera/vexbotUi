package dev.vexcontrol.arena;

import dev.vexcontrol.compat.Mc;
import dev.vexcontrol.config.ConfigStore;
import dev.vexcontrol.config.ConfigStore.CaveRec;
import net.minecraft.block.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

/**
 * Finds large underground caverns in the chunks the client has ALREADY loaded (nothing is requested from the
 * server, no unloaded terrain is read). The loaded area is turned into a grid of 4x4x4-block cells
 * (solid / open / water / lava / near-surface), then connected open cells are grouped with a flood fill and
 * scored. Work is time-sliced (a few ms per tick), can be cancelled, and is capped by a chunk radius.
 * All numbers are ESTIMATES from 8 sample blocks per cell.
 */
public final class CaveScanner {
    public enum State { IDLE, CLASSIFY, LABEL, DONE, CANCELLED, FAILED }
    private static final byte UNKNOWN = 0, SOLID = 1, OPEN = 2, WATER = 3, LAVA = 4, SURFACE = 5, VISITED = 7;
    private static final String[] RANKS = {"S", "A", "B", "C"};

    public static State state = State.IDLE;
    public static String status = "Not scanned yet.";
    public static float progress = 0f;

    private static final class Comp {
        int id, cells, thick, seen;
        long sx, sz;
        int minX = Integer.MAX_VALUE, maxX = -1, minY = Integer.MAX_VALUE, maxY = -1, minZ = Integer.MAX_VALUE, maxZ = -1;
        int lavaAdj, waterAdj, pickX, pickY, pickZ;
        boolean hasPick;
        int[] layers;
    }
    private record Meta(int comp, int minX, int maxX, int minZ, int maxZ) {}

    private static ClientWorld world;
    private static byte[] cell;
    private static int[] queue, label;
    private static int NX, NY, NZ, baseY, chunkMinX, chunkMinZ, R, chunkIdx, chunkTotal, scanIdx, qh, qt, compId;
    private static long budgetNs;
    private static Comp cur;
    private static final List<Comp> comps = new ArrayList<>();
    private static final Map<String, Meta> META = new HashMap<>();
    private static final Random RNG = new Random(12345);

    private CaveScanner() {}
    public static boolean running() { return state == State.CLASSIFY || state == State.LABEL; }

    private static void fail(String msg) { state = State.FAILED; status = msg; release(); }
    private static void release() { cell = null; queue = null; cur = null; comps.clear(); }

    public static void cancel() {
        if (!running()) return;
        state = State.CANCELLED; status = "Scan cancelled."; release();
    }

    public static void start(int radiusChunks, int budgetMs) {
        ClientWorld w = Mc.client().world;
        if (w == null || Mc.client().player == null) { fail("Join a world first."); return; }
        if (!"overworld".equals(Mc.currentDimension())) { fail("The cave finder only scans the Overworld. Go to the Overworld first."); return; }
        world = w;
        R = Math.max(2, Math.min(16, radiusChunks));
        int side = 2 * R + 1;
        int pcx = Mc.client().player.getBlockX() >> 4, pcz = Mc.client().player.getBlockZ() >> 4;
        chunkMinX = pcx - R; chunkMinZ = pcz - R;
        baseY = w.getBottomY();
        int topY = Math.min(w.getBottomY() + w.getHeight(), 128);
        NX = side * 4; NZ = side * 4; NY = Math.max(1, (topY - baseY) / 4);
        long cells = (long) NX * NY * NZ;
        if (cells > 2_000_000L) { fail("Scan area too large. Lower the radius in Settings."); return; }
        cell = new byte[(int) cells]; label = null; queue = null; cur = null;
        comps.clear(); META.clear();
        chunkIdx = 0; chunkTotal = side * side; budgetNs = Math.max(1, Math.min(12, budgetMs)) * 1_000_000L;
        state = State.CLASSIFY; progress = 0f;
        status = "Scanning loaded chunks (radius " + R + ")...";
    }

    public static void tick() {
        if (!running()) return;
        ClientWorld w = Mc.client().world;
        if (w == null || w != world) { cancel(); status = "Scan cancelled (world changed)."; return; }
        long end = System.nanoTime() + budgetNs;
        if (state == State.CLASSIFY) {
            while (chunkIdx < chunkTotal && System.nanoTime() < end) { classifyChunk(w, chunkIdx); chunkIdx++; }
            progress = 0.6f * chunkIdx / chunkTotal;
            if (chunkIdx >= chunkTotal) beginLabel();
            return;
        }
        labelStep(end);
    }

    private static void classifyChunk(ClientWorld w, int idx) {
        int side = 2 * R + 1;
        int ccx = chunkMinX + idx % side, ccz = chunkMinZ + idx / side;
        WorldChunk ch = w.getChunkManager().getWorldChunk(ccx, ccz);
        if (ch == null) return;   // not loaded on the client: cells stay UNKNOWN and are never entered
        BlockPos.Mutable mp = new BlockPos.Mutable();
        for (int lx = 0; lx < 4; lx++) for (int lz = 0; lz < 4; lz++) {
            int wx0 = ccx * 16 + lx * 4, wz0 = ccz * 16 + lz * 4;
            int surf = w.getTopY(Heightmap.Type.WORLD_SURFACE, wx0 + 2, wz0 + 2);
            int gx = (ccx - chunkMinX) * 4 + lx, gz = (ccz - chunkMinZ) * 4 + lz;
            for (int cy = 0; cy < NY; cy++) {
                int y0 = baseY + cy * 4;
                byte t;
                if (y0 + 4 >= surf - 6) t = SURFACE;
                else {
                    int air = 0, water = 0, lava = 0;
                    for (int a = 1; a < 4; a += 2) for (int b = 1; b < 4; b += 2) for (int c = 1; c < 4; c += 2) {
                        mp.set(wx0 + a, y0 + b, wz0 + c);
                        BlockState s = ch.getBlockState(mp);
                        if (s.isAir()) air++;
                        else {
                            var fs = s.getFluidState();
                            if (!fs.isEmpty()) { if (fs.isIn(FluidTags.LAVA)) lava++; else water++; }
                        }
                    }
                    t = lava > 0 ? LAVA : water >= 4 ? WATER : air >= 6 ? OPEN : SOLID;
                }
                cell[(cy * NZ + gz) * NX + gx] = t;
            }
        }
    }

    private static void beginLabel() {
        queue = new int[cell.length]; label = new int[cell.length];
        scanIdx = 0; compId = 0; cur = null; state = State.LABEL;
        status = "Grouping connected caves...";
    }

    private static int nb(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= NX || y >= NY || z >= NZ) return 0;
        int j = (y * NZ + z) * NX + x;
        byte t = cell[j];
        if (t == OPEN) { cell[j] = VISITED; label[j] = cur.id; queue[qt++] = j; return 1; }
        if (t == VISITED) return 1;
        if (t == LAVA) cur.lavaAdj++; else if (t == WATER) cur.waterAdj++;
        return 0;
    }

    private static void labelStep(long end) {
        int total = cell.length, iter = 0;
        while (true) {
            if (cur == null) {
                while (scanIdx < total && cell[scanIdx] != OPEN) { scanIdx++; if ((++iter & 0x3FFF) == 0 && System.nanoTime() > end) { progress = 0.6f + 0.4f * scanIdx / total; return; } }
                if (scanIdx >= total) { finish(); return; }
                cur = new Comp(); cur.id = ++compId; cur.layers = new int[NY];
                qh = qt = 0; queue[qt++] = scanIdx; cell[scanIdx] = VISITED; label[scanIdx] = cur.id;
            }
            while (qh < qt) {
                process(queue[qh++]);
                if ((++iter & 0x1FFF) == 0 && System.nanoTime() > end) { progress = 0.6f + 0.4f * scanIdx / total; return; }
            }
            commit(cur);
            cur = null;
        }
    }

    private static void process(int i) {
        int x = i % NX, r = i / NX, z = r % NZ, y = r / NZ;
        int open = nb(x + 1, y, z) + nb(x - 1, y, z) + nb(x, y + 1, z) + nb(x, y - 1, z) + nb(x, y, z + 1) + nb(x, y, z - 1);
        Comp c = cur;
        c.cells++; c.layers[y]++;
        if (x < c.minX) c.minX = x; if (x > c.maxX) c.maxX = x;
        if (y < c.minY) c.minY = y; if (y > c.maxY) c.maxY = y;
        if (z < c.minZ) c.minZ = z; if (z > c.maxZ) c.maxZ = z;
        if (open >= 5) {   // "thick" cell: open on at least 5 of 6 sides, so not a narrow tunnel
            c.thick++; c.sx += x; c.sz += z;
            boolean floor = y == 0 || cell[i - NX * NZ] == SOLID;
            if (floor) { c.seen++; if (RNG.nextInt(c.seen) == 0) { c.pickX = x; c.pickY = y; c.pickZ = z; c.hasPick = true; } }
        }
    }

    private static void commit(Comp c) {
        long usable = (long) c.thick * 64L;
        if (usable < 3000 || !c.hasPick) return;
        int best = 0;
        for (int v : c.layers) best = Math.max(best, v);
        int width = (int) Math.round(Math.sqrt(best)) * 4;
        int wide = 0;
        for (int v : c.layers) if (v >= best * 0.3) wide++;
        int clearance = wide * 4;
        String rank = null;
        if (usable >= 80_000 && width >= 40 && clearance >= 20) rank = "S";
        else if (usable >= 30_000 && width >= 28 && clearance >= 12) rank = "A";
        else if (usable >= 10_000 && width >= 18) rank = "B";
        else if (width >= 10) rank = "C";
        if (rank == null) return;
        comps.add(c);
        ranks.put(c, new Object[]{rank, (int) usable, width, clearance});
    }

    private static final Map<Comp, Object[]> ranks = new IdentityHashMap<>();

    private static void finish() {
        List<Comp> list = new ArrayList<>(comps);
        list.sort((a, b) -> {
            int ra = Arrays.asList(RANKS).indexOf((String) ranks.get(a)[0]), rb = Arrays.asList(RANKS).indexOf((String) ranks.get(b)[0]);
            if (ra != rb) return Integer.compare(ra, rb);
            return Integer.compare((int) ranks.get(b)[1], (int) ranks.get(a)[1]);
        });
        ConfigStore.data.caves.removeIf(c -> !c.saved);
        int keep = 0;
        for (Comp c : list) {
            if (keep++ >= 40) break;
            Object[] m = ranks.get(c);
            CaveRec rec = new CaveRec();
            rec.dim = "overworld";
            rec.x = (chunkMinX * 16) + c.pickX * 4 + 2;
            rec.z = (chunkMinZ * 16) + c.pickZ * 4 + 2;
            rec.y = baseY + c.pickY * 4 + 3;
            rec.rank = (String) m[0]; rec.volume = (int) m[1]; rec.width = (int) m[2]; rec.clearance = (int) m[3];
            int spanY = (c.maxY - c.minY + 1) * 4;
            double score = c.lavaAdj * 3.0 + c.waterAdj + (spanY > 40 ? c.cells / 10.0 : 0);
            double rel = score / Math.max(1, c.cells);
            rec.hazard = rel < 0.02 ? 0 : rel < 0.1 ? 1 : rel < 0.3 ? 2 : 3;
            ConfigStore.data.caves.add(rec);
            META.put(rec.id, new Meta(c.id, c.minX, c.maxX, c.minZ, c.maxZ));
        }
        ranks.clear();
        state = State.DONE; progress = 1f;
        status = keep == 0 ? "No large caves found in the loaded area. Walk somewhere else or raise the radius." : "Found " + Math.min(keep, 40) + " cave(s). Estimates only.";
        ConfigStore.save();
        cell = null; queue = null; comps.clear();   // label[] is kept so previews can be drawn
    }

    /** Builds a 24x24 top-down openness map for a cave found in this session. Cheap, done on demand. */
    public static void buildPreview(CaveRec rec) {
        Meta m = META.get(rec.id);
        if (m == null || label == null) return;
        int n = 24;
        byte[] p = new byte[n * n];
        int spanX = m.maxX - m.minX + 1, spanZ = m.maxZ - m.minZ + 1;
        for (int gz = 0; gz < n; gz++) for (int gx = 0; gx < n; gx++) {
            int xi = m.minX + gx * spanX / n, zi = m.minZ + gz * spanZ / n, count = 0;
            for (int y = 0; y < NY; y++) if (label[(y * NZ + zi) * NX + xi] == m.comp) count++;
            p[gz * n + gx] = (byte) Math.min(255, count * 255 / 12);
        }
        rec.preview = p; rec.pw = n; rec.ph = n;
    }

    public static String hazardLabel(int h) { return switch (h) { case 0 -> "None"; case 1 -> "Low"; case 2 -> "Medium"; default -> "High"; }; }
}
