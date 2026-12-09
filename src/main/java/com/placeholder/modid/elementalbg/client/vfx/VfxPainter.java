package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.SpellShape;

import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOut;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOutCubic;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.*;

/**
 * Composes every spell visual from {@link VfxPrims}. Three stages for every spell:
 * <ol>
 *     <li><b>Charge</b> ({@link #charge}): energy gathers at the hand (projectiles, beams, zones),
 *     at the feet (mobility) or around the body (shields); ultimates gather above the head with
 *     a ground magic circle, rising rings and a light pillar.</li>
 *     <li><b>Release</b>: muzzle burst ({@link #muzzle}), dash trail ({@link #dash}), then the
 *     spell body itself (projectile, beam, zone, construct) drawn by the entity renderers.</li>
 *     <li><b>Impact</b>: {@link #impact} where the spell lands, {@link #hit} on each damaged
 *     target, {@link #release} for ultimates.</li>
 * </ol>
 * The element style adds its identity (flames, droplets, leaves, lightning, rocks, shadows...)
 * on top, and the spell shape decides the composition, so the 5 spells of an element never
 * look alike. Pure Java: draws through {@link VfxSink} only.
 */
public final class VfxPainter {
    public static final int LIFE_MUZZLE = 10;
    public static final int LIFE_IMPACT = 16;
    public static final int LIFE_IMPACT_BIG = 26;
    public static final int LIFE_HIT = 10;
    public static final int LIFE_RELEASE = 34;
    public static final int LIFE_DASH = 14;
    private static final float PI = (float) Math.PI;

    /** Deterministic meteor / strike points of a zone (supplied by the zone entity). */
    public interface PointSource {
        void point(int tick, double[] out);
    }

    private static final double[] TMP = new double[3];

    private VfxPainter() {
    }

    // ================================================================== 1. CHARGE

    /**
     * @param hx hand position, {@code lx} look direction (unit), {@code fx} feet position,
     *           {@code a} age in ticks, {@code life} charge duration in ticks
     */
    public static void charge(VfxSink s, ElementStyle st, VfxSpec sp, double hx, double hy, double hz,
                              float lx, float ly, float lz, double fx, double fy, double fz, float a, float life, int seed) {
        begin(st);
        float t = clamp01(a / Math.max(1.0F, life));
        float in = clamp01(a / 3.0F);
        if (sp.ultimate) {
            chargeUltimate(s, st, fx, fy, fz, lx, lz, a, t, in, seed);
            return;
        }
        switch (sp.archetype()) {
            case MOBILITY_DASH -> chargeFeet(s, st, hx, hy, hz, fx, fy, fz, lx, ly, lz, a, t, in, seed);
            case SHIELD_COUNTER -> chargeBody(s, st, fx, fy, fz, a, t, in, seed);
            default -> chargeHand(s, st, sp, hx, hy, hz, lx, ly, lz, fx, fy, fz, a, t, in, seed);
        }
    }

    private static void chargeHand(VfxSink s, ElementStyle st, VfxSpec sp, double hx, double hy, double hz,
                                   float lx, float ly, float lz, double fx, double fy, double fz,
                                   float a, float t, float in, int seed) {
        float grow = easeOut(t);
        float pulse = 1.0F + 0.12F * sin(a * 1.4F);
        float core = (0.10F + 0.2F * grow) * pulse;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        if (st.dark) {
            shade(s, VfxSprite.SMOKE, hx, hy, hz, core * 3.4F, a * 0.05F, st.shadow, 0.6F * in);
        }
        if (!ElementForms.object(s, st, hx, hy, hz, 0.18F + 0.32F * grow, a, in, seed)) {
            orb(s, hx, hy, hz, core, st.core, main, acc, in);
        }
        sprite(s, VfxSprite.FLARE, hx, hy, hz, core * 2.8F, a * 0.05F * st.spin, acc, 0.5F * in * grow);
        facing(s, VfxSprite.RUNE, hx + lx * 0.32D, hy + ly * 0.32D, hz + lz * 0.32D, lx, ly, lz,
                0.3F + 0.24F * grow, a * 0.07F * st.spin, main, 0.75F * in, ADD);
        converge(s, st, seed, hx, hy, hz, 9, 1.3F, a, 9.0F, 0.075F, in);
        extras(s, st, seed, hx, hy, hz, core, a, in);
        if (sp.archetype() == com.placeholder.modid.elementalbg.spell.SpellArchetype.AOE_ZONE) {
            // zones telegraph on the ground too
            rune(s, fx, fy + 0.04D, fz, 0.7F + 0.5F * grow, a * 0.05F * st.spin, main, acc, 0.6F * in);
        }
    }

    private static void chargeFeet(VfxSink s, ElementStyle st, double hx, double hy, double hz,
                                   double fx, double fy, double fz, float lx, float ly, float lz,
                                   float a, float t, float in, int seed) {
        float grow = easeOut(t);
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        rune(s, fx, fy + 0.04D, fz, 0.8F + 0.4F * grow, -a * 0.09F * st.spin, main, acc, 0.75F * in);
        ringH(s, fx, fy + 0.1D + 0.3D * sin(a * 0.4F), fz, 0.7F + 0.2F * grow, acc, 0.6F * in);
        converge(s, st, seed, fx, fy + 0.5D, fz, 8, 1.4F, a, 7.0F, 0.07F, in);
        // speed lines streaming backward along the legs
        float flx = lx;
        float flz = lz;
        float l = (float) Math.sqrt(flx * flx + flz * flz);
        if (l > 1.0E-3F) {
            flx /= l;
            flz /= l;
        }
        for (int k = 0; k < 5; k++) {
            float phase = (a / 6.0F + rand(seed, k, 3)) % 1.0F;
            double ox = fx - flz * srand(seed, k, 4) * 0.5D;
            double oz = fz + flx * srand(seed, k, 4) * 0.5D;
            double oy = fy + 0.2D + rand(seed, k, 5) * 1.2D;
            double back = 0.3D + phase * 1.6D;
            streak(s, ox - flx * back, oy, oz - flz * back, ox - flx * (back + 0.9D), oy, oz - flz * (back + 0.9D),
                    0.08F, 0.0F, main, in * (1.0F - phase));
        }
        orb(s, hx, hy, hz, 0.08F + 0.06F * grow, st.core, main, acc, 0.6F * in);
        extras(s, st, seed, fx, fy + 0.6D, fz, 0.25F, a, in * 0.6F);
    }

    private static void chargeBody(VfxSink s, ElementStyle st, double fx, double fy, double fz,
                                   float a, float t, float in, int seed) {
        float grow = easeOut(t);
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double cy = fy + 1.0D;
        float r = 1.25F - 0.3F * grow;
        float spin = a * 0.12F * st.spin;
        ringN(s, fx, cy, fz, cos(spin), 0.35F, sin(spin), r, 0.0F, main, 0.75F * in);
        ringN(s, fx, cy, fz, -sin(spin * 0.8F), 0.5F, cos(spin * 0.8F), r * 0.95F, 0.0F, acc, 0.6F * in);
        rune(s, fx, fy + 0.04D, fz, 1.0F + 0.3F * grow, spin * 0.5F, main, acc, 0.7F * in);
        converge(s, st, seed, fx, cy, fz, 10, 1.6F, a, 8.0F, 0.07F, in);
        glow(s, fx, cy, fz, 0.9F * grow, main, 0.25F * in);
        extras(s, st, seed, fx, cy, fz, 0.3F, a, in * 0.7F);
    }

    private static void chargeUltimate(VfxSink s, ElementStyle st, double fx, double fy, double fz, float lx, float lz,
                                       float a, float t, float in, int seed) {
        float grow = easeOut(t);
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double cx = fx + lx * 0.25D;
        double cy = fy + 3.6D;
        double cz = fz + lz * 0.25D;
        float pulse = 1.0F + 0.1F * sin(a * 1.1F);
        float coreSize = (0.3F + 0.9F * grow) * pulse;

        // ground: big magic circle, glow decal, rising rings
        rune(s, fx, fy + 0.05D, fz, 2.2F + 2.8F * grow, a * 0.035F * st.spin, main, acc, 0.9F * in);
        flat(s, VfxSprite.GLOW, fx, fy + 0.03D, fz, 5.0F * grow, 0.0F, main, 0.35F * in, ADD);
        for (int k = 0; k < 3; k++) {
            float phase = (a / 16.0F + k / 3.0F) % 1.0F;
            ringH(s, fx, fy + 0.1D + phase * 2.6D, fz, (2.3F + 1.0F * grow) * (1.0F - phase * 0.65F),
                    k == 1 ? acc : main, 0.65F * bump(phase, 0.2F) * in);
        }
        // light pillar feeding the core
        hotBeam(s, fx, fy, fz, cx, cy + 0.6D, cz, 0.12F + 0.22F * grow, st.core, main, 0.45F * in);
        if (st.dark) {
            for (int k = 0; k < 4; k++) {
                float ang = a * 0.09F + k * PI * 0.5F;
                shade(s, VfxSprite.SMOKE, cx + cos(ang) * coreSize * 1.6F, cy + sin(ang * 1.3F) * 0.3D,
                        cz + sin(ang) * coreSize * 1.6F, coreSize * 1.6F, ang, st.shadow, 0.55F * in);
            }
            shade(s, VfxSprite.GLOW, cx, cy, cz, coreSize * 1.4F, 0.0F, st.shadow, 0.8F * in);
        }
        if (!ElementForms.object(s, st, cx, cy, cz, coreSize * 1.5F, a, in, seed)) {
            orb(s, cx, cy, cz, coreSize, st.core, main, acc, in);
        }
        sprite(s, VfxSprite.FLARE, cx, cy, cz, coreSize * 2.4F, a * 0.03F, acc, 0.45F * in);
        sprite(s, VfxSprite.FLARE, cx, cy, cz, coreSize * 1.8F, -a * 0.05F + 0.6F, main, 0.4F * in);
        converge(s, st, seed, cx, cy, cz, 16, 3.4F, a, 12.0F, 0.12F, in);
        extras(s, st, seed, cx, cy, cz, coreSize, a, in);
        if (st.lightning) {
            int ls = seed + (int) (a / 2.0F) * 13;
            for (int k = 0; k < 3; k++) {
                float ang = rand(ls, k, 1) * VfxMath.TAU;
                float rr = 1.6F + 1.7F * grow;
                bolt(s, cx, cy, cz, fx + cos(ang) * rr, fy + 0.05D, fz + sin(ang) * rr, ls + k, 0.05F, main, 0.8F * in);
            }
        }
        if (t > 0.85F) {
            float k = (t - 0.85F) / 0.15F;
            sprite(s, VfxSprite.FLARE, cx, cy, cz, coreSize * 4.0F * k, 0.3F, VfxColor.hot(main, 0.4F), k);
        }
    }

    /** Element signature layers around a glowing point (charge stage). */
    private static void extras(VfxSink s, ElementStyle st, int seed, double x, double y, double z, float r, float a, float in) {
        int main = st.mainAt(a, 2);
        int acc = st.accentAt(a, 3);
        if (st.lightning) {
            int ls = seed + (int) (a / 2.0F) * 7;
            for (int k = 0; k < 2; k++) {
                sphere(ls, k);
                float rr = r * 3.0F + 0.25F;
                bolt(s, x, y, z, x + sphereX * rr, y + sphereY * rr, z + sphereZ * rr, ls + k, 0.025F, main, 0.85F * in);
            }
        }
        if (st.chunk != ElementStyle.Chunk.NONE) {
            for (int k = 0; k < 3; k++) {
                float ang = a * 0.11F * st.spin + k * VfxMath.TAU / 3.0F;
                float rr = r * 2.4F + 0.25F;
                chunk(s, st, x + cos(ang) * rr, y + sin(ang * 0.7F + k) * 0.15D, z + sin(ang) * rr, 0.16F,
                        ang * 2.0F, ang * 1.3F, in);
            }
        }
        if (st.rays) {
            for (int k = 0; k < 5; k++) {
                float ang = a * 0.04F * st.spin + k * VfxMath.TAU / 5.0F;
                float len = r * 4.5F + 0.3F;
                streak(s, x, y, z, x + cos(ang) * len, y + sin(ang * 1.7F) * len * 0.5D, z + sin(ang) * len,
                        0.07F, 0.0F, acc, 0.7F * in);
            }
        }
        if (st.waves) {
            for (int k = 0; k < 2; k++) {
                float phase = (a / 10.0F + k * 0.5F) % 1.0F;
                sprite(s, VfxSprite.RING, x, y, z, (r * 1.5F + phase * 0.9F) / 0.78F, 0.0F, acc, (1.0F - phase) * 0.6F * in);
            }
        }
        if (st.clock) {
            float hand = a * 0.25F;
            sprite(s, VfxSprite.RUNE, x, y, z, r * 3.2F + 0.3F, -a * 0.02F, main, 0.6F * in);
            beam(s, x, y, z, x + cos(hand) * (r * 2.6F + 0.2F), y + sin(hand) * (r * 2.6F + 0.2F), z, 0.04F, acc, in);
            beam(s, x, y, z, x + cos(hand * 0.083F) * (r * 1.8F + 0.15F), y + sin(hand * 0.083F) * (r * 1.8F + 0.15F), z,
                    0.06F, acc, in);
        }
        if (st.motif == VfxSprite.FLAME) {
            for (int k = 0; k < 3; k++) {
                float ang = k * VfxMath.TAU / 3.0F + a * 0.2F;
                float flick = 0.8F + 0.3F * sin(a * 1.9F + k * 2.0F);
                sprite(s, VfxSprite.FLAME, x + cos(ang) * r * 0.9F, y + r * 0.6F, z + sin(ang) * r * 0.9F,
                        r * 1.6F * flick + 0.05F, srand(seed, k, 9) * 0.2F, k == 0 ? acc : main, 0.75F * in);
            }
        }
        if (st.smoke && !st.dark) {
            for (int k = 0; k < 2; k++) {
                float phase = (a / 14.0F + k * 0.5F) % 1.0F;
                shade(s, VfxSprite.SMOKE, x + srand(seed, k, 3) * 0.2D, y + r + phase * 0.9D, z + srand(seed, k, 4) * 0.2D,
                        0.2F + phase * 0.35F, phase * 2.0F + k, st.shadow, 0.35F * (1.0F - phase) * in);
            }
        }
        if (st.motion == ElementStyle.Motion.ORBIT || st.motion == ElementStyle.Motion.SWIRL) {
            for (int k = 0; k < 4; k++) {
                float ang = a * 0.18F * st.spin + k * VfxMath.TAU / 4.0F;
                float rr = r * 2.2F + 0.3F;
                double ox = x + cos(ang) * rr;
                double oy = y + sin(ang * 0.5F + k) * 0.25D;
                double oz = z + sin(ang) * rr;
                sprite(s, st.motif, ox, oy, oz, 0.09F, ang, main, 0.9F * in);
                float ang2 = ang - 0.45F;
                streak(s, ox, oy, oz, x + cos(ang2) * rr, oy, z + sin(ang2) * rr, 0.06F, 0.0F, main, 0.6F * in);
            }
        }
    }

    // ================================================================== 2. RELEASE

    /** Burst at the hand when a projectile / beam / zone / shield leaves. */
    public static void muzzle(VfxSink s, ElementStyle st, VfxSpec sp, double px, double py, double pz,
                              float dx, float dy, float dz, float a, int seed) {
        begin(st);
        float t = clamp01(a / LIFE_MUZZLE);
        float e = easeOutCubic(t);
        float f = 1.0F - t;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        shade(s, VfxSprite.GLOW, px, py, pz, 0.9F * f, 0.0F, main, 0.5F * f);
        sprite(s, VfxSprite.FLARE, px, py, pz, 1.3F * bump(t, 0.12F), seed * 0.37F, VfxColor.hot(main, 0.25F), 1.0F);
        glow(s, px, py, pz, 0.5F * f * f, st.core, 0.9F);
        glow(s, px, py, pz, 1.2F * f, main, 0.35F);
        ringN(s, px + dx * 0.25D, py + dy * 0.25D, pz + dz * 0.25D, dx, dy, dz, 0.25F + 1.3F * e, a * 0.1F, main, 0.9F * f);
        double fwd = 0.5D + 0.9D * e;
        ringN(s, px + dx * fwd, py + dy * fwd, pz + dz * fwd, dx, dy, dz, 0.15F + 0.75F * e, -a * 0.1F, acc, 0.7F * f);
        basis(dx, dy, dz);
        float bu1 = ux, bu2 = uy, bu3 = uz, bv1 = vx, bv2 = vy, bv3 = vz;
        for (int k = 0; k < 7; k++) {
            float ang = k * VfxMath.TAU / 7.0F + seed;
            float spread = 0.25F + 0.2F * rand(seed, k, 1);
            float ox = dx + (bu1 * cos(ang) + bv1 * sin(ang)) * spread;
            float oy = dy + (bu2 * cos(ang) + bv2 * sin(ang)) * spread;
            float oz = dz + (bu3 * cos(ang) + bv3 * sin(ang)) * spread;
            double head = 0.3D + 2.4D * e;
            double tail = Math.max(0.2D, head - 1.1D * f);
            streak(s, px + ox * head, py + oy * head, pz + oz * head, px + ox * tail, py + oy * tail, pz + oz * tail,
                    0.09F, 0.0F, k % 2 == 0 ? main : acc, f);
        }
        debris(s, st, seed, px, py, pz, 8, a, t, 0.2F, 0.13F, 0.2F, 1.0F);
        if (st.lightning && t < 0.7F) {
            int ls = seed + (int) (a / 2.0F) * 5;
            for (int k = 0; k < 2; k++) {
                bolt(s, px, py, pz, px + dx * 2.6D + srand(ls, k, 1) * 0.8D, py + dy * 2.6D + srand(ls, k, 2) * 0.8D,
                        pz + dz * 2.6D + srand(ls, k, 3) * 0.8D, ls + k, 0.03F, main, f);
            }
        }
        if (st.dark) {
            shade(s, VfxSprite.SMOKE, px + dx * 0.5D, py + dy * 0.5D, pz + dz * 0.5D, 0.5F + 0.8F * e, seed, st.shadow, 0.5F * f);
        }
        if (sp.shape == SpellShape.WALL) {
            wallRise(s, st, px, py, pz, dx, dz, a, seed);
        }
    }

    /** WALL: light pillars rising along the line where the wall blocks appear. */
    private static void wallRise(VfxSink s, ElementStyle st, double px, double py, double pz, float dx, float dz,
                                 float a, int seed) {
        float l = (float) Math.sqrt(dx * dx + dz * dz);
        if (l < 1.0E-3F) {
            return;
        }
        float fx = dx / l;
        float fz = dz / l;
        double cx = px + fx * 2.4D;
        double cy = py - 1.3D;
        double cz = pz + fz * 2.4D;
        float t = clamp01(a / LIFE_MUZZLE);
        float f = 1.0F - t;
        float h = 3.2F * easeOutCubic(t);
        for (int k = -3; k <= 3; k++) {
            double x = cx - fz * k * 0.8D;
            double z = cz + fx * k * 0.8D;
            float hk = h * (0.8F + 0.2F * rand(seed, k + 3, 1));
            hotBeam(s, x, cy, z, x, cy + hk, z, 0.7F, st.core, st.mainAt(a, k), 0.55F * f);
            glow(s, x, cy + hk, z, 0.6F, st.accent, 0.6F * f);
            if (st.chunk != ElementStyle.Chunk.NONE) {
                for (int j = 0; j < 3; j++) {
                    chunk(s, st, x, cy + hk * (0.2F + j * 0.3F), z, 0.45F, k + j * 0.7F, j * 1.3F + k, f);
                }
            } else {
                sprite(s, st.motif2, x, cy + hk * 0.6F, z, 0.6F, k + a * 0.05F, st.accentAt(a, k), 0.7F * f);
            }
        }
        debris(s, st, seed + 3, cx, cy + 0.3D, cz, 10, a, t, 0.18F, 0.16F, 0.9F, 0.9F);
    }

    /**
     * Mobility trail: ribbon and afterimages from where the caster started ({@code sx}) to where
     * they are now ({@code cx}); both are body-center positions.
     */
    public static void dash(VfxSink s, ElementStyle st, VfxSpec sp, double sx, double sy, double sz,
                            double cx, double cy, double cz, float a, int seed) {
        dash(s, st, sp, sx, sy, sz, cx, cy, cz, a, LIFE_DASH, seed);
    }

    /** {@code life}: effect length; FLIGHT keeps its wings / trail for the whole flight. */
    public static void dash(VfxSink s, ElementStyle st, VfxSpec sp, double sx, double sy, double sz,
                            double cx, double cy, double cz, float a, float life, int seed) {
        begin(st);
        ElementForms.dash(s, st, sp, sx, sy, sz, cx, cy, cz, a, life, seed);
        if (a > LIFE_DASH) {
            return;
        }
        float t = clamp01(a / LIFE_DASH);
        float e = easeOutCubic(t);
        float f = 1.0F - t;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        boolean blink = sp.shape == SpellShape.BLINK;
        if (!blink) {
            streak(s, cx, cy, cz, sx, sy, sz, 1.2F * f, 0.2F * f, main, 0.55F * f);
            streak(s, cx, cy, cz, sx, sy, sz, 0.4F * f, 0.05F, st.core, 0.9F * f);
        } else {
            hotBeam(s, sx, sy, sz, cx, cy, cz, 0.12F * f, st.core, main, f);
        }
        for (int k = 0; k < 5; k++) {
            float u = (k + 0.5F) / 5.0F;
            double x = sx + (cx - sx) * u;
            double y = sy + (cy - sy) * u;
            double z = sz + (cz - sz) * u;
            float alpha = f * (0.3F + 0.5F * u);
            glow(s, x, y, z, 0.8F, main, alpha * 0.5F);
            sprite(s, st.motif, x, y + 0.2D, z, 0.25F, u * 5.0F + a * 0.1F, acc, alpha);
        }
        ringH(s, sx, sy - 0.95D, sz, 0.5F + 1.6F * e, main, f);
        ringH(s, sx, sy - 0.95D, sz, 0.3F + 1.0F * e, acc, 0.7F * f);
        for (int k = 0; k < 10; k++) {
            float u = rand(seed, k, 1);
            debris(s, st, seed + k * 17, sx + (cx - sx) * u, sy + (cy - sy) * u - 0.4D, sz + (cz - sz) * u, 1, a, t,
                    0.08F, 0.14F, 0.6F, 0.9F);
        }
        if (st.lightning && t < 0.6F) {
            bolt(s, sx, sy, sz, cx, cy, cz, seed + (int) (a / 2.0F), 0.035F, main, f);
        }
        if (st.dark) {
            for (int k = 0; k < 4; k++) {
                float u = (k + 0.5F) / 4.0F;
                shade(s, VfxSprite.SMOKE, sx + (cx - sx) * u, sy + (cy - sy) * u, sz + (cz - sz) * u, 0.7F + e * 0.4F,
                        k + a * 0.05F, st.shadow, 0.45F * f);
            }
        }
    }

    // ================================================================== 3. IMPACT

    /** Where a spell lands (projectile explosion, shockwave, eruption, trap trigger, slam, blink origin). */
    public static void impact(VfxSink s, ElementStyle st, VfxSpec sp, double px, double py, double pz, float a,
                              float life, int seed) {
        begin(st);
        float t = clamp01(a / life);
        float e = easeOutCubic(t);
        float f = 1.0F - t;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        float r = impactRadius(sp);
        SpellShape shape = sp.shape;

        if (shape == SpellShape.BLINK) {
            // implosion where the caster vanished
            converge(s, st, seed, px, py + 1.0D, pz, 12, 1.6F, a, LIFE_IMPACT, 0.1F, f);
            hotBeam(s, px, py, pz, px, py + 2.4D, pz, 0.35F * f, st.core, main, f);
            sprite(s, VfxSprite.FLARE, px, py + 1.0D, pz, 1.6F * bump(t, 0.1F), 0.4F, VfxColor.hot(main, 0.4F), 1.0F);
            ringH(s, px, py + 0.05D, pz, 1.4F * (1.0F - e) + 0.2F, main, f);
            return;
        }

        if (st.dark || st.smoke) {
            int puffs = st.dark ? 6 : 5;
            for (int k = 0; k < puffs; k++) {
                sphere(seed, k + 40);
                float d = r * (0.3F + 0.7F * e) * (0.5F + 0.5F * rand(seed, k, 41));
                shade(s, VfxSprite.SMOKE, px + sphereX * d, py + 0.3D + Math.abs(sphereY) * d * 0.6D + e * 0.8D,
                        pz + sphereZ * d, (0.5F + r * 0.45F) * (0.6F + 0.8F * e), k + a * 0.03F, st.shadow,
                        (st.dark ? 0.6F : 0.42F) * f);
            }
        }
        // flash (capped: the 0.9.0 areas are large, a full-size flash would white out the screen)
        float fr = Math.min(r, 3.6F);
        shade(s, VfxSprite.GLOW, px, py, pz, fr * 1.1F * (0.5F + 0.5F * e), 0.0F, main, 0.5F * f);
        sprite(s, VfxSprite.FLARE, px, py, pz, fr * 1.2F * bump(t, 0.07F) + 0.3F * f, seed * 0.3F,
                VfxColor.hot(main, 0.3F), 1.0F);
        glow(s, px, py, pz, fr * 0.5F * f * f, st.core, 0.9F);
        glow(s, px, py, pz, fr * 1.3F * f, main, 0.35F);
        // ground shock rings + scorch glow
        double gy = py + 0.06D;
        ringH(s, px, gy, pz, r * (0.25F + 0.95F * e), main, 0.95F * f);
        ringH(s, px, gy + 0.01D, pz, r * (0.15F + 0.7F * e), acc, 0.7F * f);
        flat(s, VfxSprite.GLOW, px, gy - 0.02D, pz, r * 1.3F * e, 0.0F, main, 0.4F * f, ADD);
        // spherical shell
        sprite(s, VfxSprite.RING, px, py, pz, fr * (0.3F + 0.9F * e) / 0.78F, 0.0F, main, 0.35F * f);

        debris(s, st, seed, px, py, pz, r > 2.5F ? 20 : 14, a, t, 0.14F + r * 0.04F, 0.18F + r * 0.035F, 0.5F, 1.0F);

        if (st.lightning && t < 0.6F) {
            int ls = seed + (int) (a / 2.0F) * 11;
            for (int k = 0; k < 3; k++) {
                bolt(s, px + srand(ls, k, 1) * r, py + 6.0D + rand(ls, k, 2) * 3.0D, pz + srand(ls, k, 3) * r,
                        px + srand(ls, k, 4) * r * 0.4D, py, pz + srand(ls, k, 5) * r * 0.4D, ls + k, 0.05F, main,
                        1.0F - t / 0.6F);
            }
        }
        if (st.rays) {
            for (int k = 0; k < 7; k++) {
                sphere(seed, k + 60);
                float len = r * 2.4F * e;
                streak(s, px, py, pz, px + sphereX * len, py + Math.abs(sphereY) * len, pz + sphereZ * len,
                        0.12F * f + 0.02F, 0.0F, acc, f);
            }
        }
        if (st.waves) {
            for (int k = 1; k <= 2; k++) {
                float tk = clamp01((t - k * 0.12F) / 0.8F);
                ringH(s, px, gy + 0.02D * k, pz, r * (0.2F + 1.1F * easeOutCubic(tk)), k == 1 ? acc : main, 0.8F * (1.0F - tk));
            }
        }
        if (st.clock) {
            flat(s, VfxSprite.RUNE, px, gy + 0.03D, pz, r * 1.1F, a * 0.03F, main, 0.85F * f, ADD);
        }

        ElementForms.impact(s, st, sp, px, py, pz, a, t, r, seed);
        switch (shape) {
            case SHOCKWAVE -> shockWall(s, st, px, py, pz, r * (0.2F + 0.95F * e), 1.6F * f, a, f);
            case ERUPTION -> eruption(s, st, px, py, pz, r, a, t, seed);
            case TRAP -> {
                flat(s, VfxSprite.RUNE, px, gy + 0.04D, pz, r, -a * 0.05F, main, f, ADD);
                for (int k = 0; k < 6; k++) {
                    float ang = k * VfxMath.TAU / 6.0F + seed;
                    double ex = px + cos(ang) * r;
                    double ez = pz + sin(ang) * r;
                    float reach = easeOutCubic(clamp01(t * 2.5F));
                    hotBeam(s, ex, py + 0.3D, ez, ex + (px - ex) * reach, py + 0.7D, ez + (pz - ez) * reach, 0.08F,
                            st.core, main, f);
                }
            }
            case LEAP -> {
                for (int k = 0; k < 9; k++) {
                    float ang = k * VfxMath.TAU / 9.0F + rand(seed, k, 1) * 0.5F;
                    float len = r * (0.6F + 0.5F * rand(seed, k, 2)) * e;
                    streak(s, px, gy + 0.02D, pz, px + cos(ang) * len, gy + 0.02D, pz + sin(ang) * len, 0.25F * f, 0.02F,
                            acc, f);
                }
                shockWall(s, st, px, py, pz, r * (0.2F + 0.9F * e), 1.0F * f, a, f);
            }
            default -> {
            }
        }
    }

    private static float impactRadius(VfxSpec sp) {
        return switch (sp.shape) {
            case SHOCKWAVE, ERUPTION, TRAP, LEAP, NOVA -> sp.areaRadius();
            case ORB, HOMING_SWARM, BEAST_CHARGE -> Math.max(1.8F, Math.min(sp.radius * 1.15F, 6.0F));
            case METEOR_SHOWER, METEOR_STORM, HOLY_RAIN -> 3.0F;
            default -> 1.8F;
        };
    }

    /** True when an impact deserves the long / screen-shake version. */
    public static boolean isBigImpact(VfxSpec sp) {
        return impactRadius(sp) >= 3.0F;
    }

    /** Ring of light columns (shockwave wall) of the given radius and height. */
    private static void shockWall(VfxSink s, ElementStyle st, double px, double py, double pz, float radius, float h,
                                  float a, float f) {
        if (h <= 0.05F) {
            return;
        }
        int n = 22;
        for (int k = 0; k < n; k++) {
            float ang = k * VfxMath.TAU / n;
            double x = px + cos(ang) * radius;
            double z = pz + sin(ang) * radius;
            streak(s, x, py + 0.05D, z, x, py + h, z, 0.55F, 0.1F, st.mainAt(a, k), 0.5F * f);
        }
    }

    private static void eruption(VfxSink s, ElementStyle st, double px, double py, double pz, float r, float a, float t,
                                 int seed) {
        int n = r > 4.0F ? 10 : 7;
        float h = 3.8F * bump(t, 0.22F);
        for (int k = 0; k < n; k++) {
            float ang = rand(seed, k, 1) * VfxMath.TAU;
            float d = k == 0 ? 0.0F : r * (0.25F + 0.7F * rand(seed, k, 2));
            double x = px + cos(ang) * d;
            double z = pz + sin(ang) * d;
            float hk = h * (0.7F + 0.5F * rand(seed, k, 3));
            hotBeam(s, x, py, z, x, py + hk, z, 0.22F + r * 0.03F, st.core, st.mainAt(a, k), 0.9F * (1.0F - t));
            glow(s, x, py + hk, z, 0.6F, st.accent, 0.7F * (1.0F - t));
            if (st.chunk != ElementStyle.Chunk.NONE) {
                chunk(s, st, x, py + hk * 0.6D, z, 0.45F * (1.0F - t * 0.5F), ang + a * 0.05F, k, 1.0F - t);
            }
            debris(s, st, seed + k * 7, x, py + 0.3D, z, 3, a, t, 0.18F, 0.16F, 0.95F, 0.9F);
        }
    }

    /** Flash on a damaged target (body center {@code cx}, entity height {@code h}). */
    public static void hit(VfxSink s, ElementStyle st, double cx, double cy, double cz, float h, float a, int seed) {
        begin(st);
        float t = clamp01(a / LIFE_HIT);
        float e = easeOutCubic(t);
        float f = 1.0F - t;
        float scale = Math.max(0.6F, Math.min(h / 1.8F, 2.5F));
        int main = st.mainAt(a, seed & 7);
        int acc = st.accentAt(a, 1);
        if (st.dark) {
            shade(s, VfxSprite.SMOKE, cx, cy, cz, 0.8F * scale * (0.7F + 0.5F * e), seed, st.shadow, 0.5F * f);
        }
        shade(s, VfxSprite.GLOW, cx, cy, cz, 0.7F * scale * f, 0.0F, main, 0.5F * f);
        sprite(s, VfxSprite.FLARE, cx, cy, cz, 0.9F * scale * bump(t, 0.1F), seed * 0.7F, VfxColor.hot(main, 0.3F), 1.0F);
        glow(s, cx, cy, cz, 0.4F * scale * f * f, st.core, 0.9F);
        glow(s, cx, cy, cz, 0.9F * scale * f, main, 0.35F);
        ringH(s, cx, cy - 0.2D, cz, (0.35F + 0.6F * e) * scale, main, 0.8F * f);
        debris(s, st, seed, cx, cy, cz, 7, a, t, 0.17F, 0.12F * scale, 0.3F, 1.0F);
        if (st.motif == VfxSprite.CRESCENT) {
            float ang = rand(seed, 1, 1) * VfxMath.TAU;
            facing(s, VfxSprite.CRESCENT, cx, cy, cz, cos(ang), 0.2F, sin(ang), 1.0F * scale, ang + e * 1.2F, acc,
                    f, ADD);
        }
        if (st.lightning && t < 0.7F) {
            int ls = seed + (int) (a / 2.0F) * 3;
            bolt(s, cx + srand(ls, 1, 1) * 0.3D, cy + h * 0.55D, cz, cx + srand(ls, 2, 1) * 0.3D, cy - h * 0.5D, cz,
                    ls, 0.03F, main, f);
        }
        ElementForms.hit(s, st, cx, cy, cz, h, t, a, seed);
        if (st.chunk == ElementStyle.Chunk.OCTA) {
            for (int k = 0; k < 3; k++) {
                sphere(seed, k + 20);
                chunk(s, st, cx + sphereX * 0.4D * scale, cy + sphereY * 0.5D * scale, cz + sphereZ * 0.4D * scale,
                        0.22F * scale, k * 2.1F, k * 1.3F + 0.5F, f);
            }
        }
    }

    /** Ultimate release (NOVA, scythe, beast roar, clones, zone ultimates' first and last burst). */
    public static void release(VfxSink s, ElementStyle st, VfxSpec sp, double px, double py, double pz,
                               float dirX, float dirZ, float a, int seed) {
        begin(st);
        float t = clamp01(a / LIFE_RELEASE);
        float e = easeOutCubic(t);
        float f = 1.0F - t;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        float r = Math.max(3.0F, sp.areaRadius());
        switch (sp.shape) {
            case REAPER_SCYTHE -> {
                scythe(s, st, px, py, pz, dirX, dirZ, r, a, seed);
                return;
            }
            case BEAST_CHARGE, ILLUSION_CLONES -> r = 3.0F;
            default -> {
            }
        }
        if (st.dark || st.smoke) {
            for (int k = 0; k < 8; k++) {
                sphere(seed, k + 80);
                float d = r * (0.4F + 0.8F * e) * (0.5F + 0.5F * rand(seed, k, 81));
                shade(s, VfxSprite.SMOKE, px + sphereX * d, py + 0.5D + Math.abs(sphereY) * d * 0.5D + e * 1.5D,
                        pz + sphereZ * d, (1.0F + r * 0.4F) * (0.6F + 0.8F * e), k + a * 0.02F, st.shadow,
                        (st.dark ? 0.65F : 0.45F) * f);
            }
        }
        float big = Math.min(r, 9.0F);
        ElementForms.release(s, st, sp, px, py, pz, dirX, dirZ, a, t, r, seed);
        r = Math.min(r, 11.0F); // generic flash / rings stay readable on the huge 0.9.0 ultimates
        shade(s, VfxSprite.GLOW, px, py + 1.0D, pz, big * 1.3F * (0.4F + 0.6F * e), 0.0F, main, 0.5F * f);
        sprite(s, VfxSprite.FLARE, px, py + 1.0D, pz, big * 1.1F * bump(t, 0.05F) + 0.4F * f, 0.2F, VfxColor.hot(main, 0.3F), 1.0F);
        sprite(s, VfxSprite.FLARE, px, py + 1.0D, pz, big * 0.8F * bump(t, 0.08F), 1.0F, acc, 0.7F);
        glow(s, px, py + 1.0D, pz, big * 0.45F * f * f, st.core, 0.9F);
        glow(s, px, py + 1.0D, pz, big * 1.2F * f, main, 0.3F);
        hotBeam(s, px, py, pz, px, py + 24.0D, pz, Math.min(1.4F, r * 0.18F) * (float) Math.pow(f, 0.7D), st.core, main, f);
        for (int k = 0; k < 3; k++) {
            float tk = clamp01((t - k * 0.08F) / 0.7F);
            ringH(s, px, py + 0.08D + k * 0.02D, pz, r * (0.2F + 1.3F * easeOutCubic(tk)), k == 1 ? acc : main, 0.95F * (1.0F - tk));
        }
        sprite(s, VfxSprite.RING, px, py + 1.0D, pz, r * (0.3F + 1.1F * e) / 0.78F, 0.0F, main, 0.5F * f);
        flat(s, VfxSprite.GLOW, px, py + 0.04D, pz, r * 1.5F * e, 0.0F, main, 0.2F * f, ADD);
        flat(s, VfxSprite.RUNE, px, py + 0.06D, pz, r * 0.95F, a * 0.02F, main, 0.8F * f, ADD);
        debris(s, st, seed, px, py + 0.5D, pz, 24, a, t, 0.24F + r * 0.03F, 0.28F + r * 0.03F, 0.55F, 1.0F);
        if (st.lightning) {
            int ls = seed + (int) (a / 2.0F) * 19;
            for (int k = 0; k < 5; k++) {
                bolt(s, px + srand(ls, k, 1) * r, py + 10.0D, pz + srand(ls, k, 2) * r,
                        px + srand(ls, k, 3) * r, py, pz + srand(ls, k, 4) * r, ls + k, 0.06F, main, f);
            }
        }
        if (st.rays) {
            for (int k = 0; k < 10; k++) {
                sphere(seed, k + 90);
                float len = r * 3.0F * e;
                streak(s, px, py + 1.0D, pz, px + sphereX * len, py + 1.0D + Math.abs(sphereY) * len, pz + sphereZ * len,
                        0.2F * f + 0.03F, 0.0F, acc, f);
            }
        }
        if (st.waves) {
            for (int k = 1; k <= 3; k++) {
                float tk = clamp01((t - k * 0.1F) / 0.8F);
                ringH(s, px, py + 0.12D + 0.02D * k, pz, r * (0.2F + 1.4F * easeOutCubic(tk)), acc, 0.8F * (1.0F - tk));
            }
        }
        if (st.clock) {
            clockFace(s, st, px, py + 0.08D, pz, r * 1.1F, a, 0.6F * f);
        }
        if (sp.shape == SpellShape.ILLUSION_CLONES) {
            for (int k = 0; k < 4; k++) {
                float ang = k * VfxMath.TAU / 4.0F;
                double x = px + cos(ang) * 2.5D;
                double z = pz + sin(ang) * 2.5D;
                hotBeam(s, x, py, z, x, py + 2.2D, z, 0.4F * f, st.core, main, f);
                sprite(s, VfxSprite.HEX, x, py + 1.0D, z, 0.8F + e, a * 0.05F, acc, f);
            }
        }
    }

    /** REAPER_SCYTHE: a dark crescent sweeping a wide arc in front of the caster. */
    private static void scythe(VfxSink s, ElementStyle st, double px, double py, double pz, float fx, float fz, float r,
                               float a, int seed) {
        float l = (float) Math.sqrt(fx * fx + fz * fz);
        if (l < 1.0E-3F) {
            fx = 0.0F;
            fz = 1.0F;
        } else {
            fx /= l;
            fz /= l;
        }
        // packet position is origin + flat * 2: recover the caster
        double ox = px - fx * 2.0D;
        double oz = pz - fz * 2.0D;
        double y = py + 1.1D;
        float sweepT = clamp01(a / 9.0F);
        float fade = 1.0F - clamp01((a - 9.0F) / 14.0F);
        float start = -1.4F;
        float end = 1.4F;
        float head = start + (end - start) * easeOutCubic(sweepT);
        float radius = r * 0.8F;
        int n = 14;
        double prevX = 0;
        double prevZ = 0;
        for (int i = 0; i <= n; i++) {
            float ang = start + (head - start) * i / n;
            float c = cos(ang);
            float sn = sin(ang);
            double x = ox + (fx * c - fz * sn) * radius;
            double z = oz + (fz * c + fx * sn) * radius;
            if (i > 0) {
                float w = 0.4F + 1.4F * i / n;
                float alpha = fade * (0.3F + 0.7F * i / n);
                shade(s, VfxSprite.SMOKE, x, y, z, w * 0.9F, ang * 3.0F, st.shadow, alpha * 0.5F);
                beam(s, prevX, y, prevZ, x, y, z, w * 1.3F, st.main, alpha * 0.6F);
                beam(s, prevX, y, prevZ, x, y, z, w * 0.35F, st.core, alpha);
            }
            prevX = x;
            prevZ = z;
        }
        float hc = cos(head);
        float hs = sin(head);
        double hx = ox + (fx * hc - fz * hs) * radius;
        double hz = oz + (fz * hc + fx * hs) * radius;
        facing(s, VfxSprite.CRESCENT, hx, y, hz, 0.0F, 1.0F, 0.0F, 2.2F, head + PI * 0.5F + (float) Math.atan2(fz, fx),
                st.core, fade, ADD);
        sprite(s, VfxSprite.FLARE, hx, y, hz, 2.0F * fade, a * 0.2F, st.main, fade);
        debris(s, st, seed, ox, y, oz, 14, a, clamp01(a / 24.0F), 0.3F, 0.3F, 0.3F, fade);
    }

    private static void clockFace(VfxSink s, ElementStyle st, double x, double y, double z, float r, float a, float alpha) {
        flat(s, VfxSprite.RUNE, x, y, z, r, a * 0.01F, st.main, alpha, ADD);
        ringH(s, x, y + 0.01D, z, r * 1.02F, st.accent, alpha);
        for (int k = 0; k < 12; k++) {
            float ang = k * VfxMath.TAU / 12.0F;
            double tx = x + cos(ang) * r * 0.86F;
            double tz = z + sin(ang) * r * 0.86F;
            glow(s, tx, y + 0.05D, tz, k % 3 == 0 ? 0.45F : 0.25F, st.accent, alpha);
        }
        float minute = a * 0.12F;
        float hour = a * 0.01F;
        beam(s, x, y + 0.08D, z, x + cos(minute) * r * 0.8F, y + 0.08D, z + sin(minute) * r * 0.8F, 0.16F, st.core, alpha);
        beam(s, x, y + 0.08D, z, x + cos(hour) * r * 0.5F, y + 0.08D, z + sin(hour) * r * 0.5F, 0.24F, st.core, alpha);
        glow(s, x, y + 0.1D, z, 0.6F, st.core, alpha);
    }

    // ================================================================== spell bodies

    /**
     * Projectile body + trail. {@code trail} holds the last positions (x, y, z triples, newest
     * first). {@code dx} is the unit flight direction.
     */
    public static void projectile(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z,
                                  float dx, float dy, float dz, double[] trail, int trailN, float a, int visualCount,
                                  int seed) {
        begin(st);
        float in = clamp01(a / 2.0F);
        if (ElementForms.projectile(s, st, sp, x, y, z, dx, dy, dz, trail, trailN, a, in, visualCount, seed)) {
            return;
        }
        switch (sp.shape) {
            case PIERCING_BOLT -> boltProjectile(s, st, x, y, z, dx, dy, dz, trail, trailN, a, in, seed);
            case BARRAGE, HOMING_SWARM -> swarm(s, st, sp, x, y, z, dx, dy, dz, a, in, visualCount, seed);
            case BEAST_CHARGE -> beast(s, st, x, y, z, dx, dy, dz, trail, trailN, a, in, seed);
            default -> orbProjectile(s, st, x, y, z, dx, dy, dz, trail, trailN, a, in, seed);
        }
    }

    private static void trailRibbon(VfxSink s, double x, double y, double z, double[] trail, int n, float width,
                                    int rgb, int core, float a) {
        double px0 = x;
        double py0 = y;
        double pz0 = z;
        for (int i = 0; i < n; i++) {
            double tx = trail[i * 3];
            double ty = trail[i * 3 + 1];
            double tz = trail[i * 3 + 2];
            float w0 = width * (1.0F - (float) i / n);
            float w1 = width * (1.0F - (float) (i + 1) / n);
            float al = a * (1.0F - (float) i / n);
            s.beam(VfxSprite.BEAM, px0, py0, pz0, tx, ty, tz, w0 * 0.8F, w1 * 0.8F, VfxColor.argb(al * 0.45F, rgb),
                    VfxColor.argb(al * 0.3F, rgb), ALPHA);
            s.beam(VfxSprite.BEAM, px0, py0, pz0, tx, ty, tz, w0, w1, VfxColor.argb(al * 0.6F, rgb),
                    VfxColor.argb(al * 0.4F, rgb), ADD);
            s.beam(VfxSprite.BEAM, px0, py0, pz0, tx, ty, tz, w0 * 0.35F, w1 * 0.35F, VfxColor.argb(al, core),
                    VfxColor.argb(al * 0.7F, core), ADD);
            px0 = tx;
            py0 = ty;
            pz0 = tz;
        }
    }

    private static void orbProjectile(VfxSink s, ElementStyle st, double x, double y, double z, float dx, float dy,
                                      float dz, double[] trail, int n, float a, float in, int seed) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        trailRibbon(s, x, y, z, trail, n, 0.8F, main, st.core, in);
        if (st.dark) {
            for (int i = 0; i < n; i += 2) {
                shade(s, VfxSprite.SMOKE, trail[i * 3], trail[i * 3 + 1], trail[i * 3 + 2], 0.45F + i * 0.06F,
                        i + a * 0.1F, st.shadow, 0.5F * (1.0F - (float) i / n));
            }
            shade(s, VfxSprite.GLOW, x, y, z, 0.8F, 0.0F, st.shadow, 0.6F);
        }
        if (st.chunk != ElementStyle.Chunk.NONE) {
            chunk(s, st, x, y, z, 0.75F, a * 0.35F, a * 0.27F, in);
            glow(s, x, y, z, 1.2F, main, 0.45F * in);
        } else {
            orb(s, x, y, z, 0.6F, st.core, main, acc, in);
        }
        // body cluster: the element's motif packed around the core so a fireball reads as flames,
        // a water ball as droplets, a leaf ball as leaves
        int body = st.motif == VfxSprite.SMOKE ? st.motif2 : st.motif;
        for (int k = 0; k < 6; k++) {
            sphere(seed + 31, k);
            float wob = 0.85F + 0.15F * sin(a * 0.6F + k * 1.7F);
            float r = 0.22F * wob;
            sprite(s, body, x + sphereX * r, y + sphereY * r + (body == VfxSprite.FLAME ? 0.08D : 0.0D),
                    z + sphereZ * r, 0.42F * wob, body == VfxSprite.FLAME ? 0.0F : a * 0.08F * st.spin + k,
                    k % 2 == 0 ? main : acc, 0.75F * in);
        }
        sprite(s, VfxSprite.FLARE, x, y, z, st.rays ? 1.3F : 0.8F, a * 0.12F * st.spin, acc, 0.6F * in);
        // orbiting motif
        basis(dx, dy, dz);
        float bu1 = ux, bu2 = uy, bu3 = uz, bv1 = vx, bv2 = vy, bv3 = vz;
        for (int k = 0; k < 3; k++) {
            float ang = a * 0.35F * st.spin + k * VfxMath.TAU / 3.0F;
            float c = cos(ang) * 0.42F;
            float sn = sin(ang) * 0.42F;
            sprite(s, st.motif == VfxSprite.SMOKE ? VfxSprite.GLOW : st.motif, x + bu1 * c + bv1 * sn,
                    y + bu2 * c + bv2 * sn, z + bu3 * c + bv3 * sn, 0.14F, ang, acc, 0.9F * in);
        }
        if (st.motif == VfxSprite.FLAME) {
            for (int i = 0; i < n; i += 2) {
                float k = 1.0F - (float) i / n;
                sprite(s, VfxSprite.FLAME, trail[i * 3], trail[i * 3 + 1] + 0.1D, trail[i * 3 + 2], 0.35F * k + 0.08F,
                        srand(seed, i, 2) * 0.3F, i % 4 == 0 ? acc : main, 0.8F * k * in);
            }
        }
        if (st.lightning) {
            int ls = seed + (int) (a / 2.0F) * 5;
            for (int k = 0; k < 2; k++) {
                sphere(ls, k);
                bolt(s, x, y, z, x + sphereX * 0.9D, y + sphereY * 0.9D, z + sphereZ * 0.9D, ls + k, 0.025F, main, in);
            }
        }
        if (st.waves) {
            float phase = (a / 6.0F) % 1.0F;
            ringN(s, x - dx * phase * 1.5D, y - dy * phase * 1.5D, z - dz * phase * 1.5D, dx, dy, dz,
                    0.3F + phase * 0.6F, 0.0F, acc, (1.0F - phase) * in);
        }
    }

    private static void boltProjectile(VfxSink s, ElementStyle st, double x, double y, double z, float dx, float dy, float dz,
                             double[] trail, int n, float a, float in, int seed) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        trailRibbon(s, x, y, z, trail, n, 0.25F, main, st.core, in * 0.8F);
        double tx = x - dx * 1.9D;
        double ty = y - dy * 1.9D;
        double tz = z - dz * 1.9D;
        if (st.lightning) {
            bolt(s, tx, ty, tz, x + dx * 0.3D, y + dy * 0.3D, z + dz * 0.3D, seed + (int) (a / 2.0F), 0.05F, main, in);
        } else {
            beam(s, tx, ty, tz, x + dx * 0.3D, y + dy * 0.3D, z + dz * 0.3D, 0.55F, main, 0.8F * in);
            beam(s, tx, ty, tz, x + dx * 0.3D, y + dy * 0.3D, z + dz * 0.3D, 0.16F, st.core, in);
        }
        if (st.chunk == ElementStyle.Chunk.OCTA) {
            chunk(s, st, x, y, z, 0.35F, a * 0.5F, 0.0F, in);
        }
        sprite(s, VfxSprite.FLARE, x + dx * 0.3D, y + dy * 0.3D, z + dz * 0.3D, 0.7F, a * 0.2F, acc, in);
        basis(dx, dy, dz);
        float bu1 = ux, bu2 = uy, bu3 = uz, bv1 = vx, bv2 = vy, bv3 = vz;
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < 6; i++) {
                float f = i / 6.0F;
                float ang = a * 0.8F + f * 6.0F + strand * PI;
                float rr = 0.22F * (1.0F - f * 0.5F);
                float c = cos(ang) * rr;
                float sn = sin(ang) * rr;
                glow(s, x - dx * f * 1.9D + bu1 * c + bv1 * sn, y - dy * f * 1.9D + bu2 * c + bv2 * sn,
                        z - dz * f * 1.9D + bu3 * c + bv3 * sn, 0.09F, acc, (1.0F - f) * in);
            }
        }
    }

    private static void swarm(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                              float dz, float a, float in, int visualCount, int seed) {
        int n = Math.max(1, Math.min(visualCount, 9));
        boolean homing = sp.shape == SpellShape.HOMING_SWARM;
        float spread = Math.max(0.45F, Math.min(sp.radius, 2.0F));
        basis(dx, dy, dz);
        float bu1 = ux, bu2 = uy, bu3 = uz, bv1 = vx, bv2 = vy, bv3 = vz;
        for (int k = 0; k < n; k++) {
            float ang = k * VfxMath.TAU / n + (homing ? a * 0.25F : rand(seed, k, 1));
            float rr = spread * (0.45F + 0.55F * rand(seed, k, 2)) * (homing ? 1.0F + 0.2F * sin(a * 0.4F + k) : 1.0F);
            float back = (rand(seed, k, 3) - 0.5F) * 1.6F;
            float c = cos(ang) * rr;
            float sn = sin(ang) * rr;
            double bx = x + bu1 * c + bv1 * sn - dx * back;
            double by = y + bu2 * c + bv2 * sn - dy * back;
            double bz = z + bu3 * c + bv3 * sn - dz * back;
            int main = st.mainAt(a, k);
            float len = homing ? 0.9F : 1.3F;
            streak(s, bx, by, bz, bx - dx * len, by - dy * len, bz - dz * len, 0.3F, 0.0F, main, 0.8F * in);
            streak(s, bx, by, bz, bx - dx * len * 0.7F, by - dy * len * 0.7F, bz - dz * len * 0.7F, 0.1F, 0.0F, st.core, in);
            if (st.motif == VfxSprite.GLOW || st.motif == VfxSprite.SMOKE) {
                orb(s, bx, by, bz, 0.12F, st.core, main, st.accentAt(a, k), in);
            } else {
                sprite(s, st.motif, bx, by, bz, 0.24F, a * 0.3F * st.spin + k, main, in);
                glow(s, bx, by, bz, 0.28F, main, 0.5F * in);
                glow(s, bx, by, bz, 0.1F, st.core, in);
            }
            if (st.chunk == ElementStyle.Chunk.OCTA && k % 2 == 0) {
                chunk(s, st, bx, by, bz, 0.2F, a * 0.4F + k, k, in);
            }
            if (st.dark && k % 3 == 0) {
                shade(s, VfxSprite.SMOKE, bx - dx * 0.5D, by - dy * 0.5D, bz - dz * 0.5D, 0.4F, k + a * 0.1F, st.shadow, 0.4F * in);
            }
        }
        if (st.lightning) {
            int ls = seed + (int) (a / 2.0F) * 3;
            bolt(s, x + bu1 * spread, y + bu2 * spread, z + bu3 * spread, x - bu1 * spread, y - bu2 * spread,
                    z - bu3 * spread, ls, 0.025F, st.main, 0.7F * in);
        }
    }

    /** Set by the client when the GeckoLib beast renderer is active: the painter then skips head and wings. */
    public static boolean beastModel;

    /** BEAST_CHARGE: a huge winged creature (dragon / phoenix) built from sprites along the trail. */
    private static void beast(VfxSink s, ElementStyle st, double x, double y, double z, float dx, float dy, float dz,
                              double[] trail, int n, float a, float in, int seed) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        boolean feathered = st.motif == VfxSprite.FEATHER || st.motif2 == VfxSprite.FEATHER;
        // tail: wide ribbon + body segments
        trailRibbon(s, x, y, z, trail, n, 2.4F, main, st.core, in);
        for (int i = 0; i < n; i++) {
            float k = 1.0F - (float) i / n;
            double tx = trail[i * 3];
            double ty = trail[i * 3 + 1];
            double tz = trail[i * 3 + 2];
            glow(s, tx, ty, tz, 1.6F * k + 0.2F, i % 2 == 0 ? main : acc, 0.55F * k * in);
            sprite(s, feathered ? VfxSprite.FEATHER : VfxSprite.FLAME, tx, ty + 0.3D * k, tz, 1.1F * k + 0.2F,
                    srand(seed, i, 1) * 0.6F + a * 0.05F, acc, 0.8F * k * in);
            if (st.smoke && i % 2 == 1) {
                shade(s, VfxSprite.SMOKE, tx, ty + 0.5D, tz, 1.2F * k + 0.3F, i + a * 0.05F, st.shadow, 0.35F * k * in);
            }
        }
        if (beastModel) {
            // the GeckoLib body is drawn by BeastRenderer: only add an aura around it
            glow(s, x, y, z, 3.6F, main, 0.35F * in);
            sprite(s, VfxSprite.FLARE, x + dx * 2.0D, y + dy * 2.0D, z + dz * 2.0D, 2.2F, a * 0.05F, acc, 0.45F * in);
            return;
        }
        // head
        orb(s, x, y, z, 0.9F, st.core, main, acc, in);
        sprite(s, VfxSprite.FLARE, x, y, z, 3.2F, a * 0.05F, acc, 0.7F * in);
        basis(dx, dy, dz);
        float bu1 = ux, bu2 = uy, bu3 = uz, bv1 = vx, bv2 = vy, bv3 = vz;
        // make v point "up" relative to flight
        if (bv2 < 0.0F) {
            bv1 = -bv1;
            bv2 = -bv2;
            bv3 = -bv3;
        }
        for (int side = -1; side <= 1; side += 2) {
            double ex = x + dx * 0.6D + bu1 * side * 0.45D + bv1 * 0.35D;
            double ey = y + dy * 0.6D + bu2 * side * 0.45D + bv2 * 0.35D;
            double ez = z + dz * 0.6D + bu3 * side * 0.45D + bv3 * 0.35D;
            sprite(s, VfxSprite.STAR, ex, ey, ez, 0.25F, a * 0.1F, 0xFFFFFF, in);
            glow(s, ex, ey, ez, 0.4F, VfxColor.hot(acc, 0.5F), in);
        }
        // wings: flapping fans of feathers / flames on both sides
        float flap = sin(a * 0.45F) * 0.7F;
        for (int side = -1; side <= 1; side += 2) {
            for (int j = 0; j < 7; j++) {
                float f = (j + 1) / 7.0F;
                float span = 0.8F + f * 3.6F;
                float lift = flap * f * 2.2F + f * 0.4F;
                double wx = x - dx * (1.2D + f * 0.8D) + bu1 * side * span + bv1 * lift;
                double wy = y - dy * (1.2D + f * 0.8D) + bu2 * side * span + bv2 * lift;
                double wz = z - dz * (1.2D + f * 0.8D) + bu3 * side * span + bv3 * lift;
                int sprite = feathered ? VfxSprite.FEATHER : (j % 2 == 0 ? VfxSprite.CRESCENT : VfxSprite.FLAME);
                sprite(s, sprite, wx, wy, wz, 0.9F + 0.4F * (1.0F - f), side * (0.6F + f) + flap * 0.3F,
                        j % 2 == 0 ? main : acc, 0.9F * in);
                glow(s, wx, wy, wz, 1.0F, main, 0.3F * in);
            }
        }
    }

    /** Channeled beam from {@code sx} along unit {@code dx} with the given length. */
    public static void beamBody(VfxSink s, ElementStyle st, VfxSpec sp, double sx, double sy, double sz,
                                float dx, float dy, float dz, float len, float a, float life, int seed) {
        begin(st);
        float in = clamp01(a / 3.0F) * clamp01((life - a) / 4.0F);
        if (in <= 0.01F || len <= 0.05F) {
            return;
        }
        boolean wide = sp.shape == SpellShape.WIDE_BEAM;
        float w = (wide ? Math.max(1.2F, Math.min(sp.radius * 1.1F, 4.0F)) : 0.55F) * (1.0F + 0.08F * sin(a * 2.1F));
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        if (ElementForms.beamForm(s, st, sp, sx, sy, sz, dx, dy, dz, len, w, a, in, seed)) {
            return;
        }
        double ex = sx + dx * len;
        double ey = sy + dy * len;
        double ez = sz + dz * len;
        if (st.dark) {
            s.beam(VfxSprite.BEAM, sx, sy, sz, ex, ey, ez, w * 1.8F, w * 1.8F, VfxColor.argb(0.55F * in, st.shadow),
                    VfxColor.argb(0.55F * in, st.shadow), ALPHA);
        }
        underBeam(s, sx, sy, sz, ex, ey, ez, w * 1.3F, main, 0.5F * in);
        beam(s, sx, sy, sz, ex, ey, ez, w * 2.4F, acc, 0.16F * in);
        beam(s, sx, sy, sz, ex, ey, ez, w * 1.4F, main, 0.55F * in);
        if (st.lightning) {
            int ls = seed + (int) (a / 2.0F) * 7;
            bolt(s, sx, sy, sz, ex, ey, ez, ls, w * 0.12F, main, in);
            bolt(s, sx, sy, sz, ex, ey, ez, ls + 1, w * 0.08F, acc, 0.7F * in);
        } else {
            beam(s, sx, sy, sz, ex, ey, ez, w * 0.35F, st.core, 0.85F * in);
        }
        // helix
        basis(dx, dy, dz);
        float bu1 = ux, bu2 = uy, bu3 = uz, bv1 = vx, bv2 = vy, bv3 = vz;
        int seg = Math.max(6, Math.min(24, (int) (len * 1.2F)));
        for (int strand = 0; strand < 2; strand++) {
            double lx = 0;
            double ly = 0;
            double lz = 0;
            for (int i = 0; i <= seg; i++) {
                float f = (float) i / seg;
                float ang = a * 0.45F * st.spin + f * len * 0.9F + strand * PI;
                float rr = w * 0.85F;
                float c = cos(ang) * rr;
                float sn = sin(ang) * rr;
                double hx = sx + dx * f * len + bu1 * c + bv1 * sn;
                double hy = sy + dy * f * len + bu2 * c + bv2 * sn;
                double hz = sz + dz * f * len + bu3 * c + bv3 * sn;
                if (i > 0) {
                    beam(s, lx, ly, lz, hx, hy, hz, w * 0.2F, strand == 0 ? acc : main, 0.7F * in);
                }
                lx = hx;
                ly = hy;
                lz = hz;
            }
        }
        // rings travelling outward
        int rings = st.waves ? 5 : 3;
        for (int k = 0; k < rings; k++) {
            float phase = (a / 8.0F + (float) k / rings) % 1.0F;
            double d = phase * len;
            float near = clamp01(phase * 5.0F); // fade in away from the caster's face
            ringN(s, sx + dx * d, sy + dy * d, sz + dz * d, dx, dy, dz, Math.min(1.3F, w) * (0.6F + 0.5F * phase),
                    a * 0.1F, acc, 0.6F * in * near * (1.0F - phase * 0.5F));
        }
        // muzzle + impact ends
        sprite(s, VfxSprite.FLARE, sx, sy, sz, Math.min(1.4F, w * 1.8F), a * 0.1F, VfxColor.hot(main, 0.25F), in);
        glow(s, sx, sy, sz, Math.min(0.6F, w * 0.8F), st.core, 0.8F * in);
        sprite(s, VfxSprite.FLARE, ex, ey, ez, w * 2.6F, -a * 0.13F, main, in);
        glow(s, ex, ey, ez, w * 1.1F, st.core, 0.7F * in);
        ringN(s, ex, ey, ez, dx, dy, dz, w * (1.4F + 0.3F * sin(a * 0.9F)), a * 0.2F, main, 0.8F * in);
        debris(s, st, seed + (int) (a / 8.0F) * 131, ex, ey, ez, 8, a % 8.0F, (a % 8.0F) / 8.0F, 0.2F, 0.15F, 0.3F,
                in);
        if (st.smoke && !st.dark) {
            shade(s, VfxSprite.SMOKE, ex, ey + 0.4D, ez, w * 2.0F, a * 0.05F, st.shadow, 0.35F * in);
        }
    }

    /** Area effects: ERUPTION, METEOR_SHOWER, TRAP, HEAL_FIELD, TEMPEST, VORTEX, TIME_STOP, BLACK_HOLE, GRAVITY_CRUSH, HOLY_RAIN. */
    public static void zone(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float a, float life,
                            float radius, int seed, PointSource points) {
        zone(s, st, sp, cx, cy, cz, a, life, radius, seed, points, 0.0F, 1.0F);
    }

    /** {@code dirX / dirZ}: travel direction of moving zones (tornado, tidal wave). */
    public static void zone(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float a, float life,
                            float radius, int seed, PointSource points, float dirX, float dirZ) {
        begin(st);
        float in = clamp01(a / 5.0F) * clamp01((life - a) / 6.0F);
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        float r = Math.max(1.0F, radius);
        double gy = cy + 0.05D;
        if (ElementForms.zone(s, st, sp, cx, cy, cz, a, life, r, in, seed, points, dirX, dirZ)) {
            return;
        }
        switch (sp.shape) {
            case ERUPTION -> {
                float t = clamp01(a / 10.0F);
                rune(s, cx, gy, cz, r * (0.3F + 0.7F * t), a * 0.15F * st.spin, main, acc, in);
                ringH(s, cx, gy + 0.02D, cz, r, acc, 0.8F * in * (0.6F + 0.4F * sin(a * 1.5F)));
                converge(s, st, seed, cx, cy + 0.3D, cz, 10, r, a, 10.0F, 0.12F, in);
                glow(s, cx, cy + 0.2D, cz, r * t, main, 0.3F * in);
            }
            case TRAP -> {
                float pulse = 0.6F + 0.25F * sin(a * 0.3F);
                rune(s, cx, gy, cz, r * 0.8F, a * 0.02F * st.spin, main, acc, pulse * in);
                ringH(s, cx, gy + 0.04D, cz, r * 0.95F, main, 0.7F * pulse * in);
                glow(s, cx, gy + 0.3D, cz, r * 0.8F, main, 0.18F * pulse * in);
                for (int k = 0; k < 6; k++) {
                    float ang = a * 0.05F * st.spin + k * VfxMath.TAU / 6.0F;
                    double x = cx + cos(ang) * r * 0.8F;
                    double z = cz + sin(ang) * r * 0.8F;
                    glow(s, x, gy + 0.25D, z, 0.4F, acc, pulse * in);
                    // short warning spikes / pillars on the rim
                    hotBeam(s, x, gy, z, x, gy + 0.7D + 0.25D * sin(a * 0.4F + k), z, 0.14F, st.core, main, 0.5F * pulse * in);
                }
                for (int k = 0; k < 8; k++) {
                    float phase = (a / 24.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * VfxMath.TAU;
                    float d = r * 0.8F * (float) Math.sqrt(rand(seed, k, 3));
                    sprite(s, st.motif, cx + cos(ang) * d, gy + 0.1D + phase * 1.2D, cz + sin(ang) * d, 0.16F,
                            phase * 2.0F, acc, VfxMath.bump(phase, 0.3F) * in);
                }
            }
            case HEAL_FIELD -> {
                rune(s, cx, gy, cz, r, a * 0.02F * st.spin, main, acc, 0.75F * in);
                sprite(s, VfxSprite.RING, cx, cy + 0.6D, cz, r * 1.05F / 0.78F, 0.0F, main, 0.11F * in);
                glow(s, cx, cy + 0.8D, cz, r * 1.1F, main, 0.12F * in);
                for (int k = 0; k < 14; k++) {
                    float phase = (a / 30.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * VfxMath.TAU;
                    float d = r * (float) Math.sqrt(rand(seed, k, 3));
                    double x = cx + cos(ang) * d;
                    double z = cz + sin(ang) * d;
                    sprite(s, k % 2 == 0 ? VfxSprite.STAR : st.motif, x, cy + 0.2D + phase * 2.4D, z, 0.14F, phase * 3.0F,
                            k % 2 == 0 ? 0xC8FFC8 : main, VfxMath.bump(phase, 0.3F) * in);
                }
                float pulseT = (a % 20.0F) / 20.0F;
                ringH(s, cx, gy + 0.03D, cz, r * easeOutCubic(pulseT), acc, (1.0F - pulseT) * 0.8F * in);
            }
            case TEMPEST -> tempest(s, st, cx, cy, cz, r, a, in, seed);
            case VORTEX -> vortex(s, st, cx, cy, cz, r, a, in, seed);
            case TIME_STOP -> {
                clockFace(s, st, cx, gy, cz, r, a, 0.85F * in);
                sprite(s, VfxSprite.RING, cx, cy + 1.0D, cz, r / 0.78F, 0.0F, main, 0.16F * in);
                glow(s, cx, cy + 1.0D, cz, r * 1.2F, acc, 0.1F * in);
                for (int k = 0; k < 3; k++) {
                    double hy = cy + 1.6D + k * 1.1D;
                    flat(s, VfxSprite.RUNE, cx, hy, cz, r * (0.35F - k * 0.08F), (k % 2 == 0 ? 1 : -1) * a * 0.03F,
                            acc, 0.45F * in, ADD);
                }
                for (int k = 0; k < 16; k++) {
                    float ang = rand(seed, k, 1) * VfxMath.TAU;
                    float d = r * rand(seed, k, 2);
                    sprite(s, VfxSprite.STAR, cx + cos(ang) * d, cy + 0.5D + rand(seed, k, 3) * 3.0D, cz + sin(ang) * d,
                            0.12F, 0.0F, st.core, (0.5F + 0.5F * sin(a * 0.2F + k)) * in);
                }
            }
            case BLACK_HOLE -> blackHole(s, st, cx, cy, cz, r, a, in, seed);
            case GRAVITY_CRUSH -> {
                rune(s, cx, gy, cz, r, -a * 0.03F, main, acc, 0.8F * in);
                shade(s, VfxSprite.GLOW, cx, cy + 0.2D, cz, r * 1.1F, 0.0F, st.shadow, 0.45F * in);
                for (int k = 0; k < 4; k++) {
                    float phase = (a / 12.0F + k * 0.25F) % 1.0F;
                    double hy = cy + 5.0D * (1.0F - easeOutCubic(phase));
                    ringH(s, cx, hy, cz, r * (1.1F - phase * 0.3F), k % 2 == 0 ? main : acc, VfxMath.bump(phase, 0.2F) * in);
                }
                for (int k = 0; k < 10; k++) {
                    float phase = (a / 8.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * VfxMath.TAU;
                    float d = r * (float) Math.sqrt(rand(seed, k, 3));
                    double x = cx + cos(ang) * d;
                    double z = cz + sin(ang) * d;
                    double hy = cy + 4.0D * (1.0F - phase);
                    streak(s, x, hy, z, x, hy + 1.4D, z, 0.12F, 0.0F, acc, in * (1.0F - phase));
                }
            }
            case METEOR_SHOWER, METEOR_STORM, HOLY_RAIN -> rain(s, st, sp, cx, cy, cz, r, a, in, seed, points);
            default -> rune(s, cx, gy, cz, r, a * 0.03F, main, acc, 0.6F * in);
        }
    }

    private static void tempest(VfxSink s, ElementStyle st, double cx, double cy, double cz, float r, float a, float in,
                                int seed) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double top = cy + 6.5D;
        // storm cloud disc
        for (int k = 0; k < 10; k++) {
            float ang = k * VfxMath.TAU / 10.0F + a * 0.02F;
            float d = r * (0.3F + 0.7F * rand(seed, k, 1));
            double x = cx + cos(ang) * d;
            double z = cz + sin(ang) * d;
            shade(s, VfxSprite.SMOKE, x, top + srand(seed, k, 2) * 0.4D, z, 1.6F + r * 0.15F, ang, st.dark ? st.shadow : VfxColor.lerpRgb(0x30303A, main, 0.3F),
                    0.55F * in);
            glow(s, x, top - 0.3D, z, 1.2F, main, 0.25F * in * (0.6F + 0.4F * sin(a * 0.5F + k)));
        }
        rune(s, cx, cy + 0.05D, cz, r, a * 0.04F * st.spin, main, acc, 0.6F * in);
        // swirling wind bands
        for (int band = 0; band < 3; band++) {
            double by = cy + 0.6D + band * 1.5D;
            float rr = r * (0.7F + band * 0.12F);
            float off = a * 0.2F * st.spin * (band % 2 == 0 ? 1 : -1);
            for (int k = 0; k < 4; k++) {
                float a0 = off + k * VfxMath.TAU / 4.0F;
                float a1 = a0 + 0.9F;
                streak(s, cx + cos(a1) * rr, by, cz + sin(a1) * rr, cx + cos(a0) * rr, by, cz + sin(a0) * rr,
                        0.25F, 0.0F, acc, 0.6F * in);
            }
        }
        // strikes every 10 ticks at hashed points (visual only, damage is server side)
        int strike = (int) (a / 10.0F);
        float st01 = (a % 10.0F) / 10.0F;
        for (int k = 0; k < 3; k++) {
            float ang = rand(seed + strike, k, 1) * VfxMath.TAU;
            float d = r * (float) Math.sqrt(rand(seed + strike, k, 2));
            double x = cx + cos(ang) * d;
            double z = cz + sin(ang) * d;
            float fa = (1.0F - st01) * in;
            if (st.lightning) {
                bolt(s, x, top, z, x, cy, z, seed + strike * 7 + k, 0.08F, main, fa);
            } else {
                hotBeam(s, x, top, z, x, cy, z, 0.3F * (1.0F - st01), st.core, main, fa);
                debris(s, st, seed + strike * 13 + k, x, cy + 0.2D, z, 4, a % 10.0F, st01, 0.16F, 0.2F, 0.8F, in);
            }
            glow(s, x, cy + 0.3D, z, 1.4F * (1.0F - st01), st.core, fa);
            ringH(s, x, cy + 0.06D, z, 0.4F + 1.6F * easeOutCubic(st01), main, fa);
        }
    }

    private static void vortex(VfxSink s, ElementStyle st, double cx, double cy, double cz, float r, float a, float in,
                               int seed) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        float height = 5.0F + r * 0.3F;
        rune(s, cx, cy + 0.05D, cz, r * 1.1F, -a * 0.06F * st.spin, main, acc, 0.6F * in);
        int arms = 4;
        int seg = 12;
        for (int arm = 0; arm < arms; arm++) {
            double lx = 0;
            double ly = 0;
            double lz = 0;
            for (int i = 0; i <= seg; i++) {
                float f = (float) i / seg;
                float ang = a * 0.22F * st.spin + arm * VfxMath.TAU / arms + f * 4.0F;
                float rr = r * (0.25F + 0.95F * f);
                double x = cx + cos(ang) * rr;
                double y = cy + 0.2D + f * height;
                double z = cz + sin(ang) * rr;
                if (i > 0) {
                    beam(s, lx, ly, lz, x, y, z, 0.35F + f * 0.4F, arm % 2 == 0 ? main : acc, 0.55F * in * (1.0F - f * 0.4F));
                }
                lx = x;
                ly = y;
                lz = z;
            }
        }
        for (int k = 0; k < 14; k++) {
            float f = rand(seed, k, 1);
            float ang = a * 0.3F * st.spin * (1.2F - f) + rand(seed, k, 2) * VfxMath.TAU;
            float rr = r * (0.2F + 0.95F * f);
            double x = cx + cos(ang) * rr;
            double y = cy + 0.3D + f * height;
            double z = cz + sin(ang) * rr;
            sprite(s, st.motif == VfxSprite.SMOKE ? VfxSprite.GLOW : st.motif, x, y, z, 0.25F + f * 0.2F, ang, acc, in);
            if (st.chunk != ElementStyle.Chunk.NONE && k % 3 == 0) {
                chunk(s, st, x, y, z, 0.35F, ang, a * 0.2F, in);
            }
        }
        glow(s, cx, cy + 0.6D, cz, r * 0.5F, st.core, 0.5F * in);
        if (st.dark) {
            shade(s, VfxSprite.SMOKE, cx, cy + height * 0.5D, cz, r * 0.8F, a * 0.03F, st.shadow, 0.4F * in);
        }
    }

    private static void blackHole(VfxSink s, ElementStyle st, double cx, double cy, double cz, float r, float a, float in,
                                  int seed) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double y = cy + 1.6D;
        float core = Math.max(0.8F, r * 0.28F) * (1.0F + 0.05F * sin(a * 0.7F));
        // accretion disk (tilted), bright rim, dark core on top
        for (int k = 0; k < 3; k++) {
            float tilt = 0.35F + k * 0.12F;
            float ang = a * (0.05F + k * 0.02F);
            ringN(s, cx, y, cz, sin(tilt) * cos(ang), cos(tilt), sin(tilt) * sin(ang), core * (2.0F + k * 0.7F), a * 0.08F,
                    k == 1 ? acc : main, 0.75F * in);
        }
        sprite(s, VfxSprite.RING, cx, y, cz, core * 1.35F / 0.78F, 0.0F, VfxColor.hot(main, 0.3F), in);
        glow(s, cx, y, cz, core * 3.0F, main, 0.35F * in);
        shade(s, VfxSprite.GLOW, cx, y, cz, core * 1.6F, 0.0F, 0x000000, 0.95F * in);
        shade(s, VfxSprite.GLOW, cx, y, cz, core * 1.1F, 0.0F, 0x000000, in);
        // inward streaks
        for (int k = 0; k < 16; k++) {
            float phase = (a / 14.0F + rand(seed, k, 1)) % 1.0F;
            sphere(seed, k);
            float far = r * 2.2F * (1.0F - VfxMath.easeIn(phase)) + core;
            double x = cx + sphereX * far;
            double yy = y + sphereY * far * 0.5D;
            double z = cz + sphereZ * far;
            float tail = 0.8F + r * 0.1F;
            streak(s, x, yy, z, x + sphereX * tail, yy + sphereY * tail * 0.5D, z + sphereZ * tail, 0.12F, 0.0F,
                    k % 2 == 0 ? main : acc, VfxMath.bump(phase, 0.4F) * in);
        }
        rune(s, cx, cy + 0.05D, cz, r * 1.2F, -a * 0.02F, main, acc, 0.45F * in);
    }

    private static void rain(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float r, float a,
                             float in, int seed, PointSource points) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        boolean holy = sp.shape == SpellShape.HOLY_RAIN;
        rune(s, cx, cy + 0.05D, cz, r, a * 0.02F * st.spin, main, acc, 0.55F * in);
        if (holy) {
            sprite(s, VfxSprite.RING, cx, cy + 0.5D, cz, r / 0.78F, 0.0F, main, 0.2F * in);
        }
        int now = (int) a;
        float frac = a - now;
        // meteors fall during the 6 ticks before each impact (start 10, every 6)
        for (int k = 0; k < 2; k++) {
            int impactTick = 10 + 6 * Math.max(0, (now - 10 + 6) / 6 + k);
            float until = impactTick - a;
            if (until < -8.0F || until > 6.0F || points == null) {
                continue;
            }
            points.point(impactTick, TMP);
            double ix = TMP[0];
            double iy = TMP[1];
            double iz = TMP[2];
            if (until > 0.0F) {
                float f = until / 6.0F;
                double h = 14.0D * f;
                double mx = ix + 3.0D * f;
                double my = iy + h;
                double mz = iz + 1.5D * f;
                if (holy) {
                    hotBeam(s, ix, iy, iz, ix, iy + 16.0D, iz, 0.25F * (1.0F - f) + 0.05F, st.core, main, 0.8F * in);
                    glow(s, ix, iy + 0.2D, iz, 1.0F * (1.0F - f), main, in);
                } else {
                    streak(s, mx, my, mz, mx + 4.0D, my + 9.0D, mz + 2.0D, 1.0F, 0.1F, main, 0.8F * in);
                    streak(s, mx, my, mz, mx + 2.0D, my + 4.5D, mz + 1.0D, 0.35F, 0.0F, st.core, in);
                    if (st.chunk != ElementStyle.Chunk.NONE) {
                        chunk(s, st, mx, my, mz, 0.8F, a * 0.3F, a * 0.2F, in);
                    }
                    orb(s, mx, my, mz, 0.45F, st.core, main, acc, in);
                    if (st.smoke || st.dark) {
                        shade(s, VfxSprite.SMOKE, mx + 1.2D, my + 2.6D, mz + 0.6D, 1.0F, a * 0.1F, st.shadow, 0.4F * in);
                    }
                }
                ringH(s, ix, iy + 0.06D, iz, 1.6F, main, 0.5F * in * (1.0F - f));
            } else {
                float t = clamp01(-until / 8.0F);
                float e = easeOutCubic(t);
                float f = 1.0F - t;
                sprite(s, VfxSprite.FLARE, ix, iy + 0.4D, iz, 2.6F * bump(t, 0.1F), 0.3F, VfxColor.hot(main, 0.5F), in);
                glow(s, ix, iy + 0.3D, iz, 1.6F * f, st.core, in);
                ringH(s, ix, iy + 0.06D, iz, 0.4F + 2.0F * e, main, f * in);
                debris(s, st, seed + impactTick * 31, ix, iy + 0.2D, iz, 8, -until, t, 0.2F, 0.2F, 0.7F, in);
            }
        }
        if (frac < 0.0F) {
            glow(s, cx, cy, cz, 0.0F, 0, 0.0F);
        }
    }

    /**
     * SPHERE_SHIELD bubble, DECOY / ILLUSION_CLONES markers. Clone positions come from the entity
     * through {@code points} (index in the tick argument).
     */
    public static void construct(VfxSink s, ElementStyle st, VfxSpec sp, double px, double py, double pz, float a,
                                 float life, int clones, int seed, PointSource points) {
        begin(st);
        float in = clamp01(a / 4.0F) * clamp01((life - a) / 6.0F);
        if (life - a < 20.0F && ((int) a & 2) == 0) {
            in *= 0.55F; // expiring: flicker
        }
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        if (sp.shape == SpellShape.SPHERE_SHIELD) {
            double y = py + 1.0D;
            float r = 1.8F;
            ElementForms.shield(s, st, sp, px, y, pz, a, in, seed);
            if (st.dark) {
                shade(s, VfxSprite.GLOW, px, y, pz, r * 1.3F, 0.0F, st.shadow, 0.3F * in);
            }
            sprite(s, VfxSprite.RING, px, y, pz, r * 1.04F / 0.78F, 0.0F, main, 0.7F * in);
            glow(s, px, y, pz, r * 1.35F, main, 0.12F * in);
            for (int k = 0; k < 30; k++) {
                // fibonacci sphere
                float zk = 1.0F - (k + 0.5F) * 2.0F / 30.0F;
                float rk = (float) Math.sqrt(Math.max(0.0F, 1.0F - zk * zk));
                float ang = k * 2.39996F + a * 0.02F * st.spin;
                float nx = rk * cos(ang);
                float nz = rk * sin(ang);
                float wave = 0.5F + 0.5F * sin(a * 0.25F - zk * 3.0F);
                facing(s, VfxSprite.HEX, px + nx * r, y + zk * r, pz + nz * r, nx, zk, nz, 0.33F, 0.0F,
                        k % 2 == 0 ? main : acc, (0.15F + 0.35F * wave) * in, ADD);
            }
            for (int k = 0; k < 2; k++) {
                float ang = a * 0.06F * st.spin + k * PI * 0.5F;
                ringN(s, px, y, pz, cos(ang) * 0.6F, 0.8F, sin(ang) * 0.6F, r * 1.02F, a * 0.1F, acc, 0.55F * in);
            }
            for (int k = 0; k < 4; k++) {
                float ang = a * 0.15F * st.spin + k * PI * 0.5F;
                double ox = px + cos(ang) * r;
                double oy = y + sin(ang * 0.7F + k) * 0.6D;
                double oz = pz + sin(ang) * r;
                sprite(s, st.motif == VfxSprite.SMOKE ? VfxSprite.GLOW : st.motif, ox, oy, oz, 0.16F, ang, acc, in);
            }
            if (st.lightning) {
                int ls = seed + (int) (a / 3.0F) * 7;
                sphere(ls, 1);
                float ax = sphereX, ay = sphereY, az = sphereZ;
                sphere(ls, 2);
                bolt(s, px + ax * r, y + ay * r, pz + az * r, px + sphereX * r, y + sphereY * r, pz + sphereZ * r, ls,
                        0.025F, main, in);
            }
            return;
        }
        // DECOY / ILLUSION_CLONES
        int n = Math.max(1, clones);
        for (int c = 0; c < n; c++) {
            double x = px;
            double y = py;
            double z = pz;
            if (points != null) {
                points.point(c, TMP);
                x = TMP[0];
                y = TMP[1];
                z = TMP[2];
            }
            rune(s, x, y + 0.05D, z, 0.9F, a * 0.06F * st.spin + c, main, acc, 0.75F * in);
            beam(s, x, y, z, x, y + 2.2D, z, 0.9F, main, 0.22F * in);
            glow(s, x, y + 1.0D, z, 1.2F, main, 0.22F * in);
            for (int k = 0; k < 4; k++) {
                float phase = (a / 18.0F + rand(seed + c, k, 1)) % 1.0F;
                float ang = rand(seed + c, k, 2) * VfxMath.TAU;
                sprite(s, k % 2 == 0 ? VfxSprite.HEX : st.motif, x + cos(ang) * 0.5D, y + phase * 2.2D, z + sin(ang) * 0.5D,
                        0.14F, ang, acc, VfxMath.bump(phase, 0.3F) * in);
            }
        }
    }

    // ================================================================== element trait arcs

    public static final int LIFE_CHAIN = 9;
    public static final int LIFE_STRIKE = 12;

    /** One lightning bolt from the sky onto a target (thunderstorm ultimate). */
    public static void strike(VfxSink s, ElementStyle st, double x, double y, double z, float a, int seed) {
        strike(s, st, x, y, z, a, seed, 22.0F);
    }

    /** 0.14.0: {@code skyH} = height the bolt falls from (cloud height); a small aura flashes up there. */
    public static void strike(VfxSink s, ElementStyle st, double x, double y, double z, float a, int seed, float skyH) {
        begin(st);
        float t = clamp01(a / LIFE_STRIKE);
        float f = 1.0F - t;
        FormPrims.skyBolt(s, x, y, z, skyH, t, st.main, st.core, 1.0F, seed, 0.3F);
        hotBeam(s, x, y + skyH, z, x, y, z, 0.35F * f, st.core, st.main, f);
        flat(s, VfxSprite.RUNE, x, y + skyH, z, 7.0F, a * 0.05F, st.main, f, ADD);
        glow(s, x, y + skyH - 0.5D, z, 6.0F * f, st.main, 0.6F * f);
        flat(s, VfxSprite.CRACK, x, y + 0.06D, z, 2.2F, seed, st.main, f, ADD);
        ringH(s, x, y + 0.08D, z, 0.5F + 2.5F * easeOutCubic(t), st.accent, f);
        sprite(s, VfxSprite.FLARE, x, y + 0.6D, z, 3.0F * bump(t, 0.08F), 0.4F, 0xFFFFFF, 1.0F);
    }

    /** Chain arc between two hit targets (storm / plasma / technology trait). */
    public static void chain(VfxSink s, ElementStyle st, double ax, double ay, double az, double bx, double by, double bz,
                             float a, int seed) {
        begin(st);
        float t = clamp01(a / LIFE_CHAIN);
        float f = 1.0F - t;
        int main = st.mainAt(a, 0);
        int flick = seed + (int) (a / 2.0F) * 977;
        bolt(s, ax, ay, az, bx, by, bz, flick, 0.07F, main, f);
        bolt(s, ax, ay, az, bx, by, bz, flick + 31, 0.035F, st.accent, 0.7F * f);
        glow(s, ax, ay, az, 0.6F, main, 0.8F * f);
        glow(s, bx, by, bz, 0.9F, main, f);
        sprite(s, VfxSprite.FLARE, bx, by, bz, 1.2F * (0.6F + 0.4F * f), a * 0.3F, st.core, f);
    }
}
