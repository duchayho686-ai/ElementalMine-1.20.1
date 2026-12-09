package com.placeholder.modid.elementalbg.client.vfx;

import static com.placeholder.modid.elementalbg.client.vfx.VfxColor.argb;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;

/**
 * Building blocks shared by every effect: glows, rings, runes, lightning bolts, debris with
 * per-element motion and small 3D chunks (cubes / crystals). Render thread only: the scratch
 * fields below are reused instead of allocating vectors per frame.
 */
public final class VfxPrims {
    public static final boolean ADD = true;
    public static final boolean ALPHA = false;
    /** Ring sprite radius relative to its half-size (see generate_vfx_atlas.py). */
    private static final float RING_R = 0.78F;
    private static final float PI = (float) Math.PI;

    // scratch basis written by basis()
    static float ux, uy, uz, vx, vy, vz;
    // scratch position written by debrisPos()
    static double px, py, pz;
    private static final float[] CORNERS = new float[24];
    private static final float[] OCTA = new float[18];
    private static final float[][] OCTA_BASE = {{1, 0, 0}, {-1, 0, 0}, {0, 1.7F, 0}, {0, -1.7F, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] OCTA_FACES = {{2, 0, 4}, {2, 4, 1}, {2, 1, 5}, {2, 5, 0}, {3, 4, 0}, {3, 1, 4}, {3, 5, 1}, {3, 0, 5}};
    private static final int[][] CUBE_FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
    private static final float LX = 0.42F;
    private static final float LY = 0.82F;
    private static final float LZ = 0.39F;

    private VfxPrims() {
    }

    // ------------------------------------------------------------------ math

    /** Unit vectors u, v perpendicular to the unit direction d. */
    static void basis(float dx, float dy, float dz) {
        float ax = 0.0F;
        float ay = 1.0F;
        float az = 0.0F;
        if (Math.abs(dy) > 0.94F) {
            ax = 1.0F;
            ay = 0.0F;
        }
        float x = dy * az - dz * ay;
        float y = dz * ax - dx * az;
        float z = dx * ay - dy * ax;
        float l = (float) Math.sqrt(x * x + y * y + z * z);
        if (l < 1.0E-5F) {
            x = 1.0F;
            y = 0.0F;
            z = 0.0F;
            l = 1.0F;
        }
        ux = x / l;
        uy = y / l;
        uz = z / l;
        vx = uy * dz - uz * dy;
        vy = uz * dx - ux * dz;
        vz = ux * dy - uy * dx;
    }

    /** Deterministic unit vector on the sphere for (seed, k). */
    static float sphereX;
    static float sphereY;
    static float sphereZ;

    static void sphere(int seed, int k) {
        float z = srand(seed, k, 11);
        float a = rand(seed, k, 12) * VfxMath.TAU;
        float r = (float) Math.sqrt(Math.max(0.0F, 1.0F - z * z));
        sphereX = r * cos(a);
        sphereY = z;
        sphereZ = r * sin(a);
    }

    // ------------------------------------------------------------------ simple sprites

    /**
     * Share of every glowing layer that is also drawn alpha-blended underneath. Pure additive
     * light turns every hue toward white/yellow over a bright daytime sky; the underlay keeps the
     * element's color, the additive part keeps the glow at night.
     */
    public static float UNDER = 0.42F;
    private static float OVER = 0.78F;

    /** Called at the start of every painter entry point: applies the element's glow factor. */
    public static void begin(ElementStyle st) {
        OVER = 0.78F * st.glow;
        UNDER = 0.42F + (1.0F - st.glow) * 0.4F;
    }

    public static void glow(VfxSink s, double x, double y, double z, float size, int rgb, float a) {
        if (a > 0.01F && size > 0.005F) {
            s.sprite(VfxSprite.GLOW, x, y, z, size * 0.85F, 0.0F, argb(a * UNDER, rgb), ALPHA);
            s.sprite(VfxSprite.GLOW, x, y, z, size, 0.0F, argb(a * OVER, rgb), ADD);
        }
    }

    public static void sprite(VfxSink s, int sprite, double x, double y, double z, float size, float rot, int rgb, float a) {
        if (a > 0.01F && size > 0.005F) {
            s.sprite(sprite, x, y, z, size, rot, argb(a * UNDER, rgb), ALPHA);
            s.sprite(sprite, x, y, z, size, rot, argb(a * OVER, rgb), ADD);
        }
    }

    public static void shade(VfxSink s, int sprite, double x, double y, double z, float size, float rot, int rgb, float a) {
        if (a > 0.01F && size > 0.005F) {
            s.sprite(sprite, x, y, z, size, rot, argb(a, rgb), ALPHA);
        }
    }

    /** Glowing core: white-hot center, colored body, soft halo. */
    public static void orb(VfxSink s, double x, double y, double z, float size, int core, int main, int halo, float a) {
        // alpha underlay keeps the hue readable on a bright daytime sky (additive alone washes out)
        shade(s, VfxSprite.GLOW, x, y, z, size * 1.7F, 0.0F, main, a * 0.55F);
        glow(s, x, y, z, size * 2.6F, halo, a * 0.25F);
        glow(s, x, y, z, size * 1.35F, main, a * 0.65F);
        glow(s, x, y, z, size * 0.6F, core, a * 0.9F);
    }

    // ------------------------------------------------------------------ planes

    /** Horizontal sprite (ground decal) of the given radius, rotated by {@code rot}. */
    public static void flat(VfxSink s, int sprite, double x, double y, double z, float radius, float rot, int rgb, float a,
                            boolean additive) {
        if (a <= 0.01F || radius <= 0.01F) {
            return;
        }
        float c = cos(rot);
        float sn = sin(rot);
        if (additive) {
            s.plane(sprite, x, y, z, c, 0.0F, sn, -sn, 0.0F, c, radius, argb(a * UNDER, rgb), ALPHA);
            s.plane(sprite, x, y, z, c, 0.0F, sn, -sn, 0.0F, c, radius, argb(a * OVER, rgb), ADD);
        } else {
            s.plane(sprite, x, y, z, c, 0.0F, sn, -sn, 0.0F, c, radius, argb(a, rgb), ALPHA);
        }
    }

    /** Horizontal ring with the given visible radius. */
    public static void ringH(VfxSink s, double x, double y, double z, float radius, int rgb, float a) {
        flat(s, VfxSprite.RING, x, y, z, radius / RING_R, 0.0F, rgb, a, ADD);
    }

    /** Ring facing the unit normal n. */
    public static void ringN(VfxSink s, double x, double y, double z, float nx, float ny, float nz, float radius,
                             float rot, int rgb, float a) {
        if (a <= 0.01F || radius <= 0.01F) {
            return;
        }
        basis(nx, ny, nz);
        float c = cos(rot);
        float sn = sin(rot);
        float au = c * ux + sn * vx;
        float av = c * uy + sn * vy;
        float aw = c * uz + sn * vz;
        float bu = -sn * ux + c * vx;
        float bv = -sn * uy + c * vy;
        float bw = -sn * uz + c * vz;
        s.plane(VfxSprite.RING, x, y, z, au, av, aw, bu, bv, bw, radius / RING_R, argb(a * UNDER, rgb), ALPHA);
        s.plane(VfxSprite.RING, x, y, z, au, av, aw, bu, bv, bw, radius / RING_R, argb(a * OVER, rgb), ADD);
    }

    /** Any sprite on the plane facing n (e.g. a rune in front of the hand). */
    public static void facing(VfxSink s, int sprite, double x, double y, double z, float nx, float ny, float nz,
                              float size, float rot, int rgb, float a, boolean additive) {
        if (a <= 0.01F || size <= 0.01F) {
            return;
        }
        basis(nx, ny, nz);
        float c = cos(rot);
        float sn = sin(rot);
        float au = c * ux + sn * vx;
        float av = c * uy + sn * vy;
        float aw = c * uz + sn * vz;
        float bu = -sn * ux + c * vx;
        float bv = -sn * uy + c * vy;
        float bw = -sn * uz + c * vz;
        if (additive) {
            s.plane(sprite, x, y, z, au, av, aw, bu, bv, bw, size, argb(a * UNDER, rgb), ALPHA);
            s.plane(sprite, x, y, z, au, av, aw, bu, bv, bw, size, argb(a * OVER, rgb), ADD);
        } else {
            s.plane(sprite, x, y, z, au, av, aw, bu, bv, bw, size, argb(a, rgb), ALPHA);
        }
    }

    /** Ground magic circle: rune + outer ring, two layers counter-rotating. */
    public static void rune(VfxSink s, double x, double y, double z, float radius, float rot, int main, int accent, float a) {
        flat(s, VfxSprite.RUNE, x, y, z, radius, rot, main, a, ADD);
        flat(s, VfxSprite.RUNE, x, y + 0.01D, z, radius * 0.62F, -rot * 1.6F, accent, a * 0.8F, ADD);
        flat(s, VfxSprite.GLOW, x, y - 0.01D, z, radius * 1.1F, 0.0F, main, a * 0.25F, ADD);
    }

    // ------------------------------------------------------------------ beams

    public static void beam(VfxSink s, double ax, double ay, double az, double bx, double by, double bz,
                            float width, int rgb, float a) {
        if (a > 0.01F && width > 0.005F) {
            int u = argb(a * UNDER, rgb);
            int c = argb(a * OVER, rgb);
            s.beam(VfxSprite.BEAM, ax, ay, az, bx, by, bz, width * 0.8F, width * 0.8F, u, u, ALPHA);
            s.beam(VfxSprite.BEAM, ax, ay, az, bx, by, bz, width, width, c, c, ADD);
        }
    }

    /** Tapered streak (trail): full color at A, transparent at B. */
    public static void streak(VfxSink s, double ax, double ay, double az, double bx, double by, double bz,
                              float widthA, float widthB, int rgb, float a) {
        if (a > 0.01F) {
            s.beam(VfxSprite.BEAM, ax, ay, az, bx, by, bz, widthA * 0.8F, widthB * 0.8F, argb(a * UNDER, rgb), argb(0.0F, rgb), ALPHA);
            s.beam(VfxSprite.BEAM, ax, ay, az, bx, by, bz, widthA, widthB, argb(a * OVER, rgb), argb(0.0F, rgb), ADD);
        }
    }

    /** Glow + white core beam. */
    public static void hotBeam(VfxSink s, double ax, double ay, double az, double bx, double by, double bz,
                               float width, int core, int main, float a) {
        underBeam(s, ax, ay, az, bx, by, bz, width * 2.0F, main, a * 0.45F);
        beam(s, ax, ay, az, bx, by, bz, width * 2.6F, main, a * 0.4F);
        beam(s, ax, ay, az, bx, by, bz, width * 0.8F, core, a * 0.9F);
    }

    /** Alpha-blended colored beam drawn under additive layers (hue stays visible in daylight). */
    public static void underBeam(VfxSink s, double ax, double ay, double az, double bx, double by, double bz,
                                 float width, int rgb, float a) {
        if (a > 0.01F && width > 0.005F) {
            int c = argb(a, rgb);
            s.beam(VfxSprite.BEAM, ax, ay, az, bx, by, bz, width, width, c, c, ALPHA);
        }
    }

    /** Jagged lightning from A to B with one branch. Same seed gives the same shape. */
    public static void bolt(VfxSink s, double ax, double ay, double az, double bx, double by, double bz,
                            int seed, float width, int glowRgb, float a) {
        if (a <= 0.01F) {
            return;
        }
        double dx = bx - ax;
        double dy = by - ay;
        double dz = bz - az;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-3D) {
            return;
        }
        basis((float) (dx / len), (float) (dy / len), (float) (dz / len));
        float bu1 = ux, bu2 = uy, bu3 = uz, bv1 = vx, bv2 = vy, bv3 = vz;
        int n = len > 6.0D ? 9 : 6;
        double prevX = ax;
        double prevY = ay;
        double prevZ = az;
        float jag = (float) (len * 0.12D);
        for (int i = 1; i <= n; i++) {
            float f = (float) i / n;
            float env = sin(f * PI);
            float ou = srand(seed, i, 1) * jag * env;
            float ov = srand(seed, i, 2) * jag * env;
            double cx = ax + dx * f + bu1 * ou + bv1 * ov;
            double cy = ay + dy * f + bu2 * ou + bv2 * ov;
            double cz = az + dz * f + bu3 * ou + bv3 * ov;
            underBeam(s, prevX, prevY, prevZ, cx, cy, cz, width * 3.5F, glowRgb, a * 0.5F);
            beam(s, prevX, prevY, prevZ, cx, cy, cz, width * 6.0F, glowRgb, a * 0.55F);
            beam(s, prevX, prevY, prevZ, cx, cy, cz, width, 0xFFFFFF, a);
            if (i == n / 2) {
                float bl = (float) len * 0.35F;
                double ex = cx + (bu1 * srand(seed, 7, 3) + bv1 * srand(seed, 7, 4) + dx / len * 0.5D) * bl;
                double ey = cy + (bu2 * srand(seed, 7, 3) + bv2 * srand(seed, 7, 4) + dy / len * 0.5D) * bl;
                double ez = cz + (bu3 * srand(seed, 7, 3) + bv3 * srand(seed, 7, 4) + dz / len * 0.5D) * bl;
                beam(s, cx, cy, cz, ex, ey, ez, width * 2.6F, glowRgb, a * 0.35F);
                beam(s, cx, cy, cz, ex, ey, ez, width * 0.6F, 0xFFFFFF, a * 0.7F);
            }
            prevX = cx;
            prevY = cy;
            prevZ = cz;
        }
    }

    // ------------------------------------------------------------------ debris

    /**
     * Position of debris piece {@code k} launched from the origin along a hashed direction,
     * moved according to the element's motion. Result in {@link #px}, {@link #py}, {@link #pz}.
     *
     * @param up 0..1 how much the launch direction is biased upward
     */
    static void debrisPos(ElementStyle st, int seed, int k, double ox, double oy, double oz, float age, float speed, float up) {
        sphere(seed, k);
        float dx = sphereX;
        float dy = Math.abs(sphereY) * up + sphereY * (1.0F - up);
        float dz = sphereZ;
        float sp = speed * (0.55F + 0.45F * rand(seed, k, 5));
        // decelerating travel: distance approaches sp * 7
        float travel = sp * 7.0F * (1.0F - (float) Math.exp(-age / 7.0F));
        double x = dx * travel;
        double y = dy * travel;
        double z = dz * travel;
        switch (st.motion) {
            case RISE -> y += 0.035D * age;
            case FALL -> {
                travel = sp * age * 0.9F;
                x = dx * travel;
                z = dz * travel;
                y = (dy * 0.8F + 0.35F) * sp * age - 0.016D * age * age;
            }
            case FLUTTER -> {
                y -= 0.018D * age;
                x += sin(age * 0.25F + k) * 0.25F;
                z += cos(age * 0.21F + k * 1.7F) * 0.25F;
            }
            case SWIRL -> {
                float ang = age * 0.16F * st.spin;
                double rx = x * cos(ang) - z * sin(ang);
                double rz = x * sin(ang) + z * cos(ang);
                x = rx;
                z = rz;
                y += 0.02D * age;
            }
            case JITTER -> {
                int step = (int) (age / 2.0F);
                x += srand(seed, k * 31 + step, 1) * 0.22F;
                y += srand(seed, k * 31 + step, 2) * 0.22F;
                z += srand(seed, k * 31 + step, 3) * 0.22F;
            }
            case ORBIT -> {
                float ang = age * 0.12F * st.spin;
                double rx = x * cos(ang) - z * sin(ang);
                double rz = x * sin(ang) + z * cos(ang);
                x = rx;
                z = rz;
                y += 0.012D * age;
            }
            case DRIFT -> {
                x *= 0.75D;
                z *= 0.75D;
                y = y * 0.6D + 0.012D * age;
            }
            case SINK -> {
                float far = sp * 7.0F;
                float f = 1.0F - VfxMath.clamp01(age / 14.0F);
                x = dx * far * f;
                y = dy * far * f;
                z = dz * far * f;
            }
        }
        px = ox + x;
        py = oy + y;
        pz = oz + z;
    }

    /**
     * A burst of motif sprites (and 3D chunks for rock / crystal elements).
     *
     * @param t normalized life 0..1 (for fading)
     */
    public static void debris(VfxSink s, ElementStyle st, int seed, double ox, double oy, double oz, int count, float age,
                              float t, float speed, float size, float up, float a) {
        float fadeA = a * (1.0F - t * t);
        if (fadeA <= 0.01F) {
            return;
        }
        for (int k = 0; k < count; k++) {
            debrisPos(st, seed, k, ox, oy, oz, age, speed, up);
            float sz = size * (0.6F + 0.6F * rand(seed, k, 6)) * (1.0F - t * 0.6F);
            float rot = rand(seed, k, 7) * VfxMath.TAU + age * 0.08F * st.spin * (k % 2 == 0 ? 1 : -1);
            int sprite = (k % 3 == 2) ? st.motif2 : st.motif;
            int color = (k % 2 == 0) ? st.mainAt(age, k) : st.accentAt(age, k);
            if (sprite == VfxSprite.SMOKE) {
                shade(s, VfxSprite.SMOKE, px, py, pz, sz * 1.4F, rot, st.shadow, fadeA * 0.45F);
                glow(s, px, py, pz, sz * 0.8F, color, fadeA * 0.35F);
            } else {
                sprite(s, sprite, px, py, pz, sz, rot, color, fadeA);
                glow(s, px, py, pz, sz * 1.3F, color, fadeA * 0.25F);
            }
        }
        if (st.chunk != ElementStyle.Chunk.NONE) {
            int chunks = Math.max(2, count / 3);
            for (int k = 0; k < chunks; k++) {
                int kk = 100 + k;
                debrisPos(st.motion == ElementStyle.Motion.FALL ? st : FALLING, seed, kk, ox, oy, oz, age, speed * 0.9F, 0.7F);
                float sz = size * (st.chunk == ElementStyle.Chunk.CUBE ? 1.5F : 1.1F) * (0.5F + 0.5F * rand(seed, kk, 6))
                        * (1.0F - t * 0.3F);
                chunk(s, st, px, py, pz, sz, age * 0.15F + kk, age * 0.11F + kk * 0.7F, Math.min(1.0F, fadeA * 1.4F));
            }
        }
    }

    private static final ElementStyle FALLING = ElementStyle.builder("_fall", 0, 0, 0)
            .motion(ElementStyle.Motion.FALL).build();

    /** Converging motes (charging): each mote loops from {@code radius} to the center every {@code period} ticks. */
    public static void converge(VfxSink s, ElementStyle st, int seed, double cx, double cy, double cz, int count,
                                float radius, float age, float period, float size, float a) {
        for (int k = 0; k < count; k++) {
            float phase = (age / period + rand(seed, k, 1)) % 1.0F;
            sphere(seed, k);
            float spiral = phase * 2.2F * st.spin;
            float r = radius * (1.0F - VfxMath.easeIn(phase));
            float c = cos(spiral);
            float sn = sin(spiral);
            float dx = sphereX * c - sphereZ * sn;
            float dz = sphereX * sn + sphereZ * c;
            float dy = sphereY;
            double x = cx + dx * r;
            double y = cy + dy * r;
            double z = cz + dz * r;
            float alpha = a * VfxMath.bump(phase, 0.35F);
            int color = k % 2 == 0 ? st.mainAt(age, k) : st.accentAt(age, k);
            int sprite = k % 3 == 0 ? st.motif : VfxSprite.GLOW;
            if (sprite == VfxSprite.SMOKE) {
                shade(s, VfxSprite.SMOKE, x, y, z, size * 2.0F, phase * 4.0F, st.shadow, alpha * 0.5F);
            } else {
                sprite(s, sprite, x, y, z, size * (1.2F - phase * 0.5F), phase * 6.0F + k, color, alpha);
            }
            float tail = radius * 0.25F;
            streak(s, x, y, z, x + dx * tail, y + dy * tail, z + dz * tail, size * 0.7F, 0.0F, color, alpha * 0.6F);
        }
    }

    // ------------------------------------------------------------------ 3D chunks

    /** Shaded cube (rock) or elongated octahedron (crystal) with a glow, rotated by yaw / pitch. */
    public static void chunk(VfxSink s, ElementStyle st, double cx, double cy, double cz, float size, float yaw, float pitch,
                             float a) {
        if (a <= 0.02F || size <= 0.01F) {
            return;
        }
        float cyw = cos(yaw);
        float syw = sin(yaw);
        float cp = cos(pitch);
        float sp = sin(pitch);
        if (st.chunk == ElementStyle.Chunk.OCTA) {
            float[] v = OCTA;
            for (int i = 0; i < 6; i++) {
                rotate(OCTA_BASE[i][0] * size * 0.6F, OCTA_BASE[i][1] * size * 0.6F, OCTA_BASE[i][2] * size * 0.6F,
                        cyw, syw, cp, sp, v, i * 3);
            }
            int body = st.rainbow ? VfxColor.hue(yaw * 0.1F) : st.accent;
            for (int[] f : OCTA_FACES) {
                tri(s, v, f[0], f[1], f[2], cx, cy, cz, body, a * 0.62F);
            }
            glow(s, cx, cy, cz, size * 1.5F, st.main, a * 0.45F);
            return;
        }
        float[] c = CORNERS;
        int i = 0;
        for (int x = -1; x <= 1; x += 2) {
            for (int y = -1; y <= 1; y += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    rotate(x * size * 0.5F, y * size * 0.5F, z * size * 0.5F, cyw, syw, cp, sp, c, i);
                    i += 3;
                }
            }
        }
        int rock = VfxColor.lerpRgb(st.shadow, st.accent, 0.45F);
        for (int[] f : CUBE_FACES) {
            quadFace(s, c, f, cx, cy, cz, rock, a);
        }
        // hot glow for lava / explosion rocks, faint dust for earth
        glow(s, cx, cy, cz, size * 1.4F, st.main, a * (st.smoke && st.motion != ElementStyle.Motion.FALL ? 0.5F : 0.3F));
    }

    /** Shaded cube of any color (no element glow). */
    public static void solidCube(VfxSink s, double cx, double cy, double cz, float size, float yaw, float pitch, int rgb,
                                 float a) {
        if (a <= 0.02F || size <= 0.01F) {
            return;
        }
        float cyw = cos(yaw);
        float syw = sin(yaw);
        float cp = cos(pitch);
        float sp = sin(pitch);
        float[] c = CORNERS;
        int i = 0;
        for (int x = -1; x <= 1; x += 2) {
            for (int y = -1; y <= 1; y += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    rotate(x * size * 0.5F, y * size * 0.5F, z * size * 0.5F, cyw, syw, cp, sp, c, i);
                    i += 3;
                }
            }
        }
        for (int[] f : CUBE_FACES) {
            quadFace(s, c, f, cx, cy, cz, rgb, a);
        }
    }

    private static void rotate(float x, float y, float z, float cyw, float syw, float cp, float sp, float[] out, int o) {
        float x1 = x * cyw - z * syw;
        float z1 = x * syw + z * cyw;
        float y2 = y * cp - z1 * sp;
        float z2 = y * sp + z1 * cp;
        out[o] = x1;
        out[o + 1] = y2;
        out[o + 2] = z2;
    }

    private static float shadeFactor(float nx, float ny, float nz) {
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1.0E-6F) {
            return 0.6F;
        }
        float d = (nx * LX + ny * LY + nz * LZ) / l;
        return 0.45F + 0.55F * Math.max(0.0F, d);
    }

    private static void quadFace(VfxSink s, float[] c, int[] f, double cx, double cy, double cz, int rgb, float a) {
        int i0 = f[0] * 3, i1 = f[1] * 3, i2 = f[2] * 3, i3 = f[3] * 3;
        float ax = c[i1] - c[i0], ay = c[i1 + 1] - c[i0 + 1], az = c[i1 + 2] - c[i0 + 2];
        float bx = c[i3] - c[i0], by = c[i3 + 1] - c[i0 + 1], bz = c[i3 + 2] - c[i0 + 2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        // faces are wound inconsistently by the generic table: use |n| facing outward from center
        float mx = (c[i0] + c[i2]) * 0.5F, my = (c[i0 + 1] + c[i2 + 1]) * 0.5F, mz = (c[i0 + 2] + c[i2 + 2]) * 0.5F;
        if (nx * mx + ny * my + nz * mz < 0.0F) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
        }
        int col = VfxColor.scale(rgb, shadeFactor(nx, ny, nz));
        s.quad(VfxSprite.SOLID, cx + c[i0], cy + c[i0 + 1], cz + c[i0 + 2], cx + c[i1], cy + c[i1 + 1], cz + c[i1 + 2],
                cx + c[i2], cy + c[i2 + 1], cz + c[i2 + 2], cx + c[i3], cy + c[i3 + 1], cz + c[i3 + 2], argb(a, col), ALPHA);
    }

    private static void tri(VfxSink s, float[] v, int a0, int a1, int a2, double cx, double cy, double cz, int rgb, float a) {
        int i0 = a0 * 3, i1 = a1 * 3, i2 = a2 * 3;
        float ax = v[i1] - v[i0], ay = v[i1 + 1] - v[i0 + 1], az = v[i1 + 2] - v[i0 + 2];
        float bx = v[i2] - v[i0], by = v[i2 + 1] - v[i0 + 1], bz = v[i2 + 2] - v[i0 + 2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float mx = v[i0] + v[i1] + v[i2], my = v[i0 + 1] + v[i1 + 1] + v[i2 + 1], mz = v[i0 + 2] + v[i1 + 2] + v[i2 + 2];
        if (nx * mx + ny * my + nz * mz < 0.0F) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
        }
        int col = VfxColor.hot(VfxColor.scale(rgb, shadeFactor(nx, ny, nz)), 0.15F);
        s.quad(VfxSprite.SOLID, cx + v[i0], cy + v[i0 + 1], cz + v[i0 + 2], cx + v[i1], cy + v[i1 + 1], cz + v[i1 + 2],
                cx + v[i2], cy + v[i2 + 1], cz + v[i2 + 2], cx + v[i2], cy + v[i2 + 1], cz + v[i2 + 2], argb(a, col), ALPHA);
    }
}
