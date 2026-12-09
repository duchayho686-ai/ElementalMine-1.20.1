package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.ZoneTimings4;

import static com.placeholder.modid.elementalbg.client.vfx.FormPrims.*;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.TAU;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeIn;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOutCubic;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.beam;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.converge;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.debris;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.facing;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.flat;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.glow;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.hotBeam;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.orb;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringH;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringN;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.rune;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sprite;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.streak;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.underBeam;

/**
 * 0.13.0 batch 4 shapes (Void, Spectrum, Space, Reaper, Chaos, Aurora, Explosion, Illusion, Acid, Angel,
 * Slime, Technology, Creation, Solar). Pure Java like the rest of the painter; timings come from
 * {@link ZoneTimings4}, shared with the server. The {@code points} source depends on the shape (set by the
 * client adapter): nearby creature body centres for target-reading zones (index &ge; 1000 = the zone's
 * pseudo-random point of tick {@code index - 1000}), mine positions for the minefield (NaN = gone), or the
 * zone's random points for chaos.
 */
public final class Batch4Forms {
    private static final double[] P = new double[3];
    /** Index offset that asks a target point source for the zone's random point of a tick instead. */
    public static final int RANDOM_POINT = 1000;

    private static final int VOID_DARK = 0x0B0414;
    private static final int VOID_MAIN = 0x7A3CFF;
    private static final int VOID_EDGE = 0xE0C8FF;
    private static final int[] RAINBOW = {0xFF3B3B, 0xFF9A2E, 0xFFE83B, 0x4CFF5A, 0x3BC8FF, 0x4B5CFF, 0xB04BFF};
    private static final int SPACE_DEEP = 0x080826;
    private static final int STARLIGHT = 0xCFE0FF;
    private static final int NEBULA = 0x7A5CFF;
    private static final int NEBULA_PINK = 0xFF7AD9;
    private static final int DEATH = 0x140A10;
    private static final int SOUL = 0x7CFFC4;
    private static final int BLOOD = 0xC0122E;
    private static final int[] CHAOS = {0xFF2E63, 0x9B5DE5, 0x00F5D4, 0xFEE440, 0xF15BB5};
    private static final int AURORA_G = 0x5CFFB0;
    private static final int AURORA_V = 0xB46CFF;
    private static final int AURORA_B = 0x5CC8FF;
    private static final int FIRE = 0xFF6A1A;
    private static final int FIRE_HOT = 0xFFE08A;
    private static final int SMOKE = 0x3A3430;
    private static final int METAL = 0x5A6068;
    private static final int WARN = 0xFF2A1A;
    private static final int RADIATION = 0xC8FF3A;
    private static final int MIRROR = 0xD6ECFF;
    private static final int ILLUSION = 0xFF8AF0;
    private static final int ACID = 0x9BE22B;
    private static final int ACID_DARK = 0x2E5A0A;
    private static final int SLIME = 0x5CE65C;
    private static final int SLIME_LIGHT = 0xC8FFB8;
    private static final int HOLY = 0xFFF2B0;
    private static final int HOLY_GOLD = 0xFFD36A;
    private static final int TECH = 0x3BE8FF;
    private static final int TECH_RED = 0xFF3348;
    private static final int STONE = 0xD8C9A8;
    private static final int GOLD = 0xFFC94A;
    private static final int SOLAR = 0xFFB020;
    private static final int SOLAR_HOT = 0xFFF6C8;
    private static final int SOLAR_RED = 0xFF4A12;

    private Batch4Forms() {
    }

    private static float fade(float a, float life, float in, float out) {
        return clamp01(a / in) * clamp01((life - a) / out);
    }

    /** Number of valid leading points (stops at the first NaN, max 8). */
    private static int count(VfxPainter.PointSource points) {
        if (points == null) {
            return 0;
        }
        int n = 0;
        while (n < 8) {
            points.point(n, P);
            if (Double.isNaN(P[0])) {
                break;
            }
            n++;
        }
        return n;
    }

    /** @return true if the shape is one of batch 4's and was drawn. */
    static boolean zone(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float a, float life,
                        float r, float in, int seed, VfxPainter.PointSource points, float dirX, float dirZ) {
        switch (sp.shape) {
            case NULL_FIELD -> nullField(s, st, cx, cy, cz, a, life, r, in, seed);
            case VOID_RIFT -> voidRift(s, st, sp, cx, cy, cz, a, life, r, in, seed, dirX, dirZ);
            case VOID_GATE -> voidGate(s, cx, cy, cz, a, life, in, seed, dirX, dirZ);
            case VOID_ERASURE -> voidErasure(s, st, cx, cy, cz, a, life, r, in, seed);
            case RAINBOW_FAN -> rainbowFan(s, sp, cx, cy, cz, a, life, in, dirX, dirZ);
            case SPECTRUM_CASCADE -> spectrumCascade(s, st, cx, cy, cz, a, life, r, in, seed);
            case SPACE_SLASH -> spaceSlash(s, st, cx, cy, cz, a, life, r, in, seed, dirX, dirZ);
            case SINGULARITY -> singularity(s, st, cx, cy, cz, a, life, r, in, seed);
            case DEATH_MARK -> deathMark(s, cx, cy, cz, a, life, r, in, seed, points);
            case SCYTHE_SPIN -> scytheSpin(s, cx, cy, cz, a, life, r, in, seed);
            case GRIM_REAPER -> grimReaper(s, st, cx, cy, cz, a, life, r, in, seed, dirX, dirZ);
            case CHAOS_FIELD -> chaosField(s, cx, cy, cz, a, life, r, in, seed, points);
            case CHAOS_RAIN -> chaosRain(s, st, cx, cy, cz, a, life, r, in, seed, points);
            case AURORA_RIBBON -> auroraRibbon(s, cx, cy, cz, a, life, r, in, seed, false);
            case AURORA_CURTAIN -> auroraRibbon(s, cx, cy, cz, a, life, r, in, seed, true);
            case TIMED_BOMB -> timedBomb(s, st, cx, cy, cz, a, life, r, in, seed);
            case MINEFIELD -> minefield(s, cx, cy, cz, a, life, r, in, points);
            case NUKE -> nuke(s, st, cx, cy, cz, a, life, r, in, seed);
            case MIRROR_MAZE -> mirrorMaze(s, cx, cy, cz, a, life, r, in, seed, points);
            case GOO_POOL -> gooPool(s, st, cx, cy, cz, a, life, r, in, seed);
            case ACID_DELUGE -> acidDeluge(s, cx, cy, cz, a, life, r, in, seed);
            case BOUNCE_DOME -> {
                float f = fade(a, life, 5.0F, 10.0F);
                float wob = 1.0F + 0.05F * sin(a * 0.5F);
                bubbleDome(s, cx, cy, cz, r * wob, a, SLIME, SLIME_LIGHT, 0.75F * in * f);
                ringH(s, cx, cy + 0.08D, cz, r * wob, SLIME, 0.6F * in * f);
                flat(s, VfxSprite.GLOW, cx, cy + 0.04D, cz, r, 0.0F, 0x1E5A2A, 0.25F * in * f, ALPHA);
            }
            case GIANT_SLIME -> giantSlime(s, st, cx, cy, cz, a, life, r, in, seed);
            case PURIFY -> purify(s, cx, cy, cz, a, life, r, in, seed, points);
            case HEAVEN_PILLAR -> heavenPillar(s, st, cx, cy, cz, a, life, r, in, seed);
            case MISSILE_SALVO -> missileSalvo(s, st, cx, cy, cz, a, life, r, in, seed, points);
            case ORBITAL_ARRAY -> orbitalArray(s, st, cx, cy, cz, a, life, r, in, seed, points);
            case TURRET -> turret(s, cx, cy, cz, a, life, r, in, points);
            case FORTRESS -> fortress(s, st, cx, cy, cz, a, life, r, in, seed, points);
            case CORONA -> corona(s, cx, cy, cz, a, life, r, in, seed);
            case ARTIFICIAL_SUN -> artificialSun(s, st, cx, cy, cz, a, life, r, in, seed);
            default -> {
                return false;
            }
        }
        return true;
    }

    // ================================================================== Void

    private static void nullField(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                  float in, int seed) {
        float f = fade(a, life, 6.0F, 10.0F);
        double gy = cy + 0.05D;
        flat(s, VfxSprite.GLOW, cx, gy, cz, r * 1.05F, 0.0F, VOID_DARK, 0.55F * in * f, ALPHA);
        rune(s, cx, gy + 0.03D, cz, r, -a * 0.02F, VOID_MAIN, VOID_EDGE, 0.5F * in * f);
        double oy = cy + 1.0D;
        // three slow great circles: the edge of the null sphere
        for (int k = 0; k < 3; k++) {
            float ang = k * TAU / 3.0F + a * 0.01F;
            ringN(s, cx, oy, cz, cos(ang), 0.45F, sin(ang), r * 0.8F, a * 0.02F, VOID_MAIN, 0.28F * in * f);
        }
        ringH(s, cx, gy + 0.1D, cz, r, VOID_EDGE, 0.7F * in * f);
        float pulse = ((a + 5.0F) % 10.0F) / 10.0F;
        ringH(s, cx, gy + 0.15D, cz, r * (1.0F - pulse), VOID_MAIN, 0.6F * in * f * pulse);
        for (int k = 0; k < 12; k++) {
            // motes of nothing drifting inward
            float ph = (a / 30.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU + ph;
            float d = r * (1.0F - ph);
            sprite(s, VfxSprite.SHARD, cx + cos(ang) * d, oy + srand(seed, k, 3) * 1.2D, cz + sin(ang) * d, 0.18F, a * 0.1F,
                    VOID_EDGE, in * f * bump(ph, 0.4F));
        }
        glow(s, cx, oy, cz, 1.2F, VOID_MAIN, 0.35F * in * f);
    }

    private static void voidRift(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float a, float life,
                                 float r, float in, int seed, float dirX, float dirZ) {
        float len = Math.max(10.0F, sp.range);
        float open = easeOutCubic(clamp01(a / ZoneTimings4.RIFT_OPEN));
        float close = clamp01((life - a) / 6.0F);
        float f = open * close;
        double ax = cx + dirX * 2.0D;
        double az = cz + dirZ * 2.0D;
        double y = cy + 1.0D;
        double bx = ax + dirX * len * open;
        double bz = az + dirZ * len * open;
        float w = (0.9F + 0.15F * sin(a * 0.7F)) * f;
        underBeam(s, ax, y, az, bx, y, bz, w * 1.6F, VOID_DARK, 0.9F * in);
        hotBeam(s, ax, y, az, bx, y, bz, w * 0.35F, VOID_EDGE, VOID_MAIN, in);
        beam(s, ax, y, az, bx, y, bz, w * 2.2F, VOID_MAIN, 0.25F * in);
        float sx = -dirZ;
        float sz = dirX;
        for (int k = 0; k < 14; k++) {
            // jagged lips of the tear, and matter pulled into it
            float u = rand(seed, k, 1);
            double px = ax + (bx - ax) * u;
            double pz = az + (bz - az) * u;
            float side = srand(seed, k, 2) > 0 ? 1.0F : -1.0F;
            float ph = (a / 14.0F + rand(seed, k, 3)) % 1.0F;
            float d = 1.0F + 3.5F * (1.0F - ph);
            streak(s, px + sx * side * d, y + srand(seed, k, 4) * 1.5D * (1.0F - ph), pz + sz * side * d,
                    px + sx * side * (d - 0.8F), y, pz + sz * side * (d - 0.8F), 0.1F, 0.02F, VOID_EDGE, in * f * bump(ph, 0.3F));
        }
        flat(s, VfxSprite.CRACK, (ax + bx) * 0.5D, cy + 0.04D, (az + bz) * 0.5D, len * 0.5F * open, (float) Math.atan2(dirZ, dirX),
                VOID_MAIN, 0.4F * in * f, ADD);
        if (life - a < 6.0F) {
            float t = 1.0F - (life - a) / 6.0F;
            hotBeam(s, ax, y, az, bx, y, bz, 0.8F * (1.0F - t), 0xFFFFFF, VOID_MAIN, in);
        }
    }

    private static void voidGate(VfxSink s, double cx, double cy, double cz, float a, float life, float in, int seed,
                                 float dirX, float dirZ) {
        float f = easeOutCubic(clamp01(a / 8.0F)) * clamp01((life - a) / 12.0F);
        double y = cy + 1.1D;
        float size = 1.9F * f;
        facing(s, VfxSprite.GLOW, cx, y, cz, dirX, 0.0F, dirZ, size * 1.25F, 0.0F, VOID_DARK, 0.85F * in, ALPHA);
        facing(s, VfxSprite.SPIRAL, cx, y, cz, dirX, 0.0F, dirZ, size, a * 0.15F, VOID_MAIN, 0.8F * in, ADD);
        facing(s, VfxSprite.SPIRAL, cx, y, cz, dirX, 0.0F, dirZ, size * 0.7F, -a * 0.22F, VOID_EDGE, 0.5F * in, ADD);
        ringN(s, cx, y, cz, dirX, 0.0F, dirZ, size, a * 0.05F, VOID_EDGE, 0.9F * in);
        ringN(s, cx, y, cz, dirX, 0.0F, dirZ, size * 1.15F, -a * 0.03F, VOID_MAIN, 0.5F * in);
        rune(s, cx, cy + 0.04D, cz, 1.4F * f, a * 0.03F, VOID_MAIN, VOID_EDGE, 0.4F * in);
        for (int k = 0; k < 8; k++) {
            float ph = (a / 20.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU + a * 0.05F;
            float d = size * (1.6F - ph);
            double px = cx - dirZ * cos(ang) * d;
            double pz = cz + dirX * cos(ang) * d;
            sprite(s, VfxSprite.SHARD, px, y + sin(ang) * d, pz, 0.14F, a * 0.1F, VOID_EDGE, in * f * bump(ph, 0.3F));
        }
    }

    private static void voidErasure(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                    float in, int seed) {
        float at = ZoneTimings4.ERASURE_AT;
        double gy = cy + 0.05D;
        double oy = cy + 1.5D;
        if (a < at) {
            float p = easeOutCubic(a / at);
            flat(s, VfxSprite.GLOW, cx, gy, cz, r * 1.2F * p, 0.0F, VOID_DARK, 0.6F * in, ALPHA);
            rune(s, cx, gy + 0.03D, cz, r * 1.2F, a * 0.02F, VOID_MAIN, VOID_EDGE, 0.55F * in * p);
            for (int k = 0; k < 5; k++) {
                float ang = k * TAU / 5.0F + a * 0.02F;
                ringN(s, cx, oy, cz, cos(ang), 0.3F + 0.2F * k, sin(ang), r * p, a * 0.03F, k % 2 == 0 ? VOID_MAIN : VOID_EDGE,
                        0.45F * in);
            }
            ringedOrb(s, cx, oy, cz, 0.6F + 1.4F * p, a, VOID_EDGE, VOID_MAIN, 0xFFFFFF, VOID_DARK, in, true);
            converge(s, st, seed, cx, oy, cz, 16, r * 1.4F, a, 16.0F, 0.2F, in);
            if (at - a < 6.0F) {
                glow(s, cx, oy, cz, r * 0.5F * (1.0F - (at - a) / 6.0F), VOID_EDGE, 0.5F * in);
            }
        } else {
            float t = (a - at) / (life - at);
            float e = easeOutCubic(t);
            glow(s, cx, oy, cz, r * (1.6F - e), 0xFFFFFF, in * (1.0F - t) * (1.0F - t));
            ringH(s, cx, gy + 0.2D, cz, r * (0.4F + 1.2F * e), VOID_EDGE, in * (1.0F - t));
            ringH(s, cx, gy + 0.4D, cz, r * (0.2F + 0.9F * e), VOID_MAIN, in * (1.0F - t));
            ringN(s, cx, oy, cz, 0.0F, 0.0F, 1.0F, r * (0.5F + e), 0.0F, VOID_MAIN, 0.7F * in * (1.0F - t));
            flat(s, VfxSprite.CRACK, cx, gy + 0.02D, cz, r * 0.8F, seed * 0.2F, VOID_DARK, 0.8F * in * (1.0F - t * 0.5F), ALPHA);
            flat(s, VfxSprite.CRACK, cx, gy + 0.04D, cz, r * 0.6F, seed * 0.2F + 1.1F, VOID_MAIN, 0.6F * in * (1.0F - t), ADD);
            debris(s, st, seed, cx, gy, cz, 18, a - at, t, 0.6F, 0.35F, 1.0F, in * (1.0F - t));
        }
    }

    // ================================================================== Spectrum

    private static void rainbowFan(VfxSink s, VfxSpec sp, double cx, double cy, double cz, float a, float life, float in,
                                   float dirX, float dirZ) {
        float grow = easeOutCubic(clamp01(a / 4.0F));
        float f = clamp01((life - a) / 6.0F);
        float len = Math.max(12.0F, sp.range) * grow;
        double oy = cy + 1.3D;
        float flash = (a % 4.0F) < 1.5F ? 1.0F : 0.75F;
        for (int i = 0; i < ZoneTimings4.FAN_BEAMS; i++) {
            float ang = (float) ZoneTimings4.fanAngle(i, a);
            float c = cos(ang);
            float sn = sin(ang);
            float dx = dirX * c - dirZ * sn;
            float dz = dirZ * c + dirX * sn;
            double ex = cx + dx * len;
            double ez = cz + dz * len;
            hotBeam(s, cx + dx * 0.6D, oy, cz + dz * 0.6D, ex, oy, ez, 0.28F * flash, 0xFFFFFF, RAINBOW[i], in * f);
            beam(s, cx, oy, cz, ex, oy, ez, 0.7F, RAINBOW[i], 0.25F * in * f);
            glow(s, ex, oy, ez, 0.7F, RAINBOW[i], 0.6F * in * f * grow);
        }
        sprite(s, VfxSprite.TRIANGLE, cx + dirX * 0.7D, oy, cz + dirZ * 0.7D, 0.7F, a * 0.2F, 0xFFFFFF, 0.9F * in * f);
        glow(s, cx + dirX * 0.7D, oy, cz + dirZ * 0.7D, 1.4F, 0xFFFFFF, 0.6F * in * f);
    }

    private static void spectrumCascade(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                        float in, int seed) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 8.0F, 10.0F);
        rune(s, cx, gy + 0.03D, cz, r, a * 0.015F, RAINBOW[(int) (a / 6.0F) % 7], 0xFFFFFF, 0.5F * in * f);
        ringH(s, cx, gy + 0.08D, cz, r * 0.55F, 0xFFFFFF, 0.35F * in * f);
        float fin = ZoneTimings4.CASCADE_FINAL;
        for (int i = 0; i < ZoneTimings4.FAN_BEAMS; i++) {
            float land = ZoneTimings4.CASCADE_START + i * ZoneTimings4.CASCADE_EVERY;
            float ang = i * TAU / ZoneTimings4.FAN_BEAMS;
            double px = cx + cos(ang) * r * 0.55D;
            double pz = cz + sin(ang) * r * 0.55D;
            int col = RAINBOW[i];
            if (a < land) {
                float w = clamp01(1.0F - (land - a) / 10.0F);
                reticle(s, px, gy + 0.06D, pz, r * 0.45F, a, col, 0xFFFFFF, 0.7F * in * w);
            } else if (a < fin - 8.0F) {
                float t = clamp01((a - land) / 12.0F);
                lightPillar(s, px, gy, pz, 34.0F, 1.6F + 1.4F * (1.0F - t), a, 0xFFFFFF, col, in * (1.0F - 0.6F * t));
                ringH(s, px, gy + 0.1D, pz, r * 0.45F * (0.3F + 0.9F * easeOutCubic(t)), col, in * (1.0F - t));
                flat(s, VfxSprite.GLOW, px, gy + 0.03D, pz, r * 0.3F, 0.0F, col, 0.4F * in, ADD);
            } else if (a <= fin) {
                // the seven beams lean in and meet over the centre
                float t = clamp01((a - (fin - 8.0F)) / 8.0F);
                double tx = px + (cx - px) * easeIn(t);
                double tz = pz + (cz - pz) * easeIn(t);
                hotBeam(s, px, gy + 30.0D, pz, tx, gy, tz, 1.0F + t, 0xFFFFFF, col, in);
            }
        }
        if (a >= fin) {
            float t = (a - fin) / Math.max(1.0F, life - fin);
            float e = easeOutCubic(t);
            glow(s, cx, cy + 1.5D, cz, r * (1.2F - 0.6F * e), 0xFFFFFF, in * (1.0F - t));
            for (int i = 0; i < 7; i++) {
                ringH(s, cx, gy + 0.1D + i * 0.15D, cz, r * (0.2F + (1.1F - i * 0.06F) * e), RAINBOW[i], in * (1.0F - t));
            }
            debris(s, st, seed, cx, gy, cz, 16, a - fin, t, 0.5F, 0.3F, 1.0F, in * (1.0F - t));
        }
    }

    // ================================================================== Space

    private static void spaceSlash(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                   float in, int seed, float dirX, float dirZ) {
        float yaw = (float) Math.atan2(dirZ, dirX);
        double gy = cy + 0.05D;
        int at = ZoneTimings4.SLASH_AT;
        if (a < at + 8) {
            // the swing: a giant crescent sweeping across the front
            float t = clamp01(a / (at + 8.0F));
            float sweep = easeOutCubic(clamp01(a / at));
            double mx = cx + dirX * r * 0.45D;
            double mz = cz + dirZ * r * 0.45D;
            flat(s, VfxSprite.CRESCENT, mx, cy + 1.0D, mz, r * (0.45F + 0.35F * sweep), yaw - 1.6F + 1.6F * sweep, STARLIGHT,
                    0.55F * in * (1.0F - t * t), ADD);
            flat(s, VfxSprite.CRESCENT, mx, cy + 1.05D, mz, r * (0.4F + 0.35F * sweep), yaw - 1.5F + 1.6F * sweep, NEBULA,
                    0.6F * in * (1.0F - t), ADD);
        }
        if (a < at) {
            return;
        }
        float open = easeOutCubic(clamp01((a - at) / 5.0F));
        float f = open * clamp01((life - a) / 6.0F);
        double mx = cx + dirX * r * 0.6D;
        double mz = cz + dirZ * r * 0.6D;
        double y = cy + 1.0D;
        float sx = -dirZ * r * 0.85F;
        float sz = dirX * r * 0.85F;
        double ax = mx - sx;
        double az = mz - sz;
        double bx = mx + sx;
        double bz = mz + sz;
        float w = (0.8F + 0.2F * sin(a * 0.6F)) * f;
        underBeam(s, ax, y, az, bx, y, bz, w * 1.8F, SPACE_DEEP, 0.95F * in);
        hotBeam(s, ax, y + 0.05D, az, bx, y + 0.05D, bz, w * 0.3F, STARLIGHT, NEBULA, in);
        beam(s, ax, y, az, bx, y, bz, w * 2.6F, NEBULA_PINK, 0.2F * in);
        for (int k = 0; k < 12; k++) {
            // stars seen through the tear
            float u = rand(seed, k, 1);
            float tw = 0.5F + 0.5F * sin(a * 0.4F + k * 2.0F);
            sprite(s, VfxSprite.STAR, ax + (bx - ax) * u, y + srand(seed, k, 2) * 0.4D * f, az + (bz - az) * u,
                    0.22F * f, a * 0.05F, STARLIGHT, in * tw);
        }
        for (int k = 0; k < 10; k++) {
            float ph = (a / 16.0F + rand(seed, k, 3)) % 1.0F;
            float u = rand(seed, k, 4);
            float side = k % 2 == 0 ? 1.0F : -1.0F;
            float d = r * 0.7F * (1.0F - ph);
            double px = ax + (bx - ax) * u + dirX * side * d;
            double pz = az + (bz - az) * u + dirZ * side * d;
            streak(s, px, y, pz, px - dirX * side * 0.7D, y, pz - dirZ * side * 0.7D, 0.1F, 0.02F, NEBULA, in * f * bump(ph, 0.3F));
        }
        flat(s, VfxSprite.CRACK, mx, gy + 0.03D, mz, r * 0.8F, yaw + 1.57F, NEBULA, 0.45F * in * f, ADD);
    }

    private static void singularity(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                    float in, int seed) {
        float bt = ZoneTimings4.SINGULARITY_BLAST;
        double gy = cy + 0.05D;
        double oy = cy + 2.5D;
        if (a < bt) {
            float p = a / bt;
            float g = easeOutCubic(clamp01(a / 12.0F));
            gravityCircle(s, cx, gy, cz, r * 1.4F * g, a, NEBULA, STARLIGHT, SPACE_DEEP, 0.4F * in, false);
            galaxy(s, cx, oy, cz, r * (0.5F + 0.25F * p) * g, a * (1.0F + 2.0F * p), STARLIGHT, NEBULA, NEBULA_PINK, 0.8F * in, seed);
            ringedOrb(s, cx, oy, cz, (0.8F + 1.8F * p) * g, a, STARLIGHT, NEBULA, NEBULA_PINK, SPACE_DEEP, in, true);
            ringN(s, cx, oy, cz, 0.3F, 1.0F, 0.2F, (1.6F + 2.2F * p) * g, a * 0.2F, NEBULA_PINK, 0.6F * in);
            for (int k = 0; k < 16; k++) {
                float ph = (a / (18.0F - 8.0F * p) + rand(seed, k, 1)) % 1.0F;
                float ang = rand(seed, k, 2) * TAU + ph * 5.0F;
                float d = r * 2.0F * (1.0F - ph);
                double x = cx + cos(ang) * d;
                double z = cz + sin(ang) * d;
                double y = oy + srand(seed, k, 3) * 3.0D * (1.0F - ph);
                streak(s, x, y, z, x + cos(ang + 1.4F) * 0.9D, y, z + sin(ang + 1.4F) * 0.9D, 0.1F, 0.0F,
                        k % 3 == 0 ? NEBULA_PINK : STARLIGHT, in * bump(ph, 0.25F));
            }
            if (bt - a < 8.0F) {
                float q = 1.0F - (bt - a) / 8.0F;
                glow(s, cx, oy, cz, 1.0F + 3.0F * q, STARLIGHT, in * q);
            }
        } else {
            float t = (a - bt) / Math.max(1.0F, life - bt);
            float e = easeOutCubic(t);
            glow(s, cx, oy, cz, r * (1.5F - 0.8F * e), 0xFFFFFF, in * (1.0F - t));
            ringH(s, cx, gy + 0.2D, cz, r * (0.3F + 1.3F * e), NEBULA_PINK, in * (1.0F - t));
            ringH(s, cx, gy + 0.5D, cz, r * (0.2F + 1.0F * e), STARLIGHT, in * (1.0F - t));
            ringN(s, cx, oy, cz, 0.0F, 0.0F, 1.0F, r * (0.4F + 1.2F * e), 0.0F, NEBULA, 0.8F * in * (1.0F - t));
            ringN(s, cx, oy, cz, 1.0F, 0.0F, 0.0F, r * (0.4F + 1.2F * e), 0.0F, NEBULA, 0.8F * in * (1.0F - t));
            debris(s, st, seed, cx, gy, cz, 22, a - bt, t, 0.7F, 0.35F, 1.2F, in * (1.0F - t));
        }
    }

    // ================================================================== Reaper

    private static void deathMark(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed,
                                  VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 4.0F, 8.0F);
        float grow = easeOutCubic(clamp01(a / ZoneTimings4.MARK_AT));
        flat(s, VfxSprite.GLOW, cx, gy, cz, r * grow, 0.0F, DEATH, 0.5F * in * f, ALPHA);
        rune(s, cx, gy + 0.03D, cz, r * grow, a * 0.02F, BLOOD, SOUL, 0.55F * in * f);
        flat(s, VfxSprite.SKULL, cx, gy + 0.05D, cz, r * 0.45F * grow, 0.0F, BLOOD, 0.4F * in * f, ADD);
        int n = count(points);
        float reap = ZoneTimings4.MARK_REAP;
        for (int i = 0; i < n; i++) {
            points.point(i, P);
            double dx = P[0] - cx;
            double dz = P[2] - cz;
            if (dx * dx + dz * dz > r * r * 1.4D) {
                continue;
            }
            if (a >= ZoneTimings4.MARK_AT && a < reap) {
                float beat = 0.7F + 0.3F * sin(a * (0.3F + 0.5F * (a / reap)));
                sprite(s, VfxSprite.SKULL, P[0], P[1] + 1.6D, P[2], 0.6F * beat, 0.0F, BLOOD, in);
                glow(s, P[0], P[1] + 1.6D, P[2], 0.9F, BLOOD, 0.4F * in * beat);
                ringH(s, P[0], gy + 0.1D, P[2], 0.9F, SOUL, 0.6F * in);
            } else if (a >= reap && a < reap + 8.0F) {
                float t = (a - reap) / 8.0F;
                scytheBlade(s, P[0], P[1], P[2], 0.3F, 0.2F, 1.0F, 1.8F, -1.5F + 3.0F * easeOutCubic(t), SOUL, 0xFFFFFF, DEATH,
                        in * (1.0F - t));
                glow(s, P[0], P[1], P[2], 1.6F * (1.0F - t), BLOOD, in * (1.0F - t));
                sprite(s, VfxSprite.SKULL, P[0], P[1] + 1.6D + t * 1.5D, P[2], 0.6F + t * 0.6F, 0.0F, SOUL, in * (1.0F - t));
            }
        }
    }

    private static void scytheSpin(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed) {
        float f = fade(a, life, 3.0F, 6.0F);
        double y = cy + 1.0D;
        flat(s, VfxSprite.GLOW, cx, cy + 0.04D, cz, r, 0.0F, DEATH, 0.35F * in * f, ALPHA);
        ringH(s, cx, cy + 0.08D, cz, r, SOUL, 0.35F * in * f);
        for (int k = 0; k < 2; k++) {
            float ang = a * 0.55F + k * (TAU / 2.0F);
            double x = cx + cos(ang) * r * 0.65D;
            double z = cz + sin(ang) * r * 0.65D;
            scytheBlade(s, x, y, z, 0.0F, 1.0F, 0.0F, 1.6F, ang + 1.6F, SOUL, 0xFFFFFF, DEATH, in * f);
            for (int j = 1; j <= 4; j++) {
                float pa = ang - j * 0.18F;
                float pb = ang - (j - 1) * 0.18F;
                streak(s, cx + cos(pa) * r * 0.85D, y, cz + sin(pa) * r * 0.85D, cx + cos(pb) * r * 0.85D, y,
                        cz + sin(pb) * r * 0.85D, 0.25F * (1.0F - j / 5.0F), 0.3F, SOUL, 0.5F * in * f * (1.0F - j / 5.0F));
            }
        }
        for (int k = 0; k < 6; k++) {
            float ph = (a / 18.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            sprite(s, VfxSprite.SKULL, cx + cos(ang) * r * 0.5D, y + ph * 2.0D, cz + sin(ang) * r * 0.5D, 0.25F, 0.0F, SOUL,
                    0.6F * in * f * bump(ph, 0.3F));
        }
    }

    private static void grimReaper(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                   float in, int seed, float dirX, float dirZ) {
        float f = fade(a, life, 12.0F, 12.0F);
        double gy = cy + 0.05D;
        rune(s, cx, gy + 0.03D, cz, r, -a * 0.01F, BLOOD, SOUL, 0.5F * in * f);
        flat(s, VfxSprite.GLOW, cx, gy, cz, r * 1.05F, 0.0F, DEATH, 0.5F * in * f, ALPHA);
        // Death itself, looming behind the caster
        float rise = easeOutCubic(clamp01(a / 14.0F));
        double bx = cx - dirX * 2.6D;
        double bz = cz - dirZ * 2.6D;
        double by = cy + 1.0D + 2.0D * rise;
        for (int k = 0; k < 6; k++) {
            float u = k / 5.0F;
            double y = by + u * 4.0D;
            float w = 1.7F - 0.8F * u;
            VfxPrims.shade(s, VfxSprite.SMOKE, bx + srand(seed, k, 1) * 0.3D, y, bz + srand(seed, k, 2) * 0.3D, w, a * 0.02F + k,
                    DEATH, 0.8F * in * f);
        }
        double hy = by + 4.6D;
        VfxPrims.shade(s, VfxSprite.SMOKE, bx, hy + 0.3D, bz, 1.4F, a * 0.01F, DEATH, 0.9F * in * f);
        sprite(s, VfxSprite.SKULL, bx, hy, bz, 1.0F, 0.0F, 0xE8E2D6, 0.85F * in * f);
        glow(s, bx + dirZ * 0.18D, hy + 0.05D, bz - dirX * 0.18D, 0.25F, SOUL, in * f);
        glow(s, bx - dirZ * 0.18D, hy + 0.05D, bz + dirX * 0.18D, 0.25F, SOUL, in * f);
        // the swing: a full horizontal circle of the blade around the caster
        float swingAng = a * 0.05F;
        for (int swing : ZoneTimings4.REAPER_SWINGS) {
            float t = (a - (swing - 4)) / 8.0F;
            if (t >= 0.0F && t < 1.0F) {
                swingAng = TAU * easeOutCubic(t);
                float al = in * bump(t, 0.5F);
                flat(s, VfxSprite.CRESCENT, cx, cy + 1.0D, cz, r, swingAng, SOUL, al, ADD);
                flat(s, VfxSprite.CRESCENT, cx, cy + 1.05D, cz, r * 0.95F, swingAng + 0.3F, 0xFFFFFF, 0.6F * al, ADD);
                ringH(s, cx, cy + 1.0D, cz, r, BLOOD, 0.6F * al);
            }
        }
        double sx = bx + cos(swingAng) * 2.2D;
        double sz = bz + sin(swingAng) * 2.2D;
        scytheBlade(s, sx, by + 3.2D, sz, 0.0F, 1.0F, 0.0F, 3.0F * rise, swingAng + 1.6F, SOUL, 0xFFFFFF, DEATH, in * f);
        float fin = ZoneTimings4.REAPER_FINAL;
        if (a >= fin - 6.0F && a < fin + 12.0F) {
            float t = (a - (fin - 6.0F)) / 18.0F;
            ringH(s, cx, gy + 0.2D, cz, r * 1.2F * easeOutCubic(t), BLOOD, in * (1.0F - t));
            glow(s, cx, cy + 1.5D, cz, r * 0.6F * (1.0F - t), SOUL, in * (1.0F - t));
            for (int k = 0; k < 10; k++) {
                float ang = k * TAU / 10.0F;
                sprite(s, VfxSprite.SKULL, cx + cos(ang) * r * t, cy + 1.0D + t * 3.0D, cz + sin(ang) * r * t, 0.5F, 0.0F, SOUL,
                        in * (1.0F - t));
            }
        }
    }

    // ================================================================== Chaos

    private static void chaosField(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed,
                                   VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 6.0F, 10.0F);
        int col = CHAOS[(int) (a / 5.0F) % CHAOS.length];
        int col2 = CHAOS[((int) (a / 5.0F) + 2) % CHAOS.length];
        flat(s, VfxSprite.GLOW, cx, gy, cz, r * 1.05F, 0.0F, 0x1A0A24, 0.45F * in * f, ALPHA);
        rune(s, cx, gy + 0.03D, cz, r, a * 0.04F * (((int) (a / 20.0F)) % 2 == 0 ? 1 : -1), col, col2, 0.5F * in * f);
        flat(s, VfxSprite.SPIRAL, cx, gy + 0.05D, cz, r * 0.8F, -a * 0.06F, col2, 0.3F * in * f, ADD);
        ringH(s, cx, gy + 0.1D, cz, r, col, 0.6F * in * f);
        for (int k = 0; k < 4; k++) {
            // crackling arcs between random spots of the field
            int tick = (int) a / 3 * 3 + k * 17;
            float a1 = rand(seed, tick, 1) * TAU;
            float a2 = rand(seed, tick, 2) * TAU;
            float d1 = r * rand(seed, tick, 3);
            float d2 = r * rand(seed, tick, 4);
            VfxPrims.bolt(s, cx + cos(a1) * d1, gy + 0.6D, cz + sin(a1) * d1, cx + cos(a2) * d2, gy + 0.6D, cz + sin(a2) * d2,
                    seed + tick, 0.12F, CHAOS[(tick / 3 + k) % CHAOS.length], 0.8F * in * f);
        }
        int last = (int) a / ZoneTimings4.CHAOS_EVERY * ZoneTimings4.CHAOS_EVERY;
        if (last >= 10 && points != null) {
            float t = (a - last) / 8.0F;
            if (t < 1.0F) {
                points.point(last, P);
                int c = CHAOS[(last / 10) % CHAOS.length];
                glow(s, P[0], P[1] + 1.0D, P[2], 3.0F * (1.0F - t), c, in * (1.0F - t));
                ringH(s, P[0], P[1] + 0.15D, P[2], 2.8F * easeOutCubic(t), c, in * (1.0F - t));
                VfxPrims.bolt(s, P[0], P[1] + 9.0D, P[2], P[0], P[1], P[2], seed + last, 0.25F, c, in * (1.0F - t));
            }
        }
    }

    private static void chaosRain(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                  float in, int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 10.0F, 12.0F);
        int col = CHAOS[(int) (a / 7.0F) % CHAOS.length];
        cloudDisc(s, cx, cy + 15.0D, cz, r * 1.1F, a, 0x2A1238, col, 0.8F * in * f, seed);
        rune(s, cx, gy + 0.03D, cz, r, a * 0.02F, col, CHAOS[((int) (a / 7.0F) + 3) % CHAOS.length], 0.4F * in * f);
        if (points == null) {
            return;
        }
        int every = ZoneTimings4.CHAOS_RAIN_EVERY;
        int last = (int) a / every * every;
        for (int k = 0; k < 4; k++) {
            int tick = last - k * every;
            if (tick < 10) {
                break;
            }
            float t = (a - tick) / 7.0F;
            if (t >= 1.0F) {
                continue;
            }
            points.point(tick, P);
            int c = CHAOS[(tick / every) % CHAOS.length];
            skyBolt(s, P[0], P[1], P[2], 15.0F, t, c, 0xFFFFFF, in * f, seed + tick, 0.35F);
            glow(s, P[0], P[1] + 0.8D, P[2], 2.4F * (1.0F - t), c, in * (1.0F - t));
            ringH(s, P[0], P[1] + 0.12D, P[2], 3.0F * easeOutCubic(t), c, in * (1.0F - t));
        }
    }

    // ================================================================== Aurora

    private static void auroraRibbon(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in,
                                     int seed, boolean curtain) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 10.0F, 14.0F);
        flat(s, VfxSprite.GLOW, cx, gy, cz, r * 1.05F, 0.0F, 0x0A2A3A, 0.3F * in * f, ALPHA);
        ringH(s, cx, gy + 0.08D, cz, r, AURORA_G, 0.4F * in * f);
        int bands = curtain ? 5 : 3;
        double base = curtain ? 7.0D : 1.6D;
        float h = curtain ? 7.0F : 3.0F;
        for (int k = 0; k < bands; k++) {
            float ang = k * 1.1F + seed * 0.3F + a * 0.004F;
            double off = (k - (bands - 1) * 0.5F) * r * (curtain ? 0.35F : 0.4F);
            double x = cx - sin(ang) * off;
            double z = cz + cos(ang) * off;
            int c1 = k % 3 == 0 ? AURORA_G : k % 3 == 1 ? AURORA_B : AURORA_V;
            int c2 = k % 3 == 0 ? AURORA_V : AURORA_G;
            aurora(s, x, cy + base + 0.6D * sin(a * 0.05F + k), z, cos(ang), sin(ang), r * 1.8F, h, a + k * 13.0F, c1, c2,
                    0.9F * in * f);
        }
        int every = curtain ? 8 : 6;
        float pulse = (a % every) / every;
        ringH(s, cx, gy + 0.12D, cz, r * pulse, AURORA_G, 0.5F * in * f * (1.0F - pulse));
        int motes = curtain ? 18 : 10;
        for (int k = 0; k < motes; k++) {
            float ph = (a / 40.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float d = r * (float) Math.sqrt(rand(seed, k, 3));
            double y = curtain ? cy + base + 5.0D - ph * (base + 5.0D) : gy + ph * 3.0D;
            sprite(s, curtain ? VfxSprite.SNOWFLAKE : VfxSprite.STAR, cx + cos(ang) * d, y, cz + sin(ang) * d, 0.18F, a * 0.03F,
                    k % 2 == 0 ? AURORA_G : AURORA_V, in * f * bump(ph, 0.5F));
        }
    }

    // ================================================================== Explosion

    private static void timedBomb(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                  float in, int seed) {
        float fuse = ZoneTimings4.BOMB_FUSE;
        double gy = cy + 0.05D;
        if (a < fuse) {
            float p = a / fuse;
            float drop = easeOutCubic(clamp01(a / 4.0F));
            double by = gy + 0.45D + (1.0F - drop) * 3.0D;
            orb(s, cx, by, cz, 0.55F, 0x2A2A2A, METAL, 0x101010, in);
            cube(s, cx, by + 0.45D, cz, 0.18F, a * 0.05F, 0.0F, METAL, in);
            float period = 10.0F - 8.0F * p;
            boolean on = (a % period) < period * 0.45F;
            if (on) {
                glow(s, cx, by + 0.6D, cz, 0.6F + 0.6F * p, WARN, in);
                sprite(s, VfxSprite.FLARE, cx, by + 0.6D, cz, 0.5F, a * 0.1F, 0xFFFFFF, 0.8F * in);
                ringH(s, cx, gy + 0.08D, cz, r * (1.0F - p), WARN, 0.6F * in);
            }
            rune(s, cx, gy + 0.03D, cz, r, 0.0F, WARN, 0xFFB020, 0.25F * in * (0.5F + 0.5F * p));
            ringH(s, cx, gy + 0.06D, cz, r, WARN, 0.35F * in);
            sprite(s, VfxSprite.SMOKE, cx, by + 0.9D + (a % 10.0F) * 0.08D, cz, 0.3F, a * 0.05F, 0xFFC060, 0.5F * in);
        } else {
            float t = (a - fuse) / Math.max(1.0F, life - fuse);
            float e = easeOutCubic(t);
            glow(s, cx, cy + 1.0D, cz, r * (1.3F - 0.7F * e), FIRE_HOT, in * (1.0F - t));
            glow(s, cx, cy + 1.5D, cz, r * 0.8F, FIRE, in * (1.0F - t) * 0.8F);
            ringH(s, cx, gy + 0.15D, cz, r * (0.3F + 1.1F * e), FIRE_HOT, in * (1.0F - t));
            for (int k = 0; k < 8; k++) {
                float ang = rand(seed, k, 1) * TAU;
                float d = r * 0.6F * e * rand(seed, k, 2);
                sprite(s, VfxSprite.FLAME, cx + cos(ang) * d, cy + 0.6D + e * 2.5D * rand(seed, k, 3), cz + sin(ang) * d,
                        1.4F * (1.0F - t * 0.5F), k, FIRE, in * (1.0F - t));
                VfxPrims.shade(s, VfxSprite.SMOKE, cx + cos(ang) * d, cy + 1.5D + e * 4.0D, cz + sin(ang) * d, 1.6F, k, SMOKE,
                        0.6F * in * (1.0F - t));
            }
            debris(s, st, seed, cx, gy, cz, 14, a - fuse, t, 0.55F, 0.35F, 1.0F, in * (1.0F - t));
        }
    }

    private static void minefield(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in,
                                  VfxPainter.PointSource points) {
        float f = fade(a, life, 6.0F, 10.0F);
        boolean armed = a >= ZoneTimings4.MINE_ARM;
        for (int i = 0; i < ZoneTimings4.MINES; i++) {
            double x;
            double y;
            double z;
            if (points != null) {
                points.point(i, P);
                if (Double.isNaN(P[1])) {
                    continue;
                }
                x = P[0];
                y = P[1];
                z = P[2];
            } else {
                double d = r * ZoneTimings4.mineDist(i);
                x = cx + ZoneTimings4.mineX(i) * d;
                y = cy;
                z = cz + ZoneTimings4.mineZ(i) * d;
            }
            double gy = y + 0.06D;
            flat(s, VfxSprite.HEX, x, gy, z, 0.55F, i, METAL, 0.9F * in * f, ALPHA);
            flat(s, VfxSprite.HEX, x, gy + 0.02D, z, 0.4F, i + 0.5F, 0x9AA0A8, 0.4F * in * f, ADD);
            if (armed) {
                boolean on = ((a + i * 3) % 16.0F) < 3.0F;
                glow(s, x, gy + 0.2D, z, on ? 0.6F : 0.25F, WARN, in * f);
                reticle(s, x, gy + 0.01D, z, 1.8F, a, WARN, 0xFFB020, 0.25F * in * f);
            } else {
                float t = a / ZoneTimings4.MINE_ARM;
                ringH(s, x, gy + 0.05D, z, 1.8F * t, 0xFFB020, in * (1.0F - t));
            }
        }
    }

    private static void nuke(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r, float in,
                             int seed) {
        float bt = ZoneTimings4.NUKE_BLAST;
        double gy = cy + 0.05D;
        if (a < bt) {
            float p = a / bt;
            rune(s, cx, gy + 0.03D, cz, r * 1.2F, a * 0.01F, RADIATION, WARN, 0.4F * in);
            ringH(s, cx, gy + 0.06D, cz, r * 1.2F, WARN, 0.5F * in);
            float siren = (a % 12.0F) / 12.0F;
            ringH(s, cx, gy + 0.1D, cz, r * 1.2F * siren, (int) (a / 12.0F) % 2 == 0 ? WARN : RADIATION, in * (1.0F - siren));
            flat(s, VfxSprite.TRIANGLE, cx, gy + 0.05D, cz, r * 0.35F, a * 0.02F, RADIATION, 0.5F * in, ADD);
            float fallStart = bt - 14.0F;
            if (a >= fallStart) {
                // the warhead drops out of the sky
                float t = (a - fallStart) / 14.0F;
                double by = gy + 40.0D * (1.0F - easeIn(t));
                needle(s, cx, by, cz, 0.0F, -1.0F, 0.0F, 2.0F, 0.5F, a * 0.1F, METAL, WARN, in);
                streak(s, cx, by + 1.5D, cz, cx, by + 10.0D, cz, 0.4F, 0.05F, 0xC0C0C0, 0.6F * in);
                glow(s, cx, by + 1.6D, cz, 0.8F, FIRE, in);
            }
            converge(s, st, seed, cx, gy + 1.0D, cz, 10, r, a, 20.0F, 0.2F, 0.5F * in * p);
        } else {
            float t = (a - bt) / Math.max(1.0F, life - bt);
            float e = easeOutCubic(t);
            if (a - bt < 8.0F) {
                float q = (a - bt) / 8.0F;
                glow(s, cx, cy + 3.0D, cz, r * 2.2F * (1.0F - q * 0.5F), 0xFFFFFF, in * (1.0F - q));
            }
            mushroom(s, cx, gy, cz, 10.0F + r * 0.9F, r * 0.75F, t, a, FIRE_HOT, FIRE, SMOKE, in, seed);
            ringH(s, cx, gy + 0.2D, cz, r * (0.3F + 1.5F * clamp01(t * 3.0F)), FIRE_HOT, in * clamp01(1.0F - t * 3.0F));
            ringH(s, cx, gy + 0.4D, cz, r * (0.2F + 1.2F * clamp01(t * 2.0F)), 0xFFFFFF, 0.7F * in * clamp01(1.0F - t * 2.0F));
            flat(s, VfxSprite.GLOW, cx, gy + 0.02D, cz, r * 1.1F, 0.0F, 0x3A1A08, 0.6F * in * (1.0F - t), ALPHA);
            flat(s, VfxSprite.GLOW, cx, gy + 0.04D, cz, r * 0.8F, 0.0F, FIRE, 0.4F * in * (1.0F - e), ADD);
            debris(s, st, seed, cx, gy, cz, 24, a - bt, clamp01(t * 2.0F), 0.8F, 0.4F, 1.3F, in * clamp01(1.0F - t * 2.0F));
            for (int k = 0; k < 10; k++) {
                // fallout drifting down
                float ph = (a / 50.0F + rand(seed, k, 1)) % 1.0F;
                float ang = rand(seed, k, 2) * TAU;
                float d = r * (float) Math.sqrt(rand(seed, k, 3));
                sprite(s, VfxSprite.GLOW, cx + cos(ang) * d, gy + 6.0D * (1.0F - ph), cz + sin(ang) * d, 0.25F, 0.0F, RADIATION,
                        0.6F * in * (1.0F - t) * bump(ph, 0.5F));
            }
        }
    }

    // ================================================================== Illusion

    private static void mirrorMaze(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed,
                                   VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 10.0F, 12.0F);
        float rise = easeOutCubic(clamp01(a / 10.0F));
        flat(s, VfxSprite.SPIRAL, cx, gy + 0.04D, cz, r * 0.9F, a * 0.03F, ILLUSION, 0.3F * in * f, ADD);
        ringH(s, cx, gy + 0.08D, cz, r, MIRROR, 0.6F * in * f);
        int panels = 14;
        for (int k = 0; k < panels; k++) {
            float ang = k * TAU / panels + a * 0.006F;
            double x = cx + cos(ang) * r;
            double z = cz + sin(ang) * r;
            double y = cy + 1.6D * rise;
            facing(s, VfxSprite.SOLID, x, y, z, -cos(ang), 0.0F, -sin(ang), 1.5F, 0.0F, 0x2A3A5A, 0.35F * in * f, ALPHA);
            facing(s, VfxSprite.HEX, x, y, z, -cos(ang), 0.0F, -sin(ang), 1.5F, a * 0.01F, MIRROR, 0.45F * in * f, ADD);
            float glint = bump(((a * 0.02F + k * 0.13F) % 1.0F), 0.5F);
            glow(s, x, y + 0.6D, z, 0.4F, 0xFFFFFF, 0.5F * in * f * glint * glint);
        }
        int n = count(points);
        if (n > 0 && a >= 10.0F) {
            int last = (int) a / 8 * 8;
            float t = (a - last) / 6.0F;
            if (t < 1.0F) {
                points.point((last / 8) % n, P);
                float ang = rand(seed, last, 1) * TAU;
                double mx = cx + cos(ang) * r;
                double mz = cz + sin(ang) * r;
                // a mirror double lunges out of a panel at its victim
                double px = mx + (P[0] - mx) * easeOutCubic(t);
                double pz = mz + (P[2] - mz) * easeOutCubic(t);
                sprite(s, VfxSprite.EYE, px, P[1] + 0.3D, pz, 0.8F, 0.0F, ILLUSION, in * (1.0F - t));
                streak(s, mx, P[1], mz, px, P[1], pz, 0.05F, 0.4F, MIRROR, 0.7F * in * (1.0F - t));
                glow(s, P[0], P[1], P[2], 1.4F * t, ILLUSION, in * (1.0F - t));
            }
        }
    }

    // ================================================================== Acid / Slime

    private static void gooPool(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                float in, int seed) {
        boolean slime = "slime".equals(st.id);
        int main = slime ? SLIME : ACID;
        int dark = slime ? 0x1E6A3A : ACID_DARK;
        int light = slime ? SLIME_LIGHT : 0xE8FF9A;
        float f = fade(a, life, 6.0F, 12.0F);
        float grow = easeOutCubic(clamp01(a / 8.0F));
        double gy = cy + 0.05D;
        flat(s, VfxSprite.GLOW, cx, gy, cz, r * 1.1F * grow, 0.0F, dark, 0.75F * in * f, ALPHA);
        flat(s, VfxSprite.WAVE, cx, gy + 0.03D, cz, r * grow, a * 0.01F, main, 0.5F * in * f, ADD);
        flat(s, VfxSprite.GLOW, cx, gy + 0.05D, cz, r * 0.7F * grow, 0.0F, main, 0.35F * in * f, ADD);
        if (slime) {
            // glossy highlight of a thick puddle
            flat(s, VfxSprite.GLOW, cx + r * 0.25D, gy + 0.07D, cz - r * 0.2D, r * 0.3F, 0.0F, 0xFFFFFF, 0.25F * in * f, ADD);
        }
        for (int k = 0; k < 10; k++) {
            float ph = (a / 16.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float d = r * grow * (float) Math.sqrt(rand(seed, k, 3));
            double x = cx + cos(ang) * d;
            double z = cz + sin(ang) * d;
            sprite(s, VfxSprite.BUBBLE, x, gy + 0.1D + ph * 0.4D, z, 0.15F + 0.25F * ph, 0.0F, light, in * f * bump(ph, 0.8F));
            if (!slime && k < 6) {
                VfxPrims.shade(s, VfxSprite.SMOKE, x, gy + 0.4D + ph * 2.2D, z, 0.5F + ph * 0.7F, a * 0.02F + k, 0x9ACB5A,
                        0.35F * in * f * bump(ph, 0.3F));
            }
        }
        ringH(s, cx, gy + 0.08D, cz, r * grow, light, 0.35F * in * f);
    }

    private static void acidDeluge(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 10.0F, 14.0F);
        cloudDisc(s, cx, cy + 13.0D, cz, r * 1.1F, a, 0x3A5A1A, ACID, 0.85F * in * f, seed);
        float grow = easeOutCubic(clamp01(a / 30.0F));
        flat(s, VfxSprite.GLOW, cx, gy, cz, r * grow, 0.0F, ACID_DARK, 0.7F * in * f, ALPHA);
        flat(s, VfxSprite.WAVE, cx, gy + 0.03D, cz, r * grow, a * 0.008F, ACID, 0.45F * in * f, ADD);
        for (int k = 0; k < 26; k++) {
            float ph = (a / 10.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float d = r * (float) Math.sqrt(rand(seed, k, 3));
            double x = cx + cos(ang) * d;
            double z = cz + sin(ang) * d;
            double y = gy + 12.0D * (1.0F - ph);
            streak(s, x, y + 1.0D, z, x, y, z, 0.0F, 0.06F, ACID, 0.8F * in * f);
            if (ph > 0.9F) {
                ringH(s, x, gy + 0.05D, z, 0.5F * (ph - 0.9F) * 10.0F, 0xE8FF9A, 0.6F * in * f);
            }
        }
        for (int k = 0; k < 8; k++) {
            float ph = (a / 24.0F + rand(seed, k, 4)) % 1.0F;
            float ang = rand(seed, k, 5) * TAU;
            float d = r * grow * rand(seed, k, 6);
            VfxPrims.shade(s, VfxSprite.SMOKE, cx + cos(ang) * d, gy + 0.5D + ph * 3.0D, cz + sin(ang) * d, 0.8F + ph, k, 0x9ACB5A,
                    0.35F * in * f * bump(ph, 0.3F));
        }
        float pulse = (a % 6.0F) / 6.0F;
        ringH(s, cx, gy + 0.1D, cz, r * pulse, ACID, 0.4F * in * f * (1.0F - pulse));
    }

    private static void giantSlime(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                   float in, int seed) {
        float land = ZoneTimings4.GIANT_LAND;
        double gy = cy + 0.05D;
        float big = r * 0.45F;
        if (a < land) {
            float p = a / land;
            flat(s, VfxSprite.GLOW, cx, gy, cz, big * (0.4F + 0.8F * p), 0.0F, 0x0A2010, 0.7F * in * p, ALPHA);
            ringH(s, cx, gy + 0.06D, cz, r * 0.7F, SLIME, 0.4F * in * p);
            double by = gy + big + 28.0D * (1.0F - easeIn(p));
            bubbleDome(s, cx, by - big, cz, big, a, SLIME, SLIME_LIGHT, 0.9F * in);
            glow(s, cx, by, cz, big * 0.8F, SLIME, 0.35F * in);
            glow(s, cx - big * 0.3D, by + big * 0.2D, cz, big * 0.12F, 0x0A2010, 0.9F * in);
            glow(s, cx + big * 0.3D, by + big * 0.2D, cz, big * 0.12F, 0x0A2010, 0.9F * in);
            return;
        }
        float t0 = (a - land) / 14.0F;
        if (t0 < 1.0F) {
            splashCrown(s, cx, gy, cz, r * 0.7F, t0, SLIME, SLIME_LIGHT, in, seed, VfxSprite.DROP);
            ringH(s, cx, gy + 0.1D, cz, r * 0.8F * easeOutCubic(t0), SLIME_LIGHT, in * (1.0F - t0));
            flat(s, VfxSprite.GLOW, cx, gy + 0.02D, cz, r * 0.7F, 0.0F, SLIME, 0.5F * in * (1.0F - t0), ADD);
        }
        float f = clamp01((life - a) / 8.0F);
        flat(s, VfxSprite.WAVE, cx, gy + 0.03D, cz, r * 0.6F, 0.0F, SLIME, 0.35F * in * f, ADD);
        int hop = (int) ((a - land) / ZoneTimings4.GIANT_HOP_EVERY);
        if (hop >= ZoneTimings4.GIANT_HOPS) {
            return;
        }
        float p = ((a - land) % ZoneTimings4.GIANT_HOP_EVERY) / ZoneTimings4.GIANT_HOP_EVERY;
        for (int j = 0; j < ZoneTimings4.GIANT_SPLITS; j++) {
            double fx;
            double fz;
            if (hop == 0) {
                fx = cx;
                fz = cz;
            } else {
                double ang = j * Math.PI * 2.0D / ZoneTimings4.GIANT_SPLITS + (hop - 1) * 0.35D;
                double d = r * ZoneTimings4.hopDist(hop - 1);
                fx = cx + Math.cos(ang) * d;
                fz = cz + Math.sin(ang) * d;
            }
            double ang = j * Math.PI * 2.0D / ZoneTimings4.GIANT_SPLITS + hop * 0.35D;
            double d = r * ZoneTimings4.hopDist(hop);
            double tx = cx + Math.cos(ang) * d;
            double tz = cz + Math.sin(ang) * d;
            double x = fx + (tx - fx) * p;
            double z = fz + (tz - fz) * p;
            double y = gy + 7.0D * p * (1.0F - p) * 2.0D;
            float size = 1.3F;
            bubbleDome(s, x, y, z, size, a + j * 7, SLIME, SLIME_LIGHT, 0.85F * in);
            flat(s, VfxSprite.GLOW, x, gy + 0.02D, z, size * (1.2F - (float) (y - gy) * 0.06F), 0.0F, 0x0A2010, 0.4F * in, ALPHA);
            if (p > 0.85F) {
                ringH(s, tx, gy + 0.08D, tz, 3.0F * (p - 0.85F) / 0.15F, SLIME_LIGHT, in * 0.7F);
            }
        }
    }

    // ================================================================== Angel

    private static void purify(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed,
                               VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 3.0F, 12.0F);
        float t = clamp01(a / life);
        lightPillar(s, cx, gy, cz, 24.0F, 1.4F * (1.0F - t * 0.6F), a, 0xFFFFFF, HOLY, in * f);
        rune(s, cx, gy + 0.03D, cz, r, a * 0.03F, HOLY_GOLD, 0xFFFFFF, 0.5F * in * f);
        float at = ZoneTimings4.PURIFY_AT;
        if (a >= at) {
            float q = clamp01((a - at) / 14.0F);
            ringH(s, cx, gy + 0.15D, cz, r * easeOutCubic(q), 0xFFFFFF, in * (1.0F - q));
            ringH(s, cx, gy + 0.3D, cz, r * 0.8F * easeOutCubic(q), HOLY_GOLD, in * (1.0F - q));
            int n = count(points);
            for (int i = 0; i < n; i++) {
                points.point(i, P);
                double dx = P[0] - cx;
                double dz = P[2] - cz;
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                lightPillar(s, P[0], P[1] - 1.0D, P[2], 14.0F, 0.7F * (1.0F - q), a, 0xFFFFFF, HOLY_GOLD, in * (1.0F - q));
            }
        }
        for (int k = 0; k < 10; k++) {
            float ph = (a / 26.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float d = r * 0.8F * rand(seed, k, 3);
            sprite(s, VfxSprite.FEATHER, cx + cos(ang) * d + sin(a * 0.1F + k) * 0.3D, gy + 5.0D * (1.0F - ph),
                    cz + sin(ang) * d, 0.35F, a * 0.05F + k, 0xFFFFFF, in * f * bump(ph, 0.5F));
        }
    }

    private static void heavenPillar(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                     float in, int seed) {
        float slam = ZoneTimings4.PILLAR_SLAM;
        double gy = cy + 0.05D;
        float f = clamp01((life - a) / 14.0F);
        float grow = easeOutCubic(clamp01(a / slam));
        rune(s, cx, gy + 0.03D, cz, r * grow, a * 0.015F, HOLY_GOLD, 0xFFFFFF, 0.55F * in * f);
        ringH(s, cx, gy + 0.06D, cz, r * 0.7F * grow, HOLY, 0.5F * in * f);
        cloudDisc(s, cx, cy + 20.0D, cz, r * 0.8F * grow, a, 0xFFF8E0, HOLY_GOLD, 0.7F * in * f, seed);
        wings(s, cx, cy + 15.0D, cz, 1.0F, 0.0F, 5.0F * grow, 0.6F + 0.4F * grow, a, HOLY, 0xFFFFFF, 0.7F * in * f);
        if (a < slam) {
            float p = a / slam;
            lightPillar(s, cx, gy, cz, 20.0F, 0.3F + 0.5F * p, a, 0xFFFFFF, HOLY, 0.5F * in * p);
            converge(s, st, seed, cx, cy + 1.0D, cz, 12, r, a, 14.0F, 0.2F, in * p);
        } else {
            float t = clamp01((a - slam) / 10.0F);
            float w = r * 0.55F * (1.0F + 0.4F * (1.0F - t)) * (0.92F + 0.08F * sin(a * 0.5F));
            lightPillar(s, cx, gy, cz, 40.0F, w, a, 0xFFFFFF, HOLY_GOLD, in * f);
            flat(s, VfxSprite.GLOW, cx, gy + 0.04D, cz, r * 0.75F, 0.0F, HOLY, 0.5F * in * f, ADD);
            if (t < 1.0F) {
                glow(s, cx, cy + 2.0D, cz, r * 1.4F * (1.0F - t), 0xFFFFFF, in * (1.0F - t));
                ringH(s, cx, gy + 0.2D, cz, r * (0.4F + 1.0F * easeOutCubic(t)), HOLY_GOLD, in * (1.0F - t));
                debris(s, st, seed, cx, gy, cz, 14, a - slam, t, 0.5F, 0.3F, 1.0F, in * (1.0F - t));
            }
            for (int k = 0; k < 10; k++) {
                float ph = (a / 30.0F + rand(seed, k, 1)) % 1.0F;
                float ang = rand(seed, k, 2) * TAU;
                float d = r * rand(seed, k, 3);
                sprite(s, VfxSprite.FEATHER, cx + cos(ang) * d, gy + 12.0D * (1.0F - ph), cz + sin(ang) * d, 0.4F, a * 0.04F + k,
                        0xFFFFFF, in * f * bump(ph, 0.5F));
            }
        }
    }

    // ================================================================== Technology

    private static void missileSalvo(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                     float in, int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 6.0F, 10.0F);
        reticle(s, cx, gy + 0.04D, cz, r * 1.3F, a, TECH, TECH_RED, 0.45F * in * f);
        int n = count(points);
        if (a >= ZoneTimings4.SALVO_LOCK) {
            for (int i = 0; i < n; i++) {
                points.point(i, P);
                reticle(s, P[0], P[1] - 0.9D, P[2], 1.2F, a * 2.0F, TECH_RED, 0xFFFFFF, 0.8F * in * f);
            }
        }
        for (int i = 0; i < ZoneTimings4.SALVO_MISSILES; i++) {
            int landTick = ZoneTimings4.SALVO_FIRST + i * ZoneTimings4.SALVO_EVERY;
            float flight = 16.0F;
            float t = (a - (landTick - flight)) / flight;
            if (t < 0.0F || t > 1.6F) {
                continue;
            }
            if (n > 0) {
                points.point(i % n, P);
                P[1] -= 0.9D;
            } else if (points != null) {
                points.point(RANDOM_POINT + landTick + i * 7, P);
            } else {
                P[0] = cx;
                P[1] = cy;
                P[2] = cz;
            }
            if (t <= 1.0F) {
                double sx = P[0] + srand(seed, i, 1) * 8.0D;
                double sz = P[2] + srand(seed, i, 2) * 8.0D;
                double sy = P[1] + 34.0D;
                float e = easeIn(t);
                double x = sx + (P[0] - sx) * e;
                double y = sy + (P[1] - sy) * e;
                double z = sz + (P[2] - sz) * e;
                float dx = (float) (P[0] - sx);
                float dy = (float) (P[1] - sy);
                float dz = (float) (P[2] - sz);
                float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                needle(s, x, y, z, dx / l, dy / l, dz / l, 1.3F, 0.28F, a * 0.3F, 0xC8CCD2, TECH_RED, in);
                glow(s, x - dx / l * 0.8D, y - dy / l * 0.8D, z - dz / l * 0.8D, 0.6F, FIRE, in);
                streak(s, x - dx / l * 0.8D, y - dy / l * 0.8D, z - dz / l * 0.8D, x - dx / l * 6.0D, y - dy / l * 6.0D,
                        z - dz / l * 6.0D, 0.3F, 0.05F, 0xB8B8B8, 0.5F * in);
            } else {
                float q = (t - 1.0F) / 0.6F;
                glow(s, P[0], P[1] + 0.8D, P[2], 2.6F * (1.0F - q), FIRE_HOT, in * (1.0F - q));
                ringH(s, P[0], P[1] + 0.12D, P[2], 2.8F * easeOutCubic(q), FIRE, in * (1.0F - q));
            }
        }
    }

    private static void orbitalArray(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                     float in, int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float f = fade(a, life, 10.0F, 12.0F);
        reticle(s, cx, gy + 0.04D, cz, r * 1.2F, a * 0.5F, TECH, TECH_RED, 0.4F * in * f);
        int n = count(points);
        double sky = cy + 32.0D;
        float fin = ZoneTimings4.ARRAY_FINAL;
        for (int i = 0; i < ZoneTimings4.ARRAY_BEAMS; i++) {
            float ang = i * TAU / ZoneTimings4.ARRAY_BEAMS + a * 0.01F;
            double sx = cx + cos(ang) * r * 0.6D;
            double sz = cz + sin(ang) * r * 0.6D;
            float arrive = easeOutCubic(clamp01(a / 14.0F));
            double sy = sky + 20.0D * (1.0F - arrive);
            // a satellite: body and two solar panels
            cube(s, sx, sy, sz, 0.8F, ang, 0.0F, 0xC8CCD2, in * f);
            facing(s, VfxSprite.GRID, sx + cos(ang + 1.57F) * 1.4D, sy, sz + sin(ang + 1.57F) * 1.4D, 0.0F, 1.0F, 0.0F, 1.0F, ang,
                    TECH, 0.8F * in * f, ADD);
            facing(s, VfxSprite.GRID, sx - cos(ang + 1.57F) * 1.4D, sy, sz - sin(ang + 1.57F) * 1.4D, 0.0F, 1.0F, 0.0F, 1.0F, ang,
                    TECH, 0.8F * in * f, ADD);
            glow(s, sx, sy - 0.6D, sz, 0.7F, TECH_RED, in * f * (0.6F + 0.4F * sin(a * 0.4F + i)));
            if (a < ZoneTimings4.ARRAY_LOCK) {
                continue;
            }
            if (n > 0) {
                points.point(i % n, P);
                P[1] -= 0.9D;
            } else if (points != null) {
                points.point(RANDOM_POINT + (int) a + i * 7, P);
            } else {
                P[0] = cx;
                P[1] = cy;
                P[2] = cz;
            }
            if (a < ZoneTimings4.ARRAY_FIRE) {
                reticle(s, P[0], P[1] + 0.05D, P[2], 1.4F, a * 2.0F, TECH_RED, 0xFFFFFF, 0.9F * in);
                beam(s, sx, sy, sz, P[0], P[1], P[2], 0.06F, TECH_RED, 0.6F * in);
            } else if (a < fin) {
                float w = 0.5F + 0.15F * sin(a * 0.8F + i);
                hotBeam(s, sx, sy, sz, P[0], P[1], P[2], w, 0xFFFFFF, TECH, in * f);
                glow(s, P[0], P[1] + 0.3D, P[2], 1.6F, TECH, in * f);
                flat(s, VfxSprite.GLOW, P[0], P[1] + 0.04D, P[2], 1.6F, 0.0F, 0xFF8A3A, 0.6F * in * f, ADD);
            } else if (a < fin + 4.0F) {
                hotBeam(s, sx, sy, sz, cx, gy, cz, 1.2F, 0xFFFFFF, TECH, in);
            }
        }
        if (a >= fin) {
            float t = (a - fin) / Math.max(1.0F, life - fin);
            float e = easeOutCubic(t);
            glow(s, cx, cy + 1.5D, cz, r * (1.3F - 0.6F * e), 0xFFFFFF, in * (1.0F - t));
            ringH(s, cx, gy + 0.2D, cz, r * (0.3F + 1.1F * e), TECH, in * (1.0F - t));
            debris(s, st, seed, cx, gy, cz, 18, a - fin, t, 0.6F, 0.35F, 1.1F, in * (1.0F - t));
        }
    }

    // ================================================================== Creation

    private static void tower(VfxSink s, double x, double y, double z, float h, float a, float build, float in) {
        float hh = h * build;
        prism(s, x, y, z, hh, 0.7F, 0.785F, 0.0F, 0.0F, STONE, GOLD, in);
        cube(s, x, y + hh + 0.35D, z, 0.8F, a * 0.02F, 0.0F, GOLD, in * build);
        glow(s, x, y + hh + 0.4D, z, 0.6F, 0x7FE8FF, 0.7F * in * build);
    }

    private static void turret(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in,
                               VfxPainter.PointSource points) {
        float build = easeOutCubic(clamp01(a / 8.0F));
        float f = clamp01((life - a) / 10.0F);
        double gy = cy + 0.05D;
        rune(s, cx, gy + 0.03D, cz, 1.3F, a * 0.02F, GOLD, 0x7FE8FF, 0.5F * in * f);
        ringH(s, cx, gy + 0.05D, cz, r, GOLD, 0.15F * in * f);
        tower(s, cx, gy, cz, 1.8F, a, build, in * f);
        int n = count(points);
        if (n == 0 || a < 8.0F) {
            return;
        }
        // the server shoots the nearest enemy: pick the nearest body too
        int best = 0;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            points.point(i, P);
            double d = (P[0] - cx) * (P[0] - cx) + (P[2] - cz) * (P[2] - cz);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        points.point(best, P);
        double hx = cx;
        double hy = gy + 1.8D * build + 0.4D;
        double hz = cz;
        double dx = P[0] - hx;
        double dy = P[1] - hy;
        double dz = P[2] - hz;
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l > r + 2.0D || l < 0.5D) {
            return;
        }
        needle(s, hx, hy, hz, (float) (dx / l), (float) (dy / l), (float) (dz / l), 1.0F, 0.18F, 0.0F, STONE, GOLD, in * f);
        float since = a % ZoneTimings4.TURRET_EVERY;
        if (since < 3.0F) {
            float q = since / 3.0F;
            hotBeam(s, hx + dx / l, hy + dy / l, hz + dz / l, P[0], P[1], P[2], 0.3F * (1.0F - q), 0xFFFFFF, 0x7FE8FF, in * f);
            glow(s, P[0], P[1], P[2], 1.2F * (1.0F - q), 0x7FE8FF, in * f);
        }
    }

    private static void fortress(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                 float in, int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float f = clamp01((life - a) / 12.0F);
        float build = easeOutCubic(clamp01(a / 10.0F));
        rune(s, cx, gy + 0.03D, cz, r * 0.75F, a * 0.01F, GOLD, 0x7FE8FF, 0.5F * in * f);
        ringH(s, cx, gy + 0.06D, cz, r * 0.75F, GOLD, 0.6F * in * f);
        flat(s, VfxSprite.GLOW, cx, gy + 0.03D, cz, r * 0.7F, 0.0F, GOLD, 0.15F * in * f, ADD);
        if (a < 12.0F) {
            debris(s, st, seed, cx, gy, cz, 14, a, a / 12.0F, 0.3F, 0.3F, 1.2F, in * (1.0F - a / 12.0F));
            ringH(s, cx, gy + 0.2D, cz, r * 0.75F * build, 0xFFFFFF, in * (1.0F - a / 12.0F));
        }
        int n = count(points);
        for (int i = 0; i < ZoneTimings4.FORTRESS_TURRETS; i++) {
            double ang = Math.PI / 4.0D + i * Math.PI / 2.0D;
            double tx = cx + Math.cos(ang) * r * 0.75D;
            double tz = cz + Math.sin(ang) * r * 0.75D;
            tower(s, tx, gy, tz, 4.0F, a, build, in * f);
            if (n == 0 || a < 10.0F) {
                continue;
            }
            float since = a % ZoneTimings4.FORTRESS_FIRE_EVERY;
            if (since < 3.0F) {
                points.point(i % n, P);
                float q = since / 3.0F;
                double hy = gy + 4.0D * build + 0.4D;
                hotBeam(s, tx, hy, tz, P[0], P[1], P[2], 0.3F * (1.0F - q), 0xFFFFFF, 0x7FE8FF, in * f);
                glow(s, P[0], P[1], P[2], 1.0F * (1.0F - q), 0x7FE8FF, in * f);
            }
        }
        // banner of light over the keep
        glow(s, cx, gy + 6.0D, cz, 1.0F, GOLD, 0.5F * in * f * build);
        sprite(s, VfxSprite.STAR, cx, gy + 6.0D, cz, 0.9F, a * 0.02F, 0xFFFFFF, 0.7F * in * f * build);
    }

    // ================================================================== Solar

    private static void corona(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in, int seed) {
        float f = fade(a, life, 4.0F, 12.0F);
        double gy = cy + 0.05D;
        flameRing(s, cx, gy, cz, r, 1.2F, a, SOLAR, SOLAR_RED, SOLAR_HOT, 0.8F * in * f, seed);
        flat(s, VfxSprite.GLOW, cx, gy + 0.03D, cz, r, 0.0F, SOLAR, 0.25F * in * f, ADD);
        double oy = cy + 1.2D;
        for (int k = 0; k < 10; k++) {
            float ang = k * TAU / 10.0F + a * 0.03F;
            float len = 0.9F + 0.4F * sin(a * 0.3F + k * 1.7F);
            streak(s, cx + cos(ang) * 0.6D, oy, cz + sin(ang) * 0.6D, cx + cos(ang) * (0.6D + len), oy, cz + sin(ang) * (0.6D + len),
                    0.25F, 0.0F, SOLAR_HOT, 0.7F * in * f);
        }
        ringN(s, cx, oy, cz, 0.0F, 1.0F, 0.0F, 1.0F, a * 0.05F, SOLAR, 0.6F * in * f);
        float pulse = ((a + 5.0F) % 10.0F) / 10.0F;
        ringH(s, cx, gy + 0.12D, cz, r * pulse, SOLAR_RED, 0.5F * in * f * (1.0F - pulse));
        if (a < 6.0F) {
            float t = a / 6.0F;
            glow(s, cx, oy, cz, r * 1.4F * (1.0F - t * 0.5F), 0xFFFFFF, in * (1.0F - t));
            ringH(s, cx, gy + 0.3D, cz, r * 1.4F * easeOutCubic(t), SOLAR_HOT, in * (1.0F - t));
        }
    }

    private static void artificialSun(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                      float in, int seed) {
        double gy = cy + 0.05D;
        float rise = easeOutCubic(clamp01(a / ZoneTimings4.SUN_RISE));
        float col = ZoneTimings4.SUN_COLLAPSE;
        float boom = col + 10.0F;
        double h = ZoneTimings4.SUN_HEIGHT * rise;
        float size = 1.0F + 2.6F * rise;
        if (a >= col && a < boom) {
            // collapse: the sun shrinks, brightens and drops
            float t = (a - col) / 10.0F;
            h *= 1.0F - easeIn(t);
            size *= 1.0F - 0.5F * t;
        }
        if (a < boom) {
            double sy = gy + 1.0D + h;
            sun(s, cx, sy, cz, size, a, SOLAR_HOT, SOLAR, SOLAR_RED, in, seed);
            glow(s, cx, sy, cz, size * 3.0F, SOLAR, 0.3F * in);
            flat(s, VfxSprite.GLOW, cx, gy + 0.03D, cz, r * rise, 0.0F, SOLAR, 0.35F * in, ADD);
            flat(s, VfxSprite.GLOW, cx, gy + 0.02D, cz, r * 1.05F * rise, 0.0F, 0x3A1A08, 0.4F * in, ALPHA);
            ringH(s, cx, gy + 0.08D, cz, r * rise, SOLAR_RED, 0.5F * in);
            if (a >= ZoneTimings4.SUN_RISE) {
                for (int k = 0; k < 6; k++) {
                    int tick = (int) a / 4 * 4 + k * 11;
                    float ang = rand(seed, tick, 1) * TAU;
                    float d = r * (float) Math.sqrt(rand(seed, tick, 2));
                    float q = (a % 4.0F) / 4.0F;
                    hotBeam(s, cx, sy, cz, cx + cos(ang) * d, gy, cz + sin(ang) * d, 0.18F, SOLAR_HOT, SOLAR, 0.6F * in * (1.0F - q));
                }
                float pulse = (a % 10.0F) / 10.0F;
                ringH(s, cx, gy + 0.12D, cz, r * pulse, SOLAR_HOT, 0.4F * in * (1.0F - pulse));
            }
        } else {
            float t = (a - boom) / Math.max(1.0F, life - boom);
            float e = easeOutCubic(t);
            glow(s, cx, cy + 1.5D, cz, r * (1.5F - 0.8F * e), SOLAR_HOT, in * (1.0F - t));
            ringH(s, cx, gy + 0.2D, cz, r * (0.3F + 1.2F * e), SOLAR, in * (1.0F - t));
            flameRing(s, cx, gy, cz, r * (0.3F + 0.9F * e), 2.0F * (1.0F - t), a, SOLAR, SOLAR_RED, SOLAR_HOT, in * (1.0F - t), seed);
            debris(s, st, seed, cx, gy, cz, 20, a - boom, t, 0.65F, 0.35F, 1.1F, in * (1.0F - t));
        }
    }
}
