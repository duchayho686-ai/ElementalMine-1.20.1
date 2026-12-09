package com.placeholder.modid.elementalbg.client.vfx;

import static com.placeholder.modid.elementalbg.client.vfx.VfxColor.argb;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.TAU;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOutCubic;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.*;

/**
 * 0.9.0: library of big "signature" shapes built from the sink primitives: tornado funnels,
 * curling waves, hourglasses, gravity circles, suns, birds, lightning from the sky, rock / ice /
 * crystal spikes, tentacles, trees, mushroom clouds, aurora curtains, galaxies, eyes... Every
 * element combines a few of them in {@link ElementForms} so each one has its own silhouette.
 * <p>
 * Pure Java, no allocation per call (scratch arrays are static, render thread only), trigonometry
 * through the {@link VfxMath} lookup table.
 */
public final class FormPrims {
    static final boolean ADD = true;
    static final boolean ALPHA = false;
    private static final float PI = (float) Math.PI;
    private static final float LX = 0.42F;
    private static final float LY = 0.82F;
    private static final float LZ = 0.39F;
    private static final float[] PROFILE = new float[16];

    private FormPrims() {
    }

    // ================================================================== solid helpers

    private static float shadeOf(float nx, float ny, float nz) {
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1.0E-6F) {
            return 0.6F;
        }
        float d = Math.abs(nx * LX + ny * LY + nz * LZ) / l;
        return 0.45F + 0.55F * d;
    }

    /** Flat-shaded solid triangle (alpha blended). */
    public static void solidTri(VfxSink s, double ax, double ay, double az, double bx, double by, double bz,
                                double cx, double cy, double cz, int rgb, float a) {
        if (a <= 0.02F) {
            return;
        }
        float ux = (float) (bx - ax), uy = (float) (by - ay), uz = (float) (bz - az);
        float vx = (float) (cx - ax), vy = (float) (cy - ay), vz = (float) (cz - az);
        int col = VfxColor.scale(rgb, shadeOf(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx));
        s.quad(VfxSprite.SOLID, ax, ay, az, bx, by, bz, cx, cy, cz, cx, cy, cz, argb(a, col), ALPHA);
    }

    /**
     * Four-sided spike (rock / ice / crystal obelisk): base square of half-width {@code w} at
     * (x, y, z), tip at height {@code h}, leaning by (leanX, leanZ) and turned by {@code yaw}.
     */
    public static void spike(VfxSink s, double x, double y, double z, float h, float w, float yaw, float leanX,
                             float leanZ, int rgb, int tipRgb, float a) {
        if (a <= 0.02F || h <= 0.02F) {
            return;
        }
        double tx = x + leanX * h;
        double ty = y + h;
        double tz = z + leanZ * h;
        float c = cos(yaw) * w;
        float sn = sin(yaw) * w;
        // base corners
        double x0 = x + c, z0 = z + sn;
        double x1 = x - sn, z1 = z + c;
        double x2 = x - c, z2 = z - sn;
        double x3 = x + sn, z3 = z - c;
        int mid = VfxColor.lerpRgb(rgb, tipRgb, 0.5F);
        solidTri(s, x0, y, z0, x1, y, z1, tx, ty, tz, rgb, a);
        solidTri(s, x1, y, z1, x2, y, z2, tx, ty, tz, mid, a);
        solidTri(s, x2, y, z2, x3, y, z3, tx, ty, tz, rgb, a);
        solidTri(s, x3, y, z3, x0, y, z0, tx, ty, tz, mid, a);
    }

    /** Crystal prism: six-sided column with a pointed tip, glowing edges. */
    public static void prism(VfxSink s, double x, double y, double z, float h, float w, float yaw, float leanX, float leanZ,
                             int body, int edge, float a) {
        if (a <= 0.02F || h <= 0.05F) {
            return;
        }
        float bodyH = h * 0.72F;
        double topX = x + leanX * bodyH;
        double topY = y + bodyH;
        double topZ = z + leanZ * bodyH;
        double tipX = x + leanX * h;
        double tipY = y + h;
        double tipZ = z + leanZ * h;
        for (int k = 0; k < 6; k++) {
            float a0 = yaw + k * TAU / 6.0F;
            float a1 = a0 + TAU / 6.0F;
            double bx0 = x + cos(a0) * w, bz0 = z + sin(a0) * w;
            double bx1 = x + cos(a1) * w, bz1 = z + sin(a1) * w;
            double tx0 = topX + cos(a0) * w, tz0 = topZ + sin(a0) * w;
            double tx1 = topX + cos(a1) * w, tz1 = topZ + sin(a1) * w;
            int col = k % 2 == 0 ? body : VfxColor.lerpRgb(body, edge, 0.35F);
            solidTri(s, bx0, y, bz0, bx1, y, bz1, tx1, topY, tz1, col, a * 0.7F);
            solidTri(s, bx0, y, bz0, tx1, topY, tz1, tx0, topY, tz0, col, a * 0.7F);
            solidTri(s, tx0, topY, tz0, tx1, topY, tz1, tipX, tipY, tipZ, VfxColor.hot(col, 0.2F), a * 0.75F);
        }
        beam(s, x, y, z, tipX, tipY, tipZ, w * 0.5F, edge, a * 0.5F);
        glow(s, tipX, tipY, tipZ, w * 2.4F, edge, a * 0.6F);
    }


    /**
     * Four-sided needle (icicle, crystal spear, thorn, light lance) from the base (x, y, z) along
     * the unit direction d, {@code len} long, half-width {@code w}, turned by {@code roll}.
     */
    public static void needle(VfxSink s, double x, double y, double z, float dx, float dy, float dz, float len, float w,
                              float roll, int rgb, int tipRgb, float a) {
        if (a <= 0.02F || len <= 0.02F) {
            return;
        }
        basis(dx, dy, dz);
        float bu1 = ux, bu2 = uy, bu3 = uz, bv1 = vx, bv2 = vy, bv3 = vz;
        double tx = x + dx * len, ty = y + dy * len, tz = z + dz * len;
        // short back point so the needle is a bipyramid (diamond profile)
        double bx = x - dx * len * 0.18F, by = y - dy * len * 0.18F, bz = z - dz * len * 0.18F;
        double[] c = NEEDLE;
        for (int k = 0; k < 4; k++) {
            float ang = roll + k * PI * 0.5F;
            float cu = cos(ang) * w, cv = sin(ang) * w;
            c[k * 3] = x + bu1 * cu + bv1 * cv;
            c[k * 3 + 1] = y + bu2 * cu + bv2 * cv;
            c[k * 3 + 2] = z + bu3 * cu + bv3 * cv;
        }
        int mid = VfxColor.lerpRgb(rgb, tipRgb, 0.5F);
        for (int k = 0; k < 4; k++) {
            int n = (k + 1) & 3;
            solidTri(s, c[k * 3], c[k * 3 + 1], c[k * 3 + 2], c[n * 3], c[n * 3 + 1], c[n * 3 + 2], tx, ty, tz,
                    k % 2 == 0 ? rgb : mid, a);
            solidTri(s, c[k * 3], c[k * 3 + 1], c[k * 3 + 2], c[n * 3], c[n * 3 + 1], c[n * 3 + 2], bx, by, bz,
                    VfxColor.scale(rgb, 0.8F), a);
        }
        beam(s, x, y, z, tx, ty, tz, w * 0.6F, tipRgb, a * 0.45F);
    }

    private static final double[] NEEDLE = new double[12];

    /** Shaded cube with a custom color (rock, bomb, grenade). */
    public static void cube(VfxSink s, double x, double y, double z, float size, float yaw, float pitch, int rgb, float a) {
        VfxPrims.solidCube(s, x, y, z, size, yaw, pitch, rgb, a);
    }

    // ================================================================== air

    /**
     * Tornado funnel: bands of curved wind streaks stacked from the ground (radius r0) to the
     * top (radius r1), the whole column swaying. {@code debris} sprites orbit inside.
     */
    public static void tornado(VfxSink s, double x, double y, double z, float h, float r0, float r1, float a, float spin,
                               int main, int acc, int dust, float alpha, int seed, int debris) {
        if (alpha <= 0.01F) {
            return;
        }
        int bands = 13;
        // translucent funnel shell gives the column a body (dust-coloured, alpha blended)
        int ringSeg = 14;
        for (int i = 0; i < bands - 1; i++) {
            float f0 = i / (float) (bands - 1);
            float f1 = (i + 1) / (float) (bands - 1);
            float ra = r0 + (r1 - r0) * (float) Math.pow(f0, 1.6D);
            float rb = r0 + (r1 - r0) * (float) Math.pow(f1, 1.6D);
            double ax = x + sin(a * 0.05F + f0 * 2.6F) * h * 0.06F * f0;
            double az = z + cos(a * 0.04F + f0 * 2.1F) * h * 0.06F * f0;
            double bx = x + sin(a * 0.05F + f1 * 2.6F) * h * 0.06F * f1;
            double bz = z + cos(a * 0.04F + f1 * 2.1F) * h * 0.06F * f1;
            double ya = y + f0 * h;
            double yb = y + f1 * h;
            float twist = a * spin * 0.2F;
            for (int k = 0; k < ringSeg; k++) {
                float t0 = twist + k * TAU / ringSeg + f0 * 1.5F;
                float t1 = twist + (k + 1) * TAU / ringSeg + f0 * 1.5F;
                float t2 = twist + (k + 1) * TAU / ringSeg + f1 * 1.5F;
                float t3 = twist + k * TAU / ringSeg + f1 * 1.5F;
                float stripe = 0.6F + 0.4F * sin(k * 2.2F + i * 1.3F + a * 0.15F);
                int col = VfxColor.lerpRgb(dust, main, 0.35F + 0.3F * stripe);
                s.quad(VfxSprite.SOLID, ax + cos(t0) * ra, ya, az + sin(t0) * ra, ax + cos(t1) * ra, ya, az + sin(t1) * ra,
                        bx + cos(t2) * rb, yb, bz + sin(t2) * rb, bx + cos(t3) * rb, yb, bz + sin(t3) * rb,
                        argb(alpha * (0.14F + 0.16F * stripe) * (1.0F - f0 * 0.4F), col), ALPHA);
            }
        }
        for (int i = 0; i < bands; i++) {
            float f = i / (float) (bands - 1);
            double yy = y + f * h;
            float rr = r0 + (r1 - r0) * (float) Math.pow(f, 1.6D);
            double sx = x + sin(a * 0.05F + f * 2.6F) * h * 0.06F * f;
            double sz = z + cos(a * 0.04F + f * 2.1F) * h * 0.06F * f;
            float rot = a * spin * (0.32F - f * 0.12F) + i * 0.9F;
            for (int arc = 0; arc < 3; arc++) {
                float start = rot + arc * TAU / 3.0F;
                float len = 1.3F + 0.5F * rand(seed, i, arc);
                int segs = 4;
                double px = sx + cos(start) * rr;
                double pz = sz + sin(start) * rr;
                double py = yy;
                for (int k = 1; k <= segs; k++) {
                    float ang = start + len * k / segs;
                    double nx = sx + cos(ang) * rr;
                    double nz = sz + sin(ang) * rr;
                    double ny = yy + 0.12D * rr * k / segs;
                    float w = (0.2F + 0.5F * rr / Math.max(1.0F, r1) + h * 0.008F) * (1.0F - (float) k / (segs + 1));
                    int col = arc == 0 ? acc : main;
                    beam(s, px, py, pz, nx, ny, nz, w * (1.0F + f), col, alpha * (0.55F + 0.35F * f));
                    px = nx;
                    py = ny;
                    pz = nz;
                }
            }
            if (i % 3 == 1) {
                shade(s, VfxSprite.SMOKE, sx, yy, sz, rr * 1.2F, rot, dust, alpha * 0.22F);
            }
        }
        // debris whirling inside the funnel
        for (int k = 0; k < 14; k++) {
            float f = (rand(seed, k, 7) + a * 0.006F * (1.0F + rand(seed, k, 8))) % 1.0F;
            float rr = (r0 + (r1 - r0) * f) * (0.75F + 0.3F * rand(seed, k, 9));
            float ang = a * spin * 0.35F * (1.3F - f * 0.5F) + rand(seed, k, 10) * TAU;
            double dx = x + cos(ang) * rr;
            double dz = z + sin(ang) * rr;
            sprite(s, debris, dx, y + f * h, dz, 0.18F + 0.25F * f + h * 0.01F, ang * 2.0F, k % 2 == 0 ? acc : main,
                    alpha * bump(f, 0.15F));
        }
        // ground dust ring and base glow
        flat(s, VfxSprite.SPIRAL, x, y + 0.05D, z, r0 * 2.4F + 0.8F, -a * spin * 0.2F, main, alpha * 0.55F, ADD);
        ringH(s, x, y + 0.08D, z, r0 * 2.0F + 0.6F, acc, alpha * 0.5F);
        for (int k = 0; k < 4; k++) {
            float ang = a * 0.07F + k * TAU / 4.0F;
            shade(s, VfxSprite.SMOKE, x + cos(ang) * r0 * 1.6F, y + 0.4D, z + sin(ang) * r0 * 1.6F, r0 + 0.6F, ang, dust,
                    alpha * 0.3F);
        }
    }

    /** Crescent wind blade spinning on the plane facing (nx, ny, nz). */
    public static void windBlade(VfxSink s, double x, double y, double z, float nx, float ny, float nz, float size, float rot,
                                 int main, int core, float alpha) {
        facing(s, VfxSprite.CRESCENT, x, y, z, nx, ny, nz, size, rot, main, alpha, ADD);
        facing(s, VfxSprite.CRESCENT, x, y, z, nx, ny, nz, size * 0.8F, rot + 0.15F, core, alpha * 0.8F, ADD);
        glow(s, x, y, z, size * 0.7F, main, alpha * 0.25F);
    }

    // ================================================================== water

    /**
     * Curling wave moving toward (fx, fz): a translucent sheet of {@code width} x {@code h} with a
     * foam crest and spray. (x, y, z) is the foot of the wave front.
     */
    public static void wave(VfxSink s, double x, double y, double z, float fx, float fz, float width, float h, float a,
                            int water, int light, int foam, float alpha, int seed) {
        if (alpha <= 0.01F || h <= 0.05F) {
            return;
        }
        float l = (float) Math.sqrt(fx * fx + fz * fz);
        if (l < 1.0E-4F) {
            fx = 0.0F;
            fz = 1.0F;
        } else {
            fx /= l;
            fz /= l;
        }
        float sx = -fz; // lateral axis
        float sz = fx;
        // profile (forward, up) of the curl, back to front
        float[] p = PROFILE;
        p[0] = -1.6F; p[1] = 0.0F;
        p[2] = -1.0F; p[3] = 0.35F;
        p[4] = -0.45F; p[5] = 0.72F;
        p[6] = 0.0F; p[7] = 0.98F;
        p[8] = 0.45F; p[9] = 1.06F;
        p[10] = 0.8F; p[11] = 0.92F;
        p[12] = 0.9F; p[13] = 0.7F;
        int pts = 7;
        int lat = 9;
        for (int j = 0; j < lat; j++) {
            float u0 = (j / (float) lat - 0.5F) * width;
            float u1 = ((j + 1) / (float) lat - 0.5F) * width;
            float e0 = edgeScale(j / (float) lat);
            float e1 = edgeScale((j + 1) / (float) lat);
            float w0 = 1.0F + 0.08F * sin(a * 0.35F + j * 1.3F);
            float w1 = 1.0F + 0.08F * sin(a * 0.35F + (j + 1) * 1.3F);
            for (int i = 0; i < pts - 1; i++) {
                float fa = p[i * 2] * h, ua = p[i * 2 + 1] * h;
                float fb = p[i * 2 + 2] * h, ub = p[i * 2 + 3] * h;
                double ax0 = x + fx * fa * e0 + sx * u0, ay0 = y + ua * e0 * w0, az0 = z + fz * fa * e0 + sz * u0;
                double ax1 = x + fx * fa * e1 + sx * u1, ay1 = y + ua * e1 * w1, az1 = z + fz * fa * e1 + sz * u1;
                double bx0 = x + fx * fb * e0 + sx * u0, by0 = y + ub * e0 * w0, bz0 = z + fz * fb * e0 + sz * u0;
                double bx1 = x + fx * fb * e1 + sx * u1, by1 = y + ub * e1 * w1, bz1 = z + fz * fb * e1 + sz * u1;
                float shadeK = 0.55F + 0.45F * (i / (float) (pts - 1));
                int col = VfxColor.lerpRgb(water, light, shadeK * shadeK * 0.55F);
                s.quad(VfxSprite.SOLID, ax0, ay0, az0, ax1, ay1, az1, bx1, by1, bz1, bx0, by0, bz0,
                        argb(alpha * (0.42F + 0.2F * shadeK), col), ALPHA);
            }
            // water streaks running up the back of the wave
            float uu = (u0 + u1) * 0.5F;
            float ee = (e0 + e1) * 0.5F;
            float flow = (a / 12.0F + rand(seed, j, 5)) % 1.0F;
            int seg0 = (int) (flow * (pts - 2));
            float sa = p[seg0 * 2] * h, sua = p[seg0 * 2 + 1] * h;
            float sb = p[seg0 * 2 + 2] * h, sub = p[seg0 * 2 + 3] * h;
            beam(s, x + fx * sa * ee + sx * uu, y + sua * ee + 0.05D, z + fz * sa * ee + sz * uu,
                    x + fx * sb * ee + sx * uu, y + sub * ee + 0.05D, z + fz * sb * ee + sz * uu, h * 0.07F + 0.1F, light,
                    alpha * 0.5F);
            // continuous white crest band
            double c0x = x + fx * p[8] * h * e0 + sx * u0, c0y = y + p[9] * h * e0 * w0, c0z = z + fz * p[8] * h * e0 + sz * u0;
            double c1x = x + fx * p[8] * h * e1 + sx * u1, c1y = y + p[9] * h * e1 * w1, c1z = z + fz * p[8] * h * e1 + sz * u1;
            beam(s, c0x, c0y, c0z, c1x, c1y, c1z, h * 0.16F + 0.15F, foam, alpha * 0.55F);
            // crest foam
            float fc = p[8] * h;
            float uc = p[9] * h;
            double cx = x + fx * fc * e0 + sx * u0;
            double cy = y + uc * e0 * w0;
            double cz = z + fz * fc * e0 + sz * u0;
            sprite(s, VfxSprite.SMOKE, cx, cy, cz, Math.min(2.2F, h * 0.16F * e0 + 0.2F), a * 0.05F + j, foam, alpha * 0.6F);
            glow(s, cx, cy, cz, Math.min(1.6F, h * 0.1F * e0 + 0.2F), light, alpha * 0.3F);
        }
        // spray off the lip
        for (int k = 0; k < 16; k++) {
            float u = srand(seed, k, 1) * 0.5F * width;
            float ph = (a / 10.0F + rand(seed, k, 2)) % 1.0F;
            float e = edgeScale(u / width + 0.5F);
            double bx = x + fx * (0.85F * h + ph * h * 0.9F) * e + sx * u;
            double by = y + h * e * (0.9F + ph * 0.5F - ph * ph * 1.1F);
            double bz = z + fz * (0.85F * h + ph * h * 0.9F) * e + sz * u;
            sprite(s, k % 3 == 0 ? VfxSprite.BUBBLE : VfxSprite.DROP, bx, by, bz, 0.12F + 0.1F * h * 0.1F, k, foam,
                    alpha * (1.0F - ph));
        }
        // churning base
        for (int k = 0; k < 5; k++) {
            float u = (k / 4.0F - 0.5F) * width;
            shade(s, VfxSprite.SMOKE, x + sx * u - fx * 0.6D, y + 0.3D, z + sz * u - fz * 0.6D, h * 0.35F + 0.4F,
                    a * 0.03F + k, foam, alpha * 0.35F);
        }
    }

    private static float edgeScale(float t) {
        float d = Math.abs(t - 0.5F) * 2.0F; // 0 center, 1 ends
        float d2 = d * d;
        return 1.0F - d2 * d2 * 0.55F;
    }

    /** Crown of water (or lava / acid / slime) splashing up from a point, t in 0..1. */
    public static void splashCrown(VfxSink s, double x, double y, double z, float r, float t, int main, int light,
                                   float alpha, int seed, int sprite) {
        if (alpha <= 0.01F) {
            return;
        }
        float e = easeOutCubic(t);
        float f = 1.0F - t;
        int n = 14;
        for (int k = 0; k < n; k++) {
            float ang = k * TAU / n + rand(seed, k, 1) * 0.3F;
            float rr = r * (0.3F + 0.8F * e);
            float hgt = r * 1.4F * (4.0F * t * (1.0F - t)) * (0.7F + 0.5F * rand(seed, k, 2));
            double bx = x + cos(ang) * rr;
            double bz = z + sin(ang) * rr;
            streak(s, bx, y + hgt, bz, x + cos(ang) * rr * 0.6D, y, z + sin(ang) * rr * 0.6D, 0.3F * f + 0.08F, 0.05F, main,
                    alpha * f);
            sprite(s, sprite, bx, y + hgt, bz, 0.22F + r * 0.05F, ang, light, alpha * f);
        }
        ringH(s, x, y + 0.06D, z, r * (0.3F + 1.1F * e), light, alpha * f);
        ringH(s, x, y + 0.07D, z, r * (0.2F + 0.7F * e), main, alpha * 0.8F * f);
    }

    /** Translucent bubble dome with ripples running over it. */
    public static void bubbleDome(VfxSink s, double x, double y, double z, float r, float a, int main, int light, float alpha) {
        shade(s, VfxSprite.BUBBLE, x, y, z, r * 1.03F, 0.0F, main, alpha * 0.35F);
        sprite(s, VfxSprite.BUBBLE, x, y, z, r * 1.05F, 0.0F, light, alpha * 0.55F);
        for (int k = 0; k < 3; k++) {
            float ph = (a / 22.0F + k / 3.0F) % 1.0F;
            float yy = -r + 2.0F * r * ph;
            float rr = (float) Math.sqrt(Math.max(0.0F, r * r - yy * yy));
            ringH(s, x, y + yy, z, rr, light, alpha * 0.55F * bump(ph, 0.5F));
        }
    }

    // ================================================================== sky

    /** Flat layer of dark clouds centred on (x, y, z). */
    public static void cloudDisc(VfxSink s, double x, double y, double z, float r, float a, int rgb, int glowRgb, float alpha,
                                 int seed) {
        int n = 7 + (int) Math.min(9.0F, r);
        for (int k = 0; k < n; k++) {
            float ang = k * TAU / n + a * 0.01F + rand(seed, k, 1) * 0.5F;
            float d = r * (0.15F + 0.85F * (float) Math.sqrt(rand(seed, k, 2)));
            double cx = x + cos(ang) * d;
            double cz = z + sin(ang) * d;
            float size = 1.8F + r * 0.22F * (0.7F + 0.6F * rand(seed, k, 3));
            shade(s, VfxSprite.CLOUD, cx, y + srand(seed, k, 4) * 0.4D, cz, size, srand(seed, k, 5) * 0.3F, rgb,
                    alpha * 0.75F);
            if (k % 2 == 0) {
                glow(s, cx, y - 0.4D, cz, size * 0.7F, glowRgb, alpha * 0.18F * (0.6F + 0.4F * sin(a * 0.6F + k * 2.0F)));
            }
        }
    }

    /**
     * Lightning bolt from the sky to the ground with a flash and scorch ring. {@code t} 0..1 over
     * the strike's life.
     */
    public static void skyBolt(VfxSink s, double x, double gy, double z, float h, float t, int main, int core, float alpha,
                               int seed, float width) {
        if (alpha <= 0.01F || t >= 1.0F) {
            return;
        }
        float f = 1.0F - t;
        float flick = t < 0.5F ? 1.0F : (((int) (t * 20.0F)) % 2 == 0 ? 0.9F : 0.4F);
        int sd = seed + (int) (t * 6.0F) * 31;
        double top = gy + h;
        double ox = x + srand(seed, 1, 1) * h * 0.12D;
        double oz = z + srand(seed, 1, 2) * h * 0.12D;
        bolt(s, ox, top, oz, x, gy, z, sd, width, main, alpha * f * flick);
        bolt(s, ox, top, oz, x + srand(sd, 3, 1) * 1.5D, gy + h * 0.3D, z + srand(sd, 3, 2) * 1.5D, sd + 7, width * 0.6F,
                main, alpha * f * 0.7F * flick);
        underBeam(s, ox, top, oz, x, gy, z, width * 22.0F * f, main, alpha * 0.12F * f);
        glow(s, x, gy + 0.4D, z, 2.6F * f + 0.6F, core, alpha * f);
        glow(s, x, gy + 0.6D, z, 4.5F * f, main, alpha * 0.5F * f);
        sprite(s, VfxSprite.FLARE, x, gy + 0.6D, z, 4.0F * bump(t, 0.08F), seed, VfxColor.hot(main, 0.5F), alpha);
        ringH(s, x, gy + 0.06D, z, 0.6F + 3.2F * easeOutCubic(t), main, alpha * f);
        flat(s, VfxSprite.CRACK, x, gy + 0.04D, z, 1.6F, seed, main, alpha * f, ADD);
    }

    /** Column of light from the sky (holy pillar / orbital laser). */
    public static void lightPillar(VfxSink s, double x, double y, double z, float h, float w, float a, int core, int main,
                                   float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        hotBeam(s, x, y, z, x, y + h, z, w, core, main, alpha);
        beam(s, x, y, z, x, y + h, z, w * 5.0F, main, alpha * 0.12F);
        for (int k = 0; k < 3; k++) {
            float ph = (a / 12.0F + k / 3.0F) % 1.0F;
            ringH(s, x, y + ph * Math.min(h, 10.0F), z, w * (2.2F + 1.4F * (1.0F - ph)), main, alpha * (1.0F - ph) * 0.8F);
        }
        flat(s, VfxSprite.GLOW, x, y + 0.04D, z, w * 6.0F, 0.0F, main, alpha * 0.5F, ADD);
        ringH(s, x, y + 0.06D, z, w * 3.5F, core, alpha * 0.7F);
    }

    // ================================================================== time / gravity / space

    /**
     * Hourglass standing on (x, y, z), {@code h} tall. {@code fill} 0..1 moves sand from the top
     * bulb into the bottom one; the frame turns slowly.
     */
    public static void hourglass(VfxSink s, double x, double y, double z, float h, float a, float fill, int frame, int glass,
                                 int sand, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        float w = h * 0.36F;
        float neck = h * 0.035F;
        double cy = y + h * 0.5D;
        float rot = a * 0.02F;
        int sides = 8;
        // glass bulbs: lines from the rims to the neck
        for (int k = 0; k < sides; k++) {
            float ang = rot + k * TAU / sides;
            float c = cos(ang), sn = sin(ang);
            double rx = x + c * w, rz = z + sn * w;
            double nx = x + c * neck, nz = z + sn * neck;
            double top = y + h * 0.93D;
            double bot = y + h * 0.07D;
            double mt = y + h * 0.72D;
            double mb = y + h * 0.28D;
            double mx = x + c * w * 0.92D, mz = z + sn * w * 0.92D;
            beam(s, rx, top, rz, mx, mt, mz, h * 0.018F, glass, alpha * 0.8F);
            beam(s, mx, mt, mz, nx, cy, nz, h * 0.018F, glass, alpha * 0.8F);
            beam(s, rx, bot, rz, mx, mb, mz, h * 0.018F, glass, alpha * 0.8F);
            beam(s, mx, mb, mz, nx, cy, nz, h * 0.018F, glass, alpha * 0.8F);
        }
        shade(s, VfxSprite.GLOW, x, y + h * 0.72D, z, w * 1.1F, 0.0F, glass, alpha * 0.18F);
        shade(s, VfxSprite.GLOW, x, y + h * 0.28D, z, w * 1.1F, 0.0F, glass, alpha * 0.18F);
        // frame: top and bottom plates, three pillars
        for (int end = 0; end < 2; end++) {
            double py = end == 0 ? y + h * 0.02D : y + h * 0.98D;
            flat(s, VfxSprite.HEX, x, py, z, w * 1.35F, rot, frame, alpha, ADD);
            flat(s, VfxSprite.SOLID, x, py, z, w * 1.0F, rot, VfxColor.scale(frame, 0.55F), alpha * 0.55F, ALPHA);
            ringH(s, x, py, z, w * 1.15F, frame, alpha);
        }
        for (int k = 0; k < 3; k++) {
            float ang = rot + k * TAU / 3.0F + 0.5F;
            double px = x + cos(ang) * w * 1.2F;
            double pz = z + sin(ang) * w * 1.2F;
            hotBeam(s, px, y + h * 0.02D, pz, px, y + h * 0.98D, pz, h * 0.025F, 0xFFFFFF, frame, alpha);
        }
        // sand: top pile shrinks, bottom pile grows, stream through the neck
        float top = 1.0F - clamp01(fill);
        float bot = clamp01(fill);
        if (top > 0.02F) {
            double sy = y + h * (0.55D + 0.3D * top);
            flat(s, VfxSprite.GLOW, x, sy, z, w * (0.5F + 0.4F * top), 0.0F, sand, alpha * 0.9F, ADD);
            shade(s, VfxSprite.GLOW, x, y + h * (0.55D + 0.15D * top), z, w * 0.6F * top + 0.05F, 0.0F, sand, alpha * 0.8F);
        }
        if (bot > 0.02F) {
            shade(s, VfxSprite.GLOW, x, y + h * (0.08D + 0.12D * bot), z, w * (0.45F + 0.45F * bot), 0.0F, sand, alpha * 0.85F);
            glow(s, x, y + h * (0.1D + 0.15D * bot), z, w * (0.4F + 0.4F * bot), sand, alpha * 0.5F);
        }
        if (top > 0.02F) {
            beam(s, x, cy, z, x, y + h * (0.08D + 0.2D * bot), z, h * 0.03F, sand, alpha);
            for (int k = 0; k < 4; k++) {
                float ph = (a / 6.0F + k * 0.25F) % 1.0F;
                glow(s, x, cy - ph * h * 0.35D, z, h * 0.03F, 0xFFFFFF, alpha * (1.0F - ph));
            }
        }
        glow(s, x, cy, z, h * 0.08F, 0xFFFFFF, alpha * 0.8F);
    }

    /** Clock face on the ground (or any horizontal plane) with turning hands. */
    public static void clockDial(VfxSink s, double x, double y, double z, float r, float a, float speed, int main, int acc,
                                 float alpha) {
        flat(s, VfxSprite.CLOCK, x, y, z, r, 0.0F, main, alpha, ADD);
        flat(s, VfxSprite.RUNE, x, y + 0.01D, z, r * 0.72F, -a * 0.01F * speed, acc, alpha * 0.45F, ADD);
        ringH(s, x, y + 0.02D, z, r * 0.92F, acc, alpha * 0.8F);
        float minute = a * 0.14F * speed;
        float hour = a * 0.012F * speed;
        beam(s, x, y + 0.05D, z, x + cos(minute) * r * 0.78F, y + 0.05D, z + sin(minute) * r * 0.78F, r * 0.05F, acc, alpha);
        beam(s, x, y + 0.05D, z, x + cos(hour) * r * 0.5F, y + 0.05D, z + sin(hour) * r * 0.5F, r * 0.08F, main, alpha);
        glow(s, x, y + 0.08D, z, r * 0.12F, 0xFFFFFF, alpha);
    }

    /** Turning gear standing on the plane facing (nx, ny, nz). */
    public static void gear(VfxSink s, double x, double y, double z, float nx, float ny, float nz, float r, float rot,
                            int rgb, float alpha) {
        facing(s, VfxSprite.GEAR, x, y, z, nx, ny, nz, r, rot, rgb, alpha, ADD);
        facing(s, VfxSprite.GEAR, x, y, z, nx, ny, nz, r, rot, VfxColor.scale(rgb, 0.4F), alpha * 0.5F, ALPHA);
    }

    /**
     * Purple gravity circle: concentric counter-rotating rings, radial spokes, a dark core and
     * pressure rings pressing down from above.
     */
    public static void gravityCircle(VfxSink s, double x, double y, double z, float r, float a, int main, int acc, int dark,
                                     float alpha, boolean crush) {
        if (alpha <= 0.01F) {
            return;
        }
        shade(s, VfxSprite.GLOW, x, y + 0.1D, z, r * 1.15F, 0.0F, dark, alpha * 0.55F);
        for (int k = 0; k < 5; k++) {
            float rr = r * (0.25F + k * 0.19F);
            float rot = a * (k % 2 == 0 ? 0.03F : -0.045F) * (1.0F + k * 0.2F);
            flat(s, k % 2 == 0 ? VfxSprite.RUNE : VfxSprite.RING, x, y + 0.03D + k * 0.01D, z, k % 2 == 0 ? rr : rr / 0.78F,
                    rot, k % 2 == 0 ? main : acc, alpha * (0.85F - k * 0.08F), ADD);
        }
        for (int k = 0; k < 8; k++) {
            float ang = k * TAU / 8.0F + a * 0.01F;
            streak(s, x + cos(ang) * r, y + 0.06D, z + sin(ang) * r, x + cos(ang) * r * 0.15D, y + 0.06D,
                    z + sin(ang) * r * 0.15D, r * 0.06F, 0.0F, main, alpha * 0.6F);
        }
        flat(s, VfxSprite.SPIRAL, x, y + 0.09D, z, r * 0.55F, -a * 0.08F, acc, alpha * 0.7F, ADD);
        // pressure rings falling onto the circle
        int rings = crush ? 5 : 3;
        for (int k = 0; k < rings; k++) {
            float ph = (a / (crush ? 10.0F : 16.0F) + k / (float) rings) % 1.0F;
            double hy = y + (crush ? 7.0D : 3.5D) * (1.0F - easeOutCubic(ph));
            ringH(s, x, hy, z, r * (1.05F - 0.25F * ph), k % 2 == 0 ? main : acc, alpha * bump(ph, 0.2F) * 0.9F);
        }
        // distortion columns on the rim
        for (int k = 0; k < 6; k++) {
            float ang = k * TAU / 6.0F - a * 0.02F;
            double px = x + cos(ang) * r * 0.95D;
            double pz = z + sin(ang) * r * 0.95D;
            float ph = (a / 9.0F + k * 0.37F) % 1.0F;
            streak(s, px, y + 3.0D * (1.0F - ph) + 0.3D, pz, px, y + 3.0D * (1.0F - ph) + 1.6D, pz, 0.12F, 0.0F, acc,
                    alpha * (1.0F - ph));
        }
    }

    /** Orb with tilted orbiting rings (gravity well / planet). */
    public static void ringedOrb(VfxSink s, double x, double y, double z, float r, float a, int core, int main, int acc,
                                 int dark, float alpha, boolean darkCore) {
        for (int k = 0; k < 3; k++) {
            float tilt = 0.5F + k * 0.45F;
            float ang = a * (0.06F + k * 0.03F) + k * 2.0F;
            ringN(s, x, y, z, sin(tilt) * cos(ang), cos(tilt), sin(tilt) * sin(ang), r * (1.6F + k * 0.35F), a * 0.1F,
                    k == 1 ? acc : main, alpha * 0.85F);
        }
        if (darkCore) {
            glow(s, x, y, z, r * 2.2F, main, alpha * 0.45F);
            shade(s, VfxSprite.GLOW, x, y, z, r * 1.3F, 0.0F, dark, alpha);
            sprite(s, VfxSprite.RING, x, y, z, r * 0.95F / 0.78F, 0.0F, VfxColor.hot(main, 0.3F), alpha);
        } else {
            orb(s, x, y, z, r * 0.8F, core, main, acc, alpha);
        }
    }

    /** Spiral galaxy decal with a bright bulge and scattered stars. */
    public static void galaxy(VfxSink s, double x, double y, double z, float r, float a, int core, int main, int acc,
                              float alpha, int seed) {
        flat(s, VfxSprite.SPIRAL, x, y, z, r, a * 0.02F, main, alpha, ADD);
        flat(s, VfxSprite.SPIRAL, x, y + 0.02D, z, r * 0.75F, a * 0.02F + 1.2F, acc, alpha * 0.7F, ADD);
        glow(s, x, y + 0.3D, z, r * 0.3F, core, alpha);
        for (int k = 0; k < 18; k++) {
            float ang = rand(seed, k, 1) * TAU + a * 0.02F * (1.5F - rand(seed, k, 3));
            float d = r * (float) Math.sqrt(rand(seed, k, 2));
            float tw = 0.5F + 0.5F * sin(a * 0.3F + k * 1.7F);
            sprite(s, VfxSprite.STAR, x + cos(ang) * d, y + 0.2D + rand(seed, k, 4) * r * 0.3D, z + sin(ang) * d,
                    0.1F + 0.12F * rand(seed, k, 5), ang, k % 3 == 0 ? acc : core, alpha * tw);
        }
    }

    // ================================================================== fire / sun

    /** Fireball: hot core, licking flame tongues and a flame tail behind (opposite to d). */
    public static void fireball(VfxSink s, double x, double y, double z, float dx, float dy, float dz, float r, float a,
                                int core, int main, int acc, int smoke, float alpha, int seed, double[] trail, int n) {
        orb(s, x, y, z, r * 0.75F, core, main, acc, alpha);
        for (int k = 0; k < 9; k++) {
            sphere(seed + 17, k);
            float flick = 0.75F + 0.35F * sin(a * 1.3F + k * 2.1F);
            double fx = x + sphereX * r * 0.55F - dx * r * 0.3F;
            double fy = y + sphereY * r * 0.55F + r * 0.15F;
            double fz = z + sphereZ * r * 0.55F - dz * r * 0.3F;
            sprite(s, VfxSprite.FLAME, fx, fy, fz, r * 0.75F * flick, srand(seed, k, 3) * 0.4F, k % 3 == 0 ? acc : main,
                    alpha * 0.85F);
        }
        sprite(s, VfxSprite.FLARE, x, y, z, r * 2.2F, a * 0.1F, acc, alpha * 0.45F);
        // tail of flames
        double px = x;
        double py = y;
        double pz = z;
        for (int i = 0; i < n; i++) {
            float k = 1.0F - (float) i / n;
            double tx = trail[i * 3], ty = trail[i * 3 + 1], tz = trail[i * 3 + 2];
            streak(s, px, py, pz, tx, ty, tz, r * 1.6F * k, r * 1.4F * k, main, alpha * 0.5F * k);
            sprite(s, VfxSprite.FLAME, tx, ty + r * 0.3F * k, tz, r * (0.4F + 0.7F * k), srand(seed, i, 5) * 0.5F,
                    i % 2 == 0 ? acc : main, alpha * 0.8F * k);
            if (i % 2 == 1) {
                shade(s, VfxSprite.SMOKE, tx, ty + r * 0.6F, tz, r * (0.6F + 0.6F * (1.0F - k)), i + a * 0.05F, smoke,
                        alpha * 0.35F * k);
            }
            px = tx;
            py = ty;
            pz = tz;
        }
    }

    /** Ring of standing flames (fire wall circle). */
    public static void flameRing(VfxSink s, double x, double y, double z, float r, float h, float a, int main, int acc,
                                 int core, float alpha, int seed) {
        int n = Math.max(10, Math.min(28, (int) (r * 3.2F)));
        for (int k = 0; k < n; k++) {
            float ang = k * TAU / n + a * 0.01F;
            double fx = x + cos(ang) * r;
            double fz = z + sin(ang) * r;
            float flick = 0.75F + 0.3F * sin(a * 0.9F + k * 2.3F);
            float hh = h * flick;
            sprite(s, VfxSprite.FLAME, fx, y + hh * 0.5D, fz, hh * 0.55F, srand(seed, k, 1) * 0.2F, k % 3 == 0 ? acc : main,
                    alpha);
            glow(s, fx, y + 0.3D, fz, hh * 0.3F, core, alpha * 0.4F);
        }
        flat(s, VfxSprite.GLOW, x, y + 0.04D, z, r * 1.2F, 0.0F, main, alpha * 0.35F, ADD);
        ringH(s, x, y + 0.06D, z, r, acc, alpha * 0.8F);
    }

    /** Fire tornado / flame pillar: rising columns of flames swirling around a white-hot core. */
    public static void flamePillar(VfxSink s, double x, double y, double z, float h, float r, float a, int core, int main,
                                   int acc, int smoke, float alpha, int seed) {
        hotBeam(s, x, y, z, x, y + h, z, r * 0.35F, core, main, alpha * 0.9F);
        int n = 22;
        for (int k = 0; k < n; k++) {
            float ph = (a / 16.0F + rand(seed, k, 1)) % 1.0F;
            float ang = a * 0.25F + rand(seed, k, 2) * TAU + ph * 3.0F;
            float rr = r * (0.45F + 0.55F * ph);
            double fx = x + cos(ang) * rr;
            double fz = z + sin(ang) * rr;
            double fy = y + ph * h;
            sprite(s, VfxSprite.FLAME, fx, fy, fz, r * (0.9F - 0.4F * ph) + 0.3F, srand(seed, k, 3) * 0.3F,
                    k % 3 == 0 ? acc : main, alpha * bump(ph, 0.15F));
        }
        for (int k = 0; k < 4; k++) {
            float ph = (a / 22.0F + k / 4.0F) % 1.0F;
            shade(s, VfxSprite.SMOKE, x + srand(seed, k, 4) * r, y + h * (0.85F + ph * 0.5F), z + srand(seed, k, 5) * r,
                    r * (1.2F + ph * 1.5F), ph * 2.0F + k, smoke, alpha * 0.45F * (1.0F - ph));
        }
        flameRing(s, x, y, z, r * 1.4F, r * 1.4F, a, main, acc, core, alpha * 0.8F, seed + 9);
    }

    /**
     * Sun: blazing disk with a pulsing corona, flares licking off the rim and slow turning rays.
     */
    public static void sun(VfxSink s, double x, double y, double z, float r, float a, int core, int main, int acc,
                           float alpha, int seed) {
        if (alpha <= 0.01F) {
            return;
        }
        float pulse = 1.0F + 0.05F * sin(a * 0.4F);
        shade(s, VfxSprite.GLOW, x, y, z, r * 2.0F * pulse, 0.0F, main, alpha * 0.45F);
        glow(s, x, y, z, r * 3.6F * pulse, acc, alpha * 0.3F);
        sprite(s, VfxSprite.SUN, x, y, z, r * 1.9F * pulse, a * 0.01F, main, alpha);
        sprite(s, VfxSprite.SUN, x, y, z, r * 1.6F, -a * 0.015F + 0.3F, acc, alpha * 0.7F);
        glow(s, x, y, z, r * 1.1F, core, alpha);
        glow(s, x, y, z, r * 0.7F, 0xFFFFFF, alpha);
        // surface boil
        for (int k = 0; k < 6; k++) {
            sphere(seed, k);
            float tw = 0.5F + 0.5F * sin(a * 0.5F + k * 1.9F);
            glow(s, x + sphereX * r * 0.55F, y + sphereY * r * 0.55F, z + sphereZ * r * 0.55F, r * 0.35F, acc, alpha * 0.4F * tw);
        }
        // flares
        for (int k = 0; k < 10; k++) {
            float ang = k * TAU / 10.0F + a * 0.015F;
            float flick = 0.7F + 0.4F * sin(a * 0.7F + k * 2.7F);
            sprite(s, VfxSprite.FLAME, x + cos(ang) * r * 1.05F, y + sin(ang) * r * 1.05F, z, r * 0.55F * flick,
                    ang - PI * 0.5F, k % 2 == 0 ? main : acc, alpha * 0.85F);
        }
        // long rays
        for (int k = 0; k < 8; k++) {
            float ang = k * TAU / 8.0F + a * 0.008F;
            float len = r * (2.6F + 0.8F * sin(a * 0.2F + k));
            streak(s, x + cos(ang) * r * 0.8F, y + sin(ang) * r * 0.8F, z, x + cos(ang) * len, y + sin(ang) * len, z,
                    r * 0.3F, 0.0F, acc, alpha * 0.5F);
        }
    }

    /** Lava fountain: glowing blobs arching out of a vent, t = age in ticks. */
    public static void fountain(VfxSink s, double x, double y, double z, float h, float r, float a, int core, int main,
                                int rock, float alpha, int seed) {
        hotBeam(s, x, y, z, x, y + h * 0.7D, z, 0.25F + r * 0.06F, core, main, alpha * 0.8F);
        for (int k = 0; k < 14; k++) {
            float ph = (a / 14.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float out = r * (0.3F + 0.7F * rand(seed, k, 3)) * ph;
            float up = h * (0.6F + 0.4F * rand(seed, k, 4)) * 4.0F * ph * (1.0F - ph);
            double bx = x + cos(ang) * out;
            double bz = z + sin(ang) * out;
            sprite(s, k % 3 == 0 ? VfxSprite.FLAME : VfxSprite.DROP, bx, y + up, bz, 0.25F + h * 0.02F, ang, main,
                    alpha * (1.0F - ph * 0.5F));
            glow(s, bx, y + up, bz, 0.35F + h * 0.02F, core, alpha * 0.5F);
            if (k % 4 == 0) {
                VfxPrims.solidCube(s, bx, y + up, bz, 0.22F + h * 0.012F, a * 0.2F + k, k, rock, alpha);
            }
        }
        flat(s, VfxSprite.GLOW, x, y + 0.04D, z, r * 0.9F, 0.0F, main, alpha * 0.6F, ADD);
    }

    /**
     * Volcano cone with a glowing crater; {@code h} tall, base radius {@code r}.
     */
    public static void volcano(VfxSink s, double x, double y, double z, float h, float r, float a, int rock, int core,
                               int main, int smoke, float alpha, int seed) {
        int sides = 10;
        float top = r * 0.3F;
        for (int k = 0; k < sides; k++) {
            float a0 = k * TAU / sides;
            float a1 = a0 + TAU / sides;
            double bx0 = x + cos(a0) * r, bz0 = z + sin(a0) * r;
            double bx1 = x + cos(a1) * r, bz1 = z + sin(a1) * r;
            double tx0 = x + cos(a0) * top, tz0 = z + sin(a0) * top;
            double tx1 = x + cos(a1) * top, tz1 = z + sin(a1) * top;
            int col = k % 2 == 0 ? rock : VfxColor.scale(rock, 0.85F);
            solidTri(s, bx0, y, bz0, bx1, y, bz1, tx1, y + h, tz1, col, alpha);
            solidTri(s, bx0, y, bz0, tx1, y + h, tz1, tx0, y + h, tz0, col, alpha);
            // lava rivulets
            if (k % 3 == 0) {
                beam(s, tx0, y + h, tz0, x + cos(a0 + 0.1F) * r * 0.75D, y + h * 0.2D, z + sin(a0 + 0.1F) * r * 0.75D,
                        0.25F, main, alpha * 0.8F);
            }
        }
        flat(s, VfxSprite.GLOW, x, y + h + 0.05D, z, top * 1.3F, 0.0F, core, alpha, ADD);
        glow(s, x, y + h + 0.4D, z, top * 2.5F, main, alpha * 0.6F);
        for (int k = 0; k < 5; k++) {
            float ph = (a / 26.0F + k / 5.0F) % 1.0F;
            shade(s, VfxSprite.SMOKE, x + srand(seed, k, 1) * top, y + h + ph * h * 1.6F, z + srand(seed, k, 2) * top,
                    top * (1.5F + ph * 3.0F), ph + k, smoke, alpha * 0.55F * (1.0F - ph));
        }
    }

    // ================================================================== earth / ice / crystal

    /** Circle of spikes bursting out of the ground; {@code grow} 0..1. */
    public static void spikeRing(VfxSink s, double x, double y, double z, float r, float h, float grow, int n, int rgb,
                                 int tipRgb, float alpha, int seed, boolean crystal) {
        for (int k = 0; k < n; k++) {
            float ang = k * TAU / n + rand(seed, k, 1) * 0.4F;
            float d = r * (0.75F + 0.35F * rand(seed, k, 2));
            double px = x + cos(ang) * d;
            double pz = z + sin(ang) * d;
            float hk = h * (0.6F + 0.6F * rand(seed, k, 3)) * grow;
            float lean = 0.25F + 0.2F * rand(seed, k, 4);
            if (crystal) {
                prism(s, px, y - 0.2D, pz, hk, 0.18F + h * 0.07F, ang, cos(ang) * lean, sin(ang) * lean, rgb, tipRgb, alpha);
            } else {
                spike(s, px, y - 0.2D, pz, hk, 0.25F + h * 0.1F, ang, cos(ang) * lean, sin(ang) * lean, rgb, tipRgb, alpha);
            }
        }
    }

    /** Snowflake decal + rising frost. */
    public static void snowflake(VfxSink s, double x, double y, double z, float r, float rot, int main, int acc, float alpha) {
        flat(s, VfxSprite.SNOWFLAKE, x, y, z, r, rot, main, alpha, ADD);
        flat(s, VfxSprite.SNOWFLAKE, x, y + 0.01D, z, r * 0.6F, -rot * 1.5F + 0.5F, acc, alpha * 0.7F, ADD);
        flat(s, VfxSprite.GLOW, x, y - 0.01D, z, r * 1.1F, 0.0F, main, alpha * 0.3F, ADD);
    }

    // ================================================================== life

    /**
     * Tentacle / vine / root: a ribbon rising from (x, y, z) to height {@code h}, curling and
     * waving. {@code sprite} decorates the ribbon (leaves, thorns, eyes...).
     */
    public static void tentacle(VfxSink s, double x, double y, double z, float h, float width, float a, int seed, int rgb,
                                int glowRgb, float alpha, boolean shadow, int sprite) {
        if (alpha <= 0.01F || h <= 0.05F) {
            return;
        }
        int segs = 9;
        float baseAng = rand(seed, 0, 1) * TAU;
        float bend = 0.5F + 0.6F * rand(seed, 0, 2);
        double px = x, py = y, pz = z;
        for (int i = 1; i <= segs; i++) {
            float f = i / (float) segs;
            float wob = sin(a * 0.18F + f * 4.0F + seed) * 0.5F * f;
            float ang = baseAng + f * 1.8F + wob;
            float off = h * 0.28F * f * f * bend;
            double nx = x + cos(ang) * off;
            double nz = z + sin(ang) * off;
            double ny = y + h * f * (1.0F - 0.15F * f * f);
            float w = width * (1.0F - f * 0.85F);
            if (shadow) {
                s.beam(VfxSprite.BEAM, px, py, pz, nx, ny, nz, w * 1.4F, w * 1.2F, argb(alpha * 0.85F, rgb),
                        argb(alpha * 0.85F, rgb), ALPHA);
                beam(s, px, py, pz, nx, ny, nz, w * 0.35F, glowRgb, alpha * 0.6F);
            } else {
                underBeam(s, px, py, pz, nx, ny, nz, w * 1.2F, rgb, alpha * 0.8F);
                beam(s, px, py, pz, nx, ny, nz, w * 0.6F, glowRgb, alpha * 0.7F);
            }
            if (sprite >= 0 && i % 2 == 0) {
                sprite(s, sprite, nx, ny, nz, w * 1.4F + 0.12F, ang + i, glowRgb, alpha * 0.9F);
            }
            px = nx;
            py = ny;
            pz = nz;
        }
    }

    /** Glowing tree: trunk of a few beams, a canopy of leaf / petal sprites. */
    public static void tree(VfxSink s, double x, double y, double z, float h, float a, int trunk, int leaf, int bloom,
                            float alpha, int seed, int leafSprite) {
        double top = y + h * 0.62D;
        for (int k = 0; k < 3; k++) {
            float ang = k * TAU / 3.0F + 0.4F;
            s.beam(VfxSprite.BEAM, x + cos(ang) * h * 0.06D, y, z + sin(ang) * h * 0.06D, x, top, z, h * 0.09F, h * 0.05F,
                    argb(alpha * 0.9F, trunk), argb(alpha * 0.9F, trunk), ALPHA);
        }
        for (int k = 0; k < 5; k++) {
            float ang = k * TAU / 5.0F + seed;
            double bx = x + cos(ang) * h * 0.3D;
            double bz = z + sin(ang) * h * 0.3D;
            s.beam(VfxSprite.BEAM, x, top - h * 0.1D, z, bx, top + h * 0.15D, bz, h * 0.035F, h * 0.015F,
                    argb(alpha * 0.85F, trunk), argb(alpha * 0.85F, trunk), ALPHA);
        }
        double cy = top + h * 0.15D;
        glow(s, x, cy, z, h * 0.45F, leaf, alpha * 0.4F);
        for (int k = 0; k < 26; k++) {
            sphere(seed + 5, k);
            float sway = sin(a * 0.1F + k) * 0.05F;
            double lx = x + sphereX * h * 0.38D + sway * h;
            double ly = cy + sphereY * h * 0.22D;
            double lz = z + sphereZ * h * 0.38D;
            sprite(s, k % 4 == 0 ? VfxSprite.PETAL : leafSprite, lx, ly, lz, h * 0.08F + 0.15F, a * 0.02F + k,
                    k % 4 == 0 ? bloom : leaf, alpha * 0.9F);
        }
        for (int k = 0; k < 6; k++) {
            float ph = (a / 40.0F + rand(seed, k, 1)) % 1.0F;
            double lx = x + srand(seed, k, 2) * h * 0.5D;
            double lz = z + srand(seed, k, 3) * h * 0.5D;
            sprite(s, leafSprite, lx + sin(a * 0.1F + k) * 0.4D, cy - ph * h * 0.7D, lz, 0.18F, a * 0.1F + k, leaf,
                    alpha * (1.0F - ph));
        }
    }

    /** Big flower opening on the ground; {@code open} 0..1. */
    public static void bloom(VfxSink s, double x, double y, double z, float r, float open, float a, int petal, int center,
                             float alpha) {
        int n = 8;
        for (int k = 0; k < n; k++) {
            float ang = k * TAU / n + a * 0.004F;
            float lift = (1.0F - open) * 1.2F + 0.15F;
            float c = cos(ang), sn = sin(ang);
            double px = x + c * r * 0.55F * open;
            double pz = z + sn * r * 0.55F * open;
            // petal plane tilted outward
            float ux = c, uy = lift * 0.5F, uz = sn;
            float l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
            ux /= l;
            uy /= l;
            uz /= l;
            float vx = -sn, vz = c;
            s.plane(VfxSprite.LEAF, px, y + 0.2D + lift * r * 0.25D, pz, (ux + vx) * 0.7071F, uy * 0.7071F,
                    (uz + vz) * 0.7071F, (ux - vx) * 0.7071F, uy * 0.7071F, (uz - vz) * 0.7071F, r * 0.55F,
                    argb(alpha * 0.8F, petal), ALPHA);
            s.plane(VfxSprite.LEAF, px, y + 0.21D + lift * r * 0.25D, pz, (ux + vx) * 0.7071F, uy * 0.7071F,
                    (uz + vz) * 0.7071F, (ux - vx) * 0.7071F, uy * 0.7071F, (uz - vz) * 0.7071F, r * 0.55F,
                    argb(alpha * 0.4F, VfxColor.hot(petal, 0.3F)), ADD);
        }
        glow(s, x, y + 0.4D, z, r * 0.35F, center, alpha);
        flat(s, VfxSprite.PETAL, x, y + 0.05D, z, r * 1.1F, a * 0.01F, petal, alpha * 0.5F, ADD);
    }

    // ================================================================== creatures

    /**
     * Bird of fire / light (phoenix, angel spirit): body, head, flapping wings made of wing and
     * feather sprites, long trailing tail. Flies along (dx, dy, dz).
     */
    public static void bird(VfxSink s, double x, double y, double z, float dx, float dy, float dz, float span, float a,
                            int core, int main, int acc, float alpha, int seed, int tailSprite) {
        if (alpha <= 0.01F) {
            return;
        }
        // side axis (horizontal, perpendicular to flight) and up axis
        float sx = -dz, sz = dx;
        float sl = (float) Math.sqrt(sx * sx + sz * sz);
        if (sl < 1.0E-3F) {
            sx = 1.0F;
            sz = 0.0F;
        } else {
            sx /= sl;
            sz /= sl;
        }
        float upx = sz * dy - 0.0F, upy = sx * dz - sz * dx, upz = -sx * dy;
        // ensure up points up
        if (upy < 0.0F) {
            upx = -upx;
            upy = -upy;
            upz = -upz;
        }
        float flap = sin(a * 0.42F);
        // body
        orb(s, x, y, z, span * 0.12F, core, main, acc, alpha);
        streak(s, x + dx * span * 0.25F, y + dy * span * 0.25F, z + dz * span * 0.25F, x - dx * span * 0.4F,
                y - dy * span * 0.4F, z - dz * span * 0.4F, span * 0.22F, span * 0.08F, main, alpha);
        // head + crest
        double hx = x + dx * span * 0.32F + upx * span * 0.06F;
        double hy = y + dy * span * 0.32F + upy * span * 0.06F;
        double hz = z + dz * span * 0.32F + upz * span * 0.06F;
        glow(s, hx, hy, hz, span * 0.1F, core, alpha);
        sprite(s, VfxSprite.FLAME, hx - dx * span * 0.05F, hy + span * 0.1F, hz - dz * span * 0.05F, span * 0.12F, 0.0F, acc,
                alpha);
        streak(s, hx, hy, hz, hx + dx * span * 0.12F, hy + dy * span * 0.12F - span * 0.02F, hz + dz * span * 0.12F,
                span * 0.05F, 0.0F, 0xFFF4C0, alpha);
        // wings: each wing = a line of WING / FEATHER sprites from the shoulder outward
        for (int side = -1; side <= 1; side += 2) {
            float lift = flap * 0.55F;
            double px = x, py = y, pz = z;
            for (int j = 1; j <= 6; j++) {
                float f = j / 6.0F;
                float out = span * 0.5F * f;
                float up = span * (lift * f * f + 0.08F * f);
                float back = span * 0.1F * f * f;
                double wx = x + sx * side * out + upx * up - dx * back;
                double wy = y + up * upy - dy * back;
                double wz = z + sz * side * out + upz * up - dz * back;
                beam(s, px, py, pz, wx, wy, wz, span * 0.1F * (1.1F - f), main, alpha * 0.8F);
                // feather fan hanging behind the wing bone
                for (int q = 0; q < 2; q++) {
                    double fx = wx - dx * span * (0.12F + 0.1F * q) * (1.2F - f * 0.5F);
                    double fy = wy - dy * span * (0.12F + 0.1F * q) - span * 0.03F;
                    double fz = wz - dz * span * (0.12F + 0.1F * q) * (1.2F - f * 0.5F);
                    sprite(s, VfxSprite.FEATHER, fx, fy, fz, span * (0.12F + 0.06F * f), side * (0.9F + f * 0.6F) + flap * 0.3F,
                            q == 0 ? main : acc, alpha * 0.9F);
                }
                if (j == 6) {
                    sprite(s, VfxSprite.FLAME, wx, wy, wz, span * 0.12F, side * 0.8F, acc, alpha);
                }
                px = wx;
                py = wy;
                pz = wz;
            }
            // big wing silhouette (mirrored by rotation)
            double mx = x + sx * side * span * 0.28F + upx * span * lift * 0.2F - dx * span * 0.08F;
            double my = y + span * lift * 0.2F * upy + span * 0.02F;
            double mz = z + sz * side * span * 0.28F + upz * span * lift * 0.2F - dz * span * 0.08F;
            float wingAng = side > 0 ? 0.0F : PI;
            facing(s, VfxSprite.WING, mx, my, mz, upx * 0.3F - dx * 0.2F, 1.0F, upz * 0.3F - dz * 0.2F, span * 0.32F,
                    wingAng + lift * side, main, alpha * 0.55F, ADD);
        }
        // tail streamers
        for (int k = 0; k < 3; k++) {
            float wave = sin(a * 0.3F + k * 1.4F) * span * 0.08F;
            double tx = x - dx * span * 0.9F + sx * (k - 1) * span * 0.12F + upx * wave;
            double ty = y - dy * span * 0.9F + wave;
            double tz = z - dz * span * 0.9F + sz * (k - 1) * span * 0.12F + upz * wave;
            streak(s, x - dx * span * 0.3F, y - dy * span * 0.3F, z - dz * span * 0.3F, tx, ty, tz, span * 0.12F, 0.0F,
                    k == 1 ? acc : main, alpha * 0.8F);
            sprite(s, tailSprite, tx, ty, tz, span * 0.12F, k + a * 0.05F, acc, alpha * 0.8F);
        }
    }

    /** Pair of big wings standing behind (x, y, z), facing (fx, fz). {@code open} 0..1. */
    public static void wings(VfxSink s, double x, double y, double z, float fx, float fz, float size, float open, float a,
                             int main, int acc, float alpha) {
        float l = (float) Math.sqrt(fx * fx + fz * fz);
        if (l < 1.0E-3F) {
            fx = 0.0F;
            fz = 1.0F;
        } else {
            fx /= l;
            fz /= l;
        }
        float sx = -fz, sz = fx;
        float flap = 0.15F * sin(a * 0.2F);
        for (int side = -1; side <= 1; side += 2) {
            float spread = 0.25F + 0.75F * open;
            // wing plane spanned by the side axis (tilted back) and up
            float ux = sx * side * spread - fx * (1.0F - spread) * 0.6F;
            float uz = sz * side * spread - fz * (1.0F - spread) * 0.6F;
            float ul = (float) Math.sqrt(ux * ux + uz * uz);
            ux /= ul;
            uz /= ul;
            double cx = x + ux * size * 0.85F - fx * 0.3F;
            double cy = y + size * (0.25F + flap);
            double cz = z + uz * size * 0.85F - fz * 0.3F;
            // the sprite's root is at its lower-left: mirror the u axis on the left wing
            float su = side;
            s.plane(VfxSprite.WING, cx, cy, cz, ux * su, 0.0F, uz * su, 0.0F, 1.0F, 0.0F, size,
                    argb(alpha * 0.55F, main), ALPHA);
            s.plane(VfxSprite.WING, cx, cy, cz, ux * su, 0.0F, uz * su, 0.0F, 1.0F, 0.0F, size,
                    argb(alpha * 0.6F, acc), ADD);
        }
        glow(s, x, y + size * 0.3F, z, size * 0.8F, main, alpha * 0.3F);
    }

    /** Huge eye opening in the sky (nightmare), looking at the viewer. {@code open} 0..1. */
    public static void eye(VfxSink s, double x, double y, double z, float size, float open, float a, int main, int dark,
                           float alpha) {
        shade(s, VfxSprite.GLOW, x, y, z, size * 1.6F, 0.0F, dark, alpha * 0.7F);
        glow(s, x, y, z, size * 2.2F, main, alpha * 0.25F);
        float o = Math.max(0.05F, open);
        // squash vertically by drawing on a plane with a scaled v axis is not possible with camera sprites,
        // so fade the iris with the opening instead
        sprite(s, VfxSprite.EYE, x, y, z, size, 0.0F, main, alpha * o);
        sprite(s, VfxSprite.EYE, x, y, z, size * 0.98F, 0.0F, 0xFFFFFF, alpha * o * 0.25F);
        glow(s, x + sin(a * 0.05F) * size * 0.1F, y, z, size * 0.18F, 0xFFFFFF, alpha * o * 0.6F);
    }

    // ================================================================== explosions

    /** Mushroom cloud rising from (x, y, z); t 0..1 over its life. */
    public static void mushroom(VfxSink s, double x, double y, double z, float h, float r, float t, float a, int core,
                                int fire, int smoke, float alpha, int seed) {
        float e = easeOutCubic(clamp01(t * 1.4F));
        float f = 1.0F - t;
        double capY = y + h * e;
        // stem
        for (int k = 0; k < 7; k++) {
            float u = k / 6.0F;
            double sy = y + (capY - y) * u;
            float w = r * (0.35F - 0.12F * u);
            shade(s, VfxSprite.SMOKE, x + srand(seed, k, 1) * 0.3D, sy, z + srand(seed, k, 2) * 0.3D, w * 1.6F, k + a * 0.02F,
                    smoke, alpha * 0.7F * f);
            glow(s, x, sy, z, w * 1.2F, fire, alpha * 0.5F * f * (1.0F - u * 0.5F));
        }
        // cap: torus of smoke puffs + fiery underside
        for (int k = 0; k < 12; k++) {
            float ang = k * TAU / 12.0F + a * 0.01F;
            float rr = r * (0.5F + 0.5F * e);
            double px = x + cos(ang) * rr;
            double pz = z + sin(ang) * rr;
            shade(s, VfxSprite.SMOKE, px, capY + srand(seed, k, 3) * r * 0.2D, pz, r * 0.75F, ang + a * 0.02F, smoke,
                    alpha * 0.75F * f);
            glow(s, px, capY - r * 0.2D, pz, r * 0.6F, fire, alpha * 0.6F * f);
        }
        shade(s, VfxSprite.SMOKE, x, capY + r * 0.25D, z, r * 1.2F, a * 0.01F, smoke, alpha * 0.8F * f);
        glow(s, x, capY, z, r * 1.1F, core, alpha * 0.5F * f * f);
        // base skirt
        ringH(s, x, y + 0.1D, z, r * (0.6F + 1.6F * e), fire, alpha * f);
        for (int k = 0; k < 8; k++) {
            float ang = k * TAU / 8.0F;
            shade(s, VfxSprite.SMOKE, x + cos(ang) * r * 1.2F * e, y + 0.5D, z + sin(ang) * r * 1.2F * e, r * 0.6F, ang,
                    smoke, alpha * 0.5F * f);
        }
    }

    // ================================================================== light / color

    /** Waving aurora curtain: vertical ribbons along a line of {@code len}, facing (fx, fz). */
    public static void aurora(VfxSink s, double x, double y, double z, float fx, float fz, float len, float h, float a,
                              int c1, int c2, float alpha) {
        float l = (float) Math.sqrt(fx * fx + fz * fz);
        if (l < 1.0E-3F) {
            fx = 1.0F;
            fz = 0.0F;
        } else {
            fx /= l;
            fz /= l;
        }
        int n = 14;
        for (int k = 0; k < n; k++) {
            float u = (k / (float) (n - 1) - 0.5F) * len;
            float wave = sin(a * 0.06F + k * 0.6F) * len * 0.08F;
            double bx = x + fx * u - fz * wave;
            double bz = z + fz * u + fx * wave;
            float hk = h * (0.7F + 0.3F * sin(a * 0.09F + k * 1.1F));
            int col = VfxColor.lerpRgb(c1, c2, 0.5F + 0.5F * sin(a * 0.05F + k * 0.5F));
            s.beam(VfxSprite.BEAM, bx, y, bz, bx, y + hk, bz, len / n * 2.2F, len / n * 1.4F, argb(alpha * 0.45F, col),
                    argb(0.0F, col), ADD);
            s.beam(VfxSprite.BEAM, bx, y, bz, bx, y + hk * 0.5D, bz, len / n * 1.2F, len / n * 0.8F,
                    argb(alpha * 0.35F, VfxColor.hot(col, 0.4F)), argb(0.0F, col), ADD);
        }
    }

    /** Rainbow arc of {@code r} standing on (x, y, z) across (fx, fz). */
    public static void rainbow(VfxSink s, double x, double y, double z, float fx, float fz, float r, float a, float alpha) {
        float l = (float) Math.sqrt(fx * fx + fz * fz);
        if (l < 1.0E-3F) {
            fx = 1.0F;
            fz = 0.0F;
        } else {
            fx /= l;
            fz /= l;
        }
        for (int band = 0; band < 6; band++) {
            float rr = r * (1.0F - band * 0.06F);
            int col = VfxColor.hue(band / 6.0F);
            double px = x - fx * rr, py = y, pz = z - fz * rr;
            for (int i = 1; i <= 12; i++) {
                float ang = PI - PI * i / 12.0F;
                double nx = x + fx * cos(ang) * rr;
                double ny = y + sin(ang) * rr;
                double nz = z + fz * cos(ang) * rr;
                beam(s, px, py, pz, nx, ny, nz, r * 0.07F, col, alpha * 0.7F);
                px = nx;
                py = ny;
                pz = nz;
            }
        }
    }

    // ================================================================== tech / misc

    /** Targeting reticle on the ground (orbital strike, death mark). */
    public static void reticle(VfxSink s, double x, double y, double z, float r, float a, int main, int acc, float alpha) {
        float rot = a * 0.05F;
        ringH(s, x, y, z, r, main, alpha);
        ringH(s, x, y + 0.01D, z, r * 0.62F, acc, alpha * 0.8F);
        flat(s, VfxSprite.HEX, x, y + 0.02D, z, r * 0.45F, -rot, main, alpha * 0.8F, ADD);
        for (int k = 0; k < 4; k++) {
            float ang = rot + k * PI * 0.5F;
            double ax = x + cos(ang) * r * 1.2F, az = z + sin(ang) * r * 1.2F;
            double bx = x + cos(ang) * r * 0.7F, bz = z + sin(ang) * r * 0.7F;
            beam(s, ax, y + 0.03D, az, bx, y + 0.03D, bz, r * 0.06F, acc, alpha);
        }
        glow(s, x, y + 0.1D, z, r * 0.15F, 0xFFFFFF, alpha);
    }

    /** Hexagonal energy dome. */
    public static void hexDome(VfxSink s, double x, double y, double z, float r, float a, int main, int acc, float alpha) {
        for (int k = 0; k < 26; k++) {
            float zk = 1.0F - (k + 0.5F) / 26.0F; // upper hemisphere only, y in (0, 1]
            float rk = (float) Math.sqrt(Math.max(0.0F, 1.0F - zk * zk));
            float ang = k * 2.39996F + a * 0.01F;
            float nx = rk * cos(ang);
            float nz = rk * sin(ang);
            float wave = 0.5F + 0.5F * sin(a * 0.3F - zk * 5.0F);
            facing(s, VfxSprite.HEX, x + nx * r, y + zk * r, z + nz * r, nx, zk, nz, r * 0.2F, 0.0F,
                    k % 3 == 0 ? acc : main, (0.2F + 0.5F * wave) * alpha, ADD);
        }
        ringH(s, x, y + 0.05D, z, r, main, alpha);
    }

    /** Concentric sound rings travelling along (nx, ny, nz) from (x, y, z), with notes. */
    public static void soundRings(VfxSink s, double x, double y, double z, float nx, float ny, float nz, float len, float r,
                                  float a, int main, int acc, float alpha, int seed) {
        for (int k = 0; k < 5; k++) {
            float ph = (a / 8.0F + k / 5.0F) % 1.0F;
            double d = ph * len;
            ringN(s, x + nx * d, y + ny * d, z + nz * d, nx, ny, nz, r * (0.4F + 0.8F * ph), 0.0F, k % 2 == 0 ? main : acc,
                    alpha * (1.0F - ph));
        }
        for (int k = 0; k < 4; k++) {
            float ph = (a / 14.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            double d = ph * len;
            sprite(s, VfxSprite.NOTE, x + nx * d + cos(ang) * r * 0.7F, y + ny * d + 0.3D + ph * 0.6D,
                    z + nz * d + sin(ang) * r * 0.7F, 0.25F + r * 0.08F, srand(seed, k, 3) * 0.4F, acc, alpha * bump(ph, 0.2F));
        }
    }

    /** Equalizer bars standing in a circle, pulsing to a beat. */
    public static void equalizer(VfxSink s, double x, double y, double z, float r, float h, float a, int main, int acc,
                                 float alpha, int seed) {
        int n = 16;
        for (int k = 0; k < n; k++) {
            float ang = k * TAU / n + a * 0.01F;
            double bx = x + cos(ang) * r;
            double bz = z + sin(ang) * r;
            float beat = 0.3F + 0.7F * Math.abs(sin(a * 0.35F + rand(seed, k, 1) * 6.0F));
            hotBeam(s, bx, y, bz, bx, y + h * beat, bz, 0.18F + r * 0.01F, 0xFFFFFF, k % 2 == 0 ? main : acc, alpha);
        }
    }

    /** Spinning scythe blade (crescent + handle). */
    public static void scytheBlade(VfxSink s, double x, double y, double z, float nx, float ny, float nz, float size,
                                   float rot, int main, int core, int dark, float alpha) {
        facing(s, VfxSprite.CRESCENT, x, y, z, nx, ny, nz, size, rot, dark, alpha * 0.6F, ALPHA);
        facing(s, VfxSprite.CRESCENT, x, y, z, nx, ny, nz, size, rot, main, alpha, ADD);
        facing(s, VfxSprite.CRESCENT, x, y, z, nx, ny, nz, size * 0.85F, rot + 0.1F, core, alpha * 0.7F, ADD);
        basis(nx, ny, nz);
        float hx = ux * cos(rot + 2.4F) + vx * sin(rot + 2.4F);
        float hy = uy * cos(rot + 2.4F) + vy * sin(rot + 2.4F);
        float hz = uz * cos(rot + 2.4F) + vz * sin(rot + 2.4F);
        s.beam(VfxSprite.BEAM, x, y, z, x + hx * size * 1.3F, y + hy * size * 1.3F, z + hz * size * 1.3F, size * 0.12F,
                size * 0.1F, argb(alpha * 0.9F, dark), argb(alpha * 0.9F, dark), ALPHA);
    }
}
