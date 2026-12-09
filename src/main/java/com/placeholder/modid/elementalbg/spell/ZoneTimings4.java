package com.placeholder.modid.elementalbg.spell;

/**
 * 0.13.0 batch 4 timings shared by the server mechanics ({@code ZoneMechanics4}) and the client painter
 * ({@code Batch4Forms}), so what you see lands on the tick it hits. Pure Java (no Minecraft classes).
 */
public final class ZoneTimings4 {
    // Void
    public static final int RIFT_OPEN = 6;
    public static final int GATE_LIFE = 160;
    public static final int ERASURE_AT = 40;
    public static final int ERASURE_LIFE = 64;
    // Spectrum
    public static final int FAN_LIFE = 44;
    public static final int FAN_BEAMS = 7;
    /** Half opening of the rainbow fan, in radians. */
    public static final double FAN_HALF = 0.8D;
    public static final int CASCADE_START = 14;
    public static final int CASCADE_EVERY = 6;
    public static final int CASCADE_FINAL = CASCADE_START + CASCADE_EVERY * FAN_BEAMS + 10;
    public static final int CASCADE_LIFE = CASCADE_FINAL + 16;
    // Space
    public static final int SLASH_AT = 4;
    public static final int SLASH_LIFE = 44;
    public static final int SINGULARITY_BLAST = 84;
    public static final int SINGULARITY_LIFE = 100;
    // Reaper
    public static final int MARK_AT = 4;
    public static final int MARK_REAP = 44;
    public static final int MARK_LIFE = 54;
    public static final int SPIN_LIFE = 34;
    public static final int[] REAPER_SWINGS = {18, 36, 54};
    public static final int REAPER_FINAL = 72;
    public static final int REAPER_LIFE = 88;
    // Chaos
    public static final int CHAOS_EVERY = 10;
    public static final int CHAOS_RAIN_EVERY = 3;
    // Explosion
    public static final int BOMB_FUSE = 50;
    public static final int BOMB_LIFE = BOMB_FUSE + 16;
    public static final int MINES = 6;
    public static final int MINE_ARM = 12;
    public static final int NUKE_BLAST = 56;
    public static final int NUKE_LIFE = 130;
    // Angel
    public static final int PURIFY_AT = 3;
    public static final int PURIFY_LIFE = 30;
    public static final int PILLAR_SLAM = 26;
    public static final int PILLAR_LIFE = 96;
    // Slime
    public static final int GIANT_LAND = 24;
    public static final int GIANT_HOPS = 5;
    public static final int GIANT_HOP_EVERY = 12;
    public static final int GIANT_SPLITS = 6;
    public static final int GIANT_LIFE = GIANT_LAND + GIANT_HOPS * GIANT_HOP_EVERY + 10;
    // Technology
    public static final int SALVO_LOCK = 10;
    public static final int SALVO_FIRST = 22;
    public static final int SALVO_EVERY = 3;
    public static final int SALVO_MISSILES = 8;
    public static final int SALVO_LIFE = SALVO_FIRST + SALVO_EVERY * SALVO_MISSILES + 12;
    public static final int ARRAY_LOCK = 16;
    public static final int ARRAY_FIRE = 30;
    public static final int ARRAY_FINAL = 96;
    public static final int ARRAY_LIFE = 112;
    public static final int ARRAY_BEAMS = 5;
    // Creation
    public static final int TURRET_EVERY = 10;
    public static final int FORTRESS_TURRETS = 4;
    public static final int FORTRESS_FIRE_EVERY = 8;
    // Solar
    public static final int SUN_RISE = 20;
    public static final int SUN_COLLAPSE = 120;
    public static final int SUN_LIFE = 138;
    /** Height the artificial sun hovers at. */
    public static final double SUN_HEIGHT = 9.0D;

    private ZoneTimings4() {
    }

    /** Index of the spectrum cascade beam that lands on tick {@code t}, or -1. */
    public static int cascadeAt(int t) {
        if (t < CASCADE_START || (t - CASCADE_START) % CASCADE_EVERY != 0) {
            return -1;
        }
        int i = (t - CASCADE_START) / CASCADE_EVERY;
        return i < FAN_BEAMS ? i : -1;
    }

    /** Index of the missile that lands on tick {@code t}, or -1. */
    public static int missileAt(int t) {
        if (t < SALVO_FIRST || (t - SALVO_FIRST) % SALVO_EVERY != 0) {
            return -1;
        }
        int i = (t - SALVO_FIRST) / SALVO_EVERY;
        return i < SALVO_MISSILES ? i : -1;
    }

    /** Index of the slime hop that lands on tick {@code t}, or -1. */
    public static int hopAt(int t) {
        if (t <= GIANT_LAND || (t - GIANT_LAND) % GIANT_HOP_EVERY != 0) {
            return -1;
        }
        int i = (t - GIANT_LAND) / GIANT_HOP_EVERY - 1;
        return i < GIANT_HOPS ? i : -1;
    }

    /** Fraction of the radius the split slimes reach on hop {@code hop} (0 = first hop after the crash). */
    public static double hopDist(int hop) {
        return 0.3D + 0.17D * (hop + 1);
    }

    /** Angle offset of rainbow fan beam {@code i} at tick {@code t} (radians, relative to the facing). */
    public static double fanAngle(int i, float t) {
        double base = -FAN_HALF + 2.0D * FAN_HALF * i / (FAN_BEAMS - 1);
        return base + Math.sin(t * 0.22D) * 0.35D;
    }

    /** Horizontal unit offset (x, z) of mine {@code i} on the ring of a minefield. */
    public static double mineX(int i) {
        return Math.cos(i * Math.PI * 2.0D / MINES + 0.3D);
    }

    public static double mineZ(int i) {
        return Math.sin(i * Math.PI * 2.0D / MINES + 0.3D);
    }

    /** Fraction of the radius at which mine {@code i} sits (alternating inner / outer ring). */
    public static double mineDist(int i) {
        return i % 2 == 0 ? 0.65D : 0.35D;
    }
}
