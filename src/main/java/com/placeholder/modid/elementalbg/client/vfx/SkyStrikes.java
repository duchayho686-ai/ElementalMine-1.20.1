package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.SpellShape;

import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOutCubic;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.*;

/**
 * 0.14.0: spells that strike from the sky first open a huge aura up at cloud height, covering the whole
 * area, and the strikes come down from it as thick, bright columns in the element's colors. Drawn on top of
 * each spell's own form. Pure Java like the rest of the painter.
 */
public final class SkyStrikes {
    /** A ray lands every this many ticks, and each one shines for {@link #RAY_LIFE} ticks. */
    private static final int RAY_EVERY = 4;
    private static final int RAY_LIFE = 9;

    private SkyStrikes() {
    }

    public static boolean isSky(SpellShape shape) {
        return switch (shape) {
            case METEOR_SHOWER, HOLY_RAIN, THUNDERSTORM, SUN_FALL, ORBITAL_STRIKE, METEOR_STORM, THUNDER_STRIKE,
                    GIANT_METEOR, THUNDER_GOD, SUPERSTORM, GRAVITY_METEOR, SKY_LANCES, SPECTRUM_CASCADE, CHAOS_RAIN,
                    ACID_DELUGE, HEAVEN_PILLAR, MISSILE_SALVO, ORBITAL_ARRAY, NUKE -> true;
            default -> false;
        };
    }

    /**
     * @param gy     ground height of the zone
     * @param skyY   aura height (cloud height, kept within reach of the ground)
     * @param points pseudo-random landing points of the zone (index = tick)
     */
    public static void paint(VfxSink s, ElementStyle st, double cx, double gy, double cz, double skyY, float radius,
                             float a, float life, int seed, VfxPainter.PointSource points, double[] tmp) {
        begin(st);
        float in = clamp01(a / 12.0F);
        float out = clamp01((life - a) / 12.0F);
        float alpha = easeOutCubic(in) * out;
        if (alpha <= 0.01F) {
            return;
        }
        float r = Math.max(14.0F, radius * 1.8F);
        int main = st.mainAt(a, 0);
        int acc = st.accentAt(a, 1);
        double y = skyY;
        // the aura: a glowing sheet, two counter-rotating rune circles and a ring of tinted clouds at the rim
        flat(s, VfxSprite.GLOW, cx, y, cz, r * 1.25F, 0.0F, main, alpha * 0.45F, ADD);
        shade(s, VfxSprite.GLOW, cx, y + 0.5D, cz, r * 0.9F, 0.0F, st.shadow, alpha * 0.25F);
        flat(s, VfxSprite.RUNE, cx, y - 0.3D, cz, r, a * 0.012F * (1.0F + st.spin), main, alpha * 0.9F, ADD);
        flat(s, VfxSprite.RUNE, cx, y - 0.6D, cz, r * 0.62F, -a * 0.02F, acc, alpha * 0.8F, ADD);
        ringH(s, cx, y - 0.4D, cz, r * 1.02F, acc, alpha);
        ringH(s, cx, y - 0.45D, cz, r * 0.7F * (0.92F + 0.08F * bump(clamp01((a % 20.0F) / 20.0F), 0.5F)), st.core,
                alpha * 0.8F);
        for (int k = 0; k < 14; k++) {
            float ang = k * 0.4488F + a * 0.004F;
            double px = cx + Math.cos(ang) * r * (0.95D + rand(seed, k, 1) * 0.15D);
            double pz = cz + Math.sin(ang) * r * (0.95D + rand(seed, k, 1) * 0.15D);
            shade(s, VfxSprite.CLOUD, px, y + rand(seed, k, 2) * 2.0D, pz, 5.0F + rand(seed, k, 3) * 3.0F, k,
                    st.dark ? st.shadow : 0xD8DCE6, alpha * 0.55F);
            glow(s, px, y - 0.5D, pz, 4.0F, main, alpha * 0.25F);
        }
        glow(s, cx, y - 1.0D, cz, r * 0.35F, st.core, alpha * 0.6F);
        // opening column: the aura announces itself with one huge pillar onto the centre
        float open = clamp01(a / 16.0F);
        if (open < 1.0F) {
            float f = 1.0F - open;
            hotBeam(s, cx, y, cz, cx, gy, cz, 0.9F * f + 0.2F, st.core, main, alpha * f);
            glow(s, cx, gy + 0.5D, cz, 5.0F * f, main, alpha * f);
        }
        // strikes: thick columns from the aura to the zone's landing points
        int now = (int) a;
        for (int k = now - RAY_LIFE + 1; k <= now; k++) {
            if (k < 8 || k % RAY_EVERY != 0) {
                continue;
            }
            float t = clamp01((a - k) / RAY_LIFE);
            float f = 1.0F - t;
            points.point(k, tmp);
            double px = tmp[0];
            double pz = tmp[2];
            if (Double.isNaN(px) || Double.isNaN(pz)) {
                continue;
            }
            double ground = Double.isNaN(tmp[1]) ? gy : Math.min(tmp[1], gy + 1.0D);
            int c = st.mainAt(a + k, k);
            double sx = px + (cx - px) * 0.25D;
            double sz = pz + (cz - pz) * 0.25D;
            float w = 0.55F * f + 0.12F;
            hotBeam(s, sx, y - 0.5D, sz, px, ground, pz, w, st.core, c, alpha * f);
            underBeam(s, sx, y - 0.5D, sz, px, ground, pz, w * 4.0F, c, alpha * 0.15F * f);
            glow(s, px, ground + 0.4D, pz, 3.2F * f + 0.5F, c, alpha * f);
            sprite(s, VfxSprite.FLARE, px, ground + 0.5D, pz, 3.5F * bump(t, 0.1F), k, st.core, alpha);
            ringH(s, px, ground + 0.06D, pz, 0.6F + 3.0F * easeOutCubic(t), acc, alpha * f);
            glow(s, sx, y - 0.8D, sz, 2.5F * f, c, alpha * 0.7F * f);
            if (st.lightning) {
                bolt(s, sx, y - 0.5D, sz, px, ground, pz, seed + k * 13, 0.12F, c, alpha * f);
            }
        }
    }

    /** Aura height: cloud height, kept between 40 and 140 blocks above the ground under the spell. */
    public static double auraHeight(double groundY, float cloudHeight) {
        double sky = Float.isNaN(cloudHeight) ? groundY + 60.0D : cloudHeight;
        return Math.max(groundY + 40.0D, Math.min(groundY + 140.0D, sky));
    }
}
