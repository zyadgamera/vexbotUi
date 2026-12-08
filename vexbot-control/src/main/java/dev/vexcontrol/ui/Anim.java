package dev.vexcontrol.ui;

import dev.vexcontrol.config.ConfigStore;

import java.util.Arrays;

/**
 * Lightweight time-based tweens keyed by int. Primitive open-addressing table: no boxing and no
 * allocation per frame (the old hover map boxed an Integer and a Float for every widget every frame).
 * Honours the "animations" and "animation speed" settings.
 */
public final class Anim {
    private static final class S { float cur, from, to, dur; long t0; boolean init; }
    private static final int CAP = 4096;
    private static final int[] KEYS = new int[CAP];
    private static final S[] VALS = new S[CAP];
    private static int used = 0;
    private Anim() {}

    public static float easeOutCubic(float t) { float u = 1f - t; return 1f - u * u * u; }
    public static float easeInOutCubic(float t) { return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f; }
    public static float easeOutBack(float t) { float c1 = 1.70158f, c3 = c1 + 1f, u = t - 1f; return 1f + c3 * u * u * u + c1 * u * u; }

    private static boolean enabled() { return ConfigStore.data.animations; }
    private static float speed() { return Math.max(0.25f, Math.min(3f, ConfigStore.data.animSpeed)); }

    private static S slot(int key) {
        if (used > CAP * 7 / 10) reset();
        int i = (key * 0x9E3779B1) >>> 20;
        while (VALS[i] != null && KEYS[i] != key) i = (i + 1) & (CAP - 1);
        if (VALS[i] == null) { VALS[i] = new S(); KEYS[i] = key; used++; }
        return VALS[i];
    }

    public static void reset() { Arrays.fill(VALS, null); used = 0; }

    /** Tween towards target over durMs (scaled by the speed setting). First sight snaps to the target. */
    public static float to(int key, float target, float durMs) {
        S s = slot(key);
        if (!s.init) { s.init = true; s.cur = s.from = s.to = target; return target; }
        if (!enabled()) { s.cur = s.from = s.to = target; return target; }
        long now = System.currentTimeMillis();
        if (s.to != target) { s.from = s.cur; s.to = target; s.t0 = now; s.dur = Math.max(1f, durMs / speed()); }
        if (s.cur != s.to) {
            float p = (now - s.t0) / s.dur;
            s.cur = p >= 1f ? s.to : s.from + (s.to - s.from) * easeOutCubic(p);
        }
        return s.cur;
    }

    /** Restarts a 0 -> 1 tween (page switches, window open). */
    public static void restart(int key) {
        S s = slot(key);
        s.init = true; s.cur = s.from = 0f; s.to = 1f; s.t0 = System.currentTimeMillis(); s.dur = 1f;
    }

    /** Quick press flash: jumps to 1 and decays to 0. */
    public static void pulse(int key) {
        S s = slot(key ^ 0x5bd1e995);
        s.init = true; s.cur = s.from = 1f; s.to = 0f; s.t0 = System.currentTimeMillis(); s.dur = Math.max(1f, 240f / speed());
    }

    public static float pulseValue(int key) { return to(key ^ 0x5bd1e995, 0f, 240f); }
}
