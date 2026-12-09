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
import static com.placeholder.modid.elementalbg.client.vfx.VfxColor.argb;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ADD;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ALPHA;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.flat;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.glow;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringH;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringN;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.shade;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sprite;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.streak;

/**
 * 0.27.1: Gravity skill 6 (Thiên Thạch Trọng Lực) after the user's "Doomsday Meteor" reference (three.js, MIT,
 * 00GameDevs; look only, no code). Storm clouds gather and light up, a dark boulder with a molten underside falls
 * through wind rings while a vortex spins on the ground, it lands in dust and spreading magma cracks, then detonates
 * into a fireball dome with shock rings, leaving a glowing crater under red smoke.
 * <p>
 * Server timing and sizes are unchanged ({@link ZoneTimings3}: hover at 28 blocks until 30, land at 50, life 100;
 * zone radius r; boulder radius {@code (1.6 + r * 0.2) * 0.75}). The detonation is visual only, 12 ticks after the
 * landing. Lodestone adds the moving parts (see {@code client.fx.GravityParticles}).
 */
public final class DoomsdayMeteorForms {
    // palette of the reference; swap here to recolour the whole skill
    public static final int HOT = 0xFFF4C4;
    public static final int MID = 0xFF5E14;
    public static final int DEEP = 0xA80B14;
    public static final int MAGMA = 0xFF3B0A;
    public static final int CLOUD = 0x1E223D;
    public static final int CLOUD_LIT = 0x6A6E88;
    public static final int WIND = 0xFFFFFF;
    public static final int ROCK = 0x161214;
    public static final int ROCK_LIT = 0x2A1E1C;
    public static final int DUST = 0x2E2420;
    // 0.27.2 tints for the shaded sprites (their RGB already holds the light, so tints are the lit colour)
    public static final int CLOUD_GREY = 0x8088AC;
    public static final int CLOUD_PINK = 0xF2AEBE;
    public static final int DUST_CLOUD = 0x564A5C;
    public static final int ROCK_TINT = 0x5C4A46;
    public static final int FIRE_YELLOW = 0xFFC24A;
    public static final int FIRE_CROWN = 0xD2301A;
    public static final int SMOKE_RED = 0xE0441E;

    /** Visual-only detonation, ticks after {@link ZoneTimings3#METEOR_LAND}. */
    public static final int DETONATE_AFTER = 12;

    private DoomsdayMeteorForms() {
    }

    public static float boulderRadius(float r) {
        return (1.6F + r * 0.2F) * 0.75F;
    }

    public static void paint(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in,
                             int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float land = ZoneTimings3.METEOR_LAND;
        float det = land + DETONATE_AFTER;
        float size = boulderRadius(r);
        float fade = clamp01((life - a) / 16.0F);
        float appear = clamp01(a / 12.0F);
        float falling = clamp01((a - ZoneTimings3.METEOR_FALL_START) / (land - ZoneTimings3.METEOR_FALL_START));

        // ---- storm clouds over the spot, lit red from below as the meteor nears
        float cloudA = in * appear * clamp01((det + 6.0F - a) / 10.0F);
        float heat = a < land ? 0.25F + 0.75F * falling : 1.0F;
        clouds(s, cx, gy + 24.0D, cz, size, a, cloudA, heat, seed);

        if (a < land) {
            // ---- ground vortex and wind around lifted targets
            float vort = in * appear * (0.35F + 0.65F * falling);
            flat(s, VfxSprite.SPIRAL, cx, gy + 0.08D, cz, r * 0.95F, -a * 0.12F, WIND, 0.32F * vort, ADD);
            flat(s, VfxSprite.SPIRAL, cx, gy + 0.1D, cz, r * 0.6F, -a * 0.2F + 1.3F, WIND, 0.25F * vort, ADD);
            flat(s, VfxSprite.GLOW, cx, gy + 0.06D, cz, r * 1.2F, 0.0F, DUST, 0.35F * vort, ALPHA);
            ringH(s, cx, gy + 0.2D, cz, r * (0.9F - 0.2F * falling), WIND, 0.3F * vort);
            for (int i = 0; i < 8; i++) {
                points.point(i, GravityForms.P);
                if (Double.isNaN(GravityForms.P[1])) {
                    break;
                }
                double px = GravityForms.P[0];
                double py = GravityForms.P[1];
                double pz = GravityForms.P[2];
                ringH(s, px, py - 0.4D + 0.25D * sin(a * 0.5F + i), pz, 0.7F, WIND, 0.45F * in);
                ringH(s, px, py - 0.9D + 0.25D * sin(a * 0.5F + i + 1.5F), pz, 0.55F, MID, 0.35F * in);
            }

            // ---- the falling boulder
            double my = gy + ZoneTimings3.meteorHeight(a);
            boulder(s, cx, my, cz, size * appear, a, in * appear, falling, seed);
            if (falling > 0.0F) {
                // speed streaks behind it and wind rings sliding up its body
                for (int k = 0; k < 10; k++) {
                    float ang = k * TAU / 10.0F + rand(seed, k, 3);
                    double ox = cos(ang) * size * (0.7F + 0.4F * rand(seed, k, 4));
                    double oz = sin(ang) * size * (0.7F + 0.4F * rand(seed, k, 4));
                    double len = size * (2.0F + 3.0F * falling) * (0.6F + 0.4F * rand(seed, k, 5));
                    streak(s, cx + ox, my + size * 0.5D, cz + oz, cx + ox, my + size * 0.5D + len, cz + oz, 0.12F, 0.0F,
                            k % 3 == 0 ? HOT : WIND, 0.5F * in * falling);
                }
                for (int k = 0; k < 3; k++) {
                    float ph = (a * 0.18F + k / 3.0F) % 1.0F;
                    ringH(s, cx, my - size * 0.6D + size * 2.2D * ph, cz, size * (1.05F + 0.5F * ph), WIND,
                            0.55F * in * falling * (1.0F - ph));
                }
                // ground lights up under the incoming fire
                flat(s, VfxSprite.GLOW, cx, gy + 0.07D, cz, r * (0.4F + 0.6F * falling), 0.0F, MID, 0.45F * in * falling, ADD);
            }
            return;
        }

        float t = a - land;
        // ---- landing: magma cracks spread, dust billows, the half-buried boulder glows
        float spread = easeOutCubic(clamp01(t / 10.0F));
        cracks(s, cx, gy, cz, r * (0.35F + 0.75F * spread), in * fade, seed, a);
        if (a < det + 4.0F) {
            float sink = clamp01(t / 4.0F);
            float glowUp = clamp01(t / DETONATE_AFTER);
            boulder(s, cx, gy + size * (0.9F - 0.5F * sink), cz, size, a, in * clamp01((det + 4.0F - a) / 4.0F),
                    1.0F + glowUp, seed);
            if (t < 8.0F) {
                float f = 1.0F - t / 8.0F;
                glow(s, cx, gy + 1.2D, cz, size * 2.0F, HOT, 0.7F * in * f * f);
                ringH(s, cx, gy + 0.2D, cz, Math.min(r, size * 3.5F) * (0.15F + 0.85F * (t / 8.0F)), HOT, in * f);
            }
            // dark dust dome thrown up by the impact (the reference's grey-violet billow)
            float dustA = in * (1.0F - clamp01((t - 8.0F) / 10.0F));
            shade(s, VfxSprite.CUMULUS, cx, gy + size * (0.6F + 1.2F * spread), cz, size * (0.8F + 1.6F * spread), 0.0F,
                    DUST_CLOUD, 0.85F * dustA);
            for (int k = 0; k < 9; k++) {
                float ang = k * TAU / 9.0F + rand(seed, k, 6);
                float d = Math.min(r, size * 3.0F) * (0.25F + 0.6F * spread) * (0.7F + 0.3F * rand(seed, k, 7));
                shade(s, VfxSprite.CUMULUS, cx + cos(ang) * d, gy + 0.8D + spread * 1.5D, cz + sin(ang) * d,
                        size * (0.6F + 0.7F * spread), (rand(seed, k, 8) - 0.5F) * 0.4F, DUST_CLOUD, 0.75F * dustA);
            }
        }
        // ---- detonation: fireball dome, shock rings, debris
        if (a >= det) {
            float d = a - det;
            float grow = easeOutCubic(clamp01(d / 10.0F));
            float burn = clamp01(1.0F - (d - 8.0F) / 18.0F);
            fireball(s, cx, gy, cz, Math.min(r * 0.6F, size * 2.4F) * grow, a, in * burn * fade, seed);
            for (int k = 0; k < 3; k++) {
                float ph = clamp01((d - k * 3.0F) / 14.0F);
                if (ph > 0.0F && ph < 1.0F) {
                    ringH(s, cx, gy + 0.3D + k * 0.8D, cz, Math.min(r, size * 3.5F) * (0.3F + 0.9F * ph), k == 0 ? HOT : MID,
                            in * (1.0F - ph));
                }
            }
            if (d < 14.0F) {
                float f = 1.0F - d / 14.0F;
                ringN(s, cx, gy + r * 0.35D, cz, 0.0F, 1.0F, 0.0F, Math.min(r * 0.6F, size * 2.4F) * (1.0F + 0.8F * (d / 14.0F)), 0.0F, MID, 0.5F * in * f);
                for (int k = 0; k < 12; k++) {
                    float ang = rand(seed, k, 8) * TAU;
                    float sp = 0.5F + rand(seed, k, 9);
                    float dd = r * (d / 14.0F) * sp;
                    double h = d * 0.35F * sp - 0.02F * d * d;
                    cube(s, cx + cos(ang) * dd, gy + Math.max(0.3D, h), cz + sin(ang) * dd, 0.3F + 0.25F * rand(seed, k, 10),
                            a * 0.2F + k, a * 0.15F + k, k % 2 == 0 ? ROCK : ROCK_LIT, in * f);
                }
            }
            // ---- aftermath: glowing crater core and red smoke rising
            float after = clamp01((d - 6.0F) / 10.0F);
            flat(s, VfxSprite.GLOW, cx, gy + 0.09D, cz, Math.min(r * 0.4F, size * 1.4F), 0.0F, HOT, 0.7F * in * fade * after, ADD);
            flat(s, VfxSprite.GLOW, cx, gy + 0.08D, cz, Math.min(r * 0.7F, size * 2.6F), 0.0F, MAGMA, 0.55F * in * fade * after, ADD);
            // the molten core seen from the side: a low dome of light over the crater
            sprite(s, VfxSprite.GLOW, cx, gy + 0.6D, cz, size * 1.2F, 0.0F, MAGMA, 0.4F * in * fade * after);
            sprite(s, VfxSprite.GLOW, cx, gy + 0.4D, cz, size * 0.8F, 0.0F, HOT, 0.6F * in * fade * after);
            for (int k = 0; k < 14; k++) {
                float ph = ((a - det) / 28.0F + rand(seed, k, 11)) % 1.0F;
                float ang = rand(seed, k, 12) * TAU;
                float dd = Math.min(r, size * 3.0F) * (0.3F + 0.6F * rand(seed, k, 13));
                // red smoke columns: shaded billows that cool from fire-red to soot as they rise
                shade(s, VfxSprite.BILLOW, cx + cos(ang) * dd, gy + 1.0D + ph * 7.0D, cz + sin(ang) * dd,
                        size * (0.55F + 0.7F * ph), k + a * 0.03F, ph < 0.45F ? SMOKE_RED : (ph < 0.75F ? DEEP : 0x3A1010),
                        0.9F * in * fade * after * bump(ph, 0.25F));
                sprite(s, VfxSprite.GLOW, cx + cos(ang) * dd, gy + 1.0D + ph * 7.0D, cz + sin(ang) * dd,
                        1.2F + ph, 0.0F, MID, 0.25F * in * fade * after * (1.0F - ph));
            }
        }
    }

    /** Dark rock with a molten, flaming underside. {@code heat} 0..2: 0 cold, 1 full fall, 2 about to burst. */
    private static void boulder(VfxSink s, double x, double y, double z, float R, float a, float alpha, float heat,
                                int seed) {
        if (alpha <= 0.01F || R <= 0.05F) {
            return;
        }
        float hot = clamp01(heat);
        float burst = clamp01(heat - 1.0F);
        // flame tongues licking up round the lower half, behind the rock
        for (int k = 0; k < 8; k++) {
            float ang = k * TAU / 8.0F + a * 0.05F;
            add(s, VfxSprite.FLAME, x + cos(ang) * R * 0.8D, y - R * 0.55D + R * 0.2D * hot, z + sin(ang) * R * 0.8D,
                    R * (0.5F + 0.3F * hot), 0.0F, k % 2 == 0 ? MID : MAGMA, alpha * (0.2F + 0.35F * hot));
        }
        // the rock itself: a faceted shaded silhouette (RGB of the sprite carries the light) plus a darker second
        // layer slightly rotated so the outline is never a clean polygon
        shade(s, VfxSprite.BOULDER, x, y, z, R * 1.2F, a * 0.015F + seed, ROCK_TINT, alpha);
        shade(s, VfxSprite.BOULDER, x, y - R * 0.05D, z, R * 1.05F, -a * 0.01F + seed * 1.7F, ROCK, 0.6F * alpha);
        // molten underside: shaded billows glowing through the bottom of the rock
        add(s, VfxSprite.BILLOW, x, y - R * 0.5D, z, R * (0.85F + 0.15F * hot), a * 0.02F, MAGMA,
                alpha * (0.35F + 0.45F * hot));
        add(s, VfxSprite.BILLOW, x, y - R * 0.7D, z, R * 0.6F, -a * 0.03F, HOT, alpha * (0.15F + 0.4F * hot));
        // lava veins across the body, brighter as it heats
        add(s, VfxSprite.FISSURE, x, y - R * 0.15D, z, R * 1.15F, a * 0.015F + seed, MAGMA,
                alpha * (0.35F + 0.4F * hot + 0.3F * burst));
        if (burst > 0.0F) {
            add(s, VfxSprite.FISSURE, x, y - R * 0.1D, z, R * 1.2F, seed * 0.7F, HOT, alpha * 0.7F * burst);
            glow(s, x, y, z, R * (0.8F + 0.6F * burst), HOT, alpha * 0.35F * burst);
        }
        glow(s, x, y - R * 1.0D, z, R * 0.5F, HOT, alpha * (0.2F + 0.3F * hot));
    }

    /** Storm-cloud deck: lit cumulus puffs, grey-blue inside, pink-lit at the rim, red underneath as it heats. */
    private static void clouds(VfxSink s, double x, double y, double z, float size, float a, float alpha, float heat,
                               int seed) {
        if (alpha <= 0.01F) {
            return;
        }
        // many smaller puffs in a broad ring (dense like the reference's cloud bank), plus a few big ones on top
        for (int k = 0; k < 34; k++) {
            boolean big = k < 6;
            float ang = rand(seed, k, 20) * TAU + a * 0.004F;
            float u = rand(seed, k, 21);
            float d = size * (big ? 0.5F + 1.2F * u : 0.6F + 2.6F * (float) Math.sqrt(u));
            double px = x + cos(ang) * d;
            double pz = z + sin(ang) * d;
            double py = y + (rand(seed, k, 22) - 0.3F) * 3.0D + (big ? 3.0D : 0.0D) - d * 0.1D;
            float sz = size * (big ? 1.1F + 0.5F * rand(seed, k, 23) : 0.55F + 0.45F * rand(seed, k, 23));
            float in = alpha * clamp01(a / 6.0F - rand(seed, k, 24) * 0.8F);
            boolean rim = !big && d > size * 1.7F && k % 3 != 0;
            // keep rotation near 0: the sprite's light comes from the top
            float rot = (rand(seed, k, 25) - 0.5F) * 0.35F;
            shade(s, VfxSprite.CUMULUS, px, py, pz, sz, rot, rim ? CLOUD_PINK : CLOUD_GREY, 0.95F * in);
            if (k % 2 == 0) {
                // fire light bouncing on the underside
                add(s, VfxSprite.CUMULUS, px, py - sz * 0.15D, pz, sz * 0.9F, rot + 3.14159F, k % 4 == 0 ? MID : DEEP,
                        0.2F * in * heat);
            }
        }
    }

    private static void add(VfxSink s, int sprite, double x, double y, double z, float size, float rot, int rgb,
                            float a) {
        if (a > 0.01F && size > 0.005F) {
            s.sprite(sprite, x, y, z, size, rot, argb(clamp01(a), rgb), ADD);
        }
    }

    /** Spreading magma cracks on the ground. */
    private static void cracks(VfxSink s, double x, double gy, double z, float r, float alpha, int seed, float a) {
        if (alpha <= 0.01F) {
            return;
        }
        float pulse = 0.85F + 0.15F * sin(a * 0.3F);
        flat(s, VfxSprite.GLOW, x, gy + 0.03D, z, r * 1.05F, 0.0F, 0x0A0404, 0.7F * alpha, ALPHA);
        flat(s, VfxSprite.FISSURE, x, gy + 0.05D, z, r, seed, 0x000000, 0.6F * alpha, ALPHA);
        flat(s, VfxSprite.FISSURE, x, gy + 0.06D, z, r, seed, MAGMA, alpha * pulse, ADD);
        flat(s, VfxSprite.FISSURE, x, gy + 0.065D, z, r * 0.98F, seed, HOT, 0.45F * alpha * pulse, ADD);
        flat(s, VfxSprite.FISSURE, x, gy + 0.055D, z, r * 0.7F, seed + 2.1F, MID, 0.6F * alpha * pulse, ADD);
    }

    /** Fireball dome: shaded billows, yellow-hot low and inside, orange body, deep red crown and rim. */
    private static void fireball(VfxSink s, double x, double gy, double z, float R, float a, float alpha, int seed) {
        if (alpha <= 0.01F || R <= 0.1F) {
            return;
        }
        for (int k = 0; k < 20; k++) {
            float ang = rand(seed, k, 30) * TAU + a * 0.01F;
            float el = rand(seed, k, 31) * 1.35F;
            double px = x + cos(ang) * cos(el) * R * 0.72D;
            double py = gy + sin(el) * R * 0.72D + R * 0.12D;
            double pz = z + sin(ang) * cos(el) * R * 0.72D;
            float sz = R * (0.5F + 0.3F * rand(seed, k, 32));
            int body = el > 0.95F ? FIRE_CROWN : (el > 0.45F ? MID : FIRE_YELLOW);
            float rot = k * 1.3F + a * (k % 2 == 0 ? 0.02F : -0.02F);
            shade(s, VfxSprite.BILLOW, px, py, pz, sz, rot, body, (0.75F + 0.2F * rand(seed, k, 33)) * alpha);
            if (el < 0.7F) {
                // incandescent core showing through the lower billows
                add(s, VfxSprite.BILLOW, px, py, pz, sz * 0.7F, rot + 1.0F, HOT, 0.2F * alpha);
            }
        }
        // rolling base ring, the hottest part of the reference
        for (int k = 0; k < 8; k++) {
            float ang = k * TAU / 8.0F + a * 0.02F;
            shade(s, VfxSprite.BILLOW, x + cos(ang) * R * 0.62D, gy + R * 0.2D, z + sin(ang) * R * 0.62D, R * 0.45F,
                    k * 0.9F + a * 0.05F, FIRE_YELLOW, 0.85F * alpha);
        }
        glow(s, x, gy + R * 0.3D, z, R * 0.5F, HOT, 0.25F * alpha);
        flat(s, VfxSprite.GLOW, x, gy + 0.1D, z, R * 1.2F, 0.0F, MID, 0.3F * alpha, ADD);
    }
}
