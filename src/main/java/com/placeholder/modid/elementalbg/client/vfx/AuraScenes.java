package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.ElementNature;

import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.TAU;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOut;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;

/**
 * 0.22.0: the combat mode power-up. The caster gathers power for {@link #GATHER} ticks (light converging on the
 * body, a growing rune), bursts, and a big element scene grows around the spot (a flower meadow, a thundercloud
 * striking the area, a ring of fire...), holds for a moment and dissolves into rising voxel "pixels".
 * <p>
 * Pure painting: no state, fixed small loop counts, everything goes through the shared batched sink.
 */
public final class AuraScenes {
    /** Whole effect length in ticks. */
    public static final int LIFE = 84;
    /** Power-up (gathering) length; the burst happens at its end. */
    public static final int GATHER = 18;
    private static final int VANISH_AT = 60;
    private static final float R = 6.5F;

    private AuraScenes() {
    }

    /**
     * @param x,y,z    scene origin (the spot where combat mode turned on, feet height)
     * @param px,py,pz the caster's current feet position (the gathering follows the body)
     * @param fx,fz    horizontal facing of the caster when the scene started
     */
    public static void paint(VfxSink s, ElementStyle st, ElementNature n, double x, double y, double z,
                             double px, double py, double pz, float fx, float fz, float age, int seed) {
        VfxPrims.begin(st);
        gather(s, st, n, px, py, pz, age, seed);
        float appear = easeOut(clamp01((age - GATHER + 4) / 16.0F));
        float vanish = clamp01((age - VANISH_AT) / (float) (LIFE - VANISH_AT));
        float a = appear * (1.0F - vanish * vanish);
        if (a <= 0.01F) {
            return;
        }
        double gy = y + 0.06D;
        float sceneAge = age - GATHER;
        // common ground: a soft disc of the element colour, an edge ring and a slowly turning rune
        VfxPrims.flat(s, VfxSprite.GLOW, x, gy, z, R * appear * 1.1F, 0.0F, st.main, a * 0.35F, VfxPrims.ADD);
        VfxPrims.ringH(s, x, gy + 0.02D, z, R * appear, st.accent, a * 0.6F);
        VfxPrims.rune(s, x, gy + 0.03D, z, R * 0.45F * appear, age * 0.02F, st.main, st.accent, a * 0.45F);
        switch (n) {
            case VERDANT -> meadow(s, st, x, gy, z, sceneAge, appear, vanish, a, seed);
            case THUNDER -> storm(s, st, x, gy, z, sceneAge, appear, a, seed);
            case BLAZE -> blaze(s, st, x, gy, z, sceneAge, appear, a, seed);
            case MAGMA -> magma(s, st, x, gy, z, sceneAge, appear, a, seed);
            case TIDE -> tide(s, st, x, gy, z, sceneAge, appear, a, seed);
            case GALE -> FormPrims.tornado(s, x, gy, z, 7.0F * appear, 0.9F, 3.4F, sceneAge, 1.2F, st.main, st.accent,
                    0xCFD8DC, a * 0.85F, seed, 10);
            case STONE -> stone(s, st, x, gy, z, sceneAge, appear, vanish, a, seed);
            case FROST -> frost(s, st, x, gy, z, sceneAge, appear, a, seed);
            case CRYSTAL -> crystal(s, st, x, gy, z, sceneAge, appear, a, seed);
            case ECHO -> {
                FormPrims.equalizer(s, x, gy, z, R * 0.7F, 2.6F * appear, sceneAge, st.main, st.accent, a, seed);
                FormPrims.soundRings(s, x, gy + 0.5D, z, 0.0F, 1.0F, 0.0F, 6.0F * appear, 1.6F, sceneAge, st.main,
                        st.accent, a * 0.7F, seed);
                floaters(s, VfxSprite.NOTE, st.accent, x, gy, z, sceneAge, a, seed, 12, 0.35F);
            }
            case RADIANT -> radiant(s, st, x, gy, z, sceneAge, appear, a, seed);
            case SHADOW -> shadow(s, st, x, gy, z, sceneAge, appear, a, seed);
            case VOID -> voidScene(s, st, x, gy, z, sceneAge, appear, a, seed);
            case CHRONO -> chrono(s, st, x, gy, z, sceneAge, appear, a, seed);
            case CORROSIVE -> corrosive(s, st, x, gy, z, sceneAge, appear, a, seed);
            case SPIRIT -> spirit(s, st, x, gy, z, fx, fz, sceneAge, appear, a, seed);
            case ARCANE -> arcane(s, st, x, gy, z, sceneAge, appear, a, seed);
        }
        pixels(s, st, x, gy, z, age, vanish, seed);
    }

    // ================================================================== power-up

    private static void gather(VfxSink s, ElementStyle st, ElementNature n, double x, double y, double z, float age,
                               int seed) {
        if (age > GATHER + 10) {
            return;
        }
        float g = clamp01(age / GATHER);
        double cy = y + 1.0D;
        if (age <= GATHER) {
            // light and element sprites spiral in to the body, a rune grows under the feet
            VfxPrims.converge(s, st, seed, x, cy, z, 14, 3.6F, age, 10.0F, 0.32F, 0.9F);
            VfxPrims.rune(s, x, y + 0.05D, z, 0.6F + 1.6F * g, age * 0.15F, st.main, st.accent, 0.4F + 0.6F * g);
            for (int k = 0; k < 3; k++) {
                float ph = (age / 9.0F + k / 3.0F) % 1.0F;
                VfxPrims.ringH(s, x, y + 0.1D + ph * 2.0D, z, 1.6F * (1.0F - ph) + 0.4F, st.accent, (1.0F - ph) * g);
            }
            VfxPrims.glow(s, x, cy, z, 1.0F + 1.6F * g, st.main, 0.35F + 0.5F * g);
            VfxPrims.glow(s, x, cy, z, 0.5F + 0.6F * g, st.core, 0.6F * g);
            int sprite = NaturePainter.sprite(n);
            for (int k = 0; k < 6; k++) {
                float ang = k * TAU / 6.0F + age * 0.25F;
                double r = 1.4D - g * 0.9D;
                VfxPrims.sprite(s, sprite, x + cos(ang) * r, cy + sin(age * 0.3F + k) * 0.3D, z + sin(ang) * r,
                        0.3F, ang, st.accent, 0.5F + 0.5F * g);
            }
        } else {
            // burst: a flash and a shockwave ring
            float b = (age - GATHER) / 10.0F;
            VfxPrims.glow(s, x, cy, z, 3.0F + b * 4.0F, st.core, (1.0F - b) * 0.9F);
            VfxPrims.ringH(s, x, y + 0.15D, z, 1.0F + b * (R + 1.0F), st.core, (1.0F - b));
            VfxPrims.ringH(s, x, y + 0.6D, z, 0.6F + b * R * 0.7F, st.main, (1.0F - b) * 0.7F);
            FormPrims.lightPillar(s, x, y, z, 6.0F, 1.0F + b, b * 10.0F, st.core, st.main, (1.0F - b) * 0.8F);
        }
    }

    /** End of the scene: voxel "pixels" in the element colours float up and fade. */
    private static void pixels(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float vanish,
                               int seed) {
        if (vanish <= 0.0F) {
            return;
        }
        for (int k = 0; k < 26; k++) {
            float d = clamp01(vanish * 1.3F - rand(seed, k, 21) * 0.3F);
            if (d <= 0.0F || d >= 1.0F) {
                continue;
            }
            double rad = Math.sqrt(rand(seed, k, 22)) * R;
            float ang = rand(seed, k, 23) * TAU;
            double h = d * (2.0D + rand(seed, k, 24) * 3.0D);
            int c = (k % 3 == 0) ? st.core : (k % 3 == 1 ? st.main : st.accent);
            VfxPrims.solidCube(s, x + cos(ang) * rad, gy + 0.2D + h, z + sin(ang) * rad, 0.22F * (1.0F - d * 0.6F),
                    age * 0.1F + k, age * 0.07F, c, (1.0F - d) * 0.9F);
        }
    }

    // ================================================================== scenes

    private static double dx(int seed, int k, float r) {
        return cos(rand(seed, k, 1) * TAU) * Math.sqrt(0.08D + 0.92D * rand(seed, k, 2)) * r;
    }

    private static double dz(int seed, int k, float r) {
        return sin(rand(seed, k, 1) * TAU) * Math.sqrt(0.08D + 0.92D * rand(seed, k, 2)) * r;
    }

    /** Sprites that bob up from the ground and fade (notes, sparks, bubbles...). */
    private static void floaters(VfxSink s, int sprite, int rgb, double x, double gy, double z, float age, float a,
                                 int seed, int count, float size) {
        for (int k = 0; k < count; k++) {
            float ph = (age / 30.0F + rand(seed, k, 9)) % 1.0F;
            double h = 0.3D + ph * 3.2D;
            VfxPrims.sprite(s, sprite, x + dx(seed, k + 40, R * 0.9F), gy + h, z + dz(seed, k + 40, R * 0.9F),
                    size, srand(seed, k, 10) * 0.6F, rgb, a * bump(ph, 0.3F));
        }
    }

    private static final int[] PETALS = {0xFF7FB6, 0xFFE15A, 0xFFFFFF, 0xB38CFF, 0xFF9B4A};

    private static void meadow(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                               float vanish, float a, int seed) {
        VfxPrims.flat(s, VfxSprite.LEAF, x, gy + 0.01D, z, R * 0.95F * appear, seed * 0.1F, st.shadow, a * 0.4F,
                VfxPrims.ALPHA);
        // grass blades
        for (int k = 0; k < 36; k++) {
            double bx = x + dx(seed, k, R);
            double bz = z + dz(seed, k, R);
            float rise = easeOut(clamp01((age - rand(seed, k, 3) * 10.0F) / 8.0F)) * (1.0F - vanish);
            double h = rise * (0.35D + rand(seed, k, 4) * 0.55D);
            double sway = sin(age * 0.12F + k) * 0.08D;
            VfxPrims.streak(s, bx, gy, bz, bx + sway, gy + h, bz + sway * 0.5D, 0.12F, 0.02F, st.main, a);
        }
        // flowers open one after the other, then close and blow away as petals
        for (int k = 0; k < 16; k++) {
            double bx = x + dx(seed, k + 100, R * 0.92F);
            double bz = z + dz(seed, k + 100, R * 0.92F);
            float open = easeOut(clamp01((age - 2.0F - k * 1.2F) / 10.0F)) * (1.0F - vanish);
            float h = 0.35F + rand(seed, k, 5) * 0.45F;
            VfxPrims.streak(s, bx, gy, bz, bx, gy + h * open, bz, 0.08F, 0.03F, st.shadow, a);
            FormPrims.bloom(s, bx, gy + h * open + 0.05D, bz, 0.32F + rand(seed, k, 6) * 0.25F, open, age,
                    PETALS[k % PETALS.length], 0xFFD23F, a);
            if (vanish > 0.0F) {
                float d = vanish;
                VfxPrims.sprite(s, VfxSprite.PETAL, bx + d * 2.5D * srand(seed, k, 7), gy + h + d * 3.0D,
                        bz + d * 2.5D * srand(seed, k, 8), 0.22F, age * 0.2F + k, PETALS[k % PETALS.length],
                        (1.0F - d));
            }
        }
        // three small trees at the back edge
        for (int k = 0; k < 3; k++) {
            float ang = seed * 0.3F + k * TAU / 3.0F;
            FormPrims.tree(s, x + cos(ang) * R * 0.85F, gy, z + sin(ang) * R * 0.85F, 3.6F * appear, age, 0x6D4C2F,
                    st.main, PETALS[k], a, seed + k, VfxSprite.LEAF);
        }
        floaters(s, VfxSprite.LEAF, st.accent, x, gy, z, age, a * 0.8F, seed, 8, 0.2F);
    }

    private static void storm(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                              float a, int seed) {
        double cloudY = gy + 8.0D;
        FormPrims.cloudDisc(s, x, cloudY, z, R * (0.5F + 0.5F * appear), age, 0x3A3F55, st.main, a * 0.9F, seed);
        VfxPrims.flat(s, VfxSprite.SMOKE, x, gy + 0.01D, z, R, seed, 0x20232E, a * 0.35F, VfxPrims.ALPHA);
        // bolts strike points of the area one after another
        for (int k = 0; k < 9; k++) {
            float t0 = 4.0F + k * 4.5F;
            float t = (age - t0) / 7.0F;
            if (t < 0.0F || t >= 1.0F) {
                continue;
            }
            double bx = x + dx(seed, k + 60, R * 0.85F);
            double bz = z + dz(seed, k + 60, R * 0.85F);
            FormPrims.skyBolt(s, bx, gy, bz, 8.0F, t, st.main, st.core, a, seed + k, 0.4F);
            VfxPrims.flat(s, VfxSprite.GLOW, bx, gy + 0.03D, bz, 1.6F, 0.0F, st.core, a * (1.0F - t), VfxPrims.ADD);
            VfxPrims.ringH(s, bx, gy + 0.05D, bz, 0.4F + t * 2.2F, st.accent, a * (1.0F - t));
            VfxPrims.flat(s, VfxSprite.CRACK, bx, gy + 0.02D, bz, 1.2F, k, 0x15171F, a * 0.7F, VfxPrims.ALPHA);
        }
        // rain streaks under the cloud
        for (int k = 0; k < 18; k++) {
            float ph = (age / 8.0F + rand(seed, k, 31)) % 1.0F;
            double rx = x + dx(seed, k + 200, R * 0.9F);
            double rz = z + dz(seed, k + 200, R * 0.9F);
            double ry = cloudY - ph * 8.0D;
            VfxPrims.streak(s, rx, ry, rz, rx, ry - 0.6D, rz, 0.03F, 0.03F, 0xA9C4E8, a * 0.5F);
        }
    }

    private static void blaze(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                              float a, int seed) {
        FormPrims.flameRing(s, x, gy, z, R * 0.9F * appear, 1.6F, age, st.main, st.accent, st.core, a, seed);
        for (int k = 0; k < 5; k++) {
            float ang = seed * 0.2F + k * TAU / 5.0F;
            float rise = easeOut(clamp01((age - k * 2.0F) / 10.0F));
            FormPrims.flamePillar(s, x + cos(ang) * R * 0.6F, gy, z + sin(ang) * R * 0.6F, 3.8F * rise, 0.8F, age,
                    st.core, st.main, st.accent, 0x3A3030, a, seed + k);
        }
        floaters(s, VfxSprite.FLAME, st.accent, x, gy, z, age, a, seed, 12, 0.25F);
    }

    private static void magma(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                              float a, int seed) {
        VfxPrims.flat(s, VfxSprite.GLOW, x, gy + 0.01D, z, R * appear, 0.0F, VfxColor.hot(st.main, 0.3F), a * 0.5F,
                VfxPrims.ADD);
        VfxPrims.flat(s, VfxSprite.CRACK, x, gy + 0.02D, z, R * 0.95F * appear, seed, st.shadow, a * 0.8F,
                VfxPrims.ALPHA);
        for (int k = 0; k < 3; k++) {
            float ang = seed * 0.4F + k * TAU / 3.0F;
            FormPrims.volcano(s, x + cos(ang) * R * 0.75F, gy, z + sin(ang) * R * 0.75F, 2.6F * appear, 1.7F, age,
                    st.shadow, st.core, st.main, 0x3B3B3B, a, seed + k);
        }
        // lava blobs thrown in arcs
        for (int k = 0; k < 10; k++) {
            float ph = (age / 20.0F + rand(seed, k, 41)) % 1.0F;
            double ox = x + dx(seed, k + 300, R * 0.8F);
            double oz = z + dz(seed, k + 300, R * 0.8F);
            double h = 4.0D * ph * (1.0D - ph) * 2.4D;
            VfxPrims.solidCube(s, ox + ph * srand(seed, k, 42) * 1.5D, gy + 0.2D + h, oz + ph * srand(seed, k, 43) * 1.5D,
                    0.24F, age * 0.2F, age * 0.1F, k % 2 == 0 ? st.core : st.main, a);
        }
    }

    private static void tide(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                             float a, int seed) {
        VfxPrims.flat(s, VfxSprite.GLOW, x, gy + 0.01D, z, R * appear, 0.0F, st.main, a * 0.45F, VfxPrims.ALPHA);
        for (int k = 0; k < 4; k++) {
            float ph = (age / 20.0F + k / 4.0F) % 1.0F;
            VfxPrims.ringH(s, x, gy + 0.04D, z, R * (0.15F + 0.85F * ph), st.accent, a * (1.0F - ph));
        }
        for (int k = 0; k < 4; k++) {
            float ang = seed * 0.3F + k * TAU / 4.0F + TAU / 8.0F;
            FormPrims.fountain(s, x + cos(ang) * R * 0.7F, gy, z + sin(ang) * R * 0.7F, 3.4F * appear, 1.2F, age,
                    st.core, st.main, st.accent, a, seed + k);
        }
        FormPrims.bubbleDome(s, x, gy, z, 2.2F * appear, age, st.main, st.accent, a * 0.6F);
        floaters(s, VfxSprite.BUBBLE, st.accent, x, gy, z, age, a, seed, 10, 0.25F);
    }

    private static void stone(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                              float vanish, float a, int seed) {
        VfxPrims.flat(s, VfxSprite.CRACK, x, gy + 0.02D, z, R * appear, seed, st.shadow, a * 0.7F, VfxPrims.ALPHA);
        // voxel pillars rise out of the ground and crumble at the end
        for (int k = 0; k < 12; k++) {
            float ang = seed * 0.25F + k * TAU / 12.0F;
            double rad = R * (0.7F + rand(seed, k, 51) * 0.25F);
            double cx = x + cos(ang) * rad;
            double cz = z + sin(ang) * rad;
            int blocks = 2 + (int) (rand(seed, k, 52) * 4.0F);
            float rise = easeOut(clamp01((age - k * 0.8F) / 8.0F));
            for (int b = 0; b < blocks; b++) {
                double fall = vanish * vanish * (b + 1) * 1.2D;
                double ox = vanish * srand(seed, k * 8 + b, 53) * 1.5D;
                double oz = vanish * srand(seed, k * 8 + b, 54) * 1.5D;
                double cy = gy + (b + 0.5D) * 0.55D * rise - 0.55D * (1.0F - rise) * blocks;
                if (cy < gy - 0.3D) {
                    continue;
                }
                VfxPrims.solidCube(s, cx + ox, cy - fall * 0.3D, cz + oz, 0.55F, ang, vanish * b, b % 2 == 0 ? st.main
                        : st.shadow, a);
            }
        }
        // floating rocks orbit the caster
        for (int k = 0; k < 8; k++) {
            float ang = age * 0.05F + k * TAU / 8.0F;
            VfxPrims.solidCube(s, x + cos(ang) * 2.4D, gy + 1.2D + sin(age * 0.1F + k) * 0.4D, z + sin(ang) * 2.4D,
                    0.32F, ang, age * 0.05F, st.accent, a);
        }
    }

    private static void frost(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                              float a, int seed) {
        FormPrims.snowflake(s, x, gy + 0.02D, z, R * 0.95F * appear, age * 0.01F, st.main, st.accent, a * 0.7F);
        FormPrims.spikeRing(s, x, gy, z, R * 0.75F, 2.8F, appear, 12, st.main, st.core, a, seed, true);
        FormPrims.spikeRing(s, x, gy, z, R * 0.4F, 1.4F, appear, 8, st.accent, st.core, a, seed + 7, true);
        for (int k = 0; k < 18; k++) {
            float ph = (age / 40.0F + rand(seed, k, 61)) % 1.0F;
            double sx = x + dx(seed, k + 400, R) + sin(age * 0.05F + k) * 0.3D;
            double sz = z + dz(seed, k + 400, R);
            VfxPrims.sprite(s, VfxSprite.SNOWFLAKE, sx, gy + 5.0D - ph * 5.0D, sz, 0.18F, age * 0.05F + k, 0xFFFFFF,
                    a * bump(ph, 0.2F));
        }
    }

    private static void crystal(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                                float a, int seed) {
        for (int k = 0; k < 10; k++) {
            float ang = seed * 0.2F + k * TAU / 10.0F;
            float rise = easeOut(clamp01((age - k) / 8.0F));
            float h = (1.6F + rand(seed, k, 71) * 2.2F) * rise;
            FormPrims.prism(s, x + cos(ang) * R * 0.75F, gy, z + sin(ang) * R * 0.75F, h, 0.45F, ang,
                    cos(ang) * 0.25F, sin(ang) * 0.25F, st.main, st.core, a);
        }
        FormPrims.hexDome(s, x, gy, z, R * 0.55F * appear, age, st.main, st.accent, a * 0.45F);
        floaters(s, VfxSprite.STAR, st.core, x, gy, z, age, a, seed, 14, 0.2F);
    }

    private static void radiant(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                                float a, int seed) {
        FormPrims.lightPillar(s, x, gy, z, 14.0F * appear, 1.4F, age, st.core, st.main, a * 0.8F);
        for (int k = 0; k < 12; k++) {
            float ang = k * TAU / 12.0F + age * 0.01F;
            VfxPrims.streak(s, x, gy + 0.05D, z, x + cos(ang) * R * appear, gy + 0.05D, z + sin(ang) * R * appear,
                    0.35F, 0.05F, st.core, a * (0.6F + 0.4F * sin(age * 0.2F + k)));
        }
        VfxPrims.sprite(s, VfxSprite.SUN, x, gy + 6.0D, z, 2.2F * appear, age * 0.01F, st.core, a * 0.8F);
        for (int k = 0; k < 12; k++) {
            float ph = (age / 36.0F + rand(seed, k, 81)) % 1.0F;
            VfxPrims.sprite(s, VfxSprite.FEATHER, x + dx(seed, k + 500, R * 0.8F) + sin(age * 0.08F + k) * 0.4D,
                    gy + 5.0D - ph * 5.0D, z + dz(seed, k + 500, R * 0.8F), 0.28F, sin(age * 0.1F + k) * 0.6F,
                    0xFFFFFF, a * bump(ph, 0.2F));
        }
    }

    private static void shadow(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                               float a, int seed) {
        VfxPrims.flat(s, VfxSprite.SMOKE, x, gy + 0.01D, z, R * appear, seed, st.shadow, a * 0.7F, VfxPrims.ALPHA);
        for (int k = 0; k < 8; k++) {
            float ang = seed * 0.3F + k * TAU / 8.0F;
            float rise = easeOut(clamp01((age - k * 1.5F) / 10.0F));
            FormPrims.tentacle(s, x + cos(ang) * R * 0.75F, gy, z + sin(ang) * R * 0.75F, 3.6F * rise, 0.45F, age,
                    seed + k, st.shadow, st.main, a, true, VfxSprite.SMOKE);
        }
        float open = clamp01((age - 8.0F) / 10.0F);
        FormPrims.eye(s, x, gy + 5.5D, z, 1.8F * appear, open, age, st.main, st.shadow, a);
    }

    private static void voidScene(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                                  float a, int seed) {
        FormPrims.galaxy(s, x, gy + 0.03D, z, R * appear, age, st.core, st.main, st.accent, a, seed);
        for (int k = 0; k < 14; k++) {
            float ang = age * (0.03F + rand(seed, k, 91) * 0.03F) + k * TAU / 14.0F;
            double rad = 1.5D + rand(seed, k, 92) * (R - 2.0D);
            VfxPrims.solidCube(s, x + cos(ang) * rad, gy + 0.6D + rand(seed, k, 93) * 2.5D, z + sin(ang) * rad, 0.3F,
                    ang, age * 0.04F, k % 2 == 0 ? st.shadow : st.main, a);
        }
        VfxPrims.converge(s, st, seed, x, gy + 1.0D, z, 10, R * 0.8F, age, 16.0F, 0.3F, a);
    }

    private static void chrono(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                               float a, int seed) {
        FormPrims.clockDial(s, x, gy + 0.03D, z, R * 0.85F * appear, age, 1.0F, st.main, st.accent, a);
        for (int k = 0; k < 3; k++) {
            float ang = k * TAU / 3.0F + age * 0.01F;
            FormPrims.gear(s, x + cos(ang) * R * 0.6F, gy + 2.0D + k * 0.4D, z + sin(ang) * R * 0.6F, cos(ang), 0.0F,
                    sin(ang), 1.2F * appear, age * (k % 2 == 0 ? 0.06F : -0.06F), st.accent, a);
        }
        floaters(s, VfxSprite.HOURGLASS, st.core, x, gy, z, age, a, seed, 6, 0.35F);
    }

    private static void corrosive(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                                  float a, int seed) {
        VfxPrims.flat(s, VfxSprite.GLOW, x, gy + 0.01D, z, R * appear, 0.0F, st.main, a * 0.5F, VfxPrims.ALPHA);
        for (int k = 0; k < 16; k++) {
            float ph = (age / 14.0F + rand(seed, k, 101)) % 1.0F;
            double bx = x + dx(seed, k + 600, R * 0.9F);
            double bz = z + dz(seed, k + 600, R * 0.9F);
            VfxPrims.sprite(s, VfxSprite.BUBBLE, bx, gy + 0.1D + ph * 0.3D, bz, 0.15F + ph * 0.35F, 0.0F, st.accent,
                    a * bump(ph, 0.8F));
        }
        for (int k = 0; k < 3; k++) {
            float ang = seed * 0.3F + k * TAU / 3.0F;
            float t = clamp01((age - k * 6.0F) / 30.0F);
            FormPrims.mushroom(s, x + cos(ang) * R * 0.6F, gy, z + sin(ang) * R * 0.6F, 3.0F, 1.2F, t, age, st.core,
                    st.main, st.shadow, a * 0.8F, seed + k);
        }
    }

    private static void spirit(VfxSink s, ElementStyle st, double x, double gy, double z, float fx, float fz,
                               float age, float appear, float a, int seed) {
        FormPrims.wings(s, x - fx * 0.3D, gy + 1.4D, z - fz * 0.3D, fx, fz, 2.4F * appear, appear, age, st.main,
                st.accent, a);
        FormPrims.aurora(s, x, gy + 4.0D, z, -fz, fx, R * 1.6F, 2.2F * appear, age, st.main, st.accent, a * 0.7F);
        for (int k = 0; k < 14; k++) {
            float ph = (age / 26.0F + rand(seed, k, 111)) % 1.0F;
            double wx = x + dx(seed, k + 700, R) + sin(age * 0.1F + k) * 0.3D;
            double wz = z + dz(seed, k + 700, R);
            VfxPrims.sprite(s, VfxSprite.FLAME, wx, gy + ph * 4.0D, wz, 0.3F, 0.0F, st.accent, a * bump(ph, 0.3F));
        }
    }

    private static void arcane(VfxSink s, ElementStyle st, double x, double gy, double z, float age, float appear,
                               float a, int seed) {
        for (int k = 0; k < 3; k++) {
            float r = R * (0.9F - k * 0.25F) * appear;
            VfxPrims.rune(s, x, gy + 0.1D + k * 1.6D, z, r, age * (k % 2 == 0 ? 0.02F : -0.03F), st.main, st.accent,
                    a * (0.8F - k * 0.15F));
        }
        for (int k = 0; k < 10; k++) {
            float ang = age * 0.06F + k * TAU / 10.0F;
            VfxPrims.sprite(s, VfxSprite.STAR, x + cos(ang) * 3.0D, gy + 1.5D + sin(age * 0.15F + k) * 0.6D,
                    z + sin(ang) * 3.0D, 0.35F, ang, st.core, a);
        }
        floaters(s, VfxSprite.RUNE, st.accent, x, gy, z, age, a * 0.7F, seed, 8, 0.4F);
    }
}
