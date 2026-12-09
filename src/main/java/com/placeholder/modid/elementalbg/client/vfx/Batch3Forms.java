package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.SpellShape;
import com.placeholder.modid.elementalbg.spell.ZoneTimings3;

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
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.shade;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sprite;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.streak;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.underBeam;

/**
 * 0.12.0 batch 3 shapes (Gravity, Light, Darkness, Nightmare, Time, Phoenix, Dragon). Pure Java like
 * the rest of the painter; timings come from {@link ZoneTimings3}, shared with the server. Zones that
 * tie visuals to nearby creatures (lift beams, phantom strikes, frozen clocks, shadow hands) read them
 * from the {@code points} source: index i = i-th nearby creature body centre, NaN when there is none.
 */
public final class Batch3Forms {
    private static final double[] P = new double[3];
    private static final float[] LANCE = new float[2];

    private static final int VOID = 0x14061E;
    private static final int GRAV = 0x9A5BFF;
    private static final int GRAV_HOT = 0xE2C8FF;
    private static final int HOLY = 0xFFF2B0;
    private static final int HOLY_HOT = 0xFFFFFF;
    private static final int SHADOW = 0x0A0610;
    private static final int UMBRA = 0x5B2A8C;
    private static final int DREAD = 0xB01E5A;
    private static final int DREAD_DARK = 0x22051A;
    private static final int CHRONO = 0x7FE3FF;
    private static final int BRASS = 0xE6C36A;
    private static final int FLAME = 0xFF7A1A;
    private static final int FLAME_HOT = 0xFFE08A;
    private static final int LIFE = 0x9CFF8A;
    private static final int DRAGON = 0xC8281E;
    private static final int DRAGON_HOT = 0xFFB040;
    private static final int SCALE = 0x3A0E0A;

    private Batch3Forms() {
    }

    /** @return true if the shape is one of batch 3's and was drawn. */
    static boolean zone(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float a, float life,
                        float r, float in, int seed, VfxPainter.PointSource points, float dirX, float dirZ) {
        double gy = cy + 0.05D;
        switch (sp.shape) {
            case GRAVITY_WELL -> {
                if (st.id.equals("gravity")) {
                    GravityForms.well(s, cx, cy, cz, a, life, r, in, seed);
                    return true;
                }
                float implode = life - ZoneTimings3.WELL_IMPLODE_BEFORE;
                float grow = easeOutCubic(clamp01(a / 10.0F));
                float pre = clamp01(1.0F - (a - implode) / 2.0F);
                gravityCircle(s, cx, gy, cz, r * grow, a, GRAV, GRAV_HOT, VOID, 0.45F * in * pre, false);
                double oy = cy + 1.4D;
                float core = (0.5F + 0.6F * grow + 0.3F * clamp01(a / implode)) * pre;
                ringedOrb(s, cx, oy, cz, core, a, GRAV_HOT, GRAV, 0xFFFFFF, VOID, in * pre, true);
                converge(s, st, seed, cx, oy, cz, 14, r * 1.6F, a, 18.0F, 0.22F, in * pre);
                for (int k = 0; k < 10; k++) {
                    // matter spiralling into the singularity
                    float ph = (a / 16.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU + ph * 4.0F;
                    float d = r * 1.5F * (1.0F - ph);
                    double x = cx + cos(ang) * d;
                    double z = cz + sin(ang) * d;
                    double y = oy + (rand(seed, k, 3) - 0.5F) * 2.0F * (1.0F - ph);
                    streak(s, x, y, z, x + cos(ang + 1.2F) * 0.6D, y, z + sin(ang + 1.2F) * 0.6D, 0.08F, 0.0F, GRAV,
                            in * pre * bump(ph, 0.2F));
                }
                float t = (a - implode) / ZoneTimings3.WELL_IMPLODE_BEFORE;
                if (t >= 0.0F && t < 1.0F) {
                    float e = easeOutCubic(t);
                    glow(s, cx, oy, cz, 2.5F + r * e, GRAV_HOT, in * (1.0F - t));
                    ringH(s, cx, gy + 0.2D, cz, r * (0.3F + 1.4F * e), GRAV, in * (1.0F - t));
                    ringN(s, cx, oy, cz, 0.0F, 0.0F, 1.0F, r * e, a * 0.1F, GRAV_HOT, 0.8F * in * (1.0F - t));
                    debris(s, st, seed, cx, gy, cz, 12, a - implode, t, 0.45F, 0.3F, 0.9F, in * (1.0F - t));
                }
                return true;
            }
            case GRAVITY_PRESS -> {
                if (st.id.equals("gravity")) {
                    GravityForms.press(s, cx, cy, cz, a, life, r, in, seed);
                    return true;
                }
                float fade = clamp01((life - a) / 10.0F);
                float drop = clamp01(a / ZoneTimings3.PRESS_SLAM);
                gravityCircle(s, cx, gy, cz, r, a, GRAV, GRAV_HOT, VOID, 0.45F * in * fade, true);
                // the invisible weight: a hex plate falling onto the circle, then pressing
                double py = gy + 0.4D + 6.0D * (1.0F - easeIn(drop)) + 0.15D * sin(a * 0.6F) * (drop >= 1.0F ? 1.0F : 0.0F);
                flat(s, VfxSprite.HEX, cx, py, cz, r * 0.95F, a * 0.01F, GRAV, 0.6F * in * fade, ADD);
                flat(s, VfxSprite.HEX, cx, py + 0.02D, cz, r * 0.95F, a * 0.01F, VOID, 0.45F * in * fade, ALPHA);
                for (int k = 0; k < 12; k++) {
                    float ph = (a / 8.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU;
                    float d = r * (float) Math.sqrt(rand(seed, k, 3));
                    double x = cx + cos(ang) * d;
                    double z = cz + sin(ang) * d;
                    double y = gy + 4.0D * (1.0F - ph);
                    streak(s, x, y + 1.2D, z, x, y, z, 0.0F, 0.08F, GRAV_HOT, 0.7F * in * fade * bump(ph, 0.3F));
                }
                if (a >= ZoneTimings3.PRESS_SLAM) {
                    flat(s, VfxSprite.CRACK, cx, gy + 0.02D, cz, r * 0.9F, seed * 0.3F, VOID, 0.8F * in * fade, ALPHA);
                    flat(s, VfxSprite.CRACK, cx, gy + 0.04D, cz, r * 0.7F, seed * 0.3F + 1.3F, GRAV, 0.6F * in * fade, ADD);
                    float t = (a - ZoneTimings3.PRESS_SLAM) / 10.0F;
                    if (t < 1.0F) {
                        ringH(s, cx, gy + 0.15D, cz, r * (0.5F + t), GRAV_HOT, in * (1.0F - t));
                        debris(s, st, seed, cx, gy, cz, 10, a - ZoneTimings3.PRESS_SLAM, t, 0.3F, 0.3F, 0.5F, in * (1.0F - t));
                    }
                }
                return true;
            }
            case GRAVITY_METEOR -> {
                if (st.id.equals("gravity")) {
                    DoomsdayMeteorForms.paint(s, cx, cy, cz, a, life, r, in, seed, points);
                    return true;
                }
                gravityMeteor(s, st, cx, cy, cz, a, life, r, in, seed, points);
                return true;
            }
            case FLASH_BURST -> {
                float at = ZoneTimings3.FLASH_AT;
                double oy = cy + 1.6D;
                if (a < at) {
                    float p = a / at;
                    glow(s, cx, oy, cz, 0.6F + 2.0F * p, HOLY, in * p);
                    sprite(s, VfxSprite.STAR, cx, oy, cz, 1.0F + 1.5F * p, a * 0.2F, HOLY_HOT, in * p);
                    converge(s, st, seed, cx, oy, cz, 12, r, a, at, 0.2F, in);
                    rune(s, cx, gy + 0.03D, cz, r * p, a * 0.05F, HOLY, 0xFFD36A, 0.6F * in * p);
                } else {
                    float t = (a - at) / (life - at);
                    float e = easeOutCubic(clamp01(t * 2.0F));
                    glow(s, cx, oy, cz, 2.0F + r * 0.6F * e, HOLY_HOT, in * (1.0F - t));
                    glow(s, cx, oy, cz, r * 1.1F, HOLY, 0.35F * in * (1.0F - t) * (1.0F - t));
                    sprite(s, VfxSprite.FLARE, cx, oy, cz, r * 0.9F, a * 0.05F, HOLY_HOT, in * (1.0F - t));
                    ringH(s, cx, gy + 0.1D, cz, r * (0.3F + 1.2F * e), HOLY, in * (1.0F - t));
                    for (int k = 0; k < 14; k++) {
                        float ang = k * TAU / 14.0F + seed;
                        float elev = srand(seed, k, 4) * 0.7F;
                        float len = r * (0.6F + 0.9F * e) * (0.7F + 0.3F * rand(seed, k, 5));
                        double ex = cx + cos(ang) * cos(elev) * len;
                        double ey = oy + sin(elev) * len;
                        double ez = cz + sin(ang) * cos(elev) * len;
                        streak(s, cx, oy, cz, ex, ey, ez, 0.35F, 0.0F, HOLY, 0.8F * in * (1.0F - t));
                    }
                }
                return true;
            }
            case SKY_LANCES -> {
                skyLances(s, st, cx, cy, cz, a, life, r, in, seed);
                return true;
            }
            case DARK_FOG -> {
                float fade = clamp01(a / 10.0F) * clamp01((life - a) / 14.0F);
                // the fog hugs the ground: a dark disc and low, heavy smoke (no tall dome)
                flat(s, VfxSprite.GLOW, cx, gy + 0.05D, cz, r * 1.2F, 0.0F, SHADOW, 0.85F * in * fade, ALPHA);
                flat(s, VfxSprite.SPIRAL, cx, gy + 0.07D, cz, r, a * 0.01F, UMBRA, 0.35F * in * fade, ADD);
                for (int k = 0; k < 18; k++) {
                    float ph = (a / 60.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU + a * 0.004F;
                    float d = r * (float) Math.sqrt(rand(seed, k, 3));
                    double x = cx + cos(ang) * d;
                    double z = cz + sin(ang) * d;
                    double y = gy + 0.5D + rand(seed, k, 4) * 1.6D + ph * 0.6D;
                    shade(s, VfxSprite.SMOKE, x, y, z, 2.2F + 1.4F * rand(seed, k, 5), ph * 2.0F + k, SHADOW,
                            0.8F * in * fade * bump(ph, 0.3F));
                    if (k % 2 == 0) {
                        shade(s, VfxSprite.CLOUD, x, y + 0.4D, z, 2.0F, k, 0x1A1024, 0.3F * in * fade * bump(ph, 0.5F));
                    }
                }
                // a few eyes blinking inside the fog
                for (int k = 0; k < 3; k++) {
                    float ph = (a / 40.0F + k / 3.0F) % 1.0F;
                    float ang = rand(seed, k, 7) * TAU;
                    double x = cx + cos(ang) * r * 0.6D;
                    double z = cz + sin(ang) * r * 0.6D;
                    sprite(s, VfxSprite.EYE, x, gy + 1.6D, z, 0.5F, 0.0F, UMBRA, in * fade * bump(ph, 0.5F));
                }
                return true;
            }
            case SHADOW_PIT -> {
                shadowPit(s, st, cx, cy, cz, a, life, r, in, seed);
                return true;
            }
            case ABYSS -> {
                abyss(s, st, cx, cy, cz, a, life, r, in, seed, points);
                return true;
            }
            case PHANTOM_AMBUSH -> {
                phantomAmbush(s, cx, cy, cz, a, life, r, in, seed, points);
                return true;
            }
            case NIGHTMARE_REALM -> {
                nightmareRealm(s, st, cx, cy, cz, a, life, r, in, seed, points);
                return true;
            }
            case SLOW_FIELD -> {
                float fade = clamp01(a / 8.0F) * clamp01((life - a) / 12.0F);
                flat(s, VfxSprite.GLOW, cx, gy + 0.03D, cz, r * 1.1F, 0.0F, 0x1A3A4A, 0.35F * in * fade, ALPHA);
                clockDial(s, cx, gy + 0.05D, cz, r, a, 0.15F, CHRONO, BRASS, in * fade);
                ringH(s, cx, gy + 0.08D, cz, r, CHRONO, 0.8F * in * fade);
                hourglass(s, cx, cy + 1.2D, cz, 2.4F, a, clamp01(a / life), BRASS, CHRONO, 0xFFE6A0, in * fade);
                for (int k = 0; k < 4; k++) {
                    float ang = k * TAU / 4.0F + a * 0.004F;
                    double x = cx + cos(ang) * r * 0.75D;
                    double z = cz + sin(ang) * r * 0.75D;
                    gear(s, x, gy + 1.4D + 0.3D * sin(a * 0.03F + k), z, -cos(ang), 0.0F, -sin(ang), 0.7F,
                            a * 0.01F * (k % 2 == 0 ? 1 : -1), BRASS, 0.6F * in * fade);
                }
                for (int k = 0; k < 14; k++) {
                    // dust hanging almost still in the air
                    float ph = (a / 120.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU;
                    float d = r * (float) Math.sqrt(rand(seed, k, 3));
                    sprite(s, VfxSprite.STAR, cx + cos(ang) * d, gy + 0.4D + rand(seed, k, 4) * 2.5D + ph * 0.4D,
                            cz + sin(ang) * d, 0.12F, ph, CHRONO, in * fade * bump(ph, 0.5F));
                }
                return true;
            }
            case TIME_COLLAPSE -> {
                timeCollapse(s, st, cx, cy, cz, a, life, r, in, seed, points);
                return true;
            }
            case HEALING_FLAME -> {
                float fade = clamp01(a / 6.0F) * clamp01((life - a) / 12.0F);
                rune(s, cx, gy + 0.03D, cz, r, a * 0.01F, FLAME, LIFE, 0.45F * in * fade);
                flameRing(s, cx, gy, cz, r, 1.3F, a, FLAME, FLAME_HOT, 0xFFFFFF, 0.8F * in * fade, seed);
                float pulse = (a % 10.0F) / 10.0F;
                ringH(s, cx, gy + 0.1D, cz, r * pulse, LIFE, (1.0F - pulse) * 0.7F * in * fade);
                if (a < 8.0F) {
                    float t = a / 8.0F;
                    ringH(s, cx, gy + 0.3D, cz, r * (0.3F + 0.9F * t), FLAME_HOT, in * (1.0F - t));
                    glow(s, cx, cy + 1.0D, cz, r * (1.0F - t), FLAME, in * (1.0F - t));
                }
                for (int k = 0; k < 10; k++) {
                    float ph = (a / 26.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU + ph;
                    float d = r * 0.9F * (float) Math.sqrt(rand(seed, k, 3));
                    double x = cx + cos(ang) * d;
                    double z = cz + sin(ang) * d;
                    double y = gy + 0.2D + ph * 3.0D;
                    sprite(s, k % 2 == 0 ? VfxSprite.FEATHER : VfxSprite.FLAME, x, y, z, 0.3F, ph * 2.0F + k,
                            k % 3 == 0 ? LIFE : FLAME_HOT, in * fade * bump(ph, 0.25F));
                }
                return true;
            }
            case PHOENIX_REBIRTH -> {
                phoenixRebirth(s, st, cx, cy, cz, a, life, r, in, seed, dirX, dirZ);
                return true;
            }
            case DRAGON_ROAR -> {
                float t = clamp01((a - ZoneTimings3.ROAR_AT + 2) / (life - ZoneTimings3.ROAR_AT + 2));
                float e = easeOutCubic(t);
                double my = cy + 1.6D;
                for (int k = 0; k < 4; k++) {
                    float tk = clamp01(t * 1.4F - k * 0.12F);
                    float ek = easeOutCubic(tk);
                    ringH(s, cx, gy + 0.15D + k * 0.4D, cz, r * (0.2F + 1.1F * ek), k % 2 == 0 ? DRAGON_HOT : DRAGON,
                            in * (1.0F - tk));
                }
                for (int k = 0; k < 6; k++) {
                    float ang = k * TAU / 6.0F + seed;
                    ringN(s, cx + cos(ang) * r * e * 0.5D, my, cz + sin(ang) * r * e * 0.5D, cos(ang), 0.0F, sin(ang),
                            1.0F + 1.6F * e, a * 0.1F, DRAGON_HOT, 0.5F * in * (1.0F - t));
                }
                glow(s, cx, my, cz, 2.0F + 2.0F * (1.0F - t), DRAGON_HOT, in * (1.0F - t));
                debris(s, st, seed, cx, gy, cz, 14, a, t, 0.5F, 0.25F, 0.4F, in * (1.0F - t));
                for (int k = 0; k < 10; k++) {
                    float ang = rand(seed, k, 3) * TAU;
                    float d = r * e * (0.6F + 0.4F * rand(seed, k, 4));
                    shade(s, VfxSprite.SMOKE, cx + cos(ang) * d, gy + 0.6D, cz + sin(ang) * d, 1.4F + e, k, 0x5A4636,
                            0.5F * in * (1.0F - t));
                }
                return true;
            }
            case CLAW_POUNCE -> {
                int offset = (int) Math.max(0.0F, life - ZoneTimings3.CLAW_LIFE);
                float local = a - offset;
                for (int i = 0; i < ZoneTimings3.CLAW_HITS.length; i++) {
                    float t = (local - ZoneTimings3.CLAW_HITS[i] + 1.0F) / 8.0F;
                    if (t < 0.0F || t >= 1.0F) {
                        continue;
                    }
                    boolean last = i == ZoneTimings3.CLAW_HITS.length - 1;
                    clawSlash(s, cx + dirX * 1.8D, cy + 1.2D, cz + dirZ * 1.8D, dirX, dirZ, (last ? 4.2F : 3.2F),
                            i % 2 == 0 ? 0.7F : -0.7F, t, in);
                }
                if (local < 2.0F) {
                    // the pounce trail behind the caster
                    streak(s, cx - dirX * 4.0D, cy + 1.0D, cz - dirZ * 4.0D, cx, cy + 1.0D, cz, 0.0F, 0.7F, DRAGON,
                            0.7F * in);
                }
                return true;
            }
            case DRAGON_FORM -> {
                dragonForm(s, st, cx, cy, cz, a, life, r, in, seed, dirX, dirZ);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    // ------------------------------------------------------------------ gravity

    private static void gravityMeteor(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life,
                                      float r, float in, int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float land = ZoneTimings3.METEOR_LAND;
        float fade = clamp01((life - a) / 14.0F);
        gravityCircle(s, cx, gy, cz, r * easeOutCubic(clamp01(a / 12.0F)), a, GRAV, GRAV_HOT, VOID, 0.5F * in * fade,
                a < land);
        if (a < land) {
            // lift beams from the circle to every enemy being held in the air
            for (int i = 0; i < 8; i++) {
                points.point(i, P);
                if (Double.isNaN(P[1])) {
                    break;
                }
                underBeam(s, P[0], gy, P[2], P[0], P[1], P[2], 0.5F, GRAV, 0.6F * in);
                ringN(s, P[0], P[1], P[2], 0.0F, 1.0F, 0.0F, 0.8F, a * 0.2F, GRAV_HOT, 0.8F * in);
                ringH(s, P[0], P[1] - 0.6D + 0.3D * sin(a * 0.4F + i), P[2], 0.6F, GRAV, 0.6F * in);
            }
            // the meteor: a dark rock wrapped in violet fire, held high then dropped
            double my = gy + ZoneTimings3.meteorHeight(a);
            float size = 1.6F + r * 0.2F;
            float appear = clamp01(a / 10.0F);
            for (int k = 0; k < 5; k++) {
                cube(s, cx + srand(seed, k, 1) * size * 0.4D, my + srand(seed, k, 2) * size * 0.4D,
                        cz + srand(seed, k, 3) * size * 0.4D, size * (0.55F + 0.2F * rand(seed, k, 4)), a * 0.05F + k,
                        k * 0.7F, k % 2 == 0 ? 0x2A1A3A : 0x3E2A52, in * appear);
            }
            glow(s, cx, my, cz, size * 2.2F, GRAV, 0.7F * in * appear);
            float falling = clamp01((a - ZoneTimings3.METEOR_FALL_START) / (land - ZoneTimings3.METEOR_FALL_START));
            if (falling > 0.0F) {
                streak(s, cx, my + size * 5.0D * falling, cz, cx, my, cz, 0.0F, size * 1.4F, GRAV_HOT, in * falling);
                ringH(s, cx, gy + 0.2D, cz, r * (1.0F - falling * 0.6F), GRAV_HOT, in * falling);
            }
        } else {
            float t = clamp01((a - land) / 20.0F);
            float e = easeOutCubic(t);
            glow(s, cx, gy + 1.0D, cz, r * (0.6F + 1.6F * e), GRAV_HOT, in * (1.0F - t));
            sprite(s, VfxSprite.FLARE, cx, gy + 1.0D, cz, r * 1.2F, 0.0F, 0xFFFFFF, in * (1.0F - t));
            ringH(s, cx, gy + 0.2D, cz, r * (0.2F + 1.5F * e), GRAV, in * (1.0F - t));
            ringH(s, cx, gy + 0.6D, cz, r * (0.1F + 1.1F * e), GRAV_HOT, in * (1.0F - t));
            debris(s, st, seed, cx, gy, cz, 18, a - land, t, 0.7F, 0.4F, 1.2F, in * (1.0F - t));
            for (int k = 0; k < 8; k++) {
                float ang = k * TAU / 8.0F + seed;
                shade(s, VfxSprite.SMOKE, cx + cos(ang) * r * e, gy + 1.0D + e, cz + sin(ang) * r * e, 2.5F + 2.0F * e, k,
                        0x2E2438, 0.5F * in * (1.0F - t));
            }
            flat(s, VfxSprite.CRACK, cx, gy + 0.03D, cz, r * 0.8F, seed, VOID, 0.8F * in * fade, ALPHA);
        }
    }

    // ------------------------------------------------------------------ light

    private static void skyLances(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                  float in, int seed) {
        double gy = cy + 0.05D;
        float fade = clamp01(a / 10.0F) * clamp01((life - a) / 8.0F);
        double sky = cy + 18.0D;
        rune(s, cx, sky, cz, r * 0.9F, a * 0.01F, HOLY, 0xFFD36A, 0.7F * in * fade);
        ringH(s, cx, sky - 0.2D, cz, r, HOLY_HOT, 0.6F * in * fade);
        sun(s, cx, sky + 1.5D, cz, 1.8F, a, HOLY_HOT, HOLY, 0xFFD36A, 0.8F * in * fade, seed);
        rune(s, cx, gy + 0.03D, cz, r, -a * 0.01F, HOLY, 0xFFD36A, 0.45F * in * fade);
        // soft shafts of light hinting where the lances fall
        for (int k = 0; k < 6; k++) {
            ZoneTimings3.lancePoint(k + (int) (a / 20.0F) * 6, r, LANCE);
            float ph = (a / 20.0F) % 1.0F;
            lightPillar(s, cx + LANCE[0], gy, cz + LANCE[1], 18.0F, 0.5F, a, HOLY_HOT, HOLY, 0.25F * in * fade * bump(ph, 0.5F));
        }
        // each lance: a long spear of light diving from the halo (the server's strike packet adds the hit)
        int start = ZoneTimings3.LANCES_START;
        int every = ZoneTimings3.LANCES_EVERY;
        float k0 = (a - start) / every;
        if (k0 >= 0.0F) {
            int k = (int) k0;
            float t = k0 - k;
            if (ZoneTimings3.lanceAt(start + k * every, (int) life) >= 0) {
                ZoneTimings3.lancePoint(k, r, LANCE);
                double x = cx + LANCE[0] * 0.3D;
                double z = cz + LANCE[1] * 0.3D;
                double y = sky - (sky - gy) * easeIn(clamp01(t * 1.6F));
                needle(s, x, y, z, 0.0F, -1.0F, 0.0F, 4.0F, 0.35F, a * 0.2F, HOLY, HOLY_HOT, in * (1.0F - t * 0.5F));
                glow(s, x, y, z, 1.2F, HOLY_HOT, in);
            }
        }
        float fin = life - ZoneTimings3.LANCES_FINAL_BEFORE;
        float t = (a - fin) / ZoneTimings3.LANCES_FINAL_BEFORE;
        if (t >= -0.4F && t < 0.0F) {
            lightPillar(s, cx, gy, cz, 22.0F, r * 0.6F * (1.0F + t * 2.0F), a, HOLY_HOT, HOLY, in);
        } else if (t >= 0.0F && t < 1.0F) {
            float e = easeOutCubic(t);
            glow(s, cx, gy + 2.0D, cz, r * (1.0F + 1.5F * e), HOLY_HOT, in * (1.0F - t));
            ringH(s, cx, gy + 0.3D, cz, r * (0.3F + 1.3F * e), HOLY, in * (1.0F - t));
            ringH(s, cx, gy + 1.5D, cz, r * (0.2F + 1.0F * e), HOLY_HOT, in * (1.0F - t));
            sprite(s, VfxSprite.FLARE, cx, gy + 2.0D, cz, r * 1.6F, 0.0F, 0xFFFFFF, in * (1.0F - t));
        }
    }

    // ------------------------------------------------------------------ darkness

    private static void shadowPit(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                  float in, int seed) {
        double gy = cy + 0.05D;
        float open = easeOutCubic(clamp01((a - 2.0F) / ZoneTimings3.PIT_OPEN));
        float erupt = life - ZoneTimings3.PIT_ERUPT_BEFORE;
        float fade = clamp01((life - a) / 6.0F);
        flat(s, VfxSprite.GLOW, cx, gy + 0.06D, cz, r * 1.1F * open, 0.0F, SHADOW, 0.9F * in * fade, ALPHA);
        flat(s, VfxSprite.SPIRAL, cx, gy + 0.08D, cz, r * open, -a * 0.06F, UMBRA, 0.7F * in * fade, ADD);
        flat(s, VfxSprite.SPIRAL, cx, gy + 0.09D, cz, r * 0.6F * open, a * 0.09F, SHADOW, 0.8F * in * fade, ALPHA);
        ringH(s, cx, gy + 0.1D, cz, r * open, UMBRA, 0.7F * in * fade);
        if (a < erupt) {
            for (int k = 0; k < 7; k++) {
                float ang = k * TAU / 7.0F + seed + a * 0.01F;
                double x = cx + cos(ang) * r * 0.85D * open;
                double z = cz + sin(ang) * r * 0.85D * open;
                tentacle(s, x, gy, z, (1.4F + rand(seed, k, 3)) * open, 0.35F, a, seed + k, SHADOW, UMBRA, in * fade, true,
                        VfxSprite.SMOKE);
            }
            for (int k = 0; k < 10; k++) {
                // wisps sucked down into the pit
                float ph = (a / 14.0F + rand(seed, k, 1)) % 1.0F;
                float ang = rand(seed, k, 2) * TAU + ph * 2.0F;
                float d = r * (1.2F - ph);
                shade(s, VfxSprite.SMOKE, cx + cos(ang) * d, gy + 0.3D + (1.0F - ph) * 1.5D, cz + sin(ang) * d, 0.8F, ph,
                        SHADOW, 0.6F * in * open * bump(ph, 0.3F));
            }
        } else {
            float t = clamp01((a - erupt) / ZoneTimings3.PIT_ERUPT_BEFORE);
            float e = easeOutCubic(t);
            for (int k = 0; k < 9; k++) {
                float ang = k * TAU / 9.0F + seed;
                float d = r * 0.6F * rand(seed, k, 5);
                tentacle(s, cx + cos(ang) * d, gy, cz + sin(ang) * d, 5.0F * e * (1.0F - t * 0.5F), 0.5F, a, seed + k * 3,
                        SHADOW, UMBRA, in * (1.0F - t), true, VfxSprite.SMOKE);
            }
            glow(s, cx, gy + 1.0D, cz, r * (0.5F + e), UMBRA, in * (1.0F - t));
            ringH(s, cx, gy + 0.3D, cz, r * (0.4F + 1.0F * e), UMBRA, in * (1.0F - t));
        }
    }

    private static void abyss(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                              float in, int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float end = life - ZoneTimings3.ABYSS_COLLAPSE_BEFORE;
        float grow = easeOutCubic(clamp01(a / 14.0F));
        if (a < end) {
            // a dome of night: dark shell, a black sun in the sky, shadows creeping on the ground
            flat(s, VfxSprite.GLOW, cx, gy + 0.05D, cz, r * 1.3F * grow, 0.0F, SHADOW, 0.85F * in, ALPHA);
            shade(s, VfxSprite.GLOW, cx, gy + 1.5D, cz, r * 0.9F * grow, 0.0F, SHADOW, 0.35F * in);
            for (int k = 0; k < 3; k++) {
                ringN(s, cx, gy + r * 0.3D, cz, cos(k * 1.05F), 0.4F, sin(k * 1.05F), r * grow, a * 0.02F + k, UMBRA, 0.18F * in);
            }
            ringH(s, cx, gy + 0.1D, cz, r * grow, UMBRA, 0.8F * in);
            galaxy(s, cx, gy + 0.06D, cz, r * grow, a, 0x3A1A5A, UMBRA, 0x8A5AC8, 0.6F * in, seed);
            double sy = cy + 12.0D;
            ringedOrb(s, cx, sy, cz, 2.2F * grow, a, 0x000000, UMBRA, 0xB088FF, SHADOW, in, true);
            glow(s, cx, sy, cz, 4.0F * grow, 0xB088FF, 0.3F * in);
            converge(s, st, seed, cx, gy + 1.0D, cz, 12, r * 1.3F, a, 24.0F, 0.3F, 0.7F * in);
            for (int k = 0; k < 8; k++) {
                float ang = k * TAU / 8.0F + a * 0.006F;
                double x = cx + cos(ang) * r * 0.9D * grow;
                double z = cz + sin(ang) * r * 0.9D * grow;
                tentacle(s, x, gy, z, 2.5F + rand(seed, k, 2) * 2.0F, 0.45F, a, seed + k, SHADOW, UMBRA, in * grow, true,
                        VfxSprite.SMOKE);
            }
            // a shadow hand slamming the current victim
            float hand = (a % ZoneTimings3.ABYSS_HAND_EVERY) / ZoneTimings3.ABYSS_HAND_EVERY;
            int n = (int) (a / ZoneTimings3.ABYSS_HAND_EVERY);
            if (a >= 10.0F && hand < 0.5F) {
                int count = 0;
                for (int i = 0; i < 8; i++) {
                    points.point(i, P);
                    if (Double.isNaN(P[1])) {
                        break;
                    }
                    count++;
                }
                if (count > 0) {
                    points.point(n % count, P);
                    float t = hand * 2.0F;
                    double hy = P[1] + 6.0D * (1.0F - easeIn(clamp01(t * 1.6F)));
                    shade(s, VfxSprite.GLOW, P[0], hy + 1.0D, P[2], 2.2F, 0.0F, SHADOW, in * (1.0F - t));
                    for (int f = 0; f < 5; f++) {
                        float fa = (f - 2) * 0.35F;
                        streak(s, P[0] + sin(fa) * 0.9D, hy + 2.6D, P[2] + cos(fa) * 0.9D, P[0] + sin(fa) * 0.4D, hy, P[2]
                                + cos(fa) * 0.4D, 0.35F, 0.12F, SHADOW, in * (1.0F - t));
                    }
                    if (t > 0.6F) {
                        ringH(s, P[0], P[1] - 0.8D, P[2], 1.0F + (t - 0.6F) * 6.0F, UMBRA, in * (1.0F - t) * 2.0F);
                    }
                }
            }
        } else {
            float t = clamp01((a - end) / ZoneTimings3.ABYSS_COLLAPSE_BEFORE);
            float e = easeOutCubic(t);
            // the dome caves in to a point, then a ring of black fire bursts out
            shade(s, VfxSprite.GLOW, cx, gy + 1.0D, cz, r * 1.7F * (1.0F - e), 0.0F, SHADOW, 0.8F * in);
            glow(s, cx, gy + 1.0D, cz, 1.0F + r * e, 0xB088FF, in * (1.0F - t));
            ringH(s, cx, gy + 0.2D, cz, r * (0.2F + 1.3F * e), UMBRA, in * (1.0F - t));
            ringH(s, cx, gy + 0.8D, cz, r * (0.1F + 1.0F * e), 0xB088FF, in * (1.0F - t));
            debris(s, st, seed, cx, gy, cz, 14, a - end, t, 0.6F, 0.35F, 0.9F, in * (1.0F - t));
        }
    }

    // ------------------------------------------------------------------ nightmare

    private static void phantomAmbush(VfxSink s, double cx, double cy, double cz, float a, float life, float r, float in,
                                      int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float fade = clamp01((life - a) / 6.0F);
        rune(s, cx, gy + 0.03D, cz, r * easeOutCubic(clamp01(a / 6.0F)), a * 0.02F, DREAD, UMBRA, 0.5F * in * fade);
        int k0 = (int) ((a - ZoneTimings3.AMBUSH_FIRST) / ZoneTimings3.AMBUSH_EVERY);
        float t = (a - ZoneTimings3.AMBUSH_FIRST) / ZoneTimings3.AMBUSH_EVERY - k0;
        boolean striking = a >= ZoneTimings3.AMBUSH_FIRST - 3 && k0 < ZoneTimings3.AMBUSH_STRIKES;
        for (int i = 0; i < 6; i++) {
            points.point(i, P);
            if (Double.isNaN(P[1])) {
                break;
            }
            if (a >= ZoneTimings3.AMBUSH_MARK) {
                // the mark: a red eye over the head and a spinning ring
                sprite(s, VfxSprite.EYE, P[0], P[1] + 1.6D, P[2], 0.6F, 0.0F, DREAD, in * fade);
                ringH(s, P[0], P[1] - 0.8D, P[2], 1.0F, DREAD, 0.6F * in * fade);
            }
            if (striking && a >= ZoneTimings3.AMBUSH_FIRST) {
                // a phantom lunges in from a new side each strike
                float ang = k0 * 2.4F + i;
                float approach = clamp01(t * 2.0F);
                double fx = P[0] + cos(ang) * 4.0D * (1.0F - approach);
                double fz = P[2] + sin(ang) * 4.0D * (1.0F - approach);
                double fy = P[1] + 0.8D * (1.0F - approach);
                shade(s, VfxSprite.SKULL, fx, fy, fz, 0.9F, 0.0F, DREAD_DARK, 0.7F * in * (1.0F - t));
                sprite(s, VfxSprite.SKULL, fx, fy, fz, 0.8F, 0.0F, DREAD, in * (1.0F - t));
                streak(s, P[0] + cos(ang) * 4.0D, P[1] + 0.8D, P[2] + sin(ang) * 4.0D, fx, fy, fz, 0.0F, 0.5F, DREAD_DARK,
                        0.6F * in * (1.0F - t));
                if (approach >= 1.0F) {
                    scytheBlade(s, P[0], P[1], P[2], cos(ang + 1.57F), 0.3F, sin(ang + 1.57F), 1.6F, a * 0.5F, DREAD,
                            0xFFB0C8, DREAD_DARK, in * (1.0F - t));
                }
            }
        }
    }

    private static void nightmareRealm(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life,
                                       float r, float in, int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float end = life - ZoneTimings3.REALM_SCREAM_BEFORE;
        float grow = easeOutCubic(clamp01(a / 12.0F));
        if (a < end) {
            flat(s, VfxSprite.GLOW, cx, gy + 0.05D, cz, r * 1.3F * grow, 0.0F, DREAD_DARK, 0.8F * in, ALPHA);
            rune(s, cx, gy + 0.03D, cz, r * grow, a * 0.01F, DREAD, UMBRA, 0.6F * in);
            ringH(s, cx, gy + 0.1D, cz, r * grow, DREAD, 0.7F * in);
            // the watching eye above the realm
            eye(s, cx, cy + 10.0D, cz, 3.0F * grow, clamp01((a - 6.0F) / 10.0F), a, DREAD, DREAD_DARK, in);
            // phantoms circling the realm
            for (int k = 0; k < 6; k++) {
                float ang = k * TAU / 6.0F + a * 0.05F;
                double x = cx + cos(ang) * r * 0.8D * grow;
                double z = cz + sin(ang) * r * 0.8D * grow;
                double y = gy + 2.0D + 0.6D * sin(a * 0.15F + k);
                shade(s, VfxSprite.SKULL, x, y, z, 0.9F, 0.0F, DREAD_DARK, 0.6F * in * grow);
                sprite(s, VfxSprite.SKULL, x, y, z, 0.8F, 0.0F, DREAD, 0.8F * in * grow);
                float ta = ang - 0.35F;
                streak(s, cx + cos(ta) * r * 0.8D * grow, y, cz + sin(ta) * r * 0.8D * grow, x, y, z, 0.0F, 0.4F,
                        DREAD_DARK, 0.5F * in * grow);
            }
            for (int k = 0; k < 10; k++) {
                float ph = (a / 40.0F + rand(seed, k, 1)) % 1.0F;
                float ang = rand(seed, k, 2) * TAU;
                float d = r * (float) Math.sqrt(rand(seed, k, 3));
                shade(s, VfxSprite.SMOKE, cx + cos(ang) * d, gy + 0.5D + ph * 2.0D, cz + sin(ang) * d, 2.0F, ph + k,
                        DREAD_DARK, 0.5F * in * grow * bump(ph, 0.4F));
            }
            // the current victim of the phantoms
            if (a >= ZoneTimings3.REALM_STRIKE_START) {
                int count = 0;
                for (int i = 0; i < 8; i++) {
                    points.point(i, P);
                    if (Double.isNaN(P[1])) {
                        break;
                    }
                    count++;
                }
                if (count > 0) {
                    float k0 = (a - ZoneTimings3.REALM_STRIKE_START) / ZoneTimings3.REALM_STRIKE_EVERY;
                    int n = (int) k0;
                    float t = k0 - n;
                    points.point(n % count, P);
                    float ang = n * 2.4F;
                    scytheBlade(s, P[0], P[1], P[2], cos(ang), 0.2F, sin(ang), 1.8F, a * 0.6F, DREAD, 0xFFB0C8, DREAD_DARK,
                            in * (1.0F - t));
                    glow(s, P[0], P[1], P[2], 1.2F, DREAD, in * (1.0F - t));
                }
            }
        } else {
            float t = clamp01((a - end) / ZoneTimings3.REALM_SCREAM_BEFORE);
            float e = easeOutCubic(t);
            for (int k = 0; k < 4; k++) {
                float tk = clamp01(t * 1.3F - k * 0.1F);
                ringH(s, cx, gy + 0.3D + k * 0.5D, cz, r * (0.2F + 1.2F * easeOutCubic(tk)), k % 2 == 0 ? DREAD : 0xFFB0C8,
                        in * (1.0F - tk));
            }
            eye(s, cx, cy + 10.0D, cz, 3.0F + 2.0F * e, 1.0F, a, 0xFFB0C8, DREAD_DARK, in * (1.0F - t));
            glow(s, cx, gy + 1.5D, cz, r * (0.4F + e), DREAD, in * (1.0F - t));
        }
    }

    // ------------------------------------------------------------------ time

    private static void timeCollapse(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life,
                                     float r, float in, int seed, VfxPainter.PointSource points) {
        double gy = cy + 0.05D;
        float form = ZoneTimings3.COLLAPSE_FORM;
        float rel = ZoneTimings3.COLLAPSE_RELEASE;
        float grow = easeOutCubic(clamp01(a / form));
        if (a < rel) {
            boolean stopped = a >= form;
            // the clock's hands spin, then stop dead when time stops
            float speed = stopped ? 0.0F : 0.6F;
            clockDial(s, cx, gy + 0.03D, cz, r * grow, stopped ? form : a, speed, CHRONO, BRASS, 0.8F * in);
            ringH(s, cx, gy + 0.08D, cz, r * grow, CHRONO, 0.7F * in);
            double vy = cy + 9.0D;
            clockDial(s, cx, vy, cz, 4.0F * grow, stopped ? form : a, 1.0F, BRASS, CHRONO, 0.6F * in);
            ringN(s, cx, vy, cz, 0.0F, 1.0F, 0.0F, 4.2F * grow, 0.0F, BRASS, 0.6F * in);
            float hand = stopped ? form * 0.2F : a * 0.2F;
            beam(s, cx, gy + 0.12D, cz, cx + cos(hand) * r * 0.85D * grow, gy + 0.12D, cz + sin(hand) * r * 0.85D * grow, 0.25F,
                    BRASS, in);
            beam(s, cx, gy + 0.12D, cz, cx + cos(hand * 0.083F) * r * 0.55D * grow, gy + 0.12D,
                    cz + sin(hand * 0.083F) * r * 0.55D * grow, 0.35F, BRASS, in);
            for (int k = 0; k < 6; k++) {
                float ang = k * TAU / 6.0F;
                gear(s, cx + cos(ang) * r * 0.95D * grow, gy + 2.0D, cz + sin(ang) * r * 0.95D * grow, -cos(ang), 0.0F,
                        -sin(ang), 1.0F, stopped ? k : a * 0.05F, BRASS, 0.5F * in * grow);
            }
            if (stopped) {
                // a blue-grey tint over the frozen world, a frame around each frozen enemy
                flat(s, VfxSprite.GLOW, cx, gy + 0.05D, cz, r * 1.1F, 0.0F, 0x203040, 0.4F * in, ALPHA);
                for (int i = 0; i < 8; i++) {
                    points.point(i, P);
                    if (Double.isNaN(P[1])) {
                        break;
                    }
                    ringN(s, P[0], P[1], P[2], 0.0F, 1.0F, 0.0F, 0.9F, 0.0F, CHRONO, 0.8F * in);
                    sprite(s, VfxSprite.CLOCK, P[0], P[1] + 1.4D, P[2], 0.6F, 0.0F, CHRONO, 0.9F * in);
                    hourglass(s, P[0], P[1] - 0.4D, P[2], 0.8F, form, clamp01((a - form) / (rel - form)), BRASS, CHRONO,
                            0xFFE6A0, 0.6F * in);
                }
                // hairline cracks spreading over the dial as the release approaches
                float crack = clamp01((a - (rel - 30.0F)) / 30.0F);
                flat(s, VfxSprite.CRACK, cx, gy + 0.1D, cz, r * crack, seed, CHRONO, 0.7F * in * crack, ADD);
            }
        } else {
            float t = clamp01((a - rel) / (life - rel));
            float e = easeOutCubic(t);
            // time shatters: glass shards fly out from the dial
            glow(s, cx, gy + 1.0D, cz, r * (0.6F + e), CHRONO, in * (1.0F - t));
            ringH(s, cx, gy + 0.2D, cz, r * (0.4F + 1.2F * e), CHRONO, in * (1.0F - t));
            ringH(s, cx, gy + 1.2D, cz, r * (0.3F + 1.0F * e), BRASS, in * (1.0F - t));
            for (int k = 0; k < 16; k++) {
                float ang = rand(seed, k, 1) * TAU;
                float d = r * e * (0.4F + 0.8F * rand(seed, k, 2));
                double y = gy + 0.5D + rand(seed, k, 3) * 3.0D + e * 2.0D;
                needle(s, cx + cos(ang) * d, y, cz + sin(ang) * d, cos(ang), 0.3F, sin(ang), 0.8F, 0.25F, a * 0.3F + k,
                        CHRONO, 0xFFFFFF, in * (1.0F - t));
            }
        }
    }

    // ------------------------------------------------------------------ phoenix

    private static void phoenixRebirth(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life,
                                       float r, float in, int seed, float dirX, float dirZ) {
        double gy = cy + 0.05D;
        float fade = clamp01(a / 6.0F) * clamp01((life - a) / 12.0F);
        float open = easeOutCubic(clamp01(a / 12.0F));
        // burning wings unfolding behind the caster and a pillar of fire
        wings(s, cx, cy + 0.8D, cz, dirX, dirZ, 5.0F, open, a, FLAME, FLAME_HOT, in * fade);
        wings(s, cx, cy + 0.8D, cz, dirX, dirZ, 5.2F, open, a + 3.0F, FLAME_HOT, 0xFFFFFF, 0.5F * in * fade);
        flamePillar(s, cx, gy, cz, 6.0F * open, 1.2F, a, FLAME_HOT, FLAME, 0xFF3A10, 0x40281C, 0.8F * in * fade, seed);
        rune(s, cx, gy + 0.03D, cz, r * 0.6F, a * 0.02F, FLAME, FLAME_HOT, 0.6F * in * fade);
        for (int i = 0; i < ZoneTimings3.REBIRTH_PULSES.length; i++) {
            float t = (a - ZoneTimings3.REBIRTH_PULSES[i] + 2.0F) / 18.0F;
            if (t < 0.0F || t >= 1.0F) {
                continue;
            }
            float e = easeOutCubic(t);
            float rr = r * (0.7F + 0.15F * i) * (0.2F + e);
            flameRing(s, cx, gy, cz, rr, 1.6F * (1.0F - t) + 0.3F, a, FLAME, FLAME_HOT, 0xFFFFFF, in * (1.0F - t), seed + i);
            ringH(s, cx, gy + 0.2D, cz, rr, FLAME_HOT, in * (1.0F - t));
            glow(s, cx, cy + 1.2D, cz, 2.0F + 3.0F * (1.0F - t), FLAME_HOT, in * (1.0F - t));
        }
        for (int k = 0; k < 10; k++) {
            float ph = (a / 24.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU + ph * 2.0F;
            float d = 1.5F + 2.5F * rand(seed, k, 3);
            sprite(s, VfxSprite.FEATHER, cx + cos(ang) * d, gy + 0.5D + ph * 5.0D, cz + sin(ang) * d, 0.35F, ph * 3.0F + k,
                    k % 2 == 0 ? FLAME_HOT : FLAME, in * fade * bump(ph, 0.3F));
        }
    }

    // ------------------------------------------------------------------ dragon

    /** Three parallel claw marks raked across the air in front of the caster. */
    private static void clawSlash(VfxSink s, double x, double y, double z, float fx, float fz, float size, float tilt, float t,
                                  float in) {
        float sx = -fz;
        float sz = fx;
        float sweep = easeOutCubic(clamp01(t * 2.0F));
        for (int k = -1; k <= 1; k++) {
            double ox = x + fx * k * 0.35D;
            double oz = z + fz * k * 0.35D;
            double ay = y + size * 0.5D + tilt * 0.3D;
            double by = y - size * 0.5D - tilt * 0.3D;
            double ax = ox + sx * size * 0.5D;
            double az = oz + sz * size * 0.5D;
            double bx = ox - sx * size * 0.5D;
            double bz = oz - sz * size * 0.5D;
            double ex = ax + (bx - ax) * sweep;
            double ey = ay + (by - ay) * sweep;
            double ez = az + (bz - az) * sweep;
            streak(s, ax, ay, az, ex, ey, ez, 0.05F, 0.35F, DRAGON_HOT, in * (1.0F - t));
            streak(s, ax, ay, az, ex, ey, ez, 0.1F, 0.7F, DRAGON, 0.7F * in * (1.0F - t));
        }
        glow(s, x, y, z, size * 0.6F, DRAGON_HOT, 0.6F * in * (1.0F - t));
    }

    private static void dragonForm(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                   float in, int seed, float dirX, float dirZ) {
        double gy = cy + 0.05D;
        float fade = clamp01(a / 6.0F) * clamp01((life - a) / 8.0F);
        // the dragon body wrapped around the caster: a great winged silhouette, head forward
        bird(s, cx, cy + 2.2D, cz, dirX, 0.0F, dirZ, 7.0F, a, DRAGON_HOT, DRAGON, SCALE, in * fade, seed, VfxSprite.FLAME);
        orb(s, cx + dirX * 2.6D, cy + 2.4D, cz + dirZ * 2.6D, 0.8F, DRAGON_HOT, DRAGON, SCALE, in * fade);
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? -1.0F : 1.0F;
            // horns
            needle(s, cx + dirX * 2.6D - dirZ * side * 0.4D, cy + 2.9D, cz + dirZ * 2.6D + dirX * side * 0.4D, -dirX * 0.5F,
                    0.9F, -dirZ * 0.5F, 1.0F, 0.2F, 0.0F, SCALE, DRAGON_HOT, in * fade);
        }
        // ground trample rings and a dust wake behind
        float step = (a % ZoneTimings3.FORM_TRAMPLE_EVERY) / ZoneTimings3.FORM_TRAMPLE_EVERY;
        ringH(s, cx, gy + 0.1D, cz, r * (0.4F + step), DRAGON, in * fade * (1.0F - step));
        for (int k = 0; k < 6; k++) {
            float ph = (a / 10.0F + k / 6.0F) % 1.0F;
            shade(s, VfxSprite.SMOKE, cx - dirX * (1.5D + ph * 6.0D) + srand(seed, k, 1), gy + 0.5D + ph,
                    cz - dirZ * (1.5D + ph * 6.0D) + srand(seed, k, 2), 1.2F + ph * 1.5F, ph + k, 0x4A3A2A,
                    0.5F * in * fade * (1.0F - ph));
        }
        // fire breath every few ticks along the look
        float bt = (a % ZoneTimings3.FORM_BREATH_EVERY) / 6.0F;
        if (bt < 1.0F) {
            double hx = cx + dirX * 3.0D;
            double hy = cy + 2.3D;
            double hz = cz + dirZ * 3.0D;
            float len = 10.0F * easeOutCubic(clamp01(bt * 2.0F));
            hotBeam(s, hx, hy, hz, hx + dirX * len, hy - 0.8D, hz + dirZ * len, 1.2F, DRAGON_HOT, DRAGON, in * (1.0F - bt));
            for (int k = 0; k < 6; k++) {
                float f = (k + 1) / 6.0F * len;
                sprite(s, VfxSprite.FLAME, hx + dirX * f + srand(seed, k, (int) a) * f * 0.12D, hy - 0.8D * f / 10.0F,
                        hz + dirZ * f + srand(seed, k + 7, (int) a) * f * 0.12D, 0.8F + f * 0.15F, k, k % 2 == 0 ? DRAGON_HOT
                                : DRAGON, in * (1.0F - bt));
            }
        }
        if (life - a < 8.0F) {
            // the final roar as the form breaks
            float t = 1.0F - (life - a) / 8.0F;
            ringH(s, cx, gy + 0.3D, cz, r * 2.0F * easeOutCubic(t), DRAGON_HOT, in * (1.0F - t));
            glow(s, cx, cy + 2.0D, cz, 4.0F * (1.0F - t), DRAGON_HOT, in * (1.0F - t));
        }
    }
}
