package com.placeholder.modid.elementalbg.client.hud;

import com.placeholder.modid.elementalbg.capability.ElementalProgression;
import com.placeholder.modid.elementalbg.capability.ElementalProgressionCapability;
import com.placeholder.modid.elementalbg.staff.ElementStaffItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Thanh mana (xanh) và thể lực (vàng) phía trên thanh công cụ, đọc từ Capability của người chơi
 * (đồng bộ bằng gói 16 byte chỉ khi giá trị đổi). Ẩn khi đầy và không cầm trượng.
 */
@OnlyIn(Dist.CLIENT)
public final class ManaHud {
    private static final int BAR_WIDTH = 81;

    private ManaHud() {}

    public static void render(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }
        ElementalProgression data = ElementalProgressionCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        drawResonance(g, mc, data, width, height);
        if (data.isCombatMode()) {
            return; // 0.22.0: the combat HUD has its own liquid mana bar
        }
        float mana = data.getMana();
        float maxMana = data.getMaxMana();
        boolean full = mana >= maxMana;
        if (full && !ElementStaffItem.isHoldingStaff(player) && !data.isCombatMode()) {
            return;
        }
        int x = width / 2 - BAR_WIDTH / 2;
        int y = height - 68;
        drawBar(g, x, y, mana / maxMana, 0xFF3FA9FF, 0xFF9AD8FF);
        String text = (int) mana + "/" + (int) maxMana;
        g.drawString(mc.font, text, width / 2 - mc.font.width(text) / 2, y - 9, 0x9AD8FF, true);
    }

    /** 0.20.0: terrain resonance badges ("element I/II") above the mana bar while an awakened element resonates. */
    private static void drawResonance(GuiGraphics g, Minecraft mc, ElementalProgression data, int width, int height) {
        net.minecraft.network.chat.MutableComponent line = null;
        for (int i = 0; i < com.placeholder.modid.elementalbg.element.ElementRegistry.size(); i++) {
            int lv = data.getResonance(i);
            if (lv <= 0) {
                continue;
            }
            com.placeholder.modid.elementalbg.element.Element e = com.placeholder.modid.elementalbg.element.ElementRegistry.byIndex(i);
            if (e == null) {
                continue;
            }
            net.minecraft.network.chat.MutableComponent part = net.minecraft.network.chat.Component.literal("\u2726 ")
                    .append(e.getDisplayName()).append(lv >= 2 ? " II" : " I")
                    .withStyle(st -> st.withColor(e.getPrimaryColor()));
            line = line == null ? part : line.append(net.minecraft.network.chat.Component.literal("  ")).append(part);
        }
        if (line == null) {
            return;
        }
        net.minecraft.network.chat.Component text = net.minecraft.network.chat.Component.translatable(
                "hud.elementalbg.resonance").append(" ").append(line);
        int w = mc.font.width(text);
        int y = height - 88;
        g.fill(width / 2 - w / 2 - 3, y - 2, width / 2 + w / 2 + 3, y + 9, 0x90101020);
        g.drawString(mc.font, text, width / 2 - w / 2, y, 0xFF9AF0FF, true);
    }

    private static void drawBar(GuiGraphics g, int x, int y, float ratio, int color, int highlight) {
        int filled = (int) (Math.max(0.0F, Math.min(1.0F, ratio)) * (BAR_WIDTH - 2));
        g.fill(x, y, x + BAR_WIDTH, y + 5, 0xC0101020);
        g.fill(x + 1, y + 1, x + 1 + filled, y + 4, color);
        g.fill(x + 1, y + 1, x + 1 + filled, y + 2, highlight);
    }
}
