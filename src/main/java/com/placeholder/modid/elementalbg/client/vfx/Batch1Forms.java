package com.placeholder.modid.elementalbg.client.vfx;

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
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringH;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringN;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.rune;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.shade;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sprite;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.streak;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.underBeam;

/**
 * 0.10.0 batch 1 shapes (whirlpool, roots, spores, updraft, cyclone, thunder strike, spike line, cone
 * blast, bubble prison, surf wave, thorn forest, world tree, giant meteor, maelstrom, superstorm,
 * thunder god, tectonic rift, sonic cataclysm) and the light status VFX drawn on afflicted entities.
 * Pure Java like the rest of the painter. Timings mirror {@code SpellZoneEntity} / {@code ZoneMechanics}.
 */
public final class Batch1Forms {
    private static final int UPDRAFT_SLAM = 18;
    private static final int[] THUNDER_STRIKES = {6, 13, 20};
    private static final float SPIKE_STEP = 1.6F;
    private static final float METEOR_FALL = 40.0F;
    private static final float RIFT_OPEN = 20.0F;
    private static final int[] SONIC_PULSES = {10, 28, 46, 64};
    private static final int SONIC_FINAL = 88;
    private static final double[] TMP = new double[3];

    private static final int DEEP = 0x1E6FD8;
    private static final int LIGHT = 0x8FE3FF;
    private static final int FOAM = 0xFFFFFF;
    private static final int BARK = 0x5A3A1E;
    private static final int LEAFC = 0x3FBF3F;

    private Batch1Forms() {
    }

    /** @return true if the shape is one of batch 1's and was drawn. */
    static boolean zone(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float a, float life,
                        float r, float in, int seed, VfxPainter.PointSource points, float dirX, float dirZ) {
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double gy = cy + 0.05D;
        switch (sp.shape) {
            case WHIRLPOOL, MAELSTROM -> {
                boolean big = sp.shape == com.placeholder.modid.elementalbg.spell.SpellShape.MAELSTROM;
                whirl(s, cx, cy, cz, r, a, in, seed, big);
                float erupt = big ? life - 24.0F : life - 8.0F;
                if (a >= erupt) {
                    float t = clamp01((a - erupt) / (big ? 24.0F : 8.0F));
                    fountain(s, cx, cy, cz, (big ? 16.0F : 7.0F) + r * 0.4F, r * (big ? 0.45F : 0.35F), a, FOAM, LIGHT, DEEP,
                            in * (1.0F - t * t), seed);
                    splashCrown(s, cx, cy, cz, r * (big ? 0.7F : 0.5F), t, DEEP, LIGHT, in * (1.0F - t), seed, VfxSprite.DROP);
                }
                return true;
            }
            case ROOT_BIND -> {
                float grow = easeOutCubic(clamp01((a - 1.0F) / 5.0F));
                flat(s, VfxSprite.CRACK, cx, gy, cz, r * 1.1F, seed, 0x2A1A0E, 0.7F * in, ALPHA);
                rune(s, cx, gy + 0.02D, cz, r, a * 0.01F, main, acc, 0.35F * in);
                int n = 9;
                for (int k = 0; k < n; k++) {
                    float ang = rand(seed, k, 1) * TAU;
                    float d = k == 0 ? 0.0F : r * (0.25F + 0.7F * rand(seed, k, 2));
                    float h = (1.6F + 1.6F * rand(seed, k, 3)) * grow;
                    tentacle(s, cx + cos(ang) * d, cy, cz + sin(ang) * d, h, 0.32F, a, seed + k * 13, BARK, LEAFC, in, false,
                            VfxSprite.LEAF);
                }
                spikeRing(s, cx, cy, cz, r * 0.95F, 1.2F, grow, 14, BARK, 0x8BD66B, in, seed + 5, false);
                for (int k = 0; k < 8; k++) {
                    float ph = (a / 30.0F + rand(seed, k, 4)) % 1.0F;
                    float ang = rand(seed, k, 5) * TAU;
                    float d = r * (float) Math.sqrt(rand(seed, k, 6));
                    sprite(s, VfxSprite.LEAF, cx + cos(ang) * d, gy + 0.2D + ph * 2.0D, cz + sin(ang) * d, 0.22F, ph * 4.0F,
                            acc, bump(ph, 0.3F) * in);
                }
                return true;
            }
            case SPORE_CLOUD -> {
                int spore = 0x9BC53D;
                int toxic = 0x8E44AD;
                for (int k = 0; k < 12; k++) {
                    float ang = rand(seed, k, 1) * TAU + a * 0.004F * (k % 2 == 0 ? 1 : -1);
                    float d = r * 0.85F * (float) Math.sqrt(rand(seed, k, 2));
                    double y = cy + 0.6D + rand(seed, k, 3) * 2.2D + 0.25D * sin(a * 0.05F + k);
                    shade(s, VfxSprite.SMOKE, cx + cos(ang) * d, y, cz + sin(ang) * d, 2.0F + r * 0.18F, a * 0.01F + k,
                            k % 3 == 0 ? toxic : 0x5E7A2A, 0.32F * in);
                }
                glow(s, cx, cy + 1.4D, cz, r * 1.1F, spore, 0.18F * in);
                for (int k = 0; k < 18; k++) {
                    float ph = (a / 40.0F + rand(seed, k, 4)) % 1.0F;
                    float ang = rand(seed, k, 5) * TAU;
                    float d = r * (float) Math.sqrt(rand(seed, k, 6));
                    sprite(s, VfxSprite.GLOW, cx + cos(ang + ph) * d, cy + 0.3D + ph * 3.0D, cz + sin(ang + ph) * d, 0.18F, 0.0F,
                            k % 2 == 0 ? 0xE8FF7A : 0xC77DFF, bump(ph, 0.3F) * in);
                }
                for (int k = 0; k < 5; k++) {
                    float ang = k * TAU / 5.0F + seed;
                    fungus(s, cx + cos(ang) * r * 0.6D, cy, cz + sin(ang) * r * 0.6D, 0.7F + 0.4F * rand(seed, k, 7), toxic,
                            0.8F * in);
                }
                return true;
            }
            case UPDRAFT -> {
                float lift = clamp01(a / 4.0F);
                if (a < UPDRAFT_SLAM + 2) {
                    tornado(s, cx, cy, cz, 9.0F * lift, r * 0.55F, r * 0.95F, a, 2.4F, main, acc, 0x9FC4CC, in * 0.85F, seed,
                            VfxSprite.LEAF);
                    for (int k = 0; k < 10; k++) {
                        float ph = (a / 6.0F + rand(seed, k, 1)) % 1.0F;
                        float ang = rand(seed, k, 2) * TAU + a * 0.3F;
                        double x = cx + cos(ang) * r * 0.7F;
                        double z = cz + sin(ang) * r * 0.7F;
                        streak(s, x, cy + ph * 8.0D, z, x, cy + ph * 8.0D + 1.6D, z, 0.08F, 0.0F, core, in * (1.0F - ph));
                    }
                } else {
                    float t = clamp01((a - UPDRAFT_SLAM - 2) / 8.0F);
                    for (int k = 0; k < 12; k++) {
                        float ang = k * TAU / 12.0F;
                        double x = cx + cos(ang) * r * 0.6F;
                        double z = cz + sin(ang) * r * 0.6F;
                        double y = cy + 8.0D * (1.0F - t);
                        streak(s, x, y + 2.0D, z, x, y, z, 0.0F, 0.18F, core, in * (1.0F - t));
                    }
                    ringH(s, cx, gy + 0.1D, cz, r * (0.4F + 1.1F * t), main, (1.0F - t) * in);
                    ringH(s, cx, gy + 0.5D, cz, r * (0.3F + 0.9F * t), acc, (1.0F - t) * in * 0.8F);
                }
                ringH(s, cx, gy, cz, r, acc, 0.5F * in);
                return true;
            }
            case CYCLONE -> {
                float h = 6.0F + r * 1.2F;
                tornado(s, cx, cy, cz, h, r * 0.2F, r * 0.85F, a, 1.8F, main, acc, 0x8FB4BE, in, seed, VfxSprite.LEAF);
                ringH(s, cx, gy, cz, r * 1.3F, main, 0.45F * in);
                return true;
            }
            case THUNDER_STRIKE -> {
                cloudDisc(s, cx, cy + 12.0D, cz, r * 1.1F, a, 0x1C2236, main, in, seed);
                reticle(s, cx, gy, cz, r * (1.2F - 0.4F * clamp01(a / 20.0F)), a * 2.0F, main, acc, 0.6F * in);
                for (int i = 0; i < THUNDER_STRIKES.length; i++) {
                    float t = (a - THUNDER_STRIKES[i]) / 7.0F;
                    if (t < 0.0F || t >= 1.0F) {
                        continue;
                    }
                    double px = cx;
                    double pz = cz;
                    if (i != 1) {
                        px += cos(i * 2.1F) * r * 0.35F;
                        pz += sin(i * 2.1F) * r * 0.35F;
                    }
                    skyBolt(s, px, cy, pz, 12.0F, t, main, core, in, seed + i * 41, 0.32F);
                    ringH(s, px, gy + 0.1D, pz, r * 0.75F * (0.3F + 0.7F * t), acc, (1.0F - t) * in);
                    glow(s, px, cy + 0.8D, pz, 2.5F * (1.0F - t), core, (1.0F - t) * in);
                }
                return true;
            }
            case SPIKE_LINE -> {
                int count = Math.max(6, Math.min(22, (int) (sp.range / SPIKE_STEP)));
                float retract = clamp01((life - a) / 6.0F);
                int rock = VfxColor.lerpRgb(st.shadow, st.accent, 0.45F);
                for (int k = 0; k < count; k++) {
                    float g = easeOutCubic(clamp01((a - (k + 1)) / 3.0F)) * retract;
                    if (g <= 0.01F) {
                        continue;
                    }
                    double d = 1.5D + k * SPIKE_STEP;
                    double x = cx + dirX * d;
                    double z = cz + dirZ * d;
                    float h = (1.8F + 1.2F * rand(seed, k, 1) + k * 0.04F) * g;
                    float side = srand(seed, k, 2) * 0.6F;
                    spike(s, x - dirZ * side, cy, z + dirX * side, h, 0.55F, rand(seed, k, 3) * TAU, dirX * 0.15F, dirZ * 0.15F,
                            rock, st.accent, in);
                    spike(s, x + dirZ * (side + 0.9F), cy, z - dirX * (side + 0.9F), h * 0.6F, 0.35F, rand(seed, k, 4) * TAU,
                            0.0F, 0.0F, rock, st.accent, in);
                    flat(s, VfxSprite.CRACK, x, gy, z, 1.3F, k, st.shadow, 0.8F * in * g, ALPHA);
                    if (a - (k + 1) < 4.0F) {
                        glow(s, x, cy + 0.4D, z, 1.4F, main, in * (1.0F - (a - k - 1) / 4.0F));
                    }
                }
                return true;
            }
            case CONE_BLAST -> {
                float t = clamp01(a / 12.0F);
                float len = Math.min(30.0F, sp.range);
                double oy = cy + 1.2D;
                for (int k = 0; k < 6; k++) {
                    float ph = clamp01(t * 1.4F - k * 0.08F);
                    if (ph <= 0.0F) {
                        continue;
                    }
                    double d = ph * len;
                    ringN(s, cx + dirX * d, oy, cz + dirZ * d, dirX, 0.0F, dirZ, (float) (0.6D + d * 0.85D), a * 0.1F,
                            k % 2 == 0 ? main : acc, in * (1.0F - ph) * 1.2F);
                }
                soundRings(s, cx, oy, cz, dirX, 0.0F, dirZ, len, len * 0.5F, a * 2.0F, main, acc, in * (1.0F - t), seed);
                glow(s, cx + dirX * 1.5D, oy, cz + dirZ * 1.5D, 2.0F, core, (1.0F - t) * in);
                return true;
            }
            case BUBBLE_PRISON -> {
                double by = cy;
                float pop = clamp01((life - a) / 3.0F);
                float wob = 1.0F + 0.05F * sin(a * 0.5F);
                bubbleDome(s, cx, by, cz, r * 1.5F * wob * (0.6F + 0.4F * clamp01(a / 4.0F)), a, DEEP, LIGHT, in * pop);
                for (int k = 0; k < 6; k++) {
                    float ph = (a / 20.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU;
                    sprite(s, VfxSprite.BUBBLE, cx + cos(ang) * r * 0.5F, by - r * 0.7F + ph * r * 1.4F, cz + sin(ang) * r * 0.5F,
                            0.12F + 0.1F * rand(seed, k, 3), 0.0F, LIGHT, bump(ph, 0.3F) * in * pop);
                }
                return true;
            }
            case SURF -> {
                float t = clamp01(a / 4.0F) * clamp01((life - a) / 5.0F);
                double bx = cx - dirX * 0.6D;
                double bz = cz - dirZ * 0.6D;
                wave(s, bx, cy - 0.4D, bz, dirX, dirZ, 3.6F, 2.4F * t, a, DEEP, LIGHT, FOAM, in, seed);
                splashCrown(s, cx + dirX * 1.4D, cy, cz + dirZ * 1.4D, 1.4F, (a % 8.0F) / 8.0F, DEEP, LIGHT, 0.6F * t * in,
                        seed + (int) (a / 8.0F), VfxSprite.DROP);
                for (int k = 0; k < 6; k++) {
                    float ph = (a / 7.0F + rand(seed, k, 1)) % 1.0F;
                    double d = -ph * 4.0D;
                    float side = srand(seed, k, 2) * 1.6F;
                    sprite(s, VfxSprite.DROP, cx + dirX * d - dirZ * side, cy + 0.3D + (1.0F - ph) * 0.6D,
                            cz + dirZ * d + dirX * side, 0.2F, 0.0F, LIGHT, (1.0F - ph) * t * in);
                }
                return true;
            }
            case THORN_FOREST -> {
                float grow = easeOutCubic(clamp01(a / 20.0F));
                rune(s, cx, gy, cz, r, a * 0.01F, main, acc, 0.35F * in);
                flat(s, VfxSprite.CRACK, cx, gy + 0.01D, cz, r * 1.05F, seed, 0x2A1A0E, 0.55F * in, ALPHA);
                for (int j = 0; j < 4; j++) {
                    float rr = r * (0.22F + 0.26F * j) * grow;
                    spikeRing(s, cx, cy, cz, rr, 2.2F + j * 0.7F, grow, 10 + j * 6, BARK, 0x9BE35A, in, seed + j * 7, false);
                }
                for (int k = 0; k < 8; k++) {
                    float ang = k * TAU / 8.0F + rand(seed, k, 1);
                    float d = r * (0.3F + 0.6F * rand(seed, k, 2)) * grow;
                    tentacle(s, cx + cos(ang) * d, cy, cz + sin(ang) * d, (2.0F + 2.0F * rand(seed, k, 3)) * grow, 0.3F, a,
                            seed + k * 17, BARK, LEAFC, in, false, VfxSprite.LEAF);
                }
                for (int k = 0; k < 10; k++) {
                    float ph = (a / 30.0F + rand(seed, k, 4)) % 1.0F;
                    float ang = rand(seed, k, 5) * TAU;
                    float d = r * (float) Math.sqrt(rand(seed, k, 6));
                    sprite(s, k % 3 == 0 ? VfxSprite.PETAL : VfxSprite.LEAF, cx + cos(ang) * d, gy + 0.3D + ph * 3.0D,
                            cz + sin(ang) * d, 0.24F, ph * 4.0F, k % 3 == 0 ? 0xFF9ED8 : acc, bump(ph, 0.3F) * in);
                }
                return true;
            }
            case WORLD_TREE -> {
                float grow = easeOutCubic(clamp01(a / 16.0F));
                float h = (12.0F + r * 0.6F) * grow;
                tree(s, cx, cy, cz, h, a, BARK, LEAFC, 0xFFB7E0, in, seed, VfxSprite.LEAF);
                underBeam(s, cx, cy, cz, cx, cy + h * 0.6D, cz, 1.2F + r * 0.05F, BARK, 0.6F * in);
                rune(s, cx, gy, cz, r, a * 0.008F, main, acc, 0.45F * in);
                for (int k = 0; k < 10; k++) {
                    float ang = k * TAU / 10.0F + rand(seed, k, 1) * 0.3F;
                    float reach = r * (0.7F + 0.3F * rand(seed, k, 2)) * grow;
                    float wig = sin(a * 0.15F + k) * 0.3F;
                    streak(s, cx, gy + 0.15D, cz, cx + cos(ang + wig * 0.2F) * reach, gy + 0.1D, cz + sin(ang + wig * 0.2F) * reach,
                            0.55F, 0.1F, BARK, 0.9F * in);
                    tentacle(s, cx + cos(ang) * reach, cy, cz + sin(ang) * reach, 2.2F * grow, 0.28F, a, seed + k * 19, BARK,
                            LEAFC, in, false, VfxSprite.LEAF);
                }
                for (int k = 0; k < 14; k++) {
                    float ph = (a / 36.0F + rand(seed, k, 3)) % 1.0F;
                    float ang = rand(seed, k, 4) * TAU;
                    float d = r * (float) Math.sqrt(rand(seed, k, 5));
                    sprite(s, k % 2 == 0 ? VfxSprite.STAR : VfxSprite.PETAL, cx + cos(ang) * d, gy + ph * (h * 0.8F),
                            cz + sin(ang) * d, 0.2F, ph * 3.0F, k % 2 == 0 ? 0xC8FFC8 : 0xFFB7E0, bump(ph, 0.3F) * in);
                }
                ringH(s, cx, gy + 0.05D, cz, r, LEAFC, 0.55F * in);
                return true;
            }
            case GIANT_METEOR -> {
                giantMeteor(s, st, cx, cy, cz, a, life, r, in, seed, dirX, dirZ, core, main, acc);
                return true;
            }
            case SUPERSTORM -> {
                cloudDisc(s, cx, cy + 16.0D, cz, r * 1.3F, a, 0x3A4450, main, in, seed);
                flat(s, VfxSprite.SPIRAL, cx, gy, cz, r * 1.3F, -a * 0.05F, main, 0.45F * in, ADD);
                float orbit = r * 0.5F;
                for (int k = 0; k < 3; k++) {
                    float ang = a * 0.06F + k * TAU / 3.0F;
                    tornado(s, cx + cos(ang) * orbit, cy, cz + sin(ang) * orbit, 15.0F, 0.4F, r * 0.3F, a, 1.7F, main, acc,
                            0x8FB4BE, in, seed + k * 23, k == 1 ? VfxSprite.CRESCENT : VfxSprite.LEAF);
                }
                for (int band = 0; band < 3; band++) {
                    double by = cy + 1.0D + band * 3.0D;
                    float rr = r * (0.9F + band * 0.1F);
                    for (int k = 0; k < 6; k++) {
                        float a0 = a * 0.12F + k * TAU / 6.0F + band;
                        float a1 = a0 + 0.6F;
                        streak(s, cx + cos(a1) * rr, by, cz + sin(a1) * rr, cx + cos(a0) * rr, by, cz + sin(a0) * rr, 0.3F, 0.0F,
                                acc, 0.5F * in);
                    }
                }
                return true;
            }
            case THUNDER_GOD -> {
                double top = cy + 18.0D;
                cloudDisc(s, cx, top, cz, r * 1.4F, a, 0x141A2C, main, in, seed);
                rune(s, cx, gy, cz, r, a * 0.02F, 0xFFE27A, main, 0.55F * in);
                ringH(s, cx, gy + 0.05D, cz, r * 1.05F, acc, 0.6F * in);
                int strike = (int) (a / 5.0F);
                float t = (a % 5.0F) / 5.0F;
                if (points != null) {
                    for (int k = 0; k < 2; k++) {
                        points.point(strike * 5 + k * 2 + 1, TMP);
                        skyBolt(s, TMP[0], cy, TMP[2], 18.0F, clamp01(t * (1.0F + k * 0.4F)), k == 0 ? main : 0xFFE27A, core,
                                in * 0.85F, seed + strike * 29 + k, 0.16F);
                    }
                }
                for (int k = 0; k < 4; k++) {
                    int ls = seed + (int) (a / 3.0F) * 7 + k;
                    double ax = cx + srand(ls, 1, 1) * r, az = cz + srand(ls, 1, 2) * r;
                    bolt(s, ax, top - 0.5D, az, ax + srand(ls, 2, 1) * 5.0D, top - 1.0D, az + srand(ls, 2, 2) * 5.0D, ls, 0.06F,
                            main, 0.6F * in);
                }
                float end = life - 22.0F;
                if (a >= end - 6.0F) {
                    float charge = clamp01((a - end + 6.0F) / 6.0F);
                    float f = clamp01((a - end) / 14.0F);
                    if (a < end) {
                        glow(s, cx, top - 1.0D, cz, 3.0F + 6.0F * charge, core, charge * in);
                    } else {
                        lightPillar(s, cx, cy, cz, 40.0F, (2.5F + r * 0.12F) * (1.0F - f), a, 0xFFFFFF, main, in * (1.0F - f));
                        skyBolt(s, cx, cy, cz, 18.0F, f, 0xFFE27A, core, in, seed + 999, 0.9F);
                        ringH(s, cx, gy + 0.2D, cz, r * 1.2F * easeOutCubic(f), 0xFFE27A, (1.0F - f) * in);
                    }
                }
                return true;
            }
            case TECTONIC_RIFT -> {
                rift(s, st, cx, cy, cz, a, life, r, in, seed, dirX, dirZ, sp.range, main);
                return true;
            }
            case SONIC_CATACLYSM -> {
                equalizer(s, cx, cy, cz, r * 0.35F, 3.5F, a, main, acc, in, seed);
                soundRings(s, cx, cy + 0.5D, cz, 0.0F, 1.0F, 0.0F, 9.0F, r * 0.35F, a, main, acc, 0.7F * in, seed);
                for (int i = 0; i <= SONIC_PULSES.length; i++) {
                    boolean fin = i == SONIC_PULSES.length;
                    int at = fin ? SONIC_FINAL : SONIC_PULSES[i];
                    float t = (a - at) / (fin ? 16.0F : 12.0F);
                    if (t < 0.0F || t >= 1.0F) {
                        continue;
                    }
                    float pr = r * (fin ? 1.25F : 0.45F + 0.18F * i) * easeOutCubic(t);
                    float f = 1.0F - t;
                    ringH(s, cx, gy + 0.3D, cz, pr, main, f * in);
                    ringH(s, cx, gy + 1.5D, cz, pr * 0.95F, acc, f * in * 0.8F);
                    ringH(s, cx, gy + 2.8D, cz, pr * 0.85F, main, f * in * 0.6F);
                    if (fin) {
                        glow(s, cx, cy + 2.0D, cz, 6.0F * f, core, f * in);
                    }
                }
                for (int k = 0; k < 10; k++) {
                    float ph = (a / 25.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU + ph;
                    float d = r * 0.3F + ph * r * 0.8F;
                    sprite(s, VfxSprite.NOTE, cx + cos(ang) * d, cy + 1.0D + ph * 3.0D, cz + sin(ang) * d, 0.45F,
                            srand(seed, k, 3) * 0.4F, k % 2 == 0 ? main : acc, bump(ph, 0.2F) * in);
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static void fungus(VfxSink s, double x, double y, double z, float h, int cap, float alpha) {
        streak(s, x, y, z, x, y + h, z, 0.14F, 0.1F, 0xEDE3C8, alpha);
        shade(s, VfxSprite.GLOW, x, y + h, z, h * 0.75F, 0.0F, cap, alpha * 0.8F);
        glow(s, x, y + h + 0.05D, z, h * 0.6F, 0xC77DFF, alpha * 0.35F);
    }

    private static void whirl(VfxSink s, double cx, double cy, double cz, float r, float a, float in, int seed, boolean big) {
        double gy = cy + 0.08D;
        flat(s, VfxSprite.SPIRAL, cx, gy, cz, r * 1.25F, a * 0.08F, DEEP, 0.85F * in, ALPHA);
        flat(s, VfxSprite.SPIRAL, cx, gy + 0.03D, cz, r * 1.1F, a * 0.11F + 1.0F, LIGHT, 0.6F * in, ADD);
        shade(s, VfxSprite.GLOW, cx, gy + 0.1D, cz, r * 0.35F, 0.0F, 0x06204A, 0.7F * in);
        int n = big ? 16 : 10;
        for (int k = 0; k < n; k++) {
            float ph = (a / 40.0F + k / (float) n) % 1.0F;
            float rr = r * (1.1F - ph * 0.95F);
            float ang = a * (0.08F + 0.2F * ph) + k * TAU / n;
            float span = 0.5F + 0.4F * (1.0F - ph);
            double ax = cx + cos(ang) * rr, az = cz + sin(ang) * rr;
            double bx = cx + cos(ang + span) * rr, bz = cz + sin(ang + span) * rr;
            streak(s, bx, gy + 0.15D, bz, ax, gy + 0.15D, az, 0.45F * (1.0F - ph) + 0.1F, 0.05F, FOAM, 0.7F * in);
        }
        tornado(s, cx, cy - 0.5D, cz, big ? 5.0F : 2.5F, 0.25F, r * (big ? 0.4F : 0.3F), a, -2.0F, DEEP, LIGHT, FOAM,
                0.55F * in, seed, VfxSprite.BUBBLE);
        for (int k = 0; k < 8; k++) {
            float ph = (a / 16.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU + a * 0.1F;
            float d = r * (1.0F - ph) * 0.9F;
            sprite(s, VfxSprite.DROP, cx + cos(ang) * d, gy + 0.4D + sin(ph * 3.0F) * 0.5D, cz + sin(ang) * d, 0.22F, 0.0F,
                    LIGHT, bump(ph, 0.3F) * in);
        }
    }

    private static void giantMeteor(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                    float in, int seed, float dirX, float dirZ, int core, int main, int acc) {
        double gy = cy + 0.05D;
        float mr = 3.0F + r * 0.18F;
        if (a < METEOR_FALL) {
            float t = a / METEOR_FALL;
            float e = t * t * (1.5F - 0.5F * t);
            double sx = cx - dirX * 30.0D, sy = cy + 48.0D, sz = cz - dirZ * 30.0D;
            double x = sx + (cx - sx) * e, y = sy + (cy + mr * 0.5D - sy) * e, z = sz + (cz - sz) * e;
            float dx = (float) (cx - sx), dy = (float) (cy - sy), dz = (float) (cz - sz);
            float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= l;
            dy /= l;
            dz /= l;
            hotBeam(s, x - dx * 18.0D, y - dy * 18.0D, z - dz * 18.0D, x, y, z, mr * 0.9F, core, main, 0.55F * in);
            underBeam(s, x - dx * 28.0D, y - dy * 28.0D, z - dz * 28.0D, x, y, z, mr * 1.6F, 0x3A2418, 0.35F * in);
            fireball(s, x, y, z, dx, dy, dz, mr, a, core, main, acc, 0x2A1A14, in, seed, null, 0);
            for (int k = 0; k < 10; k++) {
                FormPrims.cube(s, x + srand(seed, k, 1) * mr * 0.6D, y + srand(seed, k, 2) * mr * 0.6D,
                        z + srand(seed, k, 3) * mr * 0.6D, mr * 0.45F, a * 0.05F + k, k, 0x4A3020, in);
            }
            flat(s, VfxSprite.GLOW, cx, gy + 0.1D, cz, r * (0.3F + 0.8F * t), 0.0F, 0x000000, 0.55F * in * t, ALPHA);
            ringH(s, cx, gy + 0.1D, cz, r * (1.3F - 0.3F * t), 0xFF3020, (0.5F + 0.5F * sin(a * 0.8F)) * in);
            rune(s, cx, gy, cz, r, a * 0.03F, main, acc, 0.4F * in);
        } else {
            float t = clamp01((a - METEOR_FALL) / Math.max(1.0F, life - METEOR_FALL));
            float f = 1.0F - t;
            flat(s, VfxSprite.CRACK, cx, gy, cz, r * 1.2F, seed, 0x1A0E08, 0.9F * in, ALPHA);
            flat(s, VfxSprite.CRACK, cx, gy + 0.02D, cz, r * 1.2F, seed, 0xFF6A1A, 0.7F * in * f, ADD);
            flameRing(s, cx, gy, cz, r * 0.7F, 1.6F * f + 0.4F, a, main, acc, core, in * f, seed);
            flameRing(s, cx, gy, cz, r * 0.35F, 2.2F * f + 0.4F, a, main, acc, core, in * f, seed + 3);
            for (int k = 0; k < 6; k++) {
                float ang = k * TAU / 6.0F + seed;
                double x = cx + cos(ang) * r * 0.5D, z = cz + sin(ang) * r * 0.5D;
                float ph = (a / 30.0F + k / 6.0F) % 1.0F;
                shade(s, VfxSprite.SMOKE, x, cy + 1.0D + ph * 6.0D, z, 2.5F + ph * 2.0F, ang, 0x2A2020, 0.4F * in * (1.0F - ph));
            }
            if (a - METEOR_FALL < 16.0F) {
                float b = (a - METEOR_FALL) / 16.0F;
                mushroom(s, cx, cy, cz, 10.0F + r * 0.4F, r * 0.5F, b, a, core, main, 0x3A3030, in * (1.0F - b * 0.5F), seed);
            }
        }
    }

    private static void rift(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r, float in,
                             int seed, float dirX, float dirZ, float range, int main) {
        double gy = cy + 0.06D;
        float len = Math.max(14.0F, Math.min(34.0F, range));
        float p = easeOutCubic(clamp01(a / RIFT_OPEN));
        float w = Math.max(2.0F, r * 0.3F);
        float end = len * p;
        float fade = clamp01((life - a) / 10.0F);
        int rock = VfxColor.lerpRgb(st.shadow, st.accent, 0.45F);
        for (float d = 0.0F; d < end; d += 1.6F) {
            double x = cx + dirX * d, z = cz + dirZ * d;
            flat(s, VfxSprite.CRACK, x, gy, z, w * 1.1F, (int) d * 7 + seed, 0x120A06, 0.95F * in * fade, ALPHA);
            flat(s, VfxSprite.CRACK, x, gy + 0.02D, z, w * 0.8F, (int) d * 7 + seed, 0xFF7A2A, 0.55F * in * fade, ADD);
            int k = (int) (d / 1.6F);
            if (k % 2 == 0) {
                float h = (2.0F + (k % 4 == 0 ? 2.0F : 0.0F)) * fade;
                for (int side = -1; side <= 1; side += 2) {
                    spike(s, x - dirZ * (w + 1.2F) * side, cy, z + dirX * (w + 1.2F) * side, h, 0.7F, k * 1.3F, 0.0F, 0.0F,
                            rock, st.accent, in);
                }
            }
        }
        // rubble thrown up at the opening front
        if (a < RIFT_OPEN + 6.0F) {
            double fx = cx + dirX * end, fz = cz + dirZ * end;
            for (int k = 0; k < 6; k++) {
                float ph = ((a + k * 2.0F) % 8.0F) / 8.0F;
                FormPrims.cube(s, fx + srand(seed, k, 1) * w, cy + Math.sin(ph * Math.PI) * 3.0D, fz + srand(seed, k, 2) * w,
                        0.5F, a * 0.2F + k, k, rock, in * (1.0F - ph));
            }
            glow(s, fx, cy + 0.5D, fz, 2.5F, main, 0.6F * in);
        }
        for (int i = 0; i < 2; i++) {
            float at = i == 0 ? 45.0F : 75.0F;
            float t = (a - at) / 10.0F;
            if (t >= 0.0F && t < 1.0F) {
                for (float d = 0.0F; d < len; d += 3.0F) {
                    glow(s, cx + dirX * d, cy + 0.6D + t * 1.5D, cz + dirZ * d, w * 1.2F, 0xC9A26B, (1.0F - t) * in * 0.6F);
                }
            }
        }
    }

    // ================================================================== status VFX on afflicted entities

    /**
     * Light element signature drawn on an entity hit by a spell (0.10.0), lasting the status time.
     * {@code t} 0..1 over the effect life, {@code h} entity height, {@code w} entity width.
     */
    public static void afflict(VfxSink s, ElementStyle st, double x, double y, double z, float h, float w, float a, float t,
                               int seed) {
        float in = clamp01(a / 3.0F) * clamp01((1.0F - t) * 6.0F);
        if (in <= 0.02F) {
            return;
        }
        VfxPrims.begin(st);
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        float rw = Math.max(0.35F, w * 0.6F);
        switch (st.id) {
            case "fire", "lava", "phoenix", "solar", "explosion", "dragon" -> {
                for (int k = 0; k < 5; k++) {
                    float ph = (a / 9.0F + k / 5.0F) % 1.0F;
                    float ang = k * TAU / 5.0F + a * 0.05F;
                    sprite(s, VfxSprite.FLAME, x + cos(ang) * rw * 0.6F, y + ph * h * 0.9F, z + sin(ang) * rw * 0.6F,
                            0.35F * (1.0F - ph) + 0.1F, ph, k % 2 == 0 ? main : acc, in * (1.0F - ph));
                }
                for (int k = 0; k < 3; k++) {
                    float ph = (a / 14.0F + rand(seed, k, 1)) % 1.0F;
                    sprite(s, VfxSprite.GLOW, x + srand(seed, k, 2) * rw, y + h * (0.5F + ph), z + srand(seed, k, 3) * rw, 0.08F,
                            0.0F, 0xFFD23F, in * (1.0F - ph));
                }
            }
            case "water", "slime", "acid" -> {
                for (int k = 0; k < 4; k++) {
                    float ph = (a / 12.0F + k / 4.0F) % 1.0F;
                    float ang = rand(seed, k, 1) * TAU;
                    sprite(s, VfxSprite.DROP, x + cos(ang) * rw, y + h * (0.9F - ph * 0.9F), z + sin(ang) * rw, 0.14F, 0.0F,
                            acc, in * (1.0F - ph));
                }
                ringH(s, x, y + 0.05D, z, rw * (1.0F + 0.2F * sin(a * 0.3F)), main, 0.4F * in);
            }
            case "grass", "nature", "creation" -> {
                for (int k = 0; k < 3; k++) {
                    float ang = k * TAU / 3.0F + seed;
                    tentacle(s, x + cos(ang) * rw * 0.8F, y, z + sin(ang) * rw * 0.8F, h * 0.55F * clamp01(a / 4.0F), 0.12F, a,
                            seed + k * 7, BARK, LEAFC, in, false, VfxSprite.LEAF);
                }
                ringH(s, x, y + 0.05D, z, rw * 1.1F, main, 0.45F * in);
            }
            case "wind" -> {
                for (int k = 0; k < 3; k++) {
                    double ry = y + h * (0.25F + 0.3F * k);
                    float rot = a * 0.4F + k * 2.0F;
                    float rr = rw * (1.1F + 0.15F * k);
                    streak(s, x + cos(rot) * rr, ry, z + sin(rot) * rr, x + cos(rot + 1.2F) * rr, ry + 0.1D,
                            z + sin(rot + 1.2F) * rr, 0.2F, 0.02F, k == 1 ? acc : main, in);
                }
            }
            case "storm", "plasma", "technology" -> {
                int ls = seed + (int) (a / 2.0F) * 11;
                for (int k = 0; k < 2; k++) {
                    double ax = x + srand(ls, k, 1) * rw, ay = y + rand(ls, k, 2) * h, az = z + srand(ls, k, 3) * rw;
                    bolt(s, ax, ay, az, ax + srand(ls, k, 4) * 0.7D, ay + srand(ls, k, 5) * 0.7D, az + srand(ls, k, 6) * 0.7D,
                            ls + k, 0.03F, main, in);
                }
                glow(s, x, y + h * 0.5D, z, h * 0.5F, main, 0.12F * in * (0.5F + 0.5F * sin(a * 1.3F)));
            }
            case "earth", "gravity" -> {
                for (int k = 0; k < 4; k++) {
                    float ph = (a / 10.0F + k / 4.0F) % 1.0F;
                    float ang = k * TAU / 4.0F + seed;
                    FormPrims.cube(s, x + cos(ang) * rw * 1.1F, y + 0.1D + Math.sin(ph * Math.PI) * 0.4D,
                            z + sin(ang) * rw * 1.1F, 0.14F, a * 0.1F + k, k, VfxColor.lerpRgb(st.shadow, st.accent, 0.5F), in);
                }
                flat(s, VfxSprite.CRACK, x, y + 0.04D, z, rw * 1.4F, seed, st.shadow, 0.6F * in, ALPHA);
            }
            case "sound" -> {
                float ph = (a / 10.0F) % 1.0F;
                ringH(s, x, y + h * 1.05D, z, rw * (0.4F + 0.6F * ph), main, in * (1.0F - ph));
                sprite(s, VfxSprite.NOTE, x + cos(a * 0.2F) * rw, y + h + 0.2D + 0.15D * sin(a * 0.3F), z + sin(a * 0.2F) * rw,
                        0.25F, 0.0F, acc, in);
                // stun stars
                for (int k = 0; k < 3; k++) {
                    float ang = a * 0.25F + k * TAU / 3.0F;
                    sprite(s, VfxSprite.STAR, x + cos(ang) * rw * 0.7F, y + h + 0.15D, z + sin(ang) * rw * 0.7F, 0.13F, 0.0F,
                            0xFFF36B, in);
                }
            }
            case "ice", "crystal", "aurora" -> {
                for (int k = 0; k < 3; k++) {
                    float ang = k * TAU / 3.0F + seed;
                    sprite(s, VfxSprite.SNOWFLAKE, x + cos(ang + a * 0.05F) * rw, y + h * (0.3F + 0.25F * k),
                            z + sin(ang + a * 0.05F) * rw, 0.18F, a * 0.05F, acc, 0.8F * in);
                }
            }
            case "darkness", "nightmare", "void", "reaper", "space" -> {
                shade(s, VfxSprite.SMOKE, x, y + h * 0.5D, z, h * 0.7F, a * 0.02F, st.shadow, 0.3F * in);
                for (int k = 0; k < 3; k++) {
                    float ph = (a / 16.0F + k / 3.0F) % 1.0F;
                    sprite(s, VfxSprite.GLOW, x + srand(seed, k, 1) * rw, y + ph * h, z + srand(seed, k, 2) * rw, 0.12F, 0.0F,
                            main, in * (1.0F - ph));
                }
            }
            default -> {
                for (int k = 0; k < 4; k++) {
                    float ph = (a / 14.0F + k / 4.0F) % 1.0F;
                    float ang = k * TAU / 4.0F + a * 0.08F;
                    sprite(s, st.motif, x + cos(ang) * rw, y + ph * h, z + sin(ang) * rw, 0.16F, ph * 2.0F,
                            k % 2 == 0 ? main : acc, in * bump(ph, 0.3F));
                }
            }
        }
    }
}
