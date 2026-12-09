package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.SpellShape;

import static com.placeholder.modid.elementalbg.client.vfx.FormPrims.*;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.TAU;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOut;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOutCubic;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.basis;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.beam;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.bolt;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.facing;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.flat;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.glow;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.hotBeam;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.orb;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringH;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.ringN;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.rune;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.shade;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sphere;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sphereX;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sphereY;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sphereZ;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.sprite;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.streak;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.underBeam;

/**
 * 0.9.0 art direction: the signature form of every element, so the 34 elements no longer differ
 * only by color. Each element owns an object (fireball, water sphere, wind blades, lightning
 * spear, hourglass, gravity well, sun, phoenix...) used in its projectiles and charges, and a
 * field (fire pillar, tidal wave, tornado, thundercloud, giant hourglass, gravity circle,
 * falling sun...) used by its zones and ultimates. {@link VfxPainter} calls these hooks; a hook
 * returning {@code true} replaced the generic drawing.
 */
public final class ElementForms {
    private static final float PI = (float) Math.PI;
    private static final double[] TMP = new double[3];

    private ElementForms() {
    }

    // ================================================================== 1. object (projectile body)

    /** Projectile body (ORB / PIERCING_BOLT / BARRAGE / HOMING_SWARM). True when drawn here. */
    public static boolean projectile(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z,
                                     float dx, float dy, float dz, double[] trail, int n, float a, float in, int count,
                                     int seed) {
        if (sp.shape == SpellShape.BEAST_CHARGE) {
            return false;
        }
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        switch (st.id) {
            case "fire" -> fireball(s, x, y, z, dx, dy, dz, 0.75F, a, core, main, acc, st.shadow, in, seed, trail, n);
            case "dragon" -> {
                fireball(s, x, y, z, dx, dy, dz, 0.95F, a, core, main, acc, st.shadow, in, seed, trail, n);
                for (int k = 0; k < 4; k++) {
                    float ang = a * 0.3F + k * TAU / 4.0F;
                    basis(dx, dy, dz);
                    double ox = x + (VfxPrims.ux * cos(ang) + VfxPrims.vx * sin(ang)) * 0.9D;
                    double oy = y + (VfxPrims.uy * cos(ang) + VfxPrims.vy * sin(ang)) * 0.9D;
                    double oz = z + (VfxPrims.uz * cos(ang) + VfxPrims.vz * sin(ang)) * 0.9D;
                    sprite(s, VfxSprite.HEX, ox, oy, oz, 0.22F, ang, acc, in);
                }
            }
            case "solar" -> {
                sun(s, x, y, z, 0.7F, a, core, main, acc, in, seed);
                trailRibbon(s, x, y, z, trail, n, 1.2F, main, core, in);
                for (int i = 0; i < n; i += 2) {
                    float k = 1.0F - (float) i / n;
                    sprite(s, VfxSprite.FLAME, trail[i * 3], trail[i * 3 + 1] + 0.2D, trail[i * 3 + 2], 0.6F * k + 0.1F,
                            srand(seed, i, 2) * 0.3F, acc, in * k);
                }
            }
            case "water" -> waterSphere(s, x, y, z, dx, dy, dz, 0.75F, a, core, main, acc, in, seed, trail, n);
            case "acid" -> blob(s, st, x, y, z, dx, dy, dz, 0.65F, a, in, seed, trail, n, VfxSprite.BUBBLE, true);
            case "slime" -> blob(s, st, x, y, z, dx, dy, dz, 0.8F, a, in, seed, trail, n, VfxSprite.BUBBLE, false);
            case "earth" -> boulder(s, st, x, y, z, dx, dy, dz, 0.85F, a, in, seed, trail, n, false);
            case "lava" -> boulder(s, st, x, y, z, dx, dy, dz, 0.8F, a, in, seed, trail, n, true);
            case "explosion" -> grenade(s, st, x, y, z, dx, dy, dz, a, in, seed, trail, n);
            case "plasma" -> {
                trailRibbon(s, x, y, z, trail, n, 0.7F, main, core, in);
                orb(s, x, y, z, 0.6F, core, main, acc, in);
                for (int k = 0; k < 3; k++) {
                    float tilt = 0.6F + k * 0.8F;
                    float ang = a * 0.2F + k * 2.1F;
                    ringN(s, x, y, z, sin(tilt) * cos(ang), cos(tilt), sin(tilt) * sin(ang), 0.75F, a * 0.2F, acc, in);
                }
                int ls = seed + (int) (a / 2.0F) * 5;
                for (int k = 0; k < 4; k++) {
                    sphere(ls, k);
                    bolt(s, x, y, z, x + sphereX * 1.3D, y + sphereY * 1.3D, z + sphereZ * 1.3D, ls + k, 0.03F, main, in);
                }
            }
            case "gravity" -> GravityForms.projectile(s, x, y, z, trail, n, a, in, seed);
            case "darkness" -> {
                for (int i = 0; i < n; i++) {
                    float k = 1.0F - (float) i / n;
                    shade(s, VfxSprite.SMOKE, trail[i * 3], trail[i * 3 + 1], trail[i * 3 + 2], 0.5F + 0.6F * (1.0F - k),
                            i + a * 0.1F, st.shadow, 0.6F * k * in);
                }
                shade(s, VfxSprite.SMOKE, x, y, z, 1.0F, a * 0.1F, st.shadow, 0.85F * in);
                glow(s, x, y, z, 0.9F, main, 0.5F * in);
                shade(s, VfxSprite.GLOW, x, y, z, 0.45F, 0.0F, 0x000000, in);
                for (int k = 0; k < 4; k++) {
                    tentacleH(s, x, y, z, -dx, -dy, -dz, 1.6F, 0.16F, a, seed + k * 13, st.shadow, main, in);
                }
            }
            case "space" -> {
                trailRibbon(s, x, y, z, trail, n, 0.6F, main, core, in * 0.7F);
                ringedOrb(s, x, y, z, 0.5F, a, core, main, acc, st.shadow, in, false);
                for (int i = 0; i < n; i++) {
                    float k = 1.0F - (float) i / n;
                    sprite(s, VfxSprite.STAR, trail[i * 3] + srand(seed, i, 1) * 0.4D, trail[i * 3 + 1] + srand(seed, i, 2) * 0.4D,
                            trail[i * 3 + 2] + srand(seed, i, 3) * 0.4D, 0.15F * k + 0.05F, a * 0.1F + i, i % 2 == 0 ? core : acc,
                            in * k);
                }
            }
            case "storm" -> lightningSpear(s, st, x, y, z, dx, dy, dz, a, in, seed, trail, n);
            case "light" -> lance(s, x, y, z, dx, dy, dz, 2.4F, 0.2F, a, core, main, acc, in, seed, trail, n, VfxSprite.FLARE);
            case "void" -> {
                trailRibbon(s, x, y, z, trail, n, 0.5F, st.shadow, main, in);
                needle(s, x - dx * 1.6D, y - dy * 1.6D, z - dz * 1.6D, dx, dy, dz, 2.2F, 0.22F, a * 0.2F, 0x10041C, main, in);
                glow(s, x, y, z, 0.8F, main, 0.5F * in);
                facing(s, VfxSprite.CRACK, x, y, z, dx, dy, dz, 1.0F, a * 0.1F, acc, 0.8F * in, ADD);
            }
            case "crystal" -> {
                trailRibbon(s, x, y, z, trail, n, 0.35F, main, core, in * 0.8F);
                needle(s, x - dx * 1.4D, y - dy * 1.4D, z - dz * 1.4D, dx, dy, dz, 2.0F, 0.26F, a * 0.25F, acc, main, in);
                for (int k = 0; k < 4; k++) {
                    float ph = (a / 6.0F + k * 0.25F) % 1.0F;
                    sprite(s, VfxSprite.TRIANGLE, x - dx * ph * 2.5D + srand(seed, k, 1) * 0.5D, y - dy * ph * 2.5D
                            + srand(seed, k, 2) * 0.5D, z - dz * ph * 2.5D, 0.2F, a * 0.2F + k, VfxColor.hue(k * 0.25F + a * 0.02F),
                            in * (1.0F - ph));
                }
            }
            case "time" -> {
                trailRibbon(s, x, y, z, trail, n, 0.4F, main, core, in * 0.8F);
                hourglass(s, x, y - 0.55D, z, 1.1F, a * 4.0F, (a * 0.03F) % 1.0F, acc, main, main, in);
                facing(s, VfxSprite.CLOCK, x, y, z, dx, dy, dz, 0.95F, -a * 0.1F, main, 0.8F * in, ADD);
                for (int k = 0; k < 2; k++) {
                    float ph = (a / 5.0F + k * 0.5F) % 1.0F;
                    ringN(s, x - dx * ph * 2.0D, y - dy * ph * 2.0D, z - dz * ph * 2.0D, dx, dy, dz, 0.5F + ph * 0.5F,
                            0.0F, acc, in * (1.0F - ph));
                }
            }
            case "reaper" -> {
                trailRibbon(s, x, y, z, trail, n, 0.6F, st.shadow, main, in);
                scytheBlade(s, x, y, z, 0.0F, 1.0F, 0.0F, 1.3F, a * 0.8F, main, core, st.shadow, in);
                sprite(s, VfxSprite.SKULL, x, y + 0.1D, z, 0.35F, 0.0F, acc, 0.6F * in);
            }
            case "wind" -> windBlades(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            case "grass" -> thornVolley(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            case "ice" -> icicles(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            case "sound" -> sonicVolley(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            case "phoenix" -> featherVolley(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            case "spectrum" -> prismVolley(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            case "aurora" -> auroraVolley(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            case "angel" -> arrowVolley(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            case "technology" -> laserVolley(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            case "nature", "spirit", "nightmare", "chaos", "illusion", "creation" ->
                    homingSwarm(s, st, sp, x, y, z, dx, dy, dz, a, in, count, seed);
            default -> {
                return false;
            }
        }
        return true;
    }

    static void trailRibbon(VfxSink s, double x, double y, double z, double[] trail, int n, float width, int rgb, int core,
                            float a) {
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

    private static void waterSphere(VfxSink s, double x, double y, double z, float dx, float dy, float dz, float r, float a,
                                    int core, int main, int acc, float in, int seed, double[] trail, int n) {
        trailRibbon(s, x, y, z, trail, n, r * 1.2F, main, acc, in * 0.8F);
        shade(s, VfxSprite.GLOW, x, y, z, r * 1.5F, 0.0F, main, 0.6F * in);
        sprite(s, VfxSprite.BUBBLE, x, y, z, r * 1.1F, 0.0F, acc, in);
        glow(s, x, y, z, r * 0.6F, core, 0.7F * in);
        // swirling currents inside
        for (int k = 0; k < 3; k++) {
            float tilt = 0.4F + k * 1.0F;
            float ang = a * 0.25F + k * 2.1F;
            ringN(s, x, y, z, sin(tilt) * cos(ang), cos(tilt), sin(tilt) * sin(ang), r * 0.8F, a * 0.3F, acc, 0.8F * in);
        }
        // droplets peeling off and falling behind
        for (int i = 0; i < n; i++) {
            float k = 1.0F - (float) i / n;
            double tx = trail[i * 3] + srand(seed, i, 1) * 0.4D;
            double ty = trail[i * 3 + 1] - (1.0F - k) * 0.8D;
            double tz = trail[i * 3 + 2] + srand(seed, i, 2) * 0.4D;
            sprite(s, VfxSprite.DROP, tx, ty, tz, 0.2F * k + 0.08F, 0.0F, acc, in * k);
            if (i % 2 == 0) {
                ringN(s, trail[i * 3], trail[i * 3 + 1], trail[i * 3 + 2], dx, dy, dz, r * (0.6F + 0.8F * (1.0F - k)), 0.0F,
                        main, 0.5F * k * in);
            }
        }
    }

    private static void blob(VfxSink s, ElementStyle st, double x, double y, double z, float dx, float dy, float dz, float r,
                             float a, float in, int seed, double[] trail, int n, int bubbleSprite, boolean acid) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        float squash = 1.0F + 0.18F * sin(a * 0.6F);
        shade(s, VfxSprite.GLOW, x, y, z, r * 1.5F * squash, 0.0F, acc, 0.75F * in);
        glow(s, x, y, z, r * 1.3F / squash, main, 0.6F * in);
        sprite(s, VfxSprite.BUBBLE, x, y + 0.05D, z, r * 0.95F, 0.0F, st.core, 0.8F * in);
        for (int k = 0; k < 4; k++) {
            sphere(seed, k);
            float ph = (a / 10.0F + k * 0.25F) % 1.0F;
            sprite(s, bubbleSprite, x + sphereX * r * 0.6F, y + sphereY * r * 0.6F + ph * 0.3D, z + sphereZ * r * 0.6F,
                    0.15F + 0.1F * ph, 0.0F, st.core, in * (1.0F - ph));
        }
        for (int i = 0; i < n; i++) {
            float k = 1.0F - (float) i / n;
            double tx = trail[i * 3];
            double ty = trail[i * 3 + 1] - (1.0F - k) * 0.6D;
            double tz = trail[i * 3 + 2];
            sprite(s, VfxSprite.DROP, tx + srand(seed, i, 3) * 0.3D, ty, tz + srand(seed, i, 4) * 0.3D, 0.25F * k + 0.08F,
                    0.0F, main, in * k);
            if (acid && i % 2 == 0) {
                shade(s, VfxSprite.SMOKE, tx, ty + 0.3D, tz, 0.5F + (1.0F - k) * 0.6F, i, st.shadow, 0.35F * k * in);
            }
        }
    }

    private static void boulder(VfxSink s, ElementStyle st, double x, double y, double z, float dx, float dy, float dz, float r,
                                float a, float in, int seed, double[] trail, int n, boolean molten) {
        int main = st.mainAt(a, 0);
        int rock = molten ? 0x2A1208 : VfxColor.lerpRgb(st.shadow, st.accent, 0.5F);
        cube(s, x, y, z, r, a * 0.3F, a * 0.21F, rock, in);
        cube(s, x + 0.2D, y + 0.15D, z - 0.1D, r * 0.6F, a * 0.25F + 1.0F, a * 0.3F + 2.0F, VfxColor.scale(rock, 1.15F), in);
        cube(s, x - 0.18D, y - 0.12D, z + 0.15D, r * 0.55F, -a * 0.2F, a * 0.17F + 1.0F, VfxColor.scale(rock, 0.9F), in);
        if (molten) {
            glow(s, x, y, z, r * 1.6F, main, 0.75F * in);
            glow(s, x, y, z, r * 0.7F, st.core, 0.6F * in);
            sprite(s, VfxSprite.CRACK, x, y, z, r * 0.9F, a * 0.3F, st.core, 0.9F * in);
        } else {
            glow(s, x, y, z, r * 1.2F, main, 0.25F * in);
        }
        for (int i = 0; i < n; i++) {
            float k = 1.0F - (float) i / n;
            double tx = trail[i * 3];
            double ty = trail[i * 3 + 1];
            double tz = trail[i * 3 + 2];
            shade(s, VfxSprite.SMOKE, tx, ty, tz, 0.5F + (1.0F - k) * 0.9F, i + a * 0.05F, molten ? 0x2A1A14 : st.accent,
                    0.45F * k * in);
            if (molten && i % 2 == 0) {
                sprite(s, VfxSprite.FLAME, tx, ty + 0.2D, tz, 0.4F * k + 0.1F, srand(seed, i, 1) * 0.3F, main, in * k);
            }
            if (!molten && i % 3 == 1) {
                cube(s, tx + srand(seed, i, 2) * 0.3D, ty - (1.0F - k) * 0.5D, tz, 0.15F, i, i * 2, rock, in * k);
            }
        }
    }

    private static void grenade(VfxSink s, ElementStyle st, double x, double y, double z, float dx, float dy, float dz,
                                float a, float in, int seed, double[] trail, int n) {
        cube(s, x, y, z, 0.5F, a * 0.5F, a * 0.4F, 0x3A4030, in);
        cube(s, x, y + 0.3D, z, 0.2F, a * 0.5F, a * 0.4F, 0x707070, in);
        float spark = ((int) a % 3 == 0) ? 1.0F : 0.6F;
        sprite(s, VfxSprite.FLARE, x, y + 0.5D, z, 0.6F * spark, a * 0.7F, st.accent, in);
        glow(s, x, y + 0.5D, z, 0.3F, 0xFFFFFF, in * spark);
        glow(s, x, y, z, 0.9F, st.main, 0.3F * in * (0.5F + 0.5F * sin(a * 1.2F)));
        for (int i = 0; i < n; i++) {
            float k = 1.0F - (float) i / n;
            shade(s, VfxSprite.SMOKE, trail[i * 3], trail[i * 3 + 1] + 0.3D, trail[i * 3 + 2], 0.25F + (1.0F - k) * 0.6F,
                    i, 0x505050, 0.5F * k * in);
            if (i % 2 == 0) {
                glow(s, trail[i * 3], trail[i * 3 + 1] + 0.4D, trail[i * 3 + 2], 0.12F, st.accent, in * k);
            }
        }
    }

    private static void lightningSpear(VfxSink s, ElementStyle st, double x, double y, double z, float dx, float dy, float dz,
                                       float a, float in, int seed, double[] trail, int n) {
        int main = st.mainAt(a, 0);
        int flick = seed + (int) (a / 2.0F) * 7;
        double tx = x - dx * 3.0D;
        double ty = y - dy * 3.0D;
        double tz = z - dz * 3.0D;
        bolt(s, tx, ty, tz, x + dx * 0.4D, y + dy * 0.4D, z + dz * 0.4D, flick, 0.07F, main, in);
        bolt(s, tx, ty, tz, x + dx * 0.4D, y + dy * 0.4D, z + dz * 0.4D, flick + 3, 0.04F, st.accent, 0.7F * in);
        orb(s, x, y, z, 0.35F, st.core, main, st.accent, in);
        sprite(s, VfxSprite.BOLT, x, y, z, 0.7F, 0.0F, 0xFFFFFF, 0.9F * in);
        sprite(s, VfxSprite.FLARE, x, y, z, 1.4F, a * 0.3F, main, 0.7F * in);
        for (int k = 0; k < 3; k++) {
            sphere(flick, k);
            bolt(s, x, y, z, x + sphereX * 1.4D, y + sphereY * 1.4D, z + sphereZ * 1.4D, flick + 11 + k, 0.025F, main, in);
        }
        trailRibbon(s, x, y, z, trail, n, 0.3F, main, st.core, 0.6F * in);
    }

    private static void lance(VfxSink s, double x, double y, double z, float dx, float dy, float dz, float len, float w,
                              float a, int core, int main, int acc, float in, int seed, double[] trail, int n, int headSprite) {
        trailRibbon(s, x, y, z, trail, n, w * 3.0F, main, core, in);
        double bx = x - dx * len;
        double by = y - dy * len;
        double bz = z - dz * len;
        hotBeam(s, bx, by, bz, x + dx * 0.4D, y + dy * 0.4D, z + dz * 0.4D, w, core, main, in);
        needle(s, x - dx * 0.4D, y - dy * 0.4D, z - dz * 0.4D, dx, dy, dz, 1.0F, w * 1.1F, 0.0F, 0xFFFFFF, acc, 0.6F * in);
        sprite(s, headSprite, x, y, z, 1.6F, a * 0.15F, acc, 0.8F * in);
        glow(s, x, y, z, 0.6F, core, in);
    }

    private static void inwardStreaks(VfxSink s, double x, double y, double z, float r, float a, int rgb, float in, int seed) {
        for (int k = 0; k < 8; k++) {
            float ph = (a / 8.0F + rand(seed, k, 1)) % 1.0F;
            sphere(seed, k);
            float d = r * (1.0F - ph);
            double px = x + sphereX * d;
            double py = y + sphereY * d;
            double pz = z + sphereZ * d;
            streak(s, px, py, pz, px + sphereX * 0.5D, py + sphereY * 0.5D, pz + sphereZ * 0.5D, 0.07F, 0.0F, rgb,
                    in * bump(ph, 0.4F));
        }
    }

    /** Short shadow tendril trailing from (x, y, z) roughly along (dx, dy, dz). */
    private static void tentacleH(VfxSink s, double x, double y, double z, float dx, float dy, float dz, float len, float w,
                                  float a, int seed, int dark, int glowRgb, float in) {
        basis(dx, dy, dz);
        float bu1 = VfxPrims.ux, bu2 = VfxPrims.uy, bu3 = VfxPrims.uz, bv1 = VfxPrims.vx, bv2 = VfxPrims.vy, bv3 = VfxPrims.vz;
        float ang0 = rand(seed, 1, 1) * TAU;
        double px = x, py = y, pz = z;
        for (int i = 1; i <= 5; i++) {
            float f = i / 5.0F;
            float wob = sin(a * 0.3F + f * 5.0F + seed) * 0.35F * f;
            float c = cos(ang0 + wob) * f * 0.5F;
            float sn = sin(ang0 + wob) * f * 0.5F;
            double nx = x + dx * f * len + bu1 * c + bv1 * sn;
            double ny = y + dy * f * len + bu2 * c + bv2 * sn;
            double nz = z + dz * f * len + bu3 * c + bv3 * sn;
            s.beam(VfxSprite.BEAM, px, py, pz, nx, ny, nz, w * (1.0F - f * 0.7F) * 1.4F, w * (1.0F - f * 0.8F),
                    VfxColor.argb(0.8F * in, dark), VfxColor.argb(0.6F * in, dark), ALPHA);
            beam(s, px, py, pz, nx, ny, nz, w * 0.3F * (1.0F - f), glowRgb, 0.5F * in);
            px = nx;
            py = ny;
            pz = nz;
        }
    }

    // ------------------------------------------------------------------ volleys

    /** Position of volley member k (same layout as the generic swarm). Result in TMP. */
    private static void member(VfxSpec sp, double x, double y, double z, float dx, float dy, float dz, float a, int k, int n,
                               int seed, boolean homing) {
        float spread = Math.max(0.5F, Math.min(sp.radius, 2.4F));
        basis(dx, dy, dz);
        float ang = k * TAU / n + (homing ? a * 0.25F : rand(seed, k, 1));
        float rr = spread * (0.45F + 0.55F * rand(seed, k, 2)) * (homing ? 1.0F + 0.2F * sin(a * 0.4F + k) : 1.0F);
        float back = (rand(seed, k, 3) - 0.5F) * 1.6F;
        float c = cos(ang) * rr;
        float sn = sin(ang) * rr;
        TMP[0] = x + VfxPrims.ux * c + VfxPrims.vx * sn - dx * back;
        TMP[1] = y + VfxPrims.uy * c + VfxPrims.vy * sn - dy * back;
        TMP[2] = z + VfxPrims.uz * c + VfxPrims.vz * sn - dz * back;
    }

    private static int volleyCount(int count) {
        return Math.max(1, Math.min(count, 9));
    }

    private static void windBlades(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                   float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, false);
            double bx = TMP[0], by = TMP[1], bz = TMP[2];
            // horizontal crescent slicing forward, spinning
            windBlade(s, bx, by, bz, 0.0F, 1.0F, 0.0F, 0.85F, a * 0.9F + k, st.main, st.core, in);
            streak(s, bx, by, bz, bx - dx * 2.2D, by - dy * 2.2D, bz - dz * 2.2D, 0.5F, 0.0F, st.accent, 0.5F * in);
        }
        for (int k = 0; k < 3; k++) {
            float ph = (a / 6.0F + k / 3.0F) % 1.0F;
            ringN(s, x - dx * ph * 3.0D, y - dy * ph * 3.0D, z - dz * ph * 3.0D, dx, dy, dz, 1.2F + ph * 1.2F, a * 0.2F,
                    st.accent, 0.5F * in * (1.0F - ph));
        }
    }

    private static void thornVolley(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                    float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, false);
            double bx = TMP[0], by = TMP[1], bz = TMP[2];
            needle(s, bx - dx * 0.6D, by - dy * 0.6D, bz - dz * 0.6D, dx, dy, dz, 1.1F, 0.12F, a * 0.3F + k, 0x2E6B1E,
                    st.accent, in);
            sprite(s, VfxSprite.LEAF, bx - dx * 0.5D, by - dy * 0.5D, bz - dz * 0.5D, 0.3F, a * 0.4F + k, st.main, in);
            streak(s, bx, by, bz, bx - dx * 1.4D, by - dy * 1.4D, bz - dz * 1.4D, 0.18F, 0.0F, st.main, 0.6F * in);
        }
        for (int k = 0; k < 4; k++) {
            float ph = (a / 10.0F + k * 0.25F) % 1.0F;
            sprite(s, VfxSprite.LEAF, x - dx * ph * 4.0D + srand(seed, k, 5), y - dy * ph * 4.0D - ph * 0.5D,
                    z - dz * ph * 4.0D + srand(seed, k, 6), 0.25F, a * 0.2F + k, st.accent, in * (1.0F - ph));
        }
    }

    private static void icicles(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, false);
            double bx = TMP[0], by = TMP[1], bz = TMP[2];
            needle(s, bx - dx * 1.0D, by - dy * 1.0D, bz - dz * 1.0D, dx, dy, dz, 1.6F, 0.18F, k, st.main, 0xFFFFFF, in);
            streak(s, bx - dx * 0.8D, by - dy * 0.8D, bz - dz * 0.8D, bx - dx * 2.6D, by - dy * 2.6D, bz - dz * 2.6D, 0.3F,
                    0.0F, st.accent, 0.6F * in);
            if (k % 2 == 0) {
                sprite(s, VfxSprite.SNOWFLAKE, bx - dx * 1.5D, by - dy * 1.5D, bz - dz * 1.5D, 0.25F, a * 0.1F + k, 0xFFFFFF,
                        0.7F * in);
            }
        }
    }

    private static void sonicVolley(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                    float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, false);
            double bx = TMP[0], by = TMP[1], bz = TMP[2];
            for (int j = 0; j < 3; j++) {
                ringN(s, bx - dx * j * 0.35D, by - dy * j * 0.35D, bz - dz * j * 0.35D, dx, dy, dz, 0.35F + j * 0.18F, 0.0F,
                        j == 0 ? st.core : st.main, in * (1.0F - j * 0.28F));
            }
            sprite(s, VfxSprite.NOTE, bx, by + 0.35D, bz, 0.3F, sin(a * 0.3F + k) * 0.4F, st.accent, in);
        }
        soundRings(s, x - dx * 3.0D, y - dy * 3.0D, z - dz * 3.0D, dx, dy, dz, 3.0F, 1.6F, a, st.main, st.accent, 0.5F * in, seed);
    }

    private static void featherVolley(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                      float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, false);
            double bx = TMP[0], by = TMP[1], bz = TMP[2];
            facing(s, VfxSprite.FEATHER, bx, by, bz, -dz, 0.0F, dx, 0.55F, PI * 0.5F + sin(a * 0.5F + k) * 0.2F, st.main, in, ADD);
            sprite(s, VfxSprite.FLAME, bx - dx * 0.5D, by - dy * 0.5D + 0.1D, bz - dz * 0.5D, 0.4F, 0.0F, st.accent, 0.8F * in);
            streak(s, bx, by, bz, bx - dx * 1.8D, by - dy * 1.8D, bz - dz * 1.8D, 0.35F, 0.0F, st.main, 0.6F * in);
            glow(s, bx, by, bz, 0.35F, st.core, in);
        }
    }

    private static void prismVolley(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                    float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, false);
            double bx = TMP[0], by = TMP[1], bz = TMP[2];
            int col = VfxColor.hue(k / (float) n + a * 0.01F);
            sprite(s, VfxSprite.TRIANGLE, bx, by, bz, 0.45F, a * 0.3F + k, col, in);
            streak(s, bx, by, bz, bx - dx * 2.0D, by - dy * 2.0D, bz - dz * 2.0D, 0.25F, 0.0F, col, 0.8F * in);
            glow(s, bx, by, bz, 0.3F, 0xFFFFFF, 0.8F * in);
        }
    }

    private static void auroraVolley(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                     float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, false);
            double px = TMP[0], py = TMP[1], pz = TMP[2];
            int col = VfxColor.lerpRgb(st.main, st.accent, 0.5F + 0.5F * sin(a * 0.1F + k));
            for (int j = 1; j <= 5; j++) {
                float f = j / 5.0F;
                double nx = TMP[0] - dx * f * 2.6D;
                double ny = TMP[1] - dy * f * 2.6D + sin(a * 0.4F + f * 5.0F + k) * 0.25D;
                double nz = TMP[2] - dz * f * 2.6D;
                beam(s, px, py, pz, nx, ny, nz, 0.35F * (1.0F - f * 0.7F), col, in * (1.0F - f * 0.6F));
                px = nx;
                py = ny;
                pz = nz;
            }
            glow(s, TMP[0], TMP[1], TMP[2], 0.35F, st.core, in);
            sprite(s, VfxSprite.STAR, TMP[0], TMP[1], TMP[2], 0.25F, a * 0.2F, col, in);
        }
    }

    private static void arrowVolley(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                    float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, false);
            double bx = TMP[0], by = TMP[1], bz = TMP[2];
            hotBeam(s, bx - dx * 1.6D, by - dy * 1.6D, bz - dz * 1.6D, bx, by, bz, 0.06F, st.core, st.accent, in);
            needle(s, bx - dx * 0.1D, by - dy * 0.1D, bz - dz * 0.1D, dx, dy, dz, 0.5F, 0.1F, 0.0F, 0xFFF4C0, 0xFFFFFF, in);
            facing(s, VfxSprite.FEATHER, bx - dx * 1.5D, by - dy * 1.5D, bz - dz * 1.5D, -dz, 0.0F, dx, 0.3F, PI * 0.5F,
                    st.main, in, ADD);
            sprite(s, VfxSprite.FLARE, bx, by, bz, 0.7F, a * 0.2F + k, st.accent, 0.7F * in);
        }
    }

    private static void laserVolley(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                    float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, false);
            double bx = TMP[0], by = TMP[1], bz = TMP[2];
            hotBeam(s, bx - dx * 2.2D, by - dy * 2.2D, bz - dz * 2.2D, bx, by, bz, 0.07F, 0xFFFFFF, st.main, in);
            facing(s, VfxSprite.HEX, bx, by, bz, dx, dy, dz, 0.28F, a * 0.2F, st.accent, in, ADD);
        }
        // the drone that fired them hovers behind the volley for a moment
        gear(s, x - dx * 2.5D, y - dy * 2.5D + 0.4D, z - dz * 2.5D, dx, dy, dz, 0.5F, a * 0.3F, st.accent, 0.7F * in);
    }

    private static void homingSwarm(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float dx, float dy,
                                    float dz, float a, float in, int count, int seed) {
        int n = volleyCount(count);
        for (int k = 0; k < n; k++) {
            member(sp, x, y, z, dx, dy, dz, a, k, n, seed, true);
            double bx = TMP[0], by = TMP[1], bz = TMP[2];
            int main = st.mainAt(a, k);
            int acc = st.accentAt(a, k);
            switch (st.id) {
                case "nature" -> {
                    orb(s, bx, by, bz, 0.16F, st.core, main, acc, in);
                    for (int j = 0; j < 3; j++) {
                        float ang = a * 0.4F + j * TAU / 3.0F + k;
                        sprite(s, VfxSprite.LEAF, bx + cos(ang) * 0.35D, by + sin(ang * 1.3F) * 0.2D, bz + sin(ang) * 0.35D,
                                0.2F, ang, main, in);
                    }
                    streak(s, bx, by, bz, bx - dx * 1.2D, by - dy * 1.2D, bz - dz * 1.2D, 0.15F, 0.0F, acc, 0.7F * in);
                }
                case "spirit" -> {
                    // ghost flame with a wavy tail
                    sprite(s, VfxSprite.FLAME, bx, by + 0.1D, bz, 0.4F, 0.0F, main, in);
                    glow(s, bx, by, bz, 0.4F, st.core, 0.8F * in);
                    double px = bx, py = by, pz = bz;
                    for (int j = 1; j <= 4; j++) {
                        float f = j / 4.0F;
                        double nx = bx - dx * f * 1.6D;
                        double ny = by - dy * f * 1.6D + sin(a * 0.5F + f * 6.0F + k) * 0.25D;
                        double nz = bz - dz * f * 1.6D;
                        beam(s, px, py, pz, nx, ny, nz, 0.3F * (1.0F - f), main, 0.7F * in);
                        px = nx;
                        py = ny;
                        pz = nz;
                    }
                }
                case "nightmare" -> {
                    shade(s, VfxSprite.SMOKE, bx, by, bz, 0.6F, a * 0.1F + k, st.shadow, 0.7F * in);
                    sprite(s, VfxSprite.EYE, bx, by, bz, 0.35F, 0.0F, main, in);
                    facing(s, VfxSprite.CRESCENT, bx - dx * 0.3D, by - dy * 0.3D, bz - dz * 0.3D, dx, dy, dz, 0.45F,
                            a * 0.2F + k, acc, 0.8F * in, ADD);
                }
                case "chaos" -> {
                    double jx = bx + srand(seed + (int) a, k, 1) * 0.25D;
                    double jy = by + srand(seed + (int) a, k, 2) * 0.25D;
                    double jz = bz + srand(seed + (int) a, k, 3) * 0.25D;
                    orb(s, jx, jy, jz, 0.18F, st.core, main, acc, in);
                    sprite(s, VfxSprite.SHARD, jx, jy, jz, 0.4F, a * 0.5F + k, acc, in);
                    sprite(s, VfxSprite.TRIANGLE, bx, by, bz, 0.35F, -a * 0.4F, main, 0.6F * in);
                    streak(s, bx, by, bz, bx - dx * 1.2D, by - dy * 1.2D, bz - dz * 1.2D, 0.2F, 0.0F, main, 0.7F * in);
                }
                case "illusion" -> {
                    for (int j = 0; j < 3; j++) {
                        float off = (j - 1) * 0.35F * (0.5F + 0.5F * sin(a * 0.3F + k));
                        sprite(s, VfxSprite.HEX, bx + off, by, bz - off, 0.35F, a * 0.1F + j, j == 1 ? main : acc,
                                in * (j == 1 ? 1.0F : 0.4F));
                    }
                    glow(s, bx, by, bz, 0.3F, st.core, in);
                }
                case "creation" -> {
                    sprite(s, VfxSprite.STAR, bx, by, bz, 0.4F, a * 0.2F + k, main, in);
                    for (int j = 0; j < 3; j++) {
                        float ang = a * 0.35F + j * TAU / 3.0F;
                        sprite(s, VfxSprite.TRIANGLE, bx + cos(ang) * 0.4D, by + sin(ang) * 0.4D, bz, 0.14F, ang,
                                VfxColor.hue(j / 3.0F + a * 0.01F), in);
                    }
                    streak(s, bx, by, bz, bx - dx * 1.4D, by - dy * 1.4D, bz - dz * 1.4D, 0.2F, 0.0F, acc, 0.6F * in);
                }
                default -> orb(s, bx, by, bz, 0.15F, st.core, main, acc, in);
            }
        }
    }

    // ================================================================== 2. beams

    /** Element beam. True when the generic helix / rings must be skipped. */
    public static boolean beamForm(VfxSink s, ElementStyle st, VfxSpec sp, double sx, double sy, double sz, float dx, float dy,
                               float dz, float len, float w, float a, float in, int seed) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double ex = sx + dx * len, ey = sy + dy * len, ez = sz + dz * len;
        switch (st.id) {
            case "fire", "dragon" -> {
                flamethrower(s, st, sx, sy, sz, dx, dy, dz, len, w * (st.id.equals("dragon") ? 1.4F : 1.0F), a, in, seed);
                return true;
            }
            case "water" -> {
                underBeam(s, sx, sy, sz, ex, ey, ez, w * 2.0F, main, 0.6F * in);
                beam(s, sx, sy, sz, ex, ey, ez, w * 1.4F, acc, 0.5F * in);
                beam(s, sx, sy, sz, ex, ey, ez, w * 0.5F, st.core, 0.7F * in);
                spiralAlong(s, sx, sy, sz, dx, dy, dz, len, w * 1.05F, a * 0.5F, 3, acc, 0.75F * in, w * 0.3F);
                int drops = Math.min(18, (int) (len * 1.2F));
                for (int k = 0; k < drops; k++) {
                    float ph = (a / 10.0F + rand(seed, k, 1)) % 1.0F;
                    sphere(seed, k);
                    double d = ph * len;
                    sprite(s, VfxSprite.DROP, sx + dx * d + sphereX * w, sy + dy * d + sphereY * w - ph * 0.6D,
                            sz + dz * d + sphereZ * w, 0.2F, 0.0F, acc, in * (1.0F - ph));
                }
                splashCrown(s, ex, ey - 0.3D, ez, w * 1.6F, (a % 10.0F) / 10.0F, main, acc, in, seed + (int) (a / 10.0F),
                        VfxSprite.DROP);
                return true;
            }
            case "storm" -> {
                int ls = seed + (int) (a / 2.0F) * 7;
                for (int k = 0; k < 3; k++) {
                    bolt(s, sx, sy, sz, ex, ey, ez, ls + k * 5, w * (k == 0 ? 0.16F : 0.09F), k == 1 ? acc : main, in);
                }
                beam(s, sx, sy, sz, ex, ey, ez, w * 2.6F, main, 0.15F * in);
                sprite(s, VfxSprite.BOLT, ex, ey, ez, w * 3.0F, 0.0F, 0xFFFFFF, in);
                glow(s, ex, ey, ez, w * 3.0F, main, 0.7F * in);
                return true;
            }
            case "spectrum" -> {
                basis(dx, dy, dz);
                for (int band = 0; band < 6; band++) {
                    float off = (band - 2.5F) * w * 0.35F;
                    float wave = sin(a * 0.3F + band) * w * 0.05F;
                    double ox = VfxPrims.vx * (off + wave), oy = VfxPrims.vy * (off + wave), oz = VfxPrims.vz * (off + wave);
                    int col = VfxColor.hue(band / 6.0F + a * 0.005F);
                    underBeam(s, sx + ox, sy + oy, sz + oz, ex + ox, ey + oy, ez + oz, w * 0.35F, col, 0.55F * in);
                    beam(s, sx + ox, sy + oy, sz + oz, ex + ox, ey + oy, ez + oz, w * 0.4F, col, 0.8F * in);
                }
                beam(s, sx, sy, sz, ex, ey, ez, w * 0.4F, 0xFFFFFF, 0.7F * in);
                sprite(s, VfxSprite.TRIANGLE, sx + dx * 2.0D, sy + dy * 2.0D, sz + dz * 2.0D, 0.7F, a * 0.05F, 0xFFFFFF, 0.6F * in);
                return true;
            }
            case "void" -> {
                s.beam(VfxSprite.BEAM, sx, sy, sz, ex, ey, ez, w * 1.2F, w * 1.2F, VfxColor.argb(0.95F * in, 0x000000),
                        VfxColor.argb(0.95F * in, 0x000000), ALPHA);
                int cracks = Math.min(10, (int) (len / 2.0F));
                for (int k = 0; k < cracks; k++) {
                    double d = (k + 0.5D) / cracks * len;
                    facing(s, VfxSprite.CRACK, sx + dx * d, sy + dy * d, sz + dz * d, dx, dy, dz, w * 2.2F, k * 1.7F + a * 0.02F,
                            main, 0.7F * in, ADD);
                }
                return false;
            }
            case "phoenix" -> {
                for (int k = 0; k < 8; k++) {
                    float ph = (a / 10.0F + k / 8.0F) % 1.0F;
                    float ang = a * 0.3F + k * 0.8F;
                    basis(dx, dy, dz);
                    double d = ph * len;
                    double fx = sx + dx * d + (VfxPrims.ux * cos(ang) + VfxPrims.vx * sin(ang)) * w * 1.3F;
                    double fy = sy + dy * d + (VfxPrims.uy * cos(ang) + VfxPrims.vy * sin(ang)) * w * 1.3F;
                    double fz = sz + dz * d + (VfxPrims.uz * cos(ang) + VfxPrims.vz * sin(ang)) * w * 1.3F;
                    sprite(s, VfxSprite.FEATHER, fx, fy, fz, 0.5F, ang, acc, in * bump(ph, 0.2F));
                }
                return false;
            }
            case "angel" -> {
                for (int k = 0; k < 6; k++) {
                    float ph = (a / 16.0F + k / 6.0F) % 1.0F;
                    double d = ph * len;
                    ringN(s, sx + dx * d, sy + dy * d, sz + dz * d, dx, dy, dz, w * 2.2F, 0.0F, acc, 0.5F * in * (1.0F - ph));
                    sprite(s, VfxSprite.FEATHER, sx + dx * d + srand(seed, k, 1) * w * 2.0F, sy + dy * d + 0.5D - ph,
                            sz + dz * d + srand(seed, k, 2) * w * 2.0F, 0.3F, ph * 3.0F, st.main, in * (1.0F - ph));
                }
                return false;
            }
            case "light" -> {
                for (int k = 0; k < 5; k++) {
                    float ph = (a / 8.0F + k / 5.0F) % 1.0F;
                    double d = ph * len;
                    sprite(s, VfxSprite.FLARE, sx + dx * d, sy + dy * d, sz + dz * d, w * 4.0F, 0.785F, acc, 0.6F * in);
                }
                return false;
            }
            case "space" -> {
                int stars = Math.min(16, (int) len);
                for (int k = 0; k < stars; k++) {
                    float ph = (a / 20.0F + rand(seed, k, 1)) % 1.0F;
                    sphere(seed, k);
                    double d = ph * len;
                    sprite(s, VfxSprite.STAR, sx + dx * d + sphereX * w * 1.4F, sy + dy * d + sphereY * w * 1.4F,
                            sz + dz * d + sphereZ * w * 1.4F, 0.18F, a * 0.1F + k, k % 2 == 0 ? st.core : acc, in);
                }
                facing(s, VfxSprite.SPIRAL, ex, ey, ez, dx, dy, dz, w * 3.0F, a * 0.1F, main, in, ADD);
                return false;
            }
            case "aurora" -> {
                for (int band = 0; band < 2; band++) {
                    spiralAlong(s, sx, sy, sz, dx, dy, dz, len, w * 1.6F, a * 0.2F + band * PI, 1, band == 0 ? main : acc,
                            0.6F * in, w * 0.6F);
                }
                return false;
            }
            case "chaos" -> {
                int segs = Math.min(12, (int) (len / 1.5F));
                for (int k = 0; k < segs; k++) {
                    double d0 = (double) k / segs * len;
                    double d1 = (double) (k + 1) / segs * len;
                    int js = seed + (int) (a / 2.0F) * 13 + k;
                    double ox = srand(js, 1, 1) * w * 0.6D, oy = srand(js, 1, 2) * w * 0.6D, oz = srand(js, 1, 3) * w * 0.6D;
                    beam(s, sx + dx * d0 + ox, sy + dy * d0 + oy, sz + dz * d0 + oz, sx + dx * d1 + ox, sy + dy * d1 + oy,
                            sz + dz * d1 + oz, w * 0.6F, k % 2 == 0 ? main : acc, 0.7F * in);
                }
                return false;
            }
            case "plasma", "technology" -> {
                for (int k = 0; k < 5; k++) {
                    float ph = (a / 6.0F + k / 5.0F) % 1.0F;
                    double d = ph * len;
                    if (st.id.equals("plasma")) {
                        ringN(s, sx + dx * d, sy + dy * d, sz + dz * d, dx, dy, dz, w * 1.6F, a * 0.2F, acc, in * 0.8F);
                    } else {
                        facing(s, VfxSprite.HEX, sx + dx * d, sy + dy * d, sz + dz * d, dx, dy, dz, w * 1.8F, 0.0F, acc,
                                in * 0.8F, ADD);
                    }
                }
                if (st.id.equals("technology")) {
                    gear(s, sx + dx * 2.5D, sy + dy * 2.5D, sz + dz * 2.5D, dx, dy, dz, Math.min(1.2F, w * 0.9F), a * 0.2F, acc, 0.6F * in);
                }
                return false;
            }
            case "solar" -> {
                sun(s, ex, ey, ez, Math.min(1.6F, w * 0.6F), a, st.core, main, acc, 0.8F * in, seed);
                for (int k = 0; k < 6; k++) {
                    float ph = (a / 7.0F + k / 6.0F) % 1.0F;
                    double d = ph * len;
                    sprite(s, VfxSprite.FLAME, sx + dx * d, sy + dy * d + w * 0.5D, sz + dz * d, w * 1.1F, 0.0F, acc,
                            0.6F * in * (1.0F - ph * 0.5F));
                }
                return false;
            }
            default -> {
                return false;
            }
        }
    }

    private static void flamethrower(VfxSink s, ElementStyle st, double sx, double sy, double sz, float dx, float dy, float dz,
                                     float len, float w, float a, float in, int seed) {
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double ex = sx + dx * len, ey = sy + dy * len, ez = sz + dz * len;
        s.beam(VfxSprite.BEAM, sx, sy, sz, ex, ey, ez, w * 0.6F, w * 4.0F, VfxColor.argb(0.45F * in, main),
                VfxColor.argb(0.1F * in, main), ALPHA);
        s.beam(VfxSprite.BEAM, sx, sy, sz, ex, ey, ez, w * 0.8F, w * 4.5F, VfxColor.argb(0.5F * in, main),
                VfxColor.argb(0.15F * in, acc), ADD);
        s.beam(VfxSprite.BEAM, sx, sy, sz, ex, ey, ez, w * 0.3F, w * 1.5F, VfxColor.argb(0.9F * in, st.core),
                VfxColor.argb(0.2F * in, main), ADD);
        basis(dx, dy, dz);
        float bu1 = VfxPrims.ux, bu2 = VfxPrims.uy, bu3 = VfxPrims.uz, bv1 = VfxPrims.vx, bv2 = VfxPrims.vy, bv3 = VfxPrims.vz;
        int n = Math.min(30, (int) (len * 2.0F) + 6);
        for (int k = 0; k < n; k++) {
            float ph = (a / 7.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float spread = w * (0.2F + 1.8F * ph) * rand(seed, k, 3);
            double d = 1.0D + ph * (len - 1.0D);
            double fx = sx + dx * d + (bu1 * cos(ang) + bv1 * sin(ang)) * spread;
            double fy = sy + dy * d + (bu2 * cos(ang) + bv2 * sin(ang)) * spread + ph * ph * 0.8D;
            double fz = sz + dz * d + (bu3 * cos(ang) + bv3 * sin(ang)) * spread;
            float size = w * (0.5F + 2.2F * ph);
            sprite(s, VfxSprite.FLAME, fx, fy, fz, size, srand(seed, k, 4) * 0.4F, k % 3 == 0 ? acc : main,
                    in * bump(ph, 0.12F) * 0.9F);
            if (k % 4 == 0 && ph > 0.5F) {
                shade(s, VfxSprite.SMOKE, fx, fy + size * 0.6F, fz, size * 1.3F, k + a * 0.05F, st.shadow,
                        0.35F * in * (ph - 0.5F) * 2.0F);
            }
        }
        sprite(s, VfxSprite.FLARE, sx, sy, sz, Math.min(1.2F, w * 1.4F), a * 0.2F, VfxColor.hot(main, 0.3F), 0.7F * in);
    }

    private static void spiralAlong(VfxSink s, double sx, double sy, double sz, float dx, float dy, float dz, float len,
                                    float r, float phase, int strands, int rgb, float a, float width) {
        basis(dx, dy, dz);
        float bu1 = VfxPrims.ux, bu2 = VfxPrims.uy, bu3 = VfxPrims.uz, bv1 = VfxPrims.vx, bv2 = VfxPrims.vy, bv3 = VfxPrims.vz;
        int seg = Math.max(6, Math.min(26, (int) (len * 1.3F)));
        for (int strand = 0; strand < strands; strand++) {
            double lx = 0, ly = 0, lz = 0;
            for (int i = 0; i <= seg; i++) {
                float f = (float) i / seg;
                float ang = phase + f * len * 0.7F + strand * TAU / strands;
                float c = cos(ang) * r;
                float sn = sin(ang) * r;
                double hx = sx + dx * f * len + bu1 * c + bv1 * sn;
                double hy = sy + dy * f * len + bu2 * c + bv2 * sn;
                double hz = sz + dz * f * len + bu3 * c + bv3 * sn;
                if (i > 0) {
                    beam(s, lx, ly, lz, hx, hy, hz, width, rgb, a * clamp01(f * 6.0F));
                }
                lx = hx;
                ly = hy;
                lz = hz;
            }
        }
    }

    // ================================================================== 3. charge

    /**
     * Small signature object forming at (x, y, z) (hand charge, size about 0.3 - 0.6) or big one
     * above an ultimate caster. Returns true when the element drew its own core.
     */
    public static boolean object(VfxSink s, ElementStyle st, double x, double y, double z, float size, float a, float in,
                                 int seed) {
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        switch (st.id) {
            case "fire", "dragon" -> {
                orb(s, x, y, z, size * 0.7F, core, main, acc, in);
                for (int k = 0; k < 5; k++) {
                    float ang = k * TAU / 5.0F + a * 0.2F;
                    float flick = 0.8F + 0.3F * sin(a * 1.6F + k * 2.0F);
                    sprite(s, VfxSprite.FLAME, x + cos(ang) * size * 0.5F, y + size * 0.4F, z + sin(ang) * size * 0.5F,
                            size * flick, 0.0F, k % 2 == 0 ? main : acc, in);
                }
            }
            case "solar" -> sun(s, x, y, z, size * 0.9F, a, core, main, acc, in, seed);
            case "water" -> {
                shade(s, VfxSprite.GLOW, x, y, z, size * 1.6F, 0.0F, main, 0.55F * in);
                sprite(s, VfxSprite.BUBBLE, x, y, z, size * 1.2F, 0.0F, acc, in);
                ringN(s, x, y, z, 0.3F, 1.0F, 0.2F, size * 1.4F, a * 0.2F, acc, in);
                ringN(s, x, y, z, -0.4F, 0.6F, 0.7F, size * 1.2F, -a * 0.2F, main, in);
            }
            case "wind" -> tornado(s, x, y - size * 1.2F, z, size * 3.0F, size * 0.3F, size * 1.3F, a, 1.4F, main, acc,
                    0xC8F4FF, in, seed, VfxSprite.CRESCENT);
            case "storm" -> {
                orb(s, x, y, z, size * 0.5F, core, main, acc, in);
                sprite(s, VfxSprite.BOLT, x, y, z, size * 1.5F, 0.0F, 0xFFFFFF, in);
                int ls = seed + (int) (a / 2.0F) * 7;
                for (int k = 0; k < 3; k++) {
                    sphere(ls, k);
                    bolt(s, x, y, z, x + sphereX * size * 3.0F, y + sphereY * size * 3.0F, z + sphereZ * size * 3.0F, ls + k,
                            0.03F + size * 0.02F, main, in);
                }
            }
            case "time" -> {
                hourglass(s, x, y - size * 1.1F, z, size * 2.2F, a * 3.0F, (a * 0.02F) % 1.0F, acc, main, main, in);
                sprite(s, VfxSprite.CLOCK, x, y, z, size * 2.0F, -a * 0.05F, main, 0.7F * in);
            }
            case "gravity" -> GravityForms.object(s, x, y, z, size, a, in, seed);
            case "void" -> {
                ringedOrb(s, x, y, z, size * 0.6F, a, core, main, acc, st.shadow, in, true);
                sprite(s, VfxSprite.CRACK, x, y, z, size * 2.0F, a * 0.05F, acc, in);
            }
            case "space" -> {
                ringedOrb(s, x, y, z, size * 0.6F, a, core, main, acc, st.shadow, in, false);
                for (int k = 0; k < 5; k++) {
                    float ang = a * 0.1F + k * TAU / 5.0F;
                    sprite(s, VfxSprite.STAR, x + cos(ang) * size * 2.0F, y + sin(ang * 1.7F) * size, z + sin(ang) * size * 2.0F,
                            size * 0.4F, ang, core, in);
                }
            }
            case "phoenix" -> {
                orb(s, x, y, z, size * 0.6F, core, main, acc, in);
                for (int k = 0; k < 6; k++) {
                    float ang = k * TAU / 6.0F + a * 0.15F;
                    sprite(s, VfxSprite.FEATHER, x + cos(ang) * size * 1.1F, y + sin(ang) * size * 1.1F, z, size * 0.8F,
                            ang - PI * 0.5F, k % 2 == 0 ? main : acc, in);
                }
            }
            case "angel" -> {
                orb(s, x, y, z, size * 0.5F, core, main, acc, in);
                ringH(s, x, y + size * 1.2F, z, size * 1.2F, acc, in);
                for (int side = -1; side <= 1; side += 2) {
                    sprite(s, VfxSprite.WING, x + side * size * 1.1F, y + size * 0.3F, z, size * 1.1F, side > 0 ? 0.0F : PI,
                            main, 0.55F * in);
                }
            }
            case "ice" -> {
                orb(s, x, y, z, size * 0.5F, core, main, acc, in);
                sprite(s, VfxSprite.SNOWFLAKE, x, y, z, size * 2.0F, a * 0.05F, 0xFFFFFF, in);
            }
            case "sound" -> {
                orb(s, x, y, z, size * 0.45F, core, main, acc, in);
                for (int k = 0; k < 3; k++) {
                    float ph = (a / 8.0F + k / 3.0F) % 1.0F;
                    sprite(s, VfxSprite.RING, x, y, z, size * (0.8F + 2.0F * ph), 0.0F, acc, in * (1.0F - ph));
                }
                sprite(s, VfxSprite.NOTE, x + size, y + size, z, size, sin(a * 0.3F) * 0.3F, main, in);
            }
            case "earth", "lava" -> {
                boolean molten = st.id.equals("lava");
                int rock = molten ? 0x2A1208 : VfxColor.lerpRgb(st.shadow, st.accent, 0.5F);
                for (int k = 0; k < 4; k++) {
                    float ang = a * 0.12F + k * TAU / 4.0F;
                    cube(s, x + cos(ang) * size * 1.2F, y + sin(ang * 1.5F) * size * 0.4F, z + sin(ang) * size * 1.2F,
                            size * 0.7F, ang, ang * 0.7F, rock, in);
                }
                glow(s, x, y, z, size * (molten ? 1.8F : 1.0F), main, (molten ? 0.8F : 0.3F) * in);
            }
            case "grass", "nature" -> {
                orb(s, x, y, z, size * 0.45F, core, main, acc, in);
                bloomSmall(s, x, y, z, size * 1.5F, a, acc, main, in);
            }
            case "creation" -> {
                orb(s, x, y, z, size * 0.5F, core, main, acc, in);
                for (int k = 0; k < 3; k++) {
                    float ang = a * 0.2F + k * TAU / 3.0F;
                    sprite(s, VfxSprite.TRIANGLE, x + cos(ang) * size * 1.4F, y + sin(ang) * size * 1.4F, z, size * 0.6F, ang,
                            VfxColor.hue(k / 3.0F + a * 0.01F), in);
                }
                sprite(s, VfxSprite.STAR, x, y, z, size * 1.6F, a * 0.05F, main, in);
            }
            case "crystal", "spectrum" -> {
                prism(s, x, y - size, z, size * 2.0F, size * 0.4F, a * 0.05F, 0.0F, 0.0F, acc, main, in);
                sprite(s, VfxSprite.TRIANGLE, x, y, z, size * 1.6F, a * 0.05F,
                        st.id.equals("spectrum") ? VfxColor.hue(a * 0.02F) : main, 0.8F * in);
            }
            case "darkness" -> {
                shade(s, VfxSprite.SMOKE, x, y, z, size * 2.2F, a * 0.05F, st.shadow, 0.8F * in);
                glow(s, x, y, z, size * 1.4F, main, 0.6F * in);
                shade(s, VfxSprite.GLOW, x, y, z, size * 0.7F, 0.0F, 0x000000, in);
            }
            case "nightmare" -> {
                shade(s, VfxSprite.SMOKE, x, y, z, size * 2.2F, a * 0.05F, st.shadow, 0.8F * in);
                sprite(s, VfxSprite.EYE, x, y, z, size * 1.4F, 0.0F, main, in);
            }
            case "reaper" -> {
                shade(s, VfxSprite.SMOKE, x, y, z, size * 2.0F, a * 0.05F, st.shadow, 0.7F * in);
                sprite(s, VfxSprite.SKULL, x, y, z, size * 1.3F, 0.0F, acc, in);
                glow(s, x - size * 0.25F, y + size * 0.1F, z, size * 0.2F, main, in);
                glow(s, x + size * 0.25F, y + size * 0.1F, z, size * 0.2F, main, in);
            }
            case "spirit" -> {
                sprite(s, VfxSprite.FLAME, x, y + size * 0.3F, z, size * 1.5F, 0.0F, main, in);
                glow(s, x, y, z, size, core, in);
                for (int k = 0; k < 3; k++) {
                    float ang = a * 0.2F + k * TAU / 3.0F;
                    sprite(s, VfxSprite.FLAME, x + cos(ang) * size * 1.5F, y + sin(ang * 2.0F) * size * 0.3F,
                            z + sin(ang) * size * 1.5F, size * 0.6F, 0.0F, acc, in);
                }
            }
            case "plasma" -> {
                orb(s, x, y, z, size * 0.6F, core, main, acc, in);
                ringN(s, x, y, z, 0.5F, 0.7F, 0.5F, size * 1.3F, a * 0.3F, acc, in);
                int ls = seed + (int) (a / 2.0F) * 7;
                sphere(ls, 1);
                bolt(s, x, y, z, x + sphereX * size * 2.5F, y + sphereY * size * 2.5F, z + sphereZ * size * 2.5F, ls,
                        0.03F, main, in);
            }
            case "chaos" -> {
                for (int k = 0; k < 4; k++) {
                    int js = seed + (int) (a / 3.0F) * 5 + k;
                    sprite(s, k % 2 == 0 ? VfxSprite.SHARD : VfxSprite.TRIANGLE, x + srand(js, 1, 1) * size,
                            y + srand(js, 1, 2) * size, z + srand(js, 1, 3) * size, size * 0.8F, a * 0.3F + k,
                            VfxColor.hue(rand(js, 2, 1)), in);
                }
                orb(s, x, y, z, size * 0.4F, core, main, acc, in);
            }
            case "aurora" -> {
                orb(s, x, y, z, size * 0.4F, core, main, acc, in);
                for (int k = 0; k < 3; k++) {
                    float ang = a * 0.1F + k * TAU / 3.0F;
                    streak(s, x, y, z, x + cos(ang) * size * 2.5F, y + size * 1.5F, z + sin(ang) * size * 2.5F, size * 0.6F, 0.0F,
                            k % 2 == 0 ? main : acc, in);
                }
            }
            case "explosion" -> {
                cube(s, x, y, z, size * 0.9F, a * 0.2F, a * 0.15F, 0x3A4030, in);
                sprite(s, VfxSprite.FLARE, x, y + size * 0.7F, z, size * (1.0F + 0.4F * sin(a * 1.5F)), a * 0.5F, acc, in);
                glow(s, x, y, z, size * 1.6F, main, 0.4F * in * (0.5F + 0.5F * sin(a * 0.8F)));
            }
            case "illusion" -> {
                for (int k = 0; k < 3; k++) {
                    float ang = a * 0.15F + k * TAU / 3.0F;
                    sprite(s, VfxSprite.HEX, x + cos(ang) * size, y, z + sin(ang) * size, size * 0.8F, ang, k == 0 ? main : acc,
                            in * 0.8F);
                }
                orb(s, x, y, z, size * 0.4F, core, main, acc, in);
            }
            case "acid", "slime" -> {
                float squash = 1.0F + 0.15F * sin(a * 0.7F);
                shade(s, VfxSprite.GLOW, x, y, z, size * 1.4F * squash, 0.0F, acc, 0.75F * in);
                sprite(s, VfxSprite.BUBBLE, x, y, z, size * squash, 0.0F, core, in);
                for (int k = 0; k < 3; k++) {
                    float ph = (a / 9.0F + k / 3.0F) % 1.0F;
                    sprite(s, VfxSprite.BUBBLE, x + srand(seed, k, 1) * size, y + ph * size * 2.0F, z, size * 0.3F, 0.0F, main,
                            in * (1.0F - ph));
                }
            }
            case "technology" -> {
                orb(s, x, y, z, size * 0.4F, core, main, acc, in);
                facing(s, VfxSprite.GEAR, x, y, z, 0.0F, 0.0F, 1.0F, size * 1.4F, a * 0.1F, acc, in, ADD);
                facing(s, VfxSprite.HEX, x, y, z, 0.0F, 1.0F, 0.0F, size * 1.8F, -a * 0.05F, main, 0.8F * in, ADD);
            }
            case "light" -> {
                orb(s, x, y, z, size * 0.5F, core, main, acc, in);
                sprite(s, VfxSprite.FLARE, x, y, z, size * 3.0F, 0.785F, acc, in);
                sprite(s, VfxSprite.FLARE, x, y, z, size * 2.4F, a * 0.02F, main, in);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void bloomSmall(VfxSink s, double x, double y, double z, float r, float a, int petal, int leaf, float in) {
        for (int k = 0; k < 5; k++) {
            float ang = k * TAU / 5.0F + a * 0.05F;
            sprite(s, k % 2 == 0 ? VfxSprite.PETAL : VfxSprite.LEAF, x + cos(ang) * r * 0.7F, y + sin(ang) * r * 0.7F, z,
                    r * 0.45F, ang, k % 2 == 0 ? petal : leaf, in);
        }
    }

    // ================================================================== 4. impact / hit

    /** Element accent where a spell lands. {@code r} impact radius, t 0..1 over the effect life. */
    public static void impact(VfxSink s, ElementStyle st, VfxSpec sp, double px, double py, double pz, float a, float t, float r,
                              int seed) {
        float f = 1.0F - t;
        float e = easeOutCubic(t);
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double gy = py + 0.06D;
        switch (st.id) {
            case "fire", "dragon" -> {
                flameRing(s, px, gy, pz, r * (0.4F + 0.7F * e), r * 0.9F * f + 0.3F, a, main, acc, core, f, seed);
                for (int k = 0; k < 6; k++) {
                    float ph = clamp01(t * 1.3F - k * 0.05F);
                    sprite(s, VfxSprite.FLAME, px + srand(seed, k, 1) * r * 0.4D, py + ph * r * 1.4D, pz + srand(seed, k, 2) * r * 0.4D,
                            r * 0.6F * (1.0F - ph) + 0.2F, 0.0F, k % 2 == 0 ? main : acc, f);
                }
            }
            case "solar" -> {
                sun(s, px, py + 1.0D, pz, r * 0.6F * (0.4F + 0.6F * e), a, core, main, acc, f, seed);
                flat(s, VfxSprite.SUN, px, gy, pz, r * 1.4F * e, a * 0.02F, acc, f, ADD);
            }
            case "water" -> splashCrown(s, px, gy, pz, r, t, main, acc, 1.0F, seed, VfxSprite.DROP);
            case "acid" -> {
                splashCrown(s, px, gy, pz, r, t, main, acc, 1.0F, seed, VfxSprite.BUBBLE);
                flat(s, VfxSprite.GLOW, px, gy, pz, r * 1.2F, 0.0F, acc, 0.7F * f, ALPHA);
                bubbles(s, px, py, pz, r, a, main, 0.9F * f, seed);
            }
            case "slime" -> {
                splashCrown(s, px, gy, pz, r, t, main, acc, 1.0F, seed, VfxSprite.BUBBLE);
                flat(s, VfxSprite.GLOW, px, gy, pz, r * 1.1F, 0.0F, acc, 0.8F * f, ALPHA);
            }
            case "wind" -> tornado(s, px, py, pz, Math.min(r, 5.0F) * 2.0F * (0.5F + 0.5F * e), r * 0.2F, r * 0.75F, a, 1.6F, main,
                    acc, 0x8FB4BE, 0.8F * f, seed, VfxSprite.LEAF);
            case "storm" -> skyBolt(s, px, py, pz, 18.0F, t, main, core, 1.0F, seed, 0.12F + r * 0.02F);
            case "earth" -> {
                spikeRing(s, px, py, pz, r * 0.7F, r * 0.7F + 0.6F, easeOutCubic(clamp01(t * 3.0F)) * (1.0F - clamp01((t - 0.7F) / 0.3F)),
                        Math.min(12, 5 + (int) r * 2), VfxColor.lerpRgb(st.shadow, st.accent, 0.5F), st.accent, 1.0F, seed, false);
                flat(s, VfxSprite.CRACK, px, gy, pz, r * 1.2F, seed, st.shadow, 0.9F * f, ALPHA);
            }
            case "lava" -> {
                fountain(s, px, py, pz, r * 1.6F, r, a, core, main, 0x2A1208, f, seed);
                flat(s, VfxSprite.CRACK, px, gy, pz, r * 1.3F, seed, main, f, ADD);
            }
            case "ice" -> {
                spikeRing(s, px, py, pz, r * 0.6F, r * 0.8F + 0.5F, easeOutCubic(clamp01(t * 3.0F)) * (1.0F - clamp01((t - 0.75F) / 0.25F)),
                        Math.min(12, 5 + (int) r * 2), st.main, 0xFFFFFF, 0.9F, seed, true);
                snowflake(s, px, gy, pz, r * 1.2F * (0.4F + 0.6F * e), a * 0.02F, main, acc, f);
            }
            case "crystal" -> spikeRing(s, px, py, pz, r * 0.5F, r * 0.9F + 0.6F,
                    easeOutCubic(clamp01(t * 3.0F)) * (1.0F - clamp01((t - 0.75F) / 0.25F)), Math.min(10, 4 + (int) r * 2),
                    st.accent, st.main, 0.9F, seed, true);
            case "grass", "nature" -> {
                bloom(s, px, py, pz, r * 0.9F, e, a, acc, core, f);
                for (int k = 0; k < 4; k++) {
                    tentacle(s, px + cos(k * 1.57F + seed) * r * 0.6D, py, pz + sin(k * 1.57F + seed) * r * 0.6D,
                            r * 1.2F * bump(t, 0.25F), 0.3F, a, seed + k * 31, 0x2E6B1E, main, f, false, VfxSprite.LEAF);
                }
            }
            case "sound" -> {
                for (int k = 0; k < 4; k++) {
                    float tk = clamp01((t - k * 0.08F) / 0.75F);
                    ringH(s, px, gy + k * 0.4D, pz, r * (0.2F + 1.2F * easeOutCubic(tk)), k % 2 == 0 ? main : acc, 1.0F - tk);
                    ringN(s, px, py + 1.0D, pz, 1.0F, 0.0F, 0.0F, r * (0.2F + 1.0F * easeOutCubic(tk)), 0.0F, acc,
                            0.6F * (1.0F - tk));
                }
                for (int k = 0; k < 5; k++) {
                    float ang = k * TAU / 5.0F + seed;
                    sprite(s, VfxSprite.NOTE, px + cos(ang) * r * e, py + 0.6D + e * 1.5D, pz + sin(ang) * r * e, 0.45F,
                            srand(seed, k, 1) * 0.4F, k % 2 == 0 ? main : acc, f);
                }
            }
            case "plasma" -> {
                for (int k = 0; k < 3; k++) {
                    float tilt = 0.5F + k * 0.9F;
                    ringN(s, px, py + 0.5D, pz, sin(tilt), cos(tilt), 0.3F * k, r * (0.3F + 1.0F * e), a * 0.1F, k == 1 ? acc : main,
                            f);
                }
            }
            case "spirit" -> {
                for (int k = 0; k < 6; k++) {
                    float ph = clamp01(t * 1.2F - k * 0.04F);
                    float ang = k * TAU / 6.0F + seed;
                    sprite(s, VfxSprite.FLAME, px + cos(ang) * r * 0.6F * ph, py + 0.3D + ph * r * 1.5D, pz + sin(ang) * r * 0.6F * ph,
                            0.6F, 0.0F, k % 2 == 0 ? main : acc, 1.0F - ph);
                }
                sprite(s, VfxSprite.SKULL, px, py + 1.0D + e, pz, 0.8F, 0.0F, acc, 0.5F * f);
            }
            case "gravity" -> GravityForms.impact(s, px, py, pz, a, t, r, seed);
            case "void" -> {
                shade(s, VfxSprite.GLOW, px, py + 0.8D, pz, r * (1.0F - e * 0.7F) + 0.2F, 0.0F, 0x000000, f);
                sprite(s, VfxSprite.RING, px, py + 0.8D, pz, r * (1.0F - e * 0.6F) / 0.78F + 0.2F, 0.0F, main, f);
                flat(s, VfxSprite.CRACK, px, gy, pz, r * 1.3F, seed, main, f, ADD);
                inwardStreaks(s, px, py + 0.8D, pz, r * 1.6F, a, acc, f, seed);
            }
            case "space" -> {
                galaxy(s, px, gy, pz, r * (0.5F + 0.8F * e), a * 3.0F, core, main, acc, f, seed);
            }
            case "light", "angel" -> {
                lightPillar(s, px, py, pz, 18.0F, 0.25F + r * 0.08F, a, core, main, f);
                if (st.id.equals("angel")) {
                    for (int k = 0; k < 5; k++) {
                        float ph = clamp01(t * 1.2F + rand(seed, k, 1) * 0.2F);
                        sprite(s, VfxSprite.FEATHER, px + srand(seed, k, 2) * r, py + 3.0D - ph * 3.0D, pz + srand(seed, k, 3) * r,
                                0.4F, ph * 4.0F + k, acc, 1.0F - ph);
                    }
                }
            }
            case "darkness" -> {
                for (int k = 0; k < 5; k++) {
                    float ang = k * TAU / 5.0F + seed;
                    tentacle(s, px + cos(ang) * r * 0.5D, py, pz + sin(ang) * r * 0.5D, r * 1.8F * bump(t, 0.3F), 0.45F, a,
                            seed + k * 17, st.shadow, main, 1.0F, true, -1);
                }
            }
            case "nightmare" -> {
                sprite(s, VfxSprite.EYE, px, py + 1.4D, pz, r * 0.9F * bump(t, 0.25F), 0.0F, main, 1.0F);
                for (int k = 0; k < 3; k++) {
                    float ph = clamp01(t * 1.2F - k * 0.1F);
                    sprite(s, VfxSprite.SKULL, px + srand(seed, k, 1) * r, py + 0.5D + ph * 2.0D, pz + srand(seed, k, 2) * r,
                            0.5F, srand(seed, k, 3) * 0.3F, acc, (1.0F - ph) * 0.8F);
                }
            }
            case "time" -> {
                clockDial(s, px, gy, pz, r * (0.6F + 0.6F * e), a * -6.0F, 1.0F, main, acc, f);
                hourglass(s, px, py + 0.2D, pz, 1.6F * (0.5F + 0.5F * e), a * 2.0F, t, acc, main, main, f);
            }
            case "phoenix" -> {
                wings(s, px, py + 0.5D, pz, 0.0F, 1.0F, Math.min(r * 0.6F + 0.8F, 3.2F), e, a, main, acc, 0.8F * f);
                flameRing(s, px, gy, pz, r * (0.4F + 0.7F * e), r * 0.6F * f + 0.2F, a, main, acc, core, f, seed);
            }
            case "spectrum" -> {
                rainbow(s, px, py, pz, 1.0F, 0.3F, r * (0.6F + 0.8F * e), a, f);
                for (int k = 0; k < 6; k++) {
                    sphere(seed, k);
                    sprite(s, VfxSprite.TRIANGLE, px + sphereX * r * e, py + 0.5D + Math.abs(sphereY) * r * e, pz + sphereZ * r * e,
                            0.4F, a * 0.2F + k, VfxColor.hue(k / 6.0F), f);
                }
            }
            case "reaper" -> {
                sprite(s, VfxSprite.SKULL, px, py + 1.2D + e * 0.8D, pz, 0.9F + r * 0.2F, 0.0F, acc, f);
                facing(s, VfxSprite.CRESCENT, px, py + 1.0D, pz, 0.6F, 0.2F, 0.8F, r * 1.2F * (0.5F + 0.5F * e), seed + e * 2.0F,
                        main, f, ADD);
            }
            case "chaos" -> {
                int ls = seed + (int) (a / 2.0F) * 7;
                for (int k = 0; k < 6; k++) {
                    sphere(ls, k);
                    float d = r * e;
                    sprite(s, k % 2 == 0 ? VfxSprite.SHARD : VfxSprite.TRIANGLE, px + sphereX * d, py + 0.6D + sphereY * d,
                            pz + sphereZ * d, 0.5F, a * 0.3F + k, VfxColor.hue(rand(ls, k, 9)), f);
                }
                bolt(s, px, py + 0.5D, pz, px + srand(ls, 1, 1) * r, py + 2.0D, pz + srand(ls, 1, 2) * r, ls, 0.04F, main, f);
            }
            case "aurora" -> aurora(s, px, py, pz, 1.0F, 0.2F, r * 2.4F, r * 2.2F * (0.4F + 0.6F * e), a, main, acc, f);
            case "explosion" -> mushroom(s, px, py, pz, r * 1.8F, r * 0.7F, t, a, core, main, 0x4A3A30, 1.0F, seed);
            case "illusion" -> {
                for (int k = 0; k < 6; k++) {
                    float ang = k * TAU / 6.0F + a * 0.05F;
                    sprite(s, VfxSprite.HEX, px + cos(ang) * r * e, py + 1.0D, pz + sin(ang) * r * e, 0.6F, ang, k % 2 == 0 ? main : acc,
                            f);
                }
            }
            case "technology" -> {
                reticle(s, px, gy, pz, r * (1.4F - 0.5F * e), a * 3.0F, main, acc, f);
                hexDome(s, px, py, pz, r * (0.3F + 0.7F * e), a, main, acc, 0.6F * f);
            }
            case "creation" -> {
                for (int k = 0; k < 7; k++) {
                    float ang = k * TAU / 7.0F + seed;
                    float ph = clamp01(t * 1.3F - k * 0.03F);
                    sprite(s, k % 2 == 0 ? VfxSprite.STAR : VfxSprite.TRIANGLE, px + cos(ang) * r * ph, py + 0.5D + ph * 1.6D,
                            pz + sin(ang) * r * ph, 0.5F, ang + a * 0.1F, VfxColor.hue(k / 7.0F), 1.0F - ph);
                }
                bloom(s, px, py, pz, r * 0.7F, e, a, main, core, f);
            }
            default -> {
            }
        }
    }

    private static void bubbles(VfxSink s, double x, double y, double z, float r, float a, int rgb, float alpha, int seed) {
        for (int k = 0; k < 8; k++) {
            float ph = (a / 12.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float d = r * (float) Math.sqrt(rand(seed, k, 3));
            sprite(s, VfxSprite.BUBBLE, x + cos(ang) * d, y + 0.1D + ph * 0.8D, z + sin(ang) * d, 0.15F + 0.25F * ph, 0.0F, rgb,
                    alpha * bump(ph, 0.3F));
        }
    }

    /** Icon flashed on every damaged target (snowflake, note, skull, eye...). */
    public static void hit(VfxSink s, ElementStyle st, double cx, double cy, double cz, float h, float t, float a, int seed) {
        float f = 1.0F - t;
        float e = easeOutCubic(t);
        int icon;
        switch (st.id) {
            case "ice" -> icon = VfxSprite.SNOWFLAKE;
            case "sound" -> icon = VfxSprite.NOTE;
            case "reaper" -> icon = VfxSprite.SKULL;
            case "nightmare" -> icon = VfxSprite.EYE;
            case "storm", "plasma", "technology" -> icon = VfxSprite.BOLT;
            case "time" -> icon = VfxSprite.CLOCK;
            case "grass", "nature", "creation" -> icon = VfxSprite.PETAL;
            case "acid", "slime", "water" -> icon = VfxSprite.BUBBLE;
            case "gravity", "void", "space" -> icon = VfxSprite.SPIRAL;
            case "solar" -> icon = VfxSprite.SUN;
            case "spectrum", "crystal" -> icon = VfxSprite.TRIANGLE;
            case "fire", "lava", "dragon", "phoenix" -> icon = VfxSprite.FLAME;
            case "angel", "light" -> icon = VfxSprite.FLARE;
            default -> {
                return;
            }
        }
        sprite(s, icon, cx, cy + h * 0.35D + e * 0.6D, cz, 0.35F + 0.25F * h * (0.6F + 0.4F * e), 0.0F, st.accent, f * 0.9F);
        if (st.id.equals("storm")) {
            // every storm hit is struck from the sky
            skyBolt(s, cx, cy - h * 0.5D, cz, 12.0F, t, st.main, st.core, 0.8F, seed, 0.07F);
        }
    }

    // ================================================================== 5. zones (AoE + ultimates)

    /**
     * Area effect body. (cx, cy, cz) is the zone center on the ground (moving zones pass their
     * current front), (dirX, dirZ) the travel / facing direction. True when drawn here.
     */
    public static boolean zone(VfxSink s, ElementStyle st, VfxSpec sp, double cx, double cy, double cz, float a, float life,
                               float r, float in, int seed, VfxPainter.PointSource points, float dirX, float dirZ) {
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double gy = cy + 0.05D;
        if (Batch1Forms.zone(s, st, sp, cx, cy, cz, a, life, r, in, seed, points, dirX, dirZ)) {
            return true;
        }
        if (Batch2Forms.zone(s, st, sp, cx, cy, cz, a, life, r, in, seed, points, dirX, dirZ)) {
            return true;
        }
        if (Batch3Forms.zone(s, st, sp, cx, cy, cz, a, life, r, in, seed, points, dirX, dirZ)) {
            return true;
        }
        if (Batch4Forms.zone(s, st, sp, cx, cy, cz, a, life, r, in, seed, points, dirX, dirZ)) {
            return true;
        }
        switch (sp.shape) {
            // ---------------------------------------------------------- new ultimates
            case TORNADO -> {
                float h = 9.0F + r * 1.1F;
                tornado(s, cx, cy, cz, h, r * 0.22F, r * 0.85F, a, 1.5F, main, acc, 0x8FB4BE, in, seed,
                        a % 40.0F < 20.0F ? VfxSprite.LEAF : VfxSprite.CRESCENT);
                ringH(s, cx, gy, cz, r * 1.6F, main, 0.4F * in);
                return true;
            }
            case TIDAL_WAVE -> {
                boolean slime = st.id.equals("slime");
                int water = slime ? 0x2ECC5A : 0x1E6FD8;
                int light = slime ? 0x9CFF9C : 0x8FE3FF;
                float grow = clamp01(a / 8.0F);
                wave(s, cx, cy, cz, dirX, dirZ, r * 2.4F, (4.0F + r * 0.5F) * grow, a, water, light, 0xFFFFFF, in, seed);
                return true;
            }
            case THUNDERSTORM -> {
                double top = cy + 14.0D;
                cloudDisc(s, cx, top, cz, r * 1.2F, a, 0x1C2236, main, in, seed);
                rune(s, cx, gy, cz, r, a * 0.02F, main, acc, 0.35F * in);
                // ambient strikes (targeted ones come as FX_STRIKE events)
                int strike = (int) (a / 7.0F);
                float t = (a % 7.0F) / 7.0F;
                if (points != null) {
                    points.point(strike * 7 + 3, TMP);
                    skyBolt(s, TMP[0], cy, TMP[2], 14.0F, t, main, core, in, seed + strike * 31, 0.14F);
                    points.point(strike * 7 + 5, TMP);
                    skyBolt(s, TMP[0], cy, TMP[2], 14.0F, clamp01(t * 1.4F), acc, core, in * 0.8F, seed + strike * 37, 0.1F);
                }
                for (int k = 0; k < 3; k++) {
                    int ls = seed + (int) (a / 3.0F) * 7 + k;
                    double ax = cx + srand(ls, 1, 1) * r, az = cz + srand(ls, 1, 2) * r;
                    bolt(s, ax, top - 0.5D, az, ax + srand(ls, 2, 1) * 4.0D, top - 1.0D, az + srand(ls, 2, 2) * 4.0D, ls, 0.05F,
                            main, 0.6F * in);
                }
                return true;
            }
            case SUN_FALL -> {
                float t = clamp01(a / Math.max(1.0F, life));
                double sy = cy + 2.0D + 13.0D * (1.0F - t * t);
                float sr = 2.0F + r * 0.35F;
                sun(s, cx, sy, cz, sr * (0.5F + 0.5F * clamp01(a / 10.0F)), a, core, main, acc, in, seed);
                // heat column and scorched circle
                underBeam(s, cx, cy, cz, cx, sy, cz, sr * 1.2F, main, 0.25F * in);
                flat(s, VfxSprite.SUN, cx, gy, cz, r * (0.6F + 0.5F * t), a * 0.01F, acc, (0.4F + 0.5F * t) * in, ADD);
                flameRing(s, cx, gy, cz, r, 0.8F + 1.6F * t, a, main, acc, core, in * (0.4F + 0.6F * t), seed);
                for (int k = 0; k < 8; k++) {
                    float ang = k * TAU / 8.0F + a * 0.01F;
                    streak(s, cx + cos(ang) * sr * 0.8F, sy, cz + sin(ang) * sr * 0.8F, cx + cos(ang) * r * 0.9F, gy,
                            cz + sin(ang) * r * 0.9F, 0.35F, 0.05F, acc, 0.35F * in);
                }
                return true;
            }
            case VOLCANO -> {
                float rise = easeOutCubic(clamp01(a / 14.0F));
                volcano(s, cx, cy, cz, (2.5F + r * 0.35F) * rise, r * 0.45F, a, 0x3A2418, core, main, 0x2A1A14, in, seed);
                double ty = cy + (2.5F + r * 0.35F) * rise;
                fountain(s, cx, ty, cz, 6.0F + r * 0.45F, r * 0.35F, a, core, main, 0x2A1208, in * rise, seed);
                flat(s, VfxSprite.CRACK, cx, gy, cz, r * 1.1F, seed, main, 0.8F * in, ADD);
                lavaBombs(s, st, cx, cy, cz, ty, a, in, seed, points);
                return true;
            }
            case QUAKE -> {
                boolean sound = st.id.equals("sound");
                for (int p = 0; p < 3; p++) {
                    float start = p * 12.0F;
                    float t = clamp01((a - start) / 12.0F);
                    if (a < start || t >= 1.0F) {
                        continue;
                    }
                    float pr = r * (0.5F + 0.25F * p) * (0.2F + 0.8F * easeOutCubic(t));
                    float f = 1.0F - t;
                    if (sound) {
                        ringH(s, cx, gy + 0.6D, cz, pr, main, f * in);
                        ringH(s, cx, gy + 1.6D, cz, pr * 0.9F, acc, f * in * 0.8F);
                        equalizer(s, cx, cy, cz, pr, 2.5F + p, a, main, acc, f * in, seed + p);
                    } else {
                        spikeRing(s, cx, cy, cz, pr, 3.5F + p * 1.5F, bump(t, 0.5F), 16 + p * 4,
                                VfxColor.lerpRgb(st.shadow, st.accent, 0.5F), st.accent, in, seed + p * 7, false);
                        ringH(s, cx, gy, cz, pr, main, f * in);
                        flat(s, VfxSprite.CRACK, cx, gy, cz, pr * 1.1F, seed + p, st.shadow, f * in, ALPHA);
                        flat(s, VfxSprite.CRACK, cx, gy + 0.01D, cz, pr * 1.1F, seed + p, 0xFF9A40, 0.5F * f * in, ADD);
                        spikeRing(s, cx, cy, cz, pr * 0.6F, 1.8F + p * 0.8F, bump(clamp01(t * 1.3F), 0.3F), 8 + p * 2,
                                VfxColor.lerpRgb(st.shadow, st.accent, 0.4F), st.accent, in, seed + p * 13, false);
                    }
                }
                if (sound) {
                    soundRings(s, cx, cy + 1.2D, cz, 0.0F, 1.0F, 0.0F, 6.0F, r * 0.5F, a, main, acc, 0.6F * in, seed);
                } else {
                    for (int k = 0; k < 6; k++) {
                        float ang = k * TAU / 6.0F + seed;
                        cube(s, cx + cos(ang) * r * 0.4D, cy + 0.5D + Math.abs(sin(a * 0.2F + k)) * 2.0D, cz + sin(ang) * r * 0.4D,
                                0.6F, a * 0.1F + k, k, VfxColor.lerpRgb(st.shadow, st.accent, 0.5F), in);
                    }
                }
                return true;
            }
            case SUPERNOVA -> {
                float t = clamp01(a / Math.max(1.0F, life));
                double y = cy + 4.0D;
                float sr = (2.5F + r * 0.2F) * (1.0F - 0.75F * t);
                orb(s, cx, y, cz, sr, core, main, acc, in);
                sprite(s, VfxSprite.SUN, cx, y, cz, sr * 2.2F, a * 0.03F, main, in);
                for (int k = 0; k < 3; k++) {
                    float tilt = 0.5F + k * 0.8F;
                    float ang = a * 0.15F * (1.0F + t * 3.0F) + k * 2.0F;
                    ringN(s, cx, y, cz, sin(tilt) * cos(ang), cos(tilt), sin(tilt) * sin(ang), sr * 2.0F + r * 0.3F * (1.0F - t),
                            a * 0.2F, k == 1 ? acc : main, in);
                }
                inwardStreaks(s, cx, y, cz, r * 1.4F, a * 2.0F, acc, in, seed);
                int ls = seed + (int) (a / 2.0F) * 7;
                for (int k = 0; k < 4; k++) {
                    sphere(ls, k);
                    bolt(s, cx, y, cz, cx + sphereX * r, y + sphereY * r * 0.5D, cz + sphereZ * r, ls + k, 0.06F, main, in);
                }
                gravityCircle(s, cx, cy, cz, r, a, main, acc, st.shadow, 0.5F * in, false);
                return true;
            }
            case ORBITAL_STRIKE -> {
                float lock = 24.0F;
                if (a < lock) {
                    float t = a / lock;
                    reticle(s, cx, gy, cz, r * (1.6F - 0.6F * t), a * 2.0F, main, acc, in);
                    hotBeam(s, cx, cy, cz, cx, cy + 40.0D, cz, 0.05F + 0.05F * t, 0xFFFFFF, main, 0.6F * in);
                    if (((int) a / 3) % 2 == 0) {
                        glow(s, cx, gy + 0.2D, cz, 0.8F, 0xFF3030, in);
                    }
                } else {
                    float t = clamp01((a - lock) / Math.max(1.0F, life - lock));
                    float w = (1.2F + r * 0.18F) * (1.0F - 0.5F * t) * (a - lock < 3.0F ? 1.6F : 1.0F);
                    lightPillar(s, cx, cy, cz, 60.0F, w, a, 0xFFFFFF, main, in);
                    reticle(s, cx, gy, cz, r, a * 4.0F, main, acc, 0.6F * in);
                    hexDome(s, cx, cy, cz, r * 0.6F, a, main, acc, 0.4F * in);
                    for (int k = 0; k < 8; k++) {
                        float ph = (a / 10.0F + rand(seed, k, 1)) % 1.0F;
                        float ang = rand(seed, k, 2) * TAU;
                        sprite(s, VfxSprite.HEX, cx + cos(ang) * r * 0.5F * ph, cy + 0.5D + ph * 4.0D, cz + sin(ang) * r * 0.5F * ph,
                                0.4F, ang, acc, in * (1.0F - ph));
                    }
                }
                return true;
            }
            // ---------------------------------------------------------- signature ultimates (older shapes)
            case TIME_STOP -> {
                float t = clamp01(a / Math.max(1.0F, life));
                clockDial(s, cx, gy, cz, r, a, 0.15F, main, acc, 0.4F * in);
                hourglass(s, cx, cy + 3.0D, cz, 5.0F + r * 0.25F, a, t, acc, VfxColor.lerpRgb(main, 0xFFFFFF, 0.5F), main, in);
                for (int k = 0; k < 4; k++) {
                    float ang = k * TAU / 4.0F + 0.4F;
                    gear(s, cx + cos(ang) * r * 0.9D, cy + 2.5D + k % 2, cz + sin(ang) * r * 0.9D, cos(ang), 0.0F, sin(ang),
                            1.2F + k % 2 * 0.5F, a * 0.01F * (k % 2 == 0 ? 1 : -1), acc, 0.7F * in);
                }
                for (int k = 0; k < 14; k++) {
                    float ang = rand(seed, k, 1) * TAU;
                    float d = r * rand(seed, k, 2);
                    sprite(s, VfxSprite.STAR, cx + cos(ang) * d, cy + 0.5D + rand(seed, k, 3) * 4.0D, cz + sin(ang) * d, 0.14F,
                            0.0F, core, (0.4F + 0.4F * sin(a * 0.1F + k)) * in);
                }
                return true;
            }
            case GRAVITY_CRUSH -> {
                GravityForms.crush(s, cx, cy, cz, a, r, in, seed);
                return true;
            }
            case BLACK_HOLE -> {
                return false; // generic black hole already is the void signature
            }
            case HOLY_RAIN -> {
                boolean angel = st.id.equals("angel");
                rune(s, cx, gy, cz, r, a * 0.02F, main, acc, 0.5F * in);
                if (angel) {
                    wings(s, cx, cy + 9.0D, cz, 0.0F, 1.0F, 5.0F + r * 0.3F, 1.0F, a, main, acc, 0.85F * in);
                    ringH(s, cx, cy + 13.0D, cz, 2.0F + r * 0.1F, acc, in);
                } else {
                    sun(s, cx, cy + 14.0D, cz, 2.0F + r * 0.15F, a, core, main, acc, 0.8F * in, seed);
                }
                holyStrikes(s, st, cx, cy, cz, a, in, seed, points, angel);
                return true;
            }
            case METEOR_SHOWER, METEOR_STORM -> {
                galaxy(s, cx, cy + 16.0D, cz, r * 1.1F, a, core, main, acc, 0.8F * in, seed);
                flat(s, VfxSprite.RUNE, cx, gy, cz, r, a * 0.02F, main, 0.5F * in, ADD);
                return false; // generic meteors fall from it
            }
            case VORTEX -> {
                if (st.id.equals("darkness")) {
                    // eclipse: black sun with a burning corona over a dark whirl
                    double ey = cy + 10.0D;
                    float er = 2.5F + r * 0.2F;
                    sprite(s, VfxSprite.SUN, cx, ey, cz, er * 2.0F, a * 0.01F, main, in);
                    shade(s, VfxSprite.GLOW, cx, ey, cz, er * 1.15F, 0.0F, 0x000000, in);
                    shade(s, VfxSprite.GLOW, cx, ey, cz, er * 0.9F, 0.0F, 0x000000, in);
                    flat(s, VfxSprite.SPIRAL, cx, gy, cz, r * 1.2F, -a * 0.04F, main, 0.8F * in, ADD);
                    shade(s, VfxSprite.GLOW, cx, gy + 0.2D, cz, r, 0.0F, st.shadow, 0.6F * in);
                    for (int k = 0; k < 6; k++) {
                        float ang = k * TAU / 6.0F + a * 0.03F;
                        tentacle(s, cx + cos(ang) * r * 0.8D, cy, cz + sin(ang) * r * 0.8D, 3.0F + r * 0.2F, 0.6F, a, seed + k * 11,
                                st.shadow, main, in, true, -1);
                    }
                    return true;
                }
                return false;
            }
            case TEMPEST -> {
                return tempest(s, st, cx, cy, cz, a, life, r, in, seed, points);
            }
            // ---------------------------------------------------------- regular zones
            case TRAP -> {
                return trap(s, st, cx, cy, cz, a, r, in, seed);
            }
            case HEAL_FIELD -> {
                return healField(s, st, cx, cy, cz, a, r, in, seed);
            }
            default -> {
                return false;
            }
        }
    }

    private static void lavaBombs(VfxSink s, ElementStyle st, double cx, double cy, double cz, double ty, float a, float in,
                                  int seed, VfxPainter.PointSource points) {
        if (points == null) {
            return;
        }
        int now = (int) a;
        for (int k = 0; k < 2; k++) {
            int impactTick = 10 + 6 * Math.max(0, (now - 10 + 6) / 6 + k);
            float until = impactTick - a;
            if (until < -8.0F || until > 6.0F) {
                continue;
            }
            points.point(impactTick, TMP);
            double ix = TMP[0], iy = TMP[1], iz = TMP[2];
            if (until > 0.0F) {
                float f = until / 6.0F; // 1 at the crater, 0 at impact
                double bx = ix + (cx - ix) * f;
                double bz = iz + (cz - iz) * f;
                double by = iy + (ty - iy) * f + 6.0D * 4.0D * f * (1.0F - f);
                cube(s, bx, by, bz, 0.7F, a * 0.3F, a * 0.2F, 0x2A1208, in);
                glow(s, bx, by, bz, 1.0F, st.main, 0.8F * in);
                sprite(s, VfxSprite.FLAME, bx, by + 0.3D, bz, 0.7F, 0.0F, st.accent, in);
                ringH(s, ix, iy + 0.06D, iz, 1.6F, st.main, 0.5F * in * (1.0F - f));
            } else {
                float t = clamp01(-until / 8.0F);
                splashCrown(s, ix, iy + 0.06D, iz, 2.0F, t, st.main, st.accent, in, seed + impactTick, VfxSprite.FLAME);
                glow(s, ix, iy + 0.3D, iz, 1.6F * (1.0F - t), st.core, in);
            }
        }
    }

    private static void holyStrikes(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float in, int seed,
                                    VfxPainter.PointSource points, boolean angel) {
        if (points == null) {
            return;
        }
        int now = (int) a;
        for (int k = 0; k < 2; k++) {
            int impactTick = 10 + 6 * Math.max(0, (now - 10 + 6) / 6 + k);
            float until = impactTick - a;
            if (until < -8.0F || until > 6.0F) {
                continue;
            }
            points.point(impactTick, TMP);
            double ix = TMP[0], iy = TMP[1], iz = TMP[2];
            if (until > 0.0F) {
                float f = until / 6.0F;
                if (angel) {
                    // a giant light arrow diving down
                    double ay = iy + 14.0D * f;
                    needle(s, ix, ay + 3.0D, iz, 0.0F, -1.0F, 0.0F, 3.0F, 0.3F, a * 0.1F, 0xFFF4C0, 0xFFFFFF, in);
                    hotBeam(s, ix, ay + 3.0D, iz, ix, ay + 8.0D, iz, 0.15F, st.core, st.accent, in);
                    facing(s, VfxSprite.FEATHER, ix, ay + 7.5D, iz, 1.0F, 0.0F, 0.0F, 0.8F, 0.0F, st.main, in, ADD);
                } else {
                    hotBeam(s, ix, iy, iz, ix, iy + 18.0D, iz, 0.25F * (1.0F - f) + 0.05F, st.core, st.main, 0.8F * in);
                }
                reticleSoft(s, ix, iy + 0.06D, iz, 1.8F, a, st.main, in * (1.0F - f));
            } else {
                float t = clamp01(-until / 8.0F);
                lightPillar(s, ix, iy, iz, 16.0F, 0.6F * (1.0F - t) + 0.05F, a, st.core, st.main, in * (1.0F - t));
                sprite(s, VfxSprite.FLARE, ix, iy + 0.5D, iz, 3.0F * bump(t, 0.1F), 0.785F, st.accent, in);
            }
        }
    }

    private static void reticleSoft(VfxSink s, double x, double y, double z, float r, float a, int rgb, float alpha) {
        ringH(s, x, y, z, r, rgb, alpha * 0.8F);
        flat(s, VfxSprite.RUNE, x, y + 0.01D, z, r * 0.8F, a * 0.05F, rgb, alpha * 0.6F, ADD);
    }

    /** TEMPEST variants: every element brings its own storm. */
    private static boolean tempest(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float life, float r,
                                   float in, int seed, VfxPainter.PointSource points) {
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double gy = cy + 0.05D;
        switch (st.id) {
            case "grass", "nature" -> {
                boolean nature = st.id.equals("nature");
                if (nature) {
                    float grow = easeOutCubic(clamp01(a / 20.0F));
                    tree(s, cx, cy, cz, (6.0F + r * 0.5F) * grow, a, 0x5A3A1E, main, acc, in, seed, VfxSprite.LEAF);
                }
                tornado(s, cx, cy, cz, 5.0F + r * 0.3F, r * 0.6F, r * 1.1F, a, 0.8F, main, acc, 0x2E6B1E, 0.55F * in, seed,
                        VfxSprite.LEAF);
                for (int k = 0; k < 8; k++) {
                    float ang = k * TAU / 8.0F + seed;
                    float d = r * (0.4F + 0.5F * rand(seed, k, 1));
                    float ph = ((a + rand(seed, k, 2) * 30.0F) % 30.0F) / 30.0F;
                    tentacle(s, cx + cos(ang) * d, cy, cz + sin(ang) * d, (2.5F + r * 0.25F) * bump(ph, 0.3F), 0.45F, a,
                            seed + k * 19, 0x2E6B1E, main, in, false, VfxSprite.LEAF);
                }
                bloom(s, cx, cy, cz, r * 0.5F, 1.0F, a, acc, core, 0.6F * in);
                return true;
            }
            case "ice" -> {
                snowflake(s, cx, gy, cz, r * 1.1F, a * 0.01F, main, acc, in);
                spikeRing(s, cx, cy, cz, r * 0.85F, 3.0F + r * 0.2F, easeOutCubic(clamp01(a / 12.0F)), 14, main, 0xFFFFFF, 0.85F * in,
                        seed, true);
                cloudDisc(s, cx, cy + 10.0D, cz, r, a, 0xC8D8E8, main, 0.6F * in, seed);
                blizzard(s, cx, cy, cz, r, a, 0xFFFFFF, in, seed, VfxSprite.SNOWFLAKE, 10.0F, 0.3F);
                return true;
            }
            case "acid" -> {
                cloudDisc(s, cx, cy + 10.0D, cz, r * 1.1F, a, 0x3A5A10, main, 0.85F * in, seed);
                blizzard(s, cx, cy, cz, r, a, main, in, seed, VfxSprite.DROP, 10.0F, 0.0F);
                flat(s, VfxSprite.GLOW, cx, gy, cz, r, 0.0F, acc, 0.55F * in, ALPHA);
                bubbles(s, cx, cy, cz, r, a, main, in, seed);
                for (int k = 0; k < 4; k++) {
                    float ph = (a / 25.0F + k / 4.0F) % 1.0F;
                    shade(s, VfxSprite.SMOKE, cx + srand(seed, k, 1) * r * 0.7F, cy + 0.5D + ph * 2.0D,
                            cz + srand(seed, k, 2) * r * 0.7F, 1.5F + ph * 2.0F, ph + k, st.shadow, 0.4F * in * (1.0F - ph));
                }
                return true;
            }
            case "spirit" -> {
                lightPillar(s, cx, cy, cz, 14.0F, 0.8F, a, core, main, 0.7F * in);
                for (int k = 0; k < 16; k++) {
                    float ph = (a / 40.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = a * 0.06F * (1.0F + rand(seed, k, 2)) + rand(seed, k, 3) * TAU;
                    float d = r * (0.3F + 0.7F * (1.0F - ph));
                    double wx = cx + cos(ang) * d;
                    double wz = cz + sin(ang) * d;
                    double wy = cy + 0.5D + ph * 9.0D;
                    sprite(s, VfxSprite.FLAME, wx, wy, wz, 0.7F, 0.0F, k % 2 == 0 ? main : acc, in * bump(ph, 0.15F));
                    glow(s, wx, wy, wz, 0.5F, core, 0.6F * in * bump(ph, 0.15F));
                    if (k % 4 == 0) {
                        sprite(s, VfxSprite.SKULL, wx, wy + 0.6D, wz, 0.45F, 0.0F, acc, 0.5F * in * bump(ph, 0.2F));
                    }
                }
                rune(s, cx, gy, cz, r, a * 0.02F, main, acc, 0.6F * in);
                return true;
            }
            case "nightmare" -> {
                double ey = cy + 9.0D;
                float open = clamp01(a / 15.0F) * clamp01((life - a) / 10.0F);
                shade(s, VfxSprite.SMOKE, cx, ey, cz, 6.0F + r * 0.3F, a * 0.01F, st.shadow, 0.7F * in);
                eye(s, cx, ey, cz, 3.0F + r * 0.25F, open, a, main, st.shadow, in);
                facing(s, VfxSprite.CRESCENT, cx + 5.0D, ey + 3.0D, cz, 0.0F, 0.0F, 1.0F, 2.0F, 0.3F, acc, 0.8F * in, ADD);
                shade(s, VfxSprite.GLOW, cx, gy, cz, r, 0.0F, st.shadow, 0.7F * in);
                for (int k = 0; k < 7; k++) {
                    float ang = k * TAU / 7.0F + a * 0.02F;
                    tentacle(s, cx + cos(ang) * r * 0.8D, cy, cz + sin(ang) * r * 0.8D, 3.5F + r * 0.2F, 0.55F, a, seed + k * 23,
                            st.shadow, main, in, true, k % 2 == 0 ? VfxSprite.EYE : -1);
                }
                return true;
            }
            case "spectrum" -> {
                double py = cy + 12.0D;
                prism(s, cx, py - 2.0D, cz, 4.0F, 1.2F, a * 0.02F, 0.0F, 0.0F, 0xE8F4FF, 0xFFFFFF, in);
                int strike = (int) (a / 6.0F);
                for (int k = 0; k < 7; k++) {
                    float ang = k * TAU / 7.0F + strike * 0.7F + a * 0.01F;
                    float d = r * (0.3F + 0.6F * rand(seed + strike, k, 1));
                    int col = VfxColor.hue(k / 7.0F);
                    double tx = cx + cos(ang) * d, tz = cz + sin(ang) * d;
                    underBeam(s, cx, py, cz, tx, cy, tz, 0.5F, col, 0.4F * in);
                    beam(s, cx, py, cz, tx, cy, tz, 0.4F, col, 0.8F * in);
                    glow(s, tx, cy + 0.3D, tz, 1.0F, col, in);
                }
                rainbow(s, cx, cy, cz, 1.0F, 0.4F, r, a, 0.7F * in);
                return true;
            }
            case "chaos" -> {
                int phase = (int) (a / 10.0F);
                for (int k = 0; k < 5; k++) {
                    int ks = seed + phase * 13 + k;
                    double rx = cx + srand(ks, 1, 1) * r, rz = cz + srand(ks, 1, 2) * r;
                    float t = (a % 10.0F) / 10.0F;
                    int col = VfxColor.hue(rand(ks, 2, 1));
                    switch ((int) (rand(ks, 3, 1) * 4.0F)) {
                        case 0 -> skyBolt(s, rx, cy, rz, 10.0F, t, col, 0xFFFFFF, in, ks, 0.08F);
                        case 1 -> ringedOrb(s, rx, cy + 2.0D, rz, 0.8F, a, 0xFFFFFF, col, VfxColor.hue(rand(ks, 2, 2)), 0x000000,
                                in * (1.0F - t), true);
                        case 2 -> spikeRing(s, rx, cy, rz, 1.0F, 2.5F, bump(t, 0.3F), 5, col, 0xFFFFFF, in, ks, true);
                        default -> flamePillar(s, rx, cy, rz, 4.0F, 0.8F, a, 0xFFFFFF, col, VfxColor.hue(rand(ks, 2, 3)), 0x202020,
                                in * (1.0F - t), ks);
                    }
                }
                flat(s, VfxSprite.SPIRAL, cx, gy, cz, r * 1.1F, a * 0.05F, main, 0.6F * in, ADD);
                flat(s, VfxSprite.CRACK, cx, gy + 0.01D, cz, r, a * 0.01F, acc, 0.6F * in, ADD);
                return true;
            }
            case "aurora" -> {
                for (int k = 0; k < 3; k++) {
                    float ang = k * TAU / 3.0F + 0.3F;
                    aurora(s, cx + cos(ang) * r * 0.5D, cy + 3.0D, cz + sin(ang) * r * 0.5D, -sin(ang), cos(ang), r * 1.8F,
                            9.0F + r * 0.3F, a + k * 20.0F, main, acc, in);
                }
                blizzard(s, cx, cy, cz, r, a, 0xFFFFFF, 0.8F * in, seed, VfxSprite.STAR, 10.0F, 0.2F);
                rune(s, cx, gy, cz, r, a * 0.01F, main, acc, 0.5F * in);
                return true;
            }
            case "sound" -> {
                equalizer(s, cx, cy, cz, r, 4.0F, a, main, acc, in, seed);
                soundRings(s, cx, cy + 1.0D, cz, 0.0F, 1.0F, 0.0F, 8.0F, r * 0.6F, a, main, acc, in, seed);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** Things falling inside a zone (snow, acid rain, stars). */
    private static void blizzard(VfxSink s, double cx, double cy, double cz, float r, float a, int rgb, float in, int seed,
                                 int sprite, float h, float drift) {
        for (int k = 0; k < 26; k++) {
            float ph = (a / 18.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float d = r * (float) Math.sqrt(rand(seed, k, 3));
            double x = cx + cos(ang) * d + sin(a * 0.05F + k) * drift * 3.0F;
            double z = cz + sin(ang) * d;
            double y = cy + h * (1.0F - ph);
            if (sprite == VfxSprite.DROP) {
                streak(s, x, y, z, x, y + 1.2D, z, 0.08F, 0.0F, rgb, in * 0.8F);
            }
            sprite(s, sprite, x, y, z, sprite == VfxSprite.DROP ? 0.12F : 0.2F, a * 0.05F + k, rgb, in * bump(ph, 0.1F));
        }
    }

    private static boolean trap(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float r, float in, int seed) {
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double gy = cy + 0.05D;
        float pulse = 0.65F + 0.25F * sin(a * 0.3F);
        switch (st.id) {
            case "grass", "nature" -> {
                flat(s, VfxSprite.PETAL, cx, gy, cz, r * 0.9F, a * 0.01F, main, 0.6F * pulse * in, ADD);
                ringH(s, cx, gy, cz, r * 0.95F, acc, 0.6F * in);
                for (int k = 0; k < 7; k++) {
                    float ang = k * TAU / 7.0F + a * 0.01F;
                    tentacle(s, cx + cos(ang) * r * 0.85D, cy, cz + sin(ang) * r * 0.85D, 1.2F + 0.4F * sin(a * 0.2F + k), 0.3F, a,
                            seed + k * 7, 0x2E6B1E, main, in, false, st.id.equals("nature") ? VfxSprite.LEAF : VfxSprite.SHARD);
                }
                return true;
            }
            case "storm" -> {
                rune(s, cx, gy, cz, r * 0.8F, a * 0.03F, main, acc, pulse * in);
                cloudDisc(s, cx, cy + 6.0D, cz, r * 0.6F, a, 0x1C2236, main, 0.6F * in, seed);
                int ls = seed + (int) (a / 2.0F) * 11;
                for (int k = 0; k < 3; k++) {
                    float a0 = rand(ls, k, 1) * TAU, a1 = rand(ls, k, 2) * TAU;
                    bolt(s, cx + cos(a0) * r * 0.8D, gy + 0.3D, cz + sin(a0) * r * 0.8D, cx + cos(a1) * r * 0.8D, gy + 0.3D,
                            cz + sin(a1) * r * 0.8D, ls + k, 0.04F, main, 0.8F * in);
                }
                return true;
            }
            case "gravity" -> {
                GravityForms.circle(s, cx, cy + 0.05D, cz, r, a, in, false);
                return true;
            }
            case "darkness" -> {
                shade(s, VfxSprite.GLOW, cx, gy + 0.1D, cz, r, 0.0F, st.shadow, 0.75F * in);
                for (int k = 0; k < 6; k++) {
                    float ang = k * TAU / 6.0F + a * 0.02F;
                    tentacle(s, cx + cos(ang) * r * 0.7D, cy, cz + sin(ang) * r * 0.7D, 1.5F + 0.5F * sin(a * 0.15F + k), 0.4F, a,
                            seed + k * 13, st.shadow, main, in, true, -1);
                }
                return true;
            }
            case "time" -> {
                clockDial(s, cx, gy, cz, r, a, 1.0F, main, acc, in);
                hourglass(s, cx, cy, cz, 1.8F, a, (a * 0.01F) % 1.0F, acc, main, main, 0.8F * in);
                return true;
            }
            case "reaper" -> {
                flat(s, VfxSprite.SKULL, cx, gy, cz, r * 0.8F, 0.0F, main, 0.8F * pulse * in, ADD);
                flat(s, VfxSprite.RUNE, cx, gy + 0.01D, cz, r, a * 0.02F, st.shadow, 0.7F * in, ALPHA);
                ringH(s, cx, gy, cz, r, main, 0.7F * in);
                return true;
            }
            case "explosion" -> {
                cube(s, cx, cy + 0.15D, cz, 0.6F, 0.0F, 0.0F, 0x3A4030, in);
                boolean blink = ((int) a / 6) % 2 == 0;
                glow(s, cx, cy + 0.5D, cz, 0.5F, blink ? 0xFF2020 : 0x401010, in);
                reticle(s, cx, gy, cz, r * 0.9F, a, main, acc, 0.6F * in);
                return true;
            }
            case "acid", "slime" -> {
                flat(s, VfxSprite.GLOW, cx, gy, cz, r, 0.0F, acc, 0.85F * in, ALPHA);
                flat(s, VfxSprite.GLOW, cx, gy + 0.01D, cz, r * 0.8F, 0.0F, main, 0.7F * pulse * in, ADD);
                ringH(s, cx, gy + 0.02D, cz, r, main, 0.8F * in);
                splashCrown(s, cx, gy, cz, r * 0.5F, (a % 20.0F) / 20.0F, main, acc, 0.6F * in, seed + (int) (a / 20.0F), VfxSprite.BUBBLE);
                bubbles(s, cx, cy, cz, r * 0.9F, a, main, in, seed);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static boolean healField(VfxSink s, ElementStyle st, double cx, double cy, double cz, float a, float r, float in,
                                     int seed) {
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double gy = cy + 0.05D;
        switch (st.id) {
            case "grass" -> {
                bloom(s, cx, cy, cz, r * 0.8F, clamp01(a / 15.0F), a, acc, core, in);
                ringH(s, cx, gy, cz, r, main, 0.6F * in);
                petalsRising(s, cx, cy, cz, r, a, acc, main, in, seed);
                return true;
            }
            case "nature" -> {
                tree(s, cx, cy, cz, 4.0F + r * 0.4F, a, 0x5A3A1E, main, acc, in, seed, VfxSprite.LEAF);
                ringH(s, cx, gy, cz, r, main, 0.6F * in);
                petalsRising(s, cx, cy, cz, r, a, acc, main, in, seed);
                return true;
            }
            case "spirit" -> {
                rune(s, cx, gy, cz, r, a * 0.02F, main, acc, 0.6F * in);
                for (int k = 0; k < 8; k++) {
                    float ph = (a / 40.0F + rand(seed, k, 1)) % 1.0F;
                    float ang = rand(seed, k, 2) * TAU;
                    float d = r * (float) Math.sqrt(rand(seed, k, 3));
                    double lx = cx + cos(ang) * d, lz = cz + sin(ang) * d, ly = cy + 0.4D + ph * 4.0D;
                    // spirit lanterns
                    glow(s, lx, ly, lz, 0.5F, main, in * bump(ph, 0.2F));
                    sprite(s, VfxSprite.FLAME, lx, ly + 0.15D, lz, 0.35F, 0.0F, acc, in * bump(ph, 0.2F));
                    sprite(s, VfxSprite.HEX, lx, ly, lz, 0.4F, 0.0F, main, 0.5F * in * bump(ph, 0.2F));
                }
                return true;
            }
            case "time" -> {
                clockDial(s, cx, gy, cz, r, a, -1.5F, main, acc, in);
                flat(s, VfxSprite.SPIRAL, cx, gy + 0.02D, cz, r * 0.8F, -a * 0.06F, acc, 0.6F * in, ADD);
                return true;
            }
            case "phoenix" -> {
                flameRing(s, cx, gy, cz, r, 1.2F, a, main, acc, core, 0.8F * in, seed);
                float ph = (a % 40.0F) / 40.0F;
                bird(s, cx, cy + 1.0D + ph * 5.0D, cz, 0.0F, 0.85F, 0.5F, 3.5F, a, core, main, acc, in * bump(ph, 0.2F), seed,
                        VfxSprite.FEATHER);
                return true;
            }
            case "aurora" -> {
                aurora(s, cx, cy, cz - r * 0.3D, 1.0F, 0.0F, r * 2.0F, 6.0F, a, main, acc, in);
                aurora(s, cx, cy, cz + r * 0.3D, 1.0F, 0.0F, r * 1.6F, 5.0F, a + 30.0F, acc, main, 0.7F * in);
                rune(s, cx, gy, cz, r, a * 0.02F, main, acc, 0.5F * in);
                return true;
            }
            case "angel" -> {
                rune(s, cx, gy, cz, r, a * 0.02F, main, acc, 0.6F * in);
                ringH(s, cx, cy + 4.0D, cz, r * 0.5F, acc, in);
                lightPillar(s, cx, cy, cz, 10.0F, 0.6F, a, core, main, 0.6F * in);
                for (int k = 0; k < 10; k++) {
                    float ph = (a / 35.0F + rand(seed, k, 1)) % 1.0F;
                    sprite(s, VfxSprite.FEATHER, cx + srand(seed, k, 2) * r, cy + 4.0D - ph * 4.0D + sin(a * 0.1F + k) * 0.2D,
                            cz + srand(seed, k, 3) * r, 0.3F, a * 0.05F + k, acc, in * bump(ph, 0.2F));
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static void petalsRising(VfxSink s, double cx, double cy, double cz, float r, float a, int c1, int c2, float in,
                                     int seed) {
        for (int k = 0; k < 12; k++) {
            float ph = (a / 30.0F + rand(seed, k, 1)) % 1.0F;
            float ang = rand(seed, k, 2) * TAU;
            float d = r * (float) Math.sqrt(rand(seed, k, 3));
            sprite(s, k % 2 == 0 ? VfxSprite.PETAL : VfxSprite.LEAF, cx + cos(ang) * d + sin(a * 0.1F + k) * 0.3D,
                    cy + 0.2D + ph * 3.0D, cz + sin(ang) * d, 0.2F, ph * 4.0F + k, k % 2 == 0 ? c1 : c2, in * bump(ph, 0.3F));
        }
    }

    // ================================================================== 6. ultimate release

    /** Accent when an ultimate (or a zone ultimate) is released at (px, py, pz). */
    public static void release(VfxSink s, ElementStyle st, VfxSpec sp, double px, double py, double pz, float dirX, float dirZ,
                               float a, float t, float r, int seed) {
        float f = 1.0F - t;
        float e = easeOutCubic(t);
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double gy = py + 0.06D;
        if (sp.shape == SpellShape.NOVA) {
            switch (st.id) {
                case "fire" -> {
                    flamePillar(s, px, py, pz, 14.0F * (0.4F + 0.6F * e), 1.2F + r * 0.15F, a, core, main, acc, st.shadow, f, seed);
                    flameRing(s, px, gy, pz, r * (0.3F + 1.0F * e), 2.5F * f + 0.5F, a, main, acc, core, f, seed);
                }
                case "explosion" -> mushroom(s, px, py, pz, 10.0F + r * 0.6F, r * 0.55F, t, a, core, main, 0x4A3A30, 1.0F, seed);
                case "crystal" -> {
                    spikeRing(s, px, py, pz, r * 0.4F, 3.5F + r * 0.25F, easeOutCubic(clamp01(t * 3.0F)), 10, st.accent, st.main, f,
                            seed, true);
                    spikeRing(s, px, py, pz, r * 0.85F, 2.5F + r * 0.2F, easeOutCubic(clamp01(t * 2.5F - 0.2F)), 16, st.main,
                            st.accent, f, seed + 3, true);
                    prism(s, px, py, pz, 6.0F + r * 0.3F, 1.0F, a * 0.02F, 0.0F, 0.0F, st.accent, 0xFFFFFF, f);
                }
                default -> {
                }
            }
            return;
        }
        switch (sp.shape) {
            case TORNADO -> tornado(s, px, py, pz, 6.0F * f + 2.0F, 0.5F, r * e, a, 2.0F, main, acc, 0xE0F8FF, f, seed,
                    VfxSprite.CRESCENT);
            case TIDAL_WAVE -> splashCrown(s, px, gy, pz, r * 0.8F, t, main, acc, 1.0F, seed, VfxSprite.DROP);
            case THUNDERSTORM -> {
                for (int k = 0; k < 4; k++) {
                    float ang = k * TAU / 4.0F + seed;
                    skyBolt(s, px + cos(ang) * r * 0.5D, py, pz + sin(ang) * r * 0.5D, 16.0F, clamp01(t * 1.5F - k * 0.1F), main,
                            core, 1.0F, seed + k, 0.12F);
                }
            }
            case SUN_FALL -> {
                {
                    // final crash (sent on expire): giant flare + fire ring + mushroom of flames
                    sprite(s, VfxSprite.SUN, px, py + 2.0D, pz, r * 1.6F * bump(t, 0.1F), a * 0.01F, main, 1.0F);
                    flameRing(s, px, gy, pz, r * (0.3F + 1.2F * e), 3.0F * f + 0.5F, a, main, acc, core, f, seed);
                    mushroom(s, px, py, pz, 8.0F + r * 0.4F, r * 0.5F, t, a, core, main, 0x5A3A20, 0.8F, seed);
                }
            }
            case VOLCANO -> flat(s, VfxSprite.CRACK, px, gy, pz, r * (0.4F + 0.8F * e), seed, main, f, ADD);
            case QUAKE -> flat(s, VfxSprite.CRACK, px, gy, pz, r * (0.4F + 0.9F * e), seed, st.id.equals("sound") ? main : st.shadow,
                    f, st.id.equals("sound"));
            case SUPERNOVA -> {
                {
                    sprite(s, VfxSprite.SUN, px, py + 4.0D, pz, r * 1.8F * bump(t, 0.08F) + 1.0F, a * 0.02F, main, f);
                    for (int k = 0; k < 3; k++) {
                        float tk = clamp01((t - k * 0.06F) / 0.7F);
                        float tilt = 0.4F + k * 0.6F;
                        ringN(s, px, py + 4.0D, pz, sin(tilt), cos(tilt), 0.2F * k, r * (0.3F + 1.6F * easeOutCubic(tk)), 0.0F,
                                k == 1 ? acc : main, 1.0F - tk);
                    }
                }
            }
            case ORBITAL_STRIKE -> reticle(s, px, gy, pz, r * (2.0F - e), a * 3.0F, main, acc, f);
            case TIME_STOP -> {
                for (int k = 0; k < 3; k++) {
                    float tk = clamp01((t - k * 0.1F) / 0.7F);
                    flat(s, VfxSprite.CLOCK, px, gy + k * 0.02D, pz, r * (0.3F + 1.2F * easeOutCubic(tk)), -a * 0.05F, main,
                            0.45F * (1.0F - tk), ADD);
                }
            }
            case GRAVITY_CRUSH -> GravityForms.crushImpact(s, px, py, pz, a, t, r, seed);
            case BLACK_HOLE -> inwardStreaks(s, px, py + 1.6D, pz, r * 2.5F, a, acc, f, seed);
            case BEAST_CHARGE -> {
                if (st.id.equals("phoenix")) {
                    wings(s, px, py + 1.0D, pz, dirX, dirZ, 4.0F, e, a, main, acc, f);
                    flameRing(s, px, gy, pz, 2.0F + 4.0F * e, 2.0F * f, a, main, acc, core, f, seed);
                }
            }
            case HOLY_RAIN -> {
                if (st.id.equals("angel")) {
                    wings(s, px, py + 1.0D, pz, dirX, dirZ, 3.5F, e, a, main, acc, f);
                } else {
                    lightPillar(s, px, py, pz, 30.0F, 1.0F * f + 0.1F, a, core, main, f);
                }
            }
            case METEOR_SHOWER, METEOR_STORM -> galaxy(s, px, gy, pz, r * (0.4F + 1.0F * e), a * 4.0F, core, main, acc, f, seed);
            case VORTEX -> {
                if (st.id.equals("darkness")) {
                    shade(s, VfxSprite.GLOW, px, py + 1.0D, pz, r * e, 0.0F, 0x000000, 0.8F * f);
                }
            }
            case TEMPEST -> {
                switch (st.id) {
                    case "ice" -> snowflake(s, px, gy, pz, r * (0.3F + 1.2F * e), a * 0.02F, main, acc, f);
                    case "nightmare" -> sprite(s, VfxSprite.EYE, px, py + 2.0D, pz, r * bump(t, 0.2F), 0.0F, main, 1.0F);
                    case "spectrum", "aurora" -> rainbow(s, px, py, pz, 1.0F, 0.3F, r * e, a, f);
                    case "grass", "nature" -> bloom(s, px, py, pz, r * 0.8F, e, a, acc, core, f);
                    default -> {
                    }
                }
            }
            default -> {
            }
        }
    }

    // ================================================================== 7. shields

    /** Accent around a SPHERE_SHIELD wearer (body center x, y, z) or on a wall / decoy. */
    public static void shield(VfxSink s, ElementStyle st, VfxSpec sp, double x, double y, double z, float a, float in, int seed) {
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double fy = y - 1.0D;
        switch (st.id) {
            case "fire", "dragon" -> flameRing(s, x, fy + 0.05D, z, 1.7F, 1.4F, a, main, acc, core, 0.8F * in, seed);
            case "solar" -> {
                flameRing(s, x, fy + 0.05D, z, 1.8F, 1.0F, a, main, acc, core, 0.7F * in, seed);
                sprite(s, VfxSprite.SUN, x, y, z, 2.4F, a * 0.01F, main, 0.5F * in);
            }
            case "water" -> bubbleDome(s, x, y, z, 1.7F, a, main, acc, in);
            case "acid" -> {
                bubbleDome(s, x, y, z, 1.7F, a, main, acc, 0.8F * in);
                bubbles(s, x, fy, z, 1.6F, a, main, in, seed);
            }
            case "wind" -> {
                for (int k = 0; k < 3; k++) {
                    float off = a * 0.35F + k * TAU / 3.0F;
                    for (int j = 0; j < 5; j++) {
                        float a0 = off + j * 0.3F, a1 = a0 + 0.3F;
                        double y0 = fy + 0.2D + (j / 5.0D) * 2.0D, y1 = fy + 0.2D + ((j + 1) / 5.0D) * 2.0D;
                        beam(s, x + cos(a0) * 1.6D, y0, z + sin(a0) * 1.6D, x + cos(a1) * 1.6D, y1, z + sin(a1) * 1.6D, 0.2F,
                                k == 0 ? acc : main, 0.7F * in);
                    }
                }
                sprite(s, VfxSprite.CRESCENT, x + cos(a * 0.4F) * 1.6D, y, z + sin(a * 0.4F) * 1.6D, 0.5F, a * 0.4F, main, in);
            }
            case "sound" -> {
                for (int k = 0; k < 3; k++) {
                    float ph = (a / 12.0F + k / 3.0F) % 1.0F;
                    sprite(s, VfxSprite.RING, x, y, z, (1.2F + ph * 1.2F) / 0.78F, 0.0F, k % 2 == 0 ? main : acc,
                            0.6F * in * (1.0F - ph));
                }
                for (int k = 0; k < 3; k++) {
                    float ang = a * 0.1F + k * TAU / 3.0F;
                    sprite(s, VfxSprite.NOTE, x + cos(ang) * 1.6D, y + sin(a * 0.2F + k) * 0.5D, z + sin(ang) * 1.6D, 0.35F,
                            sin(a * 0.3F + k) * 0.3F, acc, in);
                }
            }
            case "gravity" -> {
                for (int k = 0; k < 3; k++) {
                    float tilt = 0.6F + k * 0.6F;
                    float ang = a * 0.06F + k * 2.0F;
                    ringN(s, x, y, z, sin(tilt) * cos(ang), cos(tilt), sin(tilt) * sin(ang), 1.9F + k * 0.15F, a * 0.1F,
                            k == 1 ? GravityForms.COOL : GravityForms.RIM, 0.8F * in);
                }
                GravityForms.circle(s, x, fy, z, 2.0F, a, 0.6F * in, false);
            }
            case "void", "space" -> {
                flat(s, VfxSprite.SPIRAL, x, fy + 0.05D, z, 2.2F, -a * 0.05F, main, 0.7F * in, ADD);
                sprite(s, VfxSprite.RING, x, y, z, 2.0F / 0.78F, 0.0F, VfxColor.hot(main, 0.3F), 0.6F * in);
            }
            case "spectrum", "crystal" -> {
                for (int k = 0; k < 6; k++) {
                    float ang = a * 0.04F + k * TAU / 6.0F;
                    facing(s, VfxSprite.TRIANGLE, x + cos(ang) * 1.7D, y + sin(a * 0.1F + k) * 0.3D, z + sin(ang) * 1.7D, cos(ang),
                            0.0F, sin(ang), 0.6F, 0.0F, st.id.equals("spectrum") ? VfxColor.hue(k / 6.0F) : acc, 0.8F * in, ADD);
                }
            }
            case "reaper" -> {
                for (int k = 0; k < 4; k++) {
                    float ang = a * 0.08F + k * TAU / 4.0F;
                    shade(s, VfxSprite.SMOKE, x + cos(ang) * 1.3D, y + sin(ang * 1.3F) * 0.4D, z + sin(ang) * 1.3D, 1.0F, ang,
                            st.shadow, 0.5F * in);
                    sprite(s, VfxSprite.SKULL, x + cos(ang + 0.8F) * 1.6D, y + 0.3D, z + sin(ang + 0.8F) * 1.6D, 0.3F, 0.0F, acc,
                            0.6F * in);
                }
            }
            case "explosion", "technology" -> hexDome(s, x, fy, z, 2.0F, a, main, acc, 0.8F * in);
            case "plasma" -> {
                int ls = seed + (int) (a / 3.0F) * 7;
                for (int k = 0; k < 3; k++) {
                    sphere(ls, k);
                    float ax = sphereX, ay = sphereY, az = sphereZ;
                    sphere(ls, k + 5);
                    bolt(s, x + ax * 1.6D, y + ay * 1.6D, z + az * 1.6D, x + sphereX * 1.6D, y + sphereY * 1.6D, z + sphereZ * 1.6D,
                            ls + k, 0.03F, main, in);
                }
            }
            case "light", "angel" -> {
                ringH(s, x, y + 1.3D, z, 0.45F, acc, in);
                wings(s, x, y - 0.4D, z, 0.0F, 1.0F, 1.2F, 0.6F, a, main, acc, 0.6F * in);
            }
            case "chaos" -> {
                for (int k = 0; k < 5; k++) {
                    int js = seed + (int) (a / 4.0F) * 3 + k;
                    sphere(js, k);
                    sprite(s, VfxSprite.SHARD, x + sphereX * 1.6D, y + sphereY * 1.6D, z + sphereZ * 1.6D, 0.4F, a * 0.2F,
                            VfxColor.hue(rand(js, 1, 1)), in);
                }
            }
            case "time" -> facing(s, VfxSprite.CLOCK, x, y, z, 0.0F, 1.0F, 0.0F, 2.0F, a * 0.02F, main, 0.6F * in, ADD);
            case "earth", "lava", "ice", "slime", "creation" -> {
                // walls: crown of the element's material along the wall line is drawn by wallRise
            }
            case "darkness", "nightmare", "illusion" -> {
                // decoys keep the generic look (they must resemble the caster)
            }
            default -> {
            }
        }
    }

    // ================================================================== 8. dash / flight

    /**
     * Mobility accent from the start {@code (sx, sy, sz)} to the caster body {@code (cx, cy, cz)}.
     * {@code life} is the effect length (long for FLIGHT).
     */
    public static void dash(VfxSink s, ElementStyle st, VfxSpec sp, double sx, double sy, double sz, double cx, double cy,
                            double cz, float a, float life, int seed) {
        float t = clamp01(a / Math.max(1.0F, life));
        float f = 1.0F - t;
        int core = st.core;
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        float dx = (float) (cx - sx);
        float dz = (float) (cz - sz);
        float l = (float) Math.sqrt(dx * dx + dz * dz);
        if (l > 1.0E-3F) {
            dx /= l;
            dz /= l;
        } else {
            dx = 0.0F;
            dz = 1.0F;
        }
        double feet = cy - 0.95D;
        float in = clamp01(a / 2.0F) * Math.min(1.0F, f * 3.0F);
        if (sp.shape == SpellShape.FLIGHT) {
            switch (st.id) {
                case "phoenix" -> {
                    wings(s, cx, cy - 0.3D, cz, dx, dz, 1.6F, 1.0F, a * 2.0F, main, acc, in);
                    sprite(s, VfxSprite.FLAME, cx - dx * 0.8D, cy - 0.5D, cz - dz * 0.8D, 0.8F, 0.0F, acc, in);
                }
                case "angel" -> {
                    wings(s, cx, cy - 0.3D, cz, dx, dz, 1.5F, 1.0F, a * 2.0F, main, acc, in);
                    ringH(s, cx, cy + 1.0D, cz, 0.4F, acc, in);
                }
                case "dragon" -> {
                    wings(s, cx, cy - 0.3D, cz, dx, dz, 1.8F, 1.0F, a * 3.0F, VfxColor.scale(main, 0.7F), acc, in);
                    sprite(s, VfxSprite.FLAME, cx - dx * 0.8D, cy - 0.6D, cz - dz * 0.8D, 0.7F, 0.0F, acc, in);
                }
                case "wind" -> tornado(s, cx, feet - 2.5D, cz, 2.5F, 0.2F, 1.2F, a, 2.0F, main, acc, 0xE0F8FF, in, seed,
                        VfxSprite.CRESCENT);
                case "aurora" -> aurora(s, cx - dx * 1.5D, feet, cz - dz * 1.5D, dx, dz, 4.0F, 3.0F, a, main, acc, in);
                default -> {
                }
            }
            return;
        }
        switch (st.id) {
            case "water" -> wave(s, cx - dx * 0.6D, feet, cz - dz * 0.6D, dx, dz, 3.0F, 1.6F * in + 0.1F, a, 0x1E6FD8, 0x8FE3FF,
                    0xFFFFFF, in, seed);
            case "acid", "slime" -> wave(s, cx - dx * 0.6D, feet, cz - dz * 0.6D, dx, dz, 2.4F, 1.1F * in + 0.1F, a,
                    st.id.equals("slime") ? 0x2ECC5A : 0x6EA800, st.main, st.accent, in, seed);
            case "fire", "solar", "lava" -> {
                for (int k = 0; k < 6; k++) {
                    float u = (k + 0.5F) / 6.0F;
                    double x = sx + (cx - sx) * u;
                    double z = sz + (cz - sz) * u;
                    float flick = 0.7F + 0.3F * sin(a * 1.2F + k * 2.0F);
                    sprite(s, VfxSprite.FLAME, x, feet + 0.6D * flick, z, 0.7F * flick, 0.0F, k % 2 == 0 ? main : acc, in * (0.4F + 0.6F * u));
                }
            }
            case "storm" -> skyBolt(s, cx, feet, cz, 14.0F, t, main, core, 1.0F, seed, 0.1F);
            case "time" -> {
                clockDial(s, sx, sy - 0.9D, sz, 1.5F, -a * 4.0F, 1.0F, main, acc, in);
                clockDial(s, cx, feet + 0.05D, cz, 1.5F, a * 4.0F, 1.0F, main, acc, in);
            }
            case "ice" -> {
                beam(s, sx, sy - 0.9D, sz, cx, feet + 0.05D, cz, 0.9F, 0xFFFFFF, 0.5F * in);
                for (int k = 0; k < 5; k++) {
                    float u = (k + 0.5F) / 5.0F;
                    sprite(s, VfxSprite.SNOWFLAKE, sx + (cx - sx) * u, sy - 0.6D + (cy - sy) * u, sz + (cz - sz) * u, 0.35F,
                            a * 0.1F + k, 0xFFFFFF, in);
                }
            }
            case "sound" -> {
                for (int k = 0; k < 4; k++) {
                    float u = (k + 0.5F) / 4.0F;
                    ringN(s, sx + (cx - sx) * u, sy + (cy - sy) * u, sz + (cz - sz) * u, dx, 0.0F, dz, 0.6F + u * 0.6F, 0.0F,
                            k % 2 == 0 ? main : acc, in * u);
                }
            }
            case "earth" -> {
                for (int k = 0; k < 5; k++) {
                    float u = (k + 0.5F) / 5.0F;
                    spike(s, sx + (cx - sx) * u, sy - 1.0D, sz + (cz - sz) * u, 1.2F * f, 0.35F, k, 0.0F, 0.0F,
                            VfxColor.lerpRgb(st.shadow, st.accent, 0.5F), st.accent, in);
                }
            }
            case "crystal", "spectrum" -> {
                for (int k = 0; k < 4; k++) {
                    float u = (k + 0.5F) / 4.0F;
                    sprite(s, VfxSprite.TRIANGLE, sx + (cx - sx) * u, sy + (cy - sy) * u, sz + (cz - sz) * u, 0.7F, k,
                            st.id.equals("spectrum") ? VfxColor.hue(u) : acc, in * u);
                }
            }
            case "void", "space", "darkness" -> {
                facing(s, VfxSprite.CRACK, sx, sy, sz, dx, 0.0F, dz, 1.4F, seed, main, in, ADD);
                shade(s, VfxSprite.GLOW, sx, sy, sz, 0.9F * f, 0.0F, 0x000000, in);
                facing(s, VfxSprite.SPIRAL, cx, cy, cz, dx, 0.0F, dz, 1.0F, a * 0.2F, main, in, ADD);
            }
            case "reaper", "nightmare", "spirit" -> {
                for (int k = 0; k < 3; k++) {
                    float u = (k + 0.5F) / 3.0F;
                    sprite(s, st.id.equals("nightmare") ? VfxSprite.EYE : VfxSprite.SKULL, sx + (cx - sx) * u, sy + (cy - sy) * u,
                            sz + (cz - sz) * u, 0.4F, 0.0F, acc, in * u * 0.7F);
                }
            }
            case "technology" -> {
                for (int side = -1; side <= 1; side += 2) {
                    double jx = cx - dz * side * 0.3D - dx * 0.4D;
                    double jz = cz + dx * side * 0.3D - dz * 0.4D;
                    hotBeam(s, jx, cy, jz, jx - dx * 1.6D, cy - 0.3D, jz - dz * 1.6D, 0.12F, 0xFFFFFF, main, in);
                }
            }
            case "explosion" -> {
                mushroom(s, sx, sy - 1.0D, sz, 2.5F, 1.0F, t, a, core, main, 0x4A3A30, 1.0F, seed);
            }
            case "gravity" -> GravityForms.circle(s, sx, sy - 0.95D, sz, 1.6F, a, f, false);
            case "chaos", "illusion", "creation", "plasma", "light", "nature", "grass" -> {
            }
            default -> {
            }
        }
    }
}
