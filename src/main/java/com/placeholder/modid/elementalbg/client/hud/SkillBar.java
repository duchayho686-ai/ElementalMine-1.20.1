package com.placeholder.modid.elementalbg.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.client.ElementalBGClientConfig;
import com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.Layout;
import com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.Theme;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.Locale;

/**
 * 0.22.0 combat HUD: six element-framed skill slots with a radial cooldown sweep and a liquid mana bar, laid out
 * horizontally (bottom centre) or vertically (right edge), see {@link ElementalBGClientConfig}. Only icons and
 * cooldowns are shown; the seconds appear in the last 3 seconds. Animations come from {@link HudFx}.
 */
@OnlyIn(Dist.CLIENT)
public final class SkillBar {
    static final int SLOT = 24;
    static final int GAP = 4;
    static final int TOTAL6 = HudFx.SLOTS * SLOT + (HudFx.SLOTS - 1) * GAP;
    /** 0.26.0: the round Domain slot (key 7) after a divider. */
    static final int DOMAIN_GAP = 10;
    static final int DOMAIN_SIZE = 27;
    static final int TOTAL = TOTAL6 + DOMAIN_GAP + DOMAIN_SIZE;
    private static final int MANA_DEEP = 0x1846C8;
    private static final int MANA_LIGHT = 0x3CAAFF;
    private static final int MANA_FOAM = 0xBEF0FF;

    private SkillBar() {
    }

    public static void render(ForgeGui gui, GuiGraphics g, float pt, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        float vis = HudFx.visibility(pt);
        if (vis <= 0.01F) {
            return;
        }
        draw(gui, g, pt, width, height, vis, player, data);
    }

    /**
     * 0.23.0: the HUD as it would look in combat mode, for the K menu Settings preview. The caller maps the screen
     * into the preview box with the pose stack; the current config is used, so edits show at once.
     */
    public static void renderPreview(GuiGraphics g, float pt, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data != null) {
            draw(null, g, pt, width, height, 1.0F, player, data);
        }
    }

    /** 0.23.0: screen box {x0, y0, x1, y1} of the HUD with the given settings, in GUI pixels. */
    public static float[] bounds(int width, int height, Layout layout, float scale, int ox, int oy) {
        float half = TOTAL / 2.0F + 12.0F;
        if (layout == Layout.HORIZONTAL) {
            float cx = width / 2.0F + ox;
            float by = height + oy;
            return new float[]{cx - half * scale, by - 40.0F * scale, cx + half * scale, by + 1.0F * scale};
        }
        float rx = width + ox;
        float cy = height / 2.0F + oy;
        return new float[]{rx - 40.0F * scale, cy - half * scale, rx + 1.0F * scale, cy + half * scale};
    }

    private static void draw(ForgeGui gui, GuiGraphics g, float pt, int width, int height, float vis, Player player,
                             ElementalProgression data) {
        Minecraft mc = Minecraft.getInstance();
        Layout layout = ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_LAYOUT, Layout.HORIZONTAL);
        float scale = (float) (double) ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_SCALE, 1.0D);
        int ox = ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_OFFSET_X, 0);
        int oy = ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_OFFSET_Y, 0);
        Theme theme = ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_THEME, Theme.ELEMENT);
        boolean horizontal = layout == Layout.HORIZONTAL;
        float slide = (1.0F - vis) * 22.0F;
        if (horizontal && gui != null && oy == 0 && Math.abs(ox) < 120) {
            // health / food / armour rows sit above the plate instead of on it
            int need = Mth.ceil(40.0F * scale) + 11;
            gui.leftHeight = Math.max(gui.leftHeight, need);
            gui.rightHeight = Math.max(gui.rightHeight, need);
        }
        long now = mc.level.getGameTime();
        float mana = data.getMana();
        float maxMana = Math.max(1.0F, data.getMaxMana());
        boolean creative = player.getAbilities().instabuild;
        float t = HudFx.ticks + pt;

        g.pose().pushPose();
        if (horizontal) {
            g.pose().translate(width / 2.0F + ox, height + oy + slide, 0.0F);
        } else {
            g.pose().translate(width + ox + slide, height / 2.0F + oy, 0.0F);
        }
        g.pose().scale(scale, scale, 1.0F);
        // plate
        HudDraw.begin(g, false);
        int plate = HudDraw.argb(0x080810, 0.6F * vis);
        int edge = HudDraw.argb(0xFFFFFF, 0.16F * vis);
        float half = TOTAL / 2.0F;
        if (horizontal) {
            HudDraw.quad(-half - 12, -39, plate, half + 12, -39, plate, half + 6, 1, plate, -half - 6, 1, plate);
            HudDraw.quad(-half - 12, -39, edge, half + 12, -39, edge, half + 11.5F, -38.5F, edge, -half - 11.5F, -38.5F, edge);
        } else {
            HudDraw.quad(-39, -half - 6, plate, 1, -half - 12, plate, 1, half + 12, plate, -39, half + 6, plate);
            HudDraw.quad(-39, -half - 6, edge, -38.5F, -half - 5.5F, edge, -38.5F, half + 5.5F, edge, -39, half + 6, edge);
        }
        HudDraw.end();
        if (horizontal) {
            manaBar(g, -half, -36, TOTAL, 4, mana / maxMana, HudFx.lagMana / maxMana, t, vis, false, pt);
        } else {
            manaBar(g, -36, -half, 4, TOTAL, mana / maxMana, HudFx.lagMana / maxMana, t, vis, true, pt);
        }
        Font font = mc.font;
        for (int i = 0; i < HudFx.SLOTS; i++) {
            Spell spell = SpellRegistry.get(data.getDeckSlot(i));
            float sx = horizontal ? -half + i * (SLOT + GAP) : -27;
            float sy = horizontal ? -27 : -half + i * (SLOT + GAP);
            boolean affordable = creative || spell == null || mana >= spell.getManaCost();
            slot(g, font, sx, sy, i, spell, data, now, affordable, theme, vis, pt);
        }
        // 0.26.0: divider + Domain slot
        float dc = -half + TOTAL6 + DOMAIN_GAP + DOMAIN_SIZE / 2.0F;
        HudDraw.begin(g, false);
        if (horizontal) {
            HudDraw.rect(-half + TOTAL6 + DOMAIN_GAP / 2.0F - 0.3F, -25, -half + TOTAL6 + DOMAIN_GAP / 2.0F + 0.3F, -5,
                    HudDraw.argb(0xFFFFFF, 0.2F * vis));
        } else {
            HudDraw.rect(-25, -half + TOTAL6 + DOMAIN_GAP / 2.0F - 0.3F, -5, -half + TOTAL6 + DOMAIN_GAP / 2.0F + 0.3F,
                    HudDraw.argb(0xFFFFFF, 0.2F * vis));
        }
        HudDraw.end();
        DomainSlot.draw(g, font, horizontal ? dc : -15.0F, horizontal ? -15.0F : dc, player, data, now, vis, pt, t);
        g.pose().popPose();
    }

    // ------------------------------------------------------------------ slot

    private static void slot(GuiGraphics g, Font font, float sx, float sy, int index, Spell spell, ElementalProgression data,
                             long now, boolean affordable, Theme theme, float vis, float pt) {
        float pressT = HudFx.progress(HudFx.press[index], HudFx.PRESS_TICKS, pt);
        float readyT = HudFx.progress(HudFx.ready[index], HudFx.READY_TICKS, pt);
        float noManaT = HudFx.progress(HudFx.noMana[index], HudFx.NO_MANA_TICKS, pt);
        float bounce = (1.0F - pressT) * (1.0F - pressT);
        float dx = noManaT < 1.0F ? Mth.sin(noManaT * (float) Math.PI * 6.0F) * 2.0F * (1.0F - noManaT) : 0.0F;
        float dy = -3.0F * bounce;
        float grow = 1.0F + 0.12F * bounce;

        int primary = spell == null ? 0x505060 : spell.getElement().getPrimaryColor();
        int secondary = spell == null ? 0x707080 : spell.getElement().getSecondaryColor();
        boolean ult = spell != null && spell.isUltimate() && !spell.isUltra();
        boolean ultra = spell != null && spell.isUltra();
        int rim = switch (theme) {
            case GOLD -> 0xFFD27A;
            case OBSIDIAN -> 0x5A5868;
            default -> ultra ? HudDraw.mix(0xFF8AC8, primary, 0.2F) : ult ? HudDraw.mix(0xFFD27A, primary, 0.2F)
                    : HudDraw.mix(0xC8C8D0, primary, 0.45F);
        };
        int gem = theme == Theme.OBSIDIAN ? 0x9A98B0 : ultra ? 0xFFB3DD : ult ? 0xFFE7A0 : secondary;

        g.pose().pushPose();
        g.pose().translate(sx + SLOT / 2.0F + dx, sy + SLOT / 2.0F + dy, 0.0F);
        g.pose().scale(grow, grow, 1.0F);
        float c = 0.0F;
        float h = SLOT / 2.0F;
        // outer glow, dark well and the element light inside it
        float glowA = (spell == null ? 0.0F : 0.32F) + 0.5F * (1.0F - Math.min(readyT, pressT));
        HudDraw.texture(g, HudDraw.GLOW, -20, -20, 40, 40, HudDraw.argb(primary, glowA * vis), true);
        HudDraw.texture(g, HudDraw.WELL, -13, -13, 26, 26, HudDraw.argb(0x15141C, vis), false);
        if (spell != null) {
            HudDraw.texture(g, HudDraw.GLOW, -11, -11, 22, 22, HudDraw.argb(primary, 0.55F * vis), true);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, vis);
            g.pose().pushPose();
            g.pose().translate(-8.0F, -8.0F, 0.0F);
            CombatHud.drawElementIcon(g, spell.getElement(), 0, 0, 16);
            g.pose().popPose();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        int remaining = spell == null || data == null ? 0 : data.getCooldownRemaining(spell.getId(), now);
        if (remaining > 0) {
            float total = Math.max(1, spell.getCooldownTicks());
            float elapsed = 1.0F - Math.min(1.0F, (remaining - pt) / total);
            HudDraw.begin(g, false);
            HudDraw.fanSquare(c, c, h - 2.0F, elapsed, HudDraw.argb(0x000000, 0.66F * vis));
            HudDraw.end();
            float[] e = HudDraw.squareEdge(c, c, h - 2.0F, elapsed);
            HudDraw.begin(g, true);
            HudDraw.line(c, c, e[0], e[1], 2.6F, HudDraw.argb(secondary, 0.25F * vis), HudDraw.argb(secondary, 0.7F * vis));
            HudDraw.line(c, c, e[0], e[1], 0.8F, HudDraw.argb(0xFFFFFF, 0.5F * vis), HudDraw.argb(0xFFFFFF, 0.95F * vis));
            HudDraw.end();
        } else if (!affordable) {
            HudDraw.texture(g, HudDraw.WELL, -13, -13, 26, 26, HudDraw.argb(0xA01010, 0.42F * vis), false);
        }
        // frame, gems, crest
        HudDraw.texture(g, HudDraw.FRAME, -13, -13, 26, 26, HudDraw.argb(rim, vis), false);
        HudDraw.texture(g, HudDraw.GEMS, -13, -13, 26, 26, HudDraw.argb(gem, vis), false);
        if (ult || ultra) {
            HudDraw.texture(g, HudDraw.CREST, -5, -16, 10, 6, HudDraw.argb(ultra ? 0xFFB3DD : 0xFFE7A0, vis), false);
        }
        // ready again: white flash in the well and a ring flying out
        if (readyT < 1.0F) {
            float k = 1.0F - readyT;
            HudDraw.texture(g, HudDraw.WELL, -13, -13, 26, 26, HudDraw.argb(0xFFFFFF, 0.5F * k * vis), true);
            float r = 14.0F + 10.0F * readyT;
            HudDraw.texture(g, HudDraw.RING, -r, -r, 2 * r, 2 * r, HudDraw.argb(secondary, k * vis), true);
            sparkle(g, 15.0F, -14.0F, 3.0F * k, k * vis);
            sparkle(g, -16.0F, -4.0F, 2.0F * k, k * vis);
            sparkle(g, 11.0F, 15.0F, 2.0F * k, k * vis);
        }
        // key press: shock ring in the element colour
        if (pressT < 1.0F) {
            float k = 1.0F - pressT;
            float r = 14.0F + 12.0F * pressT;
            HudDraw.texture(g, HudDraw.RING, -r, -r, 2 * r, 2 * r, HudDraw.argb(primary, 0.95F * k * vis), true);
            HudDraw.texture(g, HudDraw.GLOW, -16, -16, 32, 32, HudDraw.argb(secondary, 0.5F * k * vis), true);
        }
        // not enough mana: red pulse
        if (noManaT < 1.0F) {
            HudDraw.texture(g, HudDraw.WELL, -13, -13, 26, 26, HudDraw.argb(0xFF2020, 0.55F * (1.0F - noManaT) * vis), false);
        }
        if (remaining > 0 && remaining <= 60) {
            String secs = String.format(Locale.ROOT, "%.1f", remaining / 20.0F);
            int w = font.width(secs);
            g.fill(-w / 2 - 2, -5, w / 2 + 2, 5, HudDraw.argb(0x000000, 0.55F * vis));
            g.drawString(font, secs, -w / 2, -4, HudDraw.argb(0xFFFFFF, vis), true);
        }
        int keyColor = pressT < 1.0F ? 0xFFFFFF : 0xFFE07A;
        g.drawString(font, Integer.toString(index + 1), -10, 3, HudDraw.argb(keyColor, vis), true);
        g.pose().popPose();
    }

    private static void sparkle(GuiGraphics g, float x, float y, float k, float a) {
        if (k <= 0.1F) {
            return;
        }
        HudDraw.begin(g, true);
        int col = HudDraw.argb(0xFFFFF0, a);
        HudDraw.rect(x - k, y - 0.4F, x + k, y + 0.4F, col);
        HudDraw.rect(x - 0.4F, y - k, x + 0.4F, y + k, col);
        HudDraw.end();
    }

    // ------------------------------------------------------------------ liquid mana

    private static void manaBar(GuiGraphics g, float x, float y, float w, float h, float frac, float lagFrac, float t,
                                float vis, boolean vertical, float pt) {
        frac = Mth.clamp(frac, 0.0F, 1.0F);
        lagFrac = Mth.clamp(Math.max(lagFrac, frac), 0.0F, 1.0F);
        HudDraw.begin(g, false);
        HudDraw.rect(x - 1, y - 1, x + w + 1, y + h + 1, HudDraw.argb(0x0A080E, vis));
        HudDraw.rect(x, y, x + w, y + h, HudDraw.argb(0x16182C, vis));
        int lost = HudDraw.argb(0xFFD6E8, 0.85F * vis);
        int deep = HudDraw.argb(MANA_DEEP, vis);
        int light = HudDraw.argb(MANA_LIGHT, vis);
        int foam = HudDraw.argb(MANA_FOAM, vis);
        float step = 0.5F;
        if (!vertical) {
            float fx = x + w * frac;
            if (lagFrac > frac) {
                HudDraw.rect(fx, y, x + w * lagFrac, y + h, lost);
            }
            for (float cx = x; cx < fx; cx += step) {
                float u = cx - x;
                float wave = Mth.sin(u / 5.0F + t * 0.15F) * 0.45F + Mth.sin(u / 2.3F - t * 0.26F) * 0.25F;
                float top = Math.max(y, y + 0.9F + wave);
                float right = Math.min(fx, cx + step);
                HudDraw.rectV(cx, top, right, y + h, light, deep);
                HudDraw.rect(cx, top, right, Math.min(y + h, top + 0.6F), foam);
            }
            if (frac > 0.0F && frac < 1.0F) {
                HudDraw.rect(fx - 0.3F, y, fx + 0.3F, y + h, HudDraw.argb(0xDCFAFF, vis));
            }
            float needT = HudFx.progress(HudFx.needTick, 20, pt);
            if (needT < 1.0F) {
                float nx = x + w * HudFx.needFrac;
                HudDraw.rect(nx - 0.5F, y - 1.5F, nx + 0.5F, y + h + 1.5F, HudDraw.argb(0xFF4646, (1.0F - needT) * vis));
            }
            HudDraw.rect(x, y, x + w, y + 0.5F, HudDraw.argb(0xFFFFFF, 0.14F * vis));
        } else {
            float fy = y + h * (1.0F - frac);
            if (lagFrac > frac) {
                HudDraw.rect(x, y + h * (1.0F - lagFrac), x + w, fy, lost);
            }
            for (float cx = x; cx < x + w; cx += step) {
                float u = cx - x;
                float top = Math.max(y, fy + Mth.sin(u / 1.6F + t * 0.2F) * 0.7F);
                if (top >= y + h) {
                    continue;
                }
                HudDraw.rectV(cx, top, cx + step, y + h, light, deep);
                HudDraw.rect(cx, top, cx + step, Math.min(y + h, top + 0.6F), foam);
            }
            float needT = HudFx.progress(HudFx.needTick, 20, pt);
            if (needT < 1.0F) {
                float ny = y + h * (1.0F - HudFx.needFrac);
                HudDraw.rect(x - 1.5F, ny - 0.5F, x + w + 1.5F, ny + 0.5F, HudDraw.argb(0xFF4646, (1.0F - needT) * vis));
            }
        }
        HudDraw.end();
        float fullT = HudFx.progress(HudFx.fullFlash, HudFx.FULL_FLASH_TICKS, pt);
        if (fullT < 1.0F) {
            float k = 1.0F - fullT;
            HudDraw.begin(g, true);
            HudDraw.rect(x, y, x + w, y + h, HudDraw.argb(0xFFFFFF, 0.4F * k * vis));
            HudDraw.end();
            HudDraw.texture(g, HudDraw.GLOW, x - 6, y - 6, w + 12, h + 12, HudDraw.argb(0xAAE6FF, 0.7F * k * vis), true);
        }
    }

    /** Element of a deck slot (for other HUD parts); null when empty. */
    static Element element(ElementalProgression data, int slot) {
        Spell s = SpellRegistry.get(data.getDeckSlot(slot));
        return s == null ? null : s.getElement();
    }
}
