package com.placeholder.modid.elementalbg.client.hud;

import com.placeholder.modid.elementalbg.ElementalBG;
import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.client.ClientInputHandler;
import com.placeholder.modid.elementalbg.client.ModKeys;
import com.placeholder.modid.elementalbg.registry.ElementalBGRegistries;
import com.placeholder.modid.elementalbg.staff.ElementStaffItem;
import com.placeholder.modid.elementalbg.staff.StaffElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Locale;

/**
 * Bảng thông tin kỹ năng bên trái màn hình: 4 phép trượng, phép đang chọn, mana, hồi chiêu và phím bấm.
 * Chỉ vẽ hình chữ nhật + chữ + icon (không shader riêng). Chuỗi chữ và ItemStack được tạo sẵn và tái dùng,
 * dòng gợi ý phím chỉ dựng lại sau mỗi khoảng thời gian.
 */
@OnlyIn(Dist.CLIENT)
public final class SkillHud {
    private static final StaffElement[] ELEMENTS = StaffElement.values();
    private static final int ROW_H = 22;
    private static final int PAD = 4;
    private static final int[] COLORS = new int[ELEMENTS.length];

    static {
        for (StaffElement e : ELEMENTS) {
            COLORS[e.ordinal()] = 0xFF000000
                    | ((int) (e.red * 255) << 16) | ((int) (e.green * 255) << 8) | (int) (e.blue * 255);
        }
    }

    private static ItemStack[] icons;
    private static Component[] names;
    private static String[] manaText;
    private static Component title;
    private static int panelWidth;
    private static String keyHint = "";
    private static String keyHint2 = "";
    private static int hintAge = Integer.MAX_VALUE;

    private SkillHud() {}

    public static int color(StaffElement element) {
        return COLORS[element.ordinal()] & 0xFFFFFF;
    }

    public static int argb(StaffElement element) {
        return COLORS[element.ordinal()];
    }

    public static ItemStack icon(StaffElement element) {
        ensureCache(Minecraft.getInstance().font);
        return icons[element.ordinal()];
    }

    public static Component staffName(StaffElement element) {
        ensureCache(Minecraft.getInstance().font);
        return names[element.ordinal()];
    }

    private static void ensureCache(Font font) {
        if (icons != null) {
            return;
        }
        ItemStack[] newIcons = new ItemStack[ELEMENTS.length];
        names = new Component[ELEMENTS.length];
        manaText = new String[ELEMENTS.length];
        title = Component.translatable("hud." + ElementalBG.MODID + ".skills");
        int widest = font.width(title);
        for (StaffElement e : ELEMENTS) {
            int i = e.ordinal();
            newIcons[i] = new ItemStack(ElementalBGRegistries.staffFor(e));
            names[i] = Component.translatable("staff." + ElementalBG.MODID + "." + e.key() + ".name");
            manaText[i] = e.manaCost + "✦";
            widest = Math.max(widest, 20 + font.width(names[i]) + 6 + font.width(manaText[i]));
        }
        panelWidth = widest + PAD * 2;
        icons = newIcons;
    }

    private static String hint(net.minecraft.client.KeyMapping key, String label) {
        return "[" + key.getTranslatedKeyMessage().getString() + "] "
                + Component.translatable("hud." + ElementalBG.MODID + ".key_" + label).getString();
    }

    private static void refreshKeyHint() {
        keyHint = hint(ModKeys.CAST, "cast") + "  " + hint(ModKeys.WHEEL, "wheel");
        keyHint2 = hint(ModKeys.NEXT, "next") + "  " + hint(ModKeys.TOGGLE_HUD, "hide");
        hintAge = 0;
    }

    /** Xóa bộ nhớ đệm khi thoát thế giới (để ngôn ngữ/phím mới được cập nhật). */
    public static void invalidate() {
        icons = null;
        hintAge = Integer.MAX_VALUE;
    }

    public static void render(GuiGraphics g, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui || player.isSpectator()
                || !ClientInputHandler.isSkillHudVisible() || !ElementStaffItem.isHoldingStaff(player)) {
            return;
        }
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        Font font = mc.font;
        ensureCache(font);
        if (hintAge++ > 120) {
            refreshKeyHint();
        }
        int width = Math.max(panelWidth, Math.max(font.width(keyHint), font.width(keyHint2)) + PAD * 2);
        int height = 12 + ELEMENTS.length * ROW_H + 22;
        int x = 4;
        int y = Math.max(4, screenHeight / 2 - height / 2);

        g.fill(x, y, x + width, y + height, 0xA0101018);
        g.drawString(font, title, x + PAD, y + 3, 0xFFE8D27A, true);

        StaffElement selected = data.getSelectedStaff();
        float mana = data.getMana();
        long now = mc.level.getGameTime();
        boolean creative = player.getAbilities().instabuild;
        int rowY = y + 13;
        for (StaffElement e : ELEMENTS) {
            int i = e.ordinal();
            int rx = x + 2;
            int rw = width - 4;
            boolean isSel = e == selected;
            if (isSel) {
                int c = COLORS[i];
                g.fill(rx, rowY, rx + rw, rowY + ROW_H - 2, (c & 0x00FFFFFF) | 0x40000000);
                g.fill(rx, rowY, rx + 2, rowY + ROW_H - 2, c);
            }
            g.renderItem(icons[i], rx + 3, rowY + 2);
            g.drawString(font, names[i], rx + 22, rowY + 3, isSel ? 0xFFFFFF : 0xC8C8C8, true);

            int remaining = data.getCooldownRemaining(e.cooldownKey(), now);
            int barX = rx + 22;
            int barW = rw - 26;
            int barY = rowY + 14;
            g.fill(barX, barY, barX + barW, barY + 3, 0xFF202028);
            if (remaining > 0) {
                int filled = (int) (barW * (1.0 - (double) remaining / e.cooldownTicks));
                g.fill(barX, barY, barX + Math.max(0, filled), barY + 3, 0xFF707080);
                String secs = String.format(Locale.ROOT, "%.1fs", remaining / 20.0);
                g.drawString(font, secs, rx + rw - 3 - font.width(secs), rowY + 3, 0xFFAA55, true);
            } else {
                boolean enoughMana = creative || mana >= e.manaCost;
                g.drawString(font, manaText[i], rx + rw - 3 - font.width(manaText[i]), rowY + 3,
                        enoughMana ? 0x7FC8FF : 0xFF5555, true);
                g.fill(barX, barY, barX + barW, barY + 3, COLORS[i]);
            }
            rowY += ROW_H;
        }
        g.drawString(font, keyHint, x + PAD, rowY + 1, 0xFFA0A0A0, false);
        g.drawString(font, keyHint2, x + PAD, rowY + 11, 0xFFA0A0A0, false);
    }
}
