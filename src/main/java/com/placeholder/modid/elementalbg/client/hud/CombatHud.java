package com.placeholder.modid.elementalbg.client.hud;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.element.Element;
import com.placeholder.modid.elementalbg.spell.Spell;
import com.placeholder.modid.elementalbg.spell.SpellRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Locale;

/**
 * Thanh 5 chiêu của chế độ chiến đấu. Nằm đúng chỗ thanh công cụ vanilla (thanh đó được ẩn
 * khi bật chế độ chiến đấu, xem ElementalBGClient#onRenderOverlayPre). Chỉ đọc Capability
 * client: không tạo đối tượng mỗi khung hình ngoài vài chuỗi số hồi chiêu.
 *
 * Mỗi ô: biểu tượng nguyên tố, viền màu bậc (chiêu cuối viền vàng), số phím, lớp phủ hồi
 * chiêu kéo từ dưới lên kèm số giây, ô chuyển đỏ khi không đủ mana.
 */
@OnlyIn(Dist.CLIENT)
public final class CombatHud {
    public static final int SLOT = 22;
    public static final int GAP = 2;
    private static final int ULT_RIM = 0xFFFFC83D;
    /** 0.10.0: Ultra Ultimate rim. */
    private static final int ULTRA_RIM = 0xFFFF3D8B;
    private static Component label;

    private CombatHud() {
    }

    /** True while the local player is in combat mode: the vanilla hotbar is hidden then. */
    public static boolean replacesHotbar() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || player.isSpectator()) {
            return false;
        }
        return ElementalProgressionCapability.get(player).map(ElementalProgression::isCombatMode).orElse(false);
    }

    public static void render(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null || !data.isCombatMode()) {
            return;
        }
        Font font = mc.font;
        int total = ElementalProgression.DECK_SIZE * SLOT + (ElementalProgression.DECK_SIZE - 1) * GAP;
        int x0 = width / 2 - total / 2;
        int y = height - SLOT - 1;
        g.fill(x0 - 3, y - 3, x0 + total + 3, y + SLOT + 1, 0x90000000);

        long now = mc.level.getGameTime();
        float mana = data.getMana();
        boolean creative = player.getAbilities().instabuild;
        for (int i = 0; i < ElementalProgression.DECK_SIZE; i++) {
            int x = x0 + i * (SLOT + GAP);
            Spell spell = SpellRegistry.get(data.getDeckSlot(i));
            drawSlot(g, font, x, y, i, spell, data, now, creative || (spell != null
                    && mana >= spell.getManaCost()));
        }
        if (label == null) {
            label = Component.translatable("hud." + ElementalBG.MODID + ".combat");
        }
        g.drawString(font, label, x0 + total + 6, y + SLOT / 2 - 4, 0xFFFFC83D, true);
    }

    /** Shared by the HUD and the Element menu deck bar. */
    public static void drawSlot(GuiGraphics g, Font font, int x, int y, int index, Spell spell,
                                ElementalProgression data, long now, boolean affordable) {
        int rim = 0xFF505060;
        if (spell != null) {
            rim = spell.isUltra() ? ULTRA_RIM : spell.isUltimate() ? ULT_RIM : (0xFF000000 | spell.getElement().getTier().getRimColor());
        }
        g.fill(x, y, x + SLOT, y + SLOT, rim);
        g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF15151C);
        if (spell != null) {
            Element element = spell.getElement();
            g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, (element.getPrimaryColor() & 0x00FFFFFF) | 0x40000000);
            drawElementIcon(g, element, x + 3, y + 3, 16);
            String roman = roman(spell.getIndex());
            g.drawString(font, roman, x + SLOT - 2 - font.width(roman), y + SLOT - 9, 0xFFE8E8E8, true);

            int remaining = data == null ? 0 : data.getCooldownRemaining(spell.getId(), now);
            if (remaining > 0) {
                int totalCd = Math.max(1, spell.getCooldownTicks());
                int h = (int) Math.ceil((SLOT - 2) * Math.min(1.0D, remaining / (double) totalCd));
                g.fill(x + 1, y + SLOT - 1 - h, x + SLOT - 1, y + SLOT - 1, 0xB0000000);
                String secs = remaining >= 200 ? Integer.toString((remaining + 19) / 20)
                        : String.format(Locale.ROOT, "%.1f", remaining / 20.0F);
                g.drawString(font, secs, x + SLOT / 2 - font.width(secs) / 2, y + SLOT / 2 - 4, 0xFFFFFFFF, true);
            } else if (!affordable) {
                g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x70A01010);
            }
        }
        if (index >= 0) {
            g.drawString(font, Integer.toString(index + 1), x + 2, y + 2, 0xFFFFE07A, true);
        }
    }

    /** 0.11.0: icons are 64x64 shaded orbs; linear filtering keeps them smooth when drawn at 16-24 px. */
    public static void drawElementIcon(GuiGraphics g, Element element, int x, int y, int size) {
        net.minecraft.resources.ResourceLocation tex = element.getIconTexture();
        // cheap (one bind + two tex params) and survives resource reloads, so it is simply set every draw
        Minecraft.getInstance().getTextureManager().getTexture(tex).setFilter(true, false);
        g.blit(tex, x, y, size, size, 0.0F, 0.0F, 64, 64, 64, 64);
    }

    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI"};

    public static String roman(int index) {
        return index >= 0 && index < ROMAN.length ? ROMAN[index] : Integer.toString(index + 1);
    }

    public static void invalidate() {
        label = null;
    }
}
