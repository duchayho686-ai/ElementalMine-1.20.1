package com.placeholder.modid.elementalbg.client.gui;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 0.23.0 button of the K menu. Kinds: PRIMARY (gold, main action), SECONDARY (outlined), DANGER (red), ACCENT
 * (violet, rare action), PERK (skill-tree node, {@link #selected} marks the chosen perk) and ROUND (small circle,
 * the stat "+" button). Every kind has normal, hover, pressed and disabled looks; a click sinks the button by one
 * pixel, sends a ripple from the cursor and plays a click whose pitch depends on the kind.
 */
@OnlyIn(Dist.CLIENT)
public class FancyButton extends Button {
    public enum Kind { PRIMARY, SECONDARY, DANGER, ACCENT, PERK, ROUND }

    private static final long PRESS_MS = 120L;
    private static final long RIPPLE_MS = 320L;

    private final Kind kind;
    /** Price shown after the label with a diamond, or null. */
    private String cost;
    public boolean selected;
    private long clickedAt = -10_000L;
    private float rippleX;
    private float rippleY;

    public FancyButton(int x, int y, int w, int h, Component label, OnPress onPress, Kind kind) {
        super(x, y, w, h, label, onPress, DEFAULT_NARRATION);
        this.kind = kind;
    }

    public FancyButton cost(String cost) {
        this.cost = cost;
        return this;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public void onClick(double mx, double my) {
        clickedAt = Util.getMillis();
        rippleX = (float) mx;
        rippleY = (float) my;
        super.onClick(mx, my);
    }

    @Override
    public void playDownSound(SoundManager sounds) {
        float pitch = switch (kind) {
            case PRIMARY -> 1.15F;
            case DANGER -> 0.75F;
            case ACCENT -> 1.3F;
            case ROUND -> 1.5F;
            default -> 1.0F;
        };
        sounds.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.get(), pitch, 0.35F));
        if (kind == Kind.PRIMARY || kind == Kind.ACCENT || kind == Kind.ROUND) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, kind == Kind.ROUND ? 1.8F : 1.4F, 0.6F));
        }
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long age = Util.getMillis() - clickedAt;
        boolean pressed = age < PRESS_MS;
        boolean hover = isHoveredOrFocused() && active;
        float x = getX();
        float y = getY() + (pressed ? 1 : 0);
        float w = getWidth();
        float h = getHeight();
        int top;
        int bottom;
        int edge;
        int text;
        boolean shadow = true;
        switch (kind) {
            case PRIMARY -> {
                top = 0xFFFFE28C;
                bottom = 0xFFC48C28;
                edge = 0xFF5A3C0C;
                text = 0xFF281806;
                shadow = false;
            }
            case DANGER -> {
                top = 0xFFF06060;
                bottom = 0xFF962228;
                edge = 0xFF460A0E;
                text = 0xFFFFF0F0;
            }
            case ACCENT -> {
                top = 0xFF8C78FF;
                bottom = 0xFF5038C4;
                edge = 0xFF1E125A;
                text = 0xFFFAF8FF;
            }
            case PERK -> {
                top = selected ? 0xFF6E5628 : 0xFF2A2640;
                bottom = selected ? 0xFF46361A : 0xFF1E1B2C;
                edge = selected ? UiKit.GOLD : 0xFF5A5478;
                text = selected ? 0xFFFFE9A8 : UiKit.TEXT;
            }
            case ROUND -> {
                top = 0xFF3C9A5C;
                bottom = 0xFF2E7848;
                edge = 0xFF6ED28C;
                text = 0xFFFFFFFF;
            }
            default -> {
                top = 0xFF34304A;
                bottom = 0xFF242034;
                edge = 0xFF6E648C;
                text = UiKit.TEXT;
            }
        }
        if (hover) {
            top = UiKit.lerp(top, 0xFFFFFFFF, 0.18F);
            bottom = UiKit.lerp(bottom, 0xFFFFFFFF, 0.12F);
            if (kind == Kind.PERK || kind == Kind.SECONDARY) {
                edge = UiKit.GOLD;
            }
        }
        if (!active && !(kind == Kind.PERK && selected)) {
            top = 0xFF3C3A46;
            bottom = 0xFF2C2A34;
            edge = 0xFF46444E;
            text = kind == Kind.ROUND ? 0xFFB4B2C2 : 0xFF7A7884;
            shadow = false;
        }
        if (kind == Kind.ROUND) {
            float cx = x + w / 2.0F;
            float cy = y + h / 2.0F;
            float r = Math.min(w, h) / 2.0F;
            if (!pressed) {
                UiKit.disc(g, cx, cy + 1, r, 0x90000000);
            }
            UiKit.disc(g, cx, cy, r, edge);
            UiKit.disc(g, cx, cy, r - 1, bottom);
            UiKit.ring(g, cx, cy, r - 1.5F, 1.0F, 0.82F, 1.18F, 0x50FFFFFF);
        } else {
            float k = kind == Kind.PERK ? Math.min(7.0F, h / 2.0F - 1) : 3.0F;
            if (!pressed) {
                UiKit.chamfer(g, x, y + 1, x + w, y + h + 1, k, 0xA0000000);
            }
            if (kind == Kind.PERK && selected) {
                UiKit.glow(g, x, y, x + w, y + h, k, 0xE8C870, 0.9F);
            }
            UiKit.chamfer(g, x, y, x + w, y + h, k, edge);
            UiKit.chamfer(g, x + 1, y + 1, x + w - 1, y + h - 1, k - 0.5F, top, bottom);
            UiKit.rectV(g, x + k, y + 1.5F, x + w - k, y + h / 2.0F, 0x30FFFFFF, 0x00FFFFFF);
        }
        Font font = Minecraft.getInstance().font;
        Component label = getMessage();
        int lw = font.width(label);
        int cw = cost != null ? font.width(cost) + 10 : 0;
        float lx = x + (w - lw - cw) / 2.0F;
        float ly = y + (h - 8) / 2.0F;
        g.drawString(font, label, Math.round(lx), Math.round(ly), text, shadow);
        if (cost != null) {
            float gx = lx + lw + 3;
            float gy = y + h / 2.0F;
            int gem = active ? 0xFF5AE6FF : 0xFF707888;
            com.placeholder.modid.elementalbg.client.hud.HudDraw.begin(g, false);
            com.placeholder.modid.elementalbg.client.hud.HudDraw.quad(gx + 3, gy - 3.5F, gem, gx + 6, gy, gem, gx + 3,
                    gy + 3.5F, gem, gx, gy, gem);
            com.placeholder.modid.elementalbg.client.hud.HudDraw.end();
            g.drawString(font, cost, Math.round(gx + 8), Math.round(ly), text, false);
        }
        if (age < RIPPLE_MS) {
            int rgb = switch (kind) {
                case DANGER -> 0xFFB0B0;
                case ACCENT -> 0xD8CCFF;
                case ROUND, PERK -> 0xB4FFC8;
                default -> 0xFFF0B4;
            };
            UiKit.ripple(g, rippleX, rippleY, age / (float) RIPPLE_MS, Math.max(10.0F, Math.min(22.0F, w * 0.3F)), rgb);
        }
    }
}
