package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.ZoneTimings3;

import static com.placeholder.modid.elementalbg.client.vfx.FormPrims.cube;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.TAU;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeIn;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOutCubic;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ADD;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ALPHA;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.beam;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.bolt;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.flat;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.glow;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.hotBeam;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringH;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringN;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.shade;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sprite;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.streak;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.underBeam;

/**
 * 0.27.0: the Gravity element remade after the user's "Dark Gravity Sphere" reference (a Three.js effect, MIT licence,
 * 00GameDevs; only its look is reproduced here, no code). One motif kit shared by all six Gravity spells:
 * <ul>
 *   <li>{@link #sigil}: summoning circle on the ground: glyph band (magenta), crimson five-point star, violet light
 *   pillars rising around the rim;</li>
 *   <li>{@link #darkSphere}: pitch-black core with a hot magenta rim, white forked lightning flickering inside, two
 *   tilted accretion rings, a ragged dark ink plume and rock chips orbiting;</li>
 *   <li>{@link #crater}: glowing magenta fissures, a dark scorch and rock slabs jutting out;</li>
 *   <li>{@link #skyBeam}: the violet column of the collapse.</li>
 * </ul>
 * Sizes (radius, sphere size, heights) are the ones the old gravity circle / ringed orb used, so the spells keep their
 * footprint and thickness.
 */
public final class GravityForms {
    /** Palette of the reference. */
    public static final int PRIMARY = 0x8828F0;
    public static final int RIM = 0xFF1FD4;
    static final int CORE = 0xF8ECFF;
    static final int COOL = 0x5E1AFF;
    static final int WARM = 0xFF1464;
    static final int VOID = 0x040108;
    static final int TEAL = 0x3FD8F0;
    static final int ROCK = 0x1C1424;
    static final int ROCK_LIT = 0x2E2236;

    static final double[] P = new double[3];

    private GravityForms() {
    }

    // ================================================================== motif kit

    /**
     * Summoning circle of radius r at ground height y. {@code rise} (0..1) grows the light pillars, {@code press}
     * adds the falling pressure rings of the crush spells.
     */
    public static void sigil(VfxSink s, double x, double y, double z, float r, float a, float alpha, float rise,
                             boolean press) {
        if (alpha <= 0.01F || r <= 0.05F) {
            return;
        }
        flat(s, VfxSprite.GLOW, x, y + 0.01D, z, r * 1.15F, 0.0F, VOID, alpha * 0.6F, ALPHA);
        flat(s, VfxSprite.GLOW, x, y + 0.02D, z, r * 1.2F, 0.0F, PRIMARY, alpha * 0.3F, ADD);
        flat(s, VfxSprite.RUNE_BAND, x, y + 0.04D, z, r, a * 0.012F, RIM, alpha * 0.95F, ADD);
        ringH(s, x, y + 0.05D, z, r * 1.0F, CORE, alpha * 0.35F);
        flat(s, VfxSprite.PENTACLE, x, y + 0.06D, z, r * 0.8F, -a * 0.018F, WARM, alpha * 0.65F, ADD);
        flat(s, VfxSprite.PENTACLE, x, y + 0.07D, z, r * 0.32F, a * 0.04F, COOL, alpha * 0.6F, ADD);
        flat(s, VfxSprite.GLOW, x, y + 0.08D, z, r * 0.45F, 0.0F, RIM, alpha * 0.25F, ADD);
        // light pillars around the rim
        if (rise > 0.01F) {
            int n = r > 4.0F ? 10 : 6;
            float h = (0.9F + r * 0.22F) * rise;
            float w = 0.16F + r * 0.035F;
            for (int k = 0; k < n; k++) {
                float ang = k * TAU / n + a * 0.012F;
                double px = x + cos(ang) * r * 0.9F;
                double pz = z + sin(ang) * r * 0.9F;
                float flick = 0.6F + 0.4F * sin(a * 0.35F + k * 2.3F);
                float hk = h * (0.75F + 0.35F * rand(k, 3, 9));
                underBeam(s, px, y, pz, px, y + hk, pz, w, PRIMARY, alpha * 0.25F * flick);
                streak(s, px, y + 0.05D, pz, px, y + hk, pz, w * 1.3F, w * 0.4F, RIM, alpha * 0.8F * flick);
                streak(s, px, y + 0.05D, pz, px, y + hk * 0.6D, pz, w * 0.4F, 0.0F, CORE, alpha * 0.5F * flick);
            }
        }
        if (press) {
            for (int k = 0; k < 4; k++) {
                float ph = (a / 11.0F + k / 4.0F) % 1.0F;
                double hy = y + (2.5D + r * 0.5D) * (1.0F - easeOutCubic(ph));
                ringH(s, x, hy, z, r * (1.05F - 0.25F * ph), k % 2 == 0 ? RIM : COOL, alpha * bump(ph, 0.2F) * 0.85F);
            }
        }
    }

    /**
     * The dark gravity sphere: visual radius R (black core). {@code storm} adds the ink plume and the orbiting rock
     * chips (big casts only).
     */
    public static void darkSphere(VfxSink s, double x, double y, double z, float R, float a, float alpha, int seed,
                                  boolean storm) {
        if (alpha <= 0.01F || R <= 0.02F) {
            return;
        }
        // alpha pass first (drawn in this order): ink plume, violet halo, then the black core over both. Additive
        // layers come after and never cover the core's middle, so it stays pitch black like the reference.
        if (storm) {
            shade(s, VfxSprite.INK, x, y, z, R * 2.3F, a * 0.012F, VOID, alpha * 0.8F);
            shade(s, VfxSprite.INK, x, y, z, R * 2.0F, -a * 0.02F + 0.4F, COOL, alpha * 0.25F);
        }
        shade(s, VfxSprite.GLOW, x, y, z, R * 2.4F, 0.0F, PRIMARY, alpha * 0.5F);
        shade(s, VfxSprite.GLOW, x, y, z, R * 1.6F, 0.0F, RIM, alpha * 0.35F);
        shade(s, VfxSprite.GLOW, x, y, z, R * 1.3F, 0.0F, 0x000000, alpha);
        shade(s, VfxSprite.GLOW, x, y, z, R * 1.05F, 0.0F, 0x000000, alpha);
        // soft outer halo as a wide ring (additive, hollow)
        sprite(s, VfxSprite.RING, x, y, z, R / 0.78F * 1.35F, 0.0F, PRIMARY, alpha * 0.45F);
        // accretion rings (they cross the sphere)
        for (int k = 0; k < 2; k++) {
            float tilt = 0.35F + k * 0.5F;
            float ang = a * (0.05F + k * 0.03F) + k * 2.2F;
            ringN(s, x, y, z, sin(tilt) * cos(ang), cos(tilt), sin(tilt) * sin(ang), R * (1.45F + k * 0.35F), a * 0.1F,
                    k == 0 ? RIM : COOL, alpha * 0.7F);
        }
        // hot rim
        sprite(s, VfxSprite.RING, x, y, z, R / 0.78F * 1.05F, a * 0.05F, WARM, alpha * 0.55F);
        sprite(s, VfxSprite.RING, x, y, z, R / 0.78F, 0.0F, RIM, alpha);
        sprite(s, VfxSprite.RING, x, y, z, R / 0.78F * 0.93F, 0.0F, CORE, alpha * 0.3F);
        // the storm inside: white forked lightning that re-forms every few ticks
        int step = (int) (a / 3.0F);
        float flick = 0.55F + 0.45F * rand(seed, step, 5);
        sprite(s, VfxSprite.LIGHTNING_WEB, x, y, z, R * 0.85F, step * 2.1F + seed, CORE, alpha * flick);
        sprite(s, VfxSprite.LIGHTNING_WEB, x, y, z, R * 0.7F, -step * 1.3F + seed * 0.5F, RIM, alpha * 0.45F * (1.0F - flick * 0.5F));
        glow(s, x, y, z, R * 0.22F, CORE, alpha * 0.45F * flick);
        if (storm) {
            for (int k = 0; k < 7; k++) {
                float ang = a * (0.04F + 0.02F * rand(seed, k, 1)) + k * TAU / 7.0F;
                float d = R * (1.6F + 0.5F * rand(seed, k, 2));
                double ox = x + cos(ang) * d;
                double oy = y + sin(ang * 0.7F + k) * R * 0.45F;
                double oz = z + sin(ang) * d;
                cube(s, ox, oy, oz, R * (0.08F + 0.06F * rand(seed, k, 3)), a * 0.07F + k, a * 0.05F + k * 0.7F,
                        k % 2 == 0 ? ROCK : ROCK_LIT, alpha);
            }
        }
    }

    /** Glowing fissures, dark scorch, rock slabs. {@code t} 0..1 is the age of the crater (slabs settle). */
    public static void crater(VfxSink s, double x, double y, double z, float r, float rot, float alpha, float t, int seed,
                              int slabs) {
        if (alpha <= 0.01F) {
            return;
        }
        flat(s, VfxSprite.GLOW, x, y + 0.02D, z, r * 1.1F, 0.0F, VOID, alpha * 0.7F, ALPHA);
        flat(s, VfxSprite.FISSURE, x, y + 0.03D, z, r, rot, VOID, alpha * 0.8F, ALPHA);
        float heat = alpha * (0.7F + 0.3F * (1.0F - t));
        flat(s, VfxSprite.FISSURE, x, y + 0.04D, z, r * 0.98F, rot, RIM, heat, ADD);
        flat(s, VfxSprite.FISSURE, x, y + 0.05D, z, r * 0.6F, rot + 1.1F, CORE, heat * 0.5F * (1.0F - t), ADD);
        flat(s, VfxSprite.GLOW, x, y + 0.06D, z, r * 0.35F, 0.0F, WARM, heat * 0.6F, ADD);
        for (int k = 0; k < slabs; k++) {
            float ang = k * TAU / slabs + srand(seed, k, 1) * 0.3F;
            float d = r * (0.45F + 0.35F * rand(seed, k, 2));
            float pop = easeOutCubic(clamp01(t * 4.0F));
            double sx = x + cos(ang) * d;
            double sz = z + sin(ang) * d;
            float size = r * (0.07F + 0.05F * rand(seed, k, 3));
            cube(s, sx, y + size * 0.4F * pop, sz, size * pop, ang, 0.5F + 0.4F * rand(seed, k, 4), k % 2 == 0 ? ROCK : ROCK_LIT,
                    alpha);
            glow(s, sx, y + 0.1D, sz, size * 2.2F, RIM, alpha * 0.35F * (1.0F - t));
        }
    }

    /** The collapse column. */
    public static void skyBeam(VfxSink s, double x, double y, double z, float h, float w, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        hotBeam(s, x, y, z, x, y + h, z, w, CORE, PRIMARY, alpha);
        beam(s, x, y, z, x, y + h, z, w * 4.5F, PRIMARY, alpha * 0.15F);
        beam(s, x, y, z, x, y + h * 0.6D, z, w * 2.2F, RIM, alpha * 0.25F);
    }

    /** Lightning tendrils from the sphere down to the circle. */
    public static void tendrils(VfxSink s, double x, double y, double z, double gy, float r, float a, float alpha, int seed,
                                int count) {
        int ls = seed + (int) (a / 2.0F) * 11;
        for (int k = 0; k < count; k++) {
            float ang = rand(ls, k, 1) * TAU;
            float d = r * (0.2F + 0.6F * rand(ls, k, 2));
            bolt(s, x, y, z, x + cos(ang) * d, gy + 0.1D, z + sin(ang) * d, ls + k, 0.05F, k % 2 == 0 ? CORE : RIM,
                    alpha * (0.5F + 0.5F * rand(ls, k, 3)));
        }
    }

    /** Rock chips and violet streaks spiralling into a point. */
    public static void pull(VfxSink s, double x, double y, double z, float r, float a, float alpha, int seed, int count,
                            float period) {
        for (int k = 0; k < count; k++) {
            float ph = (a / period + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU + ph * 4.0F;
            float d = r * (1.0F - easeIn(ph));
            double px = x + cos(ang) * d;
            double pz = z + sin(ang) * d;
            double py = y + (rand(seed, k, 3) - 0.5F) * r * 0.5F * (1.0F - ph);
            float fade = alpha * bump(ph, 0.25F);
            if (k % 3 == 0) {
                cube(s, px, py, pz, 0.1F + 0.08F * rand(seed, k, 4), a * 0.1F + k, a * 0.08F + k, ROCK, fade);
            }
            streak(s, px, py, pz, px + cos(ang + 1.3F) * 0.7D, py, pz + sin(ang + 1.3F) * 0.7D, 0.07F, 0.0F,
                    k % 2 == 0 ? RIM : COOL, fade);
        }
    }

    // ================================================================== spells

    /** I. Graviton orb in flight: small dark sphere, rim trail and a few chips pulled along. */
    public static void projectile(VfxSink s, double x, double y, double z, double[] trail, int n, float a, float in,
                                  int seed) {
        for (int i = 0; i < n; i++) {
            float k = 1.0F - (float) i / n;
            double tx = trail[i * 3];
            double ty = trail[i * 3 + 1];
            double tz = trail[i * 3 + 2];
            shade(s, VfxSprite.SMOKE, tx, ty, tz, 0.35F + 0.25F * (1.0F - k), i + a * 0.1F, VOID, 0.45F * k * in);
            sprite(s, VfxSprite.GLOW, tx, ty, tz, 0.28F * k + 0.05F, 0.0F, i % 2 == 0 ? RIM : PRIMARY, 0.6F * k * in);
        }
        darkSphere(s, x, y, z, 0.45F, a, in, seed, false);
        pull(s, x, y, z, 1.8F, a, 0.8F * in, seed, 8, 10.0F);
    }

    /** Held / charging object (hand orb). */
    public static void object(VfxSink s, double x, double y, double z, float size, float a, float in, int seed) {
        darkSphere(s, x, y, z, size * 0.6F, a, in, seed, false);
    }

    /** Projectile / spell impact. */
    public static void impact(VfxSink s, double px, double py, double pz, float a, float t, float r, int seed) {
        float f = 1.0F - t;
        float e = easeOutCubic(t);
        double gy = py + 0.06D;
        sigil(s, px, gy, pz, r * (1.2F - 0.5F * e), a, f, 0.6F * f, true);
        darkSphere(s, px, py + 0.8D, pz, r * 0.35F * (1.0F - e), a, f, seed, false);
        glow(s, px, py + 0.8D, pz, r * (0.4F + 1.2F * e), RIM, f * 0.6F);
        ringH(s, px, gy + 0.1D, pz, r * (0.3F + 1.2F * e), RIM, f);
        crater(s, px, gy, pz, r * 0.9F, seed, f, t, seed, 0);
    }

    /** Hit flash on a body. */
    public static void hit(VfxSink s, double cx, double cy, double cz, float h, float t, float a, int seed) {
        float f = 1.0F - t;
        float e = easeOutCubic(t);
        double y = cy + h * 0.5D;
        shade(s, VfxSprite.GLOW, cx, y, cz, 0.5F + 0.4F * e, 0.0F, 0x000000, f * 0.8F);
        sprite(s, VfxSprite.RING, cx, y, cz, (0.4F + 0.9F * e) / 0.78F, 0.0F, RIM, f);
        sprite(s, VfxSprite.LIGHTNING_WEB, cx, y, cz, 0.6F + 0.4F * e, seed, CORE, f * 0.8F);
    }

    /** Small ground circle (dash start, shield, trap). */
    public static void circle(VfxSink s, double x, double y, double z, float r, float a, float alpha, boolean press) {
        sigil(s, x, y, z, r, a, alpha, press ? 0.5F : 0.0F, press);
    }

    /** II. Gravity well: circle, a singularity that gathers matter, implosion into a crater. */
    public static void well(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed) {
        double gy = cy + 0.05D;
        float implode = life - ZoneTimings3.WELL_IMPLODE_BEFORE;
        float grow = easeOutCubic(clamp01(a / 10.0F));
        float pre = clamp01(1.0F - (a - implode) / 2.0F);
        sigil(s, cx, gy, cz, r * grow, a, 0.55F * in * pre, grow, false);
        double oy = cy + 1.4D;
        float core = (0.5F + 0.6F * grow + 0.3F * clamp01(a / implode)) * pre;
        darkSphere(s, cx, oy, cz, core, a, in * pre, seed, true);
        pull(s, cx, oy, cz, r * 1.5F, a, in * pre, seed, 12, 16.0F);
        tendrils(s, cx, oy, cz, gy, r, a, 0.5F * in * pre, seed, 2);
        float t = (a - implode) / ZoneTimings3.WELL_IMPLODE_BEFORE;
        if (t >= 0.0F && t < 1.0F) {
            float e = easeOutCubic(t);
            float f = 1.0F - t;
            skyBeam(s, cx, gy, cz, 10.0F + r, 0.35F * f + 0.1F, in * f);
            glow(s, cx, oy, cz, 2.5F + r * e, RIM, 0.7F * in * f);
            ringH(s, cx, gy + 0.2D, cz, r * (0.3F + 1.4F * e), RIM, in * f);
            ringN(s, cx, oy, cz, 0.0F, 0.0F, 1.0F, r * e, a * 0.1F, COOL, 0.8F * in * f);
            crater(s, cx, gy, cz, r * 0.9F, seed, in * f, t, seed, 8);
        }
    }

    /** IV. Gravity press: circle, the falling weight, then fissures and slabs. */
    public static void press(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed) {
        double gy = cy + 0.05D;
        float fade = clamp01((life - a) / 10.0F);
        float drop = clamp01(a / ZoneTimings3.PRESS_SLAM);
        sigil(s, cx, gy, cz, r, a, 0.55F * in * fade, 0.8F, true);
        // the invisible weight: a dark pentacle plate falling onto the circle, then pressing
        double py = gy + 0.4D + 6.0D * (1.0F - easeIn(drop)) + 0.15D * sin(a * 0.6F) * (drop >= 1.0F ? 1.0F : 0.0F);
        flat(s, VfxSprite.PENTACLE, cx, py, cz, r * 0.95F, a * 0.01F, RIM, 0.55F * in * fade, ADD);
        flat(s, VfxSprite.GLOW, cx, py + 0.02D, cz, r * 0.95F, 0.0F, VOID, 0.5F * in * fade, ALPHA);
        for (int k = 0; k < 12; k++) {
            float ph = (a / 8.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float d = r * (float) Math.sqrt(rand(seed, k, 3));
            double x = cx + cos(ang) * d;
            double z = cz + sin(ang) * d;
            double y = gy + 4.0D * (1.0F - ph);
            streak(s, x, y + 1.2D, z, x, y, z, 0.0F, 0.08F, k % 2 == 0 ? CORE : RIM, 0.7F * in * fade * bump(ph, 0.3F));
        }
        if (a >= ZoneTimings3.PRESS_SLAM) {
            float t = clamp01((a - ZoneTimings3.PRESS_SLAM) / 10.0F);
            crater(s, cx, gy, cz, r * 0.9F, seed * 0.3F, in * fade, t, seed, 8);
            if (t < 1.0F) {
                ringH(s, cx, gy + 0.15D, cz, r * (0.5F + t), CORE, in * (1.0F - t));
                tendrils(s, cx, gy + 2.5D, cz, gy, r, a, in * (1.0F - t), seed, 3);
            }
        }
    }

    /** V. Gravity crush (ultimate zone): the reference effect itself, sphere hanging 8 blocks above the circle. */
    public static void crush(VfxSink s, double cx, double cy, double cz, float a, float r, float in, int seed) {
        double gy = cy + 0.05D;
        float grow = easeOutCubic(clamp01(a / 14.0F));
        sigil(s, cx, gy, cz, r * (0.4F + 0.6F * grow), a, in, grow, true);
        double oy = cy + 8.0D;
        float R = (1.2F + r * 0.1F) * easeOutCubic(clamp01((a - 6.0F) / 14.0F));
        darkSphere(s, cx, oy, cz, R, a, in, seed, true);
        underBeam(s, cx, gy, cz, cx, oy, cz, r * 0.5F, VOID, 0.25F * in);
        tendrils(s, cx, oy - R, cz, gy, r, a, 0.8F * in, seed, 3);
        pull(s, cx, oy, cz, r * 1.4F, a, in, seed, 14, 14.0F);
        // ink storm wings sweeping out from under the sphere
        for (int k = 0; k < 6; k++) {
            float ang = k * TAU / 6.0F + a * 0.015F;
            double wx = cx + cos(ang) * R * 2.2F;
            double wz = cz + sin(ang) * R * 2.2F;
            shade(s, VfxSprite.INK, wx, oy - R * 0.6D, wz, R * 1.8F, ang + a * 0.01F, VOID, 0.55F * in * grow);
            sprite(s, VfxSprite.INK, wx, oy - R * 0.6D, wz, R * 1.9F, ang + 0.3F, k % 2 == 0 ? COOL : TEAL, 0.12F * in * grow);
        }
    }

    /** V. impact of the crush (when the zone ends / hits). */
    public static void crushImpact(VfxSink s, double px, double py, double pz, float a, float t, float r, int seed) {
        float f = 1.0F - t;
        float e = easeOutCubic(t);
        double gy = py + 0.06D;
        skyBeam(s, px, gy, pz, 14.0F + r, (0.3F + r * 0.04F) * (1.0F - 0.6F * e), f);
        sigil(s, px, gy, pz, r * (1.5F - 0.5F * e), a * 2.0F, f, f, true);
        crater(s, px, gy, pz, r, seed, f, t, seed, 10);
        glow(s, px, gy + 1.0D + r * 0.3F, pz, r * (0.45F + 0.65F * e), RIM, f * f * 0.6F);
    }

    /** VI. Gravity meteor (Ultra): enemies held up by lightning, a dark sphere wrapped in violet fire slams down. */
    public static void meteor(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                              float in, int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float land = ZoneTimings3.METEOR_LAND;
        float fade = clamp01((life - a) / 14.0F);
        float grow = easeOutCubic(clamp01(a / 12.0F));
        if (a < land) {
            sigil(s, cx, gy, cz, r * grow, a, 0.6F * in, grow, true);
            for (int i = 0; i < 8; i++) {
                points.point(i, P);
                if (Double.isNaN(P[1])) {
                    break;
                }
                bolt(s, P[0], gy + 0.1D, P[2], P[0], P[1], P[2], seed + i + (int) (a / 2.0F) * 5, 0.05F, RIM, 0.8F * in);
                underBeam(s, P[0], gy, P[2], P[0], P[1], P[2], 0.5F, PRIMARY, 0.35F * in);
                sprite(s, VfxSprite.RING, P[0], P[1], P[2], 0.9F / 0.78F, a * 0.1F, RIM, 0.7F * in);
                ringH(s, P[0], P[1] - 0.6D + 0.3D * sin(a * 0.4F + i), P[2], 0.6F, COOL, 0.6F * in);
            }
            double my = gy + ZoneTimings3.meteorHeight(a);
            float size = 1.6F + r * 0.2F;
            float appear = clamp01(a / 10.0F);
            darkSphere(s, cx, my, cz, size * 0.75F * appear, a, in * appear, seed, true);
            float falling = clamp01((a - ZoneTimings3.METEOR_FALL_START) / (land - ZoneTimings3.METEOR_FALL_START));
            if (falling > 0.0F) {
                streak(s, cx, my + size * 5.0D * falling, cz, cx, my, cz, 0.0F, size * 1.4F, RIM, in * falling);
                streak(s, cx, my + size * 3.0D * falling, cz, cx, my, cz, 0.0F, size * 0.6F, CORE, in * falling);
                ringH(s, cx, gy + 0.2D, cz, r * (1.0F - falling * 0.6F), CORE, in * falling);
                tendrils(s, cx, my, cz, gy, r, a, in * falling, seed, 3);
            }
        } else {
            float t = clamp01((a - land) / 20.0F);
            float e = easeOutCubic(t);
            float f = 1.0F - t;
            skyBeam(s, cx, gy, cz, 16.0F + r, (0.4F + r * 0.05F) * (1.0F - 0.7F * e), in * f);
            // kept under ~1.1 r: a camera-facing glow much wider than the crater cuts through the terrain behind it
            // flash centres sit above the ground so the camera-facing quads do not slice into the floor
            double fy = gy + 1.0D + r * 0.3F;
            glow(s, cx, fy, cz, r * (0.45F + 0.65F * e), RIM, 0.6F * in * f * f);
            sprite(s, VfxSprite.FLARE, cx, fy, cz, r * 0.5F, 0.0F, CORE, 0.6F * in * f * f);
            ringH(s, cx, gy + 0.2D, cz, r * (0.2F + 1.5F * e), RIM, in * f);
            ringH(s, cx, gy + 0.6D, cz, r * (0.1F + 1.1F * e), COOL, in * f);
            sigil(s, cx, gy, cz, r, a, 0.6F * in * fade * f, 0.0F, false);
            for (int k = 0; k < 8; k++) {
                float ang = k * TAU / 8.0F + seed;
                shade(s, VfxSprite.INK, cx + cos(ang) * r * e, gy + 1.0D + e, cz + sin(ang) * r * e, 2.5F + 2.0F * e,
                        k, VOID, 0.55F * in * f);
            }
            for (int k = 0; k < 14; k++) {
                float ang = rand(seed, k, 1) * TAU;
                float sp = 0.5F + rand(seed, k, 2);
                float d = r * e * sp;
                double h = (a - land) * 0.25F * sp * (1.0F - t) * 3.0F - 0.5F * t * t * 8.0F;
                cube(s, cx + cos(ang) * d, gy + Math.max(0.2D, h), cz + sin(ang) * d, 0.25F + 0.2F * rand(seed, k, 3),
                        a * 0.2F + k, a * 0.15F + k, k % 2 == 0 ? ROCK : ROCK_LIT, in * f);
            }
            crater(s, cx, gy, cz, r * 0.9F, seed, in * fade, t, seed, 12);
        }
    }
}
