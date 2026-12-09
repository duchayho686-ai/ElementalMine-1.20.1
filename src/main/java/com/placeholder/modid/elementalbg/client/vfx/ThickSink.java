package com.placeholder.modid.elementalbg.client.vfx;

/**
 * 0.21.0: makes shots and beams read thicker and denser without touching the 34 element painters. Wraps a sink:
 * every sprite and ribbon drawn through it is {@code scale} times bigger / wider, and every additive ribbon (and
 * every other additive sprite) gets a soft halo copy around it, so a beam has a glowing body and a bolt a dense
 * core. One reused instance, no allocation per frame.
 */
public final class ThickSink implements VfxSink {
    private VfxSink inner;
    private float scale;
    private float halo;
    private int count;

    /** @param scale size factor of everything drawn; @param halo alpha of the extra soft halo (0 = none) */
    public ThickSink set(VfxSink inner, float scale, float halo) {
        this.inner = inner;
        this.scale = scale;
        this.halo = halo;
        return this;
    }

    private static int fade(int argb, float f) {
        int a = Math.round(((argb >>> 24) & 255) * f);
        return (Math.min(255, a) << 24) | (argb & 0xFFFFFF);
    }

    @Override
    public void sprite(int sprite, double x, double y, double z, float size, float rotation, int argb, boolean additive) {
        inner.sprite(sprite, x, y, z, size * scale, rotation, argb, additive);
        if (additive && halo > 0.0F && (++count & 1) == 0) {
            inner.sprite(VfxSprite.GLOW, x, y, z, size * scale * 1.7F, 0.0F, fade(argb, halo), true);
        }
    }

    @Override
    public void plane(int sprite, double x, double y, double z, float ux, float uy, float uz, float vx, float vy, float vz,
                      float size, int argb, boolean additive) {
        inner.plane(sprite, x, y, z, ux, uy, uz, vx, vy, vz, size * scale, argb, additive);
    }

    @Override
    public void beam(int sprite, double ax, double ay, double az, double bx, double by, double bz, float widthA, float widthB,
                     int argbA, int argbB, boolean additive) {
        inner.beam(sprite, ax, ay, az, bx, by, bz, widthA * scale, widthB * scale, argbA, argbB, additive);
        if (additive && halo > 0.0F) {
            inner.beam(VfxSprite.BEAM, ax, ay, az, bx, by, bz, widthA * scale * 1.9F, widthB * scale * 1.9F,
                    fade(argbA, halo), fade(argbB, halo), true);
        }
    }

    @Override
    public void quad(int sprite, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2,
                     double z2, double x3, double y3, double z3, int argb, boolean additive) {
        inner.quad(sprite, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, argb, additive);
    }

    @Override
    public double camX() {
        return inner.camX();
    }

    @Override
    public double camY() {
        return inner.camY();
    }

    @Override
    public double camZ() {
        return inner.camZ();
    }
}
