package com.placeholder.modid.elementalbg.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.client.gui.UiKit;
import com.placeholder.modid.elementalbg.domain.DomainEntity;
import com.placeholder.modid.elementalbg.domain.DomainSkill;
import com.placeholder.modid.elementalbg.element.Element;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Locale;

/**
 * 0.26.0: the round Domain slot (key 7) at the end of the skill bar: a nebula core in the element's colours inside a
 * gold and violet ring with 4 turning beads. States: ready, cooling down (dark sweep + m:ss), open (gold arc = time
 * left, seconds in the middle, pulsing halo) and locked (grey with a padlock, no transcended element yet).
 */
@OnlyIn(Dist.CLIENT)
public final class DomainSlot {
    static final float R = 13.5F;
    private static final int GOLD = 0xFFD678;
    private static final int VIOLET = 0xA860FF;
    private static final int INK = 0x0E0C16;

    private DomainSlot() {
    }

    public static void draw(GuiGraphics g, Font font, float cx, float cy, Player player, ElementalProgression data, long now,
                     float vis, float pt, float t) {
        Element element = DomainSkill.element(player, data);
        boolean locked = element == null;
        DomainEntity open = locked ? null : DomainEntity.ownedBy(player);
        int remaining = data.getCooldownRemaining(DomainSkill.COOLDOWN_KEY, now);
        int primary = locked ? 0x787882 : element.getPrimaryColor();
        int secondary = locked ? 0xAAAAB4 : element.getSecondaryColor();
        float pressT = HudFx.progress(HudFx.domainPress, HudFx.PRESS_TICKS, pt);
        float readyT = HudFx.progress(HudFx.domainReady, HudFx.READY_TICKS, pt);
        float bounce = (1.0F - pressT) * (1.0F - pressT);

        g.pose().pushPose();
        g.pose().translate(cx, cy - 3.0F * bounce, 0.0F);
        float grow = 1.0F + 0.1F * bounce;
        g.pose().scale(grow, grow, 1.0F);
        // halo
        if (!locked) {
            float pulse = open != null ? 0.6F + 0.3F * Mth.sin(t * 0.25F) : 0.35F;
            HudDraw.texture(g, HudDraw.GLOW, -22, -22, 44, 44, HudDraw.argb(primary, pulse * vis), true);
            if (open != null) {
                float rr = R + 4.0F + 2.0F * Mth.sin(t * 0.25F);
                HudDraw.texture(g, HudDraw.RING, -rr, -rr, 2 * rr, 2 * rr, HudDraw.argb(VIOLET, 0.6F * vis), true);
            }
        }
        // ring: dark outline, gold upper-left, violet lower-right
        UiKit.disc(g, 0, 0, R + 1.0F, HudDraw.argb(INK, vis));
        UiKit.disc(g, 0, 0, R, HudDraw.argb(locked ? 0x46444E : HudDraw.mix(0x3C186E, 0x8C6828, 0.25F), vis));
        UiKit.ring(g, 0, 0, R - 0.4F, 1.3F, 0.62F, 1.0F, HudDraw.argb(locked ? 0xBEBEC8 : GOLD, vis));
        UiKit.ring(g, 0, 0, R - 0.4F, 1.3F, 0.0F, 0.12F, HudDraw.argb(locked ? 0xBEBEC8 : GOLD, vis));
        UiKit.ring(g, 0, 0, R - 0.4F, 1.3F, 0.15F, 0.58F, HudDraw.argb(locked ? 0x6E6E78 : VIOLET, vis));
        // nebula core
        float ri = R - 2.5F;
        UiKit.disc(g, 0, 0, ri, HudDraw.argb(0x0A0818, vis));
        if (!locked) {
            HudDraw.texture(g, HudDraw.GLOW, -ri - 2, -ri, 2 * ri, 2 * ri, HudDraw.argb(primary, 0.5F * vis), true);
            HudDraw.texture(g, HudDraw.GLOW, -ri + 3, -ri - 2, 2 * ri - 2, 2 * ri - 2, HudDraw.argb(VIOLET, 0.42F * vis), true);
            HudDraw.begin(g, true);
            float[][] stars = {{-6, -5}, {5, -7}, {7, 4}, {-4, 7}, {1, -2}};
            for (int i = 0; i < stars.length; i++) {
                float a = (0.5F + 0.5F * Mth.sin(t * 0.2F + i * 1.7F)) * vis;
                HudDraw.rect(stars[i][0], stars[i][1], stars[i][0] + 0.6F, stars[i][1] + 0.6F, HudDraw.argb(0xFFFFFF, a));
            }
            HudDraw.end();
        }
        // icon
        RenderSystem.setShaderColor(locked ? 0.5F : 1.0F, locked ? 0.5F : 1.0F, locked ? 0.5F : 1.0F, (locked ? 0.55F : 1.0F) * vis);
        g.pose().pushPose();
        g.pose().translate(-7.5F, -7.5F, 0.0F);
        g.pose().scale(15.0F / 16.0F, 15.0F / 16.0F, 1.0F);
        if (element != null) {
            CombatHud.drawElementIcon(g, element, 0, 0, 16);
        }
        g.pose().popPose();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        // beads
        HudDraw.begin(g, false);
        float spin = t * 0.03F;
        for (int i = 0; i < 4; i++) {
            double a = spin + i * Math.PI / 2.0D;
            float bx = (float) Math.cos(a) * (R + 0.2F);
            float by = (float) Math.sin(a) * (R + 0.2F);
            int ink = HudDraw.argb(INK, vis);
            HudDraw.quad(bx, by - 1.6F, ink, bx + 1.6F, by, ink, bx, by + 1.6F, ink, bx - 1.6F, by, ink);
            int c = HudDraw.argb(locked ? 0xC8C8D2 : (i % 2 == 0 ? GOLD : secondary), vis);
            HudDraw.quad(bx, by - 1.1F, c, bx + 1.1F, by, c, bx, by + 1.1F, c, bx - 1.1F, by, c);
        }
        HudDraw.end();
        String label = null;
        if (open != null) {
            int left = open.ticksLeft();
            float frac = Mth.clamp(left / (float) (DomainEntity.FORM + DomainSkill.DURATION), 0.0F, 1.0F);
            UiKit.ring(g, 0, 0, R + 2.8F, 1.3F, 0.0F, frac, HudDraw.argb(GOLD, vis));
            label = Integer.toString((left + 19) / 20);
        } else if (remaining > 0) {
            float total = DomainSkill.COOLDOWN_TICKS;
            float elapsed = 1.0F - Math.min(1.0F, (remaining - pt) / total);
            UiKit.ring(g, 0, 0, ri, 0.0F, elapsed, 1.0F, HudDraw.argb(0x000000, 0.66F * vis));
            double a = elapsed * Math.PI * 2.0D;
            HudDraw.begin(g, true);
            HudDraw.line(0, 0, (float) Math.sin(a) * ri, (float) -Math.cos(a) * ri, 0.8F,
                    HudDraw.argb(0xFFFFFF, 0.5F * vis), HudDraw.argb(secondary, 0.95F * vis));
            HudDraw.end();
            int s = (remaining + 19) / 20;
            label = s >= 60 ? String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60) : Integer.toString(s);
        }
        if (locked) {
            int lc = HudDraw.argb(0xE6E6EC, vis);
            HudDraw.begin(g, false);
            HudDraw.rect(-3.5F, -0.5F, 3.5F, 5.0F, lc);
            HudDraw.rect(-0.5F, 1.2F, 0.5F, 3.5F, HudDraw.argb(0x3C3C46, vis));
            HudDraw.end();
            UiKit.ring(g, 0, -1.5F, 2.8F, 1.1F, 0.75F, 1.25F, lc);
        }
        if (readyT < 1.0F) {
            float k = 1.0F - readyT;
            UiKit.disc(g, 0, 0, ri, HudDraw.argb(0xFFFFFF, 0.45F * k * vis));
            float r = R + 1.0F + 10.0F * readyT;
            HudDraw.texture(g, HudDraw.RING, -r, -r, 2 * r, 2 * r, HudDraw.argb(secondary, k * vis), true);
        }
        if (pressT < 1.0F) {
            float k = 1.0F - pressT;
            float r = R + 1.0F + 12.0F * pressT;
            HudDraw.texture(g, HudDraw.RING, -r, -r, 2 * r, 2 * r, HudDraw.argb(VIOLET, 0.95F * k * vis), true);
        }
        if (label != null) {
            int w = font.width(label);
            g.fill(-w / 2 - 2, -5, w / 2 + 2, 5, HudDraw.argb(0x000000, 0.55F * vis));
            g.drawString(font, label, -w / 2, -4, HudDraw.argb(0xFFFFFF, vis), true);
        }
        int keyColor = pressT < 1.0F ? 0xFFFFFF : (locked ? 0x9A96AA : 0xFFE07A);
        g.drawString(font, "7", -12, 4, HudDraw.argb(keyColor, vis), true);
        g.pose().popPose();
    }
}
