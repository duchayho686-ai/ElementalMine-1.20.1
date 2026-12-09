package com.placeholder.modid.elementalbg.spell;

/**
 * 0.11.0 batch 2 timings and deterministic helpers shared by the server logic
 * ({@code entity.ZoneMechanics2}) and the client painter ({@code client.vfx.Batch2Forms}), so both
 * sides agree without sending packets. Pure Java (no Minecraft classes).
 */
public final class ZoneTimings2 {
    public static final int GEYSER_COUNT = 5;
    public static final int GEYSER_START = 4;
    public static final int GEYSER_STEP = 5;
    public static final float GEYSER_FIRST = 3.0F;
    public static final float GEYSER_SPACING = 3.4F;
    public static final int GEYSERS_LIFE = GEYSER_START + GEYSER_COUNT * GEYSER_STEP + 12;

    public static final int BURST_AT = 20;
    public static final int BURST_LIFE = 28;

    public static final int VINES_HOOK = 4;
    public static final int VINES_SHOCK = 16;
    public static final int WEB_HOOK = 6;
    public static final int WEB_SHOCK = 10;
    public static final int WEB_END_BEFORE = 10;

    public static final int MIRROR_BEAM_EVERY = 20;
    public static final int CHAIN_PULSE = 10;

    public static final int FLOOD_SPREAD = 30;
    public static final int FLOOD_BOMB_START = 16;
    public static final int FLOOD_BOMB_EVERY = 6;
    public static final int FLOOD_BOMB_FALL = 10;
    public static final int FLOOD_END_BEFORE = 12;

    public static final int ICE_AGE_FREEZE = 40;
    public static final int ICE_AGE_SHATTER = 84;
    public static final int ICE_AGE_LIFE = 94;

    public static final int[] CATHEDRAL_RINGS = {4, 10, 16};
    public static final int CATHEDRAL_CAGE = 20;
    public static final int CATHEDRAL_SHATTER = 80;
    public static final int CATHEDRAL_LIFE = 92;

    public static final int SWEEP_START = 12;
    public static final int SWEEP_END = 62;
    public static final int SWEEP_LIFE = 72;
    public static final float SWEEP_HALF_ANGLE = (float) Math.toRadians(55.0D);

    public static final int LEGION_START = 12;
    public static final int LEGION_EVERY = 3;
    public static final int LEGION_END_BEFORE = 12;

    private ZoneTimings2() {
    }

    /** Distance of geyser {@code i} from the start point along the cast direction. */
    public static float geyserDistance(int i) {
        return GEYSER_FIRST + i * GEYSER_SPACING;
    }

    /** Ring k of the crystal cathedral (radius fraction). */
    public static float cathedralRing(int k) {
        return 0.35F + 0.3F * k;
    }

    /** Plasma sweep: beam angle (radians, relative to the cast direction) at tick {@code t}. */
    public static float sweepAngle(float t) {
        float p = (t - SWEEP_START) / (float) (SWEEP_END - SWEEP_START);
        p = Math.max(0.0F, Math.min(1.0F, p));
        float e = p * p * (3.0F - 2.0F * p);
        return -SWEEP_HALF_ANGLE + 2.0F * SWEEP_HALF_ANGLE * e;
    }

    public static float sweepLength(float range) {
        return Math.max(16.0F, Math.min(36.0F, range));
    }

    /** Lava flood: index of the bomb that lands at tick t, or -1. */
    public static int floodBombAt(int t, int lifetime) {
        if (t < FLOOD_BOMB_START || t >= lifetime - FLOOD_END_BEFORE || (t - FLOOD_BOMB_START) % FLOOD_BOMB_EVERY != 0) {
            return -1;
        }
        return (t - FLOOD_BOMB_START) / FLOOD_BOMB_EVERY;
    }

    public static int floodBombLandTick(int k) {
        return FLOOD_BOMB_START + k * FLOOD_BOMB_EVERY;
    }

    /** Offsets (x, z) of lava bomb k inside radius r, deterministic. */
    public static void floodBomb(int k, float r, float[] out) {
        float a = hash(k, 17) * (float) (Math.PI * 2.0D);
        float d = r * (0.2F + 0.8F * (float) Math.sqrt(hash(k, 29)));
        out[0] = (float) Math.cos(a) * d;
        out[1] = (float) Math.sin(a) * d;
    }

    /** 0..1 hash. */
    public static float hash(int k, int salt) {
        int h = k * 0x9E3779B1 + salt * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }
}
