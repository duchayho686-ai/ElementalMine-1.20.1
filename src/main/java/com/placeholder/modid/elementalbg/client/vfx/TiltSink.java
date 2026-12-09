package com.placeholder.modid.elementalbg.client.vfx;

/**
 * 0.14.0: wraps a sink and rotates everything drawn through it around a pivot by the aim pitch (about the
 * horizontal axis perpendicular to the facing). Lets the painters of aimed zones (cones, fans, rifts,
 * slashes, sweeps), which lay their forms out on the ground plane, follow a caster aiming up or down
 * without changing them. Pure Java; one reused instance, no allocation per frame.
 */
public final class TiltSink implements VfxSink {
    private VfxSink inner;
    private double px;
    private double py;
    private double pz;
    private double kx;
    private double kz;
    private double c;
    private double s;
    private final double[] out = new double[3];

    /** Points the wrapper at a sink and a rotation; {@code dirX / dirZ}: unit horizontal facing. */
    public TiltSink set(VfxSink inner, double px, double py, double pz, float dirX, float dirZ, float pitch) {
        this.inner = inner;
        this.px = px;
        this.py = py;
        this.pz = pz;
        this.kx = -dirZ;
        this.kz = dirX;
        this.c = Math.cos(pitch);
        this.s = Math.sin(pitch);
        return this;
    }

    private void rotVec(double vx, double vy, double vz) {
        double dot = kx * vx + kz * vz;
        double cx = -kz * vy;
        double cy = kz * vx - kx * vz;
        double cz = kx * vy;
        out[0] = vx * c + cx * s + kx * dot * (1.0D - c);
        out[1] = vy * c + cy * s;
        out[2] = vz * c + cz * s + kz * dot * (1.0D - c);
    }

    private void rotPoint(double x, double y, double z) {
        rotVec(x - px, y - py, z - pz);
        out[0] += px;
        out[1] += py;
        out[2] += pz;
    }

    @Override
    public void sprite(int sprite, double x, double y, double z, float size, float rotation, int argb, boolean additive) {
        rotPoint(x, y, z);
        inner.sprite(sprite, out[0], out[1], out[2], size, rotation, argb, additive);
    }

    @Override
    public void plane(int sprite, double x, double y, double z, float ux, float uy, float uz, float vx, float vy, float vz,
                      float size, int argb, boolean additive) {
        rotPoint(x, y, z);
        double ox = out[0];
        double oy = out[1];
        double oz = out[2];
        rotVec(ux, uy, uz);
        float au = (float) out[0];
        float av = (float) out[1];
        float aw = (float) out[2];
        rotVec(vx, vy, vz);
        inner.plane(sprite, ox, oy, oz, au, av, aw, (float) out[0], (float) out[1], (float) out[2], size, argb, additive);
    }

    @Override
    public void beam(int sprite, double ax, double ay, double az, double bx, double by, double bz, float widthA, float widthB,
                     int argbA, int argbB, boolean additive) {
        rotPoint(ax, ay, az);
        double x0 = out[0];
        double y0 = out[1];
        double z0 = out[2];
        rotPoint(bx, by, bz);
        inner.beam(sprite, x0, y0, z0, out[0], out[1], out[2], widthA, widthB, argbA, argbB, additive);
    }

    @Override
    public void quad(int sprite, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2,
                     double z2, double x3, double y3, double z3, int argb, boolean additive) {
        rotPoint(x0, y0, z0);
        double a0 = out[0];
        double b0 = out[1];
        double c0 = out[2];
        rotPoint(x1, y1, z1);
        double a1 = out[0];
        double b1 = out[1];
        double c1 = out[2];
        rotPoint(x2, y2, z2);
        double a2 = out[0];
        double b2 = out[1];
        double c2 = out[2];
        rotPoint(x3, y3, z3);
        inner.quad(sprite, a0, b0, c0, a1, b1, c1, a2, b2, c2, out[0], out[1], out[2], argb, additive);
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
