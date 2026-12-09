package com.placeholder.modid.elementalbg.client.vfx;

import static com.placeholder.modid.elementalbg.client.vfx.VfxMath.rand;
import static com.placeholder.modid.elementalbg.client.vfx.VfxPrims.*;

/**
 * 0.14.0: the trail a held movement skill leaves behind the caster. The path is a short history of the
 * caster's positions (newest first); the look comes from the element's style, so every element reads
 * differently: lightning arcs between the points, dark elements leave smoke, water / sound ripples, light
 * elements throw rays, rainbow elements shift color, time elements drop clock faces, and every element sheds
 * its own motif sprites (flames, leaves, snowflakes, feathers...). Pure Java like the rest of the painter.
 */
public final class ChannelTrail {
    private ChannelTrail() {
    }

    /**
     * @param h      history xyz, newest first, {@code n} points
     * @param skip   leading points left out (first person: keeps the ribbon out of the camera)
     * @param alpha  overall fade (1 while held, falls to 0 after the end)
     * @param ride   gravity block ride: a pale violet haze hangs under the rider
     */
    public static void paint(VfxSink s, ElementStyle st, double[] h, int n, double hx, double hy, double hz, float a,
                             float alpha, int seed, int skip, boolean ride, double cx, double cy, double cz) {
        if (n < 2 || alpha <= 0.01F) {
            return;
        }
        begin(st);
        double px = hx;
        double py = hy;
        double pz = hz;
        for (int i = 0; i < n; i++) {
            double x = h[i * 3];
            double y = h[i * 3 + 1];
            double z = h[i * 3 + 2];
            float u = (i + 1.0F) / n;
            // the ribbon grows out of the body instead of wrapping it, and thins out right in front of the camera
            double cd = (x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz);
            float near = (float) Math.min(1.0D, Math.max(0.0D, (Math.sqrt(cd) - 1.5D) / 3.0D));
            float w = (1.0F - u) * Math.min(1.0F, 0.2F + i * 0.2F) * near;
            int main = st.mainAt(a + i * 2.0F, i);
            int acc = st.accentAt(a + i * 2.0F, i + 1);
            if (i >= skip) {
                double gap = (x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz);
                if (gap > 36.0D) {
                    // a teleport step: one bright streak instead of a ribbon
                    hotBeam(s, px, py, pz, x, y, z, 0.1F * w + 0.04F, st.core, main, alpha * w);
                } else {
                    streak(s, px, py, pz, x, y, z, 1.1F * w + 0.15F, 0.9F * w + 0.1F, main, alpha * 0.55F * w);
                    streak(s, px, py, pz, x, y, z, 0.35F * w + 0.05F, 0.25F * w, st.core, alpha * 0.8F * w);
                }
                if ((i & 1) == 0) {
                    glow(s, x, y, z, 0.35F + 0.4F * w, main, alpha * 0.35F * w);
                    float r = rand(seed, i, 3);
                    double ox = (rand(seed, i, 4) - 0.5F) * 0.8F * (1.0F + u);
                    double oy = (rand(seed, i, 5) - 0.5F) * 0.8F * (1.0F + u) + u * 0.3F;
                    double oz = (rand(seed, i, 6) - 0.5F) * 0.8F * (1.0F + u);
                    sprite(s, (i & 2) == 0 ? st.motif : st.motif2, x + ox, y + oy, z + oz, 0.22F + 0.2F * w,
                            r * 6.0F + a * 0.12F * st.spin, acc, alpha * 0.85F * w);
                }
                if (st.lightning && i + 3 < n && (i % 3) == 0) {
                    bolt(s, x, y, z, h[(i + 3) * 3], h[(i + 3) * 3 + 1], h[(i + 3) * 3 + 2], seed + i * 31 + (int) (a / 2.0F),
                            0.05F, main, alpha * w);
                }
                if ((st.dark || st.smoke) && (i % 3) == 1) {
                    shade(s, VfxSprite.SMOKE, x, y + u * 0.4D, z, 0.4F + u * 0.6F, i + a * 0.04F, st.shadow,
                            alpha * 0.3F * w);
                }
                if (st.waves && (i % 4) == 2) {
                    float dx = (float) (px - x);
                    float dy = (float) (py - y);
                    float dz = (float) (pz - z);
                    float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (len > 1.0E-3F) {
                        ringN(s, x, y, z, dx / len, dy / len, dz / len, 0.5F + u * 1.4F, a * 0.05F, acc, alpha * 0.6F * w);
                    }
                }
                if (st.rays && (i % 4) == 0) {
                    sprite(s, VfxSprite.FLARE, x, y, z, 0.9F * w + 0.2F, a * 0.08F + i, st.core, alpha * 0.6F * w);
                }
                if (st.clock && (i % 5) == 0) {
                    sprite(s, VfxSprite.CLOCK, x, y + 0.2D, z, 0.45F * w + 0.15F, -a * 0.06F, acc, alpha * 0.7F * w);
                }
                if (ride && (i % 2) == 0) {
                    // the lifted block's ghost: a violet haze trailing under the rider
                    shade(s, VfxSprite.GLOW, x, y - 1.0D, z, 0.9F + 0.6F * u, 0.0F, main, alpha * 0.35F * w);
                    sprite(s, VfxSprite.SOLID, x, y - 1.0D - u * 0.6D, z, 0.18F * w + 0.06F, a * 0.1F + i, acc,
                            alpha * 0.5F * w);
                }
            }
            px = x;
            py = y;
            pz = z;
        }
        if (skip == 0) {
            glow(s, hx, hy, hz, 0.45F, st.mainAt(a, 0), alpha * 0.35F);
        }
        if (ride) {
            glow(s, hx, hy - 1.0D, hz, 1.4F, st.mainAt(a, 0), alpha * 0.55F);
            // 0.27.0: a small summoning circle under the lifted block
            GravityForms.circle(s, hx, hy - 1.45D, hz, 1.0F + 0.15F * (float) Math.sin(a * 0.3F), a, alpha * 0.8F, false);
        }
    }
}
