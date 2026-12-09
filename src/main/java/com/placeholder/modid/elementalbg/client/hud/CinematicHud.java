package com.placeholder.modid.elementalbg.client.hud;

import com.placeholder.modid.elementalbg.client.ElementalBGClientConfig;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.spell.Spell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 0.22.0 cinematic layer over the whole screen:
 * <ul>
 *   <li>a brief darkening when an Ultimate or Ultra starts (strong for the caster, light for players nearby);</li>
 *   <li>the Ultra banner: a slanted strip in the element's colours with an "ULTRA ULTIMATE" tag, the skill name, the
 *   element and player name, and the caster's face in a card on the right. It slides in, holds and fades.</li>
 * </ul>
 * Counted in client ticks. Nothing is allocated per frame except the two short strings of an active banner.
 */
@OnlyIn(Dist.CLIENT)
public final class CinematicHud {
    private static final int BANNER_TICKS = 58;
    private static final int TAG_COLOR = 0xFF8C1E;

    private static int ticks;
    private static int dimStart = -1000;
    private static int dimLength = 1;
    private static float dimStrength;
    private static int bannerStart = -1000;
    private static Component bannerName;
    private static Component bannerSub;
    private static Element bannerElement;
    private static ResourceLocation bannerSkin;

    private CinematicHud() {
    }

    public static void tick() {
        ticks++;
    }

    public static void clear() {
        dimStart = -1000;
        bannerStart = -1000;
        bannerName = null;
        bannerSub = null;
        bannerElement = null;
        bannerSkin = null;
    }

    /** Screen darkening of {@code strength} (0-1 alpha of black at its peak) for {@code length} ticks. */
    public static void dim(float strength, int length) {
        if (!ElementalBGClientConfig.get(ElementalBGClientConfig.ULTIMATE_DIM, true)) {
            return;
        }
        float current = currentDim(0.0F);
        if (strength < current) {
            return;
        }
        dimStart = ticks;
        dimLength = Math.max(4, length);
        dimStrength = strength;
    }

    public static void ultraBanner(Spell spell, AbstractClientPlayer caster) {
        if (!ElementalBGClientConfig.get(ElementalBGClientConfig.ULTRA_BANNER, true) || spell == null || caster == null) {
            return;
        }
        bannerStart = ticks;
        bannerName = spell.getDisplayName();
        bannerSub = Component.empty().append(spell.getElement().getDisplayName()).append("  ·  ")
                .append(caster.getName());
        bannerElement = spell.getElement();
        bannerSkin = caster.getSkinTextureLocation();
    }

    private static float currentDim(float pt) {
        float t = (ticks - dimStart + pt) / dimLength;
        if (t < 0.0F || t >= 1.0F) {
            return 0.0F;
        }
        float in = 0.18F;
        return dimStrength * (t < in ? t / in : 1.0F - (t - in) / (1.0F - in));
    }

    public static void render(GuiGraphics g, float pt, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) {
            return;
        }
        float d = currentDim(pt);
        if (d > 0.005F) {
            HudDraw.begin(g, false);
            HudDraw.rect(0, 0, width, height, HudDraw.argb(0x000008, d * 0.75F));
            // heavier at the edges: a soft vignette
            int edge = HudDraw.argb(0x000000, d);
            int none = HudDraw.argb(0x000000, 0.0F);
            float band = height * 0.22F;
            HudDraw.rectV(0, 0, width, band, edge, none);
            HudDraw.rectV(0, height - band, width, height, none, edge);
            HudDraw.end();
        }
        float bt = (ticks - bannerStart + pt) / BANNER_TICKS;
        if (bannerName != null && bt >= 0.0F && bt < 1.0F) {
            banner(g, mc.font, bt, width, height);
        }
    }

    private static void banner(GuiGraphics g, Font font, float bt, int width, int height) {
        float life = bt * BANNER_TICKS;
        float alpha;
        float slide;
        if (life < 6.0F) {
            float k = life / 6.0F;
            alpha = k;
            slide = -40.0F * (1.0F - k) * (1.0F - k);
        } else if (life > BANNER_TICKS - 9) {
            float k = (life - (BANNER_TICKS - 9)) / 9.0F;
            alpha = 1.0F - k;
            slide = 30.0F * k * k;
        } else {
            alpha = 1.0F;
            slide = 0.0F;
        }
        int primary = bannerElement.getPrimaryColor();
        int secondary = bannerElement.getSecondaryColor();
        float nameScale = 2.0F;
        int nameW = font.width(bannerName);
        float stripW = Mth.clamp(Math.max(width * 0.52F, nameW * nameScale + 120.0F), 200.0F, width - 16.0F);
        if (nameW * nameScale + 110.0F > stripW) {
            nameScale = Math.max(1.0F, (stripW - 110.0F) / Math.max(1, nameW));
        }
        float x0 = (width - stripW) / 2.0F + slide;
        float x1 = x0 + stripW;
        float cy = height * 0.36F;
        float bh = 34.0F;
        float sl = 10.0F;
        float top = cy - bh / 2.0F;
        float bottom = cy + bh / 2.0F;

        HudDraw.begin(g, false);
        int shade = HudDraw.argb(0x060214, 0.35F * alpha);
        int none = HudDraw.argb(0x060214, 0.0F);
        HudDraw.rectV(0, cy - 60, width, cy, none, shade);
        HudDraw.rectV(0, cy, width, cy + 60, shade, none);
        HudDraw.end();
        HudDraw.texture(g, HudDraw.GLOW, x0 - 30, cy - 46, stripW + 60, 92, HudDraw.argb(primary, 0.55F * alpha), true);
        HudDraw.begin(g, false);
        // the strip takes the element's colour: deep on the left, brighter towards the avatar
        int left = HudDraw.argb(HudDraw.mix(0x0A0618, primary, 0.28F), 0.94F * alpha);
        int right = HudDraw.argb(HudDraw.mix(0x0A0618, primary, 0.62F), 0.94F * alpha);
        HudDraw.quad(x0 + sl, top, left, x1, top, right, x1 - sl, bottom, right, x0, bottom, left);
        int edge = HudDraw.argb(secondary, alpha);
        HudDraw.line(x0 + sl, top, x1, top, 1.0F, edge, edge);
        HudDraw.line(x0, bottom, x1 - sl, bottom, 1.0F, edge, edge);
        int orange = HudDraw.argb(TAG_COLOR, alpha);
        HudDraw.quad(x0 - 2, bottom + 3, orange, x0 + 120, bottom + 3, orange, x0 + 118, bottom + 5, orange, x0 - 4, bottom + 5,
                orange);
        // tag chip
        String tag = "ULTRA ULTIMATE";
        float tx = x0 + sl + 6;
        float ty = top - 6;
        float tw = font.width(tag) + 10;
        HudDraw.quad(tx + 3, ty, orange, tx + tw, ty, orange, tx + tw - 3, ty + 11, orange, tx, ty + 11, orange);
        HudDraw.end();
        g.drawString(font, tag, Math.round(tx + 5), Math.round(ty + 2), HudDraw.argb(0x28100A, alpha), false);
        // skill name and subtitle
        g.pose().pushPose();
        g.pose().translate(x0 + 16, cy - 10, 0.0F);
        g.pose().scale(nameScale, nameScale, 1.0F);
        g.drawString(font, bannerName, 0, 0, HudDraw.argb(0xFFFFFF, alpha), true);
        g.pose().popPose();
        g.drawString(font, bannerSub, Math.round(x0 + 17), Math.round(cy + 7), HudDraw.argb(0xFFD678, alpha), true);
        // face card on the right, element icon beside it
        int box = 40;
        int ax = Math.round(x1 - box - 6);
        int ay = Math.round(cy - box / 2.0F);
        HudDraw.texture(g, HudDraw.GLOW, ax - 14, ay - 14, box + 28, box + 28, HudDraw.argb(secondary, 0.7F * alpha), true);
        g.fill(ax - 2, ay - 2, ax + box + 2, ay + box + 2, HudDraw.argb(0x10061E, alpha));
        g.fill(ax - 1, ay - 1, ax + box + 1, ay + box + 1, HudDraw.argb(TAG_COLOR, alpha));
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        if (bannerSkin != null) {
            PlayerFaceRenderer.draw(g, bannerSkin, ax, ay, box);
        }
        g.pose().pushPose();
        g.pose().translate(ax - 24, cy - 9, 0.0F);
        CombatHud.drawElementIcon(g, bannerElement, 0, 0, 18);
        g.pose().popPose();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
