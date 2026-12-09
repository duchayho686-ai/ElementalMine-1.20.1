package com.placeholder.modid.elementalbg.client.gui;

import com.placeholder.modid.elementalbg.client.hud.HudDraw;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 0.23.0 drawing kit of the K menu: chamfered panels and cards, gradient buttons, rings, discs, the radar polygon
 * and small tab icons. Everything is built from coloured triangles through {@link HudDraw}, one batch per call, so
 * text drawn in between keeps its order.
 */
@OnlyIn(Dist.CLIENT)
public final class UiKit {
    public static final int GOLD = 0xFFE8C870;
    public static final int GOLD_DARK = 0xFF8C6828;
    public static final int INK = 0xFF0E0C16;
    public static final int FRAME = 0xFA181522;
    public static final int CARD = 0xFF1E1B2C;
    public static final int CARD_HOVER = 0xFF28243A;
    public static final int LINE = 0xFF3E3854;
    public static final int TEXT = 0xFFECEAF4;
    public static final int MUTED = 0xFF9692AA;
    public static final int GREEN = 0xFF7CFFB0;
    public static final int RED = 0xFFFF5C5C;

    private UiKit() {
    }

    // ------------------------------------------------------------------ shapes

    /** Octagon with cut corners of size k, filled with a vertical gradient (top to bottom colour). */
    public static void chamfer(GuiGraphics g, float x0, float y0, float x1, float y1, float k, int top, int bottom) {
        if (x1 <= x0 || y1 <= y0) {
            return;
        }
        k = Math.min(k, Math.min(x1 - x0, y1 - y0) / 2.0F);
        float[] xs = {x0 + k, x1 - k, x1, x1, x1 - k, x0 + k, x0, x0};
        float[] ys = {y0, y0, y0 + k, y1 - k, y1, y1, y1 - k, y0 + k};
        float cx = (x0 + x1) / 2.0F;
        float cy = (y0 + y1) / 2.0F;
        int cc = lerp(top, bottom, 0.5F);
        HudDraw.begin(g, false);
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) % 8;
            HudDraw.tri(cx, cy, cc, xs[i], ys[i], lerp(top, bottom, (ys[i] - y0) / (y1 - y0)), xs[j], ys[j],
                    lerp(top, bottom, (ys[j] - y0) / (y1 - y0)));
        }
        HudDraw.end();
    }

    public static void chamfer(GuiGraphics g, float x0, float y0, float x1, float y1, float k, int argb) {
        chamfer(g, x0, y0, x1, y1, k, argb, argb);
    }

    /** Card: 1 px edge colour then a filled body. */
    public static void card(GuiGraphics g, float x0, float y0, float x1, float y1, float k, int body, int edge) {
        chamfer(g, x0, y0, x1, y1, k, edge);
        chamfer(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, Math.max(0.5F, k - 0.5F), body);
    }

    /** Soft additive glow around a box (a few widening translucent shells). */
    public static void glow(GuiGraphics g, float x0, float y0, float x1, float y1, float k, int rgb, float alpha) {
        HudDraw.begin(g, true);
        for (int i = 3; i >= 1; i--) {
            float e = i * 1.2F;
            int c = HudDraw.argb(rgb, alpha * (0.22F / i));
            octagonFan(x0 - e, y0 - e, x1 + e, y1 + e, k + e * 0.5F, c);
        }
        HudDraw.end();
    }

    private static void octagonFan(float x0, float y0, float x1, float y1, float k, int c) {
        float[] xs = {x0 + k, x1 - k, x1, x1, x1 - k, x0 + k, x0, x0};
        float[] ys = {y0, y0, y0 + k, y1 - k, y1, y1, y1 - k, y0 + k};
        float cx = (x0 + x1) / 2.0F;
        float cy = (y0 + y1) / 2.0F;
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) % 8;
            HudDraw.tri(cx, cy, c, xs[i], ys[i], c, xs[j], ys[j], c);
        }
    }

    public static void rect(GuiGraphics g, float x0, float y0, float x1, float y1, int argb) {
        HudDraw.begin(g, false);
        HudDraw.rect(x0, y0, x1, y1, argb);
        HudDraw.end();
    }

    public static void rectH(GuiGraphics g, float x0, float y0, float x1, float y1, int left, int right) {
        HudDraw.begin(g, false);
        HudDraw.rectH(x0, y0, x1, y1, left, right);
        HudDraw.end();
    }

    public static void rectV(GuiGraphics g, float x0, float y0, float x1, float y1, int top, int bottom) {
        HudDraw.begin(g, false);
        HudDraw.rectV(x0, y0, x1, y1, top, bottom);
        HudDraw.end();
    }

    public static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float w, int argb) {
        HudDraw.begin(g, false);
        HudDraw.line(x0, y0, x1, y1, w, argb, argb);
        HudDraw.end();
    }

    public static void disc(GuiGraphics g, float cx, float cy, float r, int argb) {
        ring(g, cx, cy, r, 0.0F, 0.0F, 1.0F, argb);
    }

    /**
     * Ring between radius {@code r} and {@code r - thick} (thick 0 or less fills a disc), from turn fraction
     * {@code from} to {@code to}, clockwise from 12 o'clock.
     */
    public static void ring(GuiGraphics g, float cx, float cy, float r, float thick, float from, float to, int argb) {
        if (to <= from) {
            return;
        }
        float ri = thick <= 0.0F ? 0.0F : Math.max(0.0F, r - thick);
        int steps = Math.max(3, (int) Math.ceil((to - from) * Math.max(16.0F, r * 3.0F)));
        HudDraw.begin(g, false);
        float pox = 0;
        float poy = 0;
        float pix = 0;
        float piy = 0;
        for (int i = 0; i <= steps; i++) {
            double a = (from + (to - from) * i / (double) steps) * Math.PI * 2.0D;
            float sx = (float) Math.sin(a);
            float sy = (float) -Math.cos(a);
            float ox = cx + sx * r;
            float oy = cy + sy * r;
            float ix = cx + sx * ri;
            float iy = cy + sy * ri;
            if (i > 0) {
                HudDraw.quad(pox, poy, argb, ox, oy, argb, ix, iy, argb, pix, piy, argb);
            }
            pox = ox;
            poy = oy;
            pix = ix;
            piy = iy;
        }
        HudDraw.end();
    }

    /** Filled polygon around a centre that sees every corner (radar charts). */
    public static void starPoly(GuiGraphics g, float cx, float cy, float[] xs, float[] ys, int centre, int edge) {
        HudDraw.begin(g, false);
        for (int i = 0; i < xs.length; i++) {
            int j = (i + 1) % xs.length;
            HudDraw.tri(cx, cy, centre, xs[i], ys[i], edge, xs[j], ys[j], edge);
        }
        HudDraw.end();
    }

    public static void outline(GuiGraphics g, float[] xs, float[] ys, float w, int argb) {
        HudDraw.begin(g, false);
        for (int i = 0; i < xs.length; i++) {
            int j = (i + 1) % xs.length;
            HudDraw.line(xs[i], ys[i], xs[j], ys[j], w, argb, argb);
        }
        HudDraw.end();
    }

    /** Dashed rectangle outline (drag target). */
    public static void dashed(GuiGraphics g, float x0, float y0, float x1, float y1, int argb, float phase) {
        HudDraw.begin(g, false);
        float dash = 3.0F;
        float gap = 2.0F;
        for (float x = x0 - phase % (dash + gap); x < x1; x += dash + gap) {
            float a = Math.max(x0, x);
            float b = Math.min(x1, x + dash);
            if (b > a) {
                HudDraw.rect(a, y0, b, y0 + 0.75F, argb);
                HudDraw.rect(a, y1 - 0.75F, b, y1, argb);
            }
        }
        for (float y = y0 - phase % (dash + gap); y < y1; y += dash + gap) {
            float a = Math.max(y0, y);
            float b = Math.min(y1, y + dash);
            if (b > a) {
                HudDraw.rect(x0, a, x0 + 0.75F, b, argb);
                HudDraw.rect(x1 - 0.75F, a, x1, b, argb);
            }
        }
        HudDraw.end();
    }

    /** Progress bar with a light head. */
    public static void bar(GuiGraphics g, float x, float y, float w, float h, float frac, int color) {
        frac = Math.max(0.0F, Math.min(1.0F, frac));
        HudDraw.begin(g, false);
        HudDraw.rect(x, y, x + w, y + h, 0xFF0E0C16);
        if (frac > 0.0F) {
            HudDraw.rectV(x, y, x + w * frac, y + h, lerp(color, 0xFFFFFFFF, 0.3F), color);
            HudDraw.rect(Math.max(x, x + w * frac - 1), y, x + w * frac, y + h, 0xA0FFFFFF);
        }
        HudDraw.end();
    }

    /** Click ripple: expanding ring and six sparks, {@code t} 0..1. */
    public static void ripple(GuiGraphics g, float cx, float cy, float t, float size, int rgb) {
        if (t <= 0.0F || t >= 1.0F) {
            return;
        }
        float e = 1.0F - (1.0F - t) * (1.0F - t);
        float r = 3.0F + size * e;
        float a = 1.0F - t;
        HudDraw.begin(g, true);
        int c = HudDraw.argb(rgb, 0.85F * a);
        int steps = 28;
        for (int i = 0; i < steps; i++) {
            double a0 = i * Math.PI * 2.0D / steps;
            double a1 = (i + 1) * Math.PI * 2.0D / steps;
            HudDraw.quad(cx + (float) Math.sin(a0) * r, cy - (float) Math.cos(a0) * r, c,
                    cx + (float) Math.sin(a1) * r, cy - (float) Math.cos(a1) * r, c,
                    cx + (float) Math.sin(a1) * (r - 1.2F), cy - (float) Math.cos(a1) * (r - 1.2F), c,
                    cx + (float) Math.sin(a0) * (r - 1.2F), cy - (float) Math.cos(a0) * (r - 1.2F), c);
        }
        int inner = HudDraw.argb(rgb, 0.25F * a);
        for (int i = 0; i < steps; i++) {
            double a0 = i * Math.PI * 2.0D / steps;
            double a1 = (i + 1) * Math.PI * 2.0D / steps;
            float rr = r * 0.55F;
            HudDraw.tri(cx, cy, inner, cx + (float) Math.sin(a0) * rr, cy - (float) Math.cos(a0) * rr, 0,
                    cx + (float) Math.sin(a1) * rr, cy - (float) Math.cos(a1) * rr, 0);
        }
        int s = HudDraw.argb(rgb, a);
        for (int i = 0; i < 6; i++) {
            double ang = i * Math.PI / 3.0D + 0.4D;
            float px = cx + (float) Math.cos(ang) * r * 1.25F;
            float py = cy + (float) Math.sin(ang) * r * 1.25F;
            HudDraw.quad(px, py - 1.6F, s, px + 0.6F, py, s, px, py + 1.6F, s, px - 0.6F, py, s);
        }
        HudDraw.end();
    }

    /** On/off switch 20x10. */
    public static void toggle(GuiGraphics g, float x, float y, boolean on, float knobT) {
        chamfer(g, x, y, x + 20, y + 10, 5, on ? 0xFF6ED28C : 0xFF46425A);
        chamfer(g, x + 1, y + 1, x + 19, y + 9, 4.5F, on ? 0xFF2E7848 : 0xFF242230);
        float kx = x + 1 + 10 * knobT;
        disc(g, kx + 4, y + 5, 4, 0xFFFAFAFF);
    }

    // ------------------------------------------------------------------ text

    public static void text(GuiGraphics g, Font font, Component c, float x, float y, int color, boolean shadow, float scale) {
        if (scale == 1.0F) {
            g.drawString(font, c, Math.round(x), Math.round(y), color, shadow);
            return;
        }
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.drawString(font, c, 0, 0, color, shadow);
        g.pose().popPose();
    }

    public static void text(GuiGraphics g, Font font, String s, float x, float y, int color, boolean shadow, float scale) {
        text(g, font, Component.literal(s), x, y, color, shadow, scale);
    }

    /** Text shrunk (never grown) to fit maxW, kept vertically centred on its line. */
    public static void fit(GuiGraphics g, Font font, Component c, float x, float y, float maxW, int color, boolean shadow) {
        float s = Math.min(1.0F, maxW / Math.max(1.0F, font.width(c)));
        text(g, font, c, x, y + (1.0F - s) * 4.0F, color, shadow, s);
    }

    public static void centered(GuiGraphics g, Font font, Component c, float cx, float y, int color, boolean shadow) {
        g.drawString(font, c, Math.round(cx - font.width(c) / 2.0F), Math.round(y), color, shadow);
    }

    public static void right(GuiGraphics g, Font font, Component c, float rx, float y, int color, boolean shadow) {
        g.drawString(font, c, Math.round(rx - font.width(c)), Math.round(y), color, shadow);
    }

    // ------------------------------------------------------------------ tab icons

    /** Tiny 9x9 icons of the five tabs. */
    public static void tabIcon(GuiGraphics g, int kind, float x, float y, int color) {
        HudDraw.begin(g, false);
        switch (kind) {
            case 0 -> { // diamond
                HudDraw.quad(x + 4.5F, y, color, x + 9, y + 4.5F, color, x + 4.5F, y + 9, color, x, y + 4.5F, color);
                HudDraw.quad(x + 4.5F, y + 2.5F, INK, x + 6.5F, y + 4.5F, INK, x + 4.5F, y + 6.5F, INK, x + 2.5F, y + 4.5F, INK);
            }
            case 1 -> { // bars
                HudDraw.rect(x, y + 5, x + 2, y + 9, color);
                HudDraw.rect(x + 3.5F, y + 2, x + 5.5F, y + 9, color);
                HudDraw.rect(x + 7, y, x + 9, y + 9, color);
            }
            case 2 -> { // star
                float cx = x + 4.5F;
                float cy = y + 4.8F;
                for (int i = 0; i < 5; i++) {
                    double a0 = -Math.PI / 2 + i * 2 * Math.PI / 5;
                    double am = a0 + Math.PI / 5;
                    double a1 = a0 + 2 * Math.PI / 5;
                    float ox = cx + (float) Math.cos(a0) * 4.7F;
                    float oy = cy + (float) Math.sin(a0) * 4.7F;
                    float mx = cx + (float) Math.cos(am) * 2.0F;
                    float my = cy + (float) Math.sin(am) * 2.0F;
                    float px = cx + (float) Math.cos(a0 - Math.PI / 5) * 2.0F;
                    float py = cy + (float) Math.sin(a0 - Math.PI / 5) * 2.0F;
                    HudDraw.tri(cx, cy, color, px, py, color, ox, oy, color);
                    HudDraw.tri(cx, cy, color, ox, oy, color, mx, my, color);
                    HudDraw.tri(cx, cy, color, mx, my, color, cx + (float) Math.cos(a1) * 2.0F,
                            cy + (float) Math.sin(a1) * 2.0F, color);
                }
            }
            case 3 -> { // open book
                HudDraw.rect(x, y + 1, x + 4, y + 8, color);
                HudDraw.rect(x + 5, y + 1, x + 9, y + 8, color);
                HudDraw.rect(x + 1, y + 3, x + 3, y + 3.6F, INK);
                HudDraw.rect(x + 6, y + 3, x + 8, y + 3.6F, INK);
                HudDraw.rect(x + 1, y + 5, x + 3, y + 5.6F, INK);
                HudDraw.rect(x + 6, y + 5, x + 8, y + 5.6F, INK);
            }
            default -> { // gear
                float cx = x + 4.5F;
                float cy = y + 4.5F;
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    float tx = cx + (float) Math.cos(a) * 4.4F;
                    float ty = cy + (float) Math.sin(a) * 4.4F;
                    HudDraw.rect(tx - 1.1F, ty - 1.1F, tx + 1.1F, ty + 1.1F, color);
                }
                int steps = 16;
                for (int i = 0; i < steps; i++) {
                    double a0 = i * Math.PI * 2 / steps;
                    double a1 = (i + 1) * Math.PI * 2 / steps;
                    HudDraw.quad(cx + (float) Math.cos(a0) * 3.6F, cy + (float) Math.sin(a0) * 3.6F, color,
                            cx + (float) Math.cos(a1) * 3.6F, cy + (float) Math.sin(a1) * 3.6F, color,
                            cx + (float) Math.cos(a1) * 1.4F, cy + (float) Math.sin(a1) * 1.4F, color,
                            cx + (float) Math.cos(a0) * 1.4F, cy + (float) Math.sin(a0) * 1.4F, color);
                }
            }
        }
        HudDraw.end();
    }

    // ------------------------------------------------------------------ colours

    /** ARGB lerp, alpha included. */
    public static int lerp(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int aa = (int) (((a >>> 24) & 255) + (((b >>> 24) & 255) - ((a >>> 24) & 255)) * t);
        return (aa << 24) | HudDraw.mix(a, b, t);
    }

    public static float ease(float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        return 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    }
}
