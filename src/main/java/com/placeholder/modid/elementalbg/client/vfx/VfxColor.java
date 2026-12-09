package com.placeholder.modid.elementalbg.client.vfx;

/** Packed ARGB helpers; alpha is used as intensity. */
public final class VfxColor {
    private VfxColor() {
    }

    public static int argb(float a, int rgb) {
        int ai = (int) (VfxMath.clamp01(a) * 255.0F + 0.5F);
        return (ai << 24) | (rgb & 0xFFFFFF);
    }

    public static int alpha(int argb) {
        return argb >>> 24;
    }

    public static int withAlpha(int argb, float factor) {
        int a = (int) ((argb >>> 24) * VfxMath.clamp01(factor) + 0.5F);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    public static int lerpRgb(int a, int b, float t) {
        t = VfxMath.clamp01(t);
        int r = (int) (((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int g = (int) (((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int bl = (int) ((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Mixes toward white (for hot cores). */
    public static int hot(int rgb, float t) {
        return lerpRgb(rgb, 0xFFFFFF, t);
    }

    public static int scale(int rgb, float f) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * f));
        int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * f));
        int b = Math.min(255, (int) ((rgb & 0xFF) * f));
        return (r << 16) | (g << 8) | b;
    }

    /** Fully saturated hue (0..1) for rainbow styles. */
    public static int hue(float h) {
        h = h - (float) Math.floor(h);
        float r = VfxMath.clamp01(Math.abs(h * 6.0F - 3.0F) - 1.0F);
        float g = VfxMath.clamp01(2.0F - Math.abs(h * 6.0F - 2.0F));
        float b = VfxMath.clamp01(2.0F - Math.abs(h * 6.0F - 4.0F));
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }
}
