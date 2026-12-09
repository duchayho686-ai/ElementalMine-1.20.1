package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.ZoneTimings2;

import static com.placeholder.modid.elementalbg.client.vfx.FormPrims.*;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.TAU;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOutCubic;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.bolt;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.flat;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.glow;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.hotBeam;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.orb;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringH;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.rune;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.shade;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sprite;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.streak;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.underBeam;

/**
 * 0.11.0 batch 2 shapes (Lava, Ice, Nature, Plasma, Crystal, Spirit). Pure Java like the rest of the
 * painter; timings come from {@link ZoneTimings2}, shared with the server. Zones that tie visuals to
 * nearby creatures (vines, chains, prism beams, cages) read them from the {@code points} source:
 * index i = i-th nearby creature body centre, NaN when there is none.
 */
public final class Batch2Forms {
    private static final double[] P = new double[3];
    private static final float[] BOMB = new float[2];

    private static final int MAGMA = 0xFF4A10;
    private static final int MAGMA_HOT = 0xFFC23A;
    private static final int CRUST = 0x2A1208;
    private static final int ICE = 0xBFEFFF;
    private static final int ICE_DEEP = 0x5FB8FF;
    private static final int VINE = 0x2F7A2A;
    private static final int VOLT = 0xC8FF5A;
    private static final int BARK = 0x5A3A1E;

    private Batch2Forms() {
    }

    /** @return true if the shape is one of batch 2's and was drawn. */
    static boolean zone(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float a, float life,
                        float r, float in, int seed, VfxPainter.PointSource points, float dirX, float dirZ) {
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double gy = cy + 0.05D;
        switch (sp.shape) {
            case LAVA_POOL -> {
                float grow = easeOutCubic(clamp01(a / 8.0F));
                float fade = clamp01((life - a) / 10.0F);
                lavaDisc(s, cx, gy, cz, r * grow, a, in * fade, seed);
                for (int k = 0; k < 6; k++) {
                    float ph = (a / 18.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU;
                    float d = r * 0.8F * (float) Math.sqrt(rand(seed, k, 3)) * grow;
                    double x = cx + cos(ang) * d;
                    double z = cz + sin(ang) * d;
                    // bubbles that swell and pop
                    sprite(s, VfxSprite.BUBBLE, x, gy + 0.15D, z, 0.15F + 0.35F * ph, 0.0F, MAGMA_HOT, in * fade * (1.0F - ph));
                    sprite(s, VfxSprite.FLAME, x, gy + 0.3D + ph * 1.4D, z, 0.3F * (1.0F - ph), ph, main, in * fade * bump(ph, 0.3F));
                }
                for (int k = 0; k < 4; k++) {
                    float ph = (a / 30.0F + k / 4.0F) % 1.0F;
                    shade(s, VfxSprite.SMOKE, cx + srand(seed, k, 5) * r * 0.5D, gy + 1.0D + ph * 3.0D,
                            cz + srand(seed, k, 6) * r * 0.5D, 1.2F + ph * 1.5F, ph, 0x3A2A24, 0.3F * in * fade * (1.0F - ph));
                }
                return true;
            }
            case MAGMA_GEYSERS -> {
                for (int i = 0; i < ZoneTimings2.GEYSER_COUNT; i++) {
                    int at = ZoneTimings2.GEYSER_START + i * ZoneTimings2.GEYSER_STEP;
                    float d = ZoneTimings2.geyserDistance(i);
                    double x = cx + dirX * d;
                    double z = cz + dirZ * d;
                    boolean last = i == ZoneTimings2.GEYSER_COUNT - 1;
                    float pre = (a - (at - 6)) / 6.0F;
                    if (pre > 0.0F && pre < 1.0F) {
                        // the ground cracks and glows just before the eruption
                        flat(s, VfxSprite.CRACK, x, gy, z, r * 1.2F, i * 1.7F, MAGMA, in * pre, ADD);
                        glow(s, x, gy + 0.3D, z, r * pre, MAGMA_HOT, 0.6F * in * pre);
                    }
                    float t = (a - at) / 14.0F;
                    if (t < 0.0F || t >= 1.0F) {
                        if (t >= 1.0F) {
                            flat(s, VfxSprite.CRACK, x, gy, z, r * 1.1F, i * 1.7F, CRUST, 0.7F * in, ALPHA);
                        }
                        continue;
                    }
                    float h = (last ? 9.0F : 6.0F) * easeOutCubic(clamp01(t * 2.5F)) * (1.0F - t * t);
                    fountain(s, x, cy, z, h, r * (last ? 0.9F : 0.6F), a, MAGMA_HOT, MAGMA, CRUST, in * (1.0F - t), seed + i);
                    flamePillar(s, x, cy, z, h * 0.8F, r * 0.45F, a, MAGMA_HOT, main, acc, 0x2A2020, in * (1.0F - t), seed + i);
                    ringH(s, x, gy + 0.1D, z, r * (0.6F + 1.4F * t), MAGMA, (1.0F - t) * in);
                    for (int k = 0; k < 4; k++) {
                        float ang = k * TAU / 4.0F + i;
                        double bx = x + cos(ang) * t * 3.0D;
                        double bz = z + sin(ang) * t * 3.0D;
                        cube(s, bx, cy + Math.sin(t * Math.PI) * h * 0.7D, bz, 0.3F, a * 0.3F + k, k, CRUST, in * (1.0F - t));
                    }
                }
                return true;
            }
            case BLIZZARD -> {
                float fade = clamp01(a / 6.0F) * clamp01((life - a) / 10.0F);
                cloudDisc(s, cx, cy + 9.0D, cz, r * 0.9F, a, 0x9FB4C8, ICE, 0.6F * in * fade, seed);
                flat(s, VfxSprite.SPIRAL, cx, gy + 0.05D, cz, r * 1.05F, -a * 0.06F, ICE, 0.35F * in * fade, ADD);
                frostGround(s, cx, gy, cz, r, a, in * fade, seed);
                for (int k = 0; k < 26; k++) {
                    float ph = (a / 14.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU + a * 0.08F;
                    float d = r * (float) Math.sqrt(rand(seed, k, 3));
                    double x = cx + cos(ang + ph * 1.5F) * d;
                    double z = cz + sin(ang + ph * 1.5F) * d;
                    double y = cy + 6.5D * (1.0F - ph);
                    if (k % 3 == 0) {
                        sprite(s, VfxSprite.SNOWFLAKE, x, y, z, 0.22F, a * 0.1F + k, ICE, in * fade * bump(ph, 0.15F));
                    } else {
                        streak(s, x + 0.6D, y + 0.7D, z, x, y, z, 0.05F, 0.03F, 0xFFFFFF, 0.7F * in * fade * bump(ph, 0.15F));
                    }
                }
                return true;
            }
            case CHARGED_VINES, VINE_WEB -> {
                vines(s, st, sp.shape == com.placeholder.modid.elementalbg.spell.SpellShape.VINE_WEB, cx, cy, cz, a, life, r, in,
                        seed, points, main, acc);
                return true;
            }
            case HEAL_AURA -> {
                float fade = clamp01(a / 6.0F) * clamp01((life - a) / 12.0F);
                rune(s, cx, gy + 0.03D, cz, r, a * 0.01F, 0x7CFF8A, 0xFFE07A, 0.45F * in * fade);
                ringH(s, cx, gy + 0.08D, cz, r, 0x7CFF8A, 0.55F * in * fade);
                float pulse = (a % 20.0F) / 20.0F;
                ringH(s, cx, gy + 0.1D, cz, r * pulse, 0xC8FFB8, (1.0F - pulse) * in * fade);
                glow(s, cx, cy + 1.0D, cz, 2.0F, 0x7CFF8A, 0.25F * in * fade);
                for (int k = 0; k < 10; k++) {
                    float ph = (a / 26.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU + ph;
                    float d = r * (0.3F + 0.7F * rand(seed, k, 3));
                    double x = cx + cos(ang) * d;
                    double z = cz + sin(ang) * d;
                    sprite(s, k % 2 == 0 ? VfxSprite.LEAF : VfxSprite.PETAL, x, gy + 0.2D + ph * 2.6D, z, 0.22F, ph * 4.0F,
                            k % 2 == 0 ? 0x7CFF8A : 0xFFB7E0, in * fade * bump(ph, 0.25F));
                }
                for (int k = 0; k < 6; k++) {
                    float ang = k * TAU / 6.0F + a * 0.02F;
                    bloom(s, cx + cos(ang) * r * 0.92D, gy + 0.1D, cz + sin(ang) * r * 0.92D, 0.5F,
                            0.6F + 0.4F * sin(a * 0.1F + k), a, 0xFFB7E0, 0xFFE07A, 0.8F * in * fade);
                }
                return true;
            }
            case THERMAL_BURST -> {
                float at = ZoneTimings2.BURST_AT;
                if (a < at) {
                    float t = a / at;
                    float rr = 0.6F + r * 0.35F * t;
                    double y = cy + 1.6D;
                    orb(s, cx, y, cz, rr, 0xFFFFFF, main, acc, in);
                    glow(s, cx, y, cz, rr * (2.2F + sin(a * (0.6F + t)) * 0.4F), main, 0.6F * in);
                    ringH(s, cx, gy + 0.1D, cz, r * (1.0F - t * 0.6F), acc, (0.4F + 0.6F * t) * in);
                    reticle(s, cx, gy + 0.05D, cz, r, a * 3.0F, main, acc, 0.6F * in);
                    for (int k = 0; k < 8; k++) {
                        float ang = k * TAU / 8.0F + a * 0.3F;
                        double ax = cx + cos(ang) * r;
                        double az = cz + sin(ang) * r;
                        streak(s, ax, gy + 0.3D, az, cx + cos(ang) * rr, y, cz + sin(ang) * rr, 0.08F, 0.02F, acc, t * in);
                    }
                } else {
                    float t = clamp01((a - at) / (life - at));
                    float f = 1.0F - t;
                    float rr = r * (0.5F + 1.0F * easeOutCubic(t));
                    glow(s, cx, cy + 1.6D, cz, rr * 1.4F, 0xFFFFFF, f * in);
                    glow(s, cx, cy + 1.6D, cz, rr * 2.2F, main, 0.7F * f * in);
                    ringH(s, cx, gy + 0.2D, cz, rr * 1.3F, acc, f * in);
                    flat(s, VfxSprite.CRACK, cx, gy, cz, r * 1.1F, seed, main, f * in, ADD);
                    for (int k = 0; k < 10; k++) {
                        float ang = k * TAU / 10.0F + seed;
                        bolt(s, cx, cy + 1.6D, cz, cx + cos(ang) * rr, cy + 0.4D + srand(seed, k, 1), cz + sin(ang) * rr, seed + k,
                                0.05F, main, f * in);
                    }
                }
                return true;
            }
            case PRISM_MIRROR -> {
                prismMirror(s, st, cx, cy, cz, a, life, r, in, seed, points, main, acc);
                return true;
            }
            case SOUL_CHAIN -> {
                float fade = clamp01(a / 4.0F) * clamp01((life - a) / 8.0F);
                double hy = cy + 1.1D;
                glow(s, cx, hy, cz, 1.6F, main, 0.4F * in * fade);
                rune(s, cx, gy + 0.03D, cz, 2.2F, a * 0.05F, main, acc, 0.5F * in * fade);
                float pulse = ((a - ZoneTimings2.CHAIN_PULSE) % ZoneTimings2.CHAIN_PULSE) / ZoneTimings2.CHAIN_PULSE;
                for (int i = 0; i < 3 && points != null; i++) {
                    points.point(i, P);
                    if (Double.isNaN(P[1])) {
                        break;
                    }
                    chain(s, cx, hy, cz, P[0], P[1], P[2], a, main, acc, in * fade, seed + i);
                    // drained essence flows back along the chain
                    for (int k = 0; k < 3; k++) {
                        float ph = (pulse + k / 3.0F) % 1.0F;
                        double x = P[0] + (cx - P[0]) * ph;
                        double y = P[1] + (hy - P[1]) * ph + Math.sin(ph * Math.PI) * 0.6D;
                        double z = P[2] + (cz - P[2]) * ph;
                        sprite(s, VfxSprite.GLOW, x, y, z, 0.3F, 0.0F, k == 1 ? 0x5FC8FF : 0xFF4A6A, in * fade);
                    }
                }
                return true;
            }
            case ICE_PRISON -> {
                float pop = clamp01((life - a) / 3.0F);
                float grow = easeOutCubic(clamp01(a / 4.0F));
                float h = r * 2.4F * grow;
                double by = cy - r * 1.1D;
                prism(s, cx, by, cz, h, r * 1.15F, seed * 0.3F, 0.0F, 0.0F, ICE_DEEP, ICE, 0.55F * in * pop);
                for (int k = 0; k < 5; k++) {
                    float ang = k * TAU / 5.0F + seed;
                    spike(s, cx + cos(ang) * r * 0.9D, by, cz + sin(ang) * r * 0.9D, h * (0.45F + 0.3F * rand(seed, k, 1)),
                            0.35F, ang, cos(ang) * 0.25F, sin(ang) * 0.25F, ICE_DEEP, 0xFFFFFF, in * pop);
                }
                glow(s, cx, cy, cz, r * 1.6F, ICE, 0.3F * in * pop);
                flat(s, VfxSprite.SNOWFLAKE, cx, by + 0.05D, cz, r * 1.6F, a * 0.02F, ICE, 0.5F * in * pop, ADD);
                return true;
            }
            case CRYSTAL_CAGE -> {
                float pop = clamp01((life - a) / 3.0F);
                float grow = easeOutCubic(clamp01(a / 5.0F));
                double by = cy - r * 1.1D;
                float h = r * 2.6F;
                for (int k = 0; k < 6; k++) {
                    float ang = k * TAU / 6.0F + a * 0.01F;
                    float lean = 0.35F;
                    prism(s, cx + cos(ang) * r * 1.1D, by, cz + sin(ang) * r * 1.1D, h * grow, 0.32F, ang,
                            -cos(ang) * lean, -sin(ang) * lean, main, 0xFFFFFF, 0.85F * in * pop);
                }
                for (int k = 0; k < 3; k++) {
                    float t = (a * 0.04F + k / 3.0F) % 1.0F;
                    ringH(s, cx, by + h * t * grow, cz, r * (1.1F - 0.5F * t), k % 2 == 0 ? main : acc, 0.6F * in * pop);
                }
                glow(s, cx, cy, cz, r * 1.4F, main, 0.3F * in * pop);
                return true;
            }
            case ICE_SLIDE -> {
                float t = clamp01(a / 3.0F) * clamp01((life - a) / 5.0F);
                for (int k = 0; k < 8; k++) {
                    float ph = (a / 6.0F + rand(seed, k, 1)) % 1.0F;
                    double d = -ph * 3.5D;
                    float side = srand(seed, k, 2) * 1.2F;
                    double x = cx + dirX * d - dirZ * side;
                    double z = cz + dirZ * d + dirX * side;
                    sprite(s, k % 2 == 0 ? VfxSprite.SNOWFLAKE : VfxSprite.SHARD, x, cy + 0.2D + (1.0F - ph) * 0.9D, z, 0.2F,
                            a * 0.2F + k, ICE, (1.0F - ph) * t * in);
                }
                for (int k = 0; k < 3; k++) {
                    float sd = (k - 1) * 0.9F;
                    double ax = cx - dirZ * sd;
                    double az = cz + dirX * sd;
                    streak(s, ax - dirX * 5.0D, gy + 0.08D, az - dirZ * 5.0D, ax + dirX * 0.6D, gy + 0.08D, az + dirZ * 0.6D,
                            0.05F, 0.35F, ICE, 0.7F * t * in);
                }
                splashCrown(s, cx + dirX * 1.0D, cy, cz + dirZ * 1.0D, 1.0F, (a % 6.0F) / 6.0F, ICE_DEEP, 0xFFFFFF, 0.6F * t * in,
                        seed + (int) (a / 6.0F), VfxSprite.SHARD);
                glow(s, cx, cy + 0.5D, cz, 1.6F, ICE, 0.3F * t * in);
                return true;
            }
            case LAVA_FLOOD -> {
                lavaFlood(s, st, cx, cy, cz, a, life, r, in, seed, main, acc);
                return true;
            }
            case ICE_AGE -> {
                iceAge(s, cx, cy, cz, a, life, r, in, seed, points, main);
                return true;
            }
            case PLASMA_SWEEP -> {
                sweep(s, st, sp, cx, cy, cz, a, in, seed, dirX, dirZ, main, acc);
                return true;
            }
            case CRYSTAL_CATHEDRAL -> {
                cathedral(s, cx, cy, cz, a, life, r, in, seed, points, main, acc);
                return true;
            }
            case SOUL_LEGION -> {
                legion(s, cx, cy, cz, a, life, r, in, seed, points, main, acc);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    // ------------------------------------------------------------------ pieces

    private static void lavaDisc(VfxSink s, double x, double y, double z, float r, float a, float in, int seed) {
        if (r <= 0.05F) {
            return;
        }
        y += 0.06D;
        flat(s, VfxSprite.GLOW, x, y, z, r * 1.1F, 0.0F, CRUST, 0.85F * in, ALPHA);
        // molten fill (a soft additive glow reads as liquid rock in the dark and by day)
        flat(s, VfxSprite.GLOW, x, y + 0.01D, z, r * 1.05F, 0.0F, MAGMA, (0.55F + 0.1F * sin(a * 0.12F)) * in, ADD);
        flat(s, VfxSprite.GLOW, x, y + 0.02D, z, r * 0.6F, 0.0F, MAGMA_HOT, 0.4F * in, ADD);
        // crust plates: cracks at a readable scale, scattered over the pool
        int n = Math.min(14, 3 + (int) (r * 0.7F));
        for (int k = 0; k < n; k++) {
            float ang = rand(seed, k, 11) * TAU;
            float d = r * 0.8F * (float) Math.sqrt(rand(seed, k, 12));
            flat(s, VfxSprite.CRACK, x + cos(ang) * d, y + 0.03D, z + sin(ang) * d, 1.6F + rand(seed, k, 13) * 1.4F, k * 1.3F,
                    MAGMA_HOT, (0.6F + 0.3F * sin(a * 0.2F + k)) * in, ADD);
        }
        ringH(s, x, y + 0.05D, z, r, MAGMA, 0.6F * in);
    }

    private static void frostGround(VfxSink s, double x, double y, double z, float r, float a, float in, int seed) {
        y += 0.06D;
        flat(s, VfxSprite.GLOW, x, y, z, r * 1.1F, 0.0F, 0xE8F8FF, 0.55F * in, ALPHA);
        flat(s, VfxSprite.GLOW, x, y + 0.01D, z, r * 1.0F, 0.0F, ICE, 0.3F * in, ADD);
        int n = Math.min(14, 3 + (int) (r * 0.7F));
        for (int k = 0; k < n; k++) {
            float ang = rand(seed, k, 11) * TAU;
            float d = r * 0.85F * (float) Math.sqrt(rand(seed, k, 12));
            flat(s, k % 2 == 0 ? VfxSprite.SNOWFLAKE : VfxSprite.CRACK, x + cos(ang) * d, y + 0.02D, z + sin(ang) * d,
                    1.2F + rand(seed, k, 13) * 1.2F, k * 1.1F, ICE, 0.55F * in, ADD);
        }
    }

    private static void chain(VfxSink s, double ax, double ay, double az, double bx, double by, double bz, float a, int main,
                              int acc, float in, int seed) {
        int n = 7;
        double px = ax;
        double py = ay;
        double pz = az;
        for (int k = 1; k <= n; k++) {
            float f = k / (float) n;
            double sag = Math.sin(f * Math.PI) * 0.5D;
            double x = ax + (bx - ax) * f;
            double y = ay + (by - ay) * f - sag + 0.08D * sin(a * 0.5F + k);
            double z = az + (bz - az) * f;
            streak(s, px, py, pz, x, y, z, 0.12F, 0.12F, k % 2 == 0 ? main : acc, 0.8F * in);
            sprite(s, VfxSprite.RING, x, y, z, 0.18F, a * 0.1F + k, main, 0.7F * in);
            px = x;
            py = y;
            pz = z;
        }
        glow(s, bx, by, bz, 1.1F, main, 0.5F * in);
    }

    private static void vines(VfxSink s, ElementStyle st, boolean web, double cx, double cy, double cz, float a, float life,
                              float r, float in, int seed, VfxPainter.PointSource points, int main, int acc) {
        double gy = cy + 0.05D;
        int hook = web ? ZoneTimings2.WEB_HOOK : ZoneTimings2.VINES_HOOK;
        int shockEvery = web ? ZoneTimings2.WEB_SHOCK : ZoneTimings2.VINES_SHOCK;
        float fade = clamp01((life - a) / 8.0F);
        float grow = easeOutCubic(clamp01(a / (hook + 2.0F)));
        rune(s, cx, gy + 0.02D, cz, r, a * 0.01F, VOLT, main, 0.4F * in * fade);
        flat(s, VfxSprite.CRACK, cx, gy + 0.01D, cz, r * 0.9F, seed, 0x2A1A0E, 0.6F * in * fade, ALPHA);
        // a knot of vines at the centre
        int roots = web ? 10 : 6;
        for (int k = 0; k < roots; k++) {
            float ang = k * TAU / roots + rand(seed, k, 1);
            tentacle(s, cx + cos(ang) * 0.6D, cy, cz + sin(ang) * 0.6D, (web ? 4.0F : 2.6F) * grow, web ? 0.4F : 0.28F, a,
                    seed + k * 13, VINE, VOLT, in * fade, false, VfxSprite.LEAF);
        }
        float shock = ((a - hook) % shockEvery) / shockEvery;
        boolean zap = a >= hook && shock < 0.3F;
        double hy = cy + (web ? 3.0D : 1.8D);
        int max = web ? 8 : 6;
        for (int i = 0; i < max && points != null && a >= hook - 1; i++) {
            points.point(i, P);
            if (Double.isNaN(P[1])) {
                break;
            }
            vine(s, cx, hy, cz, P[0], P[1], P[2], a, in * fade, seed + i * 7, zap ? 1.0F - shock / 0.3F : 0.0F);
        }
        if (web) {
            cloudDisc(s, cx, cy + 14.0D, cz, r * 0.7F, a, 0x3A4A36, VOLT, 0.5F * in * fade, seed);
            for (int k = 0; k < 6; k++) {
                float ang = k * TAU / 6.0F + a * 0.02F;
                double ex = cx + cos(ang) * r;
                double ez = cz + sin(ang) * r;
                vine(s, cx, hy, cz, ex, gy + 0.3D, ez, a, 0.7F * in * fade, seed + 100 + k, zap ? 0.6F : 0.0F);
            }
            float end = life - ZoneTimings2.WEB_END_BEFORE;
            float t = (a - end) / 10.0F;
            if (t >= 0.0F && t < 1.0F) {
                glow(s, cx, hy, cz, 6.0F * (1.0F - t), VOLT, (1.0F - t) * in);
                ringH(s, cx, gy + 0.3D, cz, r * 1.2F * easeOutCubic(t), VOLT, (1.0F - t) * in);
                skyBolt(s, cx, cy, cz, 12.0F, t, VOLT, 0xFFFFFF, in, seed + 77, 0.5F);
            }
        }
        if (zap) {
            glow(s, cx, hy, cz, 2.0F, VOLT, (1.0F - shock / 0.3F) * in);
        }
    }

    /** One living vine from (ax,ay,az) to the target, with an electric crackle when {@code zap} > 0. */
    private static void vine(VfxSink s, double ax, double ay, double az, double bx, double by, double bz, float a, float in,
                             int seed, float zap) {
        int n = 8;
        double px = ax;
        double py = ay;
        double pz = az;
        double dx = bx - ax;
        double dz = bz - az;
        double len = Math.max(0.1D, Math.sqrt(dx * dx + dz * dz));
        double nx = -dz / len;
        double nz = dx / len;
        for (int k = 1; k <= n; k++) {
            float f = k / (float) n;
            double wig = Math.sin(f * Math.PI) * 0.6D * sin(a * 0.2F + seed + k);
            double x = ax + dx * f + nx * wig;
            double y = ay + (by - ay) * f + Math.sin(f * Math.PI) * 0.8D;
            double z = az + dz * f + nz * wig;
            streak(s, px, py, pz, x, y, z, 0.16F - 0.08F * f, 0.16F - 0.08F * f, VINE, in);
            if (k % 3 == 0) {
                sprite(s, VfxSprite.LEAF, x, y + 0.1D, z, 0.2F, a * 0.05F + k, 0x5FBF3F, in);
            }
            if (zap > 0.0F) {
                bolt(s, px, py, pz, x, y, z, seed + k + (int) a, 0.03F, VOLT, zap * in);
            }
            px = x;
            py = y;
            pz = z;
        }
        // the vine coils around the target
        for (int k = 0; k < 2; k++) {
            ringH(s, bx, by - 0.4D + k * 0.5D, bz, 0.45F, VINE, in);
        }
        if (zap > 0.0F) {
            glow(s, bx, by, bz, 1.2F, VOLT, zap * in);
        }
    }

    private static void prismMirror(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r, float in,
                              int seed, VfxPainter.PointSource points, int main, int acc) {
        double gy = cy + 0.05D;
        float fade = clamp01(a / 5.0F) * clamp01((life - a) / 8.0F);
        float grow = easeOutCubic(clamp01(a / 6.0F));
        double top = cy + 2.2D;
        // the mirror: a tall double prism spinning slowly + a reflective ring dome
        FormPrims.prism(s, cx, cy, cz, 3.2F * grow, 0.8F, a * 0.03F, 0.0F, 0.0F, main, 0xFFFFFF, 0.9F * in * fade);
        FormPrims.prism(s, cx, cy + 3.2D * grow, cz, -1.0F * grow, 0.8F, a * 0.03F, 0.0F, 0.0F, main, 0xFFFFFF, 0.9F * in * fade);
        hexDome(s, cx, cy, cz, r, a, main, acc, 0.35F * in * fade);
        ringH(s, cx, gy + 0.05D, cz, r, acc, 0.5F * in * fade);
        for (int k = 0; k < 4; k++) {
            float ang = k * TAU / 4.0F + a * 0.02F;
            FormPrims.prism(s, cx + cos(ang) * r * 0.6D, cy, cz + sin(ang) * r * 0.6D, 1.4F * grow, 0.35F, ang, 0.0F, 0.0F, acc,
                    0xFFFFFF, 0.8F * in * fade);
        }
        // refracted beams every MIRROR_BEAM_EVERY ticks
        float t = (a % ZoneTimings2.MIRROR_BEAM_EVERY) / 6.0F;
        if (a >= 10.0F && t < 1.0F && points != null) {
            for (int i = 0; i < 3; i++) {
                points.point(i, P);
                if (Double.isNaN(P[1])) {
                    break;
                }
                int c = i == 0 ? 0xFF6AD5 : i == 1 ? 0x6AE8FF : 0xFFF36A;
                hotBeam(s, cx, top, cz, P[0], P[1], P[2], 0.18F * (1.0F - t), 0xFFFFFF, c, (1.0F - t) * in);
                glow(s, P[0], P[1], P[2], 1.2F, c, (1.0F - t) * in);
            }
            glow(s, cx, top, cz, 2.5F, 0xFFFFFF, (1.0F - t) * in);
        }
        glow(s, cx, top, cz, 1.4F, main, 0.4F * in * fade);
    }

    private static void lavaFlood(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                  float in, int seed, int main, int acc) {
        double gy = cy + 0.05D;
        int ilife = (int) life;
        float end = life - ZoneTimings2.FLOOD_END_BEFORE;
        float spread = r * clamp01(a / ZoneTimings2.FLOOD_SPREAD);
        float fade = clamp01((life - a) / 6.0F);
        lavaDisc(s, cx, gy, cz, spread, a, in * fade, seed);
        ringH(s, cx, gy + 0.2D, cz, spread, MAGMA_HOT, 0.8F * in * fade);
        cloudDisc(s, cx, cy + 16.0D, cz, r * 0.8F, a, 0x3A2A26, MAGMA, 0.5F * in * fade, seed);
        // falling volcanic bombs, they land on the server's tick
        int first = Math.max(0, (int) ((a - ZoneTimings2.FLOOD_BOMB_START) / ZoneTimings2.FLOOD_BOMB_EVERY) - 1);
        for (int k = first; k < first + 4; k++) {
            int land = ZoneTimings2.floodBombLandTick(k);
            if (land >= ilife - ZoneTimings2.FLOOD_END_BEFORE) {
                break;
            }
            float t = (a - (land - ZoneTimings2.FLOOD_BOMB_FALL)) / ZoneTimings2.FLOOD_BOMB_FALL;
            ZoneTimings2.floodBomb(k, r, BOMB);
            double bx = cx + BOMB[0];
            double bz = cz + BOMB[1];
            if (t >= 0.0F && t < 1.0F) {
                double y = cy + 14.0D * (1.0F - t * t);
                fireball(s, bx, y, bz, 0.0F, -1.0F, 0.0F, 0.6F, a, MAGMA_HOT, MAGMA, acc, CRUST, in, seed + k, null, 0);
                underBeam(s, bx, y + 3.0D, bz, bx, y, bz, 0.5F, 0x3A2A24, 0.4F * in);
                ringH(s, bx, gy + 0.2D, bz, 1.6F * (1.0F - t * 0.5F), 0xFF3020, 0.6F * in);
            } else if (t >= 1.0F && t < 2.0F) {
                float f = 2.0F - t;
                glow(s, bx, cy + 1.0D, bz, 3.0F * f, MAGMA_HOT, f * in);
                ringH(s, bx, gy + 0.3D, bz, 2.8F * (t - 0.8F), MAGMA, f * in);
                for (int j = 0; j < 4; j++) {
                    float ang = j * TAU / 4.0F + k;
                    cube(s, bx + cos(ang) * (t - 1.0F) * 2.5D, cy + 0.5D + Math.sin((t - 1.0F) * Math.PI) * 2.0D,
                            bz + sin(ang) * (t - 1.0F) * 2.5D, 0.3F, a * 0.3F + j, j, CRUST, f * in);
                }
            }
        }
        // central vent, erupts at the end
        volcano(s, cx, cy, cz, 2.5F * clamp01(a / 20.0F), 2.2F, a, CRUST, MAGMA_HOT, MAGMA, 0x2A2020, in * fade, seed);
        float t = (a - end) / 12.0F;
        if (t >= 0.0F && t < 1.0F) {
            fountain(s, cx, cy, cz, 18.0F * easeOutCubic(clamp01(t * 3.0F)), r * 0.5F, a, MAGMA_HOT, MAGMA, CRUST, in * (1.0F - t),
                    seed);
            flamePillar(s, cx, cy, cz, 16.0F, 2.5F, a, MAGMA_HOT, main, acc, 0x2A2020, in * (1.0F - t), seed);
            ringH(s, cx, gy + 0.4D, cz, r * 1.3F * easeOutCubic(t), MAGMA_HOT, (1.0F - t) * in);
        }
    }

    private static void iceAge(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed,
                               VfxPainter.PointSource points, int main) {
        double gy = cy + 0.05D;
        float freeze = ZoneTimings2.ICE_AGE_FREEZE;
        float shatter = ZoneTimings2.ICE_AGE_SHATTER;
        float fade = clamp01((life - a) / 6.0F);
        float ring = r * clamp01(a / freeze);
        frostGround(s, cx, gy, cz, Math.max(0.5F, ring), a, in * fade, seed);
        ringH(s, cx, gy + 0.15D, cz, ring, 0xFFFFFF, (a < freeze ? 1.0F : 0.4F) * in * fade);
        spikeRing(s, cx, cy, cz, ring, 1.4F, clamp01(a / freeze), 18, ICE_DEEP, 0xFFFFFF, in * fade, seed, true);
        cloudDisc(s, cx, cy + 15.0D, cz, r * 0.8F, a, 0x9FB4C8, ICE, 0.55F * in * fade, seed);
        for (int k = 0; k < 18; k++) {
            float ph = (a / 16.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float d = r * (float) Math.sqrt(rand(seed, k, 3));
            sprite(s, VfxSprite.SNOWFLAKE, cx + cos(ang) * d, cy + 10.0D * (1.0F - ph), cz + sin(ang) * d, 0.25F, a * 0.1F,
                    ICE, in * fade * bump(ph, 0.1F));
        }
        if (a >= freeze && a < shatter + 2.0F && points != null) {
            float g = easeOutCubic(clamp01((a - freeze) / 4.0F));
            for (int i = 0; i < 8; i++) {
                points.point(i, P);
                if (Double.isNaN(P[1])) {
                    break;
                }
                double by = P[1] - 1.0D;
                FormPrims.prism(s, P[0], by - 0.2D, P[2], 2.6F * g, 0.9F, i * 0.7F, 0.0F, 0.0F, ICE_DEEP, ICE, 0.6F * in);
                glow(s, P[0], P[1], P[2], 1.4F, ICE, 0.3F * in);
            }
        }
        float t = (a - freeze) / 8.0F;
        if (t >= 0.0F && t < 1.0F) {
            glow(s, cx, cy + 1.5D, cz, r * (1.0F - t), 0xFFFFFF, (1.0F - t) * in);
        }
        float u = (a - shatter) / (life - shatter);
        if (u >= 0.0F && u < 1.0F) {
            float f = 1.0F - u;
            for (int k = 0; k < 24; k++) {
                float ang = rand(seed, k, 5) * TAU;
                float d = r * (float) Math.sqrt(rand(seed, k, 6)) * (0.4F + u);
                sprite(s, VfxSprite.SHARD, cx + cos(ang) * d, cy + 0.5D + Math.sin(u * Math.PI) * 3.0D * rand(seed, k, 7),
                        cz + sin(ang) * d, 0.35F, a * 0.3F + k, ICE, f * in);
            }
            ringH(s, cx, gy + 0.4D, cz, r * 1.2F * easeOutCubic(u), 0xFFFFFF, f * in);
        }
    }

    private static void sweep(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float a, float in, int seed,
                              float dirX, float dirZ, int main, int acc) {
        float start = ZoneTimings2.SWEEP_START;
        float endT = ZoneTimings2.SWEEP_END;
        float len = ZoneTimings2.sweepLength(sp.range);
        float base = (float) Math.atan2(dirZ, dirX);
        double hy = cy + 1.2D;
        if (a < start) {
            // charging core in front of the caster, the sweep arc is telegraphed on the ground
            float t = a / start;
            double ox = cx + dirX * 1.4D;
            double oz = cz + dirZ * 1.4D;
            orb(s, ox, hy, oz, 0.4F + 0.8F * t, 0xFFFFFF, main, acc, in);
            glow(s, ox, hy, oz, 2.0F + 3.0F * t, main, 0.7F * in);
            for (int k = 0; k <= 8; k++) {
                float ang = base - ZoneTimings2.SWEEP_HALF_ANGLE + 2.0F * ZoneTimings2.SWEEP_HALF_ANGLE * k / 8.0F;
                double x = cx + Math.cos(ang) * len * t;
                double z = cz + Math.sin(ang) * len * t;
                sprite(s, VfxSprite.GLOW, x, cy + 0.1D, z, 0.6F, 0.0F, acc, 0.6F * in);
            }
            return;
        }
        float fade = clamp01((ZoneTimings2.SWEEP_LIFE - a) / (ZoneTimings2.SWEEP_LIFE - endT));
        float ang = base + ZoneTimings2.sweepAngle(a);
        double dx = Math.cos(ang);
        double dz = Math.sin(ang);
        double ox = cx + dx * 1.2D;
        double oz = cz + dz * 1.2D;
        double ex = ox + dx * len;
        double ez = oz + dz * len;
        float w = 2.4F * (a > endT ? fade : 1.0F);
        hotBeam(s, ox, hy, oz, ex, hy, ez, w, 0xFFFFFF, main, in);
        underBeam(s, ox, hy, oz, ex, hy, ez, w * 2.4F, acc, 0.35F * in);
        orb(s, ox, hy, oz, w * 0.9F, 0xFFFFFF, main, acc, in);
        glow(s, ex, hy, ez, w * 3.0F, main, in);
        for (int k = 1; k <= 4; k++) {
            double f = k / 5.0D;
            glow(s, ox + (ex - ox) * f, hy, oz + (ez - oz) * f, w * 2.2F, main, 0.45F * in);
        }
        // scorched trail: the arc already swept glows on the ground
        float from = ZoneTimings2.sweepAngle(start);
        float to = ZoneTimings2.sweepAngle(Math.min(a, endT));
        int n = 14;
        for (int k = 0; k <= n; k++) {
            float g = base + from + (to - from) * k / n;
            for (int j = 1; j <= 4; j++) {
                double d = len * j / 4.0D;
                flat(s, VfxSprite.CRACK, cx + Math.cos(g) * d, cy + 0.06D, cz + Math.sin(g) * d, 1.4F, k * 3 + j, main,
                        0.6F * in * fade, ADD);
            }
        }
        for (int k = 0; k < 6; k++) {
            float ph = ((a + k * 3.0F) % 8.0F) / 8.0F;
            double d = len * rand(seed, k + (int) (a / 8.0F), 1);
            double x = ox + dx * d;
            double z = oz + dz * d;
            streak(s, x, hy, z, x + srand(seed, k, 2) * 2.0D, hy + ph * 2.5D, z + srand(seed, k, 3) * 2.0D, 0.08F, 0.0F, acc,
                    (1.0F - ph) * in);
        }
    }

    private static void cathedral(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed,
                                  VfxPainter.PointSource points, int main, int acc) {
        double gy = cy + 0.05D;
        float fade = clamp01((life - a) / 8.0F);
        float shatter = ZoneTimings2.CATHEDRAL_SHATTER;
        rune(s, cx, gy + 0.02D, cz, r, a * 0.01F, main, acc, 0.5F * in * fade);
        for (int k = 0; k < ZoneTimings2.CATHEDRAL_RINGS.length; k++) {
            float at = ZoneTimings2.CATHEDRAL_RINGS[k];
            float g = easeOutCubic(clamp01((a - at) / 4.0F));
            if (g <= 0.0F) {
                continue;
            }
            float rr = r * ZoneTimings2.cathedralRing(k);
            int n = 6 + k * 4;
            float h = (4.5F - k * 1.0F) * g * (a < shatter ? 1.0F : 1.0F - clamp01((a - shatter) / 4.0F));
            for (int j = 0; j < n; j++) {
                float ang = j * TAU / n + k * 0.4F;
                FormPrims.prism(s, cx + cos(ang) * rr, cy, cz + sin(ang) * rr, h * (0.8F + 0.4F * rand(seed, j, k)), 0.55F,
                        ang, -cos(ang) * 0.15F, -sin(ang) * 0.15F, k % 2 == 0 ? main : acc, 0xFFFFFF, 0.9F * in * fade);
            }
            float t = (a - at) / 8.0F;
            if (t >= 0.0F && t < 1.0F) {
                ringH(s, cx, gy + 0.2D, cz, rr, 0xFFFFFF, (1.0F - t) * in);
            }
        }
        // central spire
        float cg = easeOutCubic(clamp01((a - 16.0F) / 6.0F)) * (a < shatter ? 1.0F : 1.0F - clamp01((a - shatter) / 4.0F));
        FormPrims.prism(s, cx, cy, cz, 9.0F * cg, 1.4F, a * 0.01F, 0.0F, 0.0F, main, 0xFFFFFF, in * fade);
        glow(s, cx, cy + 8.0D * cg, cz, 2.5F * cg, 0xFFFFFF, 0.8F * in);
        if (a >= ZoneTimings2.CATHEDRAL_CAGE && a < shatter + 2.0F && points != null) {
            float flash = 1.0F - ((a - ZoneTimings2.CATHEDRAL_CAGE) % 10.0F) / 10.0F;
            for (int i = 0; i < 8; i++) {
                points.point(i, P);
                if (Double.isNaN(P[1])) {
                    break;
                }
                double by = P[1] - 1.0D;
                for (int k = 0; k < 4; k++) {
                    float ang = k * TAU / 4.0F + i;
                    FormPrims.prism(s, P[0] + cos(ang) * 0.8D, by - 0.1D, P[2] + sin(ang) * 0.8D, 2.4F, 0.25F, ang,
                            -cos(ang) * 0.3F, -sin(ang) * 0.3F, main, 0xFFFFFF, 0.8F * in);
                }
                // refracted beams from the central spire
                hotBeam(s, cx, cy + 7.0D * cg, cz, P[0], P[1], P[2], 0.12F, 0xFFFFFF, i % 2 == 0 ? main : acc, flash * in);
            }
        }
        float u = (a - shatter) / Math.max(1.0F, life - shatter);
        if (u >= 0.0F && u < 1.0F) {
            float f = 1.0F - u;
            glow(s, cx, cy + 3.0D, cz, r * 1.2F * f, 0xFFFFFF, f * in);
            for (int k = 0; k < 28; k++) {
                float ang = rand(seed, k, 5) * TAU;
                float d = r * (0.2F + 1.1F * u) * rand(seed, k, 6);
                sprite(s, VfxSprite.SHARD, cx + cos(ang) * d, cy + 1.0D + Math.sin(u * Math.PI) * 5.0D * rand(seed, k, 7),
                        cz + sin(ang) * d, 0.4F, a * 0.4F + k, k % 2 == 0 ? main : acc, f * in);
            }
            ringH(s, cx, gy + 0.5D, cz, r * 1.3F * easeOutCubic(u), 0xFFFFFF, f * in);
        }
    }

    private static void legion(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed,
                               VfxPainter.PointSource points, int main, int acc) {
        double gy = cy + 0.05D;
        float end = life - ZoneTimings2.LEGION_END_BEFORE;
        float fade = clamp01(a / 6.0F) * clamp01((life - a) / 6.0F);
        rune(s, cx, gy + 0.03D, cz, r * 0.5F, a * 0.03F, main, acc, 0.5F * in * fade);
        ringH(s, cx, gy + 0.05D, cz, r, main, 0.35F * in * fade);
        // the legion circles above the caster
        int n = 14;
        for (int k = 0; k < n; k++) {
            float ang = a * 0.09F + k * TAU / n;
            float rr = 2.5F + 1.2F * sin(a * 0.05F + k);
            double x = cx + cos(ang) * rr;
            double y = cy + 3.2D + 0.6D * sin(a * 0.2F + k * 1.3F);
            double z = cz + sin(ang) * rr;
            wisp(s, x, y, z, ang + 1.57F, a, k % 3 == 0 ? acc : main, in * fade);
        }
        // dives (visual: the nearest creatures in turn)
        if (a >= ZoneTimings2.LEGION_START && a < end && points != null) {
            for (int j = 0; j < 3; j++) {
                float local = (a - ZoneTimings2.LEGION_START) - j * ZoneTimings2.LEGION_EVERY;
                if (local < 0.0F) {
                    continue;
                }
                int dive = (int) (local / ZoneTimings2.LEGION_EVERY);
                float t = (local % ZoneTimings2.LEGION_EVERY) / ZoneTimings2.LEGION_EVERY;
                int count = 0;
                for (int i = 0; i < 8 && points != null; i++) {
                    points.point(i, P);
                    if (Double.isNaN(P[1])) {
                        break;
                    }
                    count++;
                }
                if (count == 0) {
                    break;
                }
                points.point((dive + j) % count, P);
                float ang = (dive + j) * 2.4F;
                double sx = cx + cos(ang) * 2.5D;
                double sy = cy + 3.2D;
                double sz = cz + sin(ang) * 2.5D;
                double x = sx + (P[0] - sx) * t;
                double y = sy + (P[1] - sy) * t + Math.sin(t * Math.PI) * 1.5D;
                double z = sz + (P[2] - sz) * t;
                streak(s, sx + (P[0] - sx) * Math.max(0.0F, t - 0.3F), sy + (P[1] - sy) * Math.max(0.0F, t - 0.3F) + 0.8D, sz
                        + (P[2] - sz) * Math.max(0.0F, t - 0.3F), x, y, z, 0.05F, 0.3F, main, in);
                wisp(s, x, y, z, ang, a, main, in);
                if (t > 0.8F) {
                    glow(s, P[0], P[1], P[2], 1.4F, main, in);
                }
            }
        }
        float t = (a - end) / ZoneTimings2.LEGION_END_BEFORE;
        if (t >= 0.0F && t < 1.0F) {
            float f = 1.0F - t;
            glow(s, cx, cy + 1.5D, cz, r * 0.7F * f, main, f * in);
            ringH(s, cx, gy + 0.3D, cz, r * easeOutCubic(t), main, f * in);
            ringH(s, cx, gy + 1.3D, cz, r * 0.9F * easeOutCubic(t), acc, f * in);
            for (int k = 0; k < 16; k++) {
                float ang = k * TAU / 16.0F;
                double d = r * easeOutCubic(t);
                wisp(s, cx + cos(ang) * d, cy + 1.0D + t * 2.0D, cz + sin(ang) * d, ang, a, main, f * in);
            }
        }
    }

    /** A small ghostly wisp: bright head + fading tail. */
    private static void wisp(VfxSink s, double x, double y, double z, float heading, float a, int rgb, float in) {
        glow(s, x, y, z, 1.2F, rgb, 0.8F * in);
        sprite(s, VfxSprite.GLOW, x, y, z, 0.45F, 0.0F, 0xFFFFFF, in);
        sprite(s, VfxSprite.SKULL, x, y + 0.05D, z, 0.35F, 0.0F, rgb, 0.8F * in);
        double tx = x - Math.cos(heading) * 1.4D;
        double tz = z - Math.sin(heading) * 1.4D;
        streak(s, tx, y - 0.15D + 0.1D * sin(a * 0.6F), tz, x, y, z, 0.03F, 0.35F, rgb, 0.8F * in);
    }
}
