package com.placeholder.modid.elementalbg.spell;

/**
 * 0.12.0 batch 3 timings shared by the server mechanics ({@code ZoneMechanics3}) and the client painter
 * ({@code Batch3Forms}), so what you see lands on the tick it hits. Pure Java (no Minecraft classes).
 */
public final class ZoneTimings3 {
    // Gravity
    /** The well implodes this many ticks before it ends. */
    public static final int WELL_IMPLODE_BEFORE = 10;
    public static final int PRESS_SLAM = 4;
    public static final int METEOR_LIFT_END = 34;
    public static final int METEOR_FALL_START = 30;
    public static final int METEOR_LAND = 50;
    public static final int METEOR_LIFE = 100;
    /** Height the lifted enemies float at before the meteor lands. */
    public static final double METEOR_HOVER = 5.0D;
    // Light
    public static final int FLASH_AT = 8;
    public static final int FLASH_LIFE = 30;
    public static final int LANCES_START = 14;
    public static final int LANCES_EVERY = 5;
    public static final int LANCES_FINAL_BEFORE = 12;
    // Darkness
    public static final int PIT_OPEN = 8;
    public static final int PIT_ERUPT_BEFORE = 10;
    public static final int ABYSS_HAND_EVERY = 15;
    public static final int ABYSS_COLLAPSE_BEFORE = 12;
    // Nightmare
    public static final int AMBUSH_MARK = 4;
    public static final int AMBUSH_FIRST = 10;
    public static final int AMBUSH_EVERY = 6;
    public static final int AMBUSH_STRIKES = 5;
    public static final int AMBUSH_LIFE = AMBUSH_FIRST + AMBUSH_EVERY * AMBUSH_STRIKES + 8;
    public static final int REALM_STRIKE_START = 10;
    public static final int REALM_STRIKE_EVERY = 5;
    public static final int REALM_SCREAM_BEFORE = 12;
    // Time
    public static final int COLLAPSE_FORM = 10;
    public static final int COLLAPSE_RELEASE = 90;
    public static final int COLLAPSE_LIFE = 104;
    // Phoenix
    public static final int[] REBIRTH_PULSES = {8, 38, 68};
    public static final int REBIRTH_LIFE = 96;
    // Dragon
    public static final int ROAR_AT = 3;
    public static final int ROAR_LIFE = 24;
    public static final int[] CLAW_HITS = {6, 10, 14};
    public static final int CLAW_LIFE = 20;
    public static final int FORM_TRAMPLE_EVERY = 6;
    public static final int FORM_BREATH_EVERY = 10;

    private ZoneTimings3() {
    }

    /** Index of the light lance that lands on tick {@code t}, or -1. */
    public static int lanceAt(int t, int life) {
        if (t < LANCES_START || t >= life - LANCES_FINAL_BEFORE || (t - LANCES_START) % LANCES_EVERY != 0) {
            return -1;
        }
        return (t - LANCES_START) / LANCES_EVERY;
    }

    /** Fallback landing spot of lance {@code k} when nobody is in range (offsets x, z in out). */
    public static void lancePoint(int k, float radius, float[] out) {
        double ang = hash(k, 3) * Math.PI * 2.0D;
        double d = radius * (0.2D + 0.75D * Math.sqrt(hash(k, 7)));
        out[0] = (float) (Math.cos(ang) * d);
        out[1] = (float) (Math.sin(ang) * d);
    }

    /** Meteor height above the ground at tick t (falls from 28 blocks between FALL_START and LAND). */
    public static double meteorHeight(float t) {
        if (t <= METEOR_FALL_START) {
            return 28.0D;
        }
        float f = Math.min(1.0F, (t - METEOR_FALL_START) / (float) (METEOR_LAND - METEOR_FALL_START));
        return 28.0D * (1.0D - f * f);
    }

    /** 0..1 deterministic hash. */
    public static float hash(int k, int salt) {
        int h = k * 0x9E3779B1 + salt * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }
}
