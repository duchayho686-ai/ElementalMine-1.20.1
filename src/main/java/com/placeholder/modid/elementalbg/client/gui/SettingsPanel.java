package com.placeholder.modid.elementalbg.client.gui;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.client.ElementalBGClientConfig;
import com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.Layout;
import com.placeholder.modid.elementalbg.client.ElementalBGClientConfig.Theme;
import com.placeholder.modid.elementalbg.client.hud.SkillBar;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 0.23.0 tab "Cài Đặt" of the K menu: edits elementalbg-client.toml. Left, the combat HUD layout, size and frame
 * colour plus four effect switches; right, a live preview of the whole screen where the HUD can be dragged. Changes
 * apply at once (the real HUD reads the same values) and are written to the file on "Save" or when the menu closes.
 */
@OnlyIn(Dist.CLIENT)
final class SettingsPanel {
    private static final String K = "gui." + ElementalBG.MODID + ".settings.";
    static final int PREVIEW_X0 = 170;
    static final int PREVIEW_Y0 = 32;
    private static final int SEG_X = 60;
    private static final int SEG_Y = 52;
    private static final int SEG_W = 46;
    private static final int SLIDER_X0 = 62;
    private static final int SLIDER_X1 = 150;
    private static final int SLIDER_Y = 77;
    private static final int SWATCH_Y = 110;
    private static final int SWATCH_W = 46;
    private static final int TOGGLE_Y = 160;
    private static final int TOGGLE_STEP = 16;
    private static final int TOGGLE_X = 136;
    private static final String[] TOGGLES = {"ready", "banner", "dim", "scene"};

    private boolean dirty;
    private long savedAt = -10_000L;
    private int drag; // 0 none, 1 HUD, 2 slider
    private double dragStartX;
    private double dragStartY;
    private int dragOx;
    private int dragOy;

    private static ForgeConfigSpec.BooleanValue toggle(int i) {
        return switch (i) {
            case 0 -> ElementalBGClientConfig.HUD_READY_SOUND;
            case 1 -> ElementalBGClientConfig.ULTRA_BANNER;
            case 2 -> ElementalBGClientConfig.ULTIMATE_DIM;
            default -> ElementalBGClientConfig.POWER_UP_SCENE;
        };
    }

    private static Layout layout() {
        return ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_LAYOUT, Layout.HORIZONTAL);
    }

    private static float scale() {
        return (float) (double) ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_SCALE, 1.0D);
    }

    private static int ox() {
        return ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_OFFSET_X, 0);
    }

    private static int oy() {
        return ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_OFFSET_Y, 0);
    }

    private static Theme theme() {
        return ElementalBGClientConfig.get(ElementalBGClientConfig.HUD_THEME, Theme.ELEMENT);
    }

    private static <T> void set(ForgeConfigSpec.ConfigValue<T> value, T v) {
        if (ElementalBGClientConfig.SPEC.isLoaded()) {
            value.set(v);
        }
    }

    private void change() {
        dirty = true;
    }

    /** Writes the file if anything changed since the last save. */
    void save() {
        if (dirty && ElementalBGClientConfig.SPEC.isLoaded()) {
            ElementalBGClientConfig.SPEC.save();
            dirty = false;
            savedAt = Util.getMillis();
        } else if (!dirty) {
            savedAt = Util.getMillis();
        }
    }

    void resetPosition() {
        set(ElementalBGClientConfig.HUD_OFFSET_X, 0);
        set(ElementalBGClientConfig.HUD_OFFSET_Y, 0);
        set(ElementalBGClientConfig.HUD_SCALE, 1.0D);
        change();
    }

    private static void click(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.get(), pitch, 0.3F));
    }

    // ------------------------------------------------------------------ preview mapping

    /** {x, y, scale} mapping screen GUI pixels into the preview box. */
    private static float[] map(int left, int top, int w, int h, int screenW, int screenH) {
        float bx0 = left + PREVIEW_X0 + 1;
        float by0 = top + PREVIEW_Y0 + 13;
        float bw = w - 8 - PREVIEW_X0 - 2;
        float bh = h - 30 - PREVIEW_Y0 - 14;
        float p = Math.min(bw / screenW, bh / screenH);
        return new float[]{bx0 + (bw - screenW * p) / 2.0F, by0 + (bh - screenH * p) / 2.0F, p};
    }

    // ------------------------------------------------------------------ render

    void render(GuiGraphics g, Font font, int left, int top, int w, int h, int mouseX, int mouseY, float pt,
                int screenW, int screenH, float ui) {
        Layout layout = layout();
        float scale = scale();
        Theme theme = theme();
        UiKit.card(g, left + 8, top + 32, left + 164, top + h - 8, 3, UiKit.CARD, UiKit.LINE);
        g.drawString(font, Component.translatable(K + "hud"), left + 14, top + 37, UiKit.GOLD, true);
        // layout: segmented control
        g.drawString(font, Component.translatable(K + "layout"), left + 14, top + SEG_Y + 2, UiKit.TEXT, false);
        for (int i = 0; i < 2; i++) {
            int x = left + SEG_X + i * (SEG_W + 1);
            int y = top + SEG_Y;
            boolean on = layout.ordinal() == i;
            boolean hover = in(mouseX, mouseY, x, y, SEG_W, 12);
            UiKit.chamfer(g, x, y, x + SEG_W, y + 12, 2, on ? UiKit.GOLD : hover ? 0xFF6E648C : UiKit.LINE);
            UiKit.chamfer(g, x + 1, y + 1, x + SEG_W - 1, y + 11, 1.5F, on ? 0xFF5A4826 : 0xFF1A1726);
            UiKit.centered(g, font, Component.translatable(K + (i == 0 ? "layout.h" : "layout.v")), x + SEG_W / 2.0F, y + 2,
                    on ? UiKit.TEXT : UiKit.MUTED, false);
        }
        // size slider (0.5 .. 2.0)
        g.drawString(font, Component.translatable(K + "scale"), left + 14, top + SLIDER_Y - 3, UiKit.TEXT, false);
        float t = (scale - 0.5F) / 1.5F;
        float kx = left + SLIDER_X0 + (SLIDER_X1 - SLIDER_X0) * t;
        UiKit.rect(g, left + SLIDER_X0, top + SLIDER_Y, left + SLIDER_X1, top + SLIDER_Y + 2, 0xFF322E46);
        UiKit.rect(g, left + SLIDER_X0, top + SLIDER_Y, kx, top + SLIDER_Y + 2, UiKit.GOLD);
        boolean knobHover = drag == 2 || in(mouseX, mouseY, (int) kx - 5, top + SLIDER_Y - 5, 10, 12);
        UiKit.disc(g, kx, top + SLIDER_Y + 1, knobHover ? 4.6F : 4.0F, 0xFFFFECAA);
        String sv = "x" + String.format(Locale.ROOT, "%.2f", scale).replace('.', ',');
        g.drawString(font, sv, Math.round(kx - font.width(sv) / 2.0F), top + SLIDER_Y + 7, UiKit.MUTED, false);
        // frame colour swatches
        g.drawString(font, Component.translatable(K + "theme"), left + 14, top + SWATCH_Y - 12, UiKit.TEXT, false);
        int[][] swatches = {{0xFF3FBF3F, 0xFF3FA9FF, 0xFFFF5A1F, 0xFF8B5A2B}, {0xFFFFD66E}, {0xFF463C60}};
        String[] names = {"theme.element", "theme.gold", "theme.obsidian"};
        for (int i = 0; i < 3; i++) {
            int x = left + 14 + i * (SWATCH_W + 4);
            int y = top + SWATCH_Y;
            boolean on = theme.ordinal() == i;
            boolean hover = in(mouseX, mouseY, x, y, SWATCH_W, 18);
            UiKit.chamfer(g, x, y, x + SWATCH_W, y + 18, 2, on ? UiKit.GOLD : hover ? 0xFF6E648C : UiKit.LINE);
            UiKit.chamfer(g, x + 1, y + 1, x + SWATCH_W - 1, y + 17, 1.5F, 0xFF1A1726);
            int n = swatches[i].length;
            float sw = (SWATCH_W - 8) / (float) n;
            for (int k = 0; k < n; k++) {
                UiKit.rect(g, x + 4 + k * sw, y + 4, x + 4 + (k + 1) * sw, y + 14, swatches[i][k]);
            }
            UiKit.centered(g, font, Component.translatable(K + names[i]), x + SWATCH_W / 2.0F, y + 21,
                    on ? UiKit.TEXT : UiKit.MUTED, false);
        }
        // effect switches
        g.drawString(font, Component.translatable(K + "effects"), left + 14, top + TOGGLE_Y - 13, UiKit.GOLD, true);
        for (int i = 0; i < TOGGLES.length; i++) {
            int y = top + TOGGLE_Y + i * TOGGLE_STEP;
            boolean on = ElementalBGClientConfig.get(toggle(i), true);
            Component label = Component.translatable(K + TOGGLES[i]);
            float fit = Math.min(1.0F, (TOGGLE_X - 18) / (float) Math.max(1, font.width(label)));
            UiKit.text(g, font, label, left + 14, y + 1 + (1.0F - fit) * 4.0F, on ? UiKit.TEXT : UiKit.MUTED, false, fit);
            UiKit.toggle(g, left + TOGGLE_X, y, on, on ? 1.0F : 0.0F);
        }

        // ---- preview
        int px0 = left + PREVIEW_X0;
        int py0 = top + PREVIEW_Y0;
        int px1 = left + w - 8;
        int py1 = top + h - 30;
        UiKit.chamfer(g, px0, py0, px1, py1, 3, UiKit.LINE);
        UiKit.rect(g, px0 + 1, py0 + 1, px1 - 1, py1 - 1, 0xFF0C0A14);
        UiKit.rect(g, px0 + 1, py0 + 1, px1 - 1, py0 + 12, 0xFF141220);
        g.drawString(font, font.plainSubstrByWidth(Component.translatable(K + "preview").getString(), px1 - px0 - 10),
                px0 + 5, py0 + 3, UiKit.TEXT, false);
        float[] m = map(left, top, w, h, screenW, screenH);
        float sx0 = m[0];
        float sy0 = m[1];
        float p = m[2];
        float sx1 = sx0 + screenW * p;
        float sy1 = sy0 + screenH * p;
        // a tiny landscape stands in for the world
        float horizon = sy0 + (sy1 - sy0) * 0.58F;
        UiKit.rectV(g, sx0, sy0, sx1, horizon, 0xFF6FA8F0, 0xFFBEDCFF);
        UiKit.rectV(g, sx0, horizon, sx1, sy1, 0xFF5DA03C, 0xFF3A6E26);
        UiKit.rect(g, (sx0 + sx1) / 2 - 0.5F, (sy0 + sy1) / 2 - 3, (sx0 + sx1) / 2 + 0.5F, (sy0 + sy1) / 2 + 3, 0xC0FFFFFF);
        UiKit.rect(g, (sx0 + sx1) / 2 - 3, (sy0 + sy1) / 2 - 0.5F, (sx0 + sx1) / 2 + 3, (sy0 + sy1) / 2 + 0.5F, 0xC0FFFFFF);
        // default position ghost
        float[] home = SkillBar.bounds(screenW, screenH, layout, 1.0F, 0, 0);
        if (ox() != 0 || oy() != 0 || scale != 1.0F) {
            UiKit.dashed(g, sx0 + home[0] * p, sy0 + home[1] * p, sx0 + home[2] * p, Math.min(sy1, sy0 + home[3] * p),
                    0x90FFFFFF, 0.0F);
            Component homeLabel = Component.translatable(K + "home");
            float hx = sx0 + (home[0] + home[2]) / 2 * p - font.width(homeLabel) / 2.0F;
            hx = Math.max(sx0 + 2, Math.min(sx1 - 2 - font.width(homeLabel), hx));
            g.drawString(font, homeLabel, Math.round(hx), Math.round(Math.max(sy0 + 2, sy0 + home[1] * p - 9)), 0x90FFFFFF,
                    false);
        }
        // the HUD itself, drawn by the real renderer into the scaled box
        // the scissor box is not transformed by the pose stack: give it real screen GUI pixels
        g.enableScissor(Math.round(sx0 * ui), Math.round(sy0 * ui), Math.round(sx1 * ui), Math.round(sy1 * ui));
        g.pose().pushPose();
        g.pose().translate(sx0, sy0, 0.0F);
        g.pose().scale(p, p, 1.0F);
        SkillBar.renderPreview(g, pt, screenW, screenH);
        g.pose().popPose();
        g.disableScissor();
        float[] b = SkillBar.bounds(screenW, screenH, layout, scale, ox(), oy());
        float bx0 = Math.max(sx0, sx0 + b[0] * p - 2);
        float by0 = Math.max(sy0, sy0 + b[1] * p - 2);
        float bx1 = Math.min(sx1, sx0 + b[2] * p + 2);
        float by1 = Math.min(sy1, sy0 + b[3] * p + 1);
        boolean hudHover = drag == 1 || (mouseX >= bx0 && mouseX < bx1 && mouseY >= by0 && mouseY < by1);
        UiKit.dashed(g, bx0, by0, bx1, by1, hudHover ? UiKit.GOLD : 0xB0E8C870, (Util.getMillis() / 80L) % 5);
        // drag handle
        UiKit.chamfer(g, bx1 - 4, by0 - 4, bx1 + 4, by0 + 4, 2, hudHover ? UiKit.GOLD : 0xC0E8C870);
        UiKit.rect(g, bx1 - 2, by0 - 0.5F, bx1 + 2, by0 + 0.5F, UiKit.INK);
        UiKit.rect(g, bx1 - 0.5F, by0 - 2, bx1 + 0.5F, by0 + 2, UiKit.INK);
        String pos = "X " + ox() + "  Y " + oy();
        g.drawString(font, pos, px0 + 5, py1 - 11, UiKit.GOLD, true);
        if (Util.getMillis() - savedAt < 2000L) {
            UiKit.right(g, font, Component.translatable(K + "saved"), left + w - 80, top + h - 19, UiKit.GREEN, true);
        } else if (dirty) {
            UiKit.right(g, font, Component.literal("●"), left + w - 80, top + h - 19, UiKit.GOLD, false);
        }
    }

    List<Component> tooltip(int left, int top, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < TOGGLES.length; i++) {
            int y = top + TOGGLE_Y + i * TOGGLE_STEP;
            if (in(mouseX, mouseY, left + 12, y - 2, TOGGLE_X + 22 - 12, TOGGLE_STEP)) {
                lines.add(Component.translatable(K + TOGGLES[i]));
                lines.add(Component.translatable(K + TOGGLES[i] + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }
        return lines;
    }

    // ------------------------------------------------------------------ input

    boolean mouseClicked(int left, int top, int w, int h, double mx, double my, int screenW, int screenH) {
        for (int i = 0; i < 2; i++) {
            if (in(mx, my, left + SEG_X + i * (SEG_W + 1), top + SEG_Y, SEG_W, 12)) {
                Layout l = Layout.values()[i];
                if (l != layout()) {
                    set(ElementalBGClientConfig.HUD_LAYOUT, l);
                    set(ElementalBGClientConfig.HUD_OFFSET_X, 0);
                    set(ElementalBGClientConfig.HUD_OFFSET_Y, 0);
                    change();
                }
                click(1.0F);
                return true;
            }
        }
        if (in(mx, my, left + SLIDER_X0 - 5, top + SLIDER_Y - 6, SLIDER_X1 - SLIDER_X0 + 10, 14)) {
            drag = 2;
            slide(left, mx, screenW, screenH);
            click(1.3F);
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (in(mx, my, left + 14 + i * (SWATCH_W + 4), top + SWATCH_Y, SWATCH_W, 18)) {
                set(ElementalBGClientConfig.HUD_THEME, Theme.values()[i]);
                change();
                click(1.1F);
                return true;
            }
        }
        for (int i = 0; i < TOGGLES.length; i++) {
            int y = top + TOGGLE_Y + i * TOGGLE_STEP;
            if (in(mx, my, left + 12, y - 2, TOGGLE_X + 22 - 12, TOGGLE_STEP)) {
                ForgeConfigSpec.BooleanValue v = toggle(i);
                set(v, !ElementalBGClientConfig.get(v, true));
                change();
                click(ElementalBGClientConfig.get(v, true) ? 1.4F : 0.9F);
                return true;
            }
        }
        float[] m = map(left, top, w, h, screenW, screenH);
        float[] b = SkillBar.bounds(screenW, screenH, layout(), scale(), ox(), oy());
        float p = m[2];
        if (mx >= m[0] + b[0] * p - 6 && mx < m[0] + b[2] * p + 6 && my >= m[1] + b[1] * p - 6 && my < m[1] + b[3] * p + 3) {
            drag = 1;
            dragStartX = mx;
            dragStartY = my;
            dragOx = ox();
            dragOy = oy();
            click(1.2F);
            return true;
        }
        return false;
    }

    private void slide(int left, double mx, int screenW, int screenH) {
        float t = (float) ((mx - left - SLIDER_X0) / (SLIDER_X1 - SLIDER_X0));
        t = Math.max(0.0F, Math.min(1.0F, t));
        double v = Math.round((0.5D + 1.5D * t) * 20.0D) / 20.0D;
        if (Math.abs(v - scale()) > 1.0E-4D) {
            set(ElementalBGClientConfig.HUD_SCALE, v);
            int[] o = keepOnScreen(ox(), oy(), screenW, screenH);
            set(ElementalBGClientConfig.HUD_OFFSET_X, o[0]);
            set(ElementalBGClientConfig.HUD_OFFSET_Y, o[1]);
            change();
        }
    }

    /** Clamps offsets so the whole HUD box stays inside the screen. */
    private static int[] keepOnScreen(int nx, int ny, int screenW, int screenH) {
        float[] b = SkillBar.bounds(screenW, screenH, layout(), scale(), nx, ny);
        if (b[0] < 0) {
            nx += (int) Math.ceil(-b[0]);
        } else if (b[2] > screenW) {
            nx -= (int) Math.ceil(b[2] - screenW);
        }
        if (b[1] < 0) {
            ny += (int) Math.ceil(-b[1]);
        } else if (b[3] > screenH + 1) {
            ny -= (int) Math.ceil(b[3] - screenH - 1);
        }
        return new int[]{nx, ny};
    }

    boolean mouseDragged(int left, int top, int w, int h, double mx, double my, int screenW, int screenH) {
        if (drag == 2) {
            slide(left, mx, screenW, screenH);
            return true;
        }
        if (drag == 1) {
            float p = map(left, top, w, h, screenW, screenH)[2];
            int nx = dragOx + (int) Math.round((mx - dragStartX) / p);
            int ny = dragOy + (int) Math.round((my - dragStartY) / p);
            // snap back to the anchor lines when close
            if (Math.abs(nx) <= 3) {
                nx = 0;
            }
            if (Math.abs(ny) <= 3) {
                ny = 0;
            }
            int[] o = keepOnScreen(nx, ny, screenW, screenH);
            nx = o[0];
            ny = o[1];
            if (nx != ox() || ny != oy()) {
                set(ElementalBGClientConfig.HUD_OFFSET_X, nx);
                set(ElementalBGClientConfig.HUD_OFFSET_Y, ny);
                change();
            }
            return true;
        }
        return false;
    }

    boolean mouseReleased() {
        boolean was = drag != 0;
        drag = 0;
        return was;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
