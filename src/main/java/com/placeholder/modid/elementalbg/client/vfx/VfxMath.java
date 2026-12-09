package com.placeholder.modid.elementalbg.client.vfx;

/**
 * Lookup-table trigonometry and deterministic hashing for the VFX painter: no Math.sin/cos and
 * no Random allocation per frame. Same seed gives the same layout every frame (no flicker).
 */
public final class VfxMath {
    public static final int LUT = 1024;
    private static final int MASK = LUT - 1;
    private static final float[] SIN = new float[LUT];
    public static final float TAU = (float) (Math.PI * 2.0D);
    private static final float TO_INDEX = LUT / TAU;

    static {
        for (int i = 0; i < LUT; i++) {
            SIN[i] = (float) Math.sin(i * TAU / LUT);
        }
    }

    private VfxMath() {
    }

    public static float sin(float rad) {
        return SIN[(int) (rad * TO_INDEX) & MASK];
    }

    public static float cos(float rad) {
        return SIN[((int) (rad * TO_INDEX) + LUT / 4) & MASK];
    }

    /** Hash of (seed, a, b) mapped to [0, 1). */
    public static float rand(int seed, int a, int b) {
        int h = seed * 0x9E3779B1 + a * 0x85EBCA6B + b * 0xC2B2AE35;
        h ^= h >>> 16;
        h *= 0x7FEB352D;
        h ^= h >>> 15;
        h *= 0x846CA68B;
        h ^= h >>> 16;
        return (h >>> 8) * (1.0F / 16777216.0F);
    }

    /** Signed variant in [-1, 1). */
    public static float srand(int seed, int a, int b) {
        return rand(seed, a, b) * 2.0F - 1.0F;
    }

    public static float clamp01(float v) {
        return v < 0.0F ? 0.0F : (v > 1.0F ? 1.0F : v);
    }

    public static float easeOut(float t) {
        float i = 1.0F - clamp01(t);
        return 1.0F - i * i;
    }

    public static float easeOutCubic(float t) {
        float i = 1.0F - clamp01(t);
        return 1.0F - i * i * i;
    }

    public static float easeIn(float t) {
        float c = clamp01(t);
        return c * c;
    }

    /** 0 -> 1 -> 0 bump, peak at {@code peak}. */
    public static float bump(float t, float peak) {
        t = clamp01(t);
        return t < peak ? t / peak : 1.0F - (t - peak) / (1.0F - peak);
    }

    /** Fade in over [0, in], hold, fade out over [1 - out, 1]. */
    public static float fade(float t, float in, float out) {
        t = clamp01(t);
        float a = in > 0.0F ? clamp01(t / in) : 1.0F;
        float b = out > 0.0F ? clamp01((1.0F - t) / out) : 1.0F;
        return Math.min(a, b);
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
