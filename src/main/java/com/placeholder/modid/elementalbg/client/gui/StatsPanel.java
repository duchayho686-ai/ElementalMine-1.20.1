package com.placeholder.modid.elementalbg.client.gui;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.ElementalBGConfig;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.element.ElementRegistry;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Tab "Chỉ Số" of the element menu. 0.23.0 remake: left, a six-axis radar of the character (the four stats, best
 * element mastery and the collection) whose shape eases to new values, with a preview outline while a "+" button
 * is hovered; right, one card per stat with its bar, effect and a round "+" button (on the screen, it only sends
 * ProgressionActionPacket.statUp; the server validates and syncs back).
 */
@OnlyIn(Dist.CLIENT)
final class StatsPanel {
    static final int CARD_X = 202;
    static final int CARD_Y = 48;
    static final int CARD_STEP = 47;
    static final int CARD_H = 43;
    static final String[] IDS = {"mana", "power", "hp", "recovery"};
    static final int[] COLORS = {0xFF6A8CFF, 0xFFFF8C3C, 0xFFFF505A, 0xFF64E696};
    private static final int[] AXIS_COLORS = {0xFF6A8CFF, 0xFFFF8C3C, 0xFFFF505A, 0xFF64E696, 0xFFE8C870, 0xFFBE96FF};
    private static final String K = "gui." + ElementalBG.MODID + ".stats.";
    private static final float[] shown = new float[6];

    private StatsPanel() {
    }

    static int plusX(int left, int w) {
        return left + w - 30;
    }

    static int plusY(int top, int row) {
        return top + CARD_Y + row * CARD_STEP + 12;
    }

    private static float[] values(ElementalProgression data) {
        float[] v = new float[6];
        for (int i = 0; i < 4; i++) {
            v[i] = data.getStat(i) / (float) ElementalProgression.MAX_STAT_LEVEL;
        }
        int best = 0;
        int owned = 0;
        for (Element e : ElementRegistry.all()) {
            if (data.hasElement(e.getId())) {
                owned++;
                best = Math.max(best, data.getMasteryLevel(e.getId()));
            }
        }
        v[4] = best / (float) ElementalProgression.MASTERY_MAX_LEVEL;
        v[5] = owned / (float) Math.max(1, ElementRegistry.all().size());
        return v;
    }

    static void render(GuiGraphics g, Font font, ElementalProgression data, int xpLevel, int left, int top, int w, int h,
                       int mouseX, int mouseY, int hoveredPlus) {
        // ---- radar card
        UiKit.card(g, left + 8, top + 32, left + 196, top + h - 8, 3, UiKit.CARD, UiKit.LINE);
        g.drawString(font, Component.translatable(K + "radar"), left + 14, top + 37, UiKit.GOLD, true);
        float cx = left + 102;
        float cy = top + 140;
        float r = 64;
        float[] target = values(data);
        for (int i = 0; i < 6; i++) {
            shown[i] += (target[i] - shown[i]) * 0.18F;
            if (Math.abs(target[i] - shown[i]) < 0.002F) {
                shown[i] = target[i];
            }
        }
        for (int ring = 4; ring >= 1; ring--) {
            float[][] p = polygon(cx, cy, r * ring / 4.0F, null);
            UiKit.starPoly(g, cx, cy, p[0], p[1], ring == 4 ? 0x40302A48 : 0x20302A48, ring == 4 ? 0x60302A48 : 0x20302A48);
            UiKit.outline(g, p[0], p[1], 0.6F, ring == 4 ? 0xFF6A6290 : 0xFF4A4468);
        }
        float[][] outer = polygon(cx, cy, r, null);
        for (int i = 0; i < 6; i++) {
            UiKit.line(g, cx, cy, outer[0][i], outer[1][i], 0.6F, 0xFF4A4468);
        }
        if (hoveredPlus >= 0) {
            float[] next = shown.clone();
            next[hoveredPlus] = Math.min(1.0F, target[hoveredPlus] + 1.0F / ElementalProgression.MAX_STAT_LEVEL);
            float[][] p = polygon(cx, cy, r, floor(next));
            UiKit.starPoly(g, cx, cy, p[0], p[1], 0x207CFFB0, 0x507CFFB0);
            UiKit.outline(g, p[0], p[1], 1.0F, 0xFF7CFFB0);
            // the axis that grows lights up, with a pulsing marker where the point will go
            UiKit.line(g, cx, cy, outer[0][hoveredPlus], outer[1][hoveredPlus], 1.4F, 0xA07CFFB0);
            float pulse = 2.5F + 1.2F * (float) Math.sin(net.minecraft.Util.getMillis() / 120.0D);
            UiKit.disc(g, p[0][hoveredPlus], p[1][hoveredPlus], pulse, 0xFF7CFFB0);
            g.drawString(font, "+1", Math.round(p[0][hoveredPlus] + 5), Math.round(p[1][hoveredPlus] - 10), UiKit.GREEN, true);
        }
        float[][] p = polygon(cx, cy, r, floor(shown));
        UiKit.starPoly(g, cx, cy, p[0], p[1], 0x50E8C870, 0x90E8C870);
        UiKit.outline(g, p[0], p[1], 1.2F, UiKit.GOLD);
        for (int i = 0; i < 6; i++) {
            UiKit.disc(g, p[0][i], p[1][i], 2.0F, AXIS_COLORS[i]);
        }
        float[][] labels = polygon(cx, cy, r + 11, null);
        for (int i = 0; i < 6; i++) {
            Component name = Component.translatable(K + "axis." + axisId(i));
            float lx = labels[0][i];
            float ly = labels[1][i] - 4;
            float lw = font.width(name);
            float x = lx - lw / 2.0F;
            x = Math.max(left + 11, Math.min(left + 193 - lw, x));
            g.drawString(font, name, Math.round(x), Math.round(ly), AXIS_COLORS[i], true);
        }
        UiKit.centered(g, font, Component.translatable(K + "radar.hint"), cx, top + h - 20, UiKit.MUTED, false);

        // ---- level and points
        int rx0 = left + CARD_X;
        int rx1 = left + w - 8;
        g.drawString(font, Component.translatable(K + "level_short", xpLevel), rx0, top + 34, UiKit.TEXT, true);
        Component points = Component.translatable(K + "points", data.getStatPoints());
        int pw = font.width(points) + 10;
        boolean has = data.getStatPoints() > 0;
        UiKit.chamfer(g, rx1 - pw, top + 32, rx1, top + 44, 2, has ? UiKit.GREEN : 0xFF3A3848);
        g.drawString(font, points, rx1 - pw + 5, top + 34, has ? UiKit.INK : UiKit.MUTED, false);

        // ---- stat cards
        for (int i = 0; i < ElementalProgression.STAT_COUNT; i++) {
            int y0 = top + CARD_Y + i * CARD_STEP;
            int lvl = data.getStat(i);
            boolean hover = mouseX >= rx0 && mouseX < rx1 && mouseY >= y0 && mouseY < y0 + CARD_H;
            UiKit.card(g, rx0, y0, rx1, y0 + CARD_H, 3, hover ? UiKit.CARD_HOVER : UiKit.CARD,
                    hoveredPlus == i ? COLORS[i] : UiKit.LINE);
            UiKit.rect(g, rx0 + 1, y0 + 3, rx0 + 3, y0 + CARD_H - 3, COLORS[i]);
            g.drawString(font, Component.translatable(K + "axis." + IDS[i]), rx0 + 8, y0 + 5, COLORS[i], true);
            String lv = lvl + "/" + ElementalProgression.MAX_STAT_LEVEL;
            g.drawString(font, lv, rx1 - 34 - font.width(lv), y0 + 5, UiKit.TEXT, false);
            UiKit.bar(g, rx0 + 8, y0 + 17, rx1 - rx0 - 44, 4, lvl / (float) ElementalProgression.MAX_STAT_LEVEL, COLORS[i]);
            Component eff = effect(data, i);
            g.drawString(font, eff, rx0 + 8, y0 + 28, 0xFFDCDAE8, false);
            Component per = Component.translatable(K + IDS[i] + ".per");
            if (rx0 + 12 + font.width(eff) + font.width(per) < rx1 - 30) {
                g.drawString(font, per, rx0 + 12 + font.width(eff), y0 + 28, UiKit.MUTED, false);
            }
        }
    }

    private static String axisId(int i) {
        return i < 4 ? IDS[i] : i == 4 ? "mastery" : "collection";
    }

    private static float[] floor(float[] v) {
        float[] out = new float[v.length];
        for (int i = 0; i < v.length; i++) {
            out[i] = 0.06F + 0.94F * Math.max(0.0F, Math.min(1.0F, v[i]));
        }
        return out;
    }

    /** Corners of the radar hexagon at radius r (scaled per axis by f when given), first axis at 12 o'clock. */
    private static float[][] polygon(float cx, float cy, float r, float[] f) {
        float[] xs = new float[6];
        float[] ys = new float[6];
        for (int i = 0; i < 6; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 3;
            float k = f == null ? 1.0F : f[i];
            xs[i] = cx + (float) Math.cos(a) * r * k;
            ys[i] = cy + (float) Math.sin(a) * r * k;
        }
        return new float[][]{xs, ys};
    }

    static void tooltip(GuiGraphics g, Font font, ElementalProgression data, int left, int top, int w, int mouseX,
                        int mouseY) {
        int rx0 = left + CARD_X;
        int rx1 = left + w - 34;
        for (int i = 0; i < ElementalProgression.STAT_COUNT; i++) {
            int y = top + CARD_Y + i * CARD_STEP;
            if (mouseX >= rx0 && mouseX < rx1 && mouseY >= y && mouseY < y + CARD_H) {
                g.renderTooltip(font, List.of(Component.translatable(K + IDS[i]),
                        Component.translatable(K + IDS[i] + ".desc"), effect(data, i), Component.translatable(K + "hint")),
                        Optional.empty(), mouseX, mouseY);
            }
        }
    }

    static Component effect(ElementalProgression data, int stat) {
        return switch (stat) {
            case ElementalProgression.STAT_MANA -> Component.translatable(K + "mana.now",
                    Math.round(data.maxManaFor(ElementalBGConfig.BASE_MAX_MANA.get().floatValue())));
            case ElementalProgression.STAT_POWER -> Component.translatable(K + "power.now",
                    String.format(Locale.ROOT, "%.0f", (data.powerMultiplier() - 1.0F) * 100.0F));
            case ElementalProgression.STAT_HP -> Component.translatable(K + "hp.now",
                    String.format(Locale.ROOT, "%.0f", data.bonusHealth()));
            default -> Component.translatable(K + "recovery.now",
                    String.format(Locale.ROOT, "%.0f", (data.recoveryMultiplier() - 1.0F) * 100.0F));
        };
    }
}
