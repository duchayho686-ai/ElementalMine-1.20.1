package com.placeholder.modid.elementalbg.client.vfx;

import com.placeholder.modid.elementalbg.spell.ElementNature;

import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.bump;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.clamp01;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.cos;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.easeOut;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.sin;
import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.srand;

/**
 * 0.22.0: small combat-mode flair: the element slash drawn on melee attacks, and grass fire cells.
 */
public final class FlairPainter {
    public static final int SLASH_LIFE = 9;

    private FlairPainter() {
    }

    // ================================================================== slash

    /**
     * A crescent swept in front of the attacker, alternating diagonal by swing number; the trail colours and the
     * sprites strewn along it follow the element nature.
     */
    public static void slash(VfxSink s, ElementStyle st, ElementNature n, double x, double y, double z, float lx,
                             float ly, float lz, float age, int swing, int seed) {
        VfxPrims.begin(st);
        float t = age / SLASH_LIFE;
        if (t >= 1.0F) {
            return;
        }
        // basis: forward f, right r, up u
        float fl = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        if (fl < 1.0E-4F) {
            return;
        }
        float fx = lx / fl;
        float fy = ly / fl;
        float fz = lz / fl;
        float rx = -fz;
        float rz = fx;
        float rl = (float) Math.sqrt(rx * rx + rz * rz);
        if (rl < 1.0E-4F) {
            rx = 1.0F;
            rz = 0.0F;
            rl = 1.0F;
        }
        rx /= rl;
        rz /= rl;
        float ux = -rz * fy;
        float uy = rz * fx - rx * fz;
        float uz = rx * fy;
        float tilt = (swing & 1) == 0 ? 0.55F : -0.55F;
        if ((swing % 3) == 2) {
            tilt = 0.05F;
        }
        float ct = cos(tilt);
        float stl = sin(tilt);
        // the side axis of the crescent, tilted between right and up
        float ax = rx * ct + ux * stl;
        float ay = uy * stl;
        float az = rz * ct + uz * stl;
        float dir = (swing & 2) == 0 ? 1.0F : -1.0F;
        float radius = 1.7F + style(n) * 0.2F;
        float head = -1.25F + 2.9F * easeOut(clamp01(t * 1.6F));
        float trail = 1.5F;
        float fade = 1.0F - clamp01((t - 0.45F) / 0.55F);
        int segs = 14;
        int sprite = NaturePainter.sprite(n);
        double ox = Double.NaN;
        double oy = 0.0D;
        double oz = 0.0D;
        double ix = 0.0D;
        double iy = 0.0D;
        double iz = 0.0D;
        for (int k = 0; k <= segs; k++) {
            float th = head - trail * k / segs;
            if (th < -1.25F) {
                break;
            }
            float c = cos(th);
            float sn = sin(th) * dir;
            double ex = fx * c * 0.75F + ax * sn;
            double ey = fy * c * 0.75F + ay * sn;
            double ez = fz * c * 0.75F + az * sn;
            // the blade is widest just behind its head and thins out along the trail
            float w = 1.0F - k / (float) segs;
            float inner = radius * (1.0F - 0.28F * w - 0.04F);
            double qx = x + ex * radius;
            double qy = y + ey * radius;
            double qz = z + ez * radius;
            double jx = x + ex * inner;
            double jy = y + ey * inner;
            double jz = z + ez * inner;
            if (!Double.isNaN(ox)) {
                float al = fade * (0.25F + 0.75F * w);
                s.quad(VfxSprite.SOLID, ox, oy, oz, qx, qy, qz, jx, jy, jz, ix, iy, iz,
                        VfxColor.argb(al * 0.38F, st.main), VfxPrims.ALPHA);
                s.quad(VfxSprite.SOLID, ox, oy, oz, qx, qy, qz, jx, jy, jz, ix, iy, iz,
                        VfxColor.argb(al * 0.22F, st.accent), VfxPrims.ADD);
                // bright cutting edge on the outside
                VfxPrims.beam(s, ox, oy, oz, qx, qy, qz, 0.07F * w + 0.02F, k < 4 ? st.core : st.accent, al);
            }
            if (k >= 3 && (k & 3) == 3) {
                float sp = rand(seed, k, 3);
                VfxPrims.sprite(s, sprite, qx + srand(seed, k, 4) * 0.2D, qy + srand(seed, k, 5) * 0.2D + t * 0.4D,
                        qz + srand(seed, k, 6) * 0.2D, 0.09F + sp * 0.06F, sp * 6.0F, st.accent, fade * 0.8F);
            }
            ox = qx;
            oy = qy;
            oz = qz;
            ix = jx;
            iy = jy;
            iz = jz;
        }
        if (t < 0.4F) {
            VfxPrims.glow(s, x + fx * radius * 0.8F, y + fy * radius * 0.8F, z + fz * radius * 0.8F, 1.0F, st.main,
                    (0.4F - t) * 1.5F);
        }
    }

    /** Small per-nature size tweak (heavy elements swing wider). */
    private static float style(ElementNature n) {
        return switch (n) {
            case STONE, MAGMA, VOID -> 1.0F;
            case GALE, THUNDER, SPIRIT -> -0.5F;
            default -> 0.0F;
        };
    }

    // ================================================================== grass fire

    /** Same front as the server's fire (it ignites what stands inside it). */
    public static float fireFront(float t, float radius) {
        return radius * clamp01(0.15F + t / 45.0F);
    }

    /**
     * Grass fire: every scanned grass cell (x, y, z triples, y = top of the grass block) catches fire when the front
     * reaches it, burns and leaves a dark scorch; everything fades at the end of the fire.
     */
    public static void grassFire(VfxSink s, ElementStyle st, double cx, double cy, double cz, double[] cells, int cellN,
                                 float radius, float age, int life, int seed) {
        VfxPrims.begin(st);
        float front = fireFront(age, radius);
        float end = 1.0F - clamp01((age - (life - 20)) / 20.0F);
        if (end <= 0.0F) {
            return;
        }
        for (int i = 0; i < cellN; i++) {
            double x = cells[i * 3];
            double y = cells[i * 3 + 1];
            double z = cells[i * 3 + 2];
            double dx = x - cx;
            double dz = z - cz;
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d > front) {
                continue;
            }
            // time since this cell caught (inverse of the front)
            float lit = age - Math.max(0.0F, (d / Math.max(0.1F, radius) - 0.15F) * 45.0F);
            float burn = clamp01(lit / 6.0F) * end;
            float flicker = 0.8F + 0.2F * sin(age * 0.9F + i * 1.7F);
            VfxPrims.flat(s, VfxSprite.CRACK, x, y + 0.02D, z, 0.75F, i, 0x1A1410, burn * 0.7F, VfxPrims.ALPHA);
            float strong = bump(clamp01(lit / 60.0F), 0.15F);
            for (int k = 0; k < 2; k++) {
                float ph = (age / 10.0F + rand(seed, i * 2 + k, 1)) % 1.0F;
                float h = ph * (0.5F + strong * 0.6F);
                float size = (0.45F + strong * 0.35F) * (1.0F - ph * 0.5F);
                int c = VfxColor.lerpRgb(st.main, st.accent, ph);
                VfxPrims.sprite(s, VfxSprite.FLAME, x + srand(seed, i, 2 + k) * 0.3D, y + 0.3D + h,
                        z + srand(seed, i, 4 + k) * 0.3D, size, srand(seed, i, 6) * 0.3F, c,
                        burn * flicker * (0.3F + 0.7F * strong) * bump(ph, 0.25F));
            }
            if ((i & 3) == 0) {
                float ph = (age / 24.0F + rand(seed, i, 7)) % 1.0F;
                VfxPrims.shade(s, VfxSprite.SMOKE, x, y + 0.8D + ph * 2.2D, z, 0.5F + ph * 0.6F, ph, 0x2E2A28,
                        burn * 0.35F * (1.0F - ph));
            }
        }
        // the moving edge of the fire
        if (front < radius) {
            VfxPrims.ringH(s, cx, cy + 0.1D, cz, front, st.accent,
                    0.6F * end);
        }
    }
}
