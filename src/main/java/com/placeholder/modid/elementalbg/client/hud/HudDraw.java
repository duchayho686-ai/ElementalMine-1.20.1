package com.placeholder.modid.elementalbg.client.hud;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.placeholder.modid.elementalbg.ElementalBG;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

/**
 * 0.22.0: small immediate-mode helpers for the combat HUD: float-precision coloured triangles (gradients, slanted
 * plates, the radial cooldown fan, the liquid mana surface) and tinted textures. Every call flushes the GUI batch
 * first so draw order is kept, and restores the shader colour and blend state it changed. Only vanilla
 * RenderSystem / Tesselator calls are used (same path as vanilla GUI drawing), so Embeddium and Oculus are fine.
 */
@OnlyIn(Dist.CLIENT)
public final class HudDraw {
    public static final ResourceLocation FRAME = tex("slot_frame");
    public static final ResourceLocation WELL = tex("slot_well");
    public static final ResourceLocation GEMS = tex("slot_gems");
    public static final ResourceLocation CREST = tex("slot_crest");
    public static final ResourceLocation GLOW = tex("glow");
    public static final ResourceLocation RING = tex("ring");

    private static BufferBuilder buffer;
    private static Matrix4f matrix;

    private HudDraw() {
    }

    private static ResourceLocation tex(String name) {
        return ElementalBG.id("textures/gui/hud/" + name + ".png");
    }

    // ------------------------------------------------------------------ coloured triangles

    /** Starts a batch of coloured triangles; {@code additive} uses SRC_ALPHA, ONE blending (glows). */
    public static void begin(GuiGraphics g, boolean additive) {
        g.flush();
        RenderSystem.enableBlend();
        // shapes are built in any winding: never back-face cull them
        RenderSystem.disableCull();
        if (additive) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        matrix = g.pose().last().pose();
        buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
    }

    public static void end() {
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        buffer = null;
    }

    public static void v(float x, float y, int argb) {
        buffer.vertex(matrix, x, y, 0.0F).color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255)
                .endVertex();
    }

    public static void tri(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2) {
        v(x0, y0, c0);
        v(x1, y1, c1);
        v(x2, y2, c2);
    }

    /** Quad with corners in order (two triangles), each corner with its own colour. */
    public static void quad(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2,
                            float x3, float y3, int c3) {
        tri(x0, y0, c0, x1, y1, c1, x2, y2, c2);
        tri(x0, y0, c0, x2, y2, c2, x3, y3, c3);
    }

    public static void rect(float x0, float y0, float x1, float y1, int argb) {
        quad(x0, y0, argb, x1, y0, argb, x1, y1, argb, x0, y1, argb);
    }

    public static void rectV(float x0, float y0, float x1, float y1, int top, int bottom) {
        quad(x0, y0, top, x1, y0, top, x1, y1, bottom, x0, y1, bottom);
    }

    public static void rectH(float x0, float y0, float x1, float y1, int left, int right) {
        quad(x0, y0, left, x1, y0, right, x1, y1, right, x0, y1, left);
    }

    /**
     * Radial "pie" covering the part of a square (centre cx, cy, half size h) from angle {@code from} to 1.0, angles
     * as fractions of a turn starting at 12 o'clock and running clockwise. The rays end on the square's edge, so the
     * overlay fills the slot instead of a circle.
     */
    public static void fanSquare(float cx, float cy, float h, float from, int argb) {
        from = Math.max(0.0F, Math.min(1.0F, from));
        if (from >= 1.0F) {
            return;
        }
        int steps = Math.max(2, (int) Math.ceil((1.0F - from) * 48.0F));
        float px = 0.0F;
        float py = 0.0F;
        for (int i = 0; i <= steps; i++) {
            float t = from + (1.0F - from) * i / steps;
            double ang = t * Math.PI * 2.0D;
            float dx = (float) Math.sin(ang);
            float dy = (float) -Math.cos(ang);
            float k = h / Math.max(Math.abs(dx), Math.abs(dy));
            float x = cx + dx * k;
            float y = cy + dy * k;
            if (i > 0) {
                tri(cx, cy, argb, px, py, argb, x, y, argb);
            }
            px = x;
            py = y;
        }
    }

    /** Point where the ray at {@code t} (fraction of a turn, clockwise from 12 o'clock) leaves the square. */
    public static float[] squareEdge(float cx, float cy, float h, float t) {
        double ang = t * Math.PI * 2.0D;
        float dx = (float) Math.sin(ang);
        float dy = (float) -Math.cos(ang);
        float k = h / Math.max(Math.abs(dx), Math.abs(dy));
        return new float[]{cx + dx * k, cy + dy * k};
    }

    /** Thick line as a quad, colour fading from a to b. */
    public static void line(float x0, float y0, float x1, float y1, float width, int a, int b) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1.0E-4F) {
            return;
        }
        float nx = -dy / len * width * 0.5F;
        float ny = dx / len * width * 0.5F;
        quad(x0 + nx, y0 + ny, a, x1 + nx, y1 + ny, b, x1 - nx, y1 - ny, b, x0 - nx, y0 - ny, a);
    }

    // ------------------------------------------------------------------ textures

    /** Draws a whole texture stretched to (x, y, w, h), tinted with argb, with linear filtering. */
    public static void texture(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, int argb,
                               boolean additive) {
        g.flush();
        Minecraft.getInstance().getTextureManager().getTexture(tex).setFilter(true, false);
        RenderSystem.enableBlend();
        if (additive) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.setShaderColor(((argb >> 16) & 255) / 255.0F, ((argb >> 8) & 255) / 255.0F, (argb & 255) / 255.0F,
                ((argb >>> 24) & 255) / 255.0F);
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        bb.vertex(m, x, y, 0.0F).uv(0.0F, 0.0F).endVertex();
        bb.vertex(m, x, y + h, 0.0F).uv(0.0F, 1.0F).endVertex();
        bb.vertex(m, x + w, y + h, 0.0F).uv(1.0F, 1.0F).endVertex();
        bb.vertex(m, x + w, y, 0.0F).uv(1.0F, 0.0F).endVertex();
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
    }

    // ------------------------------------------------------------------ colours

    public static int argb(int rgb, float alpha) {
        return (Math.max(0, Math.min(255, Math.round(alpha * 255.0F))) << 24) | (rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int gg = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (r << 16) | (gg << 8) | bl;
    }

    public static int withAlpha(int argb, float mul) {
        int a = (int) (((argb >>> 24) & 255) * Math.max(0.0F, Math.min(1.0F, mul)));
        return (a << 24) | (argb & 0xFFFFFF);
    }
}
