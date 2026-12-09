package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.ElementNature;
import com.placeholder.modid.elementalbg.spell.SummonRole;

import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.TAU;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOut;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.fade;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;

/**
 * 0.20.0 painter of the element's natural character ({@link ElementNature}): the aftermath of a hit (4th VFX
 * stage), summons, summon shots / pulses / blessings, the terrain resonance aura and the nature sigil under a caster
 * while charging. Pure Java like the rest of the painter (no Minecraft classes); trigonometry goes through the
 * {@link VfxMath} lookup table and every loop has a small fixed count, so it all lands in the shared batched pass.
 */
public final class NaturePainter {
    private NaturePainter() {
    }

    /** Signature sprite of a nature. */
    public static int sprite(ElementNature n) {
        return switch (n) {
            case BLAZE -> VfxSprite.FLAME;
            case MAGMA -> VfxSprite.FLAME;
            case TIDE -> VfxSprite.DROP;
            case VERDANT -> VfxSprite.LEAF;
            case GALE -> VfxSprite.CLOUD;
            case THUNDER -> VfxSprite.BOLT;
            case STONE -> VfxSprite.SHARD;
            case FROST -> VfxSprite.SNOWFLAKE;
            case CRYSTAL -> VfxSprite.SHARD;
            case ECHO -> VfxSprite.NOTE;
            case RADIANT -> VfxSprite.SUN;
            case SHADOW -> VfxSprite.EYE;
            case VOID -> VfxSprite.SPIRAL;
            case CHRONO -> VfxSprite.HOURGLASS;
            case CORROSIVE -> VfxSprite.BUBBLE;
            case SPIRIT -> VfxSprite.STAR;
            case ARCANE -> VfxSprite.STAR;
        };
    }

    // ================================================================== aftermath (stage 4)

    /**
     * Aftermath of a hit: the ground keeps the element's mark (burning patch, puddle, thorns, residual arcs...) for
     * its whole life and fades out at the end.
     */
    public static void aftermath(VfxSink s, ElementStyle st, ElementNature n, double x, double y, double z, float r,
                                 float age, int life, int seed) {
        VfxPrims.begin(st);
        float t = age / Math.max(1, life);
        float a = fade(t, 0.06F, 0.3F);
        if (a <= 0.01F) {
            return;
        }
        double gy = y + 0.06D;
        float grow = easeOut(clamp01(age / 8.0F));
        float rr = r * (0.55F + 0.45F * grow);
        // common base: soft colored ground glow and an edge ring
        VfxPrims.flat(s, VfxSprite.GLOW, x, gy, z, rr * 1.15F, 0.0F, st.main, a * 0.32F, VfxPrims.ADD);
        VfxPrims.ringH(s, x, gy + 0.02D, z, rr, st.accent, a * 0.35F * (0.75F + 0.25F * sin(age * 0.3F)));
        int count = Math.min(14, 6 + (int) (r * 1.6F));
        switch (n) {
            case BLAZE -> {
                VfxPrims.flat(s, VfxSprite.SMOKE, x, gy - 0.01D, z, rr * 1.05F, seed, st.shadow, a * 0.55F, VfxPrims.ALPHA);
                for (int k = 0; k < count; k++) {
                    float ph = (age / 16.0F + rand(seed, k, 1)) % 1.0F;
                    double px = x + diskX(seed, k, rr * 0.9F);
                    double pz = z + diskZ(seed, k, rr * 0.9F);
                    float h = ph * (0.9F + rand(seed, k, 3) * 0.9F);
                    float sz = (0.38F + rand(seed, k, 4) * 0.3F) * (1.0F - ph * 0.6F) * Math.min(1.6F, 0.6F + r * 0.15F);
                    int c = VfxColor.lerpRgb(st.core, st.main, ph);
                    VfxPrims.sprite(s, VfxSprite.FLAME, px, gy + 0.25D + h, pz, sz, srand(seed, k, 5) * 0.3F, c, a * bump(ph, 0.25F));
                }
                embers(s, st, seed, x, gy, z, rr, age, a, 6);
            }
            case MAGMA -> {
                VfxPrims.flat(s, VfxSprite.GLOW, x, gy, z, rr, 0.0F, VfxColor.hot(st.main, 0.3F), a * 0.6F, VfxPrims.ADD);
                VfxPrims.flat(s, VfxSprite.CRACK, x, gy + 0.01D, z, rr * 0.95F, seed, st.shadow, a * 0.8F, VfxPrims.ALPHA);
                for (int k = 0; k < count; k++) {
                    float ph = (age / 22.0F + rand(seed, k, 1)) % 1.0F;
                    double px = x + diskX(seed, k, rr * 0.85F);
                    double pz = z + diskZ(seed, k, rr * 0.85F);
                    float sz = 0.12F + ph * 0.3F;
                    VfxPrims.sprite(s, VfxSprite.BUBBLE, px, gy + 0.08D + ph * 0.15D, pz, sz, 0.0F, st.core, a * bump(ph, 0.8F));
                }
                embers(s, st, seed, x, gy, z, rr, age, a, 5);
                smoke(s, st, seed, x, gy, z, rr, age, a * 0.6F, 4);
            }
            case TIDE -> {
                VfxPrims.flat(s, VfxSprite.GLOW, x, gy, z, rr, 0.0F, st.main, a * 0.45F, VfxPrims.ALPHA);
                for (int k = 0; k < 3; k++) {
                    float ph = (age / 24.0F + k / 3.0F) % 1.0F;
                    VfxPrims.ringH(s, x, gy + 0.03D, z, rr * (0.2F + 0.85F * ph), st.accent, a * (1.0F - ph) * 0.8F);
                }
                for (int k = 0; k < count / 2 + 2; k++) {
                    float ph = (age / 12.0F + rand(seed, k, 1)) % 1.0F;
                    double px = x + diskX(seed, k, rr * 0.8F);
                    double pz = z + diskZ(seed, k, rr * 0.8F);
                    double h = 4.0D * ph * (1.0D - ph) * (0.5D + rand(seed, k, 2) * 0.6D);
                    VfxPrims.sprite(s, VfxSprite.DROP, px, gy + h, pz, 0.16F, 0.0F, st.accent, a * 0.9F);
                }
            }
            case VERDANT -> {
                VfxPrims.flat(s, VfxSprite.LEAF, x, gy, z, rr * 0.9F, seed * 0.1F + age * 0.01F, st.main, a * 0.5F, VfxPrims.ALPHA);
                for (int k = 0; k < count; k++) {
                    double px = x + diskX(seed, k, rr * 0.9F);
                    double pz = z + diskZ(seed, k, rr * 0.9F);
                    float rise = easeOut(clamp01((age - rand(seed, k, 3) * 8.0F) / 10.0F));
                    float h = rise * (0.6F + rand(seed, k, 4) * 0.9F);
                    double tipX = px + srand(seed, k, 5) * 0.25D;
                    double tipZ = pz + srand(seed, k, 6) * 0.25D;
                    VfxPrims.underBeam(s, px, gy, pz, tipX, gy + h, tipZ, 0.16F, st.shadow, a * 0.8F);
                    VfxPrims.streak(s, px, gy, pz, tipX, gy + h * 1.05D, tipZ, 0.2F, 0.02F, st.main, a);
                    if ((k & 1) == 0) {
                        VfxPrims.sprite(s, (k & 2) == 0 ? VfxSprite.LEAF : VfxSprite.PETAL, tipX, gy + h + 0.1D, tipZ, 0.16F,
                                age * 0.05F + k, st.accent, a * rise);
                    }
                }
                drift(s, st, seed, x, gy, z, rr, age, a, VfxSprite.LEAF, 5, -0.02F);
            }
            case GALE -> {
                for (int k = 0; k < 14; k++) {
                    float ph = (age / 26.0F + k / 14.0F) % 1.0F;
                    float ang = ph * TAU * 2.2F + seed;
                    float rad = rr * (1.0F - ph * 0.6F);
                    double px = x + cos(ang) * rad;
                    double pz = z + sin(ang) * rad;
                    double py = gy + ph * (1.2D + r * 0.35D);
                    VfxPrims.sprite(s, k % 3 == 0 ? VfxSprite.CLOUD : st.motif, px, py, pz, 0.3F + ph * 0.25F, ang, st.main,
                            a * bump(ph, 0.3F) * 0.8F);
                }
                VfxPrims.flat(s, VfxSprite.SPIRAL, x, gy + 0.02D, z, rr, -age * 0.12F, st.accent, a * 0.5F, VfxPrims.ADD);
            }
            case THUNDER -> {
                int step = (int) (age / 3.0F);
                for (int k = 0; k < 4; k++) {
                    int sd = seed + step * 131 + k * 17;
                    double ax = x + diskX(sd, k, rr);
                    double az = z + diskZ(sd, k, rr);
                    double bx = x + diskX(sd, k + 9, rr);
                    double bz = z + diskZ(sd, k + 9, rr);
                    VfxPrims.bolt(s, ax, gy + 0.1D, az, bx, gy + 0.15D + rand(sd, k, 2) * 0.5D, bz, sd, 0.09F, st.main,
                            a * (0.55F + 0.45F * rand(sd, k, 3)));
                }
                VfxPrims.flat(s, VfxSprite.GLOW, x, gy, z, rr * 0.8F, 0.0F, st.core, a * (0.2F + 0.2F * rand(seed, step, 1)),
                        VfxPrims.ADD);
            }
            case STONE -> {
                VfxPrims.flat(s, VfxSprite.CRACK, x, gy, z, rr * 1.1F, seed, st.shadow, a * 0.85F, VfxPrims.ALPHA);
                for (int k = 0; k < Math.min(8, count); k++) {
                    double px = x + diskX(seed, k, rr * 0.8F);
                    double pz = z + diskZ(seed, k, rr * 0.8F);
                    float rise = easeOut(clamp01((age - k) / 6.0F));
                    float sz = (0.25F + rand(seed, k, 3) * 0.3F) * Math.min(1.5F, 0.7F + r * 0.12F);
                    VfxPrims.chunk(s, st, px, gy + sz * (rise - 0.4F), pz, sz, rand(seed, k, 4) * 3.0F, 0.3F, a);
                }
                smoke(s, st, seed, x, gy, z, rr, age, a * 0.5F, 4);
            }
            case FROST -> {
                VfxPrims.flat(s, VfxSprite.SNOWFLAKE, x, gy, z, rr, seed * 0.3F, st.accent, a * 0.6F, VfxPrims.ADD);
                VfxPrims.flat(s, VfxSprite.GLOW, x, gy - 0.01D, z, rr, 0.0F, 0xFFFFFF, a * 0.35F, VfxPrims.ALPHA);
                for (int k = 0; k < count; k++) {
                    double px = x + diskX(seed, k, rr * 0.85F);
                    double pz = z + diskZ(seed, k, rr * 0.85F);
                    float rise = easeOut(clamp01((age - rand(seed, k, 3) * 5.0F) / 5.0F));
                    float h = rise * (0.45F + rand(seed, k, 4) * 0.75F);
                    double tx = px + srand(seed, k, 5) * 0.2D;
                    double tz = pz + srand(seed, k, 6) * 0.2D;
                    VfxPrims.underBeam(s, px, gy, pz, tx, gy + h, tz, 0.2F, st.main, a * 0.7F);
                    VfxPrims.streak(s, px, gy, pz, tx, gy + h, tz, 0.24F, 0.02F, 0xFFFFFF, a * 0.8F);
                }
                drift(s, st, seed, x, gy, z, rr, age, a, VfxSprite.SNOWFLAKE, 5, -0.03F);
            }
            case CRYSTAL -> {
                for (int k = 0; k < Math.min(8, count); k++) {
                    double px = x + diskX(seed, k, rr * 0.8F);
                    double pz = z + diskZ(seed, k, rr * 0.8F);
                    float rise = easeOut(clamp01((age - k * 0.7F) / 6.0F));
                    float sz = 0.22F + rand(seed, k, 3) * 0.3F;
                    VfxPrims.chunk(s, st, px, gy + sz * 1.2F * rise, pz, sz, rand(seed, k, 4) * 3.0F,
                            0.35F * srand(seed, k, 5), a);
                    float glint = bump((age * 0.07F + rand(seed, k, 6)) % 1.0F, 0.5F);
                    VfxPrims.sprite(s, VfxSprite.STAR, px, gy + sz * 2.4F, pz, 0.25F * glint, age * 0.1F, st.core, a * glint);
                }
            }
            case ECHO -> {
                for (int k = 0; k < 3; k++) {
                    float ph = (age / 15.0F + k / 3.0F) % 1.0F;
                    VfxPrims.ringH(s, x, gy + 0.05D + ph * 0.4D, z, rr * (0.15F + ph), st.main, a * (1.0F - ph));
                }
                drift(s, st, seed, x, gy, z, rr * 0.7F, age, a, VfxSprite.NOTE, 5, 0.04F);
            }
            case RADIANT -> {
                float pulse = 0.7F + 0.3F * sin(age * 0.25F);
                VfxPrims.flat(s, VfxSprite.SUN, x, gy, z, rr * 0.9F, age * 0.02F, st.core, a * 0.5F, VfxPrims.ADD);
                VfxPrims.hotBeam(s, x, gy, z, x, gy + 3.0D + r * 0.5D, z, 0.25F + rr * 0.06F, st.core, st.main, a * pulse * 0.7F);
                for (int k = 0; k < 6; k++) {
                    float ang = k * TAU / 6.0F + age * 0.03F;
                    VfxPrims.streak(s, x, gy + 0.1D, z, x + cos(ang) * rr, gy + 0.1D, z + sin(ang) * rr, 0.25F, 0.02F,
                            st.accent, a * 0.6F * pulse);
                }
            }
            case SHADOW -> {
                VfxPrims.flat(s, VfxSprite.SMOKE, x, gy, z, rr * 1.1F, age * 0.01F, st.shadow, a * 0.75F, VfxPrims.ALPHA);
                for (int k = 0; k < Math.min(7, count); k++) {
                    double px = x + diskX(seed, k, rr * 0.8F);
                    double pz = z + diskZ(seed, k, rr * 0.8F);
                    float sway = sin(age * 0.15F + k) * 0.35F;
                    float h = (0.8F + rand(seed, k, 3) * 0.9F) * easeOut(clamp01(age / 10.0F));
                    double mx = px + sway * 0.5F;
                    double mz = pz + cos(age * 0.12F + k) * 0.2F;
                    VfxPrims.underBeam(s, px, gy, pz, mx, gy + h * 0.6D, mz, 0.22F, st.shadow, a * 0.8F);
                    VfxPrims.underBeam(s, mx, gy + h * 0.6D, mz, mx + sway, gy + h, mz, 0.12F, st.shadow, a * 0.7F);
                    VfxPrims.glow(s, mx + sway, gy + h, mz, 0.14F, st.accent, a * 0.6F);
                }
                smoke(s, st, seed, x, gy, z, rr, age, a * 0.6F, 4);
            }
            case VOID -> {
                VfxPrims.flat(s, VfxSprite.SPIRAL, x, gy + 0.03D, z, rr, age * 0.15F, st.accent, a * 0.7F, VfxPrims.ADD);
                VfxPrims.flat(s, VfxSprite.GLOW, x, gy + 0.02D, z, rr * 0.6F, 0.0F, st.shadow, a * 0.9F, VfxPrims.ALPHA);
                VfxPrims.converge(s, st, seed, x, gy + 0.5D, z, 8, rr, age, 18.0F, 0.12F, a * 0.8F);
            }
            case CHRONO -> {
                VfxPrims.flat(s, VfxSprite.CLOCK, x, gy, z, rr, -age * 0.05F, st.main, a * 0.7F, VfxPrims.ADD);
                VfxPrims.flat(s, VfxSprite.RUNE, x, gy + 0.01D, z, rr * 0.6F, ((int) (age / 5.0F)) * 0.5236F, st.accent,
                        a * 0.6F, VfxPrims.ADD);
                VfxPrims.sprite(s, VfxSprite.HOURGLASS, x, gy + 1.0D + sin(age * 0.1F) * 0.1F, z, 0.4F, 0.0F, st.core, a * 0.8F);
            }
            case CORROSIVE -> {
                VfxPrims.flat(s, VfxSprite.GLOW, x, gy, z, rr, 0.0F, st.main, a * 0.55F, VfxPrims.ALPHA);
                for (int k = 0; k < count; k++) {
                    float ph = (age / 14.0F + rand(seed, k, 1)) % 1.0F;
                    double px = x + diskX(seed, k, rr * 0.85F);
                    double pz = z + diskZ(seed, k, rr * 0.85F);
                    VfxPrims.sprite(s, VfxSprite.BUBBLE, px, gy + 0.05D + ph * 0.35D, pz, 0.1F + ph * 0.22F, 0.0F, st.accent,
                            a * bump(ph, 0.85F));
                }
                smoke(s, st, seed, x, gy, z, rr, age, a * 0.5F, 5);
            }
            case SPIRIT -> {
                for (int k = 0; k < 6; k++) {
                    float ang = age * 0.08F + k * TAU / 6.0F;
                    double px = x + cos(ang) * rr * 0.7F;
                    double pz = z + sin(ang) * rr * 0.7F;
                    double py = gy + 0.6D + sin(age * 0.12F + k) * 0.3D;
                    VfxPrims.orb(s, px, py, pz, 0.12F, st.core, st.main, st.accent, a * 0.8F);
                }
            }
            case ARCANE -> {
                VfxPrims.rune(s, x, gy, z, rr, age * 0.04F, st.main, st.accent, a * 0.7F);
                for (int k = 0; k < 6; k++) {
                    float ang = -age * 0.06F + k * TAU / 6.0F;
                    VfxPrims.sprite(s, k % 2 == 0 ? st.motif : VfxSprite.STAR, x + cos(ang) * rr * 0.8F,
                            gy + 0.5D + sin(age * 0.1F + k) * 0.2D, z + sin(ang) * rr * 0.8F, 0.2F, ang,
                            st.mainAt(age, k), a * 0.8F);
                }
            }
        }
    }

    // ================================================================== summons

    /** The summon itself, at (x, y, z), fading in at birth and out at the end of its life. */
    public static void summon(VfxSink s, ElementStyle st, ElementNature n, SummonRole role, double x, double y, double z,
                              float lookX, float lookZ, float age, int life, int seed, float fade) {
        VfxPrims.begin(st);
        float a = Math.min(clamp01(age / 10.0F), clamp01((life - age) / 20.0F)) * fade;
        if (a <= 0.01F) {
            return;
        }
        int sig = sprite(n);
        switch (role) {
            case ATTACK -> {
                float size = 0.3F;
                VfxPrims.orb(s, x, y, z, size, st.core, st.main, st.accent, a);
                for (int k = 0; k < 4; k++) {
                    float ang = age * 0.22F + k * TAU / 4.0F;
                    double px = x + cos(ang) * 0.45D;
                    double pz = z + sin(ang) * 0.45D;
                    VfxPrims.sprite(s, k % 2 == 0 ? sig : st.motif, px, y + sin(ang * 2.0F) * 0.1D, pz, 0.15F, ang,
                            st.accentAt(age, k), a * 0.9F);
                }
                VfxPrims.facing(s, VfxSprite.RUNE, x, y, z, lookX, 0.0F, lookZ, 0.45F, age * 0.1F, st.accent, a * 0.45F,
                        VfxPrims.ADD);
            }
            case CONTROL -> {
                VfxPrims.orb(s, x, y + 0.5D, z, 0.24F, st.core, st.main, st.accent, a);
                for (int k = 0; k < 3; k++) {
                    float h = k * 0.35F;
                    VfxPrims.ringN(s, x, y + h, z, 0.0F, 1.0F, 0.0F, 0.35F - k * 0.06F, age * 0.1F * (k % 2 == 0 ? 1 : -1),
                            k == 1 ? st.accent : st.main, a * 0.75F);
                }
                VfxPrims.underBeam(s, x, y - 0.55D, z, x, y + 0.5D, z, 0.14F, st.shadow, a * 0.5F);
                VfxPrims.rune(s, x, y - 0.55D, z, 0.9F, age * 0.05F, st.main, st.accent, a * 0.6F);
                VfxPrims.sprite(s, sig, x, y + 0.95D + sin(age * 0.12F) * 0.08D, z, 0.2F, 0.0F, st.accent, a * 0.85F);
            }
            case SUPPORT -> {
                VfxPrims.orb(s, x, y, z, 0.22F, st.core, st.main, st.accent, a);
                VfxPrims.ringH(s, x, y + 0.38D, z, 0.24F, st.core, a * 0.9F);
                float flap = sin(age * 0.35F) * 0.25F;
                double sx = -lookZ * 0.32D;
                double sz = lookX * 0.32D;
                VfxPrims.sprite(s, VfxSprite.WING, x + sx, y + 0.05D, z + sz, 0.3F, 0.4F + flap, st.main, a * 0.8F);
                VfxPrims.sprite(s, VfxSprite.WING, x - sx, y + 0.05D, z - sz, 0.3F, -0.4F - flap + (float) Math.PI, st.main,
                        a * 0.8F);
                for (int k = 0; k < 3; k++) {
                    float ph = (age / 20.0F + k / 3.0F) % 1.0F;
                    VfxPrims.sprite(s, k == 0 ? sig : VfxSprite.STAR, x + srand(seed, k, 1) * 0.3D, y - 0.2D + ph * 0.9D,
                            z + srand(seed, k, 2) * 0.3D, 0.1F, ph * 3.0F, st.accent, a * bump(ph, 0.3F));
                }
            }
            case AVATAR -> {
                float breath = 1.0F + sin(age * 0.08F) * 0.06F;
                VfxPrims.orb(s, x, y, z, 0.5F * breath, st.core, st.main, st.accent, a);
                VfxPrims.ringN(s, x - lookX * 0.4D, y, z - lookZ * 0.4D, lookX, 0.0F, lookZ, 0.9F, age * 0.05F, st.main,
                        a * 0.6F);
                VfxPrims.facing(s, VfxSprite.RUNE, x - lookX * 0.45D, y, z - lookZ * 0.45D, lookX, 0.0F, lookZ, 1.1F,
                        -age * 0.03F, st.accent, a * 0.3F, VfxPrims.ADD);
                double sx = -lookZ * 0.95D;
                double sz = lookX * 0.95D;
                float flap = sin(age * 0.2F) * 0.2F;
                VfxPrims.sprite(s, VfxSprite.WING, x + sx, y + 0.2D, z + sz, 0.7F, 0.35F + flap, st.main, a * 0.75F);
                VfxPrims.sprite(s, VfxSprite.WING, x - sx, y + 0.2D, z - sz, 0.7F, -0.35F - flap + (float) Math.PI, st.main,
                        a * 0.75F);
                for (int k = 0; k < 6; k++) {
                    float ang = age * 0.07F + k * TAU / 6.0F;
                    double px = x + cos(ang) * 1.0D;
                    double pz = z + sin(ang) * 1.0D;
                    VfxPrims.sprite(s, k % 2 == 0 ? sig : st.motif, px, y + sin(ang * 1.5F) * 0.3D, pz, 0.3F, ang,
                            st.mainAt(age, k), a * 0.9F);
                }
                accent(s, st, n, seed, x, y - 0.6D, z, 1.0F, age, a);
            }
        }
    }

    /** A summon's shot: a bolt of the element flying from A to B in 4 ticks, then a small burst on B. */
    public static void summonBolt(VfxSink s, ElementStyle st, ElementNature n, double ax, double ay, double az,
                                  double bx, double by, double bz, float age, int life, int seed) {
        VfxPrims.begin(st);
        float travel = clamp01(age / 4.0F);
        if (n == ElementNature.THUNDER) {
            VfxPrims.bolt(s, ax, ay, az, bx, by, bz, seed + (int) (age / 2.0F), 0.12F, st.main, 1.0F - clamp01((age - 4.0F) / 4.0F));
        } else if (travel < 1.0F) {
            double hx = ax + (bx - ax) * travel;
            double hy = ay + (by - ay) * travel;
            double hz = az + (bz - az) * travel;
            float back = Math.max(0.0F, travel - 0.35F);
            double tx = ax + (bx - ax) * back;
            double ty = ay + (by - ay) * back;
            double tz = az + (bz - az) * back;
            VfxPrims.streak(s, hx, hy, hz, tx, ty, tz, 0.3F, 0.03F, st.main, 1.0F);
            VfxPrims.orb(s, hx, hy, hz, 0.18F, st.core, st.main, st.accent, 1.0F);
            VfxPrims.sprite(s, sprite(n), hx, hy, hz, 0.2F, age, st.accent, 0.9F);
        }
        if (age >= 3.0F) {
            float t = clamp01((age - 3.0F) / Math.max(1.0F, life - 3.0F));
            VfxPrims.glow(s, bx, by, bz, 0.5F + t * 0.6F, st.main, (1.0F - t) * 0.9F);
            VfxPrims.debris(s, st, seed, bx, by, bz, 5, age - 3.0F, t, 0.06F, 0.12F, 0.4F, 0.9F);
        }
    }

    /** A control pulse: a ring of the element sweeping outward over the ground. */
    public static void summonPulse(VfxSink s, ElementStyle st, ElementNature n, double x, double y, double z, float r,
                                   float age, int life, int seed) {
        VfxPrims.begin(st);
        float t = clamp01(age / Math.max(1, life));
        float a = 1.0F - t * t;
        float rr = 0.5F + (r - 0.5F) * easeOut(t);
        VfxPrims.ringH(s, x, y + 0.1D, z, rr, st.main, a);
        VfxPrims.ringH(s, x, y + 0.12D, z, rr * 0.8F, st.accent, a * 0.6F);
        VfxPrims.flat(s, VfxSprite.WAVE, x, y + 0.08D, z, rr, seed, st.main, a * 0.35F, VfxPrims.ADD);
        int sig = sprite(n);
        for (int k = 0; k < 10; k++) {
            float ang = k * TAU / 10.0F + seed;
            VfxPrims.sprite(s, sig, x + cos(ang) * rr, y + 0.3D + t * 0.4D, z + sin(ang) * rr, 0.22F, ang, st.accentAt(age, k),
                    a * 0.8F);
        }
    }

    /** A blessing: motes rising around the blessed body, a ring at its feet and a link from the summon. */
    public static void summonSupport(VfxSink s, ElementStyle st, ElementNature n, double fromX, double fromY, double fromZ,
                                     double x, double y, double z, float age, int life, int seed) {
        VfxPrims.begin(st);
        float t = clamp01(age / Math.max(1, life));
        float a = fade(t, 0.1F, 0.5F);
        VfxPrims.ringH(s, x, y + 0.05D, z, 0.6F + t * 0.4F, st.accent, a * 0.8F);
        VfxPrims.streak(s, fromX, fromY, fromZ, x, y + 1.0D, z, 0.12F, 0.04F, st.core, a * 0.6F);
        int sig = sprite(n);
        for (int k = 0; k < 8; k++) {
            float ang = k * TAU / 8.0F + age * 0.1F;
            float h = (t + rand(seed, k, 1) * 0.5F) % 1.0F;
            VfxPrims.sprite(s, k % 2 == 0 ? VfxSprite.STAR : sig, x + cos(ang) * 0.55D, y + h * 2.0D, z + sin(ang) * 0.55D,
                    0.12F, ang, st.core, a * bump(h, 0.3F));
        }
    }

    // ================================================================== resonance and charge

    /** Burst when a terrain resonance turns on: ring, pillar and the nature's signature. */
    public static void resonanceBurst(VfxSink s, ElementStyle st, ElementNature n, double x, double y, double z, int level,
                                      float age, int life, int seed) {
        VfxPrims.begin(st);
        float t = clamp01(age / Math.max(1, life));
        float a = 1.0F - t;
        float r = (level >= 2 ? 4.0F : 2.6F) * easeOut(t);
        VfxPrims.ringH(s, x, y + 0.1D, z, r, st.main, a);
        VfxPrims.rune(s, x, y + 0.05D, z, 1.6F + level * 0.5F, age * 0.06F, st.main, st.accent, a * 0.8F);
        VfxPrims.hotBeam(s, x, y, z, x, y + 3.5D + level, z, 0.3F, st.core, st.main, a * 0.6F);
        accent(s, st, n, seed, x, y, z, 1.6F, age, a);
    }

    /** Light ambient aura while the local player resonates: a slow ring and a few nature motes at the feet. */
    public static void resonanceAura(VfxSink s, ElementStyle st, ElementNature n, double x, double y, double z, int level,
                                     float age, int seed) {
        VfxPrims.begin(st);
        float a = level >= 2 ? 0.55F : 0.35F;
        VfxPrims.ringH(s, x, y + 0.05D, z, 0.9F + 0.08F * sin(age * 0.1F), st.main, a);
        VfxPrims.flat(s, VfxSprite.RUNE, x, y + 0.04D, z, 0.8F, age * 0.03F, st.accent, a * 0.45F, VfxPrims.ADD);
        accent(s, st, n, seed, x, y, z, 0.6F + level * 0.2F, age, a);
    }

    /** Nature sigil under a caster while a spell charges (stage 1), growing with the charge. */
    public static void chargeGround(VfxSink s, ElementStyle st, ElementNature n, double x, double y, double z, float radius,
                                    float frac, float age, int seed) {
        VfxPrims.begin(st);
        float a = 0.25F + 0.6F * frac;
        float r = radius * (0.4F + 0.6F * easeOut(frac));
        VfxPrims.flat(s, VfxSprite.GLOW, x, y + 0.04D, z, r * 1.1F, 0.0F, st.main, a * 0.3F, VfxPrims.ADD);
        VfxPrims.ringH(s, x, y + 0.05D, z, r, st.accent, a * 0.7F);
        VfxPrims.flat(s, sprite(n) == VfxSprite.STAR ? VfxSprite.RUNE : sprite(n), x, y + 0.06D, z, r * 0.7F, age * 0.05F,
                st.main, a * 0.35F, VfxPrims.ADD);
        accent(s, st, n, seed, x, y, z, Math.max(0.6F, r * 0.5F), age, a);
    }

    /** Small nature-specific motes around a point (flames rise, leaves drift, snow falls, arcs jump...). */
    static void accent(VfxSink s, ElementStyle st, ElementNature n, int seed, double x, double y, double z, float r,
                       float age, float a) {
        int sig = sprite(n);
        for (int k = 0; k < 6; k++) {
            float ph = (age / 20.0F + rand(seed, k, 1)) % 1.0F;
            double px = x + diskX(seed, k, r);
            double pz = z + diskZ(seed, k, r);
            double py;
            switch (n) {
                case FROST, VERDANT -> py = y + 1.6D * (1.0F - ph);
                case VOID -> py = y + 0.6D;
                default -> py = y + 0.1D + ph * 1.4D;
            }
            if (n == ElementNature.THUNDER && (k & 1) == 0) {
                int sd = seed + (int) (age / 3.0F) * 7 + k;
                VfxPrims.bolt(s, px, y + 0.1D, pz, px + srand(sd, k, 1) * 0.6D, y + 0.6D, pz + srand(sd, k, 2) * 0.6D, sd,
                        0.05F, st.main, a * 0.7F);
                continue;
            }
            VfxPrims.sprite(s, sig, px, py, pz, 0.16F * (1.0F - ph * 0.4F), age * 0.05F + k, st.accentAt(age, k),
                    a * bump(ph, 0.3F));
        }
    }

    // ================================================================== helpers

    private static void embers(VfxSink s, ElementStyle st, int seed, double x, double y, double z, float r, float age,
                               float a, int count) {
        for (int k = 0; k < count; k++) {
            float ph = (age / 26.0F + rand(seed, k + 40, 1)) % 1.0F;
            double px = x + diskX(seed, k + 40, r) + sin(age * 0.2F + k) * 0.15F;
            double pz = z + diskZ(seed, k + 40, r);
            VfxPrims.glow(s, px, y + 0.2D + ph * 2.4D, pz, 0.08F, st.core, a * bump(ph, 0.2F));
        }
    }

    private static void smoke(VfxSink s, ElementStyle st, int seed, double x, double y, double z, float r, float age,
                              float a, int count) {
        for (int k = 0; k < count; k++) {
            float ph = (age / 40.0F + rand(seed, k + 70, 1)) % 1.0F;
            double px = x + diskX(seed, k + 70, r * 0.8F);
            double pz = z + diskZ(seed, k + 70, r * 0.8F);
            VfxPrims.shade(s, VfxSprite.SMOKE, px, y + 0.3D + ph * 1.8D, pz, 0.4F + ph * 0.6F, ph * 2.0F + k, st.shadow,
                    a * 0.5F * bump(ph, 0.25F));
        }
    }

    private static void drift(VfxSink s, ElementStyle st, int seed, double x, double y, double z, float r, float age,
                              float a, int sprite, int count, float vy) {
        for (int k = 0; k < count; k++) {
            float ph = (age / 30.0F + rand(seed, k + 90, 1)) % 1.0F;
            double px = x + diskX(seed, k + 90, r) + sin(age * 0.1F + k) * 0.3F;
            double pz = z + diskZ(seed, k + 90, r) + cos(age * 0.08F + k) * 0.3F;
            double py = vy < 0.0F ? y + 2.0D * (1.0F - ph) : y + 0.2D + ph * 2.0D;
            VfxPrims.sprite(s, sprite, px, py, pz, 0.15F, age * 0.06F + k, st.accentAt(age, k), a * bump(ph, 0.2F));
        }
    }

    /** Deterministic point in a disk of radius r (uniform by area). */
    private static float diskX(int seed, int k, float r) {
        float d = (float) Math.sqrt(rand(seed, k, 21)) * r;
        return cos(rand(seed, k, 22) * TAU) * d;
    }

    private static float diskZ(int seed, int k, float r) {
        float d = (float) Math.sqrt(rand(seed, k, 21)) * r;
        return sin(rand(seed, k, 22) * TAU) * d;
    }
}
