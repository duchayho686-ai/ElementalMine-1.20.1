package com.placeholder.modid.elementalbg.client.gui;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import com.placeholder.modid.elementalbg.element.ElementTier;
import com.placeholder.modid.elementalbg.spell.Mastery;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 0.18.0 tab "Thông Thạo" of the element menu: left, the player's elements with their mastery level; right, the
 * selected element's xp bar, bonuses, the 3-tier skill tree (two perks per tier) and awakening. The buttons live
 * on the screen and only send ProgressionActionPacket; the server validates and syncs back.
 */
@OnlyIn(Dist.CLIENT)
final class MasteryPanel {
    static final int LIST_X = 12;
    static final int LIST_Y = 48;
    static final int LIST_W = 104;
    static final int ROW = 28;
    static final int ROWS = 7;
    static final int PANEL_X = 126;
    static final int TIER_Y = 100;
    static final int TIER_H = 34;
    static final int PERK_W = 92;
    static final int PERK_H = 22;
    private static final String K = "gui." + ElementalBG.MODID + ".mastery.";

    private MasteryPanel() {
    }

    /** The player's elements, by tier then registry order. */
    static List<Element> owned(ElementalProgression data) {
        List<Element> list = new ArrayList<>();
        for (ElementTier tier : ElementTier.values()) {
            for (Element e : ElementRegistry.byTier(tier)) {
                if (data.hasElement(e.getId())) {
                    list.add(e);
                }
            }
        }
        return list;
    }

    static int perkX(int left, int choice) {
        return left + PANEL_X + 56 + (choice - 1) * (PERK_W + 10);
    }

    static int perkY(int top, int tier) {
        return top + TIER_Y + tier * TIER_H;
    }

    static int rowAt(int left, int top, double mx, double my, int scroll, int count) {
        if (mx < left + LIST_X || mx >= left + LIST_X + LIST_W || my < top + LIST_Y) {
            return -1;
        }
        int r = (int) ((my - top - LIST_Y) / ROW);
        if (r >= ROWS || (my - top - LIST_Y) - r * ROW >= ROW - 3) {
            return -1;
        }
        int i = r + scroll;
        return i < count ? i : -1;
    }

    static Component perkName(int tier, int choice) {
        return Component.translatable(K + "perk." + tier + "." + choice);
    }

    static Component perkDesc(int tier, int choice) {
        return Component.translatable(K + "perk." + tier + "." + choice + ".desc");
    }

    /** 0.23.0: left, element cards with a mastery ring; right, a header with the big level ring and the perk tree. */
    static void render(GuiGraphics g, Font font, ElementalProgression data, Element selected, int scroll, int left,
                       int top, int w, int h, int mouseX, int mouseY) {
        List<Element> owned = owned(data);
        UiKit.card(g, left + 8, top + 32, left + 120, top + h - 8, 3, UiKit.CARD, UiKit.LINE);
        g.drawString(font, Component.translatable(K + "list"), left + 14, top + 37, UiKit.GOLD, true);
        for (int r = 0; r < ROWS && r + scroll < owned.size(); r++) {
            Element e = owned.get(r + scroll);
            String id = e.getId();
            int x0 = left + LIST_X;
            int y0 = top + LIST_Y + r * ROW;
            boolean sel = e == selected;
            boolean hover = mouseX >= x0 && mouseX < x0 + LIST_W && mouseY >= y0 && mouseY < y0 + ROW - 3;
            UiKit.card(g, x0, y0, x0 + LIST_W, y0 + ROW - 3, 2, sel || hover ? UiKit.CARD_HOVER : 0xFF19172A,
                    sel ? UiKit.GOLD : UiKit.LINE);
            int lvl = data.getMasteryLevel(id);
            boolean awake = data.isAwakened(id);
            int stars = data.getAwakenTier(id);
            float cx = x0 + 12.5F;
            float cy = y0 + 12.5F;
            UiKit.ring(g, cx, cy, 9.5F, 2.0F, 0.0F, 1.0F, 0xFF322E46);
            UiKit.ring(g, cx, cy, 9.5F, 2.0F, 0.0F, lvl / (float) ElementalProgression.MASTERY_MAX_LEVEL,
                    awake ? 0xFFFFD86A : 0xFF000000 | e.getPrimaryColor());
            com.placeholder.modid.elementalbg.client.hud.CombatHud.drawElementIcon(g, e, x0 + 7, y0 + 7, 11);
            Component name = Component.translatable("element." + ElementalBG.MODID + "." + id);
            g.drawString(font, font.plainSubstrByWidth(name.getString(), LIST_W - 30), x0 + 25, y0 + 3,
                    awake ? 0xFFFFD86A : UiKit.TEXT, true);
            g.drawString(font, "\u2605".repeat(stars) + (stars > 0 ? " " : "") + Component.translatable(K + "row_level", lvl).getString(),
                    x0 + 25, y0 + 13, UiKit.MUTED, false);
            if (hasPendingTier(data, id)) {
                UiKit.disc(g, x0 + LIST_W - 6, y0 + 6, 2.2F, UiKit.GREEN);
            }
        }
        if (owned.size() > ROWS) {
            int barH = ROWS * ROW - 3;
            int knob = Math.max(10, barH * ROWS / owned.size());
            int ky = (barH - knob) * scroll / Math.max(1, owned.size() - ROWS);
            UiKit.rect(g, left + 117, top + LIST_Y + ky, left + 119, top + LIST_Y + ky + knob, UiKit.GOLD_DARK);
        }
        int rx0 = left + PANEL_X;
        int rx1 = left + w - 8;
        if (selected == null) {
            g.drawString(font, Component.translatable(K + "none"), rx0, top + 40, UiKit.MUTED, false);
            return;
        }
        String id = selected.getId();
        int level = data.getMasteryLevel(id);
        int xp = data.getMasteryXp(id);
        boolean awake = data.isAwakened(id);
        int col = 0xFF000000 | selected.getPrimaryColor();
        // header card with the big level ring
        UiKit.card(g, rx0, top + 32, rx1, top + 84, 3, UiKit.CARD, UiKit.LINE);
        float rcx = rx0 + 27;
        float rcy = top + 58;
        UiKit.ring(g, rcx, rcy, 21, 4, 0.0F, 1.0F, 0xFF322E46);
        UiKit.ring(g, rcx, rcy, 21, 4, 0.0F, level / (float) ElementalProgression.MASTERY_MAX_LEVEL,
                awake ? 0xFFFFD86A : col);
        String lv = Integer.toString(level);
        UiKit.text(g, font, lv, rcx - font.width(lv) * 0.75F, rcy - 9, UiKit.TEXT, true, 1.5F);
        String max = "/" + ElementalProgression.MASTERY_MAX_LEVEL;
        g.drawString(font, max, Math.round(rcx - font.width(max) / 2.0F), Math.round(rcy + 5), UiKit.MUTED, false);
        Component name = Component.translatable("element." + ElementalBG.MODID + "." + id);
        UiKit.text(g, font, name, rx0 + 56, top + 37, col | 0xFF000000, true, 1.5F);
        // 0.24.0: three awakening pips and the tier name
        int tier = data.getAwakenTier(id);
        float px = rx0 + 62 + font.width(name) * 1.5F;
        for (int i = 0; i < ElementalProgression.AWAKEN_MAX; i++) {
            float pcx = px + 4 + i * 9;
            boolean on = i < tier;
            star(g, pcx, top + 44, on ? 4.4F : 3.6F, on ? TIER_COLOR[i] : 0xFF3A3552);
        }
        if (tier > 0) {
            g.drawString(font, Component.translatable("awaken." + ElementalBG.MODID + ".tier." + tier),
                    Math.round(px + 4 + ElementalProgression.AWAKEN_MAX * 9), top + 40, TIER_COLOR[tier - 1], true);
        }
        int dmg = Math.round((level * Mastery.DAMAGE_PER_LEVEL + (data.getPerk(id, 1) == Mastery.T2_MIGHT ? 0.10F : 0.0F)
                + Mastery.TIER_DAMAGE[tier]) * 100.0F);
        UiKit.fit(g, font, Component.translatable(K + "bonus", dmg), rx0 + 56, top + 52, rx1 - rx0 - 62, 0xFFDCDAE8, false);
        UiKit.fit(g, font, nextMilestone(level), rx0 + 56, top + 63, rx1 - rx0 - 62, 0xFF9FE8FF, false);
        int prev = level == 0 ? 0 : ElementalProgression.MASTERY_XP[level - 1];
        int next = level >= ElementalProgression.MASTERY_MAX_LEVEL ? prev : ElementalProgression.MASTERY_XP[level];
        float frac = next > prev ? (xp - prev) / (float) (next - prev) : 1.0F;
        UiKit.bar(g, rx0 + 56, top + 75, rx1 - rx0 - 64, 3, frac, col);
        // skill tree
        g.drawString(font, Component.translatable(K + "tree"), rx0 + 2, top + 89, UiKit.GOLD, true);
        for (int t = 0; t < ElementalProgression.MASTERY_TIERS; t++) {
            int need = ElementalProgression.masteryTierLevel(t);
            boolean open = level >= need;
            int chosen = data.getPerk(id, t);
            int y = perkY(top, t);
            g.drawString(font, Component.translatable(K + "tier_short", need), rx0 + 4, y + 7,
                    open ? (chosen == 0 ? UiKit.GREEN : UiKit.GOLD) : UiKit.MUTED, false);
            if (t + 1 < ElementalProgression.MASTERY_TIERS) {
                int nextChosen = data.getPerk(id, t + 1);
                float sx = perkX(left, chosen == 0 ? 1 : chosen) + PERK_W / 2.0F;
                if (chosen == 0) {
                    sx = (perkX(left, 1) + perkX(left, 2) + PERK_W) / 2.0F;
                }
                for (int c = 1; c <= 2; c++) {
                    float ex = perkX(left, c) + PERK_W / 2.0F;
                    boolean path = chosen != 0 && nextChosen == c;
                    UiKit.line(g, sx, y + PERK_H, ex, perkY(top, t + 1), path ? 1.4F : 1.0F,
                            path ? UiKit.GOLD : 0xFF4A4468);
                }
            }
        }
        if (tier >= ElementalProgression.AWAKEN_MAX) {
            drawDomainCard(g, font, selected, rx0, rx1, top + 195);
        }
        if (level < ElementalProgression.MASTERY_MAX_LEVEL) {
            UiKit.right(g, font, Component.translatable(K + "awaken_need", ElementalProgression.MASTERY_MAX_LEVEL), rx1 - 2,
                    top + h - 38, UiKit.MUTED, false);
        }
    }

    /** 0.26.0: the Domain card of a transcended element (name, numbers, what it does inside). */
    static void drawDomainCard(GuiGraphics g, Font font, Element e, int x0, int x1, int y0) {
        int violet = 0xFFA860FF;
        UiKit.card(g, x0, y0, x1, y0 + 35, 2, 0xFF1C1630, violet);
        UiKit.rect(g, x0 + 1, y0 + 2, x0 + 3, y0 + 33, violet);
        UiKit.ring(g, x0 + 16, y0 + 17.5F, 10.5F, 1.4F, 0.0F, 1.0F, 0xFFFFD678);
        UiKit.disc(g, x0 + 16, y0 + 17.5F, 9.0F, 0xFF140E24);
        com.placeholder.modid.elementalbg.client.hud.CombatHud.drawElementIcon(g, e, x0 + 9, y0 + 11, 14);
        int tx = x0 + 31;
        float tw = x1 - tx - 4;
        UiKit.fit(g, font, Component.translatable("gui." + ElementalBG.MODID + ".domain.card",
                com.placeholder.modid.elementalbg.domain.DomainSkill.name(e)), tx, y0 + 3, tw, 0xFFE6CCFF, true);
        UiKit.fit(g, font, Component.translatable("gui." + ElementalBG.MODID + ".domain.stats",
                Math.round(com.placeholder.modid.elementalbg.domain.DomainSkill.RADIUS),
                com.placeholder.modid.elementalbg.domain.DomainSkill.DURATION / 20,
                (com.placeholder.modid.elementalbg.domain.DomainSkill.COOLDOWN_TICKS / 1200) + "m",
                Math.round(com.placeholder.modid.elementalbg.domain.DomainSkill.MANA)), tx, y0 + 14, tw, UiKit.MUTED, false);
        UiKit.fit(g, font, com.placeholder.modid.elementalbg.domain.DomainSkill.desc(e), tx, y0 + 24, tw, 0xFFDCDAE8, false);
    }

    /** A five-point star (filled, brighter centre). */
    static void star(GuiGraphics g, float cx, float cy, float r, int argb) {
        float[] xs = new float[10];
        float[] ys = new float[10];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rr = (i & 1) == 0 ? r : r * 0.45F;
            xs[i] = cx + (float) Math.cos(a) * rr;
            ys[i] = cy + (float) Math.sin(a) * rr;
        }
        UiKit.starPoly(g, cx, cy, xs, ys, UiKit.lerp(argb, 0xFFFFFFFF, 0.35F), argb);
    }

    /** 0.24.0: colours of the awakening tiers (Awakened gold, Enlightened cyan, Transcended violet). */
    static final int[] TIER_COLOR = {0xFFFFD86A, 0xFF7FE6FF, 0xFFD58BFF};

    /** 0.21.0: the next thing this element's mastery opens (skill, perk tier or awakening). */
    static Component nextMilestone(int level) {
        int best = Integer.MAX_VALUE;
        Component what = null;
        for (int i = 1; i < ElementalProgression.SPELL_MASTERY_LEVEL.length; i++) {
            int l = ElementalProgression.SPELL_MASTERY_LEVEL[i];
            if (l > level && l < best) {
                best = l;
                what = Component.translatable(K + "next.skill", i + 1);
            }
        }
        for (int t = 0; t < ElementalProgression.MASTERY_TIERS; t++) {
            int l = ElementalProgression.masteryTierLevel(t);
            if (l > level && l < best) {
                best = l;
                what = Component.translatable(K + "next.tier", t + 1);
            }
        }
        if (what == null) {
            if (level >= ElementalProgression.MASTERY_MAX_LEVEL) {
                return Component.translatable(K + "next.done");
            }
            best = ElementalProgression.MASTERY_MAX_LEVEL;
            what = Component.translatable(K + "next.awaken");
        }
        return Component.translatable(K + "next", best, what);
    }

    static boolean hasPendingTier(ElementalProgression data, String id) {
        int level = data.getMasteryLevel(id);
        for (int t = 0; t < ElementalProgression.MASTERY_TIERS; t++) {
            if (level >= ElementalProgression.masteryTierLevel(t) && data.getPerk(id, t) == 0) {
                return true;
            }
        }
        return false;
    }

    static String pct(float f) {
        return String.format(Locale.ROOT, "%.0f", f * 100.0F);
    }
}
